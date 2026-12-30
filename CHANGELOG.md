# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 878 — Tab fade & wajah skin per tema
- Tab: satu halaman tersusun; pindah = fade keluar lalu masuk (tanpa geser/tumpuk). Usap tetap berfungsi.
- Skin widget & bubble: gradasi + motif khas 9 tema, dipanggang sekali.
- Aurora: gradien latar dirasterkan ke lapisan cache.
- ArchUnit: `SurfaceSkinHub` tak lagi memanggil `WidgetUpdater` (listener di Application).
- NOT VERIFIED: kompilasi/tes CI, perangkat, waktu GPU.

## Batch 877 — Gradasi statis
- Space, Aurora, Phosphor: gradasi dipertahankan, seluruh animasi latar dihapus.
- NOT VERIFIED: kompilasi/tes CI, perangkat, waktu GPU.

## Batch 876 — Latar Space, Aurora, Phosphor dikembalikan
- Gradien dan animasi berpagar (Now Playing + lagu diputar) seperti v872. Hub skin 875 tetap.
- NOT VERIFIED: kompilasi/tes CI dan perangkat.

## Batch 875 — Hub skin widget & bubble
- Personalisasi: skin widget dan bubble dipilih terpisah (Bawaan + 9 tema), tidak mengikuti tema app.
- NOT VERIFIED: kompilasi/tes CI dan perangkat.

## Batch 874 — Perbaikan kompilasi
- `SpaceCosmos.kt`: kembalikan `import kotlin.math.max` (CI run 845).

## Batch 873 — Hub ramping, ubin 67%, UI statis tahap 4
- Kartu hub Pengaturan seukuran baris biasa. Ubin daftar Library 67%.
- Space, Aurora, Phosphor, onboarding, skin bubble, widget, drawable: warna rata, 0 gradien, 0 animasi hias. Bilah tab berpindah seketika.

## Batch 872 — Pengaturan 3 hub, ubin daftar 50/50
- Halaman utama Pengaturan hanya tiga kartu: Personalisasi, Privasi & Data, Bantuan & Info.
- Ubin daftar Library: warna permukaan 50% di semua tema.

## Batch 871 — Mode padat, cari di area jempol, bentuk per tema
- Menu opsi pustaka: "Mode padat" (tersimpan). Pintu cari + kolom cari di bawah daftar, di atas keyboard.
- Tombol, panel, sampul mengikuti bentuk tiap tema; tombol "Ke lagu diputar" berbingkai di semua tema; selubung Klein 0,55.
- Perbaiki penjaga `LibraryModelsTest` dan `BrutalTileTest` (CI run 842).

## Batch 870 — Salah usap, Library tembus pandang, sisa UI Synthwave
- Pindah tab butuh usapan yang jelas mendatar (slop pager 3x; isi halaman tetap normal).
- Baris lagu/grup dan strip terakhir diputar: selubung tipis + garis tepi, teks sekunder diterangkan.
- Synthwave: tombol Material, tombol "Ke lagu diputar", rel, pencarian, sampul, dock bersudut 2dp.
- NOT VERIFIED: kompilasi/tes CI, rasa usap dan keterbacaan di perangkat.

## Batch 869 — Tema baru: Synthwave Noir
- Identitas ke-9 dari spesifikasi 04: palet Midnight Asphalt, sudut 2dp, judul berjarak lebar + label monospace, relief +Z/-Z (rim terang, 3 lapis ekstrusi).
- Latar statis: kisi terpahat, sumur cekung, cakram matahari terbelah, horizon grid perspektif; sampul default dan swatch ikut.
- SpotBugs `FL_FLOATS_AS_LOOP_COUNTERS` (2) di `ThemeScenes.kt` diperbaiki.
- NOT VERIFIED: kompilasi/tes CI, perangkat, waktu GPU. JetBrains Mono/Inter tidak dibundel (font sistem).

## Batch 868 — Latar baru: Liquid Glass, Quiet Luxury, Tactile, Apple
- File baru `ui/theme/ThemeScenes.kt`: empat adegan berlapis, statis, warna rata, terang + gelap (lensa pembias; ruang damask + panel; konsol studio; lipatan + cakram).
- `ThemeOrnaments.kt`: penggambar lama keempat tema dibuang; ukuran nol tak membangun geometri; `ThemeOrnamentsTest` ikut menjaga berkas adegan.
- Verifikasi lokal: kompilasi dengan stub Compose + render Java2D. NOT VERIFIED: CI, perangkat, keterbacaan di atas UI nyata, waktu GPU.

## Batch 867 — Letak bar musik, menu Pengaturan, pratinjau latar
- Letak mini player melayang (bawah/tengah/atas) tersimpan permanen dan pulih setelah app dibuka lagi.
- Hub Pengaturan: "Tentang & Update" kini di atas "Panduan SONIX" dengan ikon berbeda (SystemUpdate vs MenuBook).
- Tampilan & Tema: "Pratinjau Latar Penuh" untuk semua tema (geser, gelap/terang).
- NOT VERIFIED: kompilasi/tes CI dan perilaku di perangkat.

## Batch 866 — Quiet Luxury menggantikan Neumorphism (tahap 1: mode gelap)
- Mode gelap: palet, bentuk, tipografi serif, garis tepi ubin emas, berlian emas di latar. Nama tema jadi "Quiet Luxury" (kunci simpan tetap).
- Gradien, kilau radial, dan bayangan dari spesifikasi sengaja tidak dipakai (statis + anggaran GPU).
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan gpu p90.

## Batch 865 — Latar Neumorphism dilukis
- Kipas art-deco + panel dinding berbingkai ganda, garis tipis statis tanpa gradien dan tanpa lapisan offscreen.
- Log build 723 (tile rata bergaris): gpu p90 umumnya 4-8 ms, sesekali 10-18 ms di Pengaturan.
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan gpu p90 dengan latar baru.

