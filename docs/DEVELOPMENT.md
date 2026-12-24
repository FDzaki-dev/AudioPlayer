# Pengembangan

[← README](../README.md) · [Indeks dokumen](README.md)

> Sebelum mengubah apa pun: baca [PROJECT_STATE](../PROJECT_STATE.md), [CHANGELOG](../CHANGELOG.md), dan [Arsitektur](ARCHITECTURE.md), terutama sebelum menyentuh `PlaybackService.kt`, `AppLockStore.kt`, atau `app/build.gradle.kts`.

## Build

Build otomatis lewat GitHub Actions setiap push ke `main`. Hasil APK release diunggah sebagai **GitHub Release** bertag `v<versi>-release` (release asset di-serve GitHub apa adanya, tanpa dibungkus `.zip`, dan bisa diunduh publik tanpa login; sejak Batch 562 APK yang sama juga muncul di tab Artifacts run sebagai berkas `.apk` tanpa zip). Kalau secret `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, dan `SIGNING_KEY_PASSWORD` sudah diisi di pengaturan repo, APK ditandatangani pakai keystore release asli — kalau salah satu kosong, otomatis jatuh ke debug key tanpa bikin build gagal.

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
