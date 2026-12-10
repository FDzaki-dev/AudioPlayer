package com.rudi.audioplayer.util

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.View
import android.view.ViewGroup
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Batch 735 — transisi + gulir terasa "terkunci 60 Hz" di layar 120 Hz (Infinix X6855, Android 16).
 *
 * AKAR (dari log + riwayat proyek): ROM ini menaikkan layar ke 120 Hz HANYA selama jari menyentuh ("60 Hz saat standby,
 * 120 Hz saat dipakai" — user, Batch 643; luncuran bubble lewat tap = 120 Hz solid tetapi auto-minimize tanpa sentuhan = 60 Hz,
 * Batch 666). Fling sesudah jari diangkat dan transisi navigasi/sheet berjalan TANPA sentuhan, jadi kembali ke 60 Hz.
 * Aplikasi tidak pernah meminta refresh rate (0 `preferredDisplayModeId`, 0 `requestedFrameRate` di MainActivity).
 *
 * PERBAIKAN: selama Activity tampil, jendela meminta mode layar ber-refresh-rate TERTINGGI pada resolusi yang sama
 * (`WindowManager.LayoutParams.preferredDisplayModeId`) — berlaku juga untuk sheet/dialog yang dibuka di atasnya, karena
 * jendela tanpa preferensi tidak membatalkan preferensi jendela di bawahnya. Mode dipilih hanya bila perpindahan dari mode aktif
 * mulus (`Display.Mode.alternativeRefreshRates`; ROM yang tak melaporkannya dianggap aman) supaya tak ada layar berkedip.
 * Di Android 15+ (API 35) kategori HIGH juga dipasang pada pohon View jendela (`View.requestedFrameRate`) sebagai jalur kedua.
 * Keduanya HANYA petunjuk: pengaturan refresh rate pengguna (mis. "Standar 60 Hz"), mode hemat daya, dan thermal tetap menang;
 * tak ada efek di perangkat yang tak mendukung. Saklar: Pengaturan Putar > Refresh Rate Tinggi (`PowerSavingStore`).
 *
 * Murni JVM: [pickPeak] (diuji `HighRefreshModeTest`). Bagian Android: [apply].
 */
object HighRefreshMode {
    private const val TAG = "HighRefresh"
    private const val RATE_EPSILON = 0.5f
    private const val VERIFY_DELAY_MS = 1_500L
    private const val VIEW_HINT_DEPTH = 4
    private const val NO_PREFERENCE = 0

    /** Salinan data `Display.Mode` yang dibutuhkan keputusan (tanpa kelas Android, supaya bisa diuji di JVM). */
    data class ModeInfo(
        val id: Int,
        val width: Int,
        val height: Int,
        val refreshRate: Float,
        val alternativeRates: List<Float> = emptyList()
    )

    // Baris log terakhir yang ditulis: `AtomicReference` (bukan `var` di `object`) supaya SpotBugs tak menandai penulisan statis.
    private val lastDecisionLog = AtomicReference<String?>(null)

    /**
     * Pilih mode tujuan: refresh rate tertinggi pada resolusi yang sama dengan [current] yang bisa dicapai mulus dari [current].
     * `null` = tak ada yang perlu diminta (mis. satu-satunya mode seamless adalah mode aktif yang BUKAN refresh rate tertinggi —
     * meminta mode itu justru mengunci layar ke rate yang lebih rendah).
     */
    fun pickPeak(current: ModeInfo, supported: List<ModeInfo>): ModeInfo? {
        val sameSize = supported.filter { it.width == current.width && it.height == current.height }
        val ordered = (sameSize + current).distinctBy { it.id }.sortedByDescending { it.refreshRate }
        val best = ordered.firstOrNull { it.id == current.id || isSeamless(current, it) } ?: return null
        val peakRate = ordered.first().refreshRate
        return if (best.id == current.id && best.refreshRate < peakRate - RATE_EPSILON) null else best
    }

