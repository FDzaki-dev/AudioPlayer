package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 772 — tata letak Beranda yang LEGA (pola Spotify): ritme vertikal longgar + ukuran kartu mengikuti lebar layar
 * (2,3 kartu terlihat). Logika murni [HomeLayout] + penjaga sumber agar HomeScreen memakainya.
 */
class HomeLayoutTest {

    @Test
    fun `ritme lega - jarak seksi dan judul-ke-kartu lebih longgar dari Batch 755 (22 dan 10 dp)`() {
        assertTrue(HomeLayout.SECTION_SPACING_DP >= 28f)
        assertTrue(HomeLayout.SECTION_HEADER_GAP_DP >= 12f)
        assertTrue("jarak seksi harus jauh lebih besar dari jarak antar-kartu", HomeLayout.SECTION_SPACING_DP > 2f * HomeLayout.CARD_GAP_DP)
    }

    @Test
    fun `ukuran kartu dijepit dan tak pernah mengecil saat layar melebar`() {
        assertEquals(HomeLayout.CARD_MIN_DP, HomeLayout.cardSizeDp(240), 0.001f)
        assertEquals(HomeLayout.CARD_MAX_DP, HomeLayout.cardSizeDp(1200), 0.001f)
        var previous = 0f
        for (width in 240..1200 step 8) {
            val size = HomeLayout.cardSizeDp(width)
            assertTrue("lebar $width", size in HomeLayout.CARD_MIN_DP..HomeLayout.CARD_MAX_DP)
            assertTrue("lebar $width tak boleh mengecil", size >= previous)
            previous = size
        }
    }

    @Test
    fun `layar HP umum - kartu lebih besar dari 120dp lama dan kartu ketiga mengintip sekitar 0,3`() {
        listOf(360, 393, 411, 432).forEach { width ->
            val card = HomeLayout.cardSizeDp(width)
            assertTrue("lebar $width: kartu $card harus > 120", card > 120f)
            val third = width - (HomeLayout.EDGE_DP + 2f * card + 2f * HomeLayout.CARD_GAP_DP)
            assertEquals("lebar $width: sisa kartu ketiga", 0.3f * card, third, 0.5f)
        }
    }

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui").map { File(it) }.firstOrNull { it.isDirectory }

    @Test
    fun `penjaga sumber - HomeScreen memakai HomeLayout dan tak lagi mengunci ukuran 120dp`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "HomeScreen.kt").readText()
        assertFalse("ukuran kartu tetap lama harus hilang", src.contains("CARD_SIZE"))
        assertTrue(src.contains("HomeLayout.cardSizeDp(widthDp).dp"))
        assertTrue(src.contains("HomeLayout.SECTION_SPACING_DP.dp"))
        assertTrue("kartu lagu memakai ukuran dinamis", src.contains(".width(cardSize)") && src.contains(".size(cardSize)"))
        assertFalse("tepi 20dp tak boleh ditulis keras di Beranda", Regex("""horizontal = 20\.dp""").containsMatchIn(src))
    }
}
