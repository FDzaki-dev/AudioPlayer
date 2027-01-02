# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 947 — blur latar Aurora diperhalus

- `au_scene.webp`: sigma blur 7 -> 2.5.

## Batch 946 — latar Aurora blur

- `au_scene.webp`: redaman pudar Batch 945 diganti blur yang dibakar ke gambar; warna pekat kembali.

## Batch 945 — latar Aurora diredam

- `au_scene.webp`: kontras, saturasi, dan sorotan diturunkan agar panel di atasnya terbaca.

## Batch 944 — latar Aurora baru

- Latar Aurora diganti satu gambar statis baked (`res/drawable-nodpi/au_scene.webp`): tirai aurora, meteor, gunung salju, danau. Gradien dan ornamen lama dicabut.

## Batch 943 — sampul dan panel lembar
- Bayangan lantai dan kaca/vignette sampul dibuang; bingkai jadi cincin; grup lembar Kontrol garis tepi saja.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 942 — sisa merah Sedang Diputar
- Halo sampul dan kilau diagonal dibuang; pita bayangan tak bertumpuk; isi tembus ubin lembar + dok aksi dihapus (garis tetap).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 941 — overdraw Sedang Diputar
- Latar dipanggang jadi satu bitmap opak; offscreen konten hanya untuk Phosphor.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 940 — temuan CI run 360 + overdraw bilah
- `BarSkin`/`BarScenery` pindah ke paket `skin` (ArchUnit ui->widget). 5 temuan SpotBugs diperbaiki. Bilah nav: bayangan/ketebalan hanya sabit yang terlihat.
- NOT VERIFIED: kompilasi, ArchUnit, SpotBugs, perangkat.

## Batch 939 — perbaikan tes CI run 896
- `CARD_MIN_DP` 132 -> 126: dengan jarak kartu 24dp, kartu di layar 360dp = 127dp dan kartu ketiga tetap mengintip 0,3.
- NOT VERIFIED: CI, perangkat.

## Batch 938 — kurangi overdraw
- Nav: 1 bayangan + 1 ketebalan; sumur 3 operasi gambar. Space tak lagi mengecat dobel.
- NOT VERIFIED: kompilasi, tes, perangkat, overdraw terukur.

## Batch 937 — jarak mentok (ACC)
- Album 32/40dp, pil+pintasan 20dp, kartu Beranda 24dp, seksi 52dp, baris lagu 24dp.
- Keterangan sampul menjorok 6dp mengikuti sudut; judul album boleh 2 baris.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 936 — mendarat tanpa snap
- Halaman tujuan disusun setelah sumur berhenti (dulu 0,08 tab sebelumnya, frame berat memotong ekor pegas).
- NOT VERIFIED: kompilasi, tes, perangkat, framestats.

## Batch 935 — pendaratan navigasi mengalir
- Lepas jari: sumur, skala bilah, dan tarikan ujung berpegas (tanpa `snapTo`); halaman disusun saat sumur hampir mendarat.
- NOT VERIFIED: kompilasi, tes, perangkat, framestats.

## Batch 934 — fade menunggu halaman siap
- Cross-fade mulai setelah halaman tujuan tersusun, 240ms; data tetap dimuat lewat status muat halaman.
- NOT VERIFIED: kompilasi, tes, perangkat, framestats.

## Batch 933 — transisi halus
- Isi tab cross-fade 280ms (dua halaman hanya selama transisi); sumur rel dan pil bilah meluncur berpegas.
- NOT VERIFIED: kompilasi, tes, perangkat, framestats.

## Batch 932 — perbaikan kompilasi CI run 890
- `NavDeck.kt`: properti `dp` bentrok dengan ekstensi `Int.dp` -> `unit`.
- NOT VERIFIED: kompilasi, tes, perangkat.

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

