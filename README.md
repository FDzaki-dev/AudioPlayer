# SONIX

> **Status verifikasi** (ringkas; daftar lengkap + konteks tiap batch: `PROJECT_STATE.md`; teks README lama: `docs/archive/README_ARCHIVE.md`):
> - Batch 786: animasi ambient tak lagi membeku + widget Phosphor CRT berbingkai dinamis — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 783: tema Calm Retro diganti Phosphor CRT (palet blueprint v3 + ornamen statis; kunci identitas tetap) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 777: Library dirombak struktur (satu tombol ⋮ per baris + kolom teks 200dp, baris Putar Semua/Acak, huruf pemisah A–Z, baris 84dp) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 776: perbaikan penjaga tes Library (CI run 749 v775: kompilasi + 720/721 tes lulus) — NOT VERIFIED (menunggu CI).
> - Batch 775: tab Library lebih lega dan premium (kepala judul besar + ringkasan, ikon urutan, baris 82dp, avatar Artis/Folder) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 774: detail playlist (manual + otomatis) mengadaptasi panduan DiscoverWeekly (banner judul besar, deskripsi + lencana, sampul/acak/putar, chip aksi) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 773: Beranda mengadaptasi panduan Spotify (pil filter seksi, grid pintasan 2 kolom, sampul 8dp) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 772: tab Beranda lebih lega ala Spotify (jarak seksi 32dp, kartu mengikuti lebar layar 132-176dp) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 771: retensi kunci aplikasi (Pengaturan > Keamanan > Kunci Otomatis: Langsung/30 detik/1/5/15 menit; default Langsung) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 770: saklar on/off "Sembunyikan dari Recents Saat Memutar" (Pengaturan > Pemutaran; default aktif, berlaku langsung) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 769: baris tab Pengaturan + sheet Kontrol Lanjutan saat ditekan menjadi sumur cekung (tema non-Klein; bukan lagi wash datar) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 766: Klein Brutalist gelap disetel ke paket v5 Calm Dark (palet kalem, dwi-tepi, ekstrusi bertingkat, latar recolor) — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 765: keterbacaan Klein gelap (aksen teks >= 4,5:1, teks isi dilunakkan) + peran Space + analisis CI satu invocation — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 757: sheet Kontrol Lanjutan penuh, tak gampang tertutup, tanpa pantulan — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 756: tab Library (Lagu) lega — baris tanpa marquee, durasi di baris artis, banner ringkas — NOT VERIFIED (menunggu CI + uji di perangkat).
> - Batch 746: semantik TalkBack Beranda + pemilih lagu — NOT VERIFIED (menunggu CI + uji TalkBack di perangkat).
> - Batch 745: semantik TalkBack bilah posisi Now Playing + baris lagu/grup/playlist Library — NOT VERIFIED (menunggu CI + uji TalkBack di perangkat).
> - Batch 733: ekspor logcat v2 (triase, temuan, snapshot perangkat) + README diciutkan — kompilasi Android/detekt/SpotBugs/lint/ArchUnit dan perilaku di perangkat NOT VERIFIED (menunggu CI + log ekspor baru).
> - Batch 732: handle sheet Info Lagu (tarik ke bawah/ketuk = tutup) — NOT VERIFIED (menunggu CI + rekaman uji).
> - Batch 724-731: skala UI global, handle ≡ geser langsung, memo sampul widget, Info Lagu — status per batch di `PROJECT_STATE.md`.
> - Item "NOT VERIFIED" = BELUM beres, bukan lulus.

Audio player Android — Kotlin + Jetpack Compose + Media3 ExoPlayer. 100% offline, tanpa izin
INTERNET sama sekali.

