import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Batch 250 — plugin baru, lihat root build.gradle.kts utk alasan (Compose compiler
    // decoupled dari Kotlin plugin sejak Kotlin 2.0+).
    id("org.jetbrains.kotlin.plugin.compose")
    // Batch 243 — Room (Lyrics cache). Lihat root build.gradle.kts utk versi.
    id("com.google.devtools.ksp")
    // Batch 525 — static analysis ketat. Lihat root build.gradle.kts utk versi + alasan.
    id("io.gitlab.arturbosch.detekt")
}

// A hardcoded versionCode has to be remembered and manually bumped on every single
// release, and forgetting even once means the next APK isn't recognized as "newer" —
// which can silently break the update path on some devices/launchers even when the
// signing certificate is correct. Counting git commits gives a versionCode that's
// guaranteed to increase with every push, with no manual step to forget.
//
// Batch 56: counts commits since the "v-reset" tag instead of the whole repo history.
// After many batches the raw full-history count had grown large/ugly to look at in the
// version picker; this restarts the visible number from near-zero WITHOUT rewriting git
// history (no squash, no force-push — history stays intact for git blame/log). One-time
// setup (do this once in Termux, after this ZIP is pushed):
//   git tag v-reset && git push origin v-reset
// Every push after that tag exists counts from it; versionCode/versionName still only ever
// go up (rev-list --count is monotonic within the same range), so the update-path guarantee
// above is unaffected. Falls back to full HEAD count if the tag isn't present yet (so the
// very first build before you create the tag, or a shallow clone missing tags, still builds).
fun gitCommitCount(): Int = try {
    fun count(range: String): Int? {
        val process = ProcessBuilder("git", "rev-list", "--count", range)
            .redirectErrorStream(true)
            .start()
        process.waitFor()
        return process.inputStream.bufferedReader().readText().trim().toIntOrNull()
    }
    maxOf(1, count("v-reset..HEAD") ?: count("HEAD") ?: 1)
} catch (e: Exception) {
    1 // local build outside a git checkout, or git unavailable — never fail the build over this
}

val appVersionCode = gitCommitCount()
// Batch 30: versionName now derives from the same git-commit-count basis as versionCode,
// instead of a separately hand-maintained string. Two wins: (1) never needs a manual bump
// again — same "never forget" guarantee gitCommitCount() already gave versionCode; (2) the
// in-app version now numerically matches the CI-generated GitHub Release tag/APK filename
// (both land on "1.0.<count>" at the time). Nothing in .github/workflows/build.yml needed
// to change to get that match.
//
// Batch 86 — user: "bump version statis -> otomatis+dinamis". versionCode was already fully
// auto; versionName was ALREADY derived from it too (this comment, since Batch 30) — but the
// "1.0." prefix itself was a literal hardcoded string that would sit frozen forever no matter
// how much development happened, only the trailing number ever moved. MINOR is now dynamic
// too — genuinely evolves over time (1.0.x -> 1.1.x -> 1.2.x -> ...) instead of parking at
// "1.0" permanently. MAJOR is kept as a small manually-set constant ON PURPOSE, not an
// oversight: in virtually every real-world semver scheme — including fully "automated"
// release-please/semantic-release style tooling — MAJOR is gated behind an explicit human
// signal for breaking changes; blindly auto-incrementing MAJOR from a commit count would just
// be "static" in a different, more misleading way (a number that looks meaningful but isn't).
// versionCode itself is UNCHANGED (still the raw monotonic commit count, not derived from
// major/minor/patch) — it's an internal Android install-ordering integer only, nothing
// user-facing ever reads it, so it's kept dead-simple rather than adding arithmetic that could
// risk non-monotonicity later for zero benefit.
// Batch 87 — CI build FAILED (log_fail_139.zip, uploaded by user): "Const 'val' are only
// allowed on top level, in named objects, or in companion objects". `const val` needs true
// Kotlin file/package top-level, an object, or a companion object — a .gradle.kts SCRIPT body
// doesn't qualify as any of those (it compiles to members of an implicit Script class), even
// though the rest of this file's plain `val`s (appVersionCode, appVersionName, etc.) work fine
// at that same script-body location. Wrong assumption on my part in Batch 86 — carried over the
// "private const val" convention from regular Kotlin app source (where it's fine, e.g. inside a
// class/companion object) into a build script, where it isn't. Dropped `const` (and `private`,
// to match every other declaration in this file — none of them use it either); plain `val` has
// no such restriction and was already proven working by every other line here.
val versionMajor = 1
val commitsPerMinor = 50 // tunable — how many commits before minor ticks over
val appVersionName = "$versionMajor.${appVersionCode / commitsPerMinor}.${appVersionCode % commitsPerMinor}"

