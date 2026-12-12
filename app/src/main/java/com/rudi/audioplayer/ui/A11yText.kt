package com.rudi.audioplayer.ui

import java.util.Locale

/**
 * Batch 745 — teks aksesibilitas berbahasa Indonesia yang MURNI (tanpa Compose/Android) agar bisa dites di JVM.
 * Dipakai bilah posisi Now Playing dan baris lagu Library (WCAG 4.1.2 nama/peran/nilai).
 */

/** 83_000 -> "1 menit 23 detik"; 3_725_000 -> "1 jam 2 menit 5 detik"; bagian nol dilewati; <= 0 -> "0 detik". */
internal fun a11yDuration(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val parts = buildList {
        if (hours > 0L) add("$hours jam")
        if (minutes > 0L) add("$minutes menit")
        if (seconds > 0L || isEmpty()) add("$seconds detik")
    }
    return parts.joinToString(" ")
}

/** Interval pembulatan posisi yang DIBACAKAN (posisi nyata berubah tiap detik; kalimat tak perlu ikut). */
internal const val SEEK_A11Y_STEP_MS = 5_000L

/**
 * Nilai bilah posisi untuk pembaca layar: "1 menit 20 detik dari 3 menit 45 detik" (posisi dibulatkan ke bawah
 * per [stepMs]); mode audiobook menambahkan ", sisa ...". Durasi belum diketahui (<= 0) -> hanya posisi.
 */
internal fun seekPositionDescription(
    positionMs: Long,
    durationMs: Long,
    audiobook: Boolean,
    stepMs: Long = SEEK_A11Y_STEP_MS
): String {
    val duration = durationMs.coerceAtLeast(0L)
    val position = (positionMs.coerceIn(0L, if (duration > 0L) duration else positionMs.coerceAtLeast(0L)) / stepMs) * stepMs
    if (duration <= 0L) return a11yDuration(position)
    val base = "${a11yDuration(position)} dari ${a11yDuration(duration)}"
    return if (audiobook) "$base, sisa ${a11yDuration((duration - position).coerceAtLeast(0L))}" else base
}

/** Status baris lagu: "Sedang diputar" dan/atau (mode pilih) "Dipilih"/"Tidak dipilih"; null bila tak ada status. */
internal fun songRowStateDescription(isPlaying: Boolean, selectionMode: Boolean, isSelected: Boolean): String? {
    val parts = buildList {
        if (isPlaying) add("Sedang diputar")
        if (selectionMode) add(if (isSelected) "Dipilih" else "Tidak dipilih")
    }
    return if (parts.isEmpty()) null else parts.joinToString(", ")
}

/** Label aksi ketuk-dua-kali pada baris lagu (pembaca layar mengucapkan "ketuk dua kali untuk <label>"). */
internal fun songRowClickLabel(selectionMode: Boolean, isSelected: Boolean): String = when {
    selectionMode && isSelected -> "Batalkan pilihan lagu"
    selectionMode -> "Pilih lagu"
    else -> "Putar lagu"
}

/** Nama slider band equalizer untuk pembaca layar: "Pita 60 Hz". [frequencyLabel] sudah terformat (mis. "3,5 kHz"). Batch 747. */
internal fun eqBandName(frequencyLabel: String): String = "Pita $frequencyLabel"

/**
 * Nilai slider band equalizer: "+3,5 desibel" / "-12,0 desibel" / "0 desibel". Tanpa ini pembaca layar mengucapkan nilai mentah
 * slider (milidesibel, mis. "-1200"). [locale] menentukan pemisah desimal. Batch 747.
 */
internal fun eqBandStateDescription(levelMillibel: Int, locale: Locale): String =
    if (levelMillibel == 0) "0 desibel" else String.format(locale, "%+.1f desibel", levelMillibel / 100f)
