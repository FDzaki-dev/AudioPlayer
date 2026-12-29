package com.rudi.audioplayer.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 781 — ornamen latar lima tema (Apple, Tactile, Calm Retro, Liquid Glass, Aurora): hitungan murni + penjaga sumber
 * (statis, hemat GPU, terpasang di root dan di Scaffold).
 */
class ThemeOrnamentsTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer").map { File(it) }.firstOrNull { it.isDirectory }

    private fun code(file: File): String =
        file.readText().replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }

    @Test
    fun `kisi titik tidak pernah melewati batas dan menutup layar biasa`() {
        val (cols, rows) = OrnamentMath.gridSize(1080f, 2400f, 28f * 2.75f)
        assertTrue(cols >= 14 && rows >= 31)
        assertTrue(cols * rows <= OrnamentMath.MAX_GRID_POINTS)
        val (c2, r2) = OrnamentMath.gridSize(1080f, 20_000f, 10f)
        assertTrue(c2 * r2 <= OrnamentMath.MAX_GRID_POINTS)
        assertTrue(c2 >= 1 && r2 >= 1)
    }

    @Test
    fun `kisi dengan ukuran tak valid kosong`() {
        assertEquals(0 to 0, OrnamentMath.gridSize(0f, 100f, 10f))
        assertEquals(0 to 0, OrnamentMath.gridSize(100f, -1f, 10f))
        assertEquals(0 to 0, OrnamentMath.gridSize(100f, 100f, 0f))
    }

    @Test
    fun `gerigi radar tiap 4 derajat dari 180 sampai 270 inklusif`() {
        val ticks = OrnamentMath.tickAngles(180f, 270f, 4f)
        assertEquals(180f, ticks.first(), 0.001f)
        assertEquals(268f, ticks.last(), 0.001f) // 270 bukan kelipatan 4 dari 180
        assertEquals(23, ticks.size)
        assertTrue(OrnamentMath.tickAngles(10f, 5f, 1f).isEmpty())
        assertTrue(OrnamentMath.tickAngles(0f, 10f, 0f).isEmpty())
    }

    @Test
    fun `tujuh identitas memakai latar ornamen`() {
        listOf(ThemeIdentity.APPLE, ThemeIdentity.TACTILE, ThemeIdentity.CALM_RETRO, ThemeIdentity.LIQUID_GLASS, ThemeIdentity.AURORA,
            ThemeIdentity.SKEU_DARK_LITE, ThemeIdentity.SYNTHWAVE)
            .forEach { assertNotNull("${it.name} harus punya ornamen", OrnamentTheme.of(it)) }
        listOf(ThemeIdentity.SPACE, ThemeIdentity.ULTRAMARINE)
            .forEach { assertNull("${it.name} punya latar sendiri / belum", OrnamentTheme.of(it)) }
    }

    @Test
    fun `penjaga sumber - statis hemat GPU dan terpasang`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = code(File(dir, "ui/theme/ThemeOrnaments.kt"))
        assertTrue(src.contains("CompositingStrategy.Offscreen"))
        // Batch 782 — tak boleh bergantung pada DecorBudget: level MINIMAL menyembunyikan motif (laporan user: \"kadang muncul kadang nggak\").
        assertFalse(src.contains("DecorBudget"))
        assertTrue(src.contains("drawWithCache"))
        listOf(".blur(", "RenderEffect", "BlurEffect(", "infiniteRepeatable(", "rememberInfiniteTransition(", "withFrameNanos", "animate").forEach {
            assertFalse("ThemeOrnaments.kt memakai $it (melanggar anggaran GPU Batch 740)", src.contains(it))
        }
        // Batch 868 — adegan empat tema punya anggaran yang sama: statis, warna rata, tanpa gradien.
        val scenes = code(File(dir, "ui/theme/ThemeScenes.kt"))
        listOf("Brush.", "DecorBudget", ".blur(", "RenderEffect", "BlurEffect(", "Transition(", "withFrameNanos", "animate").forEach {
            assertFalse("ThemeScenes.kt memakai $it", scenes.contains(it))
        }
        val main = code(File(dir, "MainActivity.kt"))
        assertTrue(main.contains("ThemeOrnamentBackdrop(appThemeIdentity)"))
        assertTrue("Scaffold wajib transparan agar ornamen terlihat", main.contains("containerColor = Color.Transparent,\n        contentColor = MaterialTheme.colorScheme.onBackground"))
    }
}
