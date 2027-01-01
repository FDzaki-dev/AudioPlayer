# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 931 — navigasi 3D v5 (ACC)
- Kapsul penuh, ketebalan + bayangan lunak, rim terang; sumur bercincin, bayangan dalam berlapis, bibir sabit.
- Rel 104dp; isi tab terpilih turun 2dp.
- NOT VERIFIED: kompilasi, tes, perangkat, GPU.

## Batch 930 — navigasi 3D: pelat timbul, tab terpilih cekung
- Rel landscape dan bilah bawah potret sesuai mockup nav 3D v1 (`ui/theme/NavDeck.kt`), warna ikut tema.
- Bentuk khusus Klein/Synthwave pada bilah bawah diganti bentuk seragam.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 929 — landscape: sampul album + inset rel
- Grid Album landscape adaptif (>= 150dp per kolom), bukan 2 kolom raksasa.
- Rel: inset kembali berlaku (dibatalkan `consumeWindowInsets` induk di 927).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 928 — perbaikan tes + log gagal pindah ke Cek Kode
- `LibraryRailTest` (CI run 887): kontrak `recentSongs = recentSongs` dikembalikan.
- `SNX_gagal` diterbitkan "Cek Kode" (`workflow_run`), tidak lagi "Rilis APK".
- NOT VERIFIED: tes, workflow baru.

## Batch 927 — landscape: rel sampai tepi + Pustaka tahap 2
- Rel navigasi mengisi area kamera; inset dipakai di dalam rel.
- Pustaka HP landscape: aksi + kategori di kolom kiri; strip "Terakhir diputar" disembunyikan. Dua kolom lagu BELUM.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 926 — landscape tahap 1: mini player di baris judul
- HP landscape: judul tab + mini player satu baris, konten di bawahnya (tak tertimpa). Judul ganda di Beranda/Pustaka/Pengaturan disembunyikan.
- 5 berkas karena kontrak judul bersama (`LocalTitleDocked`).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 925 — landscape HP
- Panel Now Playing samping hanya bila tinggi jendela >= 480dp; HP landscape kembali satu panel + mini player.
- Mini player maksimum 520dp.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 924 — mini player = bar 10 tema (tahap 2)
- `MiniPlayerBar` memakai `BarSkin`/`BarMetrics`, ikut tema aplikasi; tambah prev/next; geser-tutup, ketuk-buka, garis progres tetap.
- Kontrak berubah (parameter baru di `MainActivity`); tes mini player Klein lama diganti karena desainnya diganti.
- NOT VERIFIED: kompilasi, tes, perangkat, tampilan.

## Batch 923 — bar: teks tidak lagi ditabrak hiasan
- Lajur kiri pelat dicadangkan untuk detail; detail 5 tema digeser ke dalamnya.
- Sampul Aurora/Klein dipotong serong mengikuti bingkai.
- NOT VERIFIED: kompilasi, tes, tampilan.

## Batch 922 — bar widget lurus-3D (ACC)
- Tepi tebal, bayangan jatuh, tombol kubah, emblem menonjol; judul berhenti sebelum emblem.
- Lingkungan bingkai + detail minor 10 tema di `widget/BarScenery.kt` (file baru: memisahkan gambar dari geometri).
- NOT VERIFIED: kompilasi, tes, perangkat, tampilan.

## Batch 921 — hiasan bar 10 tema selalu tampil
- Ambang 118dp dibuang (emblem tak pernah tampil di HP ~306dp); ukuran bar kini proporsional lewat `BarMetrics`.
- Detail tiap emblem ditambah, sisi kiri memudar di bawah judul.
- NOT VERIFIED: kompilasi, tes, perangkat, tampilan.

## Batch 920 — perbaikan kompilasi widget
- `wellRes`/`wellTint` dipindah ke luar blok `else` bar (CI run 879 gagal).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 919 — Widget satu baris: bar 10 tema (tahap 1)
- Layout baru `widget_player_bar` + `widget/BarSkin.kt`: sampul berbingkai, pelat judul + artis + hiasan, pil prev/play/next.
- Aktif pada tinggi compact & lebar >= 280dp; hiasan tampil bila pelat >= 118dp. Widget lain & bubble tidak berubah.
- Label tombol Putar/Jeda widget bar mengikuti status.
- NOT VERIFIED: kompilasi, tes, perangkat, tampilan.

## Batch 918 — Pengaman kliping rounded widget
- Semua bingkai masuk 2dp dengan radius mengikuti sistem; hiasan sudut bawah mengecil pada widget pendek.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 917 — Phosphor CRT: emblem jadi instrumen
- Bank jarak sepusat radar, piringan arah 72 takik, kolom BRG/SIG, penanda sasaran, penggaris atas.
- NOT VERIFIED: kompilasi, tes, perangkat.

