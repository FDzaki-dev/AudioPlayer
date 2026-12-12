// Batch 570 — SpotBugs (laporan SARIF) untuk workflow `.github/workflows/android-artifact.yml`.
// OPT-IN: berkas ini HANYA di-apply bila `-Psonix.spotbugs=true` (blok `if` di app/build.gradle.kts).
// Build normal (`build.yml`: `testReleaseUnitTest assembleRelease`) TIDAK memuat plugin/dependency/
// skrip ini sama sekali -> jalur rilis tidak tersentuh.
//
// Beda dari contoh `github-claude-artifact.md` (dan alasannya):
//  - Plugin `com.github.spotbugs` hanya membuat task untuk proyek `java`; bagian "Apply to Android
//    project" di README resminya masih "TBU". Task `spotbugsDebug` (Batch 749; dulu `spotbugsRelease`) TIDAK ADA di proyek
//    Android, jadi `tasks.named<SpotBugsTask>("spotbugsDebug")` gagal saat configuration dan merusak SELURUH build.
//    Di sini dipakai plugin dasar `com.github.spotbugs-base` + task didaftarkan manual (cara yang
//    disebut README resmi: "apply the base plugin instead").
//  - Versi plugin dipin 6.5.6 (SpotBugs 4.10.2 bawaan; rilis 10 Jun 2026 = >14 hari, stable).
//  - Tanpa `auxClassPaths`: classpath compile Android (AAR) tak bisa dipakai SpotBugs apa adanya;
//    SpotBugs tetap jalan, hanya mencatat "classes needed for analysis were missing" (presisi turun).
// Batch 749 — varian DEBUG (bukan release): `android-artifact.yml` kini mengompilasi Kotlin/KSP SEKALI (debug) untuk tes unit, detekt/lintDebug
// dan SpotBugs; dulu SpotBugs memaksa `compileReleaseKotlin` + `kspReleaseKotlin` (±68 dtk, run #175) di samping kompilasi debug milik lint.
// Kelas Kotlin/Java debug = sumber yang sama dengan release (beda hanya `BuildConfig`); jalur rilis dikompilasi + diuji `build.yml`.
// Jalankan lokal: gradle spotbugsDebug -Psonix.spotbugs=true  ->  app/build/reports/spotbugs/spotbugs.sarif
import com.github.spotbugs.snom.SpotBugsBasePlugin
import com.github.spotbugs.snom.SpotBugsTask

buildscript {
    repositories { gradlePluginPortal() }
    dependencies {
        classpath("com.github.spotbugs-base:com.github.spotbugs-base.gradle.plugin:6.5.6")
    }
}

// Batch 572: `apply(plugin = "com.github.spotbugs-base")` GAGAL di run #2 ("Plugin with id ... not found", baris 25):
// id plugin dicari di scope proyek, bukan di classpath `buildscript` skrip terapan ini. Dipakai apply per KELAS
// (SpotBugsBasePlugin = `Plugin<Project>` pada dokumentasi resmi plugin) -> tak lewat pencarian id.
apply<SpotBugsBasePlugin>()

// Kelas hasil kompilasi varian debug (Kotlin = tmp/kotlin-classes, Java = intermediates/javac).
val sonixKotlinClasses = layout.buildDirectory.dir("tmp/kotlin-classes/debug").get().asFile
val sonixJavaClasses =
    layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes").get().asFile

tasks.register<SpotBugsTask>("spotbugsDebug") {
    group = "verification"
    description = "SpotBugs (laporan SARIF) atas kelas varian debug; NON-BLOCKING."
    dependsOn("compileDebugKotlin", "compileDebugJavaWithJavac")
    classes = fileTree(sonixKotlinClasses) { include("**/*.class") } +
        fileTree(sonixJavaClasses) { include("**/*.class") }
    sourceDirs.setFrom(file("src/main/java"))
    // Batch 574 — saring NOISE bytecode Kotlin/Compose di sumber (alasan per rule: config/spotbugs/exclude.xml).
    excludeFilter.set(rootProject.file("config/spotbugs/exclude.xml"))
    // Temuan tetap tercatat di laporan tapi task TIDAK gagal (selaras detekt: ignoreFailures = true).
    ignoreFailures = true
    reports.create("sarif") {
        required.set(true)
        outputLocation.set(layout.buildDirectory.file("reports/spotbugs/spotbugs.sarif"))
    }
}
