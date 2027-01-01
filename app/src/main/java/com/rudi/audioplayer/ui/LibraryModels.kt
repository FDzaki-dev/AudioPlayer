package com.rudi.audioplayer.ui

import kotlin.math.abs

/**
 * Batch 756 — metrik tata letak tab Library (dp, murni agar bisa dites) + teks petunjuk. Sumber tunggal angka yang
 * dipakai `SongRow`, grup Artis/Folder, dan `LibraryFilterChips`.
 *
 * Batch 775 — keluhan "terlalu berdesakan, bertumpuk ke bawah, tak terasa premium". Akar (dihitung dari kode v774, HP 360dp):
 * (1) kolom teks baris lagu hanya ±148dp karena dua tombol 48dp (favorit + opsi) + spasi + padding mengunci ±96dp+; (2) jarak
 * antar-baris 8dp; (3) kepala daftar menumpuk 4 lapis (judul + chip + baris "Urutkan" + banner) ±180dp sebelum lagu pertama;
 * (4) sampul 20dp radius = hampir lingkaran, grup Artis/Folder = teks polos tanpa penanda. Sesudah: sampul 56dp/radius 12dp,
 * jarak antar-baris 10dp (tinggi 82dp), kolom teks >= 150dp di 360dp (tombol tetap 48dp = target sentuh tak dikurangi).
 */
internal object LibraryRowMetrics {
    const val ROW_MARGIN_H_DP = 12
    const val ROW_MARGIN_V_DP = 12
    const val ROW_PADDING_H_DP = 10

    /** Padding ujung kanan baris — tombol opsi sudah membawa 12dp ruang ikonnya sendiri, jadi ujung cukup tipis. */
    const val ROW_PADDING_END_DP = 4
    const val ROW_PADDING_V_DP = 8
    const val ART_SIZE_DP = 56

    /** Jari-jari sampul lagu/avatar (dulu `Radius.xxl` 20dp -> sampul 52dp hampir lingkaran). */
    const val ART_RADIUS_DP = 12

    /** Jarak sampul -> kolom teks. */
    const val ART_TEXT_GAP_DP = 14

    /** Jarak judul -> baris artis. */
    const val TEXT_LINE_GAP_DP = 2

    /** Jarak kolom teks -> tombol di kanan. */
    const val TRAILING_GAP_DP = 4

    /** Target sentuh minimum tombol ikon (Material) — TIDAK dikurangi demi lebar teks. */
    const val ACTION_BUTTON_DP = 48

    /**
     * Batch 777 — tombol di ujung kanan baris lagu: SATU (opsi ⋮). Favorit pindah ke menu ⋮ + penanda hati kecil di baris artis
     * (v775 masih dua tombol 48dp -> kolom teks hanya 152dp, hampir tak beda dari v774 = keluhan "apa bedanya sebelum dirombak").
     */
    const val TRAILING_BUTTONS = 1

    /** Padding vertikal dalam chip tab (dulu 8) — tinggi chip ±38dp. */
    const val CHIP_PADDING_V_DP = 10

    /** Tinggi satu baris lagu = sampul + 2 x padding dalam + 2 x margin luar. */
    fun rowHeightDp(): Int = ART_SIZE_DP + 2 * ROW_PADDING_V_DP + 2 * ROW_MARGIN_V_DP

    /** Jarak antar-baris = 2 x margin luar. */
    fun rowGapDp(): Int = 2 * ROW_MARGIN_V_DP

    /** Lebar kolom teks (judul/artis) baris lagu untuk lebar layar [screenWidthDp] — [TRAILING_BUTTONS] tombol 48dp di kanan. */
    fun textWidthDp(screenWidthDp: Int): Int =
        screenWidthDp - 2 * ROW_MARGIN_H_DP - ROW_PADDING_H_DP - ROW_PADDING_END_DP - ART_SIZE_DP - ART_TEXT_GAP_DP -
            TRAILING_GAP_DP - TRAILING_BUTTONS * ACTION_BUTTON_DP
}

/**
 * Batch 775 — ritme kepala tab Library (dp/sp, murni). Kepala = judul besar + ringkasan (menggantikan label "LIBRARY" + judul kecil);
 * "Urutkan" pindah dari baris sendiri (±48dp) menjadi ikon di kepala; "Kelola folder"/"Pindai ulang" masuk menu opsi (aksi jarang).
 */
internal object LibraryLayout {
    const val EDGE_DP = 20
    const val HEADER_TOP_DP = 24
    const val HEADER_TOP_COMPACT_DP = 4
    const val HEADER_BOTTOM_DP = 4
    const val TITLE_SP = 30
    const val TITLE_LINE_SP = 36
    const val TITLE_TRACKING_SP = -0.5f
    const val SUMMARY_SP = 13
    const val SUMMARY_LINE_SP = 18
    const val TITLE_SUMMARY_GAP_DP = 2
    const val CHIP_GAP_DP = 10
    const val CHIP_ROW_V_DP = 8
    const val CHIP_ROW_V_COMPACT_DP = 2
    const val LIST_TOP_DP = 4

    /** Batch 777 — baris "Putar Semua" + "Acak" di atas daftar Lagu (item pertama, ikut tergulir). */
    const val PLAY_ROW_V_DP = 8
    const val PLAY_GAP_DP = 12
    const val PLAY_BUTTON_DP = 48
    const val PLAY_ICON_DP = 20

