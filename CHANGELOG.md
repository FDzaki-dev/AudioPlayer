# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

## Batch 908 — Kota Nada: tombol pas ukuran
- Tombol widget penuh jadi 34/40dp, muka + ikon satu bitmap (tak menabrak judul, tak bergeser).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 907 — Kota Nada: judul vs emblem, bingkai sampul
- Judul/artis berhenti sebelum emblem; pelat sampul ganda dibuang.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 906 — skin bawaan "Kota Nada"
- Widget & bubble bawaan: kota equalizer, pelat bergradien, tombol timbul, emblem menara siaran + rasi asimetris.
- Skin bubble Space animasi lama dan tesnya dihapus (tak terpakai).
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 905 — pemilih skin & hierarki hub
- Skin: satu baris per permukaan (skin aktif tertulis) -> lembar ubin berwarna.
- Hub: judul fungsi, warna ikon berbeda, Dukungan diringankan.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 904 — hierarki & simetri UI
- Skin: pilih sasaran lalu kisi 2 kolom; Personalisasi diberi judul Aplikasi; mini player sejajar kartu dan bilah tab (16dp).
- Handle bubble Synthwave di tepi jadi cakram polos.
- NOT VERIFIED: kompilasi, tes, perangkat.

## Batch 903 — Synthwave: pembatas pelat judul
- Bingkai magenta di luar pelat judul (widget penuh).
- NOT VERIFIED: kompilasi, tes, perangkat.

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

