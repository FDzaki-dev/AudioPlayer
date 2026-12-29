package com.rudi.audioplayer.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Mode padat daftar Library. Disediakan `LibraryScreen`, dibaca baris lagu dan baris grup. */
internal val LocalCompactRows = staticCompositionLocalOf { false }

/** Ukuran mode padat. Sampul kecil dan jarak rapat; tombol opsi 48dp tetap jadi tinggi sentuh minimum. */
internal object CompactRowMetrics {
    const val ART_SIZE_DP = 40
    const val PADDING_V_DP = 2
    const val MARGIN_V_DP = 2
}
