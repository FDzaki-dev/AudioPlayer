package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/**
 * Batch 774 — header detail playlist (adaptasi `DiscoverWeeklyScreen.kt`): ringkasan durasi, antrean putar/acak, daftar aksi,
 * angka panduan, dan penjaga sumber (tanpa warna Spotify hard-coded, tanpa clickable polos, kedua layar memakai header yang sama).
 */
class PlaylistHeaderTest {

    private fun sourceDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }

    private fun read(name: String): String? = sourceDir()?.let { File(it, name).readText() }

    @Test
    fun `durasi total menjumlah dan menganggap nilai negatif nol`() {
        assertEquals(0L, playlistTotalDurationMs(emptyList()))
        assertEquals(600_000L, playlistTotalDurationMs(listOf(180_000L, 420_000L)))
        assertEquals(60_000L, playlistTotalDurationMs(listOf(60_000L, -5_000L)))
    }

    @Test
    fun `label durasi dibulatkan ke bawah per satuan`() {
        assertEquals("0 dtk", playlistDurationLabel(0L))
        assertEquals("45 dtk", playlistDurationLabel(45_999L))
        assertEquals("1 mnt", playlistDurationLabel(60_000L))
        assertEquals("59 mnt", playlistDurationLabel(3_599_000L))
        assertEquals("1 jam", playlistDurationLabel(3_600_000L))
        assertEquals("1 jam 15 mnt", playlistDurationLabel(4_500_000L))
        assertEquals("0 dtk", playlistDurationLabel(-1L))
    }

    @Test
    fun `ringkasan memuat jumlah lagu dan durasi hanya bila ada`() {
        assertEquals("0 lagu", playlistSummary(0, 0L))
        assertEquals("1 lagu", playlistSummary(1, 0L))
        assertEquals("12 lagu · 48 mnt", playlistSummary(12, 48 * 60_000L))
        assertEquals("0 lagu", playlistSummary(-3, 10_000L))
    }

    @Test
    fun `ringkasan pembaca layar tanpa titik tengah dan dengan durasi dieja`() {
        assertEquals("12 lagu, 48 menit", playlistSummaryA11y(12, 48 * 60_000L))
        assertEquals("3 lagu, 1 jam 2 menit 5 detik", playlistSummaryA11y(3, 3_725_000L))
        assertEquals("0 lagu", playlistSummaryA11y(0, 0L))
        assertFalse(playlistSummaryA11y(12, 48 * 60_000L).contains("·"))
    }

    @Test
    fun `deskripsi playlist otomatis menyertakan ringkasan dan catatan perilaku`() {
        val d = smartPlaylistDescription(5, 15 * 60_000L)
        assertTrue(d.startsWith("5 lagu · 15 mnt. "))
        assertTrue(d.contains("otomatis berubah kalau ada lagu baru yang cocok"))
        val a = smartPlaylistDescriptionA11y(5, 15 * 60_000L)
        assertTrue(a.startsWith("5 lagu, 15 menit. "))
    }

    @Test
    fun `antrean putar null saat kosong dan daftar asli saat tanpa acak`() {
        assertNull(playlistPlayQueue(emptyList<Int>(), shuffle = false))
        assertNull(playlistPlayQueue(emptyList<Int>(), shuffle = true))
        val songs = listOf(1, 2, 3)
        assertSame(songs, playlistPlayQueue(songs, shuffle = false))
    }

    @Test
    fun `antrean acak menyalin tanpa mengubah urutan asli dan tetap memuat semua lagu`() {
        val songs = (1..20).toList()
        val queue = playlistPlayQueue(songs, shuffle = true, random = Random(42))
        assertNotNull(queue)
        assertEquals((1..20).toList(), songs)
        assertEquals(songs.size, queue!!.size)
        assertEquals(songs.toSet(), queue.toSet())
        assertEquals(queue, playlistPlayQueue(songs, shuffle = true, random = Random(42)))
    }

    @Test
    fun `aksi playlist manual dan otomatis sesuai fiturnya`() {
        assertEquals(listOf(PlaylistAction.RENAME, PlaylistAction.ADD, PlaylistAction.DELETE), MANUAL_PLAYLIST_ACTIONS)
        assertEquals(listOf(PlaylistAction.EDIT_RULES, PlaylistAction.DELETE), SMART_PLAYLIST_ACTIONS)
        assertFalse(SMART_PLAYLIST_ACTIONS.contains(PlaylistAction.ADD))
        assertFalse(MANUAL_PLAYLIST_ACTIONS.contains(PlaylistAction.EDIT_RULES))
    }

    @Test
    fun `hanya Hapus yang destruktif dan semua label aksi unik`() {
        assertEquals(listOf(PlaylistAction.DELETE), PlaylistAction.entries.filter { it.destructive })
        assertEquals(PlaylistAction.entries.size, PlaylistAction.entries.map { it.label }.toSet().size)
        assertEquals(PlaylistAction.entries.size, PlaylistAction.entries.map { it.clickLabel }.toSet().size)
        assertTrue(PlaylistAction.entries.all { it.label.isNotBlank() && it.clickLabel.isNotBlank() })
    }

    @Test
    fun `angka panduan dipakai apa adanya kecuali tinggi banner`() {
        assertEquals(38f, PlaylistHeroLayout.TITLE_SP, 0f)
        assertEquals(40f, PlaylistHeroLayout.TITLE_LINE_SP, 0f)
        assertEquals(-1f, PlaylistHeroLayout.TITLE_TRACKING_SP, 0f)
        assertEquals(13f, PlaylistHeroLayout.DESC_SP, 0f)
        assertEquals(18f, PlaylistHeroLayout.DESC_LINE_SP, 0f)
        assertEquals(20f, PlaylistHeroLayout.BADGE_SIZE_DP, 0f)
        assertEquals(13f, PlaylistHeroLayout.BADGE_ICON_DP, 0f)
        assertEquals(32f, PlaylistHeroLayout.THUMB_WIDTH_DP, 0f)
        assertEquals(44f, PlaylistHeroLayout.THUMB_HEIGHT_DP, 0f)
        assertEquals(52f, PlaylistHeroLayout.PLAY_BUTTON_DP, 0f)
        assertEquals(26f, PlaylistHeroLayout.SHUFFLE_ICON_DP, 0f)
        assertEquals(14f, PlaylistHeroLayout.CHIP_PADDING_H_DP, 0f)
        assertEquals(8f, PlaylistHeroLayout.CHIP_PADDING_V_DP, 0f)
        assertEquals(13f, PlaylistHeroLayout.CHIP_TEXT_SP, 0f)
        // Banner lebih rendah dari 290dp panduan (hidup di dalam tab Library) tapi cukup untuk judul 2 baris + jarak.
        assertTrue(PlaylistHeroLayout.HERO_HEIGHT_DP < 290f)
        assertTrue(PlaylistHeroLayout.HERO_HEIGHT_DP >= PlaylistHeroLayout.TITLE_LINE_SP * PlaylistHeroLayout.TITLE_MAX_LINES + 2 * PlaylistHeroLayout.HERO_PADDING_V_DP)
        assertTrue(PlaylistHeroLayout.MIN_TOUCH_DP >= 48f)
        assertTrue(PlaylistHeroLayout.PLAY_BUTTON_DP >= 48f)
    }

    @Test
    fun `gradien banner menurun menuju transparan`() {
        assertTrue(PlaylistHeroLayout.HERO_TOP_ALPHA > PlaylistHeroLayout.HERO_MID_ALPHA)
        assertTrue(PlaylistHeroLayout.HERO_MID_ALPHA > 0f)
    }

    @Test
    fun `header tanpa warna Spotify hard-coded dan tanpa clickable polos`() {
        val src = read("PlaylistHeader.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = src!!.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { it.substringBefore("//") }
        assertFalse(Regex("""Color\(0x""").containsMatchIn(code))
        assertFalse(code.contains("SpotifyGreen") || code.contains("BgBlack") || code.contains("PillGray"))
        assertEquals(0, Regex("""[cC]lickable \{""").findAll(code).count())
        assertTrue(code.contains("""clickable(onClickLabel = action.clickLabel, role = Role.Button"""))
        assertTrue(code.contains("isUltramarineTheme()"))
        assertTrue(code.contains("heading()"))
    }

    @Test
    fun `kedua layar playlist memakai header bersama dan aksi dipindah dari ikon atas`() {
        val manual = read("PlaylistScreen.kt")
        val smart = read("SmartPlaylistScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", manual != null && smart != null)
        assertTrue(manual!!.contains("playlistHeaderItems("))
        assertTrue(smart!!.contains("playlistHeaderItems("))
        assertTrue(manual.contains("actions = MANUAL_PLAYLIST_ACTIONS"))
        assertTrue(smart.contains("actions = SMART_PLAYLIST_ACTIONS"))
        assertFalse(manual.contains("Icons.Default.Edit"))
        assertFalse(manual.contains("Icons.Default.DeleteOutline"))
        assertFalse(smart.contains("Icons.Default.Edit"))
        assertFalse(smart.contains("Icons.Default.DeleteOutline"))
        // "< Kembali" tetap baris tetap (di luar LazyColumn) di kedua layar.
        assertTrue(manual.contains("""TextButton(onClick = { selectedPlaylistId = null }) { Text("< Kembali") }"""))
        assertTrue(smart.contains("""TextButton(onClick = { selectedId = null }) { Text("< Kembali") }"""))
        // Baris geser-urut playlist manual tetap utuh.
        assertTrue(manual.contains("pointerInputPlaylistDragHandle("))
        assertTrue(manual.contains("onClickLabel = \"Putar lagu\""))
    }
}
