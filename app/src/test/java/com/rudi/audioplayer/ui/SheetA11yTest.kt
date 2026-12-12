package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Batch 748 — semantik sheet/dialog sisa: saklar bernama, slider bernama + nilai, peran tombol, heading (WCAG 4.1.2, 1.3.1). */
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
        // Mode Audiobook + PowerSavingRow: baris `toggleable(role = Role.Switch)`, `Switch` sendiri tak lagi menangani ketukan.
        assertEquals(2, Regex("""role = Role\.Switch""").findAll(src!!).count())
        assertTrue(src.contains("Switch(checked = audiobookModeEnabled, onCheckedChange = null)"))
        assertTrue(src.contains("Switch(checked = checked, onCheckedChange = null)"))
        assertTrue(src.contains("onValueChange = onToggleAudiobookMode"))
        assertTrue(src.contains("onValueChange = onCheckedChange"))
    }

    @Test
    fun `kontrol lanjutan punya slider volume bernama peran tombol dan heading`() {
        val src = read("AdvancedControlsSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""contentDescription = "Volume""""))
        assertTrue(src.contains("""stateDescription = "${'$'}{(volume * 100f).roundToInt()} persen""""))
        assertTrue(src.contains(".clickable(role = Role.Button, onClick = onClick)"))
        assertTrue(src.contains("semantics { heading() }"))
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
}
