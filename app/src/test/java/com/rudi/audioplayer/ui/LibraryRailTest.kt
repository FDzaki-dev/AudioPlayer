package com.rudi.audioplayer.ui

import android.net.Uri
import com.rudi.audioplayer.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.File

/** Batch 807 — rel huruf A-Z + strip "Terakhir diputar" di tab Lagu: logika murni + penjaga sumber. */
class LibraryRailTest {

    private fun song(id: Long) = Song(
        id = id, title = "Lagu $id", artist = "Artis", album = "Album", albumId = 1L, duration = 200_000L,
        dateAdded = 0L, uri = mock(Uri::class.java), folderName = "Musik", folderPath = "/Musik"
    )

    private fun read(name: String): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }.firstOrNull { it.isDirectory }?.let { File(it, name).readText() }

    @Test
    fun `railStops mengambil elemen pertama tiap huruf dan membuang huruf kembar`() {
        val labels = listOf("A", null, null, "B", null, "C", null, "A")
        assertEquals(listOf(RailStop("A", 0), RailStop("B", 3), RailStop("C", 5)), railStops(labels))
        assertEquals(emptyList<RailStop>(), railStops(emptyList()))
        assertEquals(emptyList<RailStop>(), railStops(listOf(null, null)))
    }

    @Test
    fun `rel hanya tampil bila daftar cukup panjang dan huruf cukup banyak`() {
        val three = listOf(RailStop("A", 0), RailStop("B", 10), RailStop("C", 20))
        assertTrue(showsRail(LibraryRailMetrics.MIN_SONGS, three))
        assertFalse(showsRail(LibraryRailMetrics.MIN_SONGS - 1, three))
        assertFalse(showsRail(500, three.take(LibraryRailMetrics.MIN_STOPS - 1)))
        assertFalse(showsRail(500, emptyList()))
    }

    @Test
    fun `railStopAt memetakan posisi vertikal ke huruf dan menjepit ujung`() {
        val stops = listOf(RailStop("A", 0), RailStop("B", 4), RailStop("C", 9), RailStop("D", 12))
        assertEquals("A", railStopAt(0f, stops)?.label)
        assertEquals("A", railStopAt(0.24f, stops)?.label)
        assertEquals("B", railStopAt(0.25f, stops)?.label)
        assertEquals("C", railStopAt(0.6f, stops)?.label)
        assertEquals("D", railStopAt(0.999f, stops)?.label)
        assertEquals("D", railStopAt(1f, stops)?.label)
        assertEquals("D", railStopAt(7f, stops)?.label)
        assertEquals("A", railStopAt(-3f, stops)?.label)
        assertEquals("A", railStopAt(Float.NaN, stops)?.label)
        assertNull(railStopAt(0.5f, emptyList()))
    }

    @Test
    fun `railTargetItem melewati kepala daftar kecuali huruf pertama yang kembali ke atas`() {
        assertEquals(0, railTargetItem(RailStop("A", 0), headerItems = 2))
        assertEquals(2 + 7, railTargetItem(RailStop("C", 7), headerItems = 2))
        assertEquals(1 + 7, railTargetItem(RailStop("C", 7), headerItems = 1))
        assertEquals(7, railTargetItem(RailStop("C", 7), headerItems = 0))
    }

    @Test
    fun `strip terakhir diputar mengikuti urutan terbaru, membuang lagu tak terlihat, dan dibatasi`() {
        val visible = (1L..20L).map { song(it) }
        val recent = listOf(5L, 99L, 3L, 12L, 7L)
        assertEquals(listOf(5L, 3L, 12L, 7L), recentStripSongs(recent, visible, 12).map { it.id })
        assertEquals(listOf(5L, 3L), recentStripSongs(recent, visible, 2).map { it.id })
        assertEquals(emptyList<Song>(), recentStripSongs(emptyList(), visible, 12))
        assertEquals(emptyList<Song>(), recentStripSongs(recent, emptyList(), 12))
        assertEquals(emptyList<Song>(), recentStripSongs(recent, visible, 0))
    }

    @Test
    fun `daftar Lagu menaruh strip sebelum lagu, lajur rel di kanan, dan rel hanya bila terlihat`() {
        val src = read("LibraryLists.kt")
        val screen = read("LibraryScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null && screen != null)
        val list = src!!.substring(src.indexOf("internal fun SongListView("), src.indexOf("internal fun GroupedListView("))
        val play = list.indexOf("item(key = \"library-play-row\")")
        val strip = list.indexOf("item(key = \"library-recent-strip\")")
        val songs = list.indexOf("itemsIndexed(songs")
        assertTrue("strip sesudah baris Putar dan sebelum lagu", strip in (play + 1) until songs)
        assertTrue("strip tetap tampil (nonaktif) saat mode pilih", list.contains("enabled = !selectionMode"))
        assertTrue(list.contains("state = listState"))
        assertTrue("lajur kanan hanya saat rel tampil", list.contains("end = if (railVisible) LibraryRailMetrics.GUTTER_DP.dp else 0.dp"))
        assertTrue(list.contains("if (railVisible) {"))
        assertTrue(list.contains("railTargetItem(stop, headerItems)"))
        // Layar: strip hanya di tab Lagu dan tidak saat mencari; id dibaca di IO.
        assertEquals(1, Regex("""recentSongs = recentSongs""").findAll(screen!!).count())
        assertTrue(screen.contains("if (searchQuery.isBlank()) recentStripSongs("))
        assertTrue(screen.contains("withContext(Dispatchers.IO) { PlayStatsStore(context).getRecentIds("))
    }

    @Test
    fun `rel dan strip datar tanpa beban GPU dan rel tak dibacakan pembaca layar`() {
        val src = read("LibraryRail.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = src!!.lines().joinToString("\n") { it.substringBefore("//") }
        val composables = code.substring(code.indexOf("internal fun LibraryAlphaRail("))
        for (banned in listOf("Brush.", "blur(", "RenderEffect", "shadow(", "graphicsLayer", "animate")) {
            assertFalse("rel/strip tak boleh memakai $banned", composables.contains(banned))
        }
        val rail = composables.substring(0, composables.indexOf("internal fun LibraryRailBubble("))
        assertTrue(rail.contains("clearAndSetSemantics { }"))
        assertTrue(composables.contains("onClickLabel = \"Putar\", role = Role.Button"))
    }

    @Test
    fun `baris terlihat hanya bila menyentuh area daftar`() {
        assertTrue(isRowOnScreen(offset = 0, size = 60, viewportEnd = 600))
        assertTrue(isRowOnScreen(offset = -59, size = 60, viewportEnd = 600))
        assertTrue(isRowOnScreen(offset = 599, size = 60, viewportEnd = 600))
        assertFalse(isRowOnScreen(offset = -60, size = 60, viewportEnd = 600))
        assertFalse(isRowOnScreen(offset = 600, size = 60, viewportEnd = 600))
    }

    @Test
    fun `luncuran mulai di sisi asal dan hanya bila jauh`() {
        assertEquals(92, glideStartItem(firstVisible = 0, target = 100, glide = 8))
        assertEquals(108, glideStartItem(firstVisible = 170, target = 100, glide = 8))
        assertNull(glideStartItem(firstVisible = 95, target = 100, glide = 8))
        assertNull(glideStartItem(firstVisible = 108, target = 100, glide = 8))
    }
}
