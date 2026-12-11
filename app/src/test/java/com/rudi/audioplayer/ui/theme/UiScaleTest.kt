package com.rudi.audioplayer.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiScaleTest {

    private val eps = 1e-5f

    @Test
    fun `kepadatan efektif = kepadatan asli x faktor`() {
        // Infinix X6850 (log v723): 1080 px lebar, 420 dpi -> density 2.625
        assertEquals(2.625f * UiScale.DENSITY_FACTOR, UiScale.density(2.625f), eps)
        assertEquals(UiScale.DENSITY_FACTOR, UiScale.density(1f), eps)
    }

    @Test
    fun `faktor kepadatan mengecilkan tampilan tetapi tidak sampai terlalu kecil`() {
        assertTrue(UiScale.DENSITY_FACTOR < 1f)
        assertTrue(UiScale.DENSITY_FACTOR >= 0.8f)
    }

    @Test
    fun `font sistem 115 persen milik user dihormati penuh`() {
        // Nilai nyata dari log v723 dan v740: fontScale=1.15. Batch 741: batas atas dinaikkan 1.0 -> 1.15 supaya pilihan
        // ukuran font di perangkat tidak lagi diabaikan app (v740 membuat teks hanya 0,90x ukuran desain).
        assertEquals(1.15f, UiScale.fontScale(1.15f), eps)
        assertEquals(1.15f, UiScale.MAX_FONT_SCALE, eps)
    }

    @Test
    fun `teks efektif pada font sistem 115 persen tidak lebih kecil dari ukuran desain`() {
        // Batch 741 — keluhan "teks terlalu kecil": px per sp = kepadatan efektif x skala font. Penjaga: pada perangkat
        // user (440 dpi = kepadatan 2.75, font 1.15) 1 sp harus >= 1 sp desain pada kepadatan asli, sedangkan kotak `dp`
        // tetap ikut faktor kepadatan (minimalis Batch 724). Menurunkan angka di bawah ini = teks kembali mengecil.
        val density = 2.75f
        val perSpPx = UiScale.density(density) * UiScale.fontScale(1.15f)
        assertTrue(perSpPx >= density)
    }

    @Test
    fun `font sistem di atas batas selalu dipotong ke batas`() {
        assertEquals(UiScale.MAX_FONT_SCALE, UiScale.fontScale(2.0f), eps)
        assertEquals(UiScale.MAX_FONT_SCALE, UiScale.fontScale(UiScale.MAX_FONT_SCALE + 0.01f), eps)
    }

    @Test
    fun `font sistem pada atau di bawah batas dihormati apa adanya`() {
        assertEquals(UiScale.MAX_FONT_SCALE, UiScale.fontScale(UiScale.MAX_FONT_SCALE), eps)
        assertEquals(0.85f, UiScale.fontScale(0.85f), eps)
    }

    @Test
    fun `teks efektif per sp tidak pernah lebih besar dari baseline tanpa font sistem`() {
        // px per sp = density x fontScale. Dengan font sistem 1.15 (kasus user) hasilnya HARUS lebih kecil dari sebelum
        // skala ini; dengan font 1.0 harus tepat faktor kepadatan.
        val density = 2.625f
        val before = density * 1.15f
        val after = UiScale.density(density) * UiScale.fontScale(1.15f)
        assertTrue(after < before)
        assertEquals(density * UiScale.DENSITY_FACTOR, UiScale.density(density) * UiScale.fontScale(1.0f), eps)
    }
}
