package com.rudi.audioplayer.util

import androidx.compose.runtime.mutableIntStateOf
import java.util.concurrent.atomic.AtomicLong

/**
 * Batch 740 — anggaran DEKORASI adaptif (lapis pengaman runtime). Log v739 (Infinix X6855, GPU Mali): SETIAP rentetan gulir `terikat=GPU`
 * dengan `gpu p90` 18-31 ms padahal `ui` hanya 3,6-6 ms -> jank murni beban GPU per frame (frame 37-42 ms ~ 25-44 fps) dan rate layar
 * mana pun (bahkan 60 Hz = 16,7 ms) gagal. Akar terbukti: ornamen yang digambar ulang tiap frame (latar kosmos Space = ~12 juta piksel
 * gradien radial/frame + animasi kontinu ~44 fps = seluruh jendela digambar ulang; blur RenderEffect layar penuh di Now Playing).
 * Perbaikan struktural ada di `SpaceCosmos.kt`/`NowPlayingScreen.kt`/`AlbumArtHero.kt`; objek ini = jaring pengaman bila ornamen lain
 * (sekarang/nanti) kembali membuat frame terikat GPU: [Governor] menurunkan level dekorasi satu langkah sekali bila rentetan frame
 * terbukti berat, dan memulihkannya lambat saat tenang. Konsumen membaca [level] (state Compose) dan menggambar versi lebih murah.
 *
 * Level: [FULL] semua ornamen, [LITE] ornamen bergerak berhenti (latar tetap tampil statis), [MINIMAL] hanya permukaan fungsional
 * (tanpa halo bintang, meteor, pendar hero, gambar latar Now Playing). Logika [Governor] murni (JVM, diuji) dan hanya disentuh satu
 * thread (thread monitor [FrameMonitor]); penulisan [level] dilakukan di thread utama oleh pemanggil.
 */
object DecorBudget {
    const val FULL = 0
    const val LITE = 1
    const val MINIMAL = 2

    /** GPU p90 per frame (ms) yang dianggap berat untuk satu rentetan; di atas anggaran 60 Hz (16,7 ms) = pasti terasa. */
    const val GPU_HEAVY_MS = 12f

    /** GPU p90 per frame (ms) yang dianggap tenang. */
    const val GPU_CALM_MS = 8f

    /** Fraksi frame telat di 60 Hz: berat bila >= [MISS_HEAVY], tenang bila <= [MISS_CALM]. */
    const val MISS_HEAVY = 0.25f
    const val MISS_CALM = 0.05f

    /** Rentetan lebih pendek dari ini tak dianggap bukti (gesekan sesaat, transisi tunggal). */
    const val MIN_FRAMES = 36

    private const val DOWN_BURSTS = 2
    private const val UP_BURSTS = 8
    private const val UP_COOLDOWN_MS = 120_000L

    /**
     * Batch 803 — log 18/12 (X6850, v801): menurunkan level (penuh -> ringan -> minimal) TIDAK menurunkan gpu p90 (penuh 10,1-14,5 ms,
     * ringan 12,3-12,8 ms, minimal 12,7-13,8 ms; `ui` 1-4 ms) -> beban bukan dari ornamen, dekorasi hilang percuma. Governor kini
     * memverifikasi tiap penurunan ([VERIFY_BURSTS] rentetan GPU-terikat sesudahnya, gpu p90 harus turun >= 1 - [IMPROVE_RATIO]); bila
     * tidak, level dikembalikan dan penurunan diblokir [INEFFECTIVE_BLOCK_MS]. Blokir disimpan di objek (tahan hidup lintas Governor:
     * `FrameMonitor.start` membuat Governor baru tiap onResume).
     */
    const val VERIFY_BURSTS = 2
    const val IMPROVE_RATIO = 0.85f
    const val INEFFECTIVE_BLOCK_MS = 1_800_000L

    // Batch 805 — CI run #231 (SpotBugs ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD, 2 temuan baru dari Batch 803): `object` menaruh `var` sebagai
    // field statis yang ditulis dari metode instance -> AtomicLong (visibilitas lintas thread tetap terjaga; pola sama RecentsGuard).
    private val dropBlockedUntilMs = AtomicLong(0L)

    /** Dipanggil Governor saat penurunan terbukti tak berguna; blokir sampai [untilMs] (jam elapsedRealtime). */
    fun blockDropsUntil(untilMs: Long) {
        dropBlockedUntilMs.set(untilMs)
    }

    fun dropsBlocked(nowMs: Long): Boolean = nowMs < dropBlockedUntilMs.get()

    /** Untuk tes JVM: hapus blokir. */
    fun resetBlock() {
        dropBlockedUntilMs.set(0L)
    }

