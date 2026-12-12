package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 748/750 — semantik sheet/dialog: saklar/kotak centang bernama, slider bernama + nilai, peran tombol, heading (WCAG 4.1.2, 1.3.1). */
class SheetA11yTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    @Test
    fun `baris saklar dialog pemutaran adalah satu saklar bernama`() {
        val src = read("NowPlayingDialogs.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        // Batch 744: Mode Audiobook memakai `SettingsSwitchRow` (komponen bersama): baris `toggleable(role = Role.Switch)`,
        // `Switch` sendiri tak menangani ketukan. Saklar eksperimen pindah ke Pengaturan > Developer (juga SettingsSwitchRow).
        assertTrue(src!!.contains("SettingsSwitchRow("))
        assertTrue(src.contains("onCheckedChange = onToggleAudiobookMode"))
        assertFalse("tak boleh ada Switch mentah (tanpa nama) di dialog pemutaran", src.contains("Switch(checked"))
        val comp = read("SettingsComponents.kt")
        assertTrue(comp!!.contains("role = Role.Switch"))
        assertTrue(comp.contains("Switch(checked = checked, onCheckedChange = null)"))
        val pages = read("SettingsPages.kt")
        assertEquals(4, Regex("""SettingsSwitchRow\(\s+icon = Icons\.(AutoMirrored\.Filled|Default)\.(Schedule|Memory|VolumeDown|Speed)""").findAll(pages!!).count())
    }

    @Test
    fun `kontrol lanjutan punya slider volume bernama peran tombol dan heading`() {
        val src = read("AdvancedControlsSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""contentDescription = "Volume""""))
        assertTrue(src.contains("""stateDescription = "${'$'}{(volume * 100f).roundToInt()} persen""""))
        // Batch 744: baris = `SettingsNavRow` (komponen bersama; peran tombol ada di `settingsPressable`), judul sheet = heading.
        assertTrue(src.contains("SettingsNavRow("))
        assertTrue(src.contains("semantics { heading() }"))
        assertTrue(read("SettingsComponents.kt")!!.contains("role = Role.Button"))
    }

    @Test
    fun `visualizer punya judul heading dan saklar bernama`() {
        val src = read("VisualizerSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("Modifier.weight(1f).semantics { heading() }"))
        assertTrue(src.contains("""contentDescription = "Nyalakan visualizer""""))
    }

    @Test
    fun `pemotong nada dering punya dua slider bernama dengan nilai waktu dan label visual disembunyikan`() {
        val src = read("RingtoneCutterSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""contentDescription = "Titik awal potongan""""))
        assertTrue(src.contains("""contentDescription = "Titik akhir potongan""""))
        assertTrue(src.contains("stateDescription = a11yDuration(range.startMs)"))
        assertTrue(src.contains("stateDescription = a11yDuration(range.endMs)"))
        assertEquals(2, Regex("""Modifier\.clearAndSetSemantics \{ \}""").findAll(src).count())
    }

    @Test
    fun `kelola perpustakaan punya baris folder satu saklar bernama dan tombol hapus menyebut folder`() {
        val src = read("FolderManagerSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("value = !folder.excluded,"))
        assertTrue(src.contains("onValueChange = { checked -> onToggleFolder(folder.path, !checked) },"))
        assertTrue(src.contains("role = Role.Switch"))
        assertTrue(src.contains("Switch(checked = !folder.excluded, onCheckedChange = null)"))
        assertTrue(src.contains("""contentDescription = "Hapus folder tambahan ${'$'}{folder.displayName}""""))
        assertTrue(src.contains("semantics { heading() }"))
    }

    @Test
    fun `deteksi duplikat punya baris satu kotak centang bernama heading dan indikator memuat bernama`() {
        val src = read("DuplicateFinderSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains(".toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox)"))
        assertTrue(src.contains("Checkbox(checked = checked, onCheckedChange = null)"))
        assertEquals(2, Regex("""semantics \{ heading\(\) \}""").findAll(src).count())
        assertTrue(src.contains("""contentDescription = "Memindai file duplikat""""))
        // `clickable` tak lagi dipakai: impor tak terpakai ditolak detekt/lint
        assertTrue(!src.contains("import androidx.compose.foundation.clickable"))
        assertTrue(!src.contains(".clickable"))
    }

    @Test
    fun `vault punya saklar sidik jari satu saklar bernama dan tombol keluarkan menyebut lagu`() {
        val src = read("VaultSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains(".toggleable(value = biometricEnabled, onValueChange = onToggleBiometric, role = Role.Switch)"))
        assertTrue(src.contains("Switch(checked = biometricEnabled, onCheckedChange = null)"))
        assertTrue(src.contains("""contentDescription = "Keluarkan ${'$'}{song.title} dari vault""""))
    }

    @Test
    fun `baris bookmark ab repeat punya label aksi dan peran tombol`() {
        val src = read("ABRepeatBookmarkSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Lompat ke bookmark", role = Role.Button, onClick = onJump)"""))
        assertTrue(src.contains("import androidx.compose.ui.semantics.Role"))
    }
}
