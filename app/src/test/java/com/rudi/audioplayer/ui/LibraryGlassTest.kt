package com.rudi.audioplayer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.colorsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGlassTest {

    private fun ratio(a: Color, b: Color): Float {
        val high = maxOf(a.luminance(), b.luminance())
        val low = minOf(a.luminance(), b.luminance())
        return (high + 0.05f) / (low + 0.05f)
    }

    @Test
    fun `ubin daftar 67 persen pekat`() {
        assertEquals(0.67f, LibraryGlass.TILE_ALPHA, 0f)
    }

    @Test
    fun `teks tetap 4,5 banding 1 di atas bagian latar Synthwave paling terang`() {
        val c = colorsFor(ThemeIdentity.SYNTHWAVE, true)
        // Garis cakrawala orchid penuh = piksel latar paling terang.
        val veil = c.surface.copy(alpha = LibraryGlass.TILE_ALPHA)
        val behind = veil.compositeOver(Color(0xFFC84B91))
        val secondary = LibraryGlass.secondaryText(c.onSurfaceVariant, c.onSurface)
        assertTrue(ratio(c.onSurface, behind) >= 4.5f)
        assertTrue(ratio(secondary, behind) >= 4.5f)
    }

    @Test
    fun `slop pencegah salah usap lebih lebar dari bawaan`() {
        assertTrue(TabSwipeGuard.SLOP_FACTOR > 1f)
    }
}
