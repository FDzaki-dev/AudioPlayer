package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 756 — tata letak tab Library lega: metrik baris/chip + penjaga sumber (pola `HomeModelsTest`). */
class LibraryModelsTest {

    @Test
    fun `baris lagu lebih lega daripada sebelum refactor`() {
        // Sebelum Batch 756: tinggi 64dp (sampul 48 + padding 8/5 + margin 3), jarak antar-baris 6dp.
        assertEquals(76, LibraryRowMetrics.rowHeightDp())
        assertEquals(8, LibraryRowMetrics.rowGapDp())
        assertTrue(LibraryRowMetrics.rowHeightDp() >= 72)
        assertTrue(LibraryRowMetrics.rowGapDp() >= 8)
        assertTrue(LibraryRowMetrics.ART_SIZE_DP >= 48)
    }

    @Test
    fun `padding chip tab membuat tinggi chip sekitar 38dp atau lebih`() {
        assertTrue(LibraryRowMetrics.CHIP_PADDING_V_DP >= 10)
    }

    @Test
    fun `teks petunjuk satu kalimat pendek dan menyebut tab Lainnya`() {
        assertTrue(LIBRARY_HINT_TEXT.length <= 60)
        assertTrue(LIBRARY_HINT_TEXT.contains("Lainnya"))
        assertFalse(LIBRARY_HINT_TEXT.contains("nggak penuh"))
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

    @Test
    fun `baris lagu tanpa marquee, durasi di baris artis, dan memakai metrik`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val row = songRowBody(src!!)
        assertFalse(row.contains("basicMarquee"))
        assertTrue(row.contains("overflow = TextOverflow.Ellipsis"))
        assertTrue(row.contains("LibraryRowMetrics.ROW_MARGIN_V_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ROW_PADDING_V_DP.dp"))
        assertTrue(row.contains("LibraryRowMetrics.ART_SIZE_DP.dp"))
        // Durasi ada SEBELUM tombol favorit (= di kolom teks, bukan lagi di slot kanan) dan tetap dibacakan sebagai kalimat.
        val duration = row.indexOf("formatDuration(song.duration)")
        val favorite = row.indexOf("Icons.Default.FavoriteBorder")
        assertTrue(duration in 0 until favorite)
        assertTrue(row.contains("a11yDuration(song.duration)"))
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
    }
}
