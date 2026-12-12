package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 746 — semantik Beranda + pemilih lagu (WCAG 1.3.1 judul, 4.1.2 nama/peran/nilai). Penjaga sumber. */
class HomeScreenA11yTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    @Test
    fun `judul beranda dan judul seksi adalah heading`() {
        val src = read("HomeScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertEquals(2, Regex("""semantics \{ heading\(\) \}""").findAll(src!!).count())
    }

    @Test
    fun `kartu lanjutkan satu simpul aksi dan kartu lagu punya label serta peran`() {
        val src = read("HomeScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Lanjutkan mendengarkan", role = Role.Button, onClick = onClick)"""))
        assertTrue(src.contains("""clickable(onClickLabel = "Putar lagu", role = Role.Button, onClick = onClick)"""))
        // Tombol putar di dalam kartu dikeluarkan dari pohon aksesibilitas (aksi sama dengan kartu).
        assertTrue(src.contains("Modifier.size(48.dp).clearAndSetSemantics { }"))
    }

    @Test
    fun `baris pemilih lagu berperan kotak centang dengan label sesuai status`() {
        val src = read("SongPickerSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("songRowClickLabel(selectionMode = true, isSelected = isSelected)"))
        assertTrue(src.contains("role = Role.Checkbox"))
    }
}
