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
 *
 * Batch 739 — log v738 (perangkat nyata): (1) jendela keputusan pertama = frame COLD START (p90 114,8 ms, 2,2 dtk setelah proses mulai)
 * langsung menurunkan layar 144 -> 60 Hz -> kini tak ada keputusan selama masa tenang ([FramePacer.quietUntilMs]); (2) 0 baris rentetan
 * `terikat=` di logcat walau berkali-kali gulir: rentetan hanya ditutup bila TAK ADA frame 700 ms, padahal frame terus mengalir
 * (animasi kontinu) -> kini juga ditutup saat penuh ([MAX_BURST_FRAMES]), dicatat paling sering sekali per [FULL_LOG_GAP_MS].
 *
 * Batch 740 — log v739: `terikat=GPU` di SETIAP rentetan (gpu p90 18-31 ms, ui 3,6-6 ms). Tiap rentetan kini juga diumpan ke
 * [DecorBudget.Governor] (jaring pengaman: rentetan GPU-berat berturut-turut menurunkan level dekorasi) dan baris FrameStats memuat
 * `dekor=<level>` supaya log berikutnya langsung menunjukkan apakah dekorasi sedang diturunkan.
 */
class FrameMonitor(
    private val activity: Activity,
    private val governorEnabled: () -> Boolean,
    private val ratesProvider: () -> List<Float>,
    private val onCap: (Float) -> Unit
) {
    private class Sample(val total: Float, val ui: Float, val render: Float, val gpu: Float)

    // Ditulis di thread utama (`start`/`stop`), dibaca di thread worker: callback yang tiba setelah `stop` diabaikan.
    @Volatile
    private var active = false

    @Volatile
    private var governor: FramePacer.Governor? = null

    // Hanya disentuh di thread worker (dibuat di `start`, level awal = level global saat ini).
    @Volatile
    private var decor: DecorBudget.Governor? = null

    // Batas akhir masa tenang (jam elapsedRealtime): ditulis di thread utama (`start`), dibaca di thread worker.
    @Volatile
    private var quietUntilMs = 0L

    // Hanya disentuh di thread worker.
    private val burst = ArrayList<Sample>()
    private val decisionWindow = ArrayList<Float>()
    private var lastFullLogMs = 0L
    private val flushBurst = Runnable { flush(END_GAP) }

    private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, dropped -> onFrame(metrics, dropped) }

    /** Dipanggil di thread utama (`onResume`). */
    fun start() {
        if (active) return
        runCatching {
            if (governor == null) governor = FramePacer.Governor(ratesProvider())
            if (decor == null) decor = DecorBudget.Governor(DecorBudget.level)
            val now = SystemClock.elapsedRealtime()
            quietUntilMs = FramePacer.quietUntilMs(Process.getStartElapsedRealtime(), now)
            val h = workerHandler
            activity.window.addOnFrameMetricsAvailableListener(listener, h)
            active = true
            // AppLogger.w menulis berkas sinkron: lewat thread worker, bukan thread utama.
            h.post {
                AppLogger.w(
                    TAG,
                    "Pengukur frame aktif: tertinggi=${governor?.topHz ?: 0f}Hz batas=${governor?.capHz ?: 0f}Hz " +
                        "tenang_sisa=${maxOf(0L, quietUntilMs - now)}ms sejak_proses_mulai=${now - Process.getStartElapsedRealtime()}ms"
                )
            }
        }
    }

    /** Dipanggil di thread utama (`onPause`). */
    fun stop() {
        if (!active) return
        active = false
        runCatching { activity.window.removeOnFrameMetricsAvailableListener(listener) }
        workerHandler.removeCallbacks(flushBurst)
        workerHandler.post { flush(END_STOP) }
    }

    private fun ms(metrics: FrameMetrics, id: Int): Float = metrics.getMetric(id) / NS_PER_MS

    private fun onFrame(metrics: FrameMetrics, dropped: Int) {
        if (!active || metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return
        val total = ms(metrics, FrameMetrics.TOTAL_DURATION)
        val ui = ms(metrics, FrameMetrics.INPUT_HANDLING_DURATION) + ms(metrics, FrameMetrics.ANIMATION_DURATION) +
            ms(metrics, FrameMetrics.LAYOUT_MEASURE_DURATION) + ms(metrics, FrameMetrics.DRAW_DURATION)
        val render = ms(metrics, FrameMetrics.SYNC_DURATION) + ms(metrics, FrameMetrics.COMMAND_ISSUE_DURATION) +
            ms(metrics, FrameMetrics.SWAP_BUFFERS_DURATION)
        burst.add(Sample(total, ui, render, ms(metrics, FrameMetrics.GPU_DURATION)))
        // Batch 739 — masa tenang (cold start/JIT, relayout resume): frame dicatat di rentetan (diagnosis) tetapi TAK masuk jendela keputusan.
        if (SystemClock.elapsedRealtime() < quietUntilMs) {
            decisionWindow.clear()
        } else {
            // Frame yang dijatuhkan pemanggil (callback terlambat) dihitung sebagai frame sangat telat pada jendela keputusan.
            decisionWindow.add(if (dropped > 0) maxOf(total, DROPPED_PENALTY_MS) else total)
        }
        workerHandler.removeCallbacks(flushBurst)
        workerHandler.postDelayed(flushBurst, BURST_GAP_MS)
        if (burst.size >= MAX_BURST_FRAMES) flushFull()
        if (decisionWindow.size >= FramePacer.WINDOW_FRAMES) decide()
    }

    /** Frame terus mengalir tanpa jeda 700 ms: tutup rentetan karena penuh; catat paling sering sekali per [FULL_LOG_GAP_MS]. */
    private fun flushFull() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastFullLogMs >= FULL_LOG_GAP_MS) {
            lastFullLogMs = now
            flush(END_FULL)
        } else {
            burst.clear()
        }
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

    private fun flush(end: String) {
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
            val quiet = SystemClock.elapsedRealtime() < quietUntilMs
            val newDecor = decor?.onBurst(
                frames = n,
                // Batch 786 — rentetan selama animasi ambient berjalan bukan bukti jank gulir: tak boleh menurunkan level dekorasi.
                gpuBound = bound == "GPU" && !AmbientMotion.active,
                gpuP90Ms = gpu,
                miss60 = FramePacer.missFraction(totals, HZ_60),
                quiet = quiet,
                nowMs = SystemClock.elapsedRealtime()
            )
            AppLogger.w(
                TAG,
                "n=$n total p50=${f(FramePacer.percentile(totals, P50))} p90=${f(FramePacer.percentile(totals, P90))} " +
                    "p99=${f(FramePacer.percentile(totals, P99))} max=${f(totals.max())}ms | telat@120=${pct(FramePacer.missFraction(totals, HZ_120))}% " +
                    "@90=${pct(FramePacer.missFraction(totals, HZ_90))}% @60=${pct(FramePacer.missFraction(totals, HZ_60))}% | " +
                    "p90 ui=${f(ui)} render=${f(render)} gpu=${f(gpu)}ms terikat=$bound batas=${governor?.capHz ?: 0f}Hz " +
                    "aktif=${activeHz()}Hz akhir=$end tenang=${if (quiet) "ya" else "tidak"} dekor=${DecorBudget.label(decor?.level ?: DecorBudget.FULL)} layar=${FrameScreenLabel.get()}"
            )
            if (newDecor != null) {
                val why = if (decor?.lastChangeWasRevert == true) {
                    "dikembalikan: penurunan tak menurunkan gpu p90, penurunan diblokir ${DecorBudget.INEFFECTIVE_BLOCK_MS / 60_000L} mnt"
                } else {
                    "rentetan GPU-berat berturut-turut"
                }
                AppLogger.w(TAG, "Dekor: level -> ${DecorBudget.label(newDecor)} ($why; gpu p90=${f(gpu)}ms)")
                activity.runOnUiThread { DecorBudget.apply(newDecor) }
            }
        }
        burst.clear()
    }

    /** Refresh rate mode layar saat ini (0 = tak terbaca); dibaca di thread worker, gagal apa pun = 0. */
    private fun activeHz(): Int = runCatching { round(activity.display?.mode?.refreshRate ?: 0f).toInt() }.getOrDefault(0)

    private fun f(value: Float): String = (round(value * 10f) / 10f).toString()

    private fun pct(fraction: Float): Int = round(fraction * 100f).toInt()

    private companion object {
        /**
         * Batch 802 — satu thread seumur proses, TIDAK pernah dimatikan: penghapusan listener tidak serentak dengan render thread,
         * jadi data frame tertunda masih di-post setelah `stop` ("sending message to a Handler on a dead thread" di log 18/12).
         */
        val workerHandler: Handler by lazy {
            Handler(HandlerThread("FrameMonitor", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }.looper)
        }

        const val TAG = "FrameStats"
        const val NS_PER_MS = 1_000_000f
        const val BURST_GAP_MS = 700L
        const val MIN_BURST_FRAMES = 12
        const val MAX_BURST_FRAMES = 240
        const val FULL_LOG_GAP_MS = 5_000L
        const val END_GAP = "jeda"
        const val END_FULL = "penuh"
        const val END_STOP = "berhenti"
        const val DROPPED_PENALTY_MS = 40f
        const val P50 = 0.5f
        const val P90 = 0.9f
        const val P99 = 0.99f
        const val HZ_120 = 120f
        const val HZ_90 = 90f
        const val HZ_60 = 60f
    }
}

/**
 * Batch 806 — nama layar (rute navigasi) untuk baris `FrameStats`: log 18/12 (X6850) menunjukkan gpu p90 ~10-14,5 ms di semua level dekorasi tetapi
 * tak memuat layar mana yang diukur, jadi sumber beban GPU non-dekor tak bisa ditunjuk. Ditulis di thread utama (`SideEffect` MainActivity),
 * dibaca di thread worker `FrameMonitor` -> AtomicReference. Hanya pencatatan.
 */
object FrameScreenLabel {
    private val label = java.util.concurrent.atomic.AtomicReference("?")

    fun set(value: String) {
        label.set(value)
    }

    fun get(): String = label.get()
}
