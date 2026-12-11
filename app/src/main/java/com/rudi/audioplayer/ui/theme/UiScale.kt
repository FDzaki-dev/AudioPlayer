package com.rudi.audioplayer.ui.theme

/**
 * Batch 724 — skala tampilan global (murni Kotlin, bisa diuji di JVM). Dipasang SATU kali di [AudioPlayerTheme] lewat
 * `LocalDensity`, jadi berlaku untuk semua layar, sheet, dialog, dan popup di bawah tema tanpa menyentuh call site.
 *
 * DASAR (keluhan user "tampilan serba jumbo, tidak kelihatan minimalis" + log v723, Infinix X6850 / Android 16):
 * `fontScale=1.15` (ukuran font sistem 115%) terbaca di baris `Marquee diag`. Compose mengonversi `sp` dengan
 * `fontScale x density`, jadi SEMUA teks app (28/17/15/13/11sp) ikut membesar 15% di atas desainnya, sementara kotak
 * ber-`dp` (tab bawah, mini player, baris daftar, chip, FAB) tetap besar sesuai desain -> tampilan terasa padat dan jumbo.
 *
 * Dua tuas, keduanya hanya dibaca dari sini (menyetel rasa = mengubah konstanta di bawah saja):
 * - [DENSITY_FACTOR]: pengali kepadatan; seluruh `dp` DAN `sp` mengecil sebesar (1 - faktor). 0.90 = 10% lebih kecil.
 * - [MAX_FONT_SCALE]: batas atas skala font sistem yang dihormati app. 1.0 = pembesaran font sistem DIABAIKAN di dalam
 *   app (pengecilan di bawah 1.0 tetap dihormati). Teks kini mengecil lebih banyak daripada kotaknya, jadi risiko teks
 *   terpotong/melipat hanya berkurang, tidak bertambah.
 *
 * Batch 741 — keluhan user "text app keseluruhan terlalu kecil untuk dilihat" (log v740: layar 440 dpi, skala font sistem
 * 1.15). Akar: Batch 724 memangkas teks DUA kali — kepadatan x0,90 DAN font sistem dibatasi 1,0 — sehingga teks efektif
 * hanya 0,90x ukuran desain (11sp -> 9,9; 13sp -> 11,7; 15sp -> 13,5; 17sp -> 15,3). Kini hanya kepadatan (kotak `dp`)
 * yang tetap 0,90 (tampilan minimalis Batch 724 dipertahankan); font sistem dihormati sampai [MAX_FONT_SCALE] = 1,15
 * (nilai yang DIPILIH user di perangkatnya), jadi teks efektif = 0,90 x 1,15 = 1,035x desain (11sp -> 11,4; 13sp -> 13,5;
 * 15sp -> 15,5; 17sp -> 17,6): +15% dari v740, tetap 10% di bawah ukuran Batch 723 yang dikeluhkan "jumbo" (1,15x) dan
 * nisbah teks:kotak sama dengan v723 (1,15), jadi risiko teks terpotong tidak lebih buruk daripada saat itu. Font sistem
 * di atas 1,15 dipotong ke 1,15 (batas aman layout ber-`dp`); di bawahnya dihormati apa adanya.
 */
internal object UiScale {

    /** Pengali kepadatan layar untuk seluruh isi app (`dp` dan `sp`). */
    const val DENSITY_FACTOR = 0.90f

    /** Batas atas skala font sistem yang dipakai di dalam app (Batch 741: 1.0 -> 1.15, lihat KDoc kelas). */
    const val MAX_FONT_SCALE = 1.15f

    /** Kepadatan efektif di dalam app dari kepadatan asli perangkat [baseDensity]. */
    fun density(baseDensity: Float): Float = baseDensity * DENSITY_FACTOR

    /** Skala font efektif di dalam app dari skala font sistem [baseFontScale] (hanya dibatasi dari atas). */
    fun fontScale(baseFontScale: Float): Float = baseFontScale.coerceAtMost(MAX_FONT_SCALE)
}
