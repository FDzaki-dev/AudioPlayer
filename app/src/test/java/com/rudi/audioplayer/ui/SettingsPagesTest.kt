package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 742 — logika murni layar Pengaturan baru (hub + sub-halaman) + penjaga sumber agar tiap halaman benar-benar
 * terpasang di perute `SettingsScreen` dan tiap sheet lama masih punya pintu masuk.
 */
class SettingsPagesTest {

    @Test
    fun `tema yang selalu gelap = Calm Retro, Aurora, Space saja`() {
        val dark = ThemeIdentity.entries.filter { it.alwaysDark }.toSet()
        assertEquals(setOf(ThemeIdentity.CALM_RETRO, ThemeIdentity.AURORA, ThemeIdentity.SPACE), dark)
    }

    @Test
    fun `deskripsi tema selalu gelap memang menyebut selalu gelap`() {
        // Penjaga: bila tema baru ditambah/diubah, `alwaysDark` dan deskripsinya tak boleh berselisih diam-diam.
        ThemeIdentity.entries.forEach { identity ->
            assertEquals(identity.name, identity.description.contains("selalu gelap"), identity.alwaysDark)
        }
    }

    @Test
    fun `ringkasan tema memuat nama tema dan mode, tema gelap permanen mengabaikan mode`() {
        assertEquals("Apple · Terang", themeSummary(ThemeIdentity.APPLE, ThemeMode.LIGHT))
        assertEquals("Neumorphism · Ikuti Sistem", themeSummary(ThemeIdentity.SKEU_DARK_LITE, ThemeMode.SYSTEM))
        assertEquals("Space · Selalu gelap", themeSummary(ThemeIdentity.SPACE, ThemeMode.LIGHT))
    }

    @Test
    fun `tagline tile tema mengikuti kunci gelap`() {
        assertEquals("Selalu gelap", themeTagline(ThemeIdentity.AURORA))
        assertEquals("Terang & gelap", themeTagline(ThemeIdentity.TACTILE))
    }

    @Test
    fun `catatan kaki mode menjelaskan tema gelap permanen`() {
        assertTrue(themeModeFootnote(ThemeIdentity.CALM_RETRO).contains("selalu tampil gelap"))
        assertFalse(themeModeFootnote(ThemeIdentity.APPLE).contains("selalu"))
    }

    @Test
    fun `ringkasan pemutaran menghitung fitur aktif`() {
        assertEquals("Semua nonaktif", playbackSummary(0))
        assertEquals("1 dari 4 aktif", playbackSummary(1))
        assertEquals("3 dari 4 aktif", playbackSummary(3))
        assertEquals("Semua aktif", playbackSummary(4))
        assertEquals("Semua nonaktif", playbackSummary(-1))
    }

    @Test
    fun `ringkasan keamanan hanya menyebut sidik jari bila kunci aktif dan sensor ada`() {
        assertEquals("Kunci PIN nonaktif", securitySummary(lockEnabled = false, biometricEnabled = true, biometricAvailable = true))
        assertEquals("Kunci PIN aktif", securitySummary(lockEnabled = true, biometricEnabled = false, biometricAvailable = true))
        assertEquals("Kunci PIN aktif", securitySummary(lockEnabled = true, biometricEnabled = true, biometricAvailable = false))
        assertEquals("Kunci PIN + sidik jari aktif", securitySummary(lockEnabled = true, biometricEnabled = true, biometricAvailable = true))
    }

    @Test
    fun `halaman hub di urutan pertama dan judul tiap halaman unik`() {
        assertEquals(SettingsPage.HUB, SettingsPage.entries.first())
        val titles = SettingsPage.entries.map { it.title }
        assertEquals(titles.size, titles.toSet().size)
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    @Test
    fun `setiap halaman terpasang di perute SettingsScreen`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val screen = File(dir, "SettingsScreen.kt").readText()
        SettingsPage.entries.forEach { page ->
            assertTrue("SettingsScreen.kt tidak merute SettingsPage.${page.name}", screen.contains("SettingsPage.${page.name} ->"))
        }
    }

    @Test
    fun `semua sheet dan dialog lama masih punya pintu masuk`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val screen = File(dir, "SettingsScreen.kt").readText()
        listOf(
            "SignatureMatcherSheet(",
            "DiagnosticLogSheet(",
            "BackupRestoreSheet(",
            "UpdateCheckSheet(",
            "DuplicateFinderSheet(",
            "VaultSheet(",
            "clearCache()"
        ).forEach { call ->
            assertTrue("SettingsScreen.kt kehilangan $call", screen.contains(call))
        }
        listOf(
            "showSignatureMatcher = true",
            "showDiagnosticLog = true",
            "showBackupRestore = true",
            "showUpdateCheck = true",
            "showDuplicateFinder = true",
            "showVault = true",
            "showClearLyricsCacheConfirm = true"
        ).forEach { trigger ->
            assertTrue("Tak ada pemicu \"$trigger\" di SettingsScreen.kt", screen.contains(trigger))
        }
    }

    @Test
    fun `tombol kembali sistem ditangani hanya di sub-halaman`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val screen = File(dir, "SettingsScreen.kt").readText()
        assertTrue(screen.contains("BackHandler(enabled = page != SettingsPage.HUB)"))
    }
}
