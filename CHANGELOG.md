# Changelog

[← README](README.md) · [PROJECT_STATE](PROJECT_STATE.md) · [Arsip <= 779](docs/archive/CHANGELOG_ARCHIVE_b001-779.md)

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
