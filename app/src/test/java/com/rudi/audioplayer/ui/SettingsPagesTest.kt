package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.ui.theme.colorsFor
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
        assertEquals(
            setOf(ThemeIdentity.CALM_RETRO, ThemeIdentity.AURORA, ThemeIdentity.SPACE, ThemeIdentity.SYNTHWAVE),
            dark
        )
    }

    @Test
    fun `deskripsi tema selalu gelap memang menyebut selalu gelap`() {
        // Penjaga: bila tema baru ditambah/diubah, `alwaysDark` dan deskripsinya tak boleh berselisih diam-diam.
        ThemeIdentity.entries.forEach { identity ->
            assertEquals(identity.name, identity.description.contains("selalu gelap"), identity.alwaysDark)
        }
    }

    @Test
    fun `Klein Brutalist otonom di kedua mode - tidak terkunci, deskripsi, tagline, dan catatan mode selaras`() {
        // Batch 760 — mode gelap diadopsi: tak ada lagi tema `selalu terang`, dan Klein tidak termasuk tema terkunci gelap.
        ThemeIdentity.entries.forEach { identity ->
            assertFalse(identity.name, identity.description.contains("selalu terang"))
        }
        assertFalse(ThemeIdentity.ULTRAMARINE.alwaysDark)
        assertFalse(ThemeIdentity.ULTRAMARINE.description.contains("selalu gelap"))
        assertEquals("Terang & gelap", themeTagline(ThemeIdentity.ULTRAMARINE))
        assertEquals("Berlaku untuk tema yang sedang dipilih.", themeModeFootnote(ThemeIdentity.ULTRAMARINE))
    }

    @Test
    fun `ringkasan tema memuat nama tema dan mode, tema gelap permanen mengabaikan mode`() {
        assertEquals("Apple · Terang", themeSummary(ThemeIdentity.APPLE, ThemeMode.LIGHT))
        assertEquals("Quiet Luxury · Ikuti Sistem", themeSummary(ThemeIdentity.SKEU_DARK_LITE, ThemeMode.SYSTEM))
        assertEquals("Space · Selalu gelap", themeSummary(ThemeIdentity.SPACE, ThemeMode.LIGHT))
        assertEquals("Klein Brutalist · Terang", themeSummary(ThemeIdentity.ULTRAMARINE, ThemeMode.LIGHT))
        assertEquals("Klein Brutalist · Gelap", themeSummary(ThemeIdentity.ULTRAMARINE, ThemeMode.DARK))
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

    @Test
    fun `panel engine kembali ke dashboard perizinan dan ringkasan izin benar`() {
        assertEquals(SettingsPage.PERMISSIONS, SettingsPage.ENGINE.parent)
        assertEquals(SettingsPage.PRIVACY, SettingsPage.PERMISSIONS.parent)
        // Hub utama hanya punya tiga kategori; tiap halaman lain berujung ke salah satunya.
        assertEquals(
            listOf(SettingsPage.PERSONAL, SettingsPage.PRIVACY, SettingsPage.MORE),
            SettingsPage.entries.filter { it != SettingsPage.HUB && it.parent == SettingsPage.HUB }
        )
        val items = listOf(PermissionStatus("a.b.RECORD_AUDIO", true), PermissionStatus("a.b.DUMP", false))
        assertEquals("1 dari 2 izin aktif", permissionSummary(items))
        assertEquals("Record audio", permissionLabel(items.first().name))
        assertEquals("1.5 MB", formatBytes(1_572_864L))
    }

    @Test
    fun `vonis panel engine diringkas tanpa menghitung baris info`() {
        assertEquals("2 LULUS, 1 GAGAL", verdictSummary(listOf(true, false, null, true)))
        assertEquals("INFO", verdictLabel(null))
        assertEquals("512 KB", formatBytes(524_288L))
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
    fun `tombol kembali sistem ditangani hanya di sub-halaman tab aktif`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val screen = File(dir, "SettingsScreen.kt").readText()
        // Batch 853 — pager menjaga halaman tetangga tetap tersusun: handler wajib mati di tab non-aktif.
        assertTrue(screen.contains("BackHandler(enabled = page != SettingsPage.HUB && LocalTabPageActive.current)"))
    }

    // --- Batch 758/759 — tema kunci `ultramarine` (kini Neo-Brutalist Klein) ---------------------------------------

    @Test
    fun `aksen primary tiap identitas unik di kedua mode - dasar penanda isXTheme`() {
        val owner = mutableMapOf<ULong, ThemeIdentity>()
        ThemeIdentity.entries.forEach { id ->
            listOf(true, false).forEach { dark ->
                val key = colorsFor(id, dark).primary.value
                val prev = owner.put(key, id)
                assertTrue("primary ${id.name} bentrok dengan ${prev?.name}", prev == null || prev == id)
            }
        }
    }

    // Sama pola `DecorBudgetTest`: kata terlarang di KOMENTAR (penjelasan anggaran GPU) tak dihitung, hanya kode.
    private fun codeOnly(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }

    private fun projectRoot(): File? =
        listOf(".", "app/..", "..").map { File(it) }.firstOrNull { File(it, "app/src/main/res").isDirectory }

    @Test
    fun `penjaga sumber - Klein terpasang di tema, latar, panel, bilah sistem, dan Scaffold`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val theme = File(dir, "theme/Theme.kt").readText()
        assertTrue(theme.contains("ThemeIdentity.ULTRAMARINE -> UltramarineShapes"))
        // Batch 761 — penjaga lama `ULTRAMARINE -> UltramarineColors` dicabut: Batch 760 mengganti pemetaan itu menjadi
        // `if (isDark) UltramarineDarkColors else UltramarineColors` (CI run 734 gagal tepat di baris itu); bentuk baru dijaga di bawah.
        // Batch 760 — gelap: skema sendiri per mode, tanpa pengecualian ULTRAMARINE pada sinyal `isDark`.
        assertTrue(theme.contains("ThemeIdentity.ULTRAMARINE -> if (isDark) UltramarineDarkColors else UltramarineColors"))
        assertFalse(theme.contains("identity != ThemeIdentity.ULTRAMARINE"))
        assertTrue(theme.contains("primary == UltramarineAccent || primary == UltramarineDarkAccent"))
        val main = File(dir!!.parentFile, "MainActivity.kt").readText()
        assertTrue(main.contains("if (appThemeIdentity == ThemeIdentity.ULTRAMARINE) UltramarineWellBackdrop()"))
        assertTrue(main.contains("containerColor = Color.Transparent,"))
        assertFalse(main.contains("lightBars = appThemeIdentity == ThemeIdentity.ULTRAMARINE"))
        assertTrue(main.contains("val lightBars = !isDarkTheme && appThemeIdentity != ThemeIdentity.SPACE"))
        val glass = File(dir, "theme/BlurUtils.kt").readText()
        assertTrue(glass.contains("Modifier.brutalShadow("))
        assertTrue(glass.contains("isUltramarine -> SolidColor(if (isDark) UltramarineDarkIce else UltramarineInk)"))
        assertTrue(glass.contains("Modifier.brutalShadow(shape, UltramarineDarkKlein, BrutalShadowOffsetDark)"))
    }

    @Test
    fun `penjaga sumber - gambar latar Klein ada, ringan, dan statis`() {
        val dir = sourceDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val root = projectRoot()
        assumeTrue("Dilewati: akar proyek tak ditemukan (cwd=" + File("").absolutePath + ")", root != null)
        // Batch 760 — dua gambar (terang + gelap), anggaran sama: tiap satu penuh layar dan harus tetap kecil.
        listOf("bg_klein_brutalist.webp", "bg_klein_brutalist_dark.webp").forEach { name ->
            val image = File(root, "app/src/main/res/drawable-nodpi/$name")
            assertTrue("Gambar latar hilang: ${image.path}", image.isFile)
            // Anggaran: naik di atas 300 KB = tinjau ulang (memori + waktu dekode).
            assertTrue("Gambar latar terlalu besar: $name ${image.length()} byte", image.length() in 1_000..300_000)
        }
        val src = codeOnly(File(dir, "theme/UltramarineWell.kt").readText())
        assertTrue(src.contains("CompositingStrategy.Offscreen"))
        assertTrue(src.contains("R.drawable.bg_klein_brutalist"))
        assertTrue(src.contains("R.drawable.bg_klein_brutalist_dark"))
        assertTrue(src.contains("LocalIsDarkTheme.current"))
        listOf(".blur(", "RenderEffect", "BlurEffect(", "infiniteRepeatable(", "rememberInfiniteTransition(", "withFrameNanos").forEach { banned ->
            assertFalse("UltramarineWell.kt memakai $banned (melanggar anggaran GPU Batch 740)", src.contains(banned))
        }
    }
}