## Batch 864 — Tile rata bergaris tepi (permanen)
- Tile: warna rata + garis tepi terang 1dp; bayangan dan pahatan tetap mati.
- Ukuran build 722 (tile rata, tanpa garis): gpu p90 4-10 ms (build 721: ~18-27 ms).
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan gpu p90 dengan garis tepi.

## Batch 863 — Build uji A/B: tile rata
- `ReliefSpec.TILE_PLAIN = true`: mesin relief hanya mengisi warna muka; tanpa bayangan dan tepi (sementara, untuk diagnosis).
- Log build 721: gpu p90 Pengaturan/Perpustakaan umumnya ~18-27 ms (build 719: ~37-46 ms).
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan gpu p90 di perangkat.

## Batch 862 — Perbaiki tes CI
- `ReliefEngineTest` disesuaikan dengan bayangan diam 1 path (CI run 834: 763 tes, 1 gagal). Kode aplikasi tidak berubah.

## Batch 861 — Tile diam digambar lebih murah
- Bayangan tile diam: 1 path (dulu 4). Tepi tile persegi membulat: 2 persegi tipis (dulu 2 path pahatan + stroke 3dp).
- Temuan log build 719: gpu p90 Pengaturan/Perpustakaan masih ~27-57 ms; pemangkasan overdraw Batch 860 tidak terbukti menurunkannya.
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan gpu p90 di perangkat.

## Batch 860 — Kurangi overdraw latar dan tile
- Latar window dibuang dan Scaffold selalu transparan: kanvas kosong digambar 1x (dulu 3x di screenshot overdraw).
- Kilap putih tile timbul (skema gelap) dilebur ke warna isi: 1 lapisan seluas tile berkurang.
- NOT VERIFIED: kompilasi/tes CI, tampilan, overdraw dan gpu p90 di perangkat.

## Batch 859 — Ornamen, slider, kerangka muat, header statis (tahap 3)
- Ornamen tema, slider, rak editorial, header playlist: bidang rata bertingkat, 0 gradien.
- Kerangka muat tak lagi beranimasi: satu pita kilap statis.
- Temuan: log v858 (build 717) tema Neumorphism gpu p90 ~22-45 ms, median masih sekitar acuan v856. Membuang gradien TIDAK menurunkan beban GPU.
- NOT VERIFIED: kompilasi/tes CI v859, tampilan di perangkat.

## Batch 858 — Now Playing, Pengaturan, Lock Screen statis (tahap 2)
- Glow, bayangan lantai, kaca sampul: cakram dan pita rata bertepi keras; latar Now Playing satu warna wash, aksen tak lagi ditransisikan.
- Lencana, medali, permata Pengaturan/PIN dan rim panel: warna rata, 0 gradien; titik PIN langsung berganti.
- NOT VERIFIED: kompilasi/tes CI v857-858, tampilan, dan penurunan gpu p90 di perangkat (hanya cek sintaks + penjaga sumber lokal).

## Batch 857 — Tema Neumorphism statis tanpa gradien (tahap 1)
- Latar root Tactile/Neumorphism jadi satu warna rata; wash gradien layar penuh dibuang.
- Tile, hairline gilt, permata, kunci tab, fillet sampul, saklar, placeholder sampul, garis mini player: warna rata bertepi keras (ilusi cahaya kiri-atas), 0 gradien.
- Tekan tile dan saklar langsung berganti keadaan, tanpa interpolasi.
- NOT VERIFIED: kompilasi/tes CI, tampilan, dan penurunan gpu p90 di perangkat (hanya cek sintaks lokal).

## Batch 856 — Tile Neumorphism tanpa lapisan gradien
- Wash anggur diam dilebur ke warna muka tile (dulu gradien transparan seluas tile tiap frame); aktif/ditekan tetap menyala.
- Log `FrameStats` kini memuat tema: `layar=<tab>/<TEMA>`.
- NOT VERIFIED: kompilasi/tes CI v855-856, tampilan dan penurunan beban GPU di perangkat.

## Batch 855 — Kurangi frame tanpa henti
- Judul mini player bergeser hanya saat diputar, satu putaran per judul.
- Pemanasan tiga tab (v854) dibatalkan: kembali ke 1 halaman tetangga (memori GPU; log sesudah v854 lebih berat, sampel kecil).
- Belum selesai: biaya per frame tinggi (gpu p90 ~20-70 ms di log 29/12); sumbernya belum terbukti.
- NOT VERIFIED: kompilasi/tes CI v855, perangkat.

## Batch 854 — Pindah tab tanpa susun ulang
- `AppNavHost` tak lagi membaca state pager saat komposisi (dulu seluruh layar tersusun ulang di tengah geseran).
- Ketiga tab tetap tersusun; dipanaskan 1 halaman per 2 frame sesudah frame pertama. Hanya Pengaturan yang menyimak halaman menetap.
- NOT VERIFIED: kompilasi/tes CI v854, kehalusan dan waktu buka di perangkat.

## Batch 853 — CI hijau lagi + build rilis matrix
- Akar run #824: penjaga `SettingsPagesTest` masih memakai teks `BackHandler` pra-pager; disesuaikan. Kode aplikasi tidak berubah.
- `build.yml`: kaki matrix `test` + `apk` paralel, job `rilis` menerbitkan hanya bila keduanya hijau; secret signing hanya di kaki `apk`.
- CHANGELOG dipangkas ke 15 batch terakhir (yang lama ada di riwayat git).
- NOT VERIFIED: kompilasi/tes/R8 v852-853, jalannya workflow baru, besar percepatan.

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
