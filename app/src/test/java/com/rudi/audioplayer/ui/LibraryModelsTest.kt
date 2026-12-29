package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.BrutalTileWall
import com.rudi.audioplayer.ui.theme.ReliefSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 756 — tata letak tab Library lega: metrik baris/chip + penjaga sumber (pola `HomeModelsTest`).
 * Batch 775 — kepala besar + ringkasan, ikon urutan, baris lebih lega, avatar grup (logika murni + penjaga sumber).
 * Batch 777 — perombakan struktur (keluhan "apa bedanya sebelum dirombak?"): satu tombol per baris, baris Putar/Acak, huruf pemisah.
 */
class LibraryModelsTest {

    @Test
    fun `baris lagu lebih lega daripada v774`() {
        // Batch 756: tinggi 76dp (sampul 52 + padding 8 + margin 4), jarak 8dp. Batch 777: sampul 56, margin 6 -> 84dp / jarak 12dp.
        assertEquals(84, LibraryRowMetrics.rowHeightDp())
        assertEquals(12, LibraryRowMetrics.rowGapDp())
        assertTrue(LibraryRowMetrics.rowHeightDp() > 76)
        assertTrue(LibraryRowMetrics.rowGapDp() >= 12)
        assertTrue(LibraryRowMetrics.ART_SIZE_DP >= 56)
    }

    @Test
    fun `sampul tidak lagi hampir lingkaran`() {
        // Dulu Radius.xxl = 20dp pada sampul 52dp (rasio 0,38). Kini 12dp pada 56dp (rasio ~0,21), tetap < setengah sisi.
        assertEquals(12, LibraryRowMetrics.ART_RADIUS_DP)
        assertTrue(LibraryRowMetrics.ART_RADIUS_DP.toFloat() / LibraryRowMetrics.ART_SIZE_DP < 0.25f)
        assertTrue(LibraryLayout.ALBUM_ART_RADIUS_DP <= 16)
    }

    @Test
    fun `kolom teks baris lagu jauh lebih lebar dari v774 dan tombol tetap 48dp`() {
        // v774 di 360dp: 360 - 24 (margin) - 20 (padding 10+10) - 52 (sampul) - 12 - 8 - 96 (2 tombol) = 148dp.
        // v775 (masih 2 tombol) hanya 152dp = nyaris tak terlihat. Batch 777 (satu tombol opsi): 200dp = +35%.
        assertEquals(1, LibraryRowMetrics.TRAILING_BUTTONS)
        assertEquals(200, LibraryRowMetrics.textWidthDp(360))
        assertTrue(LibraryRowMetrics.textWidthDp(360) >= 148 * 13 / 10)
        assertTrue(LibraryRowMetrics.textWidthDp(411) > LibraryRowMetrics.textWidthDp(360))
        assertEquals(48, LibraryRowMetrics.ACTION_BUTTON_DP)
    }

    @Test
    fun `bayangan tile muat di margin dan jarak antar baris`() {
        // Bayangan keras Klein maks 4-5dp (BrutalTileMath) harus < jarak antar baris dan margin samping.
        assertTrue(LibraryRowMetrics.rowGapDp() > 5)
        assertTrue(LibraryRowMetrics.ROW_MARGIN_H_DP > 5)
        // Tile = tinggi baris - jarak = 72dp (ambang "besar" BrutalTileMath -> bayangan gelap 5dp): sisa celah >= 7dp.
        assertEquals(72, LibraryRowMetrics.rowHeightDp() - LibraryRowMetrics.rowGapDp())
        assertTrue(LibraryRowMetrics.rowGapDp() - 5 >= 7)
    }

    @Test
    fun `padding chip tab membuat tinggi chip sekitar 38dp atau lebih`() {
        assertTrue(LibraryRowMetrics.CHIP_PADDING_V_DP >= 10)
    }

