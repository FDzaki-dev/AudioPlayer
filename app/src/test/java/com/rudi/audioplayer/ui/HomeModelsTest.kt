package com.rudi.audioplayer.ui

import android.net.Uri
import com.rudi.audioplayer.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.File

/** Batch 755 — logika murni Beranda + penjaga sumber atas refactor tata letak (tanpa marquee, hierarki teks, ritme). */
class HomeModelsTest {

    // --- Sapaan ---------------------------------------------------------------------------------------------------

    @Test
    fun `sapaan mengikuti batas jam yang sama dengan versi sebelumnya`() {
        assertEquals("Selamat Malam", greetingFor(0))
        assertEquals("Selamat Malam", greetingFor(3))
        assertEquals("Selamat Pagi", greetingFor(4))
        assertEquals("Selamat Pagi", greetingFor(10))
        assertEquals("Selamat Siang", greetingFor(11))
        assertEquals("Selamat Siang", greetingFor(14))
        assertEquals("Selamat Sore", greetingFor(15))
        assertEquals("Selamat Sore", greetingFor(18))
        assertEquals("Selamat Malam", greetingFor(19))
        assertEquals("Selamat Malam", greetingFor(23))
    }

    @Test
    fun `setiap jam 0 sampai 23 menghasilkan salah satu dari empat sapaan`() {
        val all = (0..23).map { greetingFor(it) }.toSet()
        assertEquals(setOf("Selamat Pagi", "Selamat Siang", "Selamat Sore", "Selamat Malam"), all)
    }

    // --- Kartu Lanjutkan ------------------------------------------------------------------------------------------

