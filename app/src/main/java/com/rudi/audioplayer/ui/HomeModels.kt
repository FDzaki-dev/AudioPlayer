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

/**
 * Batch 772 — ritme tata letak Beranda yang LEGA (pola Spotify): jarak antar-seksi lebih longgar dan kartu lebih besar. Nilai dalam dp
 * (Float) supaya bisa dites di JVM; `HomeScreen` mengubahnya ke `Dp`. Ukuran kartu mengikuti lebar layar: [VISIBLE_CARDS] kartu terlihat
 * (2 penuh + sebagian kartu ketiga mengintip sebagai petunjuk bisa digulir), dijepit [CARD_MIN_DP]..[CARD_MAX_DP].
 */
internal object HomeLayout {
    const val EDGE_DP = 20f
    const val CARD_GAP_DP = 12f
    const val SECTION_SPACING_DP = 32f
    const val SECTION_HEADER_GAP_DP = 14f
    const val CARD_MIN_DP = 132f
    const val CARD_MAX_DP = 176f
    const val VISIBLE_CARDS = 2.3f

    fun cardSizeDp(screenWidthDp: Int): Float =
        ((screenWidthDp - EDGE_DP - 2f * CARD_GAP_DP) / VISIBLE_CARDS).coerceIn(CARD_MIN_DP, CARD_MAX_DP)
}
