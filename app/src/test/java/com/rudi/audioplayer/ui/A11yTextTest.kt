package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 745 — semantik aksesibilitas bilah posisi Now Playing + baris lagu/playlist Library (WCAG 4.1.2). */
class A11yTextTest {

    @Test
    fun `durasi dibacakan dalam jam menit detik tanpa bagian nol`() {
        assertEquals("0 detik", a11yDuration(0L))
        assertEquals("0 detik", a11yDuration(-500L))
        assertEquals("45 detik", a11yDuration(45_999L))
        assertEquals("1 menit", a11yDuration(60_000L))
        assertEquals("1 menit 23 detik", a11yDuration(83_000L))
        assertEquals("1 jam 2 menit 5 detik", a11yDuration(3_725_000L))
        assertEquals("2 jam", a11yDuration(7_200_000L))
    }

    @Test
    fun `posisi dibulatkan ke bawah per lima detik agar tidak membanjiri pembaca layar`() {
        val distinct = (80_000L..84_999L step 1000L).map { seekPositionDescription(it, 225_000L, false) }.toSet()
        assertEquals(1, distinct.size)
        assertEquals("1 menit 20 detik dari 3 menit 45 detik", distinct.single())
        assertEquals("0 detik dari 3 menit 45 detik", seekPositionDescription(4_999L, 225_000L, false))
    }

    @Test
    fun `mode audiobook menambahkan sisa waktu`() {
        assertEquals(
            "1 menit 20 detik dari 3 menit 45 detik, sisa 2 menit 25 detik",
            seekPositionDescription(83_000L, 225_000L, true)
        )
    }

    @Test
    fun `posisi tak pernah melebihi durasi dan durasi tak diketahui hanya menyebut posisi`() {
        assertEquals("3 menit 45 detik dari 3 menit 45 detik", seekPositionDescription(999_999L, 225_000L, false))
        assertEquals("0 detik dari 3 menit 45 detik", seekPositionDescription(-10L, 225_000L, false))
        assertEquals("30 detik", seekPositionDescription(31_000L, 0L, false))
    }

    @Test
    fun `status baris lagu menyebut hanya yang berlaku`() {
        assertNull(songRowStateDescription(isPlaying = false, selectionMode = false, isSelected = false))
        assertNull(songRowStateDescription(isPlaying = false, selectionMode = false, isSelected = true))
        assertEquals("Sedang diputar", songRowStateDescription(true, false, false))
        assertEquals("Dipilih", songRowStateDescription(false, true, true))
        assertEquals("Tidak dipilih", songRowStateDescription(false, true, false))
        assertEquals("Sedang diputar, Dipilih", songRowStateDescription(true, true, true))
    }

    @Test
    fun `label aksi baris lagu mengikuti mode pilih`() {
        assertEquals("Putar lagu", songRowClickLabel(selectionMode = false, isSelected = false))
        assertEquals("Putar lagu", songRowClickLabel(selectionMode = false, isSelected = true))
        assertEquals("Pilih lagu", songRowClickLabel(selectionMode = true, isSelected = false))
        assertEquals("Batalkan pilihan lagu", songRowClickLabel(selectionMode = true, isSelected = true))
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    @Test
    fun `tile tekan meneruskan label aksi dan peran ke clickable`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "theme/TactileDepth.kt").readText()
        val fn = src.substringAfter("fun Modifier.neuPressTile(").substringBefore("neuInstantPress(touching)")
        assertTrue(fn.contains("onClickLabel: String? = null"))
        assertTrue(fn.contains("role: Role? = null"))
        assertTrue(fn.contains("onClickLabel = onClickLabel"))
        assertTrue(fn.contains("role = role"))
    }

    @Test
    fun `baris lagu punya label aksi, status, kotak centang dekoratif, dan durasi terbaca`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "LibraryLists.kt").readText()
        assertTrue(src.contains("onClickLabel = songRowClickLabel(selectionMode, isSelected)"))
        assertTrue(src.contains("songRowStateDescription(isPlaying, selectionMode, isSelected)"))
        assertTrue(src.contains("modifier = Modifier.clearAndSetSemantics { }"))
        assertTrue(src.contains("a11yDuration(song.duration)"))
    }

    @Test
    fun `bilah posisi Now Playing punya nama dan nilai waktu`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "NowPlayingScreen.kt").readText()
        assertTrue(src.contains("contentDescription = \"Posisi lagu\""))
        assertTrue(src.contains("stateDescription = seekStateText"))
        assertTrue(src.contains("seekPositionDescription("))
    }
}
