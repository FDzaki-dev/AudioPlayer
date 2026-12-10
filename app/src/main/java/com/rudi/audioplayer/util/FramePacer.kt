package com.rudi.audioplayer.util

import kotlin.math.ceil

/**
 * Batch 738 — logika murni (JVM) penentu refresh rate yang SANGGUP dijaga UI, dipakai [FrameMonitor] + [HighRefreshMode].
 *
 * Latar: Batch 735/736 membuat layar tidak lagi turun ke 60 Hz, tetapi anggaran frame ikut menyusut (120 Hz = 8,3 ms, 90 Hz = 11,1 ms,
 * 60 Hz = 16,7 ms). UI neumorphic yang butuh 10-14 ms/frame tampak mulus di 60 Hz namun "kaku/patah-patah" di 120 Hz karena tiap frame
 * telat melewati vsync (irama 8/16/8/25 ms). Waktu kerja satu frame (CPU + GPU) nyaris TIDAK bergantung pada refresh rate, jadi
 * dari sampel durasi frame yang sama bisa dihitung rate tertinggi yang masih dipenuhi (fraksi frame telat <= [MAX_MISS_FRACTION]).
 * [Governor] menurunkan batas rate cepat (2 jendela berturut-turut) dan menaikkannya lambat (4 jendela + jeda), satu langkah sekali,
 * supaya irama stabil dan tidak berpindah-pindah mode layar.
 *
 * Batch 739 — [Governor] menahan batas bila rate terendah pun gagal (frame lambat di rate mana pun) dan [FrameMonitor] tak memutuskan
 * selama masa tenang ([quietUntilMs]) setelah proses/resume mulai.
 */
object FramePacer {
    /** Jumlah frame per jendela keputusan (~0,5-1 dtk frame aktif). */
    const val WINDOW_FRAMES = 60
    const val MAX_MISS_FRACTION = 0.10f
    private const val RATE_EPSILON = 0.5f
    private const val DOWN_WINDOWS = 2
    private const val UP_WINDOWS = 4
    private const val UP_COOLDOWN_MS = 20_000L

    /** Batch 739 — frame cold start/JIT bukan bukti kemampuan rate: tak ada keputusan sampai sekian ms sejak PROSES mulai. */
    const val PROCESS_GRACE_MS = 10_000L

    /** Batch 739 — frame pertama setelah kembali ke depan (relayout, gambar ulang) juga tak dipakai memutuskan. */
    const val RESUME_GRACE_MS = 1_500L

    /** Batas akhir masa tenang (jam `elapsedRealtime`): yang lebih akhir antara masa tenang proses dan masa tenang resume. */
    fun quietUntilMs(processStartMs: Long, resumeNowMs: Long): Long =
        maxOf(processStartMs + PROCESS_GRACE_MS, resumeNowMs + RESUME_GRACE_MS)

    /** Fraksi frame yang melewati anggaran 1000/[rateHz] ms. */
    fun missFraction(durationsMs: List<Float>, rateHz: Float): Float {
        if (durationsMs.isEmpty() || rateHz <= 0f) return 0f
        val budgetMs = 1000f / rateHz
        return durationsMs.count { it > budgetMs } / durationsMs.size.toFloat()
    }

    /** Persentil nearest-rank; [fraction] 0..1. */
    fun percentile(values: List<Float>, fraction: Float): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val rank = ceil(fraction * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    /** Rate tertinggi di [ratesDescending] dengan fraksi telat <= [maxMiss]; bila tak ada satu pun, rate terendah. */
    fun recommend(durationsMs: List<Float>, ratesDescending: List<Float>, maxMiss: Float = MAX_MISS_FRACTION): Float {
        if (ratesDescending.isEmpty()) return 0f
        return ratesDescending.firstOrNull { missFraction(durationsMs, it) <= maxMiss } ?: ratesDescending.last()
    }

    /** Pengambil keputusan berstatus: turun cepat, naik lambat, satu langkah sekali. Satu thread saja (thread monitor). */
    class Governor(ratesHz: List<Float>) {
        private val rates = ratesHz.sortedDescending()
        private var downStreak = 0
        private var upStreak = 0
        private var lastChangeMs = 0L

        /** Batas rate saat ini (awal = tertinggi). */
        var capHz: Float = rates.firstOrNull() ?: 0f
            private set

        val topHz: Float get() = rates.firstOrNull() ?: 0f

        /** Beri satu jendela durasi frame; kembalikan batas baru bila berubah, selain itu `null`. */
        fun onWindow(durationsMs: List<Float>, nowMs: Long): Float? {
            if (rates.size < 2 || durationsMs.isEmpty()) return null
            // Batch 739 — log v738: jendela cold start (p90 114,8 ms, telat@60=30%) menurunkan layar 144 -> 60 Hz. Bila rate TERENDAH
            // pun gagal, frame lambat di rate mana pun: menurunkan rate tak menolong dan bukan bukti kemampuan -> tahan batas.
            if (missFraction(durationsMs, rates.last()) > MAX_MISS_FRACTION) {
                downStreak = 0
                upStreak = 0
                return null
            }
            val best = recommend(durationsMs, rates)
            return when {
                best < capHz - RATE_EPSILON -> {
                    downStreak++
                    upStreak = 0
                    if (downStreak >= DOWN_WINDOWS) change(best, nowMs) else null
                }
                best > capHz + RATE_EPSILON -> {
                    upStreak++
                    downStreak = 0
                    if (upStreak >= UP_WINDOWS && nowMs - lastChangeMs >= UP_COOLDOWN_MS) change(nextHigher(), nowMs) else null
                }
                else -> {
                    downStreak = 0
                    upStreak = 0
                    null
                }
            }
        }

        private fun nextHigher(): Float = rates.lastOrNull { it > capHz + RATE_EPSILON } ?: capHz

        private fun change(to: Float, nowMs: Long): Float {
            capHz = to
            downStreak = 0
            upStreak = 0
            lastChangeMs = nowMs
            return to
        }
    }
}
