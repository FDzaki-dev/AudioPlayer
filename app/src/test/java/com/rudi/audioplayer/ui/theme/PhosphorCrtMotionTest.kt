package com.rudi.audioplayer.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * Batch 785 — animasi Phosphor CRT (pita pindai + jejak osiloskop): matematika murni + penjaga sumber (hanya di Now Playing, lewat gerbang
 * `AmbientMotion`, anggaran GPU Batch 740).
 */
class PhosphorCrtMotionTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer").map { File(it) }.firstOrNull { it.isDirectory }

    private fun code(file: File): String =
        file.readText().replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { it.substringBefore("//") }

    @Test
    fun `pita pindai mulai di atas layar, turun monoton, lalu mengulang tiap periode`() {
        val h = 1000f
        val band = 160f
        assertEquals(-band, PhosphorMotion.bandTop(0f, h, band), 0.001f)
        var previous = PhosphorMotion.bandTop(0f, h, band)
        for (i in 1 until 70) {
            val top = PhosphorMotion.bandTop(i * 0.1f, h, band)
            assertTrue("pita harus turun (i=$i)", top > previous)
            previous = top
        }
        assertTrue("sebelum wrap pita hampir lepas di bawah layar", previous > h - 40f)
        assertEquals(PhosphorMotion.bandTop(1.3f, h, band), PhosphorMotion.bandTop(1.3f + PhosphorMotion.BAND_PERIOD_S, h, band), 0.01f)
    }

    @Test
    fun `jejak osiloskop nol di tepi dan terbatas selama semua waktu`() {
        var maxAbs = 0f
        for (ti in 0 until 400) {
            val t = ti * 0.37f
            assertEquals(0f, PhosphorMotion.traceOffset(0f, t), 0.0001f)
            assertEquals(0f, PhosphorMotion.traceOffset(1f, t), 0.0001f)
            for (xi in 0..PhosphorMotion.TRACE_SEGMENTS) {
                maxAbs = maxOf(maxAbs, abs(PhosphorMotion.traceOffset(xi.toFloat() / PhosphorMotion.TRACE_SEGMENTS, t)))
            }
        }
        assertTrue("puncak $maxAbs melebihi batas ${PhosphorMotion.TRACE_PEAK}", maxAbs <= PhosphorMotion.TRACE_PEAK + 0.001f)
        assertTrue("jejak harus benar-benar bergerak/berisi sinyal", maxAbs > 0.5f)
    }

    @Test
    fun `jejak bergulir - bentuk berbeda pada waktu berbeda`() {
        val a = (0..PhosphorMotion.TRACE_SEGMENTS).map { PhosphorMotion.traceOffset(it.toFloat() / PhosphorMotion.TRACE_SEGMENTS, 0f) }
        val b = (0..PhosphorMotion.TRACE_SEGMENTS).map { PhosphorMotion.traceOffset(it.toFloat() / PhosphorMotion.TRACE_SEGMENTS, 1.5f) }
        assertTrue(a.zip(b).any { (x, y) -> abs(x - y) > 0.05f })
    }

    @Test
    fun `anggaran - jam maks 30 fps dan angka layak`() {
        assertTrue(PhosphorMotion.FRAME_GAP_MS >= 33L)
        assertTrue(PhosphorMotion.BAND_PERIOD_S >= 4f)
        assertTrue(PhosphorMotion.BAND_FRACTION in 0.05f..0.3f)
        assertTrue(PhosphorMotion.TRACE_AMPLITUDE * PhosphorMotion.TRACE_PEAK < 0.1f)
        assertTrue(PhosphorMotion.TRACE_SEGMENTS in 48..160)
    }

    @Test
    fun `penjaga sumber - hanya di Now Playing, lewat gerbang, hemat GPU`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val motion = code(File(dir, "ui/theme/PhosphorCrtMotion.kt"))
        assertTrue("jam hanya selama gerbang terbuka", motion.contains("AmbientMotion.animating"))
        assertTrue(motion.contains("if (!animated) return@LaunchedEffect"))
        assertTrue("jam dibaca di fase gambar", motion.contains("onDrawBehind"))
        listOf(".blur(", "RenderEffect", "BlurEffect(", "BlurMaskFilter", "ImageBitmap", "CompositingStrategy", "rememberInfiniteTransition(", "infiniteRepeatable(").forEach {
            assertFalse("PhosphorCrtMotion.kt memakai $it (melanggar anggaran GPU Batch 740)", motion.contains(it))
        }
        val now = code(File(dir, "ui/NowPlayingScreen.kt"))
        assertTrue("hanya tema Phosphor CRT", now.contains("if (isCalmRetro) PhosphorCrtMotion(modifier = Modifier.fillMaxSize())"))
        // satu-satunya pemasang: bukan di root/layar lain (animasi hanya di Now Playing).
        val installers = dir!!.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "PhosphorCrtMotion.kt" }
            .filter { code(it).contains("PhosphorCrtMotion(") }.map { it.name }.toList()
        assertEquals(listOf("NowPlayingScreen.kt"), installers)
    }
}
