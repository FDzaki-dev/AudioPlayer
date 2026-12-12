package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 757 — kerangka sheet Kontrol Lanjutan: penuh, tak gampang tertutup, tanpa pantulan (laporan user + video layar).
 * Penjaga sumber (pola `PlaybackSheetsTest`).
 */
class AdvancedSheetFrameTest {

    private fun src(): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }
            ?.let { File(it, "AdvancedControlsSheet.kt").readText() }

    @Test
    fun `gestur sheet mati dan penutupan lewat handle di dalam panel kaca`() {
        val s = src()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", s != null)
        assertTrue(s!!.contains("sheetGesturesEnabled = false"))
        assertTrue(s.contains("dragHandle = null"))
        assertTrue(s.contains("SheetDragHandle(onDismiss = closeSheet)"))
        // Handle + judul di LUAR area bergulir; hanya daftar kontrol yang bergulir.
        val handle = s.indexOf("SheetDragHandle(onDismiss = closeSheet)")
        val title = s.indexOf("\"Kontrol Lanjutan\"")
        val scroll = s.indexOf(".verticalScroll(rememberScrollState())")
        assertTrue(handle in 0 until title)
        assertTrue(title in 0 until scroll)
        // Panel mengisi tinggi sheet dan memakai kaca (tanpa bayangan luar, tak terlihat di dalam sheet).
        assertTrue(s.contains(".fillMaxHeight()"))
        assertTrue(s.contains(".frostedGlass(outerShadow = false)"))
    }

    @Test
    fun `tanpa efek regang overscroll dan probe osilasi lama dicabut`() {
        val s = src()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", s != null)
        assertTrue(s!!.contains("LocalOverscrollFactory provides null"))
        assertFalse(s.contains("SheetProbe"))
        assertFalse(s.contains("snapshotFlow"))
        assertFalse(s.contains("onSizeChanged"))
        assertEquals(1, Regex("""rememberModalBottomSheetState\(""").findAll(s).count())
    }

    @Test
    fun `tutup dengan animasi sekali saja dan onDismiss tidak dipanggil dobel`() {
        val s = src()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", s != null)
        assertTrue(s!!.contains("if (!closing)"))
        assertTrue(s.contains("scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }"))
    }
}