    @Test
    fun `ritme kepala lebih lega dan judul jauh lebih besar dari judul lama`() {
        assertTrue(LibraryLayout.TITLE_SP >= 28)
        assertTrue(LibraryLayout.TITLE_LINE_SP > LibraryLayout.TITLE_SP)
        assertTrue(LibraryLayout.SUMMARY_LINE_SP > LibraryLayout.SUMMARY_SP)
        assertTrue(LibraryLayout.HEADER_TOP_DP > LibraryLayout.HEADER_TOP_COMPACT_DP)
        assertTrue(LibraryLayout.CHIP_GAP_DP >= 10)
        // Tepi sejajar dengan tab lain (Beranda/Playlist = 20dp).
        assertEquals(20, LibraryLayout.EDGE_DP)
        assertEquals(LibraryLayout.EDGE_DP, HomeLayout.EDGE_DP.toInt())
        // Lebar baris chip di 360dp tidak melebihi layar: 4 chip kira-kira 58+66+60+92 dp + 3 celah + 2 tepi.
        val chips = 58 + 66 + 60 + 92 + 3 * LibraryLayout.CHIP_GAP_DP + 2 * LibraryLayout.EDGE_DP
        assertTrue("baris chip $chips dp harus muat di 360dp", chips <= 360)
    }

    @Test
    fun `teks petunjuk satu kalimat pendek dan menyebut tab Lainnya`() {
        assertTrue(LIBRARY_HINT_TEXT.length <= 60)
        assertTrue(LIBRARY_HINT_TEXT.contains("Lainnya"))
        assertFalse(LIBRARY_HINT_TEXT.contains("nggak penuh"))
    }

    // --- Logika murni Batch 775 -----------------------------------------------------------------------------------

    @Test
    fun `pemisah ribuan gaya Indonesia`() {
        assertEquals("0", groupThousands(0))
        assertEquals("7", groupThousands(7))
        assertEquals("999", groupThousands(999))
        assertEquals("1.000", groupThousands(1000))
        assertEquals("1.248", groupThousands(1248))
        assertEquals("12.345", groupThousands(12345))
        assertEquals("1.234.567", groupThousands(1234567))
        assertEquals("-1.200", groupThousands(-1200))
        assertEquals("2.147.483.647", groupThousands(Int.MAX_VALUE))
    }

    private data class Fake(val album: String, val artist: String)

    @Test
    fun `ringkasan menghitung lagu album dan artis dengan kunci yang sama seperti tab`() {
        val items = listOf(
            Fake("A", "X"), Fake("A", "X"), Fake("B", "X"),
            Fake("", "Y"), Fake("", ""), Fake("C", "")
        )
        val summary = librarySummaryOf(items, { it.album.ifBlank { LIBRARY_UNKNOWN_ALBUM } }, { it.artist })
        assertEquals(6, summary.songs)
        // Album: A, B, (kosong -> tak diketahui), C = 4. Artis (kunci mentah, kosong = 1 grup): X, Y, "" = 3.
        assertEquals(4, summary.albums)
        assertEquals(3, summary.artists)
    }

    @Test
    fun `ringkasan kosong dan format teks`() {
        assertEquals(LibrarySummary(0, 0, 0), librarySummaryOf(emptyList<Fake>(), { it.album }, { it.artist }))
        assertEquals("", formatLibrarySummary(LibrarySummary(0, 0, 0)))
        assertEquals("1 lagu · 1 album · 1 artis", formatLibrarySummary(LibrarySummary(1, 1, 1)))
        assertEquals("1.248 lagu · 86 album · 54 artis", formatLibrarySummary(LibrarySummary(1248, 86, 54)))
        // Bagian bernilai 0 dilewati (tanpa "0 album").
        assertEquals("5 lagu", formatLibrarySummary(LibrarySummary(5, 0, 0)))
        assertFalse(formatLibrarySummary(LibrarySummary(5, 0, 2)).contains("album"))
    }

