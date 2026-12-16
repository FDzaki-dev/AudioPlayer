package com.rudi.audioplayer.util

import androidx.compose.runtime.mutableStateOf

/**
 * Batch 784 — GERBANG animasi dekoratif (ambient). Kebijakan user: "Izinkan penerapan animasi hanya di layar Now Playing saat lagu
 * diputar". Animasi dekoratif yang berjalan terus (kedip bintang + meteor tema Space, aliran warna tema Aurora, pita pindai + jejak osiloskop tema Phosphor CRT) hanya boleh hidup
 * bila (1) layar Now Playing tampil (layar penuh atau panel tablet) DAN (2) lagu sedang diputar. Anggaran dekorasi
 * [DecorBudget] TIDAK membekukan animasi (Batch 786), hanya memperjarang frame lewat [frameGapMs]. Di luar gerbang latar tampil STATIS (beku di bingkai terakhir) = 0 frame animasi di Beranda,
 * Library, Pengaturan, sheet, dan saat jeda.
 *
 * Satu-satunya penulis: `AppNavHost` (MainActivity.kt, thread utama) lewat [update]; ia memanggil [reset] saat keluar dari komposisi
 * (kunci layar, izin dicabut) supaya gerbang tak tertinggal terbuka. Pembaca: `SpaceCosmosBackdrop`, `auroraGlow`, dan `PhosphorCrtMotion` lewat [animating].
 * Animasi fungsional (shimmer pemuat, transisi navigasi, umpan sentuh) TIDAK lewat gerbang ini.
 */
object AmbientMotion {
    private val gate = mutableStateOf(false)

    /** Gerbang terbuka? (state Compose: dibaca dari komposisi/gambar/`snapshotFlow` = pengamat otomatis diberi tahu). */
    val active: Boolean get() = gate.value

    /**
     * Animasi ambient boleh berjalan SEKARANG (= gerbang terbuka). Batch 786 — dulu juga mensyaratkan [DecorBudget.FULL]: frame animasi
     * sendiri dinilai berat oleh [FrameMonitor], level turun, animasi beku permanen setelah bergerak sebentar.
     */
    val animating: Boolean get() = gate.value

    /** Dipanggil `AppNavHost` setiap rekomposisi (nilai sama = tanpa notifikasi). */
    fun update(onNowPlaying: Boolean, playing: Boolean) {
        gate.value = gateOpen(onNowPlaying, playing)
    }

    /** Tutup gerbang (semua animasi ambient berhenti). */
    fun reset() {
        gate.value = false
    }

    /** Murni: gerbang terbuka hanya saat Now Playing tampil DAN lagu diputar. */
    fun gateOpen(onNowPlaying: Boolean, playing: Boolean): Boolean = onNowPlaying && playing

    /** Murni: jeda antar-frame menurut [decorLevel] (penuh 1x, ringan 1,5x, minimal 2x) — lebih hemat GPU tanpa pernah berhenti. */
    fun frameGapMs(baseMs: Long, decorLevel: Int): Long = when (decorLevel) {
        DecorBudget.FULL -> baseMs
        DecorBudget.LITE -> baseMs * 3 / 2
        else -> baseMs * 2
    }
}