android {
    namespace = "com.rudi.audioplayer"
    // Batch 249 — bump 34→36. Trigger: build gagal (`log_fail_255.zip`), `androidx.work:
    // work-runtime-ktx:2.11.2` (Batch 246) butuh compileSdk 35+ & AGP 8.6.0+, project masih 34/8.4.1.
    // Pilih 36 (bukan pas 35) — max API yg didukung AGP 8.13 (dicek web_search Agustus 2026) skalian,
    // biar tidak perlu bump lagi kalau ada dependency lain nagih 35 nanti.
    compileSdk = 36

    // Batch 648 — peringatan deprecated CI: `resourceConfigurations` (dulu di defaultConfig, Batch 29) DEPRECATED
    // sejak AGP 8.8; proyek kini AGP 8.13.0 (root build.gradle.kts). Pengganti resmi = `androidResources {
    // localeFilters }` (dok. "Android Gradle plugin API updates", AGP 8.8). Batch 28 dulu gagal ("Unresolved
    // reference: localeFilters") justru karena AGP saat itu 8.4.1 — kini sudah tersedia. Efek sama: hanya
    // terjemahan "en" (+ resource default) library yang dipertahankan; 0 filter densitas.
    androidResources {
        localeFilters += listOf("en")
    }

    defaultConfig {
        applicationId = "com.rudi.audioplayer"
        // Batch 290 — bump 23→31, fondasi wajib RenderEffect/RenderNode (blur asli Liquid
        // Glass, roadmap §3b Opsi A, ROADMAP_LIQUID_GLASS_REDESIGN.md). Dikonfirmasi user
        // eksplisit ("yes please" atas pertanyaan trade-off minSdk), sejalan rule #3
        // PROJECT_STATE.md (prioritas mutakhir, bukan kompatibilitas OS lama). Konsekuensi:
        // drop dukungan Android <12 (API <31) total — device lama TIDAK BISA install app ini
        // lagi sejak versi ini, bukan cuma fitur blur yang hilang di device lama.
        minSdk = 31
        // Batch 422 — bump 34→36 (sektor baru: audit compileSdk/targetSdk, item #3 status
        // penutupan Batch 384 "belum ada audit eksplisit kompatibilitas Android 15/16", dibuka
        // sesuai instruksi eksplisit user, bukan proaktif). Trigger konkret, bukan cuma "prioritas
        // mutakhir" rule #3: Google Play WAJIB target API 36 (Android 16) utk app update sejak
        // 31 Agu 2026 (dicek web_search Sep 2026, support.google.com/googleplay/android-developer/
        // answer/11926878) — targetSdk 34 project ini SUDAH lewat deadline itu. Disamakan ke 36,
        // bukan dinaikkan lagi ke compileSdk (masih 36 juga, tidak diubah batch ini) — API 37 SUDAH
        // ada tapi butuh AGP 9.1+, migrasi breaking (hapus DSL BaseExtension/AppExtension lama
        // total) yang SENGAJA ditunda sejak Batch 291 (lihat compose-bom di bawah) — di luar scope
        // 1-task audit ini, konsisten STABILITY > Speed & ZERO-REFACTOR.
        // Perilaku Android 15/16 yang BELUM diverifikasi batch ini (audit BARU dibuka, belum
        // tuntas — lihat PROJECT_STATE.md § "Batch terakhir yang selesai" utk daftar lengkap):
        // edge-to-edge wajib (enforced sejak targetSdk 35, project ini lompat 34→36 langsung jadi
        // baru kena skrg), predictive back, foreground service type (SUDAH declared dari batch
        // lampau, tapi belum diverifikasi ulang thd 36). 0 kode UI disentuh batch ini — murni
        // bump angka config, verifikasi visual butuh compiler+device asli yang tidak tersedia di
        // environment kerja ini.
        targetSdk = 36
        versionCode = appVersionCode
        // versionCode and versionName both auto-derive from git commit count (see
        // gitCommitCount()/appVersionName above) — neither needs a manual bump.
        versionName = appVersionName
        // Batch 103 (Gap List #2, Instrumentation testing) — runner default AndroidJUnitRunner
        // dari androidx.test, dibutuhkan supaya app/src/androidTest bisa dieksekusi lewat
        // `./gradlew connectedAndroidTest` (device/emulator fisik) atau job CI baru di
        // .github/workflows/build.yml. Tidak berlaku sama sekali utk build release biasa —
        // murni metadata utk target test task, nol dampak ke APK yang di-Release.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Release Downloader Spec — owner/repo GitHub yang dicek UpdateManager untuk rilis
        // terbaru. Sengaja dibaca dari gradle.properties (bukan hardcoded di Kotlin) supaya
        // ganti target repo cukup edit 1 baris properties, nol sentuh source/logic app.
        buildConfigField(
            "String", "UPDATE_REPO_OWNER",
            "\"${project.findProperty("UPDATE_REPO_OWNER") ?: "ganti-username-github"}\""
        )
        buildConfigField(
            "String", "UPDATE_REPO_NAME",
            "\"${project.findProperty("UPDATE_REPO_NAME") ?: rootProject.name}\""
        )
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("SIGNING_KEYSTORE_PATH")
            if (keystorePath != null && file(keystorePath).let { it.exists() && it.length() > 0 }) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Shrinks the release APK (Batch 687: nama TIDAK diacak lagi, `-dontobfuscate` di proguard-rules.pro). Media3, Coil, and AndroidX all ship
            // their own consumer proguard rules, and this project has no reflection-based
            // JSON/serialization (playlists etc. are hand-rolled org.json), so there's
            // nothing here that R8 needs extra keep rules for.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Uses the stable release keystore when CI actually decoded a non-empty one
            // (consistent signature across builds, no more uninstall-before-install). Falls
            // back to the debug keystore whenever that file is missing or empty — e.g. local
            // builds, or a CI run where the secret wasn't set.
            val keystorePath = System.getenv("SIGNING_KEYSTORE_PATH")
            val hasStableKeystore = keystorePath != null && file(keystorePath).let { it.exists() && it.length() > 0 }
            signingConfig = if (hasStableKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Batch 251 — blok `kotlinOptions{}` lama DIPINDAH ke `kotlin{compilerOptions{}}`
    // top-level di bawah (lihat setelah `android{}` ditutup) — trigger `log_fail_257.zip`:
    // `jvmTarget: String` & `freeCompilerArgs: List<String>` jadi HARD ERROR di Kotlin 2.4.10
    // (Batch 250), bukan cuma deprecated warning lagi. WAJIB migrasi DSL, bukan opsional.

    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Batch 250 — kotlinCompilerExtensionVersion (composeOptions) DIHAPUS: obsolete sejak
    // Kotlin 2.0+, compose compiler version sekarang auto-mengikuti versi Kotlin lewat plugin
    // `org.jetbrains.kotlin.plugin.compose` (lihat blok plugins di atas + root build.gradle.kts).
    // Set manual "1.5.14" yg lama sudah tidak match Kotlin 2.4.10 sama sekali — kalau
    // dibiarkan bakal jadi error baru, bukan cuma warning.
    packaging {
        resources.excludes.add("/META-INF/{AL2.0,LGPL2.1}")
    }
    // Batch 76 — "pangkas waktu compile sampai habis": lanjutan Batch 62. AGP secara default
    // menjalankan lintVitalRelease sebagai dependency assembleRelease (subset lint fokus
    // isu fatal — manifest merger, translasi hilang, dst) SEBELUM APK release dirakit. Ini
    // TIDAK mengubah 1 byte pun output APK (lint murni analisis statis, tidak pernah menulis
    // apa pun ke APK) — tapi juga bukan "zero-cost": ini genuinely MENGURANGI 1 lapis
    // verifikasi otomatis yang tadinya jalan tiap release build, jadi beda dari lever Batch 62
    // yang sepenuhnya tanpa efek samping. Catatan jujur, bukan disembunyikan: `./gradlew lint`/
    // `lintRelease` tetap bisa dijalankan manual kapan pun kalau perlu cek fatal-lint issues;
    // ini cuma melepas pengait OTOMATISnya dari tiap assembleRelease di CI.
    lint {
        checkReleaseBuilds = false
        // Batch 531 — lintDebug FOKUS & NON-BLOCKING (menggantikan abortOnError/warningsAsErrors
        // Batch 525 + baseline Batch 530). checkReleaseBuilds=false (Batch 76) TIDAK diubah ->
        // lintVitalRelease tetap lepas dari assembleRelease, jalur rilis utuh; lintDebug hanya
        // jalan lewat `gradle lintDebug` (job CI static-analysis + hook opt-in).
        abortOnError = false
        warningsAsErrors = false
        // Batch 753 — `ignoreTestSources` (AGP 7.1+, `com.android.build.api.dsl.Lint`; dokumentasi: "selalu melewati analisis
        // tes"): lint tidak lagi menganalisis sumber tes. Whitelist `checkOnly` di bawah = 8 isu kode produksi (tak satu pun
        // isu khusus tes), jadi tak ada temuan yang hilang; yang gugur = tugas `lintAnalyzeDebugUnitTest` (29,8 dtk) dan
        // `lintAnalyzeDebugAndroidTest` (14,1 dtk) pada run #175 (Batch 749 poin F). `lint-results-debug.xml` tetap terbentuk.
        ignoreTestSources = true
        // WHITELIST: hanya isu yang nyata, terlihat di laporan, dan punya perbaikan lokal di
        // source. Sisa 159 dari 194 temuan lama sengaja TIDAK dijalankan: UseKtx/KtxExtensionAvailable
        // (gaya), GradleDependency/NewerVersionAvailable (nag versi), HardcodedText/ContentDescription/
        // ModifierParameter/ComposableNaming (gaya/i18n), UnsafeOptInUsageError (24, stabilitas API
        // media3), ikon launcher, serta kebijakan/false positive (BatteryLife, ExportedService, StaticFieldLeak).
        // Batch 533 — juga dikeluarkan (terlihat di laporan tapi false positive, tak ada perbaikan nyata):
        // Recycle (10; semua kursor/stream sudah `?.use { }`, lint tak mengenalinya) dan
        // StartActivityAndCollapseDeprecated (1; cabang API<34 BubbleTileService sudah dijaga).
        // Baseline TIDAK dipakai: baseline menyembunyikan temuan, bertentangan dengan "bisa diamati".
        checkOnly.addAll(
            listOf(
                "WrongConstant",
                "NewApi",
                "MissingPermission",
                "AutoboxingStateCreation",
                "UseOfNonLambdaOffsetOverload",
                "ConfigurationScreenWidthHeight",
                "ConstantLocale",
                "NonObservableLocale"
            )
        )
    }

    // The unit tests under src/test are plain JVM tests (no Robolectric, no emulator) — any
    // Android SDK call they happen to touch (e.g. Uri.parse while building a test fixture)
    // would otherwise throw "not mocked" instead of just returning a harmless default.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Batch 251 — pengganti `android{kotlinOptions{}}` lama (Kotlin 2.x compilerOptions DSL,
// `jvmTarget`/`freeCompilerArgs` string lama jadi hard error di Kotlin 2.4.10). Isi/opt-in
// PERSIS sama, cuma pindah lokasi + syntax: `jvmTarget` string → `JvmTarget` enum,
// `freeCompilerArgs +=` → `.addAll(...)`.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            // Batch 20: see app/compose_stability_config.conf for why this exists.
            "-P",
            "plugin:androidx.compose.compiler.plugins.kotlin:stabilityConfigurationPath=" +
                "${project.projectDir}/compose_stability_config.conf"
        )
    }
}