    private val state = mutableIntStateOf(FULL)

    /** Level aktif; dibaca dari komposisi/gambar = pengamat otomatis dirender ulang saat berubah. */
    val level: Int get() = state.intValue

    /** Dipanggil di thread utama oleh [FrameMonitor]. */
    fun apply(newLevel: Int) {
        state.intValue = newLevel.coerceIn(FULL, MINIMAL)
    }

    fun label(level: Int): String = when (level) {
        FULL -> "penuh"
        LITE -> "ringan"
        else -> "minimal"
    }

    /**
     * Pengambil keputusan berstatus: turun setelah [DOWN_BURSTS] rentetan berat berturut-turut, naik setelah [UP_BURSTS] tenang + jeda.
     * Batch 803: setelah turun, [VERIFY_BURSTS] rentetan GPU-terikat berikutnya diperiksa; gpu p90 yang tak turun = penurunan dibatalkan.
     */
    class Governor(initial: Int = FULL) {
        private var heavyStreak = 0
        private var heavyGpuSum = 0f
        private var calmStreak = 0
        private var lastChangeMs = 0L

        // Verifikasi penurunan terakhir: level asal (-1 = tak ada verifikasi), gpu p90 rata-rata sebelum turun, dan sampel sesudahnya.
        private var verifyFrom = -1
        private var verifyBaseGpu = 0f
        private var verifyCount = 0
        private var verifySum = 0f

        var level: Int = initial.coerceIn(FULL, MINIMAL)
            private set

        /** Alasan perubahan level terakhir (untuk log): `true` = pengembalian karena penurunan tak menurunkan gpu p90. */
        var lastChangeWasRevert: Boolean = false
            private set

        /**
         * Beri satu rentetan frame selesai. [gpuBound] = tahap penghambat terbesar adalah GPU; [gpuP90Ms] p90 durasi GPU;
         * [miss60] fraksi frame total > 16,7 ms; [quiet] = masih masa tenang cold start/resume (tak dianggap bukti).
         * Kembalikan level baru bila berubah, selain itu `null`.
         */
        fun onBurst(frames: Int, gpuBound: Boolean, gpuP90Ms: Float, miss60: Float, quiet: Boolean, nowMs: Long): Int? {
            if (quiet || frames < MIN_FRAMES) return null
            if (verifyFrom >= 0 && gpuBound) return verify(gpuP90Ms, nowMs)
            val heavy = gpuBound && gpuP90Ms >= GPU_HEAVY_MS && miss60 >= MISS_HEAVY
            val calm = gpuP90Ms <= GPU_CALM_MS && miss60 <= MISS_CALM
            return when {
                heavy -> {
                    if (dropsBlocked(nowMs)) return null
                    heavyStreak++
                    heavyGpuSum += gpuP90Ms
                    calmStreak = 0
                    if (heavyStreak >= DOWN_BURSTS && level < MINIMAL) {
                        val base = heavyGpuSum / heavyStreak
                        val from = level
                        change(level + 1, nowMs, revert = false).also {
                            verifyFrom = from
                            verifyBaseGpu = base
                            verifyCount = 0
                            verifySum = 0f
                        }
                    } else {
                        null
                    }
                }
                calm -> {
                    calmStreak++
                    heavyStreak = 0
                    heavyGpuSum = 0f
                    if (calmStreak >= UP_BURSTS && level > FULL && nowMs - lastChangeMs >= UP_COOLDOWN_MS) {
                        verifyFrom = -1
                        change(level - 1, nowMs, revert = false)
                    } else {
                        null
                    }
                }
                else -> {
                    heavyStreak = 0
                    heavyGpuSum = 0f
                    calmStreak = 0
                    null
                }
            }
        }

        /** Kumpulkan gpu p90 sesudah penurunan; setelah [VERIFY_BURSTS] sampel, bandingkan dengan sebelum turun. */
        private fun verify(gpuP90Ms: Float, nowMs: Long): Int? {
            verifyCount++
            verifySum += gpuP90Ms
            if (verifyCount < VERIFY_BURSTS) return null
            val after = verifySum / verifyCount
            val from = verifyFrom
            verifyFrom = -1
            if (after <= verifyBaseGpu * IMPROVE_RATIO) return null // efektif: level rendah dipertahankan
            blockDropsUntil(nowMs + INEFFECTIVE_BLOCK_MS)
            return change(from, nowMs, revert = true)
        }

        private fun change(to: Int, nowMs: Long, revert: Boolean): Int {
            level = to
            lastChangeWasRevert = revert
            heavyStreak = 0
            heavyGpuSum = 0f
            calmStreak = 0
            lastChangeMs = nowMs
            return to
        }
    }
}
