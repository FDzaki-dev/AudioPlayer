package com.rudi.audioplayer.util

import android.app.Activity
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import kotlin.math.round

/**
 * Batch 738 — "kaku/patah-patah" setelah layar tak lagi terkunci 60 Hz. Mengukur waktu kerja tiap frame jendela Activity lewat
 * `FrameMetrics` (callback di thread latar sendiri; tak menyentuh thread UI) untuk dua hal:
 *  1. LOG ringkasan per RENTETAN frame (gulir/transisi): persentil total + persen frame telat di 120/90/60 Hz + p90 per tahap
 *     (UI = input+animasi+ukur+gambar, RENDER = sync+perintah+swap, GPU) -> baris `FrameStats` di logcat (tombol Ekspor Logcat);
 *     kolom `terikat=` menunjuk tahap penghambat nyata (CPU UI / RenderThread / GPU) untuk perbaikan berikutnya.
 *  2. [FramePacer.Governor] memilih rate tertinggi yang SANGGUP dijaga UI (lihat FramePacer) dan melapor lewat [onCap] di thread utama.
 * Frame pertama setelah jendela tampil (`FIRST_DRAW_FRAME`) dibuang dari sampel. Tidak ada pekerjaan saat UI diam (tak ada frame).
 */
class FrameMonitor(
    private val activity: Activity,
    private val governorEnabled: () -> Boolean,
    private val ratesProvider: () -> List<Float>,
    private val onCap: (Float) -> Unit
) {
    private class Sample(val total: Float, val ui: Float, val render: Float, val gpu: Float)

    private var worker: HandlerThread? = null
    private var handler: Handler? = null

    @Volatile
    private var governor: FramePacer.Governor? = null

    // Hanya disentuh di thread worker.
    private val burst = ArrayList<Sample>()
    private val decisionWindow = ArrayList<Float>()
    private val flushBurst = Runnable { flush() }

    private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, dropped -> onFrame(metrics, dropped) }

    /** Dipanggil di thread utama (`onResume`). */
    fun start() {
        if (worker != null) return
        runCatching {
            if (governor == null) governor = FramePacer.Governor(ratesProvider())
            val thread = HandlerThread("FrameMonitor", Process.THREAD_PRIORITY_BACKGROUND).also { it.start() }
            val h = Handler(thread.looper)
            worker = thread
            handler = h
            activity.window.addOnFrameMetricsAvailableListener(listener, h)
        }
    }

    /** Dipanggil di thread utama (`onPause`). */
    fun stop() {
        val thread = worker ?: return
        runCatching { activity.window.removeOnFrameMetricsAvailableListener(listener) }
        handler?.post { flush() }
        thread.quitSafely()
        worker = null
        handler = null
    }

    private fun ms(metrics: FrameMetrics, id: Int): Float = metrics.getMetric(id) / NS_PER_MS

    private fun onFrame(metrics: FrameMetrics, dropped: Int) {
        if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return
        val total = ms(metrics, FrameMetrics.TOTAL_DURATION)
        val ui = ms(metrics, FrameMetrics.INPUT_HANDLING_DURATION) + ms(metrics, FrameMetrics.ANIMATION_DURATION) +
            ms(metrics, FrameMetrics.LAYOUT_MEASURE_DURATION) + ms(metrics, FrameMetrics.DRAW_DURATION)
        val render = ms(metrics, FrameMetrics.SYNC_DURATION) + ms(metrics, FrameMetrics.COMMAND_ISSUE_DURATION) +
            ms(metrics, FrameMetrics.SWAP_BUFFERS_DURATION)
        burst.add(Sample(total, ui, render, ms(metrics, FrameMetrics.GPU_DURATION)))
        // Frame yang dijatuhkan pemanggil (callback terlambat) dihitung sebagai frame sangat telat pada jendela keputusan.
        decisionWindow.add(if (dropped > 0) maxOf(total, DROPPED_PENALTY_MS) else total)
        handler?.let {
            it.removeCallbacks(flushBurst)
            it.postDelayed(flushBurst, BURST_GAP_MS)
        }
        if (decisionWindow.size >= FramePacer.WINDOW_FRAMES) decide()
    }

    private fun decide() {
        val sample = ArrayList(decisionWindow)
        decisionWindow.clear()
        val gov = governor ?: return
        if (!governorEnabled()) return
        val cap = gov.onWindow(sample, SystemClock.elapsedRealtime()) ?: return
        AppLogger.w(TAG, "Pacing: batas rate UI -> ${cap}Hz (p90=${f(FramePacer.percentile(sample, P90))}ms " +
            "telat@${gov.topHz}=${pct(FramePacer.missFraction(sample, gov.topHz))}% telat@$cap=${pct(FramePacer.missFraction(sample, cap))}%)")
        activity.runOnUiThread { onCap(cap) }
    }

    private fun flush() {
        val n = burst.size
        if (n >= MIN_BURST_FRAMES) {
            val totals = burst.map { it.total }
            val ui = FramePacer.percentile(burst.map { it.ui }, P90)
            val render = FramePacer.percentile(burst.map { it.render }, P90)
            val gpu = FramePacer.percentile(burst.map { it.gpu }, P90)
            val bound = when (maxOf(ui, render, gpu)) {
                gpu -> "GPU"
                ui -> "UI"
                else -> "RENDER"
            }
            AppLogger.w(
                TAG,
                "n=$n total p50=${f(FramePacer.percentile(totals, P50))} p90=${f(FramePacer.percentile(totals, P90))} " +
                    "p99=${f(FramePacer.percentile(totals, P99))} max=${f(totals.max())}ms | telat@120=${pct(FramePacer.missFraction(totals, HZ_120))}% " +
                    "@90=${pct(FramePacer.missFraction(totals, HZ_90))}% @60=${pct(FramePacer.missFraction(totals, HZ_60))}% | " +
                    "p90 ui=${f(ui)} render=${f(render)} gpu=${f(gpu)}ms terikat=$bound batas=${governor?.capHz ?: 0f}Hz"
            )
        }
        burst.clear()
    }

    private fun f(value: Float): String = (round(value * 10f) / 10f).toString()

    private fun pct(fraction: Float): Int = round(fraction * 100f).toInt()

    private companion object {
        const val TAG = "FrameStats"
        const val NS_PER_MS = 1_000_000f
        const val BURST_GAP_MS = 700L
        const val MIN_BURST_FRAMES = 12
        const val DROPPED_PENALTY_MS = 40f
        const val P50 = 0.5f
        const val P90 = 0.9f
        const val P99 = 0.99f
        const val HZ_120 = 120f
        const val HZ_90 = 90f
        const val HZ_60 = 60f
    }
}