// Batch 531 — detekt FOKUS & NON-BLOCKING (menggantikan rancangan ketat Batch 525): hanya aturan
// yang temuannya bisa diamati + diperbaiki (lihat config/detekt/detekt.yml). `ignoreFailures = true`
// = temuan tetap tercatat di laporan tapi task TIDAK gagal. `autoCorrect = false`: detekt tidak
// lagi menulis ulang source (perbaikan di runner tak pernah masuk repo). Tanpa baseline (menyembunyikan
// temuan). Task `detekt` polos (TANPA type resolution): detektDebug/detektMain akan membaca classpath
// Kotlin 2.4.10 dgn compiler 2.0.21 milik detekt 1.23.8 -> tidak dipakai. `check` otomatis ikut
// menjalankan detekt, tapi CI rilis (`testDebugUnitTest assembleRelease`) TIDAK bergantung ke
// `check` -> jalur rilis tidak tersentuh.
detekt {
    toolVersion = "1.23.8"
    buildUponDefaultConfig = true
    allRules = false
    parallel = true
    ignoreFailures = true
    autoCorrect = false
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

// Resep resmi detekt (docs "Gradle > Dependencies"): detekt erat dgn versi compiler Kotlin-nya.
// Pin HANYA konfigurasi detekt/detektPlugins ke 2.0.21 (versi build detekt 1.23.8); compile app
// tetap Kotlin 2.4.10 — konfigurasi compileClasspath/kotlin plugin TIDAK disentuh.
configurations.matching { it.name == "detekt" || it.name == "detektPlugins" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.0.21")
        }
    }
}

