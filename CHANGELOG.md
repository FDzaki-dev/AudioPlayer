# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 852 — Tab dirombak ke HorizontalPager
- Beranda/Perpustakaan/Pengaturan menjadi tiga halaman pager: mengikuti jari, menetap dengan pegas lembut; pil bilah mengikuti posisi halaman.
- Menggantikan navigasi per-rute, geser manual, dan masker pemulihan tab (`restoreTarget`/`barRoute` + tesnya dihapus).
- Kembali sistem dari tab lain menuju Beranda.
- NOT VERIFIED: kompilasi/tes CI v849-852, rasa geser di perangkat.

## Batch 851 — Transisi tab geser + gulir ke lagu tanpa patah
- Pindah tab (usap/ketuk): dua halaman bergeser searah, menggantikan pudar yang menumpuk.
- "Ke lagu diputar": lompat ke 8 baris sebelum tujuan, lalu meluncur; lagu berhenti di sepertiga atas.
- Belum ada: halaman mengikuti jari selama usap (perlu HorizontalPager).
- NOT VERIFIED: kompilasi/tes CI v849-851, kehalusan di perangkat.

## Batch 850 — Gulir halus + muat perpustakaan lebih ringan
- "Ke lagu diputar" kini menggulir beranimasi.
- Genre dibaca dari kolom MediaStore dalam query utama (sebelumnya 1 query per genre tiap pindai).
- Muat pertama: lagu MediaStore tampil sebelum folder tambahan selesai dipindai.
- NOT VERIFIED: kompilasi/tes CI v849-850, waktu muat di perangkat (belum diukur).

## Batch 849 — Tombol ke lagu yang diputar
- Daftar Lagu/Favorit: tombol "Ke lagu diputar" muncul saat baris lagu aktif di luar layar; ketuk untuk melompat. Tersembunyi saat mode pilih.
- Deprecation Gradle (AGP, detekt) ditunda atas pilihan user.
- NOT VERIFIED: kompilasi/tes CI v849, tampilan di perangkat.

