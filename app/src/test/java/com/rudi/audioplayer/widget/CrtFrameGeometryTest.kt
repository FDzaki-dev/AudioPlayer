package com.rudi.audioplayer.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 786 — geometri bingkai CRT widget (murni) + penjaga sumber token warna dan layout. */
class CrtFrameGeometryTest {

    private fun root(): File? = listOf("src/main", "app/src/main").map { File(it) }.firstOrNull { it.isDirectory }

    @Test
    fun `isi selalu muat dan padding tak pernah di bawah dasar`() {
        for (mode in CrtFrameGeometry.Mode.values()) {
            for (h in 40..720) {
                val s = CrtFrameGeometry.compute(mode, h.toFloat())
                assertEquals(mode.basePadX, s.padX, 0.001f)
                assertTrue("$mode h=$h", s.padTop >= mode.basePadY && s.padBottom >= mode.basePadY)
                if (s.header + s.footer > 0f) {
                    assertTrue("$mode h=$h", s.padTop + s.padBottom + mode.contentMin <= h + 0.001f)
                }
            }
        }
    }

    @Test
    fun `bingkai mengikuti ukuran - kecil polos, tinggi berpelat kepala dan kaki`() {
        val tiny = CrtFrameGeometry.compute(CrtFrameGeometry.Mode.SLIM, 46f)
        assertEquals(0f, tiny.header, 0f)
        assertEquals(0f, tiny.footer, 0f)
        val big = CrtFrameGeometry.compute(CrtFrameGeometry.Mode.FULL, 200f)
        assertTrue(big.header >= CrtFrameGeometry.HEADER_MIN && big.footer >= CrtFrameGeometry.FOOTER_MIN)
        val mid = CrtFrameGeometry.compute(CrtFrameGeometry.Mode.FULL, 150f)
        assertTrue(mid.header > 0f && mid.header <= big.header)
    }

    @Test
    fun `skala bitmap dibatasi kepadatan dan luas`() {
        assertEquals(2f, CrtFrameGeometry.renderScale(200, 100, 2.75f), 0.001f)
        assertEquals(1.5f, CrtFrameGeometry.renderScale(200, 100, 1.5f), 0.001f)
        val s = CrtFrameGeometry.renderScale(720, 720, 3f)
        assertTrue(720f * s * 720f * s <= CrtFrameGeometry.MAX_PIXELS + 1f)
    }

    @Test
    fun `palet aurora - teks terang di atas langit gelap`() {
        fun luma(c: Int) = ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        assertTrue(luma(CrtWidgetPainter.BRIGHT) - luma(CrtWidgetPainter.CASING) > 180)
        assertTrue(luma(CrtWidgetPainter.SECONDARY) - luma(CrtWidgetPainter.CASING) > 120)
    }

    @Test
    fun `penjaga - semua layout widget punya bingkai dan huruf sans medium`() {
        val dir = root()
        assumeTrue("Dilewati: direktori sumber tak ditemukan", dir != null)
        listOf("", "_compact", "_slim", "_strip", "_tall").forEach {
            val xml = File(dir, "res/layout/widget_player$it.xml").readText()
            assertTrue("widget_player$it", xml.contains("@+id/widget_frame"))
            assertTrue("widget_player$it", xml.contains("android:fontFamily=\"sans-serif-medium\""))
        }
    }

    @Test
    fun `radius kartu tak lebih tajam dari potongan sistem`() {
        val r = CrtFrameGeometry.cardRadius(320f, 130f, 28f)
        assertEquals(28f - CrtFrameGeometry.SAFE_DP, r, 0.001f)
        assertEquals(26f - CrtFrameGeometry.SAFE_DP, CrtFrameGeometry.cardRadius(320f, 200f, 16f), 0.001f)
        assertTrue(CrtFrameGeometry.cardRadius(60f, 40f, 28f) <= 20f)
    }

    @Test
    fun `hiasan bawah mengecil hanya bila ruang kurang`() {
        assertEquals(1f, CrtFrameGeometry.cornerFit(80f, 64f), 0.001f)
        assertEquals(0.75f, CrtFrameGeometry.cornerFit(48f, 64f), 0.001f)
        assertEquals(0.6f, CrtFrameGeometry.cornerFit(0f, 64f), 0.001f)
    }
}
