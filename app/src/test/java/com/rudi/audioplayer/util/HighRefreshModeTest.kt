package com.rudi.audioplayer.util

import com.rudi.audioplayer.util.HighRefreshMode.ModeInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighRefreshModeTest {

    private fun mode(id: Int, hz: Float, alt: List<Float> = emptyList(), w: Int = 1080, h: Int = 2436) =
        ModeInfo(id = id, width = w, height = h, refreshRate = hz, alternativeRates = alt)

    @Test
    fun `mode aktif 60 Hz dengan alternatif mulus memilih 120 Hz`() {
        val m60 = mode(1, 60f, listOf(90f, 120f))
        val m90 = mode(2, 90f, listOf(60f, 120f))
        val m120 = mode(3, 120f, listOf(60f, 90f))
        assertEquals(m120, HighRefreshMode.pickPeak(m60, listOf(m60, m90, m120)))
    }

    @Test
    fun `mode aktif sudah tertinggi tetap diminta agar layar tidak turun`() {
        val m60 = mode(1, 60f, listOf(120f))
        val m120 = mode(3, 120f, listOf(60f))
        assertEquals(m120, HighRefreshMode.pickPeak(m120, listOf(m60, m120)))
    }

    @Test
    fun `ROM tanpa laporan alternatif dianggap aman`() {
        val m60 = mode(1, 60f)
        val m120 = mode(3, 120f)
        assertEquals(m120, HighRefreshMode.pickPeak(m60, listOf(m60, m120)))
    }

    @Test
    fun `resolusi berbeda tidak pernah dipilih`() {
        val m60 = mode(1, 60f)
        val lowRes120 = mode(9, 120f, w = 720, h = 1624)
        assertEquals(m60, HighRefreshMode.pickPeak(m60, listOf(m60, lowRes120)))
    }

    @Test
    fun `120 tidak mulus tetapi 90 mulus memilih 90`() {
        val m60 = mode(1, 60f, listOf(90f))
        val m90 = mode(2, 90f, listOf(60f))
        val m120 = mode(3, 120f, listOf(48f))
        assertEquals(m90, HighRefreshMode.pickPeak(m60, listOf(m60, m90, m120)))
    }

    @Test
    fun `tak ada tujuan mulus yang lebih tinggi mengembalikan null bukan mengunci rate rendah`() {
        val m60 = mode(1, 60f, listOf(50f))
        val m120 = mode(3, 120f, listOf(48f))
        assertNull(HighRefreshMode.pickPeak(m60, listOf(m60, m120)))
    }

    @Test
    fun `satu mode saja adalah puncak dirinya sendiri`() {
        val only = mode(1, 60f)
        assertEquals(only, HighRefreshMode.pickPeak(only, listOf(only)))
    }

    @Test
    fun `mulus dibaca dari salah satu arah`() {
        val m60 = mode(1, 60f)
        val m120 = mode(3, 120f, listOf(60f))
        assertTrue(HighRefreshMode.isSeamless(m60, m120))
        assertTrue(HighRefreshMode.isSeamless(m120, m60))
    }

    @Test
    fun `toleransi selisih rate pecahan`() {
        val m60 = mode(1, 59.99f)
        val m120 = mode(3, 119.99f, listOf(60.0f))
        assertTrue(HighRefreshMode.isSeamless(m60, m120))
        assertFalse(HighRefreshMode.isSeamless(mode(1, 60f, listOf(90f)), mode(3, 120f, listOf(48f))))
    }

    @Test
    fun `batas rate memilih mode tertinggi di bawah batas`() {
        val m60 = mode(1, 60f, listOf(90f, 120f))
        val m90 = mode(2, 90f, listOf(60f, 120f))
        val m120 = mode(3, 120f, listOf(60f, 90f))
        assertEquals(m90, HighRefreshMode.pickPeak(m120, listOf(m60, m90, m120), 90f))
        assertEquals(m60, HighRefreshMode.pickPeak(m120, listOf(m60, m90, m120), 60f))
        assertEquals(m120, HighRefreshMode.pickPeak(m60, listOf(m60, m90, m120), 120f))
    }

    @Test
    fun `batas di bawah semua mode mengembalikan null`() {
        val m60 = mode(1, 60f)
        val m120 = mode(3, 120f)
        assertNull(HighRefreshMode.pickPeak(m120, listOf(m60, m120), 30f))
    }
}