### 📥 Unduh Aplikasi
**[⬇️ Download APK terbaru — GitHub Release](../../releases/latest)** — sudah ditandatangani
(signed), siap install langsung, tidak perlu build sendiri. Setiap push ke `main` otomatis
memicu build baru lewat GitHub Actions (lihat bagian [Build](#build)).

> **Mulai dari sini kalau ini sesi/percakapan baru:** baca `PROJECT_STATE.md` (status + rule
> aktif), `CHANGELOG.md` (histori tiap batch), dan bagian "Keputusan Arsitektur" di bawah
> sebelum mengubah apa pun — terutama sebelum menyentuh `PlaybackService.kt`, `AppLockStore.kt`,
> atau `app/build.gradle.kts`. Konteks percakapan lama tidak ikut ke sesi baru.

## Daftar Isi
- [📥 Unduh Aplikasi](#-unduh-aplikasi)
- [Fitur v1](#fitur-v1)
- [Standar Penomoran Versi](#standar-penomoran-versi)
- [Keputusan Arsitektur](#keputusan-arsitektur)
- [Testing](#testing)
- [Belum selesai / dalam pengerjaan](#belum-selesai--dalam-pengerjaan)
- [Catatan jujur soal Gapless Playback](#catatan-jujur-soal-gapless-playback)
- [Build](#build)
- [Rencana v2](#rencana-v2-belum-dibuat)

## Fitur v1
- Scan otomatis semua file audio di perangkat via MediaStore (mendukung codec mainstream: MP3, AAC/M4A, FLAC, WAV, OGG/Vorbis, OPUS, AMR — apa pun yang bisa diindeks sistem)
- Tab **Lagu** (semua lagu, urut judul) dan **Folder** (dikelompokkan per folder, folder = playlist)
- Playback background via foreground service (Media3 `MediaLibraryService`, mendukung Playback Resumption resmi) + kontrol di notification/lock screen
- Now Playing: album art, seek bar, shuffle, repeat (off/all/one), play/pause/next/prev. Shuffle
  (tombol player & "Shuffle All" Home) pakai custom anti-repeat-nearby engine sejak Batch 498 —
  lagu yang barusan diputar (lihat "Baru Diputar") dan lagu sama persis bersebelahan langsung
  dihindari, bukan urutan acak murni Media3. Detail teknis: `CHANGELOG.md` § Batch 498
- Mini player persisten di bagian bawah layar — **swipe kiri/kanan untuk membatalkan** (playback berhenti total, antrean dikosongkan; bar meredup mengikuti jari + tick getar) dan bisa **diurungkan** lewat tombol "Urungkan" di Snackbar (lagu, posisi, repeat/shuffle/kecepatan dipulihkan persis)
- Dark mode default
- Pencarian (search) judul/artis di Perpustakaan
- Sleep timer (10/15/30/45/60 menit)
- Kecepatan putar (0.5x–2x), tersimpan otomatis lintas sesi (dipulihkan tiap app dibuka ulang)
- Resume otomatis dari posisi terakhir setelah app ditutup — **mini player ikut sinkron begitu app dibuka kembali** (Batch 476), baik saat PlaybackService masih hidup di belakang layar (musik jalan dari widget/headset/bubble/lock screen) maupun saat proses ikut mati total, alih-alih tampil kosong/reset sampai lagu berikutnya diputar
- Favorit lagu
- **Antrean putar (Queue)**: lihat antrean, naik/turunkan urutan, hapus dari antrean, lompat langsung ke lagu manapun, plus aksi "Putar Berikutnya" / "Tambah ke Antrean" via tekan-lama pada lagu di Perpustakaan
- **Beranda pintar**: bagian "Baru Diputar" dan "Paling Sering Diputar" otomatis terisi dari riwayat dengar, tanpa perlu aksi manual dari user
- **Playlist manual**: buat playlist sendiri lintas folder/album/artis, isi lewat "Tambah ke Playlist" (tekan-lama lagu), atur urutan, hapus lagu, ganti nama, atau hapus playlist — tersedia di tab Playlist pada Perpustakaan
- **Playlist Otomatis (Smart Playlist)**: berbeda dari playlist manual — atur aturan sekali (folder, genre, rentang durasi, rating minimum, rentang tahun rilis, kata kunci judul/artis/album), lagu yang cocok (termasuk lagu baru yang ditambahkan belakangan) otomatis ikut masuk tanpa perlu diisi manual. Tersedia di tab "Otomatis" pada Perpustakaan (dropdown "Lainnya")
- **Genre metadata**: dibaca dari tabel `Genres`/`Genres.Members` MediaStore (satu map id→nama dibangun sekali per scan, bukan query per-lagu) untuk lagu MediaStore, dan dari tag file langsung untuk lagu folder tambahan (SAF). Ikut dalam pencarian Perpustakaan & tersedia sebagai kriteria exact-match Playlist Otomatis
- **Info Lagu & menu ⋮ Perpustakaan** (Batch 726): menu ⋮ tiap lagu kini berjangkar ke tombolnya dan memuat Info Lagu (metadata + bitrate/sample rate/format/ukuran/folder), Edit Info Lagu, dan Bagikan; artis/album kosong ditampilkan "Tidak Diketahui"/kosong, bukan literal "<unknown>" MediaStore; Batch 727: Format/Nama Berkas/Bitrate rata-rata langsung tampil, sample rate menyusul, tombol Edit selalu terlihat
- **Edit Info Lagu (Tag Editor)**: tulis balik metadata (judul/artis/album/artis album/genre/komposer/no. track/no. disc) langsung ke file — tersedia lewat "Kontrol Lanjutan" di Now Playing. **Cakupan MVP saat ini**: lagu MediaStore format MP3 saja (lihat "Belum selesai / dalam pengerjaan" untuk batasan format lain & lagu folder tambahan)
- **Ringtone Cutter**: Now Playing → Kontrol Lanjutan → "Potong Nada Dering" — pilih rentang awal/akhir (1-60 detik) lalu simpan sebagai file baru ke Nada Dering/Notifikasi/Alarm sistem. File asli tidak pernah tersentuh; hasil otomatis muncul di pemilih nada dering bawaan Android (Pengaturan > Suara), aplikasi ini tidak set-as-default otomatis. **Cakupan MVP**: lagu MediaStore format MP3/AAC-M4A saja, 0 preview audio dari sheet potong
- **Vault Lagu Privat**: Pengaturan → Keamanan & Privasi → "Vault Lagu Privat" — sembunyikan lagu tertentu TOTAL dari Beranda/Library (beda dari "sembunyikan lagu" biasa yang murni toggle tampilan), dilindungi PIN 6 digit sendiri (independen dari PIN Kunci Aplikasi, hash+salt+lockout escalating sama seperti itu). Tambah/keluarkan lagu dari sheet Vault sendiri; nonaktifkan vault otomatis mengembalikan semua lagu ke tampilan normal (file fisik tidak pernah disentuh). **Cakupan MVP**: murni manajemen keanggotaan, belum ada tombol putar langsung dari sheet Vault (keluarkan dulu dari vault untuk memutar)
- **Statistik Dengar**: dashboard di Pengaturan → Perpustakaan & Data → "Statistik Dengar" — total lagu diputar, estimasi waktu dengar (durasi × jumlah putar), grafik tren 7 hari terakhir, jam favorit dengar musik (dari 24 jam-dalam-hari, seluruh riwayat), dan artis paling sering. Semua dihitung langsung dari data yang sudah dikumpulkan (`PlayStatsStore`/`ListeningHistoryStore`), plus 1 pencatat baru (`HourlyListenStore`) khusus untuk jam favorit
- **Repeat A-B & Bookmark Posisi**: dari Now Playing → Kontrol Lanjutan → "Repeat A-B & Bookmark". Tandai Titik A & B untuk mengulang satu bagian lagu terus-menerus (latihan musik/bahasa, podcast/audiobook) — direset otomatis tiap ganti lagu. Bookmark Posisi menandai beberapa titik favorit per-lagu (intro/reff/solo dll, diberi nama sendiri) untuk lompat cepat kapan pun, tersimpan permanen per lagu
- **Lirik**: tambahkan lirik sendiri per lagu (tempel teks biasa, atau format LRC `[mm:ss.xx]` untuk lirik yang otomatis mengikuti posisi putar dan auto-scroll) — atau pakai **Mode Tap-to-Sync**: tempel lirik polos, lalu tekan "Tandai Sekarang" per baris sambil lagu diputar untuk membuat versi tersinkron tanpa mengetik timestamp manual
- **Tema dinamis**: warna aksen di Now Playing & mini player otomatis diambil dari sampul album lagu yang sedang diputar
- **Kontrol volume** langsung dari Now Playing (slider attenuasi internal app, terpisah dari volume sistem)
- **Kelola folder**: pilih folder mana saja yang mau disertakan/dikecualikan dari pemindaian musik otomatis, **plus tambahkan folder tambahan lewat izin sistem** (Storage Access Framework) untuk memindai audio yang belum terdeteksi MediaStore — bekerja penuh offline/lokal, tidak ada koneksi internet yang terlibat
- **Widget lebih tahan banting**: diperbaiki supaya tetap merespons play/pause/next meski aplikasi sudah disingkirkan total dari recent apps — service langsung "lapor" ke sistem sebagai proses aktif begitu widget ditekan, sebelum sempat dibunuh oleh pengelola baterai agresif (relevan khususnya di skin seperti XOS/MIUI). Widget juga ikut update judul/artis/status main tiap kali lagu berganti
- **Mini Player Mengambang (Bubble)**: kontrol play/pause/prev/next mengambang di atas app lain (opt-in di Pengaturan, nonaktif default; butuh izin "tampil di atas app lain"). Bisa digeser (posisi tersimpan & di-clamp saat rotasi, geser dari tombol kontrol ikut memindah bubble), di-minimize jadi tab tepi layar (Service tetap hidup; area sentuh lebih lebar dari yang terlihat), dan otomatis meredup (~2,5 dtk) lalu menciut (~6 dtk) saat idle. Nyala otomatis begitu playback mulai dari widget/notifikasi/headset, plus **Quick Settings Tile**; foreground service ringan + auto-restart setelah reboot. Terbuka: posisi mentok tepi masih diinvestigasi (lihat `PROJECT_STATE.md`). Riwayat desain: `CHANGELOG.md` Batch 453-474.
- **Lewati Keheningan Otomatis**: percepat bagian hening di tengah/awal/akhir lagu saat diputar, pakai deteksi bawaan Media3/ExoPlayer (belum ada slider sensitivitas custom). Opt-in dari Settings (nonaktif default) — bisa memotong intro/outro yang memang senyap secara musikal, coba dulu lalu matikan lagi kalau terasa mengganggu
- **Pencocok Signature APK**: alat diagnostik di Perpustakaan (ikon sidik jari) — pilih dua file APK (versi lama & baru), langsung ketahuan apakah keduanya ditandatangani dengan key yang sama tanpa perlu install dulu. Kalau beda, laporan lengkap (nama package, versi, SHA-256 tiap file) bisa disalin ke papan klip lewat dialog khusus (bisa di-scroll penuh) — bukan cuma tombol OK polos kayak dialog instalasi Android
- **5 tema**: keluarga Apple (ikuti sistem, terang, gelap — palet iOS system color) plus dua identitas custom, salah satunya **Tactile** (spesifikasi Premium AMOLED Hybrid Glassmorphism: wajib gelap, dasar AMOLED near-black, permukaan kaca translusen, aksen biru restrain, bevel/bayangan gambar-tangan lewat satu helper `tactileEmboss()`). Tombol play/pause punya bentuk rounded-square + emboss taktil sendiri. Riwayat: `CHANGELOG.md` Batch 49-55.

  **Neumorphism — Burgundy & Champagne (Old Money)** (Batch 57-81, 563-569): identitas custom kedua, otonom penuh dari Tactile. Panel "dipahat dari material yang sama dengan kanvas" lewat dual soft-shadow multi-layer di `skeuEmboss()` (0 border, 0 tekstur grain; tertekan = *concave*). Palet burgundy/claret + champagne/sand di atas kanvas arang anggur (gelap) / perkamen hangat (terang), dikenali `isSkeuTheme()`; aksennya dipakai sebagai SISTEM (bilah tab, tombol play, seek bar, layar kunci, slider `ui/NeuSlider.kt`, saklar `ui/NeuSwitch.kt`). Typography sendiri (bobot lebih ringan, letterSpacing 0, lineHeight longgar). Dipilih lewat tab **Pengaturan**, tersimpan otomatis. Rincian: `CHANGELOG.md`; teks lengkap lama: `docs/archive/README_ARCHIVE.md` § D.
- **Tema Klein Brutalist** (Batch 759-760, fase 1; identitas ke-8, kunci `ultramarine`, terang & gelap): Neo-Brutalist Klein — mode terang kanvas Glacial Mist, mode gelap kanvas Abyssal Void (Batch 760), blok Klein Ultramarine, latar statis per mode (`res/drawable-nodpi/bg_klein_brutalist.webp` / `bg_klein_brutalist_dark.webp`), panel bersudut potong dengan border (tinta / Ice) dan bayangan padat (`brutalShadow()`, `ui/theme/UltramarineWell.kt`). Dikenali `isUltramarineTheme()`. Mode gelap (Batch 761, fase 2): kaset cekung per panel besar + lubang baut sudut + pembagi Pengaturan berupa alur ukiran (`ui/theme/BrutalRelief.kt`). Batch 762 (fase 3): tile/baris (`neuPressTile`/`neuRowTile`/`neuSurface`), bilah tab (`neuTrough`/`neuSlidingKey`) dan bentuk dalam mini player ikut bahasa brutalis — bentuk potong + border + bayangan keras, tekan = tenggelam (`ui/theme/BrutalTile.kt`); tombol bundar, saklar, dan pelat hero Now Playing masih lama (fase 5). Batch 763 (fase 4): efek tekan 3D — tile/baris/tombol timbul saat diam (bayangan keras + bevel) dan cekung saat ditekan (dasar bertinta Klein + dinding + bibir terang; `BrutalPressIndication`).
- **Halaman Pengaturan** (Batch 742): tab di navigasi bawah berbentuk hub 6 kategori — Tampilan & Tema (mode Sistem/Terang/Gelap + grid 7 identitas tema), Pemutaran, Keamanan & Privasi (PIN, sidik jari, Vault), Perpustakaan & Data (statistik, duplikat, cadangan, cache lirik), Tentang & Update (versi + Cek Update), Developer (signature APK, log diagnostik)
- **Filter Perpustakaan tersimpan**: tab yang terakhir dipilih (Lagu/Album/Artis/Folder/dst.) diingat di antar sesi
- **Onboarding**: layar selamat datang menjelaskan kenapa izin dibutuhkan sebelum dialog izin muncul, dengan fallback "Buka Pengaturan Aplikasi" kalau izin ditolak permanen
- **Optimalisasi**: pemindaian MediaStore kini terpusat satu kali di ViewModel (bukan diulang di setiap Beranda/Perpustakaan/Playlist), mengurangi kerja I/O berulang dan flicker loading tiap pindah tab
- **Navigasi gesture back**: gesture back sistem sekarang navigasi bertahap sesuai stack (Now Playing → Perpustakaan/Beranda), bukan langsung keluar aplikasi
- **Swipe lintas 3 tab** (Batch 435): geser horizontal di konten Beranda/Perpustakaan/Pengaturan untuk pindah tab — alih-alih harus tap ikon navigasi bawah/rail satu-satu. Berlaku di layout ponsel (NavigationBar bawah) maupun tablet/lipat (NavigationRail samping). Tidak aktif di layar Now Playing/Dashboard Statistik (supaya tidak rebutan dengan swipe next/prev lagu di piringan album)
- **Bottom nav bergaya iOS Jam** (Batch 437-452): kapsul mengambang dengan pill translucent (rim tipis) yang membungkus ikon + label sebagai satu blok, tanpa ripple (feedback = scale-down `bouncyPress`). **Geser jari langsung di bar** untuk pindah tab (gaya segmented-control; satu pill unified meluncur lintas kolom, ikon + label ikut lerp warna aksen 1:1 dengan jari); label tab ikut membesar/terang selama swipe konten (tanpa blur). `NavigationBarItem` M3 diganti `CustomNavBarTabItem` (0 kilatan abu-abu). Skeu tetap solid. Hanya NavigationBar ponsel, belum NavigationRail tablet/lipat. Dikonfirmasi device: pill normal + 0 seam/kilatan (Batch 449/451); label 0 ellipsis di font normal dan flick cepat berhenti tepat di kolom tujuan BELUM dikonfirmasi (Batch 452). Detail: `CHANGELOG.md`.
- **Now Playing lebih atmosferik**: backdrop blur dari album art (seperti Spotify/Apple Music) di belakang piringan hitam yang berputar, dipadu warna aksen dinamis per lagu
- **Micro-interaction**: tombol play/pause, shuffle, repeat, favorit, dan navigasi lagu kini punya animasi "bounce" halus tiap ditekan — bukan cuma ganti ikon instan (Batch 581: animasi skala tekan kini TANPA pantulan/overshoot)
- **Status bar & navigation bar** ikut mode terang/gelap tema aktif (ikon gelap di tema terang, ikon terang di tema gelap/Tactile) — bukan dipaksa satu arah
- **Shimmer skeleton loading** kini konsisten di Beranda (bentuknya persis kartu asli), bukan cuma spinner generik
- **Haptic diperluas**: reorder antrean, hapus dari antrean, dan berhasil tambah ke playlist masing-masing punya pola getar berbeda
- **Haptic terpusat** (`ui/theme/AppHaptics.kt`, Batch 511-514 & 709): semua getar lewat satu titik langsung ke motor getar (permission `VIBRATE`), tingkat "ketuk" vs "kuat" dibedakan, kategori media (Android 13+) agar tak ikut mati saat "getar sentuh" sistem off. HP dengan kontrol amplitudo memakai amplitudo penuh; HP tanpanya (mis. Infinix X6850) memakai denyut on/off kustom dengan tick beruntun dibatasi lajunya. Opsi umpan balik haptic di setelan sistem HP tetap perlu aktif.
- **Search dikelompokkan**: hasil pencarian dipisah per Artis / Album / Lagu (bukan satu list rata), plus riwayat pencarian terbaru saat kolom pencarian masih kosong
- **Transisi Now Playing**: piringan hitam "tumbuh" masuk dengan animasi scale-spring saat layar dibuka, alih-alih muncul instan penuh
- **Audio focus & "becoming noisy"**: auto-pause saat headset/Bluetooth dicabut, auto-duck saat ada notifikasi/telepon masuk
- **Radio otomatis & Mix Artis**: saat antrean habis (repeat off), pemutaran otomatis lanjut dengan lagu lain dari library (Batch 743: memutar lagu dari seksi otomatis Beranda — Baru Diputar dkk — kini menyisipkan sampai 40 lagu acak dari pustaka di belakang seksi, sehingga Shuffle/Repeat All tidak berputar di 13-15 lagu yang sama; saklar Radio OFF = perilaku lama); Beranda punya bagian "Mix: [Artis]" berdasarkan artis yang paling sering didengar
- **App icon adaptif**: ikon aplikasi diganti dari placeholder default Android Studio menjadi identitas "Ink & Brass" sendiri (piringan hitam brass di atas ink hitam), pakai format Adaptive Icon (`mipmap-anydpi-v26`) untuk Android 8+, dengan fallback PNG untuk versi lebih lama
- **Equalizer** (`EqualizerController.kt`): sheet di Now Playing — toggle, preset kuat buatan sendiri (Flat/Bass+/Treble+/Vokal+), preset bawaan perangkat, dan slider per band (menggeser/memilih preset otomatis mengaktifkan efek). **Preset Saya** (maks 20) + impor profil AutoEq `ParametricEQ.txt` (Batch 542; dipetakan sebagai PERKIRAAN kasar ke band perangkat, belum diuji di device). Tersimpan otomatis dan diterapkan ulang tiap sesi.
- **Gapless (Murni) vs Fade Halus**: dialog "Pengaturan Putar" sekarang menampilkan dua pilihan eksplisit, bukan cuma satu toggle fade — "Gapless (Murni)" membiarkan transisi alami tanpa campur tangan (default), "Fade Halus" menerapkan fade volume ±3 detik di tiap pergantian lagu (Batch 754: Sleep Timer & Pengaturan Putar kini bottom sheet berjarak lega — chip grid kecepatan/menit, kontrol 2 segmen Gapless/Fade Halus; saklar eksperimen Scheduling Dinamis, Audio Offload, Ducking Fokus Audio, Refresh Rate Tinggi dipindah ke Pengaturan › Developer)
- **APK release ditandatangani konsisten**: CI memakai keystore release asli (lewat secret GitHub) untuk build release, bukan debug key — install APK baru tidak perlu uninstall dulu. Otomatis jatuh ke debug key kalau secret belum diisi, jadi tidak pernah gagal build
- **Gesture swipe kecerahan & volume** di Now Playing: geser vertikal separuh kiri = kecerahan layar (override per-window, kembali otomatis saat layar ditutup), separuh kanan = volume SISTEM sungguhan (bukan penguat internal); indikator persentase mengambang. Geser horizontal di piringan hitam (lagu berikutnya/sebelumnya) tetap normal.
- **Keamanan kunci PIN**: hash PIN pakai PBKDF2 + salt unik per-instalasi (bukan SHA-256 polos), plus lockout berjenjang setelah 4x percobaan gagal (30 detik → 1 menit → 2 menit → maksimal 4 menit) — layar kunci menampilkan hitung mundur dan mengunci keypad selama masa lockout
- **Backup dikecualikan untuk data sensitif**: `app_lock` (hash PIN + status lockout) dikecualikan dari cloud backup & device transfer Android; data lain tetap ikut backup seperti biasa
- **Release build di-shrink** (R8 minify + resource shrinking; sejak Batch 687 nama TIDAK diacak lagi agar stacktrace di Log Diagnostik terbaca) — APK lebih kecil
- **Antrean (Queue) bisa di-drag**: pegangan drag baru di tiap baris antrean untuk mengurutkan ulang lewat tahan-geser, tombol panah atas/bawah tetap ada sebagai cara presisi/fallback
- **Undo untuk hapus**: hapus lagu dari antrean atau playlist memunculkan Snackbar "Urungkan" yang mengembalikan lagu persis ke posisi semula
- **Auto-refresh library**: perubahan file musik dari luar app (file manager, sinkronisasi) terdeteksi otomatis lewat pengamat MediaStore selagi app terbuka, tanpa perlu pencet "Pindai Ulang" manual
- **Log diagnostik lokal**: Pengaturan → Developer → Log Diagnostik (tab Logcat untuk ekspor logcat mentah atau laporan lengkap) — catatan error & crash tersimpan di file privat HP, tidak pernah dikirim ke mana pun (app ini tidak punya izin INTERNET sama sekali). Khusus untuk crash fatal (app tidak bisa dibuka sama sekali), tersimpan juga salinannya di `Documents/AudioPlayer/logs/crash_<waktu>.txt` — folder publik yang bisa dibuka pakai File Manager biasa tanpa root/ADB (Android 10 ke atas)
- **Playback Resumption**: musik bisa dilanjutkan dari lock screen / kontrol Bluetooth walau proses aplikasi sudah benar-benar mati (lewat mekanisme resmi Android `MediaLibraryService` + `onPlaybackResumption`), dan sesi tidak lagi mati otomatis hanya karena di-swipe dari Recents saat musik sedang dijeda
- **Penanganan error playback**: file yang dihapus/rusak saat sedang diputar memicu pesan + otomatis lompat ke lagu berikutnya, bukan diam macet tanpa penjelasan
- **Kilas Balik**: bagian "Kilas Balik: [label]" di Beranda, otomatis menampilkan lagu yang didengar persis di tanggal yang sama 1 tahun lalu, atau 6 bulan lalu, atau 1 bulan lalu (dicek berurutan dari yang terjauh, dipakai match pertama yang ada isinya) — berdasarkan riwayat dengar harian asli, bukan tebakan. Baru muncul setelah ada histori dengar minimal sebulan
- **Shake-to-Skip**: opsi di Pengaturan (nonaktif secara default — gesture fisik harus sengaja diaktifkan user) untuk lompat ke lagu berikutnya dengan mengocok HP selagi musik diputar. Pakai accelerometer dengan debounce (satu kocokan = satu skip, bukan rentetan), dan sensor cuma aktif selagi musik benar-benar berjalan — hemat baterai, tidak kepicu asal di kantong saat idle
- **Fling ala iOS** (Batch 364-380, `ui/theme/IosScrollPhysics.kt`): kurva fling meluncur panjang & mulus seperti UIScrollView, terpasang di seluruh 14 layar berscroll (Perpustakaan, Beranda, Antrean, Playlist Otomatis, Pengaturan, Statistik, Vault, Pilih Lagu, Kelola Perpustakaan, Deteksi Duplikat, Repeat A-B, Equalizer, Lirik). **Overscroll rubber-band iOS (`IosOverscrollFactory`) DICABUT Batch 581 — overscroll kembali bawaan platform.** Riwayat per layar: `CHANGELOG.md`.

## Standar Penomoran Versi
`versionCode` dan `versionName` (Batch 30, formula `versionName` diperbarui Batch 86) **sama-sama
otomatis**, keduanya turunan dari jumlah commit git (`gitCommitCount()` di `app/build.gradle.kts`)
— tidak ada lagi angka yang perlu diingat/dibump manual. `versionName` berpola
`MAJOR.MINOR.PATCH` dengan `MINOR = jumlah_commit / 50` dan `PATCH = jumlah_commit % 50` (jadi
genuinely naik seiring waktu — `1.0.x` → `1.1.x` → `1.2.x` dst — bukan nomor tengah yang beku
selamanya di `1.0` seperti skema lama), contoh commit ke-267 → `1.5.17`. `MAJOR` (`1`) tetap
konstanta yang di-set manual dengan sengaja — sama seperti hampir semua skema semver "otomatis"
lain (termasuk tooling semantic-release), bump MAJOR selalu butuh sinyal breaking-change dari
manusia, bukan sesuatu yang aman dihitung otomatis dari jumlah commit.

Konsekuensi praktis: nomor yang tampil di app (`Settings → AudioPlayer versi 1.5.17 (build 267)`)
dan nomor di tag GitHub Release/nama file APK (`AudioPlayer-v1.5.17-run42.apk`) **selalu
sama persis** — keduanya menghitung `git rev-list --count HEAD` dari commit yang sama lalu
formula MAJOR.MINOR.PATCH yang identik, jadi tidak mungkin drift, walau dihitung di dua tempat
terpisah (Gradle & `.github/workflows/build.yml`) dan tidak butuh salah satunya membaca dari yang
lain — kalau `commitsPerMinor` diubah di salah satu tempat, HARUS diubah sama di yang satunya
juga (dicatat sebagai komentar di kedua file).

Nama file ZIP hasil tiap batch pengembangan (`SONIX_v<N>.zip`, diperbarui Batch 446 dari nama lama `AudioPlayer-batchN-release.zip` — branding aktif app ini SONIX, lihat `app_name`/judul dokumen ini; `AudioPlayer`/`com.rudi.audioplayer` cuma nama teknis package/rootProject yang sengaja tidak ikut berubah) tetap melacak nomor batch percakapan, **bukan** versionName/versionCode — ini sengaja tetap terpisah, karena nomor batch melacak paket kerja per sesi chat, sedangkan versionName/versionCode melacak histori commit git; keduanya naik dengan kecepatan berbeda (satu batch chat bisa berisi banyak commit).

File APK hasil build dan asset GitHub Release membawa nomor versi di namanya, diakhiri `-run<nomor run>` (`AudioPlayer-v1.5.17-run42.apk`) — bukan nama generik statis, dan sengaja **tanpa** short commit hash di belakang supaya nama file tetap stabil/gampang dikenali. Penamaan ini dikerjakan di level workflow CI (`.github/workflows/build.yml`), bukan dobel dengan Gradle, biar tidak saling tabrak. Kata "release" yang dulu ada di antara versi & run number dihapus (Batch 107) — run number sendiri sudah cukup bikin nama unik per run, "release" di tengah cuma noise.

**Tag vs judul rilis (Batch 107)** — git tag (`v1.5.17-run42`, dipakai `tag_name` di workflow) tetap wajib menyertakan run number supaya unik per run (alasan sama seperti nama file APK di atas, lihat juga Batch 65). Judul rilis yang tampil di daftar Releases repo (`name` di workflow) SENGAJA dipisah dari tag — cuma nomor versi polos (`v1.5.17`, tanpa run number), biar daftar rilis di halaman repo enak dibaca. Keduanya diturunkan dari `$VERSION_NAME` yang sama persis di satu baris workflow, jadi tetap tidak mungkin drift satu sama lain maupun dari APK — cuma dua representasi berbeda dari angka yang sama (unik-untuk-tag vs minimalis-untuk-tampilan).

## Keputusan Arsitektur
Ringkasan kenapa, bukan cuma apa — supaya sesi kerja berikutnya (chat AI baru sekalipun) tidak perlu menebak ulang alasan di balik hal-hal yang tidak jelas kalau cuma baca kode.

- **`MediaLibraryService`, bukan `MediaSessionService`**: dibutuhkan spesifik untuk Playback Resumption resmi Android (kartu resume di System UI, kontrol lewat Bluetooth walau proses aplikasi sudah mati). `MediaSessionService` saja tidak cukup untuk fitur ini per dokumentasi resmi Media3.
- **Notifikasi cold-start terpisah** (`startForegroundColdStartNotification`): saat widget home screen ditekan sementara aplikasi benar-benar mati, harus ada notifikasi foreground service **instan** sebelum proses pemulihan antrean (query MediaStore, dst.) selesai — beberapa skin Android (XOS/MIUI dkk) membunuh proses baru dalam hitungan saat kalau belum ditandai foreground. Notifikasi ini sengaja sementara, digantikan notifikasi asli Media3 begitu lagu benar-benar mulai.
- **`onTaskRemoved` hanya mematikan sesi kalau antrean kosong**: sebelumnya juga mati kalau musik sedang dijeda, yang berarti kontrol lock screen ikut hilang setiap kali app di-swipe saat tidak sedang main lagu. Catatan jujur: ini perbaikan yang tidak cukup sendirian — lihat batasan Playback Resumption di bawah.
- **Log diagnostik lokal (`AppLogger`), bukan Crashlytics/Sentry**: app ini tidak punya izin INTERNET sama sekali dan itu bagian dari klaim privasinya (diverifikasi eksplisit: semua pemrosesan lokal di HP). Crash reporting pihak ketiga akan butuh izin itu.
- **`PinLockoutPolicy` dipisah dari `AppLockStore`**: murni supaya rumus lockout-nya bisa di-unit-test tanpa perlu Context/SharedPreferences.
- **`ShakePulseTracker` dipisah dari `ShakeDetector`** (Batch 27): pola sama seperti `PinLockoutPolicy` — state machine pulse-counting shake-to-skip (fix Batch 25) diekstrak murni dari `SensorEventListener`/`SensorManager` supaya bisa di-unit-test langsung, bukan cuma dianalisis dari baca kode.
- **`MusicRepository.deriveFolderName` & `LibraryFilterStore.shouldKeep` jadi pure function di companion object** (Batch 27): folder-name parsing dan filter gabungan folder/lagu-disembunyikan sebelumnya menyatu dengan kelas ber-Context, jadi tidak testable. `shouldKeep` sengaja menerima `folderPath`/`id` polos, bukan `Song` utuh — `Song.uri` bertipe `android.net.Uri` yang tidak aman dikonstruksi di unit test JVM murni (lihat bagian Testing di bawah).
- **`favoriteIds`/`selectedIds` pakai `ImmutableSet<Long>` (kotlinx.collections.immutable), bukan `Set<Long>` biasa**: `Set`/`List` bawaan Kotlin selalu dianggap *unstable* oleh Compose compiler (tidak ada jaminan compile-time bebas mutasi in-place), jadi composable manapun yang menerimanya sebagai parameter tidak bisa di-skip recomposition-nya sekalipun isinya sama persis — di `LibraryScreen`, ini bikin seluruh baris lagu yang sedang tampil ikut recompose setiap kali state lain yang tidak terkait berubah (mis. posisi playback yang tick tiap detik). Konsekuensinya: kalau ada `Set<Long>`/`List<T>` baru yang dikirim sebagai parameter ke composable list yang sering di-recompose, pertimbangkan pola yang sama, bukan `Set`/`List` polos.
- **Compose stability config (`app/compose_stability_config.conf`) menandai `android.net.Uri` sebagai stable**: `Song.uri` bertipe `Uri` (tipe platform yang tidak bisa diverifikasi compiler), yang bikin seluruh `Song` dianggap unstable walau field lainnya (Long/String) sudah stabil. `Uri` sendiri efektif immutable (tidak ada setter publik), jadi aman ditandai stable secara manual.
- **File config yang sama juga menandai `kotlin.collections.List` sebagai stable (Batch 413)**: `List` adalah interface (bisa dibungkus implementasi mutable seperti `ArrayList`), jadi Compose compiler selalu menandainya unstable — ini penyebab `List<Song>` di 10 layar (`HomeScreen`, `LibraryScreen`, `QueueSheet`, dkk.) tidak bisa skip recomposition walau `Song`-nya sendiri sudah fully stable. Diverifikasi dulu (Batch 413) codebase ini tidak pernah memutasi `List<Song>` in-place setelah masuk composition — reorder/hapus antrean selalu bikin copy baru via `toMutableList()` + reassign, bukan mutasi langsung — baru ditandai stable. Kalau ada kode baru nanti yang memutasi sebuah `List` secara in-place (bukan bikin copy + reassign) sementara list itu sudah dipegang composable, kontrak ini rusak dan UI bisa jadi stale karena recomposition yang harusnya jalan malah ter-skip.
- **`androidx.concurrent:concurrent-futures`, bukan `com.google.guava:guava` penuh** (Batch 28): satu-satunya alasan Guava ada di project ini adalah API session callback Media3 yang mengembalikan `ListenableFuture` — bukan kebutuhan Guava yang sesungguhnya (collections/cache/dst. tidak dipakai sama sekali). `concurrent-futures` menyediakan `CallbackToFutureAdapter` untuk konstruksi `ListenableFuture` async, dan tipe `ListenableFuture`-nya sendiri datang dari shim kecil `com.google.guava:listenablefuture:1.0` (dependency transitif, bukan jar Guava penuh).

**Batasan yang tidak bisa dihilangkan dari sisi kode:** HP dengan pengelolaan RAM agresif (sebagian skin Xiaomi/Oppo/Vivo, dan sebagian Samsung) tetap bisa membunuh proses aplikasi kapan saja kecuali user manual whitelist app itu di pengaturan baterai — ini keterbatasan Android, bukan sesuatu yang bisa diperbaiki murni lewat kode di app manapun.

Riwayat lebih detail per batch pengembangan ada di `CHANGELOG.md`.

## Testing
Semua test di `app/src/test` adalah **pure JVM test** (`testImplementation("junit:junit:4.13.2")`) — tidak ada Robolectric/instrumentation, tidak ada emulator. Konsekuensinya: hanya business logic yang benar-benar lepas dari `Context`/framework Android (SharedPreferences, ContentResolver, SensorManager, dst.) yang bisa ditest langsung. Pola yang dipakai berulang kali di proyek ini (`PinLockoutPolicy`, dan sejak Batch 27: `ShakePulseTracker`, `MusicRepository.deriveFolderName`, `LibraryFilterStore.shouldKeep`): pisahkan logika murninya ke fungsi/kelas pure, method instance yang butuh Context tinggal delegasikan ke situ tanpa ubah perilaku.

CI (`.github/workflows/build.yml`) menjalankan `gradle testDebugUnitTest` sejak Batch 27, sebelum step build APK — sebelum itu test yang ada di repo tidak pernah benar-benar dijalankan otomatis.

> Catatan per batch 543-632 (dulu di sini) dipindah ke `docs/archive/README_ARCHIVE.md` § B; histori lengkap: `CHANGELOG.md`.

`android.net.Uri` tidak bisa dikonstruksi aman di unit test JVM tanpa Robolectric —
`Uri.parse(...)` dkk mengembalikan `null` di bawah `isReturnDefaultValues = true`, bukan
placeholder aman. Dua pola dipakai tergantung situasi: (1) kalau fungsi pure-nya kita yang
tulis, ubah supaya menerima field mentah (`folderPath`, `id`) saja, bukan `Song` utuh
(`LibraryFilterStore.shouldKeep`); (2) kalau harus benar-benar ada objek `Song` utuh
(`LibrarySearchIndexTest`, karena fungsi yang ditest menerima `List<Song>`), pakai
`org.mockito:mockito-core` → `mock(Uri::class.java)` untuk dapat instance yang tidak throw,
tanpa peduli isinya.

**Batch 417** — audit cakupan test app-wide menemukan `DuplicateDetector.kt` (Gap List #2, pure,
0 Context/I/O) sebagai satu-satunya kelas pure yang belum punya test file sejak dibuat;
`DuplicateDetectorTest.kt` ditambah (12 test, fixture `mock(Uri::class.java)` sama seperti
`SmartPlaylistEngineTest`) — 0 kelas pure lain tersisa tanpa test per audit ini.

## Belum selesai / dalam pengerjaan
- Tag Editor (Edit Info Lagu) baru menulis MP3/ID3v2.3 untuk lagu MediaStore — FLAC/OGG/M4A/WMA belum didukung (masing-masing format biner beda total, butuh writer terpisah per format), dan lagu dari folder tambahan (SAF) juga belum bisa diedit (folder tambahan cuma diberi izin baca saat ditambahkan, belum ada alur minta izin tulis). Kedua batasan ini ditampilkan langsung ke user lewat pesan di sheet edit, bukan gagal diam-diam
- Gradle Wrapper (`gradlew`/`gradle/wrapper/gradle-wrapper.jar`) belum ada — jar biner itu perlu di-generate lewat `gradle wrapper` (butuh Gradle terpasang) atau diunduh, keduanya tidak tersedia dari lingkungan kerja yang dipakai mengembangkan proyek ini; CI pakai `gradle` dari `setup-gradle@v3` sebagai workaround
- Lint sebagai quality gate rilis (`checkReleaseBuilds`) masih dimatikan — mengaktifkannya butuh baseline lint sungguhan dari `gradle lint` (butuh Android SDK/Gradle terpasang) supaya tidak asal menyalakan gate atas warning yang belum pernah dilihat. **Batch 525**: `detekt` (1.23.8, `config/detekt/detekt.yml`) + `lintDebug` ditambahkan lewat job CI terpisah `static-analysis` (tidak memblokir publish APK) dan hook opt-in `.githooks/pre-commit`. **Batch 531**: diubah jadi FOKUS & NON-BLOCKING (instruksi user) — hanya aturan yang temuannya bisa diamati + diperbaiki: detekt = potential-bugs/exceptions/empty-blocks/performance/coroutines (ktlint-formatting, complexity, style, naming, comments dimatikan; `ignoreFailures = true`, `autoCorrect = false`), lint = whitelist `checkOnly` di `app/build.gradle.kts` (`abortOnError`/`warningsAsErrors` = false). Tanpa baseline (baseline menyembunyikan temuan): `.github/workflows/baseline.yml` + 2 file baseline Batch 528-530 dihapus. Gate rilis `checkReleaseBuilds` tetap dimatikan. **Batch 533**: whitelist dipangkas lagi ke temuan yang benar-benar bisa diperbaiki (detekt: `SwallowedException` + `SpreadOperator` dimatikan; lint `checkOnly` 10 -> 8 ID, `Recycle` + `StartActivityAndCollapseDeprecated` keluar karena false positive) dan 3 temuan lint nyata diperbaiki (`RingtoneEncoder`, `LockScreen`, `EqualizerSheet`). **Batch 534**: `ConstantLocale` 3 situs diperbaiki (`BackupManager`, `AppLogger` -> `Locale.ROOT`) + `AutoboxingStateCreation` tahap 1 (5 situs Float di `AlbumArtHero`, `PlaylistScreen`, `QueueSheet` -> `mutableFloatStateOf`); sisa Autoboxing 6 file dikerjakan bertahap (CI #511 hijau: detekt 0, lint 13). **Batch 535**: `AutoboxingStateCreation` tahap 2 (7 situs Int/Long di `LibraryScreen`, `LockScreen`, `VaultSheet`, `SmartPlaylistScreen`, `RingtoneCutterSheet` -> `mutableIntStateOf`/`mutableLongStateOf`); sisa 3 situs di `NowPlayingScreen` (CI #512 hijau: detekt 0, lint 6). **Batch 536**: `AutoboxingStateCreation` tahap 3 (3 situs di `NowPlayingScreen` -> `mutableIntStateOf`/`mutableFloatStateOf`); opsi D tuntas, sisa static analysis hanya `ConfigurationScreenWidthHeight` 3 **Batch 537**: T11 — 9 flag dialog/sheet ringan di `NowPlayingScreen` pakai `rememberSaveable` (tahan rotasi; Equalizer/Visualizer/Edit Info/Ringtone sengaja tidak) + hemat baterai: loop posisi `PlayerViewModel` melambat 1 dtk -> 5 dtk saat dijeda/UI tak terlihat (dibangunkan seketika oleh event player), capture Visualizer berhenti saat app ke background/rotasi. Belum diverifikasi CI. **Batch 538**: T11 lanjutan — tab/pencarian/seleksi/flag sheet ringan di `LibraryScreen` pakai `rememberSaveable` (`selectedIds` lewat `Saver`): tahan rotasi dan juga bertahan saat pindah tab bawah. Batch 537 terverifikasi CI #514 (kompilasi). Belum diverifikasi CI untuk 538. **Batch 539**: lint `ConfigurationScreenWidthHeight` 3 -> 2 (prediksi offline): `WindowAdaptive.kt` membaca lebar jendela dari `LocalWindowInfo.containerDpSize` (breakpoint 600/840 sama); 2 titik `NowPlayingScreen` sengaja ditahan (dipakai sebagai ruang tersedia, butuh ukuran terukur — bukan swap 1:1). Belum diverifikasi CI untuk 538 + 539. **Batch 540**: pangkas waktu CI — job `build` menjalankan `testReleaseUnitTest assembleRelease` (menggantikan `testDebugUnitTest` yang disebut di atas; varian debug tak lagi dikompilasi di job itu), configuration-cache + step cache-nya dimatikan (tak terbukti efektif, entri bisa memuat secret signing), dan `ci_report_<run>/INDEX.txt` kini memuat blok "DURASI CI" (durasi job + 5 step terlama). Terverifikasi CI #517 untuk 538-540 (build hijau, detekt 0, lint 2). **Batch 541**: `ci_report_<run>/INDEX.txt` memisahkan "WAKTU BUILD NYATA" (job `build`: jalur APK rilis) dari "JALUR LAPORAN" (instrumentation-tests, static-analysis) — keduanya tak lagi dijumlahkan jadi satu angka. Run #517: build 286s (Gradle 259s); jalur laporan 432s.
- Shared-element transition sungguhan (mini player → Now Playing sebagai satu elemen visual) belum ada — versi sekarang pakai animasi scale-in sebagai pendekatan yang lebih aman (lihat catatan di riwayat commit); butuh bump Compose BOM dari 2024.05.00
- Pull-to-refresh gesture di Library belum ada (cuma tombol manual + auto-refresh saat resume/ContentObserver) — API pull-to-refresh Material3 yang simpel baru stabil di versi Compose BOM lebih baru; naikkan BOM berisiko ke komponen lain yang sudah jalan
- Ekstraksi penuh string hardcode ke `strings.xml` (untuk i18n) belum dikerjakan — 339 string literal tersebar di banyak file (Batch 54 audit), refactor mekanis sebesar itu belum aman dikerjakan tanpa akses compiler untuk verifikasi
- Migrasi ~340 literal `.dp` non-radius (padding/size/offset/blur) ke token spacing terpusat belum dikerjakan — mayoritas one-off/context-specific, beda dari corner-radius yang sudah disentralisasi ke `Spacing.kt`/`Radius` sejak Batch 54; risiko sweep besar tanpa compiler sama seperti poin string di atas
- Belum pernah diuji di perangkat fisik sungguhan oleh siapa pun selain lewat deskripsi/screenshot — termasuk hasil build release dengan minify yang baru aktif sejak Batch 7

## Catatan jujur soal Gapless Playback
Mesin pemutarannya **sudah gapless secara arsitektur** sejak awal — satu ExoPlayer yang hidup terus sepanjang sesi, memutar satu playlist asli (`setMediaItems`/`addMediaItem`), bukan mengganti lagu satu per satu dengan restart/re-prepare. Ini menghilangkan penyebab paling umum dari "jeda" antar lagu (loading ulang, klik/pop transisi). Toggle "Gapless (Murni)" vs "Fade Halus" di dialog Pengaturan Putar menentukan apakah transisi itu **dibiarkan alami** (gapless, tanpa sentuhan volume sama sekali) atau **benar-benar tumpang tindih dua sumber suara** menjelang pergantian lagu.

**Sejak Batch 102**, "Fade Halus" bukan lagi efek volume satu pemutar (landai turun lalu naik lagi di sekitar jeda senyap yang disamarkan) — sekarang dua instance ExoPlayer sungguhan main bersamaan selama beberapa detik terakhir tiap lagu: yang lama melandai turun, yang baru sudah mulai main dan melandai naik, betul-betul tumpang tindih di output audio, baru bertukar kendali secara senyap begitu volume yang lama mencapai nol. Detail mekanismenya (dan kenapa `MediaSession.setPlayer()` hot-swap sengaja dihindari) ada di `CrossfadeEngine.kt` — sesuatu yang, jujur, hanya masuk akal untuk didokumentasikan di kode, bukan di sini.

Batasan yang disadari dan belum dibereskan: Equalizer/Visualizer terikat ke audio session ID satu ExoPlayer (yang "utama"), jadi selama beberapa detik overlap, EQ/visualizer belum ikut memengaruhi suara lagu berikutnya yang baru masuk. Dan kalau slider volume digeser tepat saat lagu sedang bertukar, gesekannya bisa terasa "menyusul" sesaat sampai proses tumpang-tindihnya selesai (di bawah 3 detik). Keduanya fitur opt-in dan sempit dampaknya, jadi sengaja belum diprioritaskan — dicatat di `PROJECT_STATE.md` biar tidak terlupa.

Untuk file **FLAC/WAV** (lossless), jalur "Gapless (Murni)" menjamin sambungan sempurna tanpa jeda — dijamin oleh cara format itu bekerja, bukan sekadar klaim.

Untuk **MP3/AAC** (lossy), gapless yang benar-benar sample-accurate juga bergantung pada metadata encoder di file itu sendiri (LAME tag / iTunSMPB) dan seberapa tepat decoder ExoPlayer memangkas padding-nya — ini terjadi di level library, bukan sesuatu yang bisa "ditambahkan" lewat kode aplikasi ini, dan saya belum bisa memverifikasinya dengan telinga di device fisik. Kalau setelah dicoba masih kerasa ada jeda halus khusus di file MP3/AAC tertentu, itu petunjuk berharga — kabari, biar bisa ditelusuri lebih spesifik ke file/formatnya.

## Build
Build otomatis lewat GitHub Actions setiap push ke `main`. Hasil APK release diunggah sebagai **GitHub Release** bertag `v<versi>-release` (release asset di-serve GitHub apa adanya, tanpa dibungkus `.zip`, dan bisa diunduh publik tanpa login; sejak Batch 562 APK yang sama juga muncul di tab Artifacts run sebagai berkas `.apk` tanpa zip). Kalau secret `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, dan `SIGNING_KEY_PASSWORD` sudah diisi di pengaturan repo, APK ditandatangani pakai keystore release asli — kalau salah satu kosong, otomatis jatuh ke debug key tanpa bikin build gagal.

## Rencana v2 (belum dibuat)
- **Redesign identitas visual terinspirasi CONVX ("Liquid Glass")** — arah baru sejak Batch 278,
  tema ke-5 aktif. Shape/typography sendiri (fase 1-4) final. **Blur asli via Haze
  (`hazeSource`/`hazeEffect`) DIMATIKAN PERMANEN app-wide sejak Batch 329.** Setelah blur genuinely
  aktif di 17/17 `ModalBottomSheet` (Batch 324) & dikonfirmasi visual user (Batch 325), device
  sungguhan justru melaporkan musik stuttering + lag/glitch swipe sheet "Kontrol Lanjutan"; root
  cause: resample GPU per-frame dari blur asli + `MiniPlayerBar` yang SELALU tervisible selama
  musik main — persis risiko yang sudah diperingatkan sejak param `blurRadius` pertama ditambah
  (Batch 296). Sesuai `STABILITY > Speed`, fase 5/5 blur DITUTUP dengan keputusan final: kembali
  ke tint solid opaque (`liquidGlassAlpha` 0.85f gelap / 0.90f terang — fallback yang sama persis
  sudah pernah tervalidasi Batch 311-324), bukan blur. Identitas Liquid Glass sekarang murni
  tint+edge-glow seperti 4 tema lain, TANPA blur asli — final, bukan lagi kandidat tuning
  lanjutan. Detail: `PROJECT_STATE.md` Batch 329, `docs/archive/ROADMAP_LIQUID_GLASS_REDESIGN.md`,
  `docs/archive/LIQUID_GLASS_BLUR_ENGINE_DESIGN.md`.
- **Animasi dekoratif hanya di Now Playing (Batch 784)** — latar yang bergerak terus (kedip bintang + meteor tema Space, aliran warna
  tema Aurora, pita pindai + jejak osiloskop tema Phosphor CRT [Batch 785]) hanya hidup saat layar Now Playing tampil DAN lagu diputar; Beranda/Library/Pengaturan/sheet dan saat jeda tampil statis
  (beku di bingkai terakhir, lanjut mulus saat hidup lagi). Gerbang tunggal: `util/AmbientMotion.kt`; animasi baru wajib lewat gerbang ini.
- **Tema ke-6 "Aurora"** — arah baru sejak Batch 306, permintaan user eksplisit "100% ide sendiri,
  tanpa contek gaya desain visual apapun manapun". Mekanisme orisinal: warna gradien ambient yang
  mengalir pelan (animated hue-shift antar hijau→teal→ungu→magenta, terinspirasi spektrum aurora
  borealis asli), berbeda total dari mekanisme 5 tema lain (bukan shadow/bevel, bukan blur, bukan
  artefak retro). Terkunci **gelap permanen** (pola sama Calm Retro). **Fase 4/N** (Batch 309) —
  `AuroraShapes` terpasang, mekanisme asimetris PERTAMA di project ini (2 sudut diagonal lebih
  membulat mengikuti arah alir gradien `auroraGlow()`, bukan rounded-rect seragam seperti 5 tema
  lain) — dengan itu color (Batch 307) + typography (Batch 308, bobot Light/Normal paling ringan
  dari 6 identitas) + shape (Batch 309) sudah 100% murni sendiri, 0 lagi fallback ke identitas
  lain. **Fase 5/N selesai** (Batch 310) — rim-glow per-panel (sebelumnya ditunda sejak Batch 306)
  akhirnya di-wiring app-wide lewat `frostedGlass()`: MiniPlayerBar, panel NowPlaying, tiap bottom
  sheet, dan card Home/Library sekarang punya rim ber-gradasi 4 warna Aurora di tepinya. **Fase
  6/N — Batch 326 mencoba ANIMATED (1 phase float dibagi via `LocalAuroraPhase`), TAPI
  **DIREVERT Batch 328**: user device sungguhan lapor musik stuttering + lag/glitch swipe sheet
  "Kontrol Lanjutan" — berbagi 1 `rememberInfiniteTransition` tetap memicu recomposition tiap
  frame di semua panel (termasuk `MiniPlayerBar` yang selalu tervisible selama musik main).
  Rim-glow kini **statis permanen** (bukan lagi kandidat animasi — keputusan final, proyek masuk
  fase discontinued). **Batch 327** — user device sungguhan: rim-glow "terlalu tipis, hampir tak
  kasat mata"; alpha puncaknya dinaikkan ke token baru `AuroraRimGlowAlpha` (0.44f, terpisah dari
  `AuroraGlowAlpha` 0.34f milik ambient wash yang tidak dikeluhkan/tidak disentuh) — nilai ini
  TETAP dipakai statis pasca-revert Batch 328. **Dengan
  ini cakupan Aurora yang dikonfirmasi user Batch 306 (ambient background bergerak + rim-glow
  per-panel statis-terang) SELESAI**, di atas color+typography+shape yang sudah lengkap
  sejak Batch 309.
  Detail & urutan fase di `PROJECT_STATE.md`/`CHANGELOG.md` Batch 306-310, 326-328.
- Shared-element transition mini player ↔ Now Playing (butuh bump versi Compose)
- Lirik otomatis (cari/unduh dari internet — versi sekarang murni input manual)
