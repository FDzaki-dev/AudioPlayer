package com.rudi.audioplayer.ui

import kotlin.math.abs
import kotlin.math.roundToInt

// Batch 744 — model murni (tanpa Android/Compose) untuk sheet "Pengaturan Putar" dan "Sleep Timer" (PlaybackSheets.kt,
// NowPlayingDialogs.kt). Dipisah supaya pilihan preset, format label, dan tata letak grid bisa diuji di JVM murni.

/** Preset kecepatan putar (nilai yang dikirim ke `onSelect` tetap `Float` apa adanya, kontrak ViewModel tak berubah). */
internal val SPEED_PRESETS: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/** 6 preset = 2 baris x 3 kolom: chip lebar sama, target sentuh >= 48dp, tanpa label terpotong di layar sempit. */
internal const val SPEED_COLUMNS = 3

/** Preset Sleep Timer (menit); nilai yang dikirim ke `onSelect` tetap menit apa adanya. */
internal val SLEEP_TIMER_PRESETS_MIN: List<Int> = listOf(10, 15, 30, 45, 60)

internal const val SLEEP_COLUMNS = 3

private const val SPEED_EPSILON = 0.001f

/** Dua kecepatan dianggap sama bila selisihnya < 0,001 (pemutar bisa melaporkan 1.0000001 untuk "1x"). */
internal fun isSameSpeed(a: Float, b: Float): Boolean = abs(a - b) < SPEED_EPSILON

/** 1f -> "1x", 1.25f -> "1.25x", 0.5f -> "0.5x" (maks. 2 desimal, tanpa nol di belakang, tidak bergantung locale). */
internal fun formatSpeed(speed: Float): String {
    val hundredths = (speed * 100f).roundToInt()
    val whole = hundredths / 100
    val fraction = hundredths % 100
    if (fraction == 0) return "${whole}x"
    val digits = fraction.toString().padStart(2, '0').trimEnd('0')
    return "$whole.${digits}x"
}

/** Keterangan di bawah angka besar kecepatan. */
internal fun speedCaption(speed: Float): String = when {
    isSameSpeed(speed, 1f) -> "Kecepatan normal"
    speed < 1f -> "Lebih lambat dari normal"
    else -> "Lebih cepat dari normal"
}

/** 10 -> "10 menit", 60 -> "1 jam", 90 -> "90 menit". */
internal fun sleepPresetLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} jam" else "$minutes menit"

/** Satu keterangan aktif di bawah pilihan Gapless/Fade Halus (menggantikan dua subtitle panjang yang tampil bersamaan). */
internal fun transitionHint(crossfadeEnabled: Boolean): String =
    if (crossfadeEnabled) {
        "Lagu berikutnya mulai main sebelum lagu ini habis, saling menumpuk lalu bertukar halus."
    } else {
        "Sambung langsung tanpa jeda atau perubahan volume, persis seperti file aslinya."
    }

/** Bagi [items] jadi baris berisi paling banyak [columns] item (minimal 1 kolom). */
internal fun <T> gridRows(items: List<T>, columns: Int): List<List<T>> = items.chunked(columns.coerceAtLeast(1))

/** Jumlah sel kosong yang harus ditambah agar baris terakhir yang tak penuh tetap selebar kolom lain. */
internal fun gridFill(rowSize: Int, columns: Int): Int = (columns - rowSize).coerceAtLeast(0)
