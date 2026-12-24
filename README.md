<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" alt="Ikon SONIX">

# SONIX

**Pemutar musik Android untuk koleksi lokal Anda.**<br>
Ringan, offline-first, tanpa iklan dan tanpa pelacakan.

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4?logo=jetpackcompose&logoColor=white)
[![Rilis APK](https://github.com/FDzaki-dev/AudioPlayer/actions/workflows/build.yml/badge.svg)](../../actions/workflows/build.yml)

### [⬇️ Unduh APK terbaru](../../releases/latest)

[Fitur](docs/FEATURES.md) · [Arsitektur](docs/ARCHITECTURE.md) · [Pengembangan](docs/DEVELOPMENT.md) · [Roadmap](docs/ROADMAP.md) · [Changelog](CHANGELOG.md)

</div>

---

SONIX memutar musik yang sudah ada di ponsel Anda, tanpa akun dan tanpa langganan. Dibangun dengan Kotlin, Jetpack Compose, dan Media3 ExoPlayer, dengan fokus pada pemutaran latar yang andal, pengelolaan pustaka yang nyaman, dan tampilan yang bisa dipilih sesuai selera.

## ✨ Sorotan

| | |
|---|---|
| 🎧 **Pemutaran** | Latar belakang, kontrol lock screen, gapless atau fade halus, sleep timer |
| 🎛️ **Suara** | Equalizer dengan preset sendiri, kecepatan 0.5x–2x, lewati keheningan |
| 📚 **Pustaka** | Playlist manual dan otomatis, favorit, pencarian, edit tag MP3 |
| 🎤 **Lirik** | Ambil otomatis atau tempel sendiri, tersinkron format LRC |
| 🧩 **Di luar aplikasi** | Widget, mini player mengambang, Quick Settings Tile |
| 🔐 **Privasi** | Kunci PIN dan sidik jari, vault untuk lagu pribadi |

Daftar selengkapnya: **[docs/FEATURES.md](docs/FEATURES.md)**

## 📲 Instalasi

1. Buka **[rilis terbaru](../../releases/latest)** lalu unduh berkas `.apk`.
2. Izinkan pemasangan dari sumber tersebut saat Android memintanya.
3. Buka SONIX dan berikan izin akses audio.

## 🔒 Privasi

Pemutaran dan data pustaka diproses di perangkat. Internet hanya dipakai untuk mengambil lirik dari [LRCLIB](https://lrclib.net) (mengirim nama artis dan judul lagu) serta memeriksa dan mengunduh pembaruan dari GitHub. Tidak ada iklan maupun analitik.

## 🛠️ Untuk Pengembang

Build berjalan otomatis lewat [GitHub Actions](../../actions) setiap push ke `main`. Build lokal memakai Gradle 8.14.3 dan JDK 17:

```bash
gradle assembleDebug
```

| Dokumen | Isi |
|---|---|
| [Arsitektur](docs/ARCHITECTURE.md) | Alasan di balik keputusan teknis |
| [Pengembangan](docs/DEVELOPMENT.md) | Build, testing, penomoran versi |
| [Kontribusi](.github/CONTRIBUTING.md) | Aturan perubahan |
| [Status verifikasi](docs/STATUS.md) | Yang sudah dan belum teruji |
