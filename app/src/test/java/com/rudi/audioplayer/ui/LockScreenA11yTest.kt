package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 744 — semantik aksesibilitas layar PIN + mini player (pembaca layar, WCAG 4.1.2/4.1.3/2.5.1). */
class LockScreenA11yTest {

    // --- Logika murni ---------------------------------------------------------------------------------------------

    @Test
    fun `status PIN hanya menyebut jumlah digit`() {
        assertEquals("Belum ada digit dimasukkan", pinProgressDescription(0, 6))
        assertEquals("3 dari 6 digit", pinProgressDescription(3, 6))
        assertEquals("6 dari 6 digit", pinProgressDescription(6, 6))
    }

    @Test
    fun `status PIN tidak pernah melebihi panjang PIN atau negatif`() {
        assertEquals("6 dari 6 digit", pinProgressDescription(9, 6))
        assertEquals("Belum ada digit dimasukkan", pinProgressDescription(-2, 6))
    }

    @Test
    fun `kalimat kunci sementara tidak berubah selama satu menit penuh`() {
        // Region-hidup yang berubah tiap detik membanjiri TalkBack: nilai dalam satu "menit dibulatkan ke atas" harus sama.
        val under = (1..59).map { lockoutAnnouncement(it) }.toSet()
        assertEquals(1, under.size)
        assertTrue(under.single().contains("kurang dari satu menit"))
        assertEquals(1, (61..120).map { lockoutAnnouncement(it) }.toSet().size)
        assertTrue(lockoutAnnouncement(120).contains("2 menit"))
        assertTrue(lockoutAnnouncement(60).contains("1 menit"))
    }

    @Test
    fun `hitung mundur 5 menit hanya menghasilkan segelintir pengumuman`() {
        val distinct = (1..300).map { lockoutAnnouncement(it) }.toSet()
        assertTrue("terlalu banyak pengumuman: ${distinct.size}", distinct.size <= 6)
    }

    @Test
    fun `kunci sementara selesai tidak menyebut durasi`() {
        assertFalse(lockoutAnnouncement(0).contains("menit"))
        assertFalse(lockoutAnnouncement(-5).contains("menit"))
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    @Test
    fun `layar PIN memberi peran tombol, judul, dan pengumuman galat`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "LockScreen.kt").readText()
        assertEquals("PinKey dan RoundGlyphButton harus sama-sama Role.Button", 2, Regex("role = Role\\.Button").findAll(src).count())
        assertTrue("judul 'Masukkan PIN' harus heading()", src.contains("heading()"))
        assertTrue("galat PIN harus region-hidup", src.contains("LiveRegionMode.Assertive"))
        assertTrue("kunci sementara harus region-hidup sopan", src.contains("LiveRegionMode.Polite"))
        assertTrue("titik PIN harus punya stateDescription", src.contains("stateDescription = pinProgressDescription("))
        assertFalse("panjang PIN tak boleh kembali jadi literal 6", Regex("repeat\\(6\\)|length (<|==) 6\\b").containsMatchIn(src))
    }

    @Test
    fun `mini player punya aksi tutup tanpa gestur dan nama tombol di simpul tombol`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "MiniPlayerBar.kt").readText()
        assertTrue("swipe-dismiss butuh alternatif satu-sentuhan", src.contains("customActions = listOf(") && src.contains("\"Tutup pemutar mini\""))
        assertTrue("baris mini player harus berlabel aksi", src.contains("onClickLabel = \"Buka pemutar\""))
        assertTrue("nama Jeda/Putar harus di simpul tombol", src.contains(".semantics { contentDescription = if (uiState.isPlaying)"))
        assertFalse("ikon beranimasi tak boleh lagi membawa nama tombol", src.contains("contentDescription = if (playing)"))
    }
}