    @Test
    fun `kartu lanjutkan tampil hanya bila lagu tersimpan berbeda dari yang termuat`() {
        assertFalse("tanpa lagu tersimpan tak ada kartu", shouldShowResumeCard(resumeSongId = null, currentSongId = null))
        assertFalse(shouldShowResumeCard(resumeSongId = null, currentSongId = 7L))
        assertFalse("lagu sama dengan mini player = kartu ganda", shouldShowResumeCard(resumeSongId = 7L, currentSongId = 7L))
        assertTrue("pemutar kosong -> kartu berguna", shouldShowResumeCard(resumeSongId = 7L, currentSongId = null))
        assertTrue("lagu lain termuat -> kartu masih menawarkan lagu tersimpan", shouldShowResumeCard(resumeSongId = 7L, currentSongId = 9L))
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    @Test
    fun `beranda tak lagi memakai marquee dan memotong teks dengan elipsis`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "HomeScreen.kt").readText()
        assertFalse("marquee di kartu/hero membuat teks terpotong acak dan terus beranimasi", src.contains("basicMarquee"))
        // judul seksi + judul/artis kartu lagu + judul/artis kartu lanjutkan
        assertTrue(Regex("overflow = TextOverflow\\.Ellipsis").findAll(src).count() >= 5)
    }

    @Test
    fun `hierarki teks beranda judul seksi lebih besar dari judul kartu lebih besar dari artis`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "HomeScreen.kt").readText()
        fun sizeOf(fn: String): Int {
            val m = Regex("fun $fn\\(\\)[\\s\\S]*?fontSize = (\\d+)\\.sp").find(src)
            assertNotNull("gaya $fn tak ditemukan", m)
            return m!!.groupValues[1].toInt()
        }
        val section = sizeOf("sectionTitleStyle")
        val title = sizeOf("cardTitleStyle")
        val artist = sizeOf("cardArtistStyle")
        assertTrue("judul seksi ($section) harus > judul kartu ($title)", section > title)
        assertTrue("judul kartu ($title) harus > artis ($artist)", title > artist)
    }

    @Test
    fun `item daftar beranda punya kunci dan jenis konten`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "HomeScreen.kt").readText()
        assertFalse("item tanpa kunci kehilangan posisi gulir saat seksi muncul/hilang", Regex("""\n\s+item \{""").containsMatchIn(src))
        assertTrue(Regex("contentType = ").findAll(src).count() >= 9)
    }

    @Test
    fun `kartu lanjutkan dijaga lagu termuat dan MainActivity meneruskannya`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val home = File(dir, "HomeScreen.kt").readText()
        assertTrue(home.contains("shouldShowResumeCard(continueSong.id, currentSongId)"))
        val main = File(dir!!.parentFile, "MainActivity.kt").readText()
        val at = main.indexOf("HomeScreen(")
        assertTrue("HomeScreen( tak ditemukan di MainActivity.kt", at >= 0)
        assertTrue(main.substring(at, minOf(main.length, at + 2500)).contains("currentSongId = uiState.currentSong?.id"))
    }

    // --- Batch 788: turunan Beranda dihitung di thread latar --------------------------------------------------------

    private fun song(id: Long, dateAdded: Long = 0L, artist: String = "Artis") = Song(
        id = id, title = "Lagu $id", artist = artist, album = "Album", albumId = 1L, duration = 200_000L,
        dateAdded = dateAdded, uri = mock(Uri::class.java), folderName = "Musik", folderPath = "/Musik"
    )

    @Test
    fun `computeHomeSections - aturan tiap seksi sama dengan versi inline`() {
        val lib = (1L..20L).map { song(it, dateAdded = it) }
        var seen: List<Song>? = null
        val result = computeHomeSections(
            visibleSongs = lib,
            favoriteIds = setOf(2L, 4L, 99L),
            resumePreview = { it.firstOrNull { s -> s.id == 7L } },
            recentSongs = { seen = it; it.take(3) },
            mostPlayed = { it.takeLast(2) },
            topArtistMix = { "Artis" to it },
            flashback = { null }
        )
        assertEquals(lib, result.songs)
        assertEquals(lib, seen)
        assertEquals(listOf(2L, 4L), result.favoriteSongs.map { it.id })
        assertEquals((20L downTo 6L).toList(), result.recentlyAdded.map { it.id })
        assertEquals(7L, result.continueSong?.id)
        assertEquals(listOf(1L, 2L, 3L), result.recentlyPlayed.map { it.id })
        assertEquals(listOf(19L, 20L), result.mostPlayed.map { it.id })
        assertEquals("Artis", result.artistMix?.first)
        assertEquals(null, result.flashback)
    }

    @Test
    fun `computeHomeSections - pustaka kosong tidak memanggil resumePreview dan menghasilkan seksi kosong`() {
        var resumeCalled = false
        val result = computeHomeSections(
            visibleSongs = emptyList(), favoriteIds = setOf(1L),
            resumePreview = { resumeCalled = true; null },
            recentSongs = { emptyList() }, mostPlayed = { emptyList() }, topArtistMix = { null }, flashback = { null }
        )
        assertFalse(resumeCalled)
        assertTrue(result.songs.isEmpty() && result.favoriteSongs.isEmpty() && result.recentlyAdded.isEmpty())
        assertEquals(null, result.continueSong)
        assertTrue(emptyHomeSections().songs.isEmpty())
    }

    @Test
    fun `HomeScreen menghitung seksi di Dispatchers Default bukan di komposisi`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val home = File(dir, "HomeScreen.kt").readText()
        assertTrue(home.contains("produceState<HomeSections?>"))
        assertTrue(home.contains("withContext(Dispatchers.Default)"))
        assertTrue(home.contains("computeHomeSections("))
        assertFalse("provider tak boleh kembali dipanggil sinkron di komposisi", home.contains("remember(songs, statsVersion) { recentSongsProvider(songs) }"))
        assertFalse("filter vault tak boleh kembali di remember Main", Regex("""remember\(rawSongs\) \{\s*VaultStore""").containsMatchIn(home))
        assertTrue("empty state hanya setelah hasil siap", home.contains("!loading && ready && songs.isEmpty()"))
    }
}
