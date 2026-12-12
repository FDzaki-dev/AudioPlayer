package com.rudi.audioplayer.ui

/**
 * Batch 756 — metrik tata letak tab Library (dp, murni agar bisa dites) + teks petunjuk. Sumber tunggal angka yang
 * dipakai `SongRow` dan `LibraryFilterChips`.
 *
 * Dasar (video layar tab Lagu, 720x1624): baris 64dp dengan jarak antar-baris 6dp terasa berdesakan — judul bergulir
 * (marquee) tertangkap setengah jalan, durasi hingga "480:13" menjepit judul, dan kepala daftar (header + chip +
 * "Urutkan" + banner petunjuk) memakan ±34% tinggi layar. Sebelum: sampul 48, padding dalam 8/5, margin luar 12/3
 * -> tinggi 64, jarak 6.
 */
internal object LibraryRowMetrics {
    const val ROW_MARGIN_H_DP = 12
    const val ROW_MARGIN_V_DP = 4
    const val ROW_PADDING_H_DP = 10
    const val ROW_PADDING_V_DP = 8
    const val ART_SIZE_DP = 52

    /** Padding vertikal dalam chip tab (dulu 8) — tinggi chip ±38dp. */
    const val CHIP_PADDING_V_DP = 10

    /** Tinggi satu baris lagu = sampul + 2 x padding dalam + 2 x margin luar. */
    fun rowHeightDp(): Int = ART_SIZE_DP + 2 * ROW_PADDING_V_DP + 2 * ROW_MARGIN_V_DP

    /** Jarak antar-baris = 2 x margin luar. */
    fun rowGapDp(): Int = 2 * ROW_MARGIN_V_DP
}

/** Banner petunjuk tab Library — satu kalimat pendek (dulu 3 baris) agar tak menahan tinggi daftar. */
internal const val LIBRARY_HINT_TEXT = "Folder, Favorit, dan Playlist ada di tab \"Lainnya\"."
