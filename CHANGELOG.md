# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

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

## Batch 881 — Isian dekorasi per tema
- Skin widget/bubble: objek khas tema di dalam badan + ornamen tombol Play bubble.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 880 — Bingkai gimmick per tema
- Skin widget/bubble: latar ramai dihapus; tiap tema mendapat bingkai khasnya sendiri di pita tepi.
- NOT VERIFIED: kompilasi/tes CI, perangkat.

## Batch 879 — Skin penuh permukaan & transisi tab luwes
- Skin widget/bubble: suasana per tema menutupi seluruh permukaan + bibir relief; tombol bubble timbul.
- Tab: isi diganti seketika lalu meluncur + memudar masuk; usap mengikuti jari.
- NOT VERIFIED: kompilasi/tes CI, perangkat, waktu GPU.

## Batch 878 — Tab fade & wajah skin per tema
- Tab: satu halaman tersusun; pindah = fade keluar lalu masuk (tanpa geser/tumpuk). Usap tetap berfungsi.
- Skin widget & bubble: gradasi + motif khas 9 tema, dipanggang sekali.
- Aurora: gradien latar dirasterkan ke lapisan cache.
- ArchUnit: `SurfaceSkinHub` tak lagi memanggil `WidgetUpdater` (listener di Application).
- NOT VERIFIED: kompilasi/tes CI, perangkat, waktu GPU.

