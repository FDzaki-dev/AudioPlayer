# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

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
