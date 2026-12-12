package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/** Batch 747 — semantik Equalizer + Antrean + keadaan memuat Beranda (WCAG 4.1.2 nama/peran/nilai, 4.1.3 pesan status). */
class EqQueueA11yTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    @Test
    fun `nama band equalizer memuat frekuensi`() {
        assertEquals("Pita 60 Hz", eqBandName("60 Hz"))
        assertEquals("Pita 3.5 kHz", eqBandName("3.5 kHz"))
    }

    @Test
    fun `nilai band dibacakan dalam desibel bertanda`() {
        assertEquals("+3.5 desibel", eqBandStateDescription(350, Locale.US))
        assertEquals("-12.0 desibel", eqBandStateDescription(-1200, Locale.US))
        assertEquals("0 desibel", eqBandStateDescription(0, Locale.US))
    }

    @Test
    fun `pemisah desimal mengikuti locale`() {
        assertEquals("+3,5 desibel", eqBandStateDescription(350, Locale.forLanguageTag("id-ID")))
    }

    @Test
    fun `slider band bernama dan bernilai serta label visual disembunyikan`() {
        val src = read("EqualizerSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("contentDescription = eqBandName(formatFrequency(band.frequencyHz))"))
        assertTrue(src.contains("stateDescription = eqBandStateDescription(band.levelMillibel.toInt(), locale)"))
        assertTrue(src.contains("Modifier.fillMaxWidth().clearAndSetSemantics { }"))
    }

    @Test
    fun `saklar equalizer bernama judul adalah heading dan galat kontrol diumumkan`() {
        val src = read("EqualizerSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""contentDescription = "Nyalakan equalizer""""))
        assertTrue(src.contains("Modifier.weight(1f).semantics { heading() }"))
        assertTrue(src.contains("liveRegion = LiveRegionMode.Polite"))
    }

    @Test
    fun `baris antrean punya label aksi peran dan status diputar tanpa dobel ikon`() {
        val src = read("QueueSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("""clickable(onClickLabel = "Putar lagu ini", role = Role.Button, onClick = onClick)"""))
        assertTrue(src.contains("songRowStateDescription(isPlaying, selectionMode = false, isSelected = false)"))
        assertTrue(Regex("""Icons\.Default\.GraphicEq,\s*(//[^\n]*\n\s*)*contentDescription = null""").containsMatchIn(src))
    }

    @Test
    fun `keadaan memuat beranda diumumkan sekali`() {
        val src = read("HomeScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("HomeShimmerSection(announce = true)"))
        assertTrue(src.contains("HomeShimmerSection(announce = false)"))
        assertTrue(src.contains("""contentDescription = "Memuat lagu""""))
    }
}