    @Test
    fun `huruf avatar grup dan nama tampilan`() {
        assertEquals("A", groupInitial("adele"))
        assertEquals("B", groupInitial("  Bruno Mars"))
        assertEquals("2", groupInitial("2Pac"))
        assertEquals("Ä", groupInitial("äpfel"))
        assertEquals("#", groupInitial(""))
        assertEquals("#", groupInitial("   "))
        assertEquals("A", groupInitial("--- Artis"))
        assertEquals("#", groupInitial("---"))
        assertEquals(LIBRARY_UNKNOWN_GROUP, groupDisplayName(""))
        assertEquals(LIBRARY_UNKNOWN_GROUP, groupDisplayName("  "))
        assertEquals("Download", groupDisplayName("Download"))
    }

    @Test
    fun `baris kedua kartu album memuat artis atau Berbagai Artis`() {
        assertEquals("Adele · 12 lagu", albumSubtitle(listOf("Adele", "Adele"), 12))
        assertEquals("Berbagai Artis · 3 lagu", albumSubtitle(listOf("A", "B", "A"), 3))
        assertEquals("4 lagu", albumSubtitle(listOf("", " "), 4))
        assertEquals("1 lagu", albumSubtitle(emptyList(), 1))
        assertEquals("Solo · 2 lagu", albumSubtitle(listOf("", "Solo", "Solo"), 2))
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun read(name: String): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }
            ?.let { File(it, name).readText() }

    private fun songRowBody(src: String): String {
        val start = src.indexOf("internal fun SongRow(")
        val next = src.indexOf("\n@Composable", start)
        return src.substring(start, if (next == -1) src.length else next)
    }

    private fun groupedBody(src: String): String {
        val start = src.indexOf("internal fun GroupedListView(")
        val end = src.indexOf("private fun LibraryGroupAvatar(", start)
        return src.substring(start, if (end == -1) src.length else end)
    }

