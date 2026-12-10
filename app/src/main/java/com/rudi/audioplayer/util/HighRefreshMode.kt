package com.rudi.audioplayer.util

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.ViewGroup
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.round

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
 * Batch 736 — laporan user: \"hanya naik di layar biometrik, setelah itu balik 60 Hz\". Hint View saya di Batch 735 dipasang di `onResume`,
 * SEBELUM `AndroidComposeView` ada (komposisi dibuat saat jendela attach) -> tak pernah menyentuh View yang menggambar; dan Compose
 * hanya memberi suara frame rate saat layer BERGERAK/berubah ukuran, TIDAK saat alpha/scale (transisi). Perbaikan: (1) petunjuk
 * jendela diperluas (`preferredRefreshRate` selain `preferredDisplayModeId`) dan DIPASANG ULANG
 * saat fokus kembali + setelah buka kunci; (2) `Modifier.preferredFrameRate(High)` di root Compose (MainActivity) memberi suara HIGH
 * pada SETIAP layer yang tergambar; (3) [ModeWatcher] mencatat tiap perubahan mode layar (bukti kapan turun ke 60 Hz).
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
    fun pickPeak(current: ModeInfo, supported: List<ModeInfo>, maxRateHz: Float = Float.MAX_VALUE): ModeInfo? {
        val sameSize = supported.filter { it.width == current.width && it.height == current.height }
        // Batch 738 — [maxRateHz] = batas dari FramePacer (UI tak sanggup menjaga rate lebih tinggi): hanya mode <= batas yang dipertimbangkan.
        val ordered = (sameSize + current).distinctBy { it.id }
            .filter { it.refreshRate <= maxRateHz + RATE_EPSILON }
            .sortedByDescending { it.refreshRate }
        val best = ordered.firstOrNull { it.id == current.id || isSeamless(current, it) } ?: return null
        val peakRate = ordered.first().refreshRate
        return if (best.id == current.id && best.refreshRate < peakRate - RATE_EPSILON) null else best
    }

    /** Rate unik (dibulatkan, menurun) mode layar pada resolusi aktif; masukan [FramePacer.Governor]. Kosong bila layar tak terbaca. */
    fun rates(activity: Activity): List<Float> {
        val display = activity.displayOrNull() ?: return emptyList()
        val current = display.mode
        return display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .map { round(it.refreshRate) }
            .distinct()
            .sortedDescending()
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
    fun apply(activity: Activity, enabled: Boolean, reason: String = "onResume", capHz: Float = 0f) {
        runCatching {
            val window = activity.window
            val attrs = window.attributes
            val display = activity.displayOrNull()
            val modes = display?.supportedModes?.map { it.toInfo() }.orEmpty()
            val current = display?.mode?.toInfo()
            val maxRate = if (capHz > 0f) capHz else Float.MAX_VALUE
            val target = if (enabled && current != null) pickPeak(current, modes, maxRate) else null
            val wantedId = target?.id ?: NO_PREFERENCE
            val wantedRate = target?.refreshRate ?: 0f
            // Dua petunjuk berbeda (mode persis + laju render): ROM yang mengabaikan satu jalur sering masih menghormati yang lain;
            // nilainya SALING SELARAS (satu mode puncak) jadi tak ada konflik antar suara. Batch 737 — log_fail_709: Batch 736 juga
            // memakai `preferredMinDisplayRefreshRate`, ternyata API TERSEMBUNYI (tak ada di SDK publik; current.txt AOSP tak memuatnya)
            // -> `Unresolved reference`. Dibuang; hanya field publik `preferredDisplayModeId` + `preferredRefreshRate`.
            if (attrs.preferredDisplayModeId != wantedId || attrs.preferredRefreshRate != wantedRate) {
                attrs.preferredDisplayModeId = wantedId
                attrs.preferredRefreshRate = wantedRate
                window.attributes = attrs
            }
            // Kategori HIGH hanya bila tak ada batas pacing (batas < rate puncak = UI tak sanggup; jangan dorong ROM ke rate lebih tinggi).
            hintViewTree(window.decorView, enabled && capHz <= 0f, VIEW_HINT_DEPTH)
            logDecision(activity, enabled, current, target, modes, reason)
        }.onFailure { logAsync("Gagal memasang refresh rate tinggi: ${it.javaClass.simpleName}: ${it.message}") }
    }

    /**
     * Mencatat SETIAP perubahan mode layar selama Activity di depan (`onResume`..`onPause`): bukti kapan layar turun ke 60 Hz
     * relatif terhadap buka kunci / transisi / gulir. Satu instance per Activity; semua callback di thread utama.
     */
    class ModeWatcher(private val activity: Activity) {
        private var lastRate = 0f
        private val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) = report(displayId)
        }

        fun start() {
            runCatching {
                lastRate = 0f
                activity.getSystemService(DisplayManager::class.java)
                    ?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
            }
        }

        fun stop() {
            runCatching { activity.getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(listener) }
        }

        // `with(HighRefreshMode)`: pembantu di bawah adalah fungsi ekstensi anggota object (butuh penerima eksplisit dari kelas bersarang).
        private fun report(displayId: Int) = with(HighRefreshMode) {
            val display = activity.displayOrNull() ?: return@with
            if (display.displayId != displayId) return@with
            val mode = display.mode.toInfo()
            if (mode.refreshRate == lastRate) return@with
            lastRate = mode.refreshRate
            logAsync("Mode layar berubah: aktif=${mode.describe()} fokus=${activity.hasWindowFocus()}")
        }
    }

    // `Context.getDisplay()` melempar bila konteks tak terkait layar; bungkus supaya tipe hasil pasti nullable.
    internal fun Activity.displayOrNull(): Display? = runCatching { display }.getOrNull()

    internal fun Display.Mode.toInfo(): ModeInfo =
        ModeInfo(modeId, physicalWidth, physicalHeight, refreshRate, alternativeRefreshRates.toList())

    /** API 35+: kategori HIGH pada tiap View (ViewGroup TIDAK meneruskannya ke child — pola sama dgn bubble, Batch 667). */
    private fun hintViewTree(view: View, high: Boolean, depth: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        view.requestedFrameRate =
            if (high) View.REQUESTED_FRAME_RATE_CATEGORY_HIGH else View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
        if (depth <= 0 || view !is ViewGroup) return
        for (i in 0 until view.childCount) hintViewTree(view.getChildAt(i), high, depth - 1)
    }

    private fun logDecision(
        activity: Activity,
        enabled: Boolean,
        current: ModeInfo?,
        target: ModeInfo?,
        modes: List<ModeInfo>,
        reason: String
    ) {
        val summary = "saklar=${if (enabled) "AKTIF" else "MATI"} aktif=${current.describe()} dipilih=${target.describe()} " +
            "mode_tersedia=[${modes.joinToString("; ") { it.describe() }}]"
        if (lastDecisionLog.getAndSet(summary) != summary) logAsync("Refresh rate tinggi [$reason]: $summary")
        if (!enabled || target == null) return
        // Bukti di log berikutnya: bila PIN bekerja, mode AKTIF setelah jeda singkat = mode dipilih walau layar sedang diam.
        activity.window.decorView.postDelayed({
            val now = activity.displayOrNull()?.mode?.toInfo()
            logAsync("Refresh rate tinggi [$reason]: ${VERIFY_DELAY_MS}ms kemudian aktif=${now.describe()} (dipilih=${target.describe()})")
        }, VERIFY_DELAY_MS)
    }

    internal fun ModeInfo?.describe(): String =
        if (this == null) "-" else "#$id ${width}x$height@${refreshRate}Hz alt=$alternativeRates"

    // AppLogger.w menulis berkas SINKRON di thread pemanggil (Batch 679) -> jangan dari thread utama.
    internal fun logAsync(message: String) {
        thread(name = "HighRefreshLog", isDaemon = true) { AppLogger.w(TAG, message) }
    }
}
