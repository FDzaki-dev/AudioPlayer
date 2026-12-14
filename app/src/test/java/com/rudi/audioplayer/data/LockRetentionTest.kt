package com.rudi.audioplayer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 771 — retensi kunci aplikasi (Langsung / 30 detik / 1 / 5 / 15 menit): kebijakan murni [LockRetentionPolicy] + penjaga
 * sumber agar MainActivity, AppLockStore, dan layar Pengaturan benar-benar tersambung (default Langsung = perilaku lama).
 */
class LockRetentionTest {

    @Test
    fun `kunci penyimpanan unik, bolak-balik utuh, nilai tak dikenal = Langsung`() {
        assertEquals(LockRetention.entries.size, LockRetention.entries.map { it.key }.toSet().size)
        LockRetention.entries.forEach { assertEquals(it, LockRetention.fromKey(it.key)) }
        assertEquals(LockRetention.INSTANT, LockRetention.fromKey(null))
        assertEquals(LockRetention.INSTANT, LockRetention.fromKey(""))
        assertEquals(LockRetention.INSTANT, LockRetention.fromKey("999m"))
    }

    @Test
    fun `urutan pilihan naik dari Langsung (0) dan semua durasi positif setelahnya`() {
        val millis = LockRetention.entries.map { it.millis }
        assertEquals(LockRetention.INSTANT, LockRetention.entries.first())
        assertEquals(0L, millis.first())
        assertEquals(millis.sorted(), millis)
        assertTrue(millis.drop(1).all { it > 0L })
    }

    @Test
    fun `Langsung selalu mengunci, berapa pun lama di luar`() {
        listOf(0L, 1L, 29_000L, 3_600_000L).forEach { away ->
            assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.INSTANT, 1_000L, 1_000L + away))
        }
    }

    @Test
    fun `retensi - kunci tepat saat batas tercapai, belum sebelumnya`() {
        val start = 5_000L
        assertFalse(LockRetentionPolicy.shouldRelock(LockRetention.SECONDS_30, start, start + 29_999L))
        assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.SECONDS_30, start, start + 30_000L))
        assertFalse(LockRetentionPolicy.shouldRelock(LockRetention.MINUTES_5, start, start + 299_999L))
        assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.MINUTES_5, start, start + 300_000L))
        assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.MINUTES_15, start, start + 5_000_000L))
    }

    @Test
    fun `tanpa catatan waktu atau jam mundur (mis reboot) = kunci`() {
        assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.MINUTES_15, -1L, 10_000L))
        assertTrue(LockRetentionPolicy.shouldRelock(LockRetention.MINUTES_15, 900_000L, 1_000L))
    }

    private fun srcDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer").map { File(it) }.firstOrNull { it.isDirectory }

    private fun codeOnly(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { it.substringBefore("//") }

    @Test
    fun `penjaga sumber - retensi tersambung di MainActivity, AppLockStore, dan Pengaturan`() {
        val dir = srcDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val main = codeOnly(File(dir, "MainActivity.kt").readText())
        assertTrue("evaluasi hanya bila ada catatan waktu (rotasi tak boleh mengunci)", main.contains("if (isUnlocked && backgroundedAtMs >= 0L)"))
        assertTrue(main.contains("LockRetentionPolicy.shouldRelock("))
        assertTrue("waktu monotonik, bukan jam dinding", main.contains("SystemClock.elapsedRealtime()"))
        assertTrue(main.contains("lockRetention() == LockRetention.INSTANT"))
        assertTrue(main.contains("outState.putLong(STATE_BACKGROUNDED_AT, backgroundedAtMs)"))
        assertTrue(main.contains("savedInstanceState?.getLong(STATE_BACKGROUNDED_AT, -1L)"))
        val store = codeOnly(File(dir, "data/AppLockStore.kt").readText())
        assertTrue("default Langsung", store.contains("LockRetention.fromKey(prefs.getString(KEY_RETENTION, null))"))
        assertTrue("menonaktifkan kunci mengembalikan retensi ke default", store.contains(".remove(KEY_RETENTION)"))
        val sections = codeOnly(File(dir, "ui/SettingsSections.kt").readText())
        assertEquals(1, Regex(Regex.escape("appLockStore.setLockRetention(option)")).findAll(sections).count())
        assertTrue(sections.contains("title = \"Kunci Otomatis\""))
    }
}
