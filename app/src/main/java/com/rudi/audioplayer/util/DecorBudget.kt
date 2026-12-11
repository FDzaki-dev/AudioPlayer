package com.rudi.audioplayer.util

import androidx.compose.runtime.mutableIntStateOf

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

    /** Pengambil keputusan berstatus: turun setelah [DOWN_BURSTS] rentetan berat berturut-turut, naik setelah [UP_BURSTS] tenang + jeda. */
    class Governor(initial: Int = FULL) {
        private var heavyStreak = 0
        private var calmStreak = 0
        private var lastChangeMs = 0L

        var level: Int = initial.coerceIn(FULL, MINIMAL)
            private set

        /**
         * Beri satu rentetan frame selesai. [gpuBound] = tahap penghambat terbesar adalah GPU; [gpuP90Ms] p90 durasi GPU;
         * [miss60] fraksi frame total > 16,7 ms; [quiet] = masih masa tenang cold start/resume (tak dianggap bukti).
         * Kembalikan level baru bila berubah, selain itu `null`.
         */
        fun onBurst(frames: Int, gpuBound: Boolean, gpuP90Ms: Float, miss60: Float, quiet: Boolean, nowMs: Long): Int? {
            if (quiet || frames < MIN_FRAMES) return null
            val heavy = gpuBound && gpuP90Ms >= GPU_HEAVY_MS && miss60 >= MISS_HEAVY
            val calm = gpuP90Ms <= GPU_CALM_MS && miss60 <= MISS_CALM
            return when {
                heavy -> {
                    heavyStreak++
                    calmStreak = 0
                    if (heavyStreak >= DOWN_BURSTS && level < MINIMAL) change(level + 1, nowMs) else null
                }
                calm -> {
                    calmStreak++
                    heavyStreak = 0
                    if (calmStreak >= UP_BURSTS && level > FULL && nowMs - lastChangeMs >= UP_COOLDOWN_MS) {
                        change(level - 1, nowMs)
                    } else {
                        null
                    }
                }
                else -> {
                    heavyStreak = 0
                    calmStreak = 0
                    null
                }
            }
        }

        private fun change(to: Int, nowMs: Long): Int {
            level = to
            heavyStreak = 0
            calmStreak = 0
            lastChangeMs = nowMs
            return to
        }
    }
}
