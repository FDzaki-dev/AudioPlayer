package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 744 — sheet "Pengaturan Putar" + "Sleep Timer" + "Kontrol Lanjutan" dirombak jadi layout lega: model murni
 * (preset, label, grid) diuji langsung; kontrak struktur dijaga lewat pemindaian sumber (pola SheetA11yTest).
 */
class PlaybackSheetsTest {

    // ---- model murni ----

    @Test
    fun `preset kecepatan menaik memuat 1x dan pas mengisi grid dua baris`() {
        assertTrue(SPEED_PRESETS.contains(1f))
        assertEquals(SPEED_PRESETS.sorted(), SPEED_PRESETS)
        assertEquals(SPEED_PRESETS.size, SPEED_PRESETS.toSet().size)
        assertEquals(SPEED_COLUMNS * 2, SPEED_PRESETS.size)
    }

    @Test
    fun `preset sleep timer menaik dan berakhir di 60 menit`() {
        assertEquals(SLEEP_TIMER_PRESETS_MIN.sorted(), SLEEP_TIMER_PRESETS_MIN)
        assertEquals(listOf(10, 15, 30, 45, 60), SLEEP_TIMER_PRESETS_MIN)
    }

    @Test
    fun `format kecepatan tanpa nol di belakang dan tidak bergantung locale`() {
        assertEquals("1x", formatSpeed(1f))
        assertEquals("2x", formatSpeed(2f))
        assertEquals("0.5x", formatSpeed(0.5f))
        assertEquals("0.75x", formatSpeed(0.75f))
        assertEquals("1.25x", formatSpeed(1.25f))
        assertEquals("1.5x", formatSpeed(1.5f))
        assertEquals("1.1x", formatSpeed(1.1f))
        assertEquals("1x", formatSpeed(1.0000001f))
        assertEquals("1.05x", formatSpeed(1.05f))
    }

    @Test
    fun `kecepatan sama memakai toleransi dan bukan kesamaan float mentah`() {
        assertTrue(isSameSpeed(1f, 1.0000001f))
        assertTrue(isSameSpeed(1.25f, 1.2500001f))
        assertFalse(isSameSpeed(1f, 1.25f))
        assertFalse(isSameSpeed(0.75f, 0.5f))
    }

    @Test
    fun `keterangan kecepatan membedakan normal lambat dan cepat`() {
        assertEquals("Kecepatan normal", speedCaption(1f))
        assertEquals("Lebih lambat dari normal", speedCaption(0.75f))
        assertEquals("Lebih cepat dari normal", speedCaption(1.5f))
    }

    @Test
    fun `label preset sleep timer memakai jam untuk kelipatan 60 menit`() {
        assertEquals("10 menit", sleepPresetLabel(10))
        assertEquals("45 menit", sleepPresetLabel(45))
        assertEquals("1 jam", sleepPresetLabel(60))
        assertEquals("90 menit", sleepPresetLabel(90))
        assertEquals("2 jam", sleepPresetLabel(120))
    }

    @Test
    fun `keterangan transisi hanya satu dan berbeda untuk tiap mode`() {
        val gapless = transitionHint(false)
        val fade = transitionHint(true)
        assertTrue(gapless.isNotBlank() && fade.isNotBlank())
        assertNotEquals(gapless, fade)
    }

    @Test
    fun `grid membagi baris sesuai kolom dan mengisi sel kosong baris terakhir`() {
        assertEquals(listOf(3, 3), gridRows(SPEED_PRESETS, 3).map { it.size })
        assertEquals(listOf(3, 2), gridRows(SLEEP_TIMER_PRESETS_MIN, SLEEP_COLUMNS).map { it.size })
        assertEquals(0, gridFill(3, 3))
        assertEquals(1, gridFill(2, 3))
        assertEquals(0, gridFill(5, 3))
        assertTrue(gridRows(emptyList<Int>(), 3).isEmpty())
        assertEquals(listOf(listOf(1), listOf(2)), gridRows(listOf(1, 2), 0))
    }

