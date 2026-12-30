# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 902 — bayangan, pemisah marquee, kilauan
- Elevation bubble dibuang (kotak bayangan terpotong); bayangan teks judul widget dibuang; titik putih di Play dibuang.
- Marquee widget: garis `|` antar putaran judul. Synthwave: kilauan asimetris tambahan.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 901 — Synthwave: samakan dengan pratinjau
- Matahari bercelah sama dengan pratinjau; perahu jauh + bintang kanan kini tampil di 310dp (sebelumnya tersembunyi).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 900 — Synthwave: detail tambahan
- Awan bergaris, bintang empat sudut, perahu jauh (widget penuh).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 899 — Synthwave: palem & lukisan
- Palem digambar ulang (batang meruncing, pelepah bersirip); grafiti diganti lukisan senja berperahu, camar, emblem delta, kisi.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 898 — skin Synthwave (9/9): Senja Palem + grafiti
- `widget/SynthwaveSkin.kt` baru; pemilih skin memakainya, `Engraver` lama (tak terpakai) dihapus.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 897 — SpotBugs sisa + pratinjau Synthwave
- `ThemeSkinPainter.beads`: `zipWithNext` (list dibuang) diganti loop indeks (UC_USELESS_OBJECT).
- Pratinjau Synthwave 3 opsi (belum diterapkan).
- NOT VERIFIED: CI, perangkat.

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
