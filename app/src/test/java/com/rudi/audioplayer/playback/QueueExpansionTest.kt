package com.rudi.audioplayer.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Batch 743 — antrean dari seksi otomatis Beranda ("Baru Diputar" dkk) tak boleh terkurung di 13-15 lagu seksi itu:
 * isi seksi tetap di depan (indeks ketukan utuh), sisipan acak dari pustaka di belakang tanpa duplikat.
 * Lagu direpresentasikan Long (id) — fungsinya generik sehingga tak butuh Song/Uri Android.
 */
class QueueExpansionTest {

    private val library = (1L..200L).toList()
    private fun expand(section: List<Long>, start: Int, extra: Int = SECTION_QUEUE_EXTRA, seed: Int = 1, lib: List<Long> = library) =
        expandQueueWithLibrary(section, lib, start, extra, Random(seed)) { it }

    @Test
    fun `seksi 15 lagu diperluas dengan sisipan dan jangkauan antrean jauh melampaui seksi`() {
        val section = (1L..15L).toList()
        val result = expand(section, 3)
        assertEquals(15 + SECTION_QUEUE_EXTRA, result.songs.size)
        assertTrue("jangkauan harus lebih dari seksi", result.songs.toSet().size > section.size)
    }

    @Test
    fun `isi seksi tetap di depan berurutan dan indeks ketukan tidak bergeser`() {
        val section = listOf(40L, 7L, 99L, 12L)
        for (start in section.indices) {
            val result = expand(section, start)
            assertEquals(section, result.songs.take(section.size))
            assertEquals(start, result.startIndex)
            assertEquals(section[start], result.songs[result.startIndex])
        }
    }

    @Test
    fun `sisipan tidak memuat lagu seksi dan tidak ada duplikat sama sekali`() {
        val section = (1L..15L).toList()
        for (seed in 0 until 30) {
            val result = expand(section, 0, seed = seed)
            val extras = result.songs.drop(section.size)
            assertTrue(extras.none { it in section })
            assertEquals(result.songs.size, result.songs.toSet().size)
        }
    }

    @Test
    fun `duplikat di pustaka hanya dihitung sekali`() {
        val lib = listOf(1L, 2L, 2L, 3L, 3L, 3L)
        val result = expand(listOf(1L), 0, extra = 10, lib = lib)
        assertEquals(listOf(1L, 2L, 3L).toSet(), result.songs.toSet())
        assertEquals(3, result.songs.size)
    }

    @Test
    fun `pustaka lebih kecil dari jatah sisipan memakai semua yang tersisa`() {
        val result = expand(listOf(1L, 2L), 1, lib = listOf(1L, 2L, 3L, 4L, 5L))
        assertEquals(5, result.songs.size)
        assertEquals(setOf(3L, 4L, 5L), result.songs.drop(2).toSet())
    }

    @Test
    fun `pustaka sama dengan seksi atau kosong tidak mengubah antrean`() {
        val section = listOf(1L, 2L, 3L)
        assertEquals(section, expand(section, 1, lib = section).songs)
        assertEquals(section, expand(section, 1, lib = emptyList()).songs)
    }

    @Test
    fun `sisipan nol atau negatif mempertahankan antrean seksi apa adanya`() {
        val section = listOf(5L, 6L)
        assertEquals(section, expand(section, 0, extra = 0).songs)
        assertEquals(section, expand(section, 0, extra = -3).songs)
    }

    @Test
    fun `indeks di luar rentang dijepit dan seksi kosong dikembalikan apa adanya`() {
        val section = listOf(1L, 2L, 3L)
        assertEquals(2, expand(section, 99).startIndex)
        assertEquals(0, expand(section, -5).startIndex)
        val empty = expand(emptyList(), 0)
        assertTrue(empty.songs.isEmpty())
    }

    @Test
    fun `pemilihan sisipan acak dan bervariasi antar seed`() {
        val section = (1L..15L).toList()
        val a = expand(section, 0, seed = 1).songs.drop(15)
        val b = expand(section, 0, seed = 2).songs.drop(15)
        assertFalse("seed berbeda seharusnya memberi sisipan berbeda", a == b)
        assertEquals(a, expand(section, 0, seed = 1).songs.drop(15))
    }

    @Test
    fun `penjaga sumber - seksi otomatis Beranda memakai jalur diperluas dan Favorit tetap playlist kurasi`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer")
            .map { java.io.File(it) }.firstOrNull { it.isDirectory } ?: return
        val home = java.io.File(dir, "ui/HomeScreen.kt").readText()
        listOf("flashbackSongs", "artistSongs", "recentlyPlayed", "mostPlayed", "recentlyAdded").forEach { name ->
            assertTrue("$name harus lewat onSectionSongClick", home.contains("onSectionSongClick($name, $name.indexOf(song), songs)"))
        }
        assertTrue("Favorit tetap onSongClick", home.contains("onSongClick(favoriteSongs, favoriteSongs.indexOf(song))"))
        val vm = java.io.File(dir, "playback/PlayerViewModel.kt").readText()
        assertTrue("playFromSection harus menghormati saklar Radio", vm.contains("if (!_radioAutoContinueEnabled.value)"))
        assertTrue("radio auto-continue harus memakai pustaka tersaring", vm.contains("val library = visibleLibrary()"))
    }
}
