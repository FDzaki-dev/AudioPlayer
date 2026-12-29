package com.rudi.audioplayer.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SynthwaveThemeTest {

    @Test
    fun `palet dasar persis spesifikasi dan sama di kedua mode`() {
        listOf(true, false).forEach { dark ->
            val c = colorsFor(ThemeIdentity.SYNTHWAVE, dark)
            assertEquals(SynthCanvas, c.background)
            assertEquals(SynthSurface, c.surface)
            assertEquals(SynthRecessed, c.surfaceContainerLowest)
            assertEquals(SynthMagenta, c.primaryContainer)
        }
    }

    @Test
    fun `permukaan Synthwave memakai token relief literal`() {
        val t = reliefTokens(SynthSurface, true)
        assertTrue(t.stepped)
        assertEquals(SynthSurface, t.face)
        assertEquals(SynthRimLight, t.bevel)
        assertEquals(SynthRimDark, t.cavity)
        assertEquals(listOf(SynthExtrude1, SynthExtrude2, SynthExtrude3), listOf(t.wallTop, t.wallMid, t.wall))
        assertNull(synthwaveReliefTokens(AppleDarkSurface))
    }

    @Test
    fun `tombol aksen berdinding plum dan bergaris orchid`() {
        val t = accentReliefTokens(SynthAccent)
        assertEquals(SynthMagentaLo, t.wall)
        assertEquals(SynthMagentaHi, t.bevel)
    }

    @Test
    fun `kunci simpan bolak-balik`() {
        assertEquals(ThemeIdentity.SYNTHWAVE, ThemeIdentity.fromStorageKey("synthwave"))
    }
}
