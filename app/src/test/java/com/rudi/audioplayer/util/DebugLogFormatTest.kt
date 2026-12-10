package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class DebugLogFormatTest {

    private fun tt(level: Char, tag: String, msg: String) = "11-06 14:22:02.123  1234  1250 $level ${tag.padEnd(8)}: $msg"

    @Test
    fun `banjir AudioEffect command dan getParameter dibuang`() {
        assertTrue(DebugLogFormat.isNoise(tt('D', "AudioEffect", "command() cmdCode = 65536")))
        assertTrue(DebugLogFormat.isNoise(tt('V', "AudioEffect", "commandExecuted() status 0")))
        assertTrue(DebugLogFormat.isNoise(tt('V', "AudioEffect", "getParameter: param: 1, param2: 2")))
    }

    @Test
    fun `derau UI sistem dibuang`() {
        assertTrue(DebugLogFormat.isNoise(tt('D', "VRI[MainActivity]", "draw")))
        assertTrue(DebugLogFormat.isNoise(tt('D', "DecorView", "onWindowFocusChanged")))
    }

    @Test
    fun `baris bermakna tetap dipertahankan`() {
        assertFalse(DebugLogFormat.isNoise(tt('W', "AudioEffect", "setParameter(): param 3")))
        assertFalse(DebugLogFormat.isNoise(tt('E', "AndroidRuntime", "FATAL EXCEPTION: main")))
        assertFalse(DebugLogFormat.isNoise(tt('W', "EqualizerController", "attach gagal")))
        assertFalse(DebugLogFormat.isNoise(tt('D', "DecorViewX", "bukan tag derau")))
        assertFalse(DebugLogFormat.isNoise("baris tanpa timestamp logcat"))
    }

    @Test
    fun `nama berkas memakai awalan dan stempel waktu`() {
        assertEquals(
            "sonix_debug_20261107_090503.txt",
            DebugLogFormat.fileName(LocalDateTime.of(2026, 11, 7, 9, 5, 3))
        )
    }

    @Test
    fun `laporan memuat header lalu daftar isi lalu bagian bernomor`() {
        val report = DebugLogFormat.buildReport(
            header = listOf("H1", "H2"),
            sections = listOf(DebugLogFormat.Section("S1", "isi satu\n"), DebugLogFormat.Section("S2", "isi dua\n"))
        )

        assertTrue(report.startsWith("H1\nH2\n\nDAFTAR ISI"))
        assertTrue(report.contains("==== [1] S1 ====\nisi satu\n"))
        assertTrue(report.indexOf("==== [1] S1") < report.indexOf("==== [2] S2"))
    }

    @Test
    fun `bagian log diagnostik mengambil baris pertama yaitu entri terbaru`() {
        val section = DebugLogFormat.buildDiagnosticSection("baru\ntengah\nlama\n", 2)

        assertTrue(section.contains("2 dari 3 baris"))
        assertTrue(section.contains("baru\ntengah\n"))
        assertFalse(section.contains("lama"))
    }

    @Test
    fun `bagian log diagnostik kosong ditandai`() {
        val section = DebugLogFormat.buildDiagnosticSection("  \n", 10)

        assertTrue(section.contains("0 dari 0 baris"))
        assertTrue(section.contains("(kosong)"))
    }

    @Test
    fun `label tipe efek dikenal tanpa peduli huruf besar dan spasi`() {
        assertEquals("Equalizer", DebugLogFormat.effectTypeLabel("  0BED4300-DDD6-11DB-8F34-0002A5D5C51B "))
        assertEquals(DebugLogFormat.UNKNOWN_EFFECT_TYPE, DebugLogFormat.effectTypeLabel("00000000-0000-0000-0000-000000000000"))
    }

    @Test
    fun `bagian efek meringkas per tipe dan melaporkan Environmental Reverb`() {
        val effects = listOf(
            DebugLogFormat.EffectInfo("0bed4300-ddd6-11db-8f34-0002a5d5c51b", "u1", "insert", "Equalizer", "AOSP"),
            DebugLogFormat.EffectInfo("11111111-1111-1111-1111-111111111111", "u2", "insert", "Vendor FX", "ACME")
        )

        val section = DebugLogFormat.buildEffectsSection(effects, null)

        assertTrue(section.contains("2 efek"))
        assertTrue(section.contains("Equalizer x1"))
        assertTrue(section.contains("${DebugLogFormat.UNKNOWN_EFFECT_TYPE} x1"))
        assertTrue(section.contains("Environmental Reverb tersedia: TIDAK"))
    }

    @Test
    fun `bagian efek gagal dibaca memuat alasan`() {
        assertTrue(DebugLogFormat.buildEffectsSection(null, "SecurityException: x").contains("(gagal dibaca: SecurityException: x)"))
        assertTrue(DebugLogFormat.buildEffectsSection(null, null).contains("mengembalikan null"))
    }

    @Test
    fun `batas baris logcat tetap wajar agar berkas mudah dikirim`() {
        assertTrue(DebugLogFormat.MAX_LINES in 1_000..20_000)
    }
}