    // ---- penjaga sumber ----

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    @Test
    fun `dialog pemutaran jadi sheet dengan tanda tangan yang sama dan hanya rating tetap AlertDialog`() {
        val src = read("NowPlayingDialogs.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("internal fun SleepTimerDialog("))
        assertTrue(src.contains("internal fun SpeedDialog("))
        listOf("currentSpeed: Float", "crossfadeEnabled: Boolean", "audiobookModeEnabled: Boolean",
            "onToggleCrossfade: (Boolean) -> Unit", "onToggleAudiobookMode: (Boolean) -> Unit",
            "sleepTimerRemaining: StateFlow<Long?>", "onCancelTimer: () -> Unit").forEach {
            assertTrue("parameter hilang: $it", src.contains(it))
        }
        assertEquals("hanya RatingDialog yang masih AlertDialog", 1, Regex("""AlertDialog\(""").findAll(src).count())
        assertEquals(2, Regex("""PlaybackSheetFrame\(""").findAll(src).count())
        assertFalse(src.contains("PowerSavingStore"))
        assertFalse(src.contains("PowerSaving"))
    }

    @Test
    fun `saklar eksperimen pindah ke Developer dan semuanya masih tersambung ke PowerSavingStore`() {
        val pages = read("SettingsPages.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", pages != null)
        listOf("store.setDynamicScheduling(it)", "store.setAudioOffload(it)",
            "store.setDuckOnTransientFocus(it)", "store.setHighRefresh(it)").forEach {
            assertEquals("$it harus tepat satu kali", 1, Regex(Regex.escape(it)).findAll(pages!!).count())
        }
        listOf("store.isDynamicScheduling()", "store.isAudioOffload()",
            "store.isDuckOnTransientFocus()", "store.isHighRefresh()").forEach {
            assertTrue("nilai awal hilang: $it", pages!!.contains(it))
        }
        assertTrue(pages!!.contains("item(key = \"exp_power\") { PowerFlagsGroup() }"))
        assertTrue(pages.contains("item(key = \"exp_focus_display\") { FocusDisplayFlagsGroup() }"))
    }

    @Test
    fun `kontrol lanjutan memakai kartu berkelompok tanpa baris rapat bergaris pemisah lama`() {
        val src = read("AdvancedControlsSheet.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertEquals(3, Regex("""(?m)^\s+SettingsGroup[ (]""").findAll(src!!).count())
        assertFalse(src.contains("HorizontalDivider("))
        assertFalse(src.contains("fun AdvancedControlRow("))
        assertFalse(src.contains("fun AdvancedControlsSectionHeader("))
        // Semua pintu lama tetap ada: 4 ubin + 5 baris navigasi + Stop Pemutaran.
        assertEquals(6, Regex("""SettingsNavRow\(""").findAll(src).count())
        assertEquals(4, Regex("""(?m)^\s+UtilityTile\(""").findAll(src).count())
        listOf("onOpenQueue", "onOpenSleepTimer", "onOpenSpeed", "onOpenAbRepeatBookmark", "onOpenEqualizer",
            "onOpenVisualizer", "onOpenLyrics", "onOpenSongInfoEdit", "onOpenRingtoneCutter", "onStopPlayback").forEach {
            assertTrue("aksi hilang: $it", src.contains("onClick = $it"))
        }
        assertTrue(src.contains("showChevron = false")) // Stop = aksi, bukan pintu
    }

    @Test
    fun `kerangka sheet pemutaran memakai pola sheet diam dengan handle fungsional dan target sentuh 48dp`() {
        val src = read("PlaybackSheets.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("sheetGesturesEnabled = false"))
        assertTrue(src.contains("SheetDragHandle(onDismiss = closeSheet)"))
        assertTrue(src.contains("semantics { heading() }"))
        assertTrue(src.contains("role = Role.RadioButton"))
        assertTrue(src.contains("defaultMinSize(minHeight = 48.dp)"))
    }
}
