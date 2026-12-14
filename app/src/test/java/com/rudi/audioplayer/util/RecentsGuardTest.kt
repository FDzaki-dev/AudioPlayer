package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 770 — saklar on/off "exclude from recent apps": keputusan murni [RecentsPolicy] + penjaga sumber agar saklar benar-benar
 * tersambung (store default AKTIF, sumber dipasang Application, layar Pengaturan memanggil `onEnabledChanged`, util tetap mandiri).
 */
class RecentsGuardTest {

    @Test
    fun `saklar mati selalu mengembalikan kartu, apa pun status pemutaran`() {
        listOf(true, false).forEach { active ->
            listOf(true, false).forEach { excluded ->
                assertEquals("active=$active excluded=$excluded", RecentsAction.RESTORE, RecentsPolicy.decide(false, active, excluded))
            }
        }
    }

    @Test
    fun `saklar nyala - memutar = sembunyikan, jeda saat tersembunyi = tenggang, selain itu diam`() {
        assertEquals(RecentsAction.EXCLUDE, RecentsPolicy.decide(true, true, false))
        assertEquals(RecentsAction.EXCLUDE, RecentsPolicy.decide(true, true, true))
        assertEquals(RecentsAction.GRACE, RecentsPolicy.decide(true, false, true))
        assertEquals(RecentsAction.NONE, RecentsPolicy.decide(true, false, false))
    }

    @Test
    fun `status yang diterapkan saat Activity tampil hanya bila saklar nyala`() {
        assertTrue(RecentsPolicy.effective(true, true))
        assertFalse(RecentsPolicy.effective(true, false))
        assertFalse(RecentsPolicy.effective(false, true))
        assertFalse(RecentsPolicy.effective(false, false))
    }

    private fun srcDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer").map { File(it) }.firstOrNull { it.isDirectory }

    private fun codeOnly(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { it.substringBefore("//") }

    @Test
    fun `penjaga sumber - saklar default aktif, sumber dipasang Application, Pengaturan berlaku langsung, util tetap mandiri`() {
        val dir = srcDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val store = codeOnly(File(dir, "data/PowerSavingStore.kt").readText())
        assertTrue("default AKTIF = perilaku Batch 623", store.contains("prefs.getBoolean(KEY_EXCLUDE_FROM_RECENTS, true)"))
        val app = codeOnly(File(dir, "AudioPlayerApplication.kt").readText())
        assertTrue(app.contains("RecentsGuard.configure { PowerSavingStore(it).isExcludeFromRecents() }"))
        val pages = codeOnly(File(dir, "ui/SettingsPages.kt").readText())
        assertEquals(1, Regex(Regex.escape("store.setExcludeFromRecents(it)")).findAll(pages).count())
        assertEquals(1, Regex(Regex.escape("RecentsGuard.onEnabledChanged(context, it)")).findAll(pages).count())
        assertTrue(pages.contains("store.isExcludeFromRecents()"))
        assertTrue(pages.contains("item(key = \"recents\") { RecentsFlagGroup() }"))
        val guard = codeOnly(File(dir, "util/RecentsGuard.kt").readText())
        assertFalse("util dilarang bergantung ke data (ArchUnit)", guard.contains("import com.rudi.audioplayer.data"))
        assertTrue("pemanggil lama tak berubah", guard.contains("fun onPlaybackActive(context: Context, active: Boolean)"))
        assertTrue(guard.contains("fun onSessionEnded(context: Context)"))
        assertTrue(guard.contains("fun reapply(context: Context)"))
    }
}
