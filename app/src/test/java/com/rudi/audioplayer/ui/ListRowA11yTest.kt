package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 751 — baris/chip ketuk tanpa peran: chip tab Library (status dipilih), baris pencarian/album/playlist pintar/dialog playlist (label aksi + peran tombol). */
class ListRowA11yTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    /** `.clickable { ... }` polos (tanpa label aksi/peran); tanda `(` setelah `clickable` = bentuk berparameter. */
    private fun plainClickables(src: String): Int = Regex("""clickable \{""").findAll(src).count()

    @Test
    fun `chip tab library adalah tab terpilih dan chip lainnya adalah tombol berstatus`() {
        val src = read("LibrarySearch.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertEquals(1, Regex("""selectable\(selected = selected, role = Role\.Tab""").findAll(src!!).count())
        assertTrue(src.contains("""semantics { if (moreSelected) stateDescription = "Dipilih" }"""))
        assertTrue(src.contains("""clickable(onClickLabel = "Buka tab lainnya", role = Role.Button)"""))
    }

    @Test
    fun `baris pencarian punya label aksi dan peran tombol`() {
        val src = read("LibrarySearch.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Cari ulang", role = Role.Button)"""))
        assertTrue(src.contains("""clickable(onClickLabel = "Buka artis", role = Role.Button)"""))
        assertTrue(src.contains("""clickable(onClickLabel = "Buka album", role = Role.Button)"""))
        assertEquals(0, plainClickables(src))
    }

    @Test
    fun `daftar album dan baris lagu album punya label aksi dan peran tombol`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Buka album", role = Role.Button)"""))
        assertTrue(src.contains("onClickLabel = songRowClickLabel(selectionMode = false, isSelected = false), role = Role.Button"))
        assertEquals(0, plainClickables(src))
    }

    @Test
    fun `playlist pintar dan dialog tambah ke playlist punya label aksi dan peran tombol`() {
        val smart = read("SmartPlaylistScreen.kt")
        val playlist = read("PlaylistScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", smart != null && playlist != null)
        assertTrue(smart!!.contains("""clickable(onClickLabel = "Buka playlist pintar", role = Role.Button)"""))
        assertTrue(smart.contains("onClickLabel = songRowClickLabel(selectionMode = false, isSelected = false),"))
        assertTrue(smart.contains("import androidx.compose.ui.semantics.Role"))
        assertEquals(0, plainClickables(smart))
        assertTrue(playlist!!.contains("""clickable(onClickLabel = "Tambahkan ke playlist ini", role = Role.Button)"""))
    }

    @Test
    fun `baris kandidat vault punya label aksi dan peran tombol`() {
        val src = read("VaultSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Tambahkan ke vault", role = Role.Button)"""))
        assertEquals(0, plainClickables(src))
    }

    @Test
    fun `tidak ada clickable polos tersisa di seluruh ui`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val offenders = dir!!.walkTopDown().filter { it.isFile && it.extension == "kt" }.mapNotNull { f ->
            val code = f.readText()
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .lines().joinToString("\n") { l -> l.substringBefore("//") }
            val n = Regex("""[cC]lickable \{""").findAll(code).count() + Regex("""clickable\(\) \{""").findAll(code).count()
            if (n > 0) "${f.name} ($n)" else null
        }.toList()
        assertTrue("clickable polos (tanpa onClickLabel/role) terdeteksi: $offenders", offenders.isEmpty())
    }
}
