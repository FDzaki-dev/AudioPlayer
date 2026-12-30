# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 896 — anti salah sentuh bubble + SpotBugs
- Hanya lingkaran sampul yang membuka app; badan pill cuma bisa digeser; tahan lama diabaikan; jeda 500 ms setelah expand.
- PhosphorSkin & ThemeSkinPainter: loop float dan cek ganjil dirapikan (dugaan temuan run #309; SARIF tidak tersedia).
- NOT VERIFIED: kompilasi, tes, SpotBugs, perangkat.

## Batch 895 — Klein: warna pekat & handle jelas
- Palet disetel ulang: navy pekat, krem hangat, oranye jenuh (aplikasi, widget, bubble, latar).
- Bubble Klein: lencana tepi oranye bercincin krem, chevron beralas, redup idle 45% -> 85%.
- NOT VERIFIED: kompilasi aplikasi/tes CI, perangkat.

## Batch 894 — Klein kalem & seragam
- Palet navy-krem-oranye berkontras lebih lembut: aplikasi (terang + gelap), widget, bubble.
- Aplikasi: sudut nyaris persegi, latar baru bermotif widget, tombol putar oranye (mini player + Now Playing).
- Tes nilai token/sudut disesuaikan.
- NOT VERIFIED: kompilasi aplikasi/tes CI, perangkat.

## Batch 893 — Klein disamakan dengan pratinjau
- Posisi/ukuran balok, garis arsir, kisi, kepala panah, pelat judul diukur ulang dari pratinjau.
- NOT VERIFIED: tes CI, perangkat.

## Batch 892 — Klein Brutalist berlapis
- Widget + bubble: kisi biru, bidang miring, panah, silang, balok isometrik; digambar kode, mengikuti ukuran.
- Tombol persegi krem/oranye berglif tinta; pelat judul navy bergaris oranye.
- NOT VERIFIED: tes CI, perangkat (hanya `KleinSkin.kt` yang dikompilasi terhadap tiruan `android.graphics`).

## Batch 891 — Space "lepas landas" (dikunci) berlapis
- Widget + bubble: nebula, komet, bulan-roket, planet bercincin, lintasan (`sp_*`); tombol jendela berpaku.
- Aurora: bubble ikut berlapis (`au_mini` dihapus).
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 890 — Aurora berlapis (mengikuti ukuran widget)
- Adegan dipecah: langit, gunung+danau, cemara/kristal kiri & kanan, salju; `au_scene` dihapus.
- Pelat judul & tombol samping bubble Aurora: navy seperti pratinjau.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 889 — Aurora "lanskap malam" (dikunci) + 2 perbaikan Liquid Glass
- Aurora: adegan PNG dari pratinjau (`au_*`), tombol permata segi enam, bibir gradien sampul/judul/bubble.
- Fix: bayangan kotak Play bubble; gelembung besar terpotong pelat judul.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 888 — Liquid Glass "kaca cair" (dikunci)
- Skin widget + bubble: lelehan kaca, tetesan beriak, prisma, spektrum, gelembung, embun; sprite PNG `lg_*` (drawable-nodpi) dari konsep pratinjau.
- Widget penuh: tombol jadi kubah kaca dengan glif putih.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 887 — Phosphor CRT asimetris (dikunci)
- Bingkai berat kiri-bawah, radar, simbol khas CRT (kaset, disket, joystick, antena, sinyal, osiloskop).
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 886 — Quiet Luxury "emas guilloche" (dikunci)
- Bingkai emas, guilloche, mahkota, bintang; widget penuh: kunci G, not, piringan hitam, medali Play, pigura.
- Widget: tombol Play burgundy untuk Quiet Luxury.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 885 — Tactile "teras timbul" & judul terbaca
- Tactile: teras bertingkat tak simetris + manik (opsi A, dikunci).
- Semua skin tema: pelat judul widget pekat 90% warna casing.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 884 — Skin Apple "titanium cair" (dikunci)
- Pita logam tak simetris, garis ukir, tetesan, garis biru; menipis di ukuran pendek/bubble.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 883 — Skin Apple (tahap 1/9)
- Rangka titanium, kapsul kamera, ukiran garis Jenewa + skala bezel, ornamen sudut, emblem lensa.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 882 — Bingkai ukir & medali
- Skin widget/bubble digambar ulang: bingkai cetak berlapis, manik dan guilloche, ornamen sudut, mahkota, medali berfaset.
- NOT VERIFIED: kompilasi/tes CI, perangkat.
