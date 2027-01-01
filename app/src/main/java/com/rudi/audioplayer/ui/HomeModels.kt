package com.rudi.audioplayer.ui

import com.rudi.audioplayer.data.Song

/**
 * Batch 755 — logika murni tab Beranda (tanpa Compose/Android) supaya bisa dites di JVM.
 */

/** Sapaan menurut jam lokal (0-23). Batas sama persis dengan versi sebelumnya yang inline di HomeScreen. */
internal fun greetingFor(hourOfDay: Int): String = when (hourOfDay) {
    in 4..10 -> "Selamat Pagi"
    in 11..14 -> "Selamat Siang"
    in 15..18 -> "Selamat Sore"
    else -> "Selamat Malam"
}

/**
 * Kartu "Lanjutkan Mendengarkan" hanya berguna bila lagu yang disimpan BUKAN lagu yang sudah termuat di pemutar:
 * saat lagu itu sudah ada di mini player, kartu yang sama persis di atasnya menggandakan aksi (dua tombol putar,
 * dua judul sama) dan mendorong seksi pertama turun satu layar. Tanpa lagu tersimpan -> tak ada kartu.
 */
internal fun shouldShowResumeCard(resumeSongId: Long?, currentSongId: Long?): Boolean =
    resumeSongId != null && resumeSongId != currentSongId

/**
 * Batch 772 — ritme tata letak Beranda yang LEGA (pola Spotify): jarak antar-seksi lebih longgar dan kartu lebih besar. Nilai dalam dp
 * (Float) supaya bisa dites di JVM; `HomeScreen` mengubahnya ke `Dp`. Ukuran kartu mengikuti lebar layar: [VISIBLE_CARDS] kartu terlihat
 * (2 penuh + sebagian kartu ketiga mengintip sebagai petunjuk bisa digulir), dijepit [CARD_MIN_DP]..[CARD_MAX_DP].
 */
internal object HomeLayout {
    /** Batch 820 — Hero Stage kartu Lanjutkan: porsi lebar sampul (sisanya judul + tombol putar) dan jarak dalamnya. */
    const val HERO_ART_FRACTION = 0.58f
    const val HERO_PADDING_DP = 12
    /** Batch 821 — bento: porsi ubin Acak; rak editorial 4:5 untuk "Paling Sering". */
    const val BENTO_SHUFFLE_FRACTION = 0.38f
    const val EDITORIAL_WIDTH_DP = 148
    const val EDITORIAL_HEIGHT_DP = 184

    /** Batch 823 — daftar berindeks "Baru Ditambahkan": jumlah baris di Beranda utuh (filternya menampilkan semua). */
    const val STREAM_PREVIEW_ROWS = 5

    const val EDGE_DP = 20f
    const val CARD_GAP_DP = 24f
    const val SECTION_SPACING_DP = 52f
    const val SECTION_HEADER_GAP_DP = 14f
    const val CARD_MIN_DP = 132f
    const val CARD_MAX_DP = 176f
    const val VISIBLE_CARDS = 2.3f

    // Batch 773 — konfigurasi Beranda dari panduan `SpotifyHomeScreen.kt` (angka panduan dipakai apa adanya; tepi 20dp dan ritme
    // seksi Batch 772 TETAP agar sejajar tab lain): jari-jari sampul kartu 8dp, pil filter (jarak 8, isi 16x8, target sentuh >= 48dp),
    // grid pintasan 2 kolom (ubin 56dp, celah 8dp, sudut 6dp, maks 6 ubin).
    const val ART_RADIUS_DP = 8f
    const val PILL_GAP_DP = 20f
    const val PILL_PADDING_H_DP = 16f
    const val PILL_PADDING_V_DP = 8f
    const val MIN_TOUCH_DP = 48f
    const val FILTER_ROW_TOP_DP = 8f
    const val SHORTCUT_COLUMNS = 2
    const val SHORTCUT_MAX = 6
    const val SHORTCUT_HEIGHT_DP = 56f
    const val SHORTCUT_GAP_DP = 20f
    const val SHORTCUT_RADIUS_DP = 6f
    const val SHORTCUT_TEXT_PADDING_DP = 10f
    const val SHORTCUT_GRID_VERTICAL_DP = 8f

    fun cardSizeDp(screenWidthDp: Int): Float =
        ((screenWidthDp - EDGE_DP - 2f * CARD_GAP_DP) / VISIBLE_CARDS).coerceIn(CARD_MIN_DP, CARD_MAX_DP)
}

/**
 * Batch 773 — filter pil Beranda (padanan "All / Music / Podcasts / Audiobooks" di panduan Spotify). SONIX offline tanpa podcast/buku
 * audio, jadi pilnya = seksi otomatis yang memang punya isi. [ALL] = Beranda utuh; pil lain = HANYA seksi itu (sapaan tetap tampil).
 */
internal enum class HomeFilter(val key: String, val label: String) {
    ALL("all", "Semua"),
    FAVORITES("favorites", "Favorit"),
    RECENT("recent", "Baru Diputar"),
    MOST_PLAYED("most_played", "Paling Sering"),
    ADDED("added", "Baru Ditambahkan");

    companion object {
        /** Kunci tersimpan (state instance) -> filter; kunci tak dikenal/null = [ALL]. */
        fun fromKey(key: String?): HomeFilter = entries.firstOrNull { it.key == key } ?: ALL
    }
}

