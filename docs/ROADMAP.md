# Roadmap

[← README](../README.md) · [Indeks dokumen](README.md)

## Belum selesai / dalam pengerjaan

- Tag Editor (Edit Info Lagu) baru menulis MP3/ID3v2.3 untuk lagu MediaStore — FLAC/OGG/M4A/WMA belum didukung (masing-masing format biner beda total, butuh writer terpisah per format), dan lagu dari folder tambahan (SAF) juga belum bisa diedit (folder tambahan cuma diberi izin baca saat ditambahkan, belum ada alur minta izin tulis). Kedua batasan ini ditampilkan langsung ke user lewat pesan di sheet edit, bukan gagal diam-diam
- Gradle Wrapper (`gradlew`/`gradle/wrapper/gradle-wrapper.jar`) belum ada — jar biner itu perlu di-generate lewat `gradle wrapper` (butuh Gradle terpasang) atau diunduh, keduanya tidak tersedia dari lingkungan kerja yang dipakai mengembangkan proyek ini; CI pakai `gradle` dari `setup-gradle@v3` sebagai workaround
- Lint sebagai quality gate rilis (`checkReleaseBuilds`) masih dimatikan — mengaktifkannya butuh baseline lint sungguhan dari `gradle lint` (butuh Android SDK/Gradle terpasang) supaya tidak asal menyalakan gate atas warning yang belum pernah dilihat. **Batch 525**: `detekt` (1.23.8, `config/detekt/detekt.yml`) + `lintDebug` ditambahkan lewat job CI terpisah `static-analysis` (tidak memblokir publish APK) dan hook opt-in `.githooks/pre-commit`. **Batch 531**: diubah jadi FOKUS & NON-BLOCKING (instruksi user) — hanya aturan yang temuannya bisa diamati + diperbaiki: detekt = potential-bugs/exceptions/empty-blocks/performance/coroutines (ktlint-formatting, complexity, style, naming, comments dimatikan; `ignoreFailures = true`, `autoCorrect = false`), lint = whitelist `checkOnly` di `app/build.gradle.kts` (`abortOnError`/`warningsAsErrors` = false). Tanpa baseline (baseline menyembunyikan temuan): `.github/workflows/baseline.yml` + 2 file baseline Batch 528-530 dihapus. Gate rilis `checkReleaseBuilds` tetap dimatikan. **Batch 533**: whitelist dipangkas lagi ke temuan yang benar-benar bisa diperbaiki (detekt: `SwallowedException` + `SpreadOperator` dimatikan; lint `checkOnly` 10 -> 8 ID, `Recycle` + `StartActivityAndCollapseDeprecated` keluar karena false positive) dan 3 temuan lint nyata diperbaiki (`RingtoneEncoder`, `LockScreen`, `EqualizerSheet`). **Batch 534**: `ConstantLocale` 3 situs diperbaiki (`BackupManager`, `AppLogger` -> `Locale.ROOT`) + `AutoboxingStateCreation` tahap 1 (5 situs Float di `AlbumArtHero`, `PlaylistScreen`, `QueueSheet` -> `mutableFloatStateOf`); sisa Autoboxing 6 file dikerjakan bertahap (CI #511 hijau: detekt 0, lint 13). **Batch 535**: `AutoboxingStateCreation` tahap 2 (7 situs Int/Long di `LibraryScreen`, `LockScreen`, `VaultSheet`, `SmartPlaylistScreen`, `RingtoneCutterSheet` -> `mutableIntStateOf`/`mutableLongStateOf`); sisa 3 situs di `NowPlayingScreen` (CI #512 hijau: detekt 0, lint 6). **Batch 536**: `AutoboxingStateCreation` tahap 3 (3 situs di `NowPlayingScreen` -> `mutableIntStateOf`/`mutableFloatStateOf`); opsi D tuntas, sisa static analysis hanya `ConfigurationScreenWidthHeight` 3 **Batch 537**: T11 — 9 flag dialog/sheet ringan di `NowPlayingScreen` pakai `rememberSaveable` (tahan rotasi; Equalizer/Visualizer/Edit Info/Ringtone sengaja tidak) + hemat baterai: loop posisi `PlayerViewModel` melambat 1 dtk -> 5 dtk saat dijeda/UI tak terlihat (dibangunkan seketika oleh event player), capture Visualizer berhenti saat app ke background/rotasi. Belum diverifikasi CI. **Batch 538**: T11 lanjutan — tab/pencarian/seleksi/flag sheet ringan di `LibraryScreen` pakai `rememberSaveable` (`selectedIds` lewat `Saver`): tahan rotasi dan juga bertahan saat pindah tab bawah. Batch 537 terverifikasi CI #514 (kompilasi). Belum diverifikasi CI untuk 538. **Batch 539**: lint `ConfigurationScreenWidthHeight` 3 -> 2 (prediksi offline): `WindowAdaptive.kt` membaca lebar jendela dari `LocalWindowInfo.containerDpSize` (breakpoint 600/840 sama); 2 titik `NowPlayingScreen` sengaja ditahan (dipakai sebagai ruang tersedia, butuh ukuran terukur — bukan swap 1:1). Belum diverifikasi CI untuk 538 + 539. **Batch 540**: pangkas waktu CI — job `build` menjalankan `testReleaseUnitTest assembleRelease` (menggantikan `testDebugUnitTest` yang disebut di atas; varian debug tak lagi dikompilasi di job itu), configuration-cache + step cache-nya dimatikan (tak terbukti efektif, entri bisa memuat secret signing), dan `ci_report_<run>/INDEX.txt` kini memuat blok "DURASI CI" (durasi job + 5 step terlama). Terverifikasi CI #517 untuk 538-540 (build hijau, detekt 0, lint 2). **Batch 541**: `ci_report_<run>/INDEX.txt` memisahkan "WAKTU BUILD NYATA" (job `build`: jalur APK rilis) dari "JALUR LAPORAN" (instrumentation-tests, static-analysis) — keduanya tak lagi dijumlahkan jadi satu angka. Run #517: build 286s (Gradle 259s); jalur laporan 432s.
- Shared-element transition sungguhan (mini player → Now Playing sebagai satu elemen visual) belum ada — versi sekarang pakai animasi scale-in sebagai pendekatan yang lebih aman (lihat catatan di riwayat commit); butuh bump Compose BOM dari 2024.05.00
- Pull-to-refresh gesture di Library belum ada (cuma tombol manual + auto-refresh saat resume/ContentObserver) — API pull-to-refresh Material3 yang simpel baru stabil di versi Compose BOM lebih baru; naikkan BOM berisiko ke komponen lain yang sudah jalan
- Ekstraksi penuh string hardcode ke `strings.xml` (untuk i18n) belum dikerjakan — 339 string literal tersebar di banyak file (Batch 54 audit), refactor mekanis sebesar itu belum aman dikerjakan tanpa akses compiler untuk verifikasi
- Migrasi ~340 literal `.dp` non-radius (padding/size/offset/blur) ke token spacing terpusat belum dikerjakan — mayoritas one-off/context-specific, beda dari corner-radius yang sudah disentralisasi ke `Spacing.kt`/`Radius` sejak Batch 54; risiko sweep besar tanpa compiler sama seperti poin string di atas
- Belum pernah diuji di perangkat fisik sungguhan oleh siapa pun selain lewat deskripsi/screenshot — termasuk hasil build release dengan minify yang baru aktif sejak Batch 7

## Rencana v2 (belum dibuat)

- **Redesign identitas visual terinspirasi CONVX ("Liquid Glass")** — arah baru sejak Batch 278,
  tema ke-5 aktif. Shape/typography sendiri (fase 1-4) final. **Blur asli via Haze
  (`hazeSource`/`hazeEffect`) DIMATIKAN PERMANEN app-wide sejak Batch 329.** Setelah blur genuinely
  aktif di 17/17 `ModalBottomSheet` (Batch 324) & dikonfirmasi visual user (Batch 325), device
  sungguhan justru melaporkan musik stuttering + lag/glitch swipe sheet "Kontrol Lanjutan"; root
  cause: resample GPU per-frame dari blur asli + `MiniPlayerBar` yang SELALU tervisible selama
  musik main — persis risiko yang sudah diperingatkan sejak param `blurRadius` pertama ditambah
  (Batch 296). Sesuai `STABILITY > Speed`, fase 5/5 blur DITUTUP dengan keputusan final: kembali
  ke tint solid opaque (`liquidGlassAlpha` 0.85f gelap / 0.90f terang — fallback yang sama persis
  sudah pernah tervalidasi Batch 311-324), bukan blur. Identitas Liquid Glass sekarang murni
  tint+edge-glow seperti 4 tema lain, TANPA blur asli — final, bukan lagi kandidat tuning
  lanjutan. Detail: `PROJECT_STATE.md` Batch 329, `docs/archive/ROADMAP_LIQUID_GLASS_REDESIGN.md`,
  `docs/archive/LIQUID_GLASS_BLUR_ENGINE_DESIGN.md`.
- **Animasi dekoratif hanya di Now Playing (Batch 784)** — latar yang bergerak terus (kedip bintang + meteor tema Space, aliran warna
  tema Aurora, pita pindai + jejak osiloskop tema Phosphor CRT [Batch 785]) hanya hidup saat layar Now Playing tampil DAN lagu diputar; Beranda/Library/Pengaturan/sheet dan saat jeda tampil statis
  (beku di bingkai terakhir, lanjut mulus saat hidup lagi). Gerbang tunggal: `util/AmbientMotion.kt`; animasi baru wajib lewat gerbang ini.
- **Tema ke-6 "Aurora"** — arah baru sejak Batch 306, permintaan user eksplisit "100% ide sendiri,
  tanpa contek gaya desain visual apapun manapun". Mekanisme orisinal: warna gradien ambient yang
  mengalir pelan (animated hue-shift antar hijau→teal→ungu→magenta, terinspirasi spektrum aurora
  borealis asli), berbeda total dari mekanisme 5 tema lain (bukan shadow/bevel, bukan blur, bukan
  artefak retro). Terkunci **gelap permanen** (pola sama Calm Retro). **Fase 4/N** (Batch 309) —
  `AuroraShapes` terpasang, mekanisme asimetris PERTAMA di project ini (2 sudut diagonal lebih
  membulat mengikuti arah alir gradien `auroraGlow()`, bukan rounded-rect seragam seperti 5 tema
  lain) — dengan itu color (Batch 307) + typography (Batch 308, bobot Light/Normal paling ringan
  dari 6 identitas) + shape (Batch 309) sudah 100% murni sendiri, 0 lagi fallback ke identitas
  lain. **Fase 5/N selesai** (Batch 310) — rim-glow per-panel (sebelumnya ditunda sejak Batch 306)
  akhirnya di-wiring app-wide lewat `frostedGlass()`: MiniPlayerBar, panel NowPlaying, tiap bottom
  sheet, dan card Home/Library sekarang punya rim ber-gradasi 4 warna Aurora di tepinya. **Fase
  6/N — Batch 326 mencoba ANIMATED (1 phase float dibagi via `LocalAuroraPhase`), TAPI
  **DIREVERT Batch 328**: user device sungguhan lapor musik stuttering + lag/glitch swipe sheet
  "Kontrol Lanjutan" — berbagi 1 `rememberInfiniteTransition` tetap memicu recomposition tiap
  frame di semua panel (termasuk `MiniPlayerBar` yang selalu tervisible selama musik main).
  Rim-glow kini **statis permanen** (bukan lagi kandidat animasi — keputusan final, proyek masuk
  fase discontinued). **Batch 327** — user device sungguhan: rim-glow "terlalu tipis, hampir tak
  kasat mata"; alpha puncaknya dinaikkan ke token baru `AuroraRimGlowAlpha` (0.44f, terpisah dari
  `AuroraGlowAlpha` 0.34f milik ambient wash yang tidak dikeluhkan/tidak disentuh) — nilai ini
  TETAP dipakai statis pasca-revert Batch 328. **Dengan
  ini cakupan Aurora yang dikonfirmasi user Batch 306 (ambient background bergerak + rim-glow
  per-panel statis-terang) SELESAI**, di atas color+typography+shape yang sudah lengkap
  sejak Batch 309.
  Detail & urutan fase di `PROJECT_STATE.md`/`CHANGELOG.md` Batch 306-310, 326-328.
- Shared-element transition mini player ↔ Now Playing (butuh bump versi Compose)
