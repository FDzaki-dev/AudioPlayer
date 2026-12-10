package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FramePacerTest {

    private val rates = listOf(120f, 90f, 60f)

    private fun frames(ms: Float, n: Int = 60, slowEvery: Int = 0, slowMs: Float = 40f): List<Float> =
        List(n) { i -> if (slowEvery > 0 && i % slowEvery == 0) slowMs else ms }

    @Test
    fun `missFraction menghitung frame di atas anggaran`() {
        val d = listOf(5f, 7f, 9f, 12f, 20f)
        assertEquals(0.6f, FramePacer.missFraction(d, 120f), 0.0001f) // anggaran 8,33: 9,12,20 telat
        assertEquals(0.4f, FramePacer.missFraction(d, 90f), 0.0001f) // anggaran 11,11: 12,20 telat
        assertEquals(0.2f, FramePacer.missFraction(d, 60f), 0.0001f) // anggaran 16,67: 20 telat
        assertEquals(0f, FramePacer.missFraction(emptyList(), 60f), 0f)
    }

    @Test
    fun `percentile nearest-rank`() {
        val d = (1..10).map { it.toFloat() }
        assertEquals(9f, FramePacer.percentile(d, 0.9f), 0f)
        assertEquals(5f, FramePacer.percentile(d, 0.5f), 0f)
        assertEquals(10f, FramePacer.percentile(d, 0.99f), 0f)
        assertEquals(0f, FramePacer.percentile(emptyList(), 0.9f), 0f)
    }

    @Test
    fun `recommend memilih rate tertinggi yang masih cukup`() {
        assertEquals(120f, FramePacer.recommend(frames(6f), rates), 0f)
        assertEquals(90f, FramePacer.recommend(frames(10f), rates), 0f)
        assertEquals(60f, FramePacer.recommend(frames(15f), rates), 0f)
    }

    @Test
    fun `recommend jatuh ke rate terendah bila semua rate gagal`() {
        assertEquals(60f, FramePacer.recommend(frames(30f), rates), 0f)
        assertEquals(0f, FramePacer.recommend(frames(5f), emptyList()), 0f)
    }

    @Test
    fun `recommend mentoleransi frame telat sampai 10 persen`() {
        // 5 dari 60 (8,3%) lambat 40 ms, sisanya 6 ms -> masih 120 Hz
        assertEquals(120f, FramePacer.recommend(frames(6f, slowEvery = 12), rates), 0f)
        // tiap 4 frame (25%) lambat -> turun
        assertEquals(60f, FramePacer.recommend(frames(6f, slowEvery = 4, slowMs = 20f), rates), 0f)
    }

    @Test
    fun `governor turun setelah dua jendela buruk berturut-turut`() {
        val g = FramePacer.Governor(rates)
        assertEquals(120f, g.capHz, 0f)
        assertNull(g.onWindow(frames(15f), 1_000L))
        assertEquals(60f, g.onWindow(frames(15f), 2_000L))
        assertEquals(60f, g.capHz, 0f)
    }

    @Test
    fun `jendela baik di antaranya mereset hitungan turun`() {
        val g = FramePacer.Governor(rates)
        assertNull(g.onWindow(frames(15f), 1_000L))
        assertNull(g.onWindow(frames(5f), 2_000L)) // baik -> reset
        assertNull(g.onWindow(frames(15f), 3_000L)) // hitungan mulai lagi dari 1
        assertEquals(120f, g.capHz, 0f)
    }

    @Test
    fun `governor naik satu langkah setelah empat jendela baik dan jeda`() {
        val g = FramePacer.Governor(rates)
        g.onWindow(frames(15f), 1_000L)
        g.onWindow(frames(15f), 2_000L) // -> 60, perubahan terakhir t=2000
        assertEquals(60f, g.capHz, 0f)
        for (t in listOf(3_000L, 4_000L, 5_000L, 6_000L)) assertNull(g.onWindow(frames(5f), t)) // jeda 20 dtk belum lewat
        val up = g.onWindow(frames(5f), 25_000L)
        assertNotNull(up)
        assertEquals(90f, up!!, 0f) // satu langkah (bukan langsung 120)
    }

    @Test
    fun `governor menahan batas bila rate terendah pun gagal`() {
        // Log v738: jendela cold start p90 114,8 ms, telat@60=30% menurunkan 144 -> 60 Hz. Frame lambat di rate mana pun = bukan bukti rate.
        val g = FramePacer.Governor(rates)
        for (t in listOf(1_000L, 2_000L, 3_000L, 4_000L)) assertNull(g.onWindow(frames(30f), t))
        assertEquals(120f, g.capHz, 0f)
        // 8 dari 60 frame (13,3%) lambat @60 Hz (> 10%) tetap ditahan
        assertNull(g.onWindow(frames(6f, slowEvery = 8, slowMs = 40f), 5_000L)) // 13,3% lambat @60
        assertEquals(120f, g.capHz, 0f)
    }

    @Test
    fun `jendela tertahan mereset hitungan turun`() {
        val g = FramePacer.Governor(rates)
        assertNull(g.onWindow(frames(15f), 1_000L)) // hitungan turun = 1
        assertNull(g.onWindow(frames(30f), 2_000L)) // tertahan -> reset
        assertNull(g.onWindow(frames(15f), 3_000L)) // mulai lagi dari 1, belum turun
        assertEquals(120f, g.capHz, 0f)
        assertEquals(60f, g.onWindow(frames(15f), 4_000L)) // dua berturut-turut -> turun
    }

    @Test
    fun `masa tenang mengikuti yang lebih akhir antara proses dan resume`() {
        // proses baru mulai (t=0), resume pada 3 dtk: tunggu sampai 10 dtk sejak proses mulai
        assertEquals(FramePacer.PROCESS_GRACE_MS, FramePacer.quietUntilMs(0L, 3_000L))
        // proses sudah lama, resume pada 60 dtk: hanya masa tenang resume
        assertEquals(60_000L + FramePacer.RESUME_GRACE_MS, FramePacer.quietUntilMs(0L, 60_000L))
        // batas tepat: resume + masa tenang resume = proses + masa tenang proses
        val start = 5_000L
        val now = start + FramePacer.PROCESS_GRACE_MS - FramePacer.RESUME_GRACE_MS
        assertEquals(start + FramePacer.PROCESS_GRACE_MS, FramePacer.quietUntilMs(start, now))
    }

    @Test
    fun `governor satu rate saja tak pernah berubah`() {
        val g = FramePacer.Governor(listOf(60f))
        assertNull(g.onWindow(frames(30f), 1_000L))
        assertNull(g.onWindow(frames(30f), 2_000L))
        assertEquals(60f, g.capHz, 0f)
    }
}