/** Filter yang boleh dipilih: [HomeFilter.ALL] selalu ada (pertama), lainnya hanya bila seksinya punya isi, urutan tetap. */
internal fun availableHomeFilters(
    hasFavorites: Boolean,
    hasRecent: Boolean,
    hasMostPlayed: Boolean,
    hasAdded: Boolean
): List<HomeFilter> = buildList {
    add(HomeFilter.ALL)
    if (hasFavorites) add(HomeFilter.FAVORITES)
    if (hasRecent) add(HomeFilter.RECENT)
    if (hasMostPlayed) add(HomeFilter.MOST_PLAYED)
    if (hasAdded) add(HomeFilter.ADDED)
}

/** Filter terpilih yang seksinya sudah kosong (mis. semua favorit dilepas) jatuh kembali ke [HomeFilter.ALL]. */
internal fun effectiveHomeFilter(selected: HomeFilter, available: List<HomeFilter>): HomeFilter =
    if (selected in available) selected else HomeFilter.ALL

/** Baris pil baru berguna bila ada >= 2 seksi yang bisa disaring (ALL + 1 seksi = pil tanpa efek). */
internal fun shouldShowFilterRow(available: List<HomeFilter>): Boolean = available.size > 2

/** Seksi bertema [section] tampil bila Beranda utuh ([HomeFilter.ALL]) atau filternya tepat seksi itu. */
internal fun showsHomeSection(filter: HomeFilter, section: HomeFilter): Boolean =
    filter == HomeFilter.ALL || filter == section

/** Baris daftar berindeks yang tampil: pratinjau di Beranda utuh, seluruh isi saat filternya dipilih. */
internal fun homeStreamRows(total: Int, filter: HomeFilter): Int =
    if (filter == HomeFilter.ADDED) total else total.coerceAtMost(HomeLayout.STREAM_PREVIEW_ROWS)

/** Indeks baris dua digit ("01"); [position] mulai dari 0. */
internal fun homeStreamIndex(position: Int): String = (position + 1).toString().padStart(2, '0')

/** Bagian ringkasan (pintasan, kartu Lanjutkan, Mix, Kilas Balik, kerangka memuat) hanya di Beranda utuh. */
internal fun showsHomeOverview(filter: HomeFilter): Boolean = filter == HomeFilter.ALL

/**
 * Jumlah ubin pintasan yang ditampilkan dari [candidates] seksi berisi: dibatasi [HomeLayout.SHORTCUT_MAX] dan dibulatkan ke
 * GENAP (grid 2 kolom selalu penuh, tanpa ubin tunggal yang melebar); kurang dari 2 = tanpa grid.
 */
internal fun shortcutTileCount(candidates: Int): Int {
    val capped = candidates.coerceAtMost(HomeLayout.SHORTCUT_MAX)
    return if (capped < HomeLayout.SHORTCUT_COLUMNS) 0 else capped - capped % HomeLayout.SHORTCUT_COLUMNS
}

/**
 * Batch 788 — turunan data Beranda dalam SATU objek yang dihitung di thread latar (bukan di komposisi/Main).
 * [songs] = pustaka setelah filter sembunyi + vault. Dulu tujuh `remember` menghitung ini sinkron di Main tiap masuk tab
 * (4 provider: `associateBy` x4 + `prefs.all` disalin penuh + sort) -> satu bingkai tersendat saat pindah tab.
 */
internal class HomeSections(
    val songs: List<Song>,
    val continueSong: Song?,
    val favoriteSongs: List<Song>,
    val recentlyAdded: List<Song>,
    val recentlyPlayed: List<Song>,
    val mostPlayed: List<Song>,
    val artistMix: Pair<String, List<Song>>?,
    val flashback: Pair<String, List<Song>>?
)

/** Seksi kosong untuk sebelum hasil pertama siap. Fungsi (bukan singleton statis) supaya SpotBugs tak menandai pola singleton. */
internal fun emptyHomeSections(): HomeSections =
    HomeSections(emptyList(), null, emptyList(), emptyList(), emptyList(), emptyList(), null, null)

/** Isi seksi Beranda; aturan tiap seksi IDENTIK dengan versi inline sebelumnya (Favorit, 15 terbaru ditambahkan, tiga provider statistik, Kilas Balik, Lanjutkan). */
internal fun computeHomeSections(
    visibleSongs: List<Song>,
    favoriteIds: Set<Long>,
    resumePreview: (List<Song>) -> Song?,
    recentSongs: (List<Song>) -> List<Song>,
    mostPlayed: (List<Song>) -> List<Song>,
    topArtistMix: (List<Song>) -> Pair<String, List<Song>>?,
    flashback: (List<Song>) -> Pair<String, List<Song>>?
): HomeSections = HomeSections(
    songs = visibleSongs,
    continueSong = if (visibleSongs.isEmpty()) null else resumePreview(visibleSongs),
    favoriteSongs = visibleSongs.filter { favoriteIds.contains(it.id) },
    recentlyAdded = visibleSongs.sortedByDescending { it.dateAdded }.take(15),
    recentlyPlayed = recentSongs(visibleSongs),
    mostPlayed = mostPlayed(visibleSongs),
    artistMix = topArtistMix(visibleSongs),
    flashback = flashback(visibleSongs)
)
