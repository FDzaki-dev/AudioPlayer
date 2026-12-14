package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 761 — relief CEKUNG Klein Brutalist mode gelap (`BrutalRelief.kt`): (1) logika murni ambang ukuran + pusat lubang baut,
 * (2) geometri token (lubang baut jatuh di dalam kaset, di luar garis potong sudut), (3) warna sesuai paket v4, (4) penjaga sumber:
 * pemasangan di `frostedGlass()` / `SettingsDivider` dan anggaran GPU Batch 740 (statis, tanpa blur/animasi/gradien).
 */
class BrutalReliefTest {

    @Test
    fun `kaset hanya untuk panel besar - bilah dan chip kecil tetap lempeng polos`() {
        assertFalse("mini player 360x72 tak boleh berkaset", BrutalReliefMath.showCavity(360f, 72f))
        assertFalse("panel sempit tak boleh berkaset", BrutalReliefMath.showCavity(120f, 200f))
        assertTrue(BrutalReliefMath.showCavity(360f, 160f))
        assertTrue("batas bawah inklusif", BrutalReliefMath.showCavity(160f, 96f))
        assertFalse(BrutalReliefMath.showCavity(159.9f, 96f))
        assertFalse(BrutalReliefMath.showCavity(160f, 95.9f))
    }

    @Test
    fun `lubang baut hanya untuk panel besar dan selalu sebagian dari panel berkaset`() {
        assertFalse(BrutalReliefMath.showTieHoles(360f, 120f))
        assertFalse(BrutalReliefMath.showTieHoles(200f, 300f))
        assertTrue(BrutalReliefMath.showTieHoles(360f, 300f))
        assertTrue(BrutalReliefMath.showTieHoles(220f, 140f))
        assertTrue(BrutalReliefMath.HOLES_MIN_WIDTH_DP >= BrutalReliefMath.CAVITY_MIN_WIDTH_DP)
        assertTrue(BrutalReliefMath.HOLES_MIN_HEIGHT_DP >= BrutalReliefMath.CAVITY_MIN_HEIGHT_DP)
    }

    @Test
    fun `pusat lubang baut simetris titik dan berada di dalam panel`() {
        val w = 1080f
        val h = 700f
        val m = 48f
        val c = BrutalReliefMath.tieHoleCenters(w, h, m)
        assertEquals(8, c.size)
        // kiri-atas, kanan-atas, kiri-bawah, kanan-bawah
        assertEquals(m, c[0], 0f); assertEquals(m, c[1], 0f)
        assertEquals(w - m, c[2], 0f); assertEquals(m, c[3], 0f)
        assertEquals(m, c[4], 0f); assertEquals(h - m, c[5], 0f)
        assertEquals(w - m, c[6], 0f); assertEquals(h - m, c[7], 0f)
        // simetri titik terhadap pusat panel
        assertEquals(w - c[0], c[6], 0f); assertEquals(h - c[1], c[7], 0f)
        assertEquals(w - c[2], c[4], 0f); assertEquals(h - c[3], c[5], 0f)
    }

    @Test
    fun `lubang baut jatuh di dalam kaset dan di sebelah dalam garis potong sudut`() {
        val cut = UltramarineCutLg.value
        val inset = BrutalCavityInset.value
        val wall = BrutalCavityWall.value
        val margin = BrutalTieHoleMargin.value
        val hole = BrutalTieHole.value
        // Garis potong sudut kaset (kiri-atas / kanan-bawah) pada koordinat panel: x + y = cut + 2 * inset.
        assertTrue("sudut terdekat lubang harus di dalam garis potong kaset", 2f * (margin - hole / 2f) > cut + 2f * inset)
        // Di sisi tak terpotong (kanan-atas / kiri-bawah) lubang tak boleh menimpa dinding gelap kaset.
        assertTrue("lubang tak boleh menimpa dinding kaset", margin - hole / 2f >= inset + wall)
    }