    /** Batch 777 — huruf pemisah A–Z saat daftar Lagu diurut Judul/Artis/Album. */
    const val SECTION_TOP_DP = 14
    const val SECTION_BOTTOM_DP = 2

    /** Batch 777 — hati kecil penanda favorit di baris artis. */
    const val FAVORITE_MARK_DP = 13
    const val LIST_BOTTOM_DP = 16
    const val ALBUM_GRID_TOP_DP = 8
    const val ALBUM_GAP_H_DP = 32
    const val ALBUM_GAP_V_DP = 40
    const val ALBUM_ART_RADIUS_DP = 16
    const val ALBUM_ART_TEXT_GAP_DP = 10
    const val ALBUM_TEXT_GAP_DP = 2
    const val GROUP_ICON_DP = 26
    const val GROUP_CHEVRON_DP = 22
}

/** Banner petunjuk tab Library — satu kalimat pendek (dulu 3 baris) agar tak menahan tinggi daftar. */
internal const val LIBRARY_HINT_TEXT = "Folder, Favorit, dan Playlist ada di tab \"Lainnya\"."

/** Kunci grup album tanpa tag album — SAMA dengan yang dipakai grid Album (satu sumber agar angka ringkasan = isi tab). */
internal const val LIBRARY_UNKNOWN_ALBUM = "Album Tidak Diketahui"

/** Nama tampilan grup Artis/Folder yang kuncinya kosong (dulu baris tanpa judul). */
internal const val LIBRARY_UNKNOWN_GROUP = "Tidak Diketahui"

/** Ringkasan isi pustaka: jumlah lagu, album, artis (dihitung dengan kunci yang sama seperti tab Album/Artis). */
internal data class LibrarySummary(val songs: Int, val albums: Int, val artists: Int)

/** Hitung [LibrarySummary] dari [items] lewat pemilih kunci album/artis (generik supaya bisa dites tanpa `Song`/`Uri`). */
internal fun <T> librarySummaryOf(items: List<T>, albumOf: (T) -> String, artistOf: (T) -> String): LibrarySummary {
    val albums = HashSet<String>()
    val artists = HashSet<String>()
    for (item in items) {
        albums.add(albumOf(item))
        artists.add(artistOf(item))
    }
    return LibrarySummary(items.size, albums.size, artists.size)
}

/** 1248 -> "1.248" (pemisah ribuan titik, gaya Indonesia); tanpa `NumberFormat` agar hasil sama di semua perangkat/JVM. */
internal fun groupThousands(n: Int): String {
    val raw = abs(n.toLong()).toString()
    val out = StringBuilder()
    raw.forEachIndexed { i, c ->
        if (i > 0 && (raw.length - i) % 3 == 0) out.append('.')
        out.append(c)
    }
    return (if (n < 0) "-" else "") + out
}

/** "1.248 lagu · 86 album · 54 artis"; pustaka kosong -> "" (kepala menahan satu baris kosong agar tinggi tak melompat). */
internal fun formatLibrarySummary(summary: LibrarySummary): String {
    if (summary.songs <= 0) return ""
    return buildList {
        add("${groupThousands(summary.songs)} lagu")
        if (summary.albums > 0) add("${groupThousands(summary.albums)} album")
        if (summary.artists > 0) add("${groupThousands(summary.artists)} artis")
    }.joinToString(" · ")
}

/** Huruf avatar grup: huruf/angka pertama (kapital); tak ada -> "#". */
internal fun groupInitial(name: String): String {
    val first = name.trim().firstOrNull { it.isLetterOrDigit() } ?: return "#"
    return first.uppercaseChar().toString()
}

/** Judul baris grup: kunci kosong -> [LIBRARY_UNKNOWN_GROUP]. */
internal fun groupDisplayName(key: String): String = key.ifBlank { LIBRARY_UNKNOWN_GROUP }

/** Baris kedua kartu album: "Artis · N lagu"; beberapa artis -> "Berbagai Artis"; tanpa nama artis -> hanya jumlah lagu. */
internal fun albumSubtitle(artists: Collection<String>, songCount: Int): String {
    val distinct = artists.filter { it.isNotBlank() }.distinct()
    val who = when {
        distinct.size == 1 -> distinct[0]
        distinct.size > 1 -> "Berbagai Artis"
        else -> ""
    }
    val count = "$songCount lagu"
    return if (who.isEmpty()) count else "$who · $count"
}

/** Huruf pemisah bagian: karakter pertama (setelah trim) bila huruf -> kapital; selain itu (angka/simbol/kosong) -> "#". */
internal fun sectionLetter(text: String): String {
    val first = text.trim().firstOrNull() ?: return "#"
    return if (first.isLetter()) first.uppercaseChar().toString() else "#"
}

/**
 * Label pemisah per indeks: non-null HANYA pada elemen pertama tiap rentetan label sama (null = tak ada pemisah di atas baris itu).
 * Mengikuti urutan [items] apa adanya — bila urutan tak mengelompokkan huruf, pemisah muncul di tiap pergantian (tetap benar).
 */
internal fun <T> sectionStartLabels(items: List<T>, labelOf: (T) -> String): List<String?> {
    var previous: String? = null
    return items.map { item ->
        val label = labelOf(item)
        if (label == previous) {
            null
        } else {
            previous = label
            label
        }
    }
}
