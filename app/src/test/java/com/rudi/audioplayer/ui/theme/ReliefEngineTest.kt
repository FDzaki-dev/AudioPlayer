package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 767 — mesin relief 3D agnostik tema (`ReliefEngine.kt`): tangga luminansi, urutan warna kedalaman,
 * skema yang benar-benar dikirim (`colorsFor`), dan penjaga "tanpa blur/bitmap".
 */
class ReliefEngineTest {

    private fun l(color: Color) = hslLightness(color)

    @Test
    fun `kedalaman ekstrusi mengikuti elevation`() {
        assertEquals(5, ReliefSpec.depthDp(16f))
        assertEquals(5, ReliefSpec.depthDp(8f))
        assertEquals(3, ReliefSpec.depthDp(7.9f))
        assertEquals(3, ReliefSpec.depthDp(4f))
        assertEquals(2, ReliefSpec.depthDp(2f))
    }

    @Test
    fun `withLightness mendarat di lightness yang diminta`() {
        listOf(Color(0xFF000000), Color(0xFF0A0F16), Color(0xFF251C1F), Color(0xFF151A38), Color(0xFFF4EEE5)).forEach { c ->
            listOf(0.025f, 0.09f, 0.14f, 0.5f, 0.9f).forEach { target ->
                assertEquals("warna $c target $target", target, l(withLightness(c, target)), 0.006f)
            }
        }
    }

    @Test
    fun `token gelap berurutan cekung, permukaan, garis pengunci, bibir cahaya`() {
        val t = reliefTokens(Color(0xFF1D222D), isDark = true)
        assertEquals("permukaan >= 14 persen tak diubah", Color(0xFF1D222D), t.face)
        assertTrue(l(t.cavity) < l(t.floor))
        assertTrue("selisih permukaan-dasar minimal 4 persen", l(t.face) - l(t.floor) >= ReliefSpec.STEP_MIN_L)
        assertTrue(l(t.wall) < l(t.face))
        assertTrue(l(t.face) < l(t.rim))
        assertTrue(l(t.rim) < l(t.bevel))
    }

    @Test
    fun `permukaan terlalu pekat diangkat, liftFace false mempertahankannya`() {
        val dark = Color(0xFF0A0F16)
        assertTrue(l(reliefTokens(dark, isDark = true).face) >= ReliefSpec.RAISED_MIN_L - 0.006f)
        assertEquals(dark, reliefTokens(dark, isDark = true, liftFace = false).face)
    }

    @Test
    fun `token terang memakai bibir putih dan bayangan lebih gelap dari permukaan`() {
        val face = Color(0xFFF4EEE5)
        val t = reliefTokens(face, isDark = false)
        assertEquals(face, t.face)
        assertEquals(Color.White, t.bevel)
        assertTrue(l(t.floor) < l(face))
        assertTrue(l(t.cavity) < l(t.rim))
        assertTrue(l(t.rim) < l(t.wall))
        assertTrue(l(t.wall) < l(face))
    }

    @Test
    fun `token aksen - dinding lebih gelap, bibir lebih terang`() {
        val accent = Color(0xFF6670FF)
        val t = accentReliefTokens(accent)
        assertEquals(accent, t.face)
        assertTrue(l(t.wall) < l(accent))
        assertTrue(l(t.bevel) > l(accent))
    }

    @Test
    fun `semua skema gelap punya tangga kanvas, permukaan, varian`() {
        ThemeIdentity.entries.forEach { id ->
            val c = colorsFor(id, true)
            assertTrue("$id kanvas ${l(c.background)}", l(c.background) >= ReliefSpec.CANVAS_MIN_L - 0.006f)
            assertTrue("$id permukaan-kanvas", l(c.surface) - l(c.background) >= ReliefSpec.STEP_MIN_L - 0.006f)
            assertTrue("$id varian", l(c.surfaceVariant) >= l(c.surface))
        }
    }

    @Test
    fun `skema terang, aksen primary, dan Klein gelap tidak berubah`() {
        assertEquals(AppleLightBackground, colorsFor(ThemeIdentity.APPLE, false).background)
        assertEquals(TactileLightSurface, colorsFor(ThemeIdentity.TACTILE, false).surface)
        assertEquals(TactileAccent, colorsFor(ThemeIdentity.TACTILE, true).primary)
        assertEquals(SkeuAccent, colorsFor(ThemeIdentity.SKEU_DARK_LITE, true).primary)
        assertEquals(AuroraAccent, colorsFor(ThemeIdentity.AURORA, true).primary)
        assertEquals(SpaceAccent, colorsFor(ThemeIdentity.SPACE, true).primary)
        val klein = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        assertEquals(UltramarineDarkBackground, klein.background)
        assertEquals(UltramarineDarkSurface, klein.surface)
        assertEquals(UltramarineDarkSurfaceVariant, klein.surfaceVariant)
    }

    @Test
    fun `penjaga sumber - mesin bersama tanpa blur dan bitmap`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        listOf("ReliefEngine.kt", "TactileDepth.kt").forEach { name ->
            val code = File(dir, name).readText()
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .lines().joinToString("\n") { it.substringBefore("//") }
            listOf("BlurMaskFilter", "ImageBitmap", "RenderEffect").forEach { banned ->
                assertFalse("$name tak boleh memuat $banned", code.contains(banned))
            }
        }
    }
}