## Batch 848 — Lacak sumber deprecation
- CI v847 (run #273): semua pemeriksaan lulus termasuk detektDebug; 3 baris deprecation Gradle.
- assembleDebug memakai `org.gradle.deprecation.trace=true`; laporan memuat frame pemanggil. Kode aplikasi tidak berubah.
- NOT VERIFIED: keluaran di CI v848.

## Batch 847 — Crash detektDebug
- Akar (run #272): rule `IgnoredReturnValue` detekt 1.23.8 NPE di `findPackage`; rule dimatikan. Kode aplikasi tidak berubah.
- NOT VERIFIED: detektDebug di CI v847.

## Batch 846 — Diagnostik crash detektDebug
- CI v845 (run #271): 772 tes, ArchUnit, SpotBugs, detekt, lint, assemble lulus; detektDebug crash (NPE pada EngineInstrumentationPanel.kt).
- detektDebug dijalankan dengan `--stacktrace`; laporan memuat rantai `Caused by`. NPE belum diperbaiki; kode aplikasi tidak berubah.
- NOT VERIFIED: keluaran di CI.

## Batch 845 — Ubin tema tak tersamarkan
- Semua ubin engine (skema gelap): muka timbul lebih terang, garis tepi lebih terang, bibir bawah 2dp.
- Pemilih tema: yang terpilih cekung, sisanya timbul.
- Klein Brutalist sebagai tema aktif tidak diubah. NOT VERIFIED: kompilasi/CI v845, tampilan di perangkat.

## Batch 844 — Elevasi ubin kartu dinaikkan
- Kedalaman 3/4/5dp -> 4/6/7dp; tombol aksen maks 6dp; dock Library diberi ruang.
- NOT VERIFIED: kompilasi/CI v844, tampilan di perangkat.

## Batch 843 — Ubin timbul vs cekung lebih tegas
- Timbul: dinding 3-4dp, sorot atas 2dp, garis tepi terang.
- Cekung/terpilih: bayangan dalam 5dp, garis tepi diredupkan.
- Klein Brutalist tidak diubah. NOT VERIFIED: kompilasi/CI v843, tampilan di perangkat.

## Batch 842 — Adaptasi spesifikasi Relief Engine v2
- Tangga dinding 3 tingkat + bibir pengunci; rim/dasar/rongga mengikuti kontras spesifikasi.
- Pahatan, ekstrusi, dan geser tekan lurus vertikal (X = 0); garis tepi 1dp pada skema gelap.
- Belum diadaptasi: alur pahat dan relief teks (belum ada pemakai); Klein Brutalist memakai mesinnya sendiri.
- NOT VERIFIED: kompilasi/CI v842, tampilan di perangkat.

## Batch 841 — Audit kebocoran gesture
- Ditutup: rel A-Z dan pegangan urut ulang playlist kini tak memicu swipe tab saat jari goyang mendatar.
- Penahan dipindah ke `ui/GestureGuard.kt`, dipakai bersama mini player.
- NOT VERIFIED: kompilasi/CI v841, gestur di perangkat.

## Batch 840 — Bingkai tile lurus + gestur mini player tak bocor
- Ekstrusi tile lurus ke bawah (tak lagi miring); rel kiri Neumorphism hanya pada tile aktif.
- Sudut wadah dock Library konsentris dengan tile.
- Klein Brutalist (bayangan miring bawaan tema) tidak diubah.
- Gerak mendatar di mini player tak lagi memicu swipe tab/bilah navigasi.
- NOT VERIFIED: kompilasi/CI v840, tampilan dan gestur di perangkat.

## Batch 839 — Jangkar mini player + pengaman dismiss
- Mini player menempel ke jangkar bawah/tengah/atas, dengan pegangan geser.
- Dismiss hanya untuk geser mendatar (|x| > 2|y|) sejauh 45% lebar bar.
- NOT VERIFIED: kompilasi/CI v839, gestur di perangkat.

## Batch 838 — Mini player mengambang + Panduan
- Mini player melayang di atas isi layar, bisa digeser atas-bawah.
- Pengaturan > Panduan SONIX: panduan fitur dan tombol menampilkan lagi tips.
- NOT VERIFIED: kompilasi/CI v838, gestur dan tampilan di perangkat.

## Batch 837 — Bilah posisi real-time + poles Library
- Tick posisi 1 dtk -> 250 ms (simpan state tetap ~5 dtk).
- Geser posisi tak lagi ditarik balik oleh tick; angka waktu mengikuti jari.
- Waveform: bar belum terputar terlihat, isian kontinu sampai titik posisi.
- Library: kotak panel bergaris dibuang; petunjuk hanya di tab Lagu.
- NOT VERIFIED: kompilasi/CI v837, tampilan di perangkat.

## Batch 836 — Panggung Library dihapus
- Panggung v835 (sampul, judul, kontrol) memakan hampir separuh layar dan menggandakan mini player; dihapus.
- Daftar mengisi penuh di bawah kepala; baris Putar Semua/Acak kembali di tab Lagu.
- NOT VERIFIED: kompilasi/CI v836, tampilan di perangkat.

## Batch 835 — Susunan Library ala pemutar
- Kepala -> panggung (sampul, judul, artis, Acak/Putar/Favorit) -> panel daftar membulat -> dock.
- Panggung disembunyikan saat mencari, mode pilih, layar pendek, dan tab Favorit/Playlist/Pintar.
- NOT VERIFIED: kompilasi/CI v835, tampilan di perangkat.

## Batch 834 — Dock Library + temuan CI
- Kategori Library jadi dock di bawah daftar, segaya dock pemutar (ikon + label, centang pada yang aktif).
- SpotBugs NP pada panel instrumentasi diperbaiki.
- Panel engine dipisah ke `EngineInstrumentationPanel.kt` untuk mengisolasi NPE detektDebug (belum terbukti sembuh).
- NOT VERIFIED: kompilasi/CI v834, tampilan di perangkat.

## Batch 833 — Hiasan widget di semua ukuran
- Bulan, rasi bintang, dan ekualiser kini tampil juga di widget pendek (mengecil ke bantalan tepi).
- Dua temuan SpotBugs v832 ditangani.
- NOT VERIFIED: CI v833, tampilan di perangkat.

## Batch 832 — Dekorasi widget
- Sinar aurora vertikal, bulan sabit, rasi bintang, kilau, siluet gunung, bingkai ganda, ekualiser cermin; panel judul lebih tembus.
- NOT VERIFIED: kompilasi/CI v832, tampilan di perangkat.

## Batch 831 — Widget Aurora cosmic violet + panel lebih tenang
- Widget beranda: langit violet, tirai aurora, bintang, sampul warna asli, tombol kaca; huruf sans (skin CRT diganti).
- Panel Instrumentasi: label kecil tanpa garis tepi, baris INFO tanpa label, ringkasan diperkecil.
- detektDebug masih NPE pada PermissionEngineDashboard.kt (v830), belum diperbaiki.
- NOT VERIFIED: kompilasi/CI v831, tampilan widget dan panel di perangkat.

## Batch 830 — Badge vonis
- LULUS/GAGAL/INFO jadi badge berlatar dan bergaris tepi (hijau/merah/netral), bukan teks polos.
- NOT VERIFIED: CI v830, tampilan di perangkat.

## Batch 829 — Vonis LULUS/GAGAL + temuan CI v828
- Panel Instrumentasi: label LULUS/GAGAL/INFO per baris, ringkasan hasil, ambang APK/DEX 10 MB, resource 512 KB, heap 75%.
- Media session dicek lewat `MediaLibrarySession` (kelas yang dipakai), bukan hanya induknya.
- SpotBugs ICAST_IDIV_CAST_TO_DOUBLE diperbaiki; konstruksi tersangka NPE detektDebug diganti (hipotesis).
- Deprecation Gradle (3 baris) tidak diubah: diduga berasal dari AGP/plugin.
- NOT VERIFIED: CI v829, tampilan di perangkat.

## Batch 828 — Dashboard Perizinan + Instrumentasi Engine
- Pengaturan > Dashboard Perizinan: status tiap izin manifest, ketuk untuk membuka pengaturan sistem.
- Hub ke Instrumentasi Engine: isi APK (DEX, resource, native), runtime, dan keberadaan kelas engine setelah R8.
- NOT VERIFIED: kompilasi/CI v828, tampilan dan angka di perangkat.

## Batch 827 — Panel diam, polesan, bersih-bersih
- Panel bawah tak bisa ditarik/meregang (`StaticBottomSheet`); handle menutup dengan ketuk atau tarik.
- Potong Nada Dering: chip "Notifikasi" dan judul lagu tak lagi terpotong. Ikon Equalizer jadi Tune.
- Kode pasang via Shizuku yang mati + tesnya dihapus (Shizuku tetap dipakai untuk log diagnostik).
- NOT VERIFIED: CI v827, perilaku di perangkat.

## Batch 826 — Now Playing: dok utilitas + ubin Kontrol Lanjutan
- Baris tombol teks yang bergulir diganti dok 5 pintasan (Antrean kini satu ketuk).
- Kontrol Lanjutan: Antrean, Timer, Kecepatan, Equalizer jadi ubin 2x2 berstatus.
- SpotBugs ST_WRITE_TO_STATIC (UpdateManager) diperbaiki.
- NOT VERIFIED: CI v826, tampilan di perangkat.

## Batch 825 — Panel Cek Update baru; pasang tanpa Shizuku
- Panel update di tengah layar (bukan bottom sheet) dengan fade masuk/keluar dan fade antar status.
- Pasang lewat `PackageInstaller` tanpa konfirmasi (`UPDATE_PACKAGES_WITHOUT_USER_ACTION`) + snackbar; dialog sistem hanya bila Android/OEM memaksa.
- NOT VERIFIED: kompilasi/CI v825, pemasangan di perangkat.

## Batch 824 — Perbaikan tes v823
- Run 797 gagal: `QueueExpansionTest` mewajibkan `recentlyAdded.indexOf(song)` pada jalur klik seksi; daftar berindeks disesuaikan.
- Aturan Termux tanpa Python/paket tambahan dicatat di PROJECT_STATE (cek penjaga hanya di CI/sandbox).
- NOT VERIFIED: CI v824.

## Batch 823 — Beranda: ubin Statistik/EQ + daftar berindeks
- Ubin Statistik (buka dasbor) dan Equalizer (sheet langsung dari Beranda).
- "Baru Ditambahkan" jadi daftar vertikal berindeks monospasi: 5 baris di Beranda utuh, semua saat difilter; judul membungkus.
- NOT VERIFIED: kompilasi/CI v823, tampilan dan EQ di perangkat.

## Batch 822 — Perbaikan tes v821; penjaga sumber sebelum Gradle
- Rilis v821 gagal (run 795): judul rak baru menambah `heading()` ketiga. Judul seksi kini satu composable `HomeSectionTitle`.
- `scripts/cek_penjaga.py`: menjalankan asersi teks-sumber dari tes tanpa JDK; langkah pertama "Rilis APK" dan sebelum commit di Termux. Tidak memeriksa kompilasi.
- NOT VERIFIED: kompilasi/CI v822.

## Batch 821 — Beranda: bento + rak editorial 4:5
- Pintasan jadi bento (ubin "Acak Semua" 38% + 2 pintasan); "Paling Sering Diputar" jadi kartu potret 148x184 dengan judul di atas sampul.
- Catatan: Hero v820 hanya tampil bila lagu terakhir tak sedang dimuat di mini player.
- NOT VERIFIED: CI v821, tampilan di perangkat.

## Batch 820 — Hero Stage di Beranda (adaptasi bundel tata letak)
- Kartu "Lanjutkan mendengarkan": sampul 58% + judul/artis/tombol putar 42%; judul maksimal 2 baris. Kulit tema tetap.
- Konstanta di `HomeLayout`. Belum diambil: bento, rak 4:5, daftar berindeks; `HomeLayoutConfig`/tes palet bundel tak disalin (ganda dengan yang ada).
- NOT VERIFIED: CI v820, tampilan di perangkat.

## Batch 819 — Perbaikan tes gagal v818; nama artifact seragam
- Rilis v818 gagal (`log_fail_792`): 2 tes mencari teks `itemsIndexed(songs`, yang di v818 terpecah dua baris. Disatukan lagi; perilaku daftar tak berubah.
- Artifact: `SNX_<report|gagal|waktu|apk>_batch<B>_run<N>` (dulu `log_fail_<N>`, `waktu-compile_build_run<N>`, `SONIX_app_...`).
- Catatan log: R8 bawaan AGP 8.13.0 memperingatkan tak bisa membaca metadata Kotlin 2.4 (alasan nyata untuk rencana upgrade AGP).
- NOT VERIFIED: CI v819.

## Batch 818 — `contentType` daftar Pustaka
- CI #244 (v817): semua pemeriksaan lulus (776 tes); "Rilis APK" hijau di Gradle 9.1.0 (laporan user).
- `LibraryLists.kt`: daftar lagu (baris biasa vs berjudul seksi), grid album, isi album, dan daftar grup memberi `contentType`; +1 tes penjaga.
- NOT VERIFIED: CI v818, mulus gulir di perangkat.

## Batch 817 — Rilis APK memakai Gradle 9.1.0
- CI #243 (v816, Gradle 9.1.0): semua pemeriksaan lulus (776 tes); 3 peringatan Gradle 10 berasal dari AGP/plugin.
- `build.yml`: 8.14.3 -> 9.1.0; 429/5xx ikut diulang, ulangan lewat `.github/scripts/mirror.init.gradle` (dipakai juga `analisis.sh`).
- README disesuaikan. NOT VERIFIED: `testReleaseUnitTest assembleRelease` (R8 + signing) di Gradle 9.

## Batch 816 — Ulangan unduhan CI tetap lewat cermin
- CI #242 (v815, Gradle 9.1.0): 776 tes, ArchUnit, detekt, detektDebug, lint, Kotlin, assemble lulus; SpotBugs NOT VERIFIED (Maven Central 429).
- `analisis.sh`: percobaan ke-3 dulu jalan tanpa cermin; kini semua ulangan memakai cermin.
- Deprecation Gradle 8.14.3 hilang; muncul 3 peringatan Gradle 10 dari AGP/plugin (bukan kode proyek).
- `build.yml` tetap 8.14.3 sampai SpotBugs terbukti di 9.1.0. NOT VERIFIED: CI v816.

## Batch 815 — Nama workflow ringkas; uji coba Gradle 9 di analisis
- Workflow: "Build APK" -> "Rilis APK", "Android CI Artifact for Claude" -> "Cek Kode" (nama berkas dan artifact tetap).
- CI #241 (v814): semua pemeriksaan lulus termasuk detektDebug; tersisa 1 peringatan deprecation Gradle 8.14.3.
- `android-artifact.yml` memakai Gradle 9.1.0 sebagai uji coba; `build.yml` tetap 8.14.3. NOT VERIFIED: kompatibilitas Gradle 9 (AGP 8.13.0, detekt 1.23.8, SpotBugs).

## Batch 814 — Temuan CI tahap 2
- CI #240 (v813): 776 tes, ArchUnit, SpotBugs, detekt, lint, Kotlin, assemble lulus; detektDebug 57 (semua `InjectDispatcher`); deprecation Gradle 1 peringatan nyata.
- `InjectDispatcher` dimatikan (alasan di `config/detekt/detekt.yml`; tak ada perubahan source aplikasi).
- Laporan: baris saran `suppressGradlePluginWarnings=` tidak lagi dihitung sebagai deprecation.
- Sisa: Gradle 8.14.3 deprecated untuk Kotlin Gradle Plugin mendatang (tidak disembunyikan; butuh batch naik Gradle tersendiri). NOT VERIFIED: CI v814.

## Batch 813 — Temuan CI tahap 1
- CI #239 (v812): 776 tes, ArchUnit 7, SpotBugs 0, detekt 0, Kotlin 0; lint 2; detektDebug 113; deprecation Gradle 2.
- Koreksi: laporan lama selalu menulis lint "LULUS" karena salah menghitung `<issue` yang terpotong baris; skrip v812 menghitung benar.
- lint: `PlaybackService` memakai `SessionError.ERROR_BAD_VALUE`; `HomeScreen` lebar kartu dari `LocalWindowInfo.containerDpSize`.
- `!!` dihapus di `LyricsSheet` dan `VaultSheet` (perilaku sama).
- `UnreachableCode` + `UnusedUnaryOperator` dimatikan (salah deteksi; alasan di `config/detekt/detekt.yml`).
- Sisa: `InjectDispatcher` (gaya/testabilitas) dan deprecation Gradle 8.14.3. NOT VERIFIED: kompilasi/CI v813, perangkat.

## Batch 812 — Workflow laporan CI mengikuti blueprint Pipeline; temuan SpotBugs disaring
- CI #238 (v811): 776 tes, ArchUnit 7, detekt 0, lint 0, Kotlin 0; SpotBugs 1 (`SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0, sintetis) -> filter sempit di `config/spotbugs/exclude.xml`.
- `android-artifact.yml`: matrix 5 kaki (fail-fast off) -> `lf-part-*` -> job `report`; skrip `.github/scripts/{analisis,laporan-untuk-claude,label,lini-masa}.sh`; artifact hanya `laporan-untuk-claude.txt` (7 hari); cache dibaca saat push, ditulis dispatch/jadwal.
- Isi laporan baru: PROJECT_MARKERS, ENV_RAW, detektDebug, assembleDebug, deprecation Gradle, stack tes gagal, riwayat durasi.
- `build.yml`: `concurrency` + `cancel-in-progress`. Penulisan cache di sini tetap.
- Beda dari blueprint: tanpa `classpath.init.gradle.kts` (pin detekt sudah di `app/build.gradle.kts`), tanpa `app/lint.xml` (aturan lint di Gradle), RIWAYAT_DURASI tercetak di laporan (tidak di-commit).
- NOT VERIFIED: CI v812, `detektDebug` (kemungkinan NOT VERIFIED karena detekt 1.23.8), durasi matrix.

## Batch 811 — README ditulis ulang; kerangka Beranda tak lagi recomposition tiap frame
- README: logo, pembukaan singkat, sorotan, instalasi, privasi, pengembang. Isi panjang -> `docs/FEATURES.md`, `ARCHITECTURE.md`, `DEVELOPMENT.md`, `ROADMAP.md`.
- Koreksi klaim lama "tanpa izin INTERNET": manifest memakainya untuk lirik (LRCLIB) dan cek pembaruan.
- Audit recomposition tahap 2: `HomeShimmerSection` memakai `rememberShimmerFill()` (dibaca di fase gambar); `ShimmerBrush()` dihapus; +1 tes penjaga.
- CI #237 (v810): 775 tes, ArchUnit 7, detekt 0, lint 0, Kotlin 0, SpotBugs 1 (lama); nama artifact `SNX_report_batch810_run237` terbukti. NOT VERIFIED: kompilasi/CI v811, perangkat.

## Batch 810 — Repositori dirapikan, ringkasan CI diringkas, nama artifact baru
- Ringkasan run: tabel bawaan `setup-gradle` dimatikan (`add-job-summary: never`); hanya report ✅/❌/⚠️ non-blocking + waktu compile, keduanya `<details>` (`scripts/ci_run_summary.py`). Anotasi `notice` dihapus.
- Artifact laporan: `SONIX_laporan-untuk-claude_run<N>` -> `SNX_report_batch<B>_run<N>` (`B` = judul teratas CHANGELOG).
- README: menu cepat, badge, seksi lipat; status verifikasi -> `docs/STATUS.md`; indeks `docs/README.md`; template issue/PR + CONTRIBUTING.
- Riwayat <= 779 -> `docs/archive/CHANGELOG_ARCHIVE_b001-779.md`; catatan sesi lama PROJECT_STATE diarsipkan; stub `ci-report.yml` dihapus.
- 0 perubahan source aplikasi. Lokal: YAML + `bash -n` semua langkah lulus, skrip ringkasan diuji dengan data run #236. NOT VERIFIED: CI v810.

## Batch 809 — perbaikan CI gagal v808: satu transisi shimmer bersama
- CI v808 GAGAL: `DecorBudgetTest > penjaga - animasi tak berhingga hanya di berkas yang diizinkan` (`ui/SharedComponents.kt (4 > 2)`); 775 tes, 1 gagal, 1 dilewati. Akar: Batch 808 menambah `rememberShimmerTranslate()` (transisi tak berhingga baru) sambil mempertahankan `ShimmerBrush()` (transisi lama) = 2 pasang. Kesalahan proses: tes penjaga ini tidak dijalankan lokal sebelum pengemasan v808.
- `SharedComponents.kt`: `ShimmerBrush()` memakai `rememberShimmerTranslate()` (perilaku sama) -> tepat 2 pemakaian (`rememberInfiniteTransition(` + `infiniteRepeatable(`), sesuai daftar izin.
- Verifikasi lokal: `DecorBudgetTest` 21 lulus (termasuk penjaga animasi tak berhingga), `RecompositionGuardTest` 2 lulus, sintaks 0 galat. NOT VERIFIED: CI v809, perangkat.

## Batch 808 — Audit recomposition tahap 1: animasi tak lagi dibaca di fase komposisi
- CI #234 (v807): 773 tes, ArchUnit 7, lint 0, detekt 0, Kotlin 0; SpotBugs 1 (lama, HomeModels.kt:0).
- Audit (grep seluruh `ui/`): stabilitas `List`/`Uri` sudah ditangani (`compose_stability_config.conf`), 0 `collectAsState()` non-lifecycle, 0 pembacaan scroll-state di komposisi. Log 18/12: `ui` p90 1-4 ms (recomposition bukan penghambat utama; GPU yang tinggi).
- Temuan nyata: (1) `Modifier.bouncyPress` (53 pemakai) memakai `this.scale(scale)` = baca animasi di komposisi -> `graphicsLayer { scaleX/scaleY }`; (2) `ShimmerBrush()` membaca animasi tak hingga di komposisi -> `ShimmerRow` kini `rememberShimmerTranslate()` (State) + `shimmerBackground` (`drawBehind`, dibaca di fase gambar). `ShimmerBrush()` tetap untuk `HomeScreen.kt:424` (tahap berikutnya).
- `RecompositionGuardTest.kt` (baru): 2 penjaga sumber. Lokal: 2 lulus, sintaks 2 berkas 0 galat. NOT VERIFIED: kompilasi Android, CI v808, perangkat.

## Batch 807 — Tab Lagu: rel huruf A-Z + strip "Terakhir diputar" (akses lagu tanpa menggulir panjang)
- CI #233 (v806): lulus (766 tes; SpotBugs 1 lama).
- `ui/LibraryRail.kt` (baru): logika murni (`railStops`, `showsRail`, `railStopAt`, `railTargetItem`, `recentStripSongs`) + komposabel datar `LibraryAlphaRail`, `LibraryRailBubble`, `LibraryRecentStrip` (tanpa blur/bayangan/animasi).
- `LibraryLists.kt` (`SongListView`): `LazyColumn` dibungkus `Box`, `rememberLazyListState`; rel di kanan (ketuk/geser = lompat + gelembung huruf + haptik) hanya bila urutan Judul/Artis/Album, tanpa pencarian, >= 30 lagu dan >= 3 huruf; lajur kosong 22dp di kanan selama rel tampil; strip item setelah baris Putar Semua (indeks lagu tak bergeser; sweep-select utuh).
- `LibraryScreen.kt`: id terakhir diputar dibaca di IO (`PlayStatsStore.getRecentIds`) lewat `produceState` per lagu berganti; strip tak tampil saat mencari.
- `LibraryRailTest.kt` (baru): 7 tes (logika + penjaga sumber). Lokal: 7 lulus (stub junit/mockito/Song), sintaks 3 berkas UI 0 galat. NOT VERIFIED: kompilasi Android, CI v807, perangkat (letak/ukuran rel, keterbacaan strip).

## Batch 806 — baris FrameStats memuat nama layar (`layar=`)
- CI #232 (v805): 766 tes, ArchUnit 7, lint 0, detekt 0, Kotlin 0; SpotBugs 1 (hanya `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0 lama) -> 2 temuan DecorBudget terselesaikan.
- Dasar: gpu p90 ~10-14,5 ms di semua level dekorasi (log 18/12 X6850) tetapi layar yang diukur tak tercatat. `FrameMonitor.kt`: objek `FrameScreenLabel` (AtomicReference) + `layar=<rute>` di akhir baris FrameStats. `MainActivity.kt`: `SideEffect` mengisi rute (+`+panel` bila dua panel). Hanya pencatatan, tak ada perubahan perilaku.
- Verifikasi lokal: sintaks kedua berkas dicek kompiler Kotlin 2.1.20 (0 galat sintaks). NOT VERIFIED: kompilasi Android, CI v806, perangkat. Tanpa tes baru (murni log).

## Batch 805 — SpotBugs: blokir penurunan dekorasi memakai AtomicLong
- CI #231 (cf744d3 = Batch 803): 766 tes, ArchUnit 7, lint 0, detekt 0, Kotlin 0; SpotBugs 3 = 2 BARU `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` (DecorBudget.kt:56,63 = `blockDropsUntil`/`resetBlock` menulis `var` statis) + 1 lama `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0 (tak diubah).
- `DecorBudget.kt`: `dropBlockedUntilMs` -> `AtomicLong` (perilaku sama). Tes `DecorBudgetTest` tak berubah (21 lulus lokal, stub compose/junit). NOT VERIFIED: kompilasi Android, CI v805, perangkat.

## Batch 804 — Lagu tanpa sampul tak lagi membuat notifikasi/sesi media tanpa gambar (kapsul Dynamic Bar kosong)
- Log X6850 18/12 06:22: kapsul Dynamic Bar tampil kosong/hitam; 0 entri `MEDIA_PLAYER` di log X6850 (koreksi catatan lama: kapsul 05:31/05:32 = TIMER sistem). Lagu uji (jmbt.mp3) tanpa sampul tertanam: `SongArtBitmapLoader` melempar `DecodeException` -> notifikasi tanpa gambar (15 kegagalan di log X6850, 0 di X6855 yang kapsulnya normal). Sisi aplikasi selain itu identik di kedua perangkat (sesi PLAYING, notifikasi MediaStyle sama). Judul pendek tak berpengaruh (uji user).
- `PlaybackService.kt` (`SongArtBitmapLoader`): gagal memuat sampul -> gambar pengganti 512 px (ikon musik di atas warna polos, dibuat sekali); gagal membuat pengganti = perilaku lama. Pencatatan kegagalan tetap.
- `MediaSessionRegistrationTest.kt`: +1 tes (pemindai sumber).
- Verifikasi lokal: 3 tes lulus (stub junit); sintaks `PlaybackService.kt` dicek kompiler Kotlin 2.1.20 (0 galat sintaks; galat tipe lain = Android tak ada di sandbox). Hipotesis penyebab pil BELUM terbukti. NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 803 — Governor dekorasi memverifikasi penurunan; tak lagi menghapus dekorasi percuma
- CI #229 (v802): 762 tes, ArchUnit 7, lint 0, detekt 0, Kotlin 0; SpotBugs 1 (`SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0, tak tereproduksi lokal, tak diubah).
- Log 18/12 (X6850): gpu p90 sama di semua level dekorasi (penuh 10,1-14,5 ms, ringan 12,3-12,8, minimal 12,7-13,8; ui 1-4 ms) -> penurunan ke ringan/minimal (05:20:08, 05:20:35) tak mengurangi beban GPU, dekorasi hilang percuma.
- `DecorBudget.kt`: tiap penurunan diverifikasi 2 rentetan GPU-terikat berikutnya; gpu p90 harus turun >= 15%, bila tidak level dikembalikan dan penurunan diblokir 30 mnt (blokir di objek, tahan lintas Governor/onResume). `FrameMonitor.kt`: teks log pengembalian. `DecorBudgetTest.kt`: +4 tes, 2 tes disesuaikan.
- Log: `dead thread` 0 kali sesudah pembaruan 05:33 (12 kali sebelumnya di pid v801).
- Verifikasi lokal: kompilasi Kotlin 2.1.20 + 21 tes `DecorBudgetTest` lulus (stub compose/junit). NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 802 — Pengukur frame tak lagi mengirim ke thread mati
- CI #228 (v801): 762 tes, ArchUnit 7, lint 0, detekt 0, Kotlin 0; SpotBugs 1 (`SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0).
- `FrameMonitor.kt`: satu `HandlerThread` seumur proses; callback yang tiba setelah `stop` diabaikan (log 18/12: `Handler ... on a dead thread`).
- Verifikasi lokal: kompilasi + SpotBugs 4.9.3 dengan stub Android, tanpa temuan baru. NOT VERIFIED: CI, perangkat.

## Batch 801 — Perbaikan temuan SpotBugs di bingkai widget CRT
- `CrtWidgetSkin.kt`: `min(half, 8f)` -> `half.coerceAtMost(8f)`; perilaku sama, `DM_INVALID_MIN_MAX` hilang (SpotBugs 4.9.3 lokal, stub android.graphics).
- Log 18/12: pil Dynamic Bar muncul pada 2/2 uji Putar widget; `PillNudgeActivity` dipertahankan.
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 800 — Perbaikan batas waktu log pil
- `DumpsysCollector.kt`: v799 kehabisan waktu 6 dtk (log pil kosong). Kini 20000 baris dari buffer main+system, batas 12 dtk, ulang 6000 baris bila masih lewat.
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 799 — Log pil dipersempit agar jendela uji terekam utuh
- `DumpsysCollector.kt`: log pil hanya baris kunci (daftar layanan, keadaan layar, mode tampilan, transisi), 500 baris dari 30000 baris sumber.
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 798 — Pancingan pil Dynamic Bar dari tombol Putar widget
- `PillNudgeActivity.kt` (baru): transparan 900 ms, meneruskan perintah putar lalu menutup diri.
- `WidgetUpdater.kt`: tombol Putar (saat jeda) lewat pancingan; Jeda/Next/Prev tetap. Manifest: activity baru, tidak diekspor.
- `DumpsysCollector.kt`: filter log pil mencakup semua tag `Dy(`, 600 baris.
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 797 — Jejak pil Dynamic Bar di laporan lengkap
- CI #223 (v796): kompilasi lulus, 762 tes, lint 0; di perangkat kartu media muncul, pil belum.
- `DumpsysCollector.kt`: bagian "Jejak pil: tunda 15 dtk" (default OFF), "Jendela layar" (`dumpsys window windows`), "Log pil (Shizuku)".
- `PlaybackService.kt`: `@Volatile` pada `widgetPausedHandoffActive` (SpotBugs AT_STALE_THREAD_WRITE_OF_PRIMITIVE).
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 796 — Pil Dynamic Bar aktif dari widget/kontrol eksternal
- Akar: notifikasi media (pemicu pil) hanya dipasang untuk sesi yang terdaftar; aksi widget tidak mendaftarkannya, hanya controller yang bind (bubble/UI).
- `PlaybackService.kt`: `addSession` sejak `onCreate`; `onUpdateNotification` menahan permintaan non-foreground selama placeholder widget/pemulihan; notifikasi disusulkan setelah serah-terima.
- `MediaSessionRegistrationTest.kt` (+2 tes).
- Docs: catatan Batch 784-795 dipindah ke `docs/archive/PROJECT_STATE_ARCHIVE_b784-795.md`.
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 795 — Adopsi config XOS Dynamic Bar: tombol Like + Shuffle
- CI run #221 (v794): penuh, tes 760 / ArchUnit 7 / detekt 0 / lint 0 / Kotlin 0 lulus; SpotBugs 2 (`DM_INVALID_MIN_MAX` lama, `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0 baru). Gradle 3m 39 dtk; overhead tetap Actions ≈ 22 dtk (run #220: Setup 9 + Post 6 + checkout 4 + job 3).
- `PlaybackService.kt`: tombol Like (hati) + Shuffle pada sesi Media3 (`setMediaButtonPreferences`, ikon `ICON_*`) untuk notifikasi/kapsul Dynamic Bar XOS; perintah `ACTION_TOGGLE_LIKE`/`ACTION_TOGGLE_SHUFFLE`; tombol diperbarui saat lagu/acak berubah; ikon status-bar `ic_music_note`. Like memakai `FavoritesStore` yang sama dengan tab Favorit (tanpa DataStore kedua).
- `FavoritesStore.kt` + `PlayerViewModel.kt`: pendengar perubahan agar Like dari notifikasi langsung tampil di UI.
- `AndroidManifest.xml`: `resizeableActivity="false"` pada MainActivity (cegah Smart Panel/Jendela Mengambang XOS). 5 vektor 24dp baru (`ic_music_note`, `ic_favorite_*`, `ic_shuffle_*`).
- NOT VERIFIED: kompilasi Android, CI, tampilan Dynamic Bar di perangkat.

## Batch 794 — CI analisis selalu penuh: mode cepat dihapus
- Run #220 (v793, mode penuh): tes 760 lulus, ArchUnit 7, detekt 0, Kotlin 0; lintDebug + SpotBugs NOT VERIFIED (429 unduhan dependensi) dan ulang 2m 48 dtk (jeda 45+90 dtk + `--refresh-dependencies` yang membuat plugin KSP gagal di konfigurasi) tanpa hasil. Akar: mode cepat tak memakai dependensi lint/SpotBugs -> `cache-cleanup` setup-gradle membuangnya dari cache -> run penuh mengunduh ulang -> 429. Mode cepat hanya memangkas ±20-40 dtk (perkiraan, tak terukur).
- `android-artifact.yml`: mode cepat + deteksi mode + `DILEWATI` dihapus (tiap run = tes + ArchUnit + detekt + lint + SpotBugs + peringatan Kotlin); ulang unduhan tanpa `--refresh-dependencies`, maks 2x jeda 20/40 dtk, ke-1 via cermin Maven Central; urutan tugas lint/SpotBugs lebih dulu; `SIAPKAN_DETIK` + durasi langkah Actions run sebelumnya dilaporkan. `ci_timing_summary.py`: baris total proyek tak dijumlah dua kali, opsi `--extra`.
- Docs: `PROJECT_STATE.md` direstrukturisasi (927 -> 385 KB; 287 paragraf Batch 512-783 dipindah verbatim ke `docs/archive/PROJECT_STATE_ARCHIVE_b512-783.md`).
- Diuji lokal: simulasi 4 skenario `gradle` tiruan, init script cermin di Gradle 8.14.3, `bash -n`, YAML. NOT VERIFIED: perilaku di runner (cermin, cache, `gh api`), waktu penuh nyata.

## Batch 793 — Animasi Phosphor: area gambar-ulang dipersempit
- Verifikasi v792: build.yml run 766 hijau (kompilasi + tes). Log perangkat: jendela Now Playing gpu p90 23,0 ms (`dekor=ringan`) = sama dengan v791 -> dua tekstur Batch 792 tak menurunkan GPU; gulir Library 10-14 ms (sama dengan v790). `dumpsys meminfo`: `GL mtrack` 529 MB (catatan lama ±130 MB), penyebab belum terbukti.
- `PhosphorCrtMotion.kt`: satu `Spacer` layar penuh -> dua lapisan sempit: pita = gradien statis yang digeser (`translationY`, tanpa gambar ulang), jejak = lapisan 16% tinggi layar. Tampilan dan gerbang animasi tak berubah. `PhosphorCrtMotionTest` +2 (tes = 760).
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 792 — Now Playing sebagai dua tekstur statis
- Log v791: setelah lagu diputar, 6 jendela berturut-turut (240 frame, tanpa fling) = animasi ambient terus berjalan; gpu p90 14,5-19,7 ms walau Governor sudah `minimal`. Tiap frame animasi menggambar ulang seluruh layar Now Playing.
- `NowPlayingScreen.kt`: latar (sampul lembut + wash) dan konten masing-masing dirender ke tekstur offscreen (`cachedScreenLayer()`); pita/jejak Phosphor tetap di antaranya; tampilan dan gerbang animasi tak berubah. `NowPlayingLayerTest` +2 (tes = 758).
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 791 — Latar sampul hanya sebelum sampul tampil
- Ukur v790 dari log perangkat: gpu p90 gulir/tab turun dari 13-21 ms ke 8-14 ms dan Governor Dekor tak lagi jatuh ke minimal; jendela berat tersisa saat musik diputar.
- `AlbumArt` (`Utils.kt`): latar `surfaceVariant` tak lagi digambar permanen di bawah sampul opak; hanya saat memuat/gagal/placeholder atau skala bukan Crop/FillBounds (dibaca di fase gambar, tanpa rekomposisi). `AlbumArtBackdropTest` +3 (tes = 756).
- NOT VERIFIED: kompilasi Android, CI, perangkat.

## Batch 790 — Jank gulir/tab = GPU: pahatan relief dibagi + baris daftar bertekstur
- Verifikasi v789 (CI run #216, commit c222d1c, mode cepat): kompilasi OK, 750 tes lulus, ArchUnit 7, detekt 0, peringatan Kotlin 0; SpotBugs + lintDebug dilewati. Log perangkat v789 (Infinix X6855, Android 16): semua jendela gulir/tab `terikat=GPU` (gpu p90 10-21 ms, render p90 7-13 ms, ui p90 2-6 ms), 0 `Skipped frames`; gpu p90 tetap 13-17 ms walau Governor sudah di `dekor=minimal` -> bukan anggaran dekor, bukan thread Main.
- `ReliefEngine.kt` `reliefFace`: pasangan pahatan diam dan pasangan sumur tekan dibangun malas dan dibagi antar-tile berukuran sama (`FaceChiselCache`, LRU 64) — tak ada lagi 4 `Path.op` per baris di thread Main dan geometri Skia dipakai ulang; `ReliefFaceMath` memegang ambang gambar (tampilan identik).
- `LibraryLists.kt`: `SongRow` dan baris grup Artis/Folder dirender ke tekstur offscreen (`cachedRowLayer()`), margin baris ikut di dalam lapisan sehingga ekstrusi/bayangan tile tak terpotong. Tes: `ReliefEngineTest` +2, `LibraryModelsTest` +1 (tes = 753).
- NOT VERIFIED: kompilasi Android, CI, dampak di perangkat (target gpu p90 <= 8-10 ms). Terbuka: crossfade NavHost 2 lapisan alpha, tile Beranda/Playlist/Antrean belum berlapis.

## Batch 789 — Bersihkan temuan SpotBugs dari v787/v788
- Verifikasi v788 (CI run #215, commit 77cbcae, mode penuh): kompilasi OK, 750 tes lulus (747 + 3), ArchUnit 7, detekt 0, lintDebug 0, peringatan Kotlin 0. SpotBugs 6 temuan: 5 dari kode Batch 787/788 (3x `UMAC_UNCALLABLE_METHOD_OF_ANONYMOUS_CLASS` di `ReliefEngine.kt`, `SING_SINGLETON_HAS_NONPRIVATE_CONSTRUCTOR` + `SA_FIELD_SELF_COMPUTATION` di `HomeModels.kt`) + 1 lama (`DM_INVALID_MIN_MAX` `CrtWidgetSkin.kt:318`, Batch 786).
- `ReliefEngine.kt`: `CastRingCache` tak lagi subkelas anonim `LinkedHashMap` (LRU akses-berurut + buang kunci pertama; perilaku sama, dijalankan lokal). `HomeModels.kt`: `HomeSections.EMPTY` (companion statis) diganti fungsi `emptyHomeSections()`; `HomeScreen.kt` memakainya. Tes disesuaikan (`ReliefEngineTest`, `HomeModelsTest`).
- Verifikasi lokal: SpotBugs 4.9.3 (+ filter proyek) pada `HomeModels` hasil kompilasi nyata: SING muncul sebelum, 0 sesudah; LRU diuji perilakunya + 0 temuan. SA_FIELD_SELF_COMPUTATION tak bisa direproduksi lokal (kodenya ikut hilang bersama companion). NOT VERIFIED: CI.
- Terbuka: `DM_INVALID_MIN_MAX` `CrtWidgetSkin.kt:318` (`knobR = min(half, 8f)`; pola ini TIDAK memicu temuan saat diisolasi, jadi tak diubah tanpa bukti); jank fase 3+ (lihat RESUME POINT).

## Batch 788 — Jank pindah tab, fase 2: turunan Beranda dihitung di thread latar
- Verifikasi v787 (CI run #214, commit 38359e0): kompilasi OK (`ReliefCastMath` ada di laporan build Kotlin), 747 tes lulus (745 + 2), ArchUnit 7, detekt 0, peringatan Kotlin 0. Dampak ke GPU di perangkat masih NOT VERIFIED.
- Akar #2: tiap masuk Beranda, `HomeScreen` menghitung SINKRON di Main: filter sembunyi + vault, Favorit, 15 terbaru (sort), 4 provider statistik (`associateBy` x4 + `prefs.all` disalin penuh), Lanjutkan -> satu bingkai tersendat saat pindah tab (NavHost membuang komposisi tab lama, jadi dihitung ulang tiap masuk).
- `ui/HomeModels.kt`: `HomeSections` + `computeHomeSections` (logika murni, aturan seksi identik). `ui/HomeScreen.kt`: `produceState` + `Dispatchers.Default` (nilai lama bertahan saat kunci berubah; tanpa cache lintas-masuk supaya filter sembunyi/vault selalu segar; seksi muncul setelah hasil siap, empty state menunggu hasil).
- Tes: `HomeModelsTest` (+3: aturan seksi, pustaka kosong, penjaga sumber). Logika murni DIKOMPILASI + DIJALANKAN lokal (Kotlin 2.0.21): lulus. NOT VERIFIED: kompilasi Android, CI, perangkat.
- Terbuka: (3) masuk Library: 5 Store + filter + vault + sort di Main; (4) crossfade NavHost = 2 lapisan alpha layar penuh; (5) `background` di bawah sampul + `reliefFace`.

## Batch 787 — Jank gulir/tab: akar #1 = overdraw ekstrusi relief (GPU)
- User: jank saat pindah tab & gulir album; \"mulai dari penyumbang terbesar\". Bukti kode + log lama (Batch 740/741: terikat=GPU, `ui` p90 3,6-6,1 ms vs `gpu` p90 8,5-31 ms): `reliefCast` menggambar `depthDp` (3-5) siluet PENUH opak berlapis di bawah muka opak tiap tile tiap bingkai (grid Album: 5 lapis x ~7 tile ≈ 8 Mpx/bingkai terbuang; baris lagu 3 lapis x ~9).
- `ui/theme/ReliefEngine.kt`: saat diam (press = 0) hanya 2 cincin tipis di luar bentuk (bibir + dinding; geometri sama dengan `reliefCastHollow`), dibangun sekali per ukuran dan dipakai bersama (`CastRingCache`, LRU 48); selama ditekan tetap tumpukan siluet bergeser (tampilan identik). `ReliefCastMath` (ambang murni, teruji).
- Tes: `ReliefEngineTest` (+2). NOT VERIFIED: CI + perangkat (ukur `FrameStats` gpu p90 gulir Album/Lagu).
- Terbuka (fase berikut, urut dampak): (2) Beranda/Library menghitung 4 provider + `prefs.all` + sort di thread Main tiap masuk tab; (3) crossfade NavHost = 2 lapisan alpha layar penuh 150-200 ms; (4) overdraw `background` di bawah sampul + jalur `reliefFace`.

## Batch 786 — Animasi tak lagi membeku + widget Phosphor CRT berbingkai dinamis
- Animasi ambient: level dekorasi hanya memperjarang frame (tak membekukan); rentetan selama animasi berjalan tak menurunkan level (`AmbientMotion`, `FrameMonitor`, `PhosphorCrtMotion`).
- Widget: desain Phosphor CRT penuh dekorasi, bingkai digambar seukuran widget (`CrtWidgetSkin.kt` baru); 5 layout + 4 drawable diganti, 5 drawable terang/compact dihapus.
- Tes: `CrtFrameGeometryTest` (+5), `DecorBudgetTest` (+1). NOT VERIFIED: CI + perangkat.

## Batch 785 — Animasi tema Phosphor CRT (hanya Now Playing saat lagu diputar)
- User: "Salah tafsir lu... Seharusnya phosphor CRT kedapatan animasi juga!!" — permintaan Batch 784 ("Izinkan penerapan animasi hanya di layar Now Playing saat lagu diputar") dimaksudkan untuk memberi Phosphor CRT animasi. Gerbang Batch 784 (`AmbientMotion`) dipertahankan (Space + Aurora tetap hanya hidup di Now Playing saat diputar).
- `ui/theme/PhosphorCrtMotion.kt` (BARU): (1) pita pindai fosfor turun pelan (7 dtk/putaran), (2) jejak osiloskop bergulir dengan amplitudo bernapas. Dipasang `NowPlayingScreen` hanya untuk Phosphor CRT, di atas wash latar dan di bawah konten (tak menangkap sentuhan; latar root memang tertutup wash 75-97% di layar itu). Jam <= 30 fps, hanya berjalan selama `AmbientMotion.animating` (Now Playing + diputar + level FULL); jeda/keluar = beku, lanjut mulus. Tanpa blur/bitmap/offscreen; brush + Path dibangun sekali per ukuran.
- Tes: `PhosphorCrtMotionTest` (+5: pita turun monoton + mengulang, jejak nol di tepi + terbatas, jejak bergulir, anggaran, penjaga sumber), `DecorBudgetTest` penjaga loop `withFrameNanos` diperluas ke berkas ini (jeda >= 33 ms) + penjaga gerbang. Prediksi 739 tes. NOT VERIFIED: kompilasi Android/CI/perangkat (alpha, posisi jejak 72% tinggi layar, pita 7 dtk = nilai awal).

## Batch 784 — Animasi dekoratif hanya di Now Playing saat lagu diputar + perbaikan tes Phosphor CRT
- User: "Izinkan penerapan animasi hanya di layar Now Playing saat lagu diputar" (+ `log_fail_757.zip`). Tafsir: animasi dekoratif yang berjalan terus (kedip bintang + meteor tema Space, aliran warna tema Aurora, sebelumnya hidup di SEMUA layar) kini hanya berjalan bila Now Playing tampil (layar penuh atau panel tablet) DAN lagu diputar DAN anggaran dekorasi FULL; selain itu latar beku di bingkai terakhir.
- `util/AmbientMotion.kt` (BARU): gerbang tunggal (state Compose). Penulis satu-satunya = `AppNavHost` (`SideEffect`; `reset` saat keluar komposisi, mis. kunci layar). `SpaceCosmosBackdrop` membaca `AmbientMotion.animating`; jam kosmos lanjut dari nilai terakhir (bintang tak melompat). `auroraGlow(animated)`: `Animatable` + loop di `snapshotFlow` (dijeda tanpa reset fase, kecepatan sama 20 dtk per 0..1), fase dibaca di fase gambar (`drawBehind`) = 0 rekomposisi; transisi tak berhingga dicabut dari `TactileDepth.kt`.
- Tidak dikenai gerbang: shimmer pemuat, transisi navigasi/sheet, umpan sentuh, bubble overlay, ornamen statis.
- Perbaikan CI v783 (run 757): `ThemeContrastTest > Phosphor CRT ...` gagal karena `colorsFor(CALM_RETRO)` melewati `onReliefLadder()` (kaca #080C0A menjadi #121C17); tes kini memeriksa urutan luminansi, token literal tetap diuji pada konstanta `Phosphor*`.
- Tes: `DecorBudgetTest` +5 (logika gerbang, status update/reset, dua penjaga sumber) dan daftar izin animasi tak berhingga diperketat (TactileDepth dicabut). NOT VERIFIED: kompilasi Android/CI/perangkat; Now Playing menimpa latar root dengan wash 75-97% opak sehingga animasi di sana tampak samar.

## Batch 783 — Tema Calm Retro diganti Phosphor CRT (FASE 1: palet + ornamen statis)
- User: "ganti tema calm retro dengan config terkini yang saya unggah" (`blueprint-phosphor-crt-player-v3.txt`). Tema tampil sebagai "Phosphor CRT"; kunci identitas + id tersimpan `calm_retro` dan alias token `CalmRetro*` tetap (preferensi tema pengguna lama tidak reset).
- Palet blueprint: kaca #080C0A, bingkai #111514, bodi #181D1B, fosfor #84BCA2, pendar puncak #B8DFCD, redup #3E594E, amber #C99A63, glow 0,20. Semua peran teks >= 4,5:1; teks sekunder turunan #6C9985 (redup blueprint 2,4:1 hanya utk garis).
- Latar: graticule + gelombang osiloskop + penanda puncak amber + kisi ventilasi + LED + 4 sekrup + vignette (statis, tanpa animasi). Aberasi CTA = pendar konvergensi amber/fosfor. +1 tes token.
- Belum: tombol daya + garis kolaps, bezel melengkung Now Playing, mode Osiloskop/Spektrum, cover dithered + dek pita, knob rotary, LOAD_FILE, tipografi mono. NOT VERIFIED: kompilasi/tes/CI/perangkat.

## Batch 782 — Motif ornamen tak lagi hilang-timbul
- User: "Motifnya kadang muncul kadang nggak". Akar (dari kode, BELUM dikonfirmasi di perangkat): `ThemeOrnamentBackdrop` (Batch 781) tidak menggambar apa pun saat `DecorBudget.level == MINIMAL`; `FrameMonitor` menurunkan level setelah rentetan gulir GPU-berat berturut-turut (perangkat Mali) dan memulihkannya lambat (8 rentetan tenang + jeda 2 menit) => motif lenyap sesudah gulir berat, kembali sendiri beberapa menit kemudian.
- Perbaikan: gerbang `DecorBudget` dibuang dari `ThemeOrnaments.kt` (lapisan Offscreen statis berbiaya per-frame tetap; menyembunyikannya tak menghemat apa pun). `ThemeOrnamentsTest` kini menjaga berkas itu TIDAK menyebut `DecorBudget`.
- Belum diubah: Now Playing menimpa latar dengan wash 75-97% opak (`accentWashBrush`), jadi motif di sana memang nyaris tak terlihat. Validasi: kompilasi + render ulang terhadap stub Compose; kompilasi Android/CI/perangkat NOT VERIFIED.

## Batch 781 — Ornamen latar Apple, Tactile, Calm Retro, Liquid Glass, Aurora (FASE 2 dari 3 permintaan tema)
- User: "Mulai dari: Apple, Tactile, calm retro, liquid glass, dan aurora" (lanjutan poin 1 + 2: ornamen tema hampa + identitas tiap tema). Neumorphism, Space, Klein belum.
- `ThemeOrnaments.kt` (BARU): `ThemeOrnamentBackdrop(identity)` = lapisan statis di belakang semua layar, satu motif per identitas: Apple = cincin aktivitas + halo aksen; Tactile = pita kaca diagonal + penggaris putar bergerigi + braket bezel sudut; Calm Retro = kisi titik + radar HUD (tepi cincin beraberasi rose/denim) + tanda registrasi + garis putus-putus; Liquid Glass = bola kaca bersorot + dua kapsul miring; Aurora = tiga tirai pita (hijau/teal/ungu) + bintang + pendar cakrawala.
- Anggaran GPU (Batch 740): 0 animasi, 0 blur/RenderEffect, 0 bitmap; lapisan `CompositingStrategy.Offscreen` (digambar sekali), geometri di-cache per ukuran (`drawWithCache`), titik massal = satu `drawPoints` (kisi dibatasi 4.000 titik), `DecorBudget.MINIMAL` = tanpa ornamen.
- `MainActivity.kt`: backdrop dipasang sebagai anak pertama `Box` root; Scaffold AppNavHost kini transparan juga untuk lima tema ini (`hasOrnamentBackdrop()`), karena sebelumnya Scaffold opak menutup semua latar root. Efek samping yang disengaja: (a) wash gradien Tactile + Neumorphism diberi kanvas opak di bawahnya (`background(rootBackgroundColor)`), (b) Surface root Aurora transparan + kanvas opak sendiri sehingga pendar animasi `auroraGlow()` (sebelumnya tertutup warna opak Surface menurut urutan modifier Material3) kini terlihat.
- Tes: `ThemeOrnamentsTest` (5 tes: hitungan kisi/gerigi, pemetaan identitas, penjaga sumber). Jumlah tes 723 -> 728 (prediksi).
- Validasi: kode asli `ThemeOrnaments.kt` dikompilasi (Kotlin 2.0.21) terhadap stub Compose dan dirender 8 kombinasi tema/mode (Apple gelap+terang, Tactile gelap+terang, Calm Retro, Liquid Glass gelap+terang, Aurora); alpha dituning dari render itu. Kompilasi Android, CI, tampilan perangkat NOT VERIFIED.

## Batch 780 — Latar Klein ditenangkan (FASE 1 dari 3 permintaan tema)
- User: tiga permintaan (1. perbanyak ornamen di tema yang masih hampa, 2. perkuat identitas tiap tema, 3. latar Klein terlalu menyita fokus). Dikerjakan SATU fase per sesi: fase ini = poin 3.
- `bg_klein_brutalist.webp` dan `bg_klein_brutalist_dark.webp` dicampur ke warna kanvas (pita konten 80% terang / 72% gelap, atas 35%, dasar 12% / 15% agar blok Klein di balik mini player + bilah tab tetap kuat). Grid, terowongan, huruf raksasa, halftone, tanda silang tetap ada tapi redup. Terang 50,7 -> 52,7 KB, gelap 115,4 -> 178,5 KB (batas tes 300 KB). Tanpa perubahan kode (hanya komentar KDoc di `UltramarineWell.kt`).
- Validasi: kedua gambar dirender ulang dan diperiksa visual (terang + gelap, 300x676). Kompilasi/CI/tampilan perangkat NOT VERIFIED.

