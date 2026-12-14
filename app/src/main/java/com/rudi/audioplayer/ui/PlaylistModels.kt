package com.rudi.audioplayer.ui

import kotlin.random.Random

/**
 * Batch 774 — logika murni header detail playlist (tanpa Compose/Android) supaya bisa dites di JVM.
 * Sumber struktur: panduan `DiscoverWeeklyScreen.kt` (banner judul besar, deskripsi + lencana, baris kontrol, chip aksi),
 * diadaptasi ke SONIX offline: tanpa warna/ikon Spotify, tanpa unduh/video/duplikasi, semua warna dari `colorScheme`.
 */

/** Angka tata letak header (dp/sp) dari panduan; tinggi banner dikecilkan karena detail playlist hidup DI DALAM tab Library, bukan layar penuh. */
internal object PlaylistHeroLayout {
    const val EDGE_DP = 20f
    const val HERO_HEIGHT_DP = 160f
    const val HERO_PADDING_V_DP = 12f
    const val TITLE_SP = 38f
    const val TITLE_LINE_SP = 40f
    const val TITLE_TRACKING_SP = -1f
    const val TITLE_MAX_LINES = 2
    const val HERO_TOP_ALPHA = 0.40f
    const val HERO_MID_ALPHA = 0.16f
    const val DESC_SP = 13f
    const val DESC_LINE_SP = 18f
    const val INFO_PADDING_V_DP = 6f
    const val INFO_GAP_DP = 10f
    const val BADGE_SIZE_DP = 20f
    const val BADGE_ICON_DP = 13f
    const val BADGE_GAP_DP = 8f
    const val CONTROL_PADDING_V_DP = 10f
    const val THUMB_WIDTH_DP = 32f
    const val THUMB_HEIGHT_DP = 44f
    const val THUMB_RADIUS_DP = 6f
    const val THUMB_BORDER_DP = 1.5f
    const val THUMB_BORDER_ALPHA = 0.75f
    const val CONTROL_GAP_DP = 16f
    const val SHUFFLE_ICON_DP = 26f
    const val PLAY_BUTTON_DP = 52f
    const val PLAY_ICON_DP = 28f
    const val CHIP_GAP_DP = 8f
    const val CHIP_PADDING_H_DP = 14f
    const val CHIP_PADDING_V_DP = 8f
    const val CHIP_ICON_DP = 16f
    const val CHIP_ICON_GAP_DP = 6f
    const val CHIP_TEXT_SP = 13f
    const val CHIP_LINE_SP = 18f
    const val CHIP_FILL_ALPHA = 0.08f
    const val CHIP_ROW_PADDING_V_DP = 6f
    const val MIN_TOUCH_DP = 48f
    const val LIST_BOTTOM_DP = 24f
}

/** Lencana pada baris deskripsi (padanan "Dibuat untukmu"). */
internal const val PLAYLIST_BADGE_MANUAL = "Dibuat olehmu"
internal const val PLAYLIST_BADGE_SMART = "Otomatis dari aturan"

/** Aksi chip header; [clickLabel] = label aksi pembaca layar ("ketuk dua kali untuk <label>"), [destructive] = warna error. */
internal enum class PlaylistAction(val label: String, val clickLabel: String, val destructive: Boolean) {
    RENAME("Ganti Nama", "Ganti nama playlist", false),
    ADD("Tambah Lagu", "Tambah lagu ke playlist", false),
    EDIT_RULES("Ubah Aturan", "Ubah aturan", false),
    DELETE("Hapus", "Hapus playlist", true)
}

/** Playlist manual: ganti nama, tambah lagu (menggantikan FAB +), hapus (dengan dialog konfirmasi). */
internal val MANUAL_PLAYLIST_ACTIONS: List<PlaylistAction> =
    listOf(PlaylistAction.RENAME, PlaylistAction.ADD, PlaylistAction.DELETE)

/** Playlist otomatis: ubah aturan dan hapus (tanpa tambah/ganti nama — isinya dihitung dari aturan). */
internal val SMART_PLAYLIST_ACTIONS: List<PlaylistAction> =
    listOf(PlaylistAction.EDIT_RULES, PlaylistAction.DELETE)

/** Jumlah durasi lagu; durasi negatif/tak dikenal dihitung 0. */
internal fun playlistTotalDurationMs(durationsMs: List<Long>): Long =
    durationsMs.fold(0L) { acc, d -> acc + d.coerceAtLeast(0L) }

/** 45_000 -> "45 dtk"; 600_000 -> "10 mnt"; 3_600_000 -> "1 jam"; 4_500_000 -> "1 jam 15 mnt" (dibulatkan ke bawah). */
internal fun playlistDurationLabel(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    if (totalSeconds < 60L) return "$totalSeconds dtk"
    val totalMinutes = totalSeconds / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours == 0L -> "$minutes mnt"
        minutes == 0L -> "$hours jam"
        else -> "$hours jam $minutes mnt"
    }
}

private fun songCountLabel(songCount: Int): String = "${songCount.coerceAtLeast(0)} lagu"

/** "12 lagu · 48 mnt"; tanpa durasi (kosong/0) hanya jumlah lagu. */
internal fun playlistSummary(songCount: Int, totalDurationMs: Long): String =
    if (songCount <= 0 || totalDurationMs <= 0L) songCountLabel(songCount)
    else "${songCountLabel(songCount)} · ${playlistDurationLabel(totalDurationMs)}"

/** Versi pembaca layar ("12 lagu, 48 menit"): titik tengah tak dibacakan, singkatan dieja penuh lewat [a11yDuration]. */
internal fun playlistSummaryA11y(songCount: Int, totalDurationMs: Long): String =
    if (songCount <= 0 || totalDurationMs <= 0L) songCountLabel(songCount)
    else "${songCountLabel(songCount)}, ${a11yDuration(totalDurationMs)}"

private const val SMART_PLAYLIST_NOTE = "Mengikuti aturan, otomatis berubah kalau ada lagu baru yang cocok."

/** Deskripsi playlist otomatis: ringkasan + catatan perilaku (kalimat lama "mengikuti aturan..." dipertahankan maknanya). */
internal fun smartPlaylistDescription(songCount: Int, totalDurationMs: Long): String =
    "${playlistSummary(songCount, totalDurationMs)}. $SMART_PLAYLIST_NOTE"

internal fun smartPlaylistDescriptionA11y(songCount: Int, totalDurationMs: Long): String =
    "${playlistSummaryA11y(songCount, totalDurationMs)}. $SMART_PLAYLIST_NOTE"

/**
 * Antrean untuk tombol Putar/Acak: null bila [songs] kosong (tombol tak ditampilkan); [shuffle] mengacak salinan
 * (daftar asli — urutan playlist — tak berubah). Dimulai dari indeks 0 oleh pemanggil.
 */
internal fun <T> playlistPlayQueue(songs: List<T>, shuffle: Boolean, random: Random = Random.Default): List<T>? = when {
    songs.isEmpty() -> null
    shuffle -> songs.shuffled(random)
    else -> songs
}