    @Test
    fun `dinding gelap lebih tebal dari bibir, kaset di dalam border, dan alfa dasar wajar`() {
        assertTrue(BrutalCavityWall.value > BrutalCavityRim.value)
        assertTrue("kaset harus di dalam border 2dp", BrutalCavityInset.value > BrutalBorderWidth.value)
        assertTrue(BrutalCavityFloorAlpha > 0f && BrutalCavityFloorAlpha < 0.5f)
        assertEquals("pembagi alur = 2dp gelap + 1dp bibir (paket 7)", 2f, BrutalGrooveDepth.value, 0f)
        assertEquals(1f, BrutalGrooveRim.value, 0f)
    }

    @Test
    fun `warna relief sesuai paket v5 dan tanpa putih murni`() {
        // Batch 766: paket v5 menyetel ulang token relief (Void Cavity Shadow #05070B, Cavity Rim Light #2D3648).
        assertEquals("Void Cavity Shadow", Color(0xFF05070B), UltramarineDarkCavity)
        assertEquals("Cavity Rim Light", Color(0xFF2D3648), UltramarineDarkRim)
        assertTrue(UltramarineDarkIce != Color.White)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // PENJAGA SUMBER
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun uiDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui").map { File(it) }.firstOrNull { it.isDirectory }

    // Sama pola `DecorBudgetTest`: kata terlarang di KOMENTAR (penjelasan anggaran GPU) tak dihitung, hanya kode.
    private fun codeOnly(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }

    @Test
    fun `penjaga sumber - kaset terpasang di frostedGlass hanya untuk Klein gelap, antara background dan border`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val glass = File(dir, "theme/BlurUtils.kt").readText()
        val hook = ".then(if (isUltramarine && isDark) Modifier.brutalCavity(shape) else Modifier)"
        assertTrue("Pemasangan kaset tak ditemukan di frostedGlass()", glass.contains(hook))
        val bg = glass.indexOf(".background(tint.copy(alpha = effectiveAlpha), shape)")
        val cavity = glass.indexOf("Modifier.brutalCavity(shape)")
        val border = glass.indexOf("base.border(edgeWidth, edgeBrush, shape)")
        assertTrue("background harus ada", bg >= 0)
        assertTrue("kaset harus SESUDAH background (di atas warna lempeng)", cavity > bg)
        assertTrue("kaset harus SEBELUM border (garis Ice tetap di atas)", border > cavity)
    }

    @Test
    fun `penjaga sumber - pembagi alur ukiran hanya di Klein gelap, tema lain tetap garis rambut`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val settings = File(dir, "SettingsComponents.kt").readText()
        assertTrue(settings.contains("if (isUltramarineTheme() && LocalIsDarkTheme.current) {"))
        assertTrue(settings.contains("EngravedGrooveDivider(modifier = Modifier.padding(start = inset))"))
        assertTrue("cabang garis rambut tema lain harus tetap ada", settings.contains("thickness = 0.5.dp"))
    }

    @Test
    fun `penjaga sumber - relief statis sesuai anggaran GPU Batch 740 dan paket (tanpa blur, animasi, gradien, putih murni)`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val code = codeOnly(File(dir, "theme/BrutalRelief.kt").readText())
        listOf(
            ".blur(", "RenderEffect", "BlurEffect(", "BlurMaskFilter", "rememberInfiniteTransition", "infiniteRepeatable",
            "withFrameNanos", "animate", "Brush.", "Color.White", "0xFFFFFFFF"
        ).forEach { banned ->
            assertFalse("BrutalRelief.kt tak boleh memuat \"$banned\"", code.contains(banned))
        }
        assertTrue("geometri harus dibangun sekali per ukuran", code.contains("drawWithCache"))
        assertEquals("tepat satu clipPath per gambar kaset", 1, Regex("clipPath\\(").findAll(code).count())
    }
}