    @Test
    fun `baris lagu tanpa marquee, durasi di baris artis, dan memakai metrik`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val row = songRowBody(src!!)
        assertFalse(row.contains("basicMarquee"))
        assertTrue(row.contains("overflow = TextOverflow.Ellipsis"))
        assertTrue(row.contains("LibraryRowMetrics.ROW_MARGIN_V_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ROW_PADDING_V_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ROW_PADDING_END_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ART_SIZE_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ART_TEXT_GAP_DP.dp"))
        // Sampul memakai bentuk bersama berjari-jari metrik, bukan Radius.xxl 20dp lama.
        assertTrue(row.contains(".clip(artShape)"))
        assertTrue(row.contains("val artShape = themedArtShape()"))
        assertFalse(row.contains("Radius.xxl"))
        // Durasi ada SEBELUM tombol favorit (= di kolom teks, bukan lagi di slot kanan) dan tetap dibacakan sebagai kalimat.
        val duration = row.indexOf("formatDuration(song.duration)")
        val favorite = row.indexOf("Icons.Default.FavoriteBorder")
        assertTrue(duration in 0 until favorite)
        assertTrue(row.contains("a11yDuration(song.duration)"))
        // Batch 777 — SATU tombol di kanan (opsi ⋮); hati 48dp dibuang dari baris.
        assertEquals("hanya tombol opsi yang tersisa", 1, Regex("""IconButton\(""").findAll(row).count())
        assertTrue(row.contains("contentDescription = \"Opsi lagu lainnya\""))
        assertFalse("tombol hati lama tak boleh kembali", row.contains("\"Hapus dari favorit\""))
        // Favorit tetap terjangkau: item pertama menu ⋮ (sebelum "Putar Berikutnya") + haptik, dan aksi yang sama dipanggil.
        val menu = row.indexOf("DropdownMenu(expanded = showMenu")
        val favItem = row.indexOf("Hapus dari Favorit", menu)
        val playNext = row.indexOf("Putar Berikutnya", menu)
        assertTrue("item favorit harus ada di menu", favItem > menu)
        assertTrue("item favorit harus SEBELUM Putar Berikutnya", favItem < playNext)
        assertTrue(row.contains("Tambah ke Favorit"))
        assertEquals(1, Regex("""onFavoriteToggle\(\)""").findAll(row).count())
        // Status favorit tetap terlihat & terbaca: hati kecil di baris artis.
        assertTrue(row.contains("LibraryLayout.FAVORITE_MARK_DP.dp"))
        assertTrue(row.contains("contentDescription = \"Favorit\""))
    }

    @Test
    fun `grup Artis dan Folder memakai metrik baris lagu, avatar, dan chevron dekoratif`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val grouped = groupedBody(src!!)
        assertFalse("ListItem lama (padding dalam 16dp sendiri) tak boleh kembali", grouped.contains("ListItem("))
        assertTrue(grouped.contains("LibraryGroupAvatar(name = group, icon = leadingIcon)"))
        assertTrue(grouped.contains("groupDisplayName(group)"))
        assertTrue(grouped.contains("LibraryRowMetrics.ROW_MARGIN_V_DP.dp"))
        assertTrue(grouped.contains("onClickLabel = \"Buka grup\""))
        assertTrue(grouped.contains("Icons.AutoMirrored.Filled.KeyboardArrowRight"))
        // Chevron dekoratif (baris sudah tombol "Buka grup").
        assertTrue(Regex("""KeyboardArrowRight,\s*contentDescription = null""").containsMatchIn(grouped))
        // Avatar dekoratif + tanpa gradien/bayangan/blur (anggaran GPU).
        val avatarStart = src.indexOf("private fun LibraryGroupAvatar(")
        val avatar = src.substring(avatarStart, src.indexOf("\n}\n", avatarStart))
        assertTrue(avatar.contains("clearAndSetSemantics"))
        for (banned in listOf("Brush.", "blur(", "RenderEffect", "shadow(", "graphicsLayer")) {
            assertFalse("avatar tak boleh memakai $banned", avatar.contains(banned))
        }
    }

    @Test
    fun `grid album memakai ruang lega, baris artis, dan tanpa bilah urutan sendiri`() {
        val src = read("LibraryLists.kt")
        val screen = read("LibraryScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null && screen != null)
        assertTrue(src!!.contains("LibraryLayout.ALBUM_GAP_V_DP.dp"))
        assertTrue(src.contains("albumSubtitle(albumSongs.map { it.artist }, albumSongs.size)"))
        assertTrue(src.contains("LIBRARY_UNKNOWN_ALBUM"))
        assertFalse(src.contains("Radius.xxxl"))
        // Layar tak lagi menyalurkan penangan urutan ke grid (urutan Album di ikon kepala).
        assertFalse(screen!!.contains("onAlbumSortChange"))
    }

    @Test
    fun `kepala memakai judul besar, ringkasan, ikon urutan, dan menu opsi`() {
        val search = read("LibrarySearch.kt")
        val screen = read("LibraryScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", search != null && screen != null)
        val header = search!!.substring(search.indexOf("internal fun LibraryHeader("), search.indexOf("internal fun LibrarySearchField("))
        // Label "LIBRARY" (overline) dibuang; judul = heading dengan ukuran dari LibraryLayout.
        assertFalse(header.contains("\"LIBRARY\""))
        assertTrue(header.contains("\"Musik Saya\""))
        assertTrue(header.contains("heading()"))
        assertTrue(header.contains("LibraryLayout.TITLE_SP.sp"))
        // Aksi jarang pindah ke menu opsi; keduanya tetap terjangkau.
        assertTrue(header.contains("contentDescription = \"Opsi pustaka\""))
        assertTrue(header.contains("Text(\"Kelola folder\")"))
        assertTrue(header.contains("Text(\"Pindai ulang\")"))
        assertTrue(header.contains("onOpenFolderManager()"))
        assertTrue(header.contains("onRescan()"))
        // Ikon urutan membawa urutan aktif ke pembaca layar.
        assertTrue(header.contains("contentDescription = \"Urutkan: "))
        // Layar: ringkasan dihitung di Dispatchers.Default, tanpa baris "Urutkan" sendiri.
        assertTrue(screen!!.contains("produceState"))
        assertTrue(screen.contains("withContext(Dispatchers.Default)"))
        assertFalse(screen.contains("sortInChipRow"))
        assertFalse(screen.contains("songSortBar"))
        assertTrue(screen.contains("searchActive -> emptyList<String>()"))
    }

    @Test
    fun `bilah urutan memakai ikon panah dan banner serta chip memakai sumber tunggal`() {
        val sort = read("LibrarySortBar.kt")
        val screen = read("LibraryScreen.kt")
        val search = read("LibrarySearch.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", sort != null && screen != null && search != null)
        assertTrue(sort!!.contains("Icons.Default.ArrowDropDown"))
        assertFalse(sort.contains("▾"))
        assertTrue(screen!!.contains("text = LIBRARY_HINT_TEXT"))
        assertEquals(2, Regex("""vertical = LibraryRowMetrics\.CHIP_PADDING_V_DP\.dp""").findAll(search!!).count())
        // Chip memakai celah + tepi dari LibraryLayout (bukan angka lepas).
        assertTrue(search.contains("Arrangement.spacedBy(LibraryLayout.CHIP_GAP_DP.dp)"))
        assertFalse("parameter `trailing` dibuang", search.contains("trailing()"))
    }

    @Test
    fun `huruf pemisah bagian dan pelabelan awal rentetan`() {
        assertEquals("A", sectionLetter("adele"))
        assertEquals("B", sectionLetter("  Bruno"))
        assertEquals("Ä", sectionLetter("äpfel"))
        assertEquals("#", sectionLetter("2Pac"))
        assertEquals("#", sectionLetter("(I Can't Get No)"))
        assertEquals("#", sectionLetter(""))
        assertEquals("#", sectionLetter("   "))
        val titles = listOf("Alpha", "apple", "Beta", "bravo", "Bold", "#1", "Zed", "")
        assertEquals(
            listOf("A", null, "B", null, null, "#", "Z", "#"),
            sectionStartLabels(titles) { sectionLetter(it) }
        )
        assertEquals(emptyList<String?>(), sectionStartLabels(emptyList<String>()) { sectionLetter(it) })
        // Urutan tak mengelompok -> pemisah tiap pergantian (tetap benar, tak pernah menghilangkan bagian).
        assertEquals(listOf("A", "B", "A"), sectionStartLabels(listOf("a", "b", "a")) { sectionLetter(it) })
    }

    @Test
    fun `daftar Lagu punya baris Putar Acak dan huruf pemisah tanpa menggeser indeks`() {
        val src = read("LibraryLists.kt")
        val screen = read("LibraryScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null && screen != null)
        val list = src!!.substring(src.indexOf("internal fun SongListView("), src.indexOf("internal fun GroupedListView("))
        // Baris Putar/Acak = item sebelum daftar lagu; tetap tampil (nonaktif) saat mode pilih agar daftar tak melompat.
        val playItem = list.indexOf("item(key = \"library-play-row\")")
        val songs = list.indexOf("itemsIndexed(songs")
        assertTrue(playItem in 0 until songs)
        assertTrue(list.contains("enabled = !selectionMode"))
        assertTrue(list.contains("onPlay = { onSongClick(songs, 0) }"))
        assertTrue(list.contains("playlistPlayQueue(songs, shuffle = true)?.let { onSongClick(it, 0) }"))
        // Huruf pemisah DI DALAM item lagu (satu item per lagu): batas baris untuk sweep-select tetap milik SongRow.
        val header = list.indexOf("sectionLabels?.get(index)?.let { LibrarySectionHeader(it) }")
        val row = list.indexOf("SongRow(", header)
        val bounds = list.indexOf("rowBoundsInRoot[index] =", header)
        assertTrue(header in 0 until row)
        assertTrue("batas baris dipasang pada SongRow, bukan pada pembungkus + pemisah", bounds > row)
        // Dua composable baru dekoratif/bermakna dan tanpa beban GPU.
        val playRowStart = src.indexOf("private fun LibraryPlayRow(")
        val playRow = src.substring(playRowStart, src.indexOf("\n}\n", playRowStart))
        assertTrue(playRow.contains("LibraryLayout.PLAY_BUTTON_DP.dp"))
        assertTrue(playRow.contains("\"Putar Semua\"") && playRow.contains("\"Acak\""))
        val headerStart = src.indexOf("private fun LibrarySectionHeader(")
        val sectionHeader = src.substring(headerStart, src.indexOf("\n}\n", headerStart))
        assertTrue(sectionHeader.contains("heading()"))
        for (banned in listOf("Brush.", "blur(", "RenderEffect", "shadow(", "graphicsLayer", "animate")) {
            assertFalse("pemisah/aksi tak boleh memakai $banned", playRow.contains(banned) || sectionHeader.contains(banned))
        }
        // Layar: huruf hanya untuk urutan Judul/Artis/Album dan bukan saat mencari; baris Putar hanya di tab Lagu.
        assertTrue(screen!!.contains("searchQuery.isNotBlank() -> null"))
        assertTrue(screen.contains("songSort == SongSort.TITLE -> SECTION_BY_TITLE"))
        assertTrue(screen.contains("songSort == SongSort.ARTIST -> SECTION_BY_ARTIST"))
        assertTrue(screen.contains("songSort == SongSort.ALBUM -> SECTION_BY_ALBUM"))
        assertEquals(1, Regex("""showPlayRow = true""").findAll(screen).count())
    }

    @Test
    fun `baris daftar memakai tekstur offscreen di simpul terluar dan margin memuat ekstrusi tile`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        // Batch 790 — lapisan Offscreen TANPA translasi/skala/alpha (area sentuh neuInstantPress tak boleh bergeser).
        val helper = src!!.substringAfter("private val RowLayerBlock").substringBefore("\n@Composable")
        assertTrue(helper.contains("CompositingStrategy.Offscreen"))
        for (banned in listOf("translationX", "translationY", "scaleX", "scaleY", "alpha", "blur", "RenderEffect", "clip")) {
            assertFalse("lapisan baris tak boleh memakai $banned", helper.contains(banned))
        }
        assertTrue("SongRow: lapisan di simpul terluar", songRowBody(src).contains("Box(modifier = modifier.cachedRowLayer())"))
        val grouped = groupedBody(src)
        val layer = grouped.indexOf(".cachedRowLayer()")
        val margin = grouped.indexOf(".padding(horizontal = LibraryRowMetrics.ROW_MARGIN_H_DP.dp")
        assertTrue("baris grup: lapisan SEBELUM margin (margin ikut di dalam tekstur)", layer in 0 until margin)
        assertEquals("tepat dua baris daftar yang berlapis", 2, Regex("""\.cachedRowLayer\(\)(?!:)""").findAll(src).count())
        // Ekstrusi cast (elevation 3dp) dan dinding tile Klein menjorok di luar tile: harus muat di margin, kalau tidak terpotong tekstur.
        val castDepth = ReliefSpec.depthDp(3f)
        assertTrue(LibraryRowMetrics.ROW_MARGIN_V_DP > castDepth)
        assertTrue(LibraryRowMetrics.ROW_MARGIN_H_DP > castDepth)
        assertTrue(LibraryRowMetrics.ROW_MARGIN_V_DP >= BrutalTileWall.value.toInt())
        assertTrue(LibraryRowMetrics.ROW_MARGIN_H_DP >= BrutalTileWall.value.toInt())
    }
}