// Batch 570 — SpotBugs (laporan SARIF) OPT-IN utk `.github/workflows/android-artifact.yml`: hanya aktif
// bila `-Psonix.spotbugs=true`. Tanpa flag itu, plugin/dependency/task SpotBugs TIDAK dimuat sama sekali ->
// `build.yml` (`testReleaseUnitTest assembleRelease`) tak tersentuh. Isi + alasan: config/spotbugs/spotbugs.gradle.kts.
if (providers.gradleProperty("sonix.spotbugs").isPresent) {
    apply(from = rootProject.file("config/spotbugs/spotbugs.gradle.kts"))
}

// NOTE: output APK renaming is handled in .github/workflows/build.yml (the "Rename APK to
// match version" step), not here — doing it in both places would make the workflow's `cp`
// step fail looking for a file this block already renamed out from under it.

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    // Release Downloader Spec — satu-satunya dependency jaringan di proyek ini, dipakai
    // UpdateDownloader/GitHubReleaseChecker (Settings → Lanjutan → Cek Update). Okio (streaming
    // sink chunk-by-chunk) sudah ikut sebagai transitive dependency OkHttp, tidak perlu baris
    // terpisah.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    // Batch 20: lifecycle-aware state collection (collectAsStateWithLifecycle) so Compose
    // stops collecting StateFlows while the app is backgrounded, instead of collectAsState()
    // which keeps collecting regardless of lifecycle state.
    // Batch 23: 2.8.1 has a confirmed upstream bug (fixed in 2.8.2, aosp/3105647 b/336842920)
    // where collectAsStateWithLifecycle() throws "CompositionLocal LocalLifecycleOwner not
    // present" when paired with Compose UI 1.6.x (which is what compose-bom 2024.05.00 below
    // resolves to) — crashed on every single launch since Batch 20 first called it. All 3
    // lifecycle-* artifacts above bumped together to 2.8.2 to stay consistent.
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    // Batch 20: stable, structurally-comparable collections for favoriteIds/selectedIds so
    // Compose can skip recomposing the library list when neither actually changed, instead of
    // treating plain Set<Long> as always-unstable and recomposing every visible row on any
    // unrelated recomposition (e.g. playback position ticking every second).
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.7")

    // Batch 291 — bump 2024.05.00 → 2026.04.01 (Compose 1.11). Alasan: butuh
    // `androidx.compose.ui.graphics.layer.GraphicsLayer` (capture+`RenderEffect` blur asli,
    // roadmap Liquid Glass §3b Opsi A) — API ini baru stabil sejak Compose 1.7 (BOM
    // 2024.09.00+), 2024.05.00 belum punya. SENGAJA BUKAN BOM terbaru 2026.08.00 (Compose
    // 1.12, dicek web_search Agustus 2026): versi itu memaksa compileSdk 37 + AGP minimum
    // 9.1.1 — migrasi AGP 9.x itu BREAKING (hapus DSL lama BaseExtension/AppExtension total,
    // wajib Gradle 9.1.0+, kompatibilitas plugin Kotlin beda) — resiko besar di luar scope
    // (task ini cuma butuh 1 API baru, bukan alasan migrasi toolchain penuh). Rule #3
    // "prioritas mutakhir" tetap dipatuhi (2026.04.01 masih rilis April 2026, jauh lebih baru
    // dari 2024.05.00 lama) TANPA melanggar STABILITY > Speed yang levelnya di atasnya.
    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Batch 295 — LIQUID_GLASS_BLUR_ENGINE_DESIGN.md §1/§3a/§4, fase 5 langkah 1 ("fondasi
    // plumbing"). 1.7.2 dipilih SENGAJA BUKAN versi 2.0.0-alphaXX yang lebih baru (dicek
    // web_search Agustus 2026, alpha05 ada di Maven Central, rilis modul aktif s/d 21 Agu
    // 2026) — 1.7.2 adalah tag "Latest" resmi (non-prerelease) di GitHub releases, API-nya
    // flat/simpel (hazeSource+hazeEffect, properti blur langsung di lambda), SEDANGKAN linimasa
    // 2.x masih alpha (5 rilis alpha dalam ~4 bulan, tiap rilis eksplisit "Breaking Changes" di
    // changelog-nya sendiri, termasuk split modul wajib haze+haze-blur & API blur dibungkus
    // blurEffect{} baru). Fase ini ("fondasi plumbing") jadi pijakan SEMUA sub-langkah blur
    // berikutnya (2-5) — STABILITY > Speed (Core Protocol, di atas rule #3 "prioritas
    // mutakhir") menang: pijakan awal pakai API yang breaking-change-nya sudah selesai
    // (tag stabil), bukan API yang masih berpotensi berubah lagi sebelum sub-langkah 2 sempat
    // jalan. haze-materials (prebuilt HazeStyle) TIDAK ditambahkan — desain fase 5 pakai tint
    // LiquidGlassAccent yang SUDAH ADA di frostedGlass(), bukan style bawaan Haze.
    implementation("dev.chrisbanes.haze:haze:1.7.2")

    // Batch 494: bump 1.3.1 -> 1.10.1 (latest stable per developer.android.com, dicek
    // web_search; 1.11.0-alpha01 di alpha channel, TIDAK dipakai — kebijakan project stable-only).
    // Instruksi eksplisit user: unlock Gap #2 (previous-3-detik, setMaxSeekToPreviousPositionMs,
    // reverted Batch 493 krn Unresolved reference di 1.3.1). Scope MURNI version string, 0 source
    // Kotlin disentuh batch ini (re-add API Gap #2 BELUM dieksekusi — tunggu instruksi terpisah).
    implementation("androidx.media3:media3-exoplayer:1.10.1")
    implementation("androidx.media3:media3-session:1.10.1")
    implementation("androidx.media3:media3-common:1.10.1")

    // Batch 426 (correction, was 3.6.2 in Batch 425): CI build FAILED — checkDebugAarMetadata,
    // 3.4.0+ transitively requires Compose Foundation/Animation/UI 1.12.0 -> compileSdk 37 +
    // AGP 9.1.0, this project is locked compileSdk 36 / AGP 8.13.0 (PROJECT_STATE.md, AGP 9.x
    // migration blocked). Pinned 3.3.0 — its own README/POM targets compileSdk 36, last version
    // before that transitive bump. Same io.coil-kt.coil3 namespace/API used in the 3 migrated
    // files (Batch 425) — 0 source changed, version string only.
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    implementation("androidx.palette:palette:1.0.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.7.1")

    // Batch 28: replaces full com.google.guava:guava (only ever used here for ListenableFuture/
    // SettableFuture/MoreExecutors.directExecutor() to satisfy Media3's session-callback API
    // surface, which returns ListenableFuture). concurrent-futures pulls in just the tiny
    // com.google.guava:listenablefuture:1.0 interface shim, not the full Guava jar — same
    // ListenableFuture type, none of the rest of Guava's collections/cache/etc. weight.
    implementation("androidx.concurrent:concurrent-futures:1.3.0")

    // Pure-JVM unit tests only (src/test) — no Robolectric/instrumentation, so these run in
    // seconds with no emulator and are cheap enough to actually get written and kept up to date.
    testImplementation("junit:junit:4.13.2")
    // Uri.parse() (and any other android.net.Uri call) returns null under isReturnDefaultValues
    // = true, not a harmless placeholder — assigning that to Song's non-null `uri: Uri` field
    // throws a NullPointerException. mockito-core's mock(Uri::class.java) builds a real Uri
    // instance via bytecode proxying instead of calling into the stubbed platform class, so
    // test fixtures that need *a* Uri (without caring what it resolves to) can get one safely.
    testImplementation("org.mockito:mockito-core:5.12.0")
    // Batch 570 — ArchUnit (aturan arsitektur) utk app/src/test/.../ArchitectureTest.kt. `archunit` inti, BUKAN
    // `archunit-junit5`: tes proyek ini JUnit 4 (junit:junit di atas). 1.4.2 = rilis stabil terbaru
    // (18 Apr 2026; dicek web_search Okt 2026). Tes-nya dilewati kecuali env SONIX_ARCH_REPORT=1 (hanya
    // android-artifact.yml) -> `build.yml` hanya menanggung resolusi dependency ini, tanpa analisis.
    testImplementation("com.tngtech.archunit:archunit:1.4.2")

    // Batch 103 (Gap List #2) — src/androidTest, BEDA dari src/test di atas: ini jalan di
    // device/emulator sungguhan (bukan pure-JVM), lewat `./gradlew connectedAndroidTest` atau
    // job CI baru "instrumentation-tests" di .github/workflows/build.yml (emulator, job
    // TERPISAH dari job release `build` — release tidak pernah ikut gagal kalau job ini
    // flaky/lambat). Baru ditambah sekarang justru karena kebutuhannya sudah ada: menguji
    // MediaController sungguhan bicara ke PlaybackService sungguhan (play/pause/seek/skip/
    // repeat/shuffle) butuh Android runtime beneran, bukan sesuatu yang bisa disimulasikan
    // pure-JVM seperti test di atas.
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.1")
    androidTestImplementation("androidx.test:core:1.6.1")

    // Batch 243 — Lyrics offline-first (cache Room). room-ktx bawa Flow/suspend DAO support.
    // Ver 2.6.1 = stabil terbaru per KSP 1.9.24 pairing di atas.
    // Batch 252 — bump 2.6.1→2.8.4. Trigger: build FAILED (`log_fail_258.zip`), `[ksp]
    // java.lang.IllegalStateException: unexpected jvm signature V` — bug KSP2 kompatibilitas
    // KNOWN (dicek `web_search`, google/ksp#2957 & #2177) saat KSP2 (Kotlin 2.0+, aktif sejak
    // Batch 250) proses Room DAO suspend function return Unit dgn Room versi lama (2.6.1). Fix
    // resmi: bump Room ke versi yg sudah patch kompatibilitas KSP2 ini (2.7.0+) — pilih 2.8.4
    // (latest stable Room 2.x per Agustus 2026, line 2.x sekarang maintenance-mode setelah Room
    // 3.0 rilis alpha Maret 2026; Room 3.0 SENGAJA TIDAK dipilih — breaking rewrite total,
    // artifact/API beda semua, jauh di luar scope 1-task bug fix ini).
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    // Batch 244 — Lyrics offline-first 2/4. Retrofit2 + converter-gson buat LRCLIB API.
    // okhttp3 sudah ada (UpdateDownloader/GitHubReleaseChecker) — Retrofit numpang instance
    // client yg sama pattern (timeout eksplisit), bukan dependency baru buat http-nya sendiri.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Batch 628 — Shizuku (RikkaApps): akses shell (dumpsys / pm grant) tanpa adb-PC setelah Shizuku berjalan.
    // Permintaan eksplisit user ("kenapa tidak terintegrasi dengan Shizuku"). 13.1.5 = rilis terakhir seri 13.x
    // (versi diambil dari ingatan, BELUM dicek di Maven Central dari sandbox tanpa jaringan: bila Gradle gagal
    // me-resolve, baca pesan galat run CI dan koreksi versinya).
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
