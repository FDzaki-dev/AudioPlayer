package com.rudi.audioplayer.ui

/**
 * Batch 755 — logika murni tab Beranda (tanpa Compose/Android) supaya bisa dites di JVM.
 */

/** Sapaan menurut jam lokal (0-23). Batas sama persis dengan versi sebelumnya yang inline di HomeScreen. */
internal fun greetingFor(hourOfDay: Int): String = when (hourOfDay) {
    in 4..10 -> "Selamat Pagi"
    in 11..14 -> "Selamat Siang"
    in 15..18 -> "Selamat Sore"
    else -> "Selamat Malam"
}

/**
 * Kartu "Lanjutkan Mendengarkan" hanya berguna bila lagu yang disimpan BUKAN lagu yang sudah termuat di pemutar:
 * saat lagu itu sudah ada di mini player, kartu yang sama persis di atasnya menggandakan aksi (dua tombol putar,
 * dua judul sama) dan mendorong seksi pertama turun satu layar. Tanpa lagu tersimpan -> tak ada kartu.
 */
internal fun shouldShowResumeCard(resumeSongId: Long?, currentSongId: Long?): Boolean =
    resumeSongId != null && resumeSongId != currentSongId
