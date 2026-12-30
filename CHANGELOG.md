# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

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
