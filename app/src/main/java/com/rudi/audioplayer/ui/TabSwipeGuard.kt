package com.rudi.audioplayer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration

/**
 * Pencegah salah usap lintas tab. Pager hanya mengambil alih gerak mendatar setelah [SLOP_FACTOR] x slop normal,
 * sedangkan daftar vertikal tetap memakai slop normal: gulir diagonal dimenangkan daftar, dan sentuhan yang sedikit
 * meleset tidak memindahkan tab. Kira-kira hanya usapan dalam ~18 derajat dari garis datar yang lolos.
 */
internal object TabSwipeGuard {
    const val SLOP_FACTOR = 3f

    fun widen(base: ViewConfiguration): ViewConfiguration = object : ViewConfiguration by base {
        override val touchSlop: Float get() = base.touchSlop * SLOP_FACTOR
    }
}

/**
 * [pager] dipanggil dengan slop yang diperlebar; `restore` WAJIB membungkus isi tiap halaman agar gulir, klik, dan
 * geser di dalam halaman tetap memakai slop normal.
 */
@Composable
internal fun GuardedTabSwipe(pager: @Composable (restore: @Composable (@Composable () -> Unit) -> Unit) -> Unit) {
    val base = LocalViewConfiguration.current
    val widened = remember(base) { TabSwipeGuard.widen(base) }
    CompositionLocalProvider(LocalViewConfiguration provides widened) {
        pager { page -> CompositionLocalProvider(LocalViewConfiguration provides base, content = page) }
    }
}