    /** Mulus bila salah satu sisi melaporkan sisi lain sebagai alternatif; kedua sisi tanpa laporan = anggap aman. */
    fun isSeamless(from: ModeInfo, to: ModeInfo): Boolean {
        if (from.alternativeRates.isEmpty() && to.alternativeRates.isEmpty()) return true
        return from.alternativeRates.any { abs(it - to.refreshRate) < RATE_EPSILON } ||
            to.alternativeRates.any { abs(it - from.refreshRate) < RATE_EPSILON }
    }

    /**
     * Pasang/cabut permintaan refresh rate tinggi pada jendela [activity]. Dipanggil dari thread utama (`onResume` dan saat saklar
     * berubah). Gagal apa pun = tak ada efek (petunjuk saja), tidak pernah melempar.
     */
    fun apply(activity: Activity, enabled: Boolean) {
        runCatching {
            val window = activity.window
            val attrs = window.attributes
            val display = activity.displayOrNull()
            val modes = display?.supportedModes?.map { it.toInfo() }.orEmpty()
            val current = display?.mode?.toInfo()
            val target = if (enabled && current != null) pickPeak(current, modes) else null
            val wantedId = target?.id ?: NO_PREFERENCE
            if (attrs.preferredDisplayModeId != wantedId) {
                attrs.preferredDisplayModeId = wantedId
                window.attributes = attrs
            }
            hintViewTree(window.decorView, enabled, VIEW_HINT_DEPTH)
            logDecision(activity, enabled, current, target, modes)
        }.onFailure { logAsync("Gagal memasang refresh rate tinggi: ${it.javaClass.simpleName}: ${it.message}") }
    }

    // `Context.getDisplay()` melempar bila konteks tak terkait layar; bungkus supaya tipe hasil pasti nullable.
    private fun Activity.displayOrNull(): Display? = runCatching { display }.getOrNull()

    private fun Display.Mode.toInfo(): ModeInfo =
        ModeInfo(modeId, physicalWidth, physicalHeight, refreshRate, alternativeRefreshRates.toList())

    /** API 35+: kategori HIGH pada tiap View (ViewGroup TIDAK meneruskannya ke child — pola sama dgn bubble, Batch 667). */
    private fun hintViewTree(view: View, high: Boolean, depth: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        view.requestedFrameRate =
            if (high) View.REQUESTED_FRAME_RATE_CATEGORY_HIGH else View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
        if (depth <= 0 || view !is ViewGroup) return
        for (i in 0 until view.childCount) hintViewTree(view.getChildAt(i), high, depth - 1)
    }

    private fun logDecision(activity: Activity, enabled: Boolean, current: ModeInfo?, target: ModeInfo?, modes: List<ModeInfo>) {
        val summary = "saklar=${if (enabled) "AKTIF" else "MATI"} aktif=${current.describe()} dipilih=${target.describe()} " +
            "mode_tersedia=[${modes.joinToString("; ") { it.describe() }}]"
        if (lastDecisionLog.getAndSet(summary) == summary) return
        logAsync("Refresh rate tinggi: $summary")
        if (!enabled || target == null) return
        // Bukti di log berikutnya: bila PIN bekerja, mode AKTIF setelah jeda singkat = mode dipilih walau layar sedang diam.
        activity.window.decorView.postDelayed({
            val now = activity.displayOrNull()?.mode?.toInfo()
            logAsync("Refresh rate tinggi: ${VERIFY_DELAY_MS}ms kemudian aktif=${now.describe()} (dipilih=${target.describe()})")
        }, VERIFY_DELAY_MS)
    }

    private fun ModeInfo?.describe(): String =
        if (this == null) "-" else "#$id ${width}x$height@${refreshRate}Hz alt=$alternativeRates"

    // AppLogger.w menulis berkas SINKRON di thread pemanggil (Batch 679) -> jangan dari thread utama.
    private fun logAsync(message: String) {
        thread(name = "HighRefreshLog", isDaemon = true) { AppLogger.w(TAG, message) }
    }
}
