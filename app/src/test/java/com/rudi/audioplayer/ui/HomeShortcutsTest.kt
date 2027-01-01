package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 773 — adaptasi konfigurasi Beranda dari panduan `SpotifyHomeScreen.kt`: filter pil, grid pintasan 2 kolom, angka tata letak
 * panduan. Logika murni (`HomeFilter`, `shortcutTileCount`, ...) + penjaga sumber atas `HomeScreen.kt`.
 */
class HomeShortcutsTest {

    // --- Filter pil -----------------------------------------------------------------------------------------------

    @Test
    fun `filter tersedia selalu diawali ALL lalu seksi berisi dengan urutan tetap`() {
        assertEquals(listOf(HomeFilter.ALL), availableHomeFilters(false, false, false, false))
        assertEquals(
            listOf(HomeFilter.ALL, HomeFilter.FAVORITES, HomeFilter.RECENT, HomeFilter.MOST_PLAYED, HomeFilter.ADDED),
            availableHomeFilters(true, true, true, true)
        )
        assertEquals(listOf(HomeFilter.ALL, HomeFilter.RECENT, HomeFilter.ADDED), availableHomeFilters(false, true, false, true))
    }

    @Test
    fun `filter terpilih yang seksinya kosong jatuh ke ALL`() {
        val available = availableHomeFilters(false, true, true, false)
        assertEquals(HomeFilter.RECENT, effectiveHomeFilter(HomeFilter.RECENT, available))
        assertEquals(HomeFilter.ALL, effectiveHomeFilter(HomeFilter.FAVORITES, available))
        assertEquals(HomeFilter.ALL, effectiveHomeFilter(HomeFilter.ALL, available))
    }

    @Test
    fun `baris pil hanya tampil bila ada dua seksi atau lebih yang bisa disaring`() {
        assertFalse(shouldShowFilterRow(availableHomeFilters(false, false, false, false)))
        assertFalse("ALL + 1 seksi = pil tanpa efek", shouldShowFilterRow(availableHomeFilters(true, false, false, false)))
        assertTrue(shouldShowFilterRow(availableHomeFilters(true, true, false, false)))
        assertTrue(shouldShowFilterRow(availableHomeFilters(true, true, true, true)))
    }

    @Test
    fun `kunci filter unik dan fromKey bulak-balik dengan fallback ALL`() {
        assertEquals(HomeFilter.entries.size, HomeFilter.entries.map { it.key }.toSet().size)
        HomeFilter.entries.forEach { assertEquals(it, HomeFilter.fromKey(it.key)) }
        assertEquals(HomeFilter.ALL, HomeFilter.fromKey(null))
        assertEquals(HomeFilter.ALL, HomeFilter.fromKey("podcasts"))
    }

    @Test
    fun `ALL menampilkan semuanya dan filter lain hanya seksinya sendiri`() {
        HomeFilter.entries.forEach { section -> assertTrue(showsHomeSection(HomeFilter.ALL, section)) }
        assertTrue(showsHomeOverview(HomeFilter.ALL))
        assertTrue(showsHomeSection(HomeFilter.FAVORITES, HomeFilter.FAVORITES))
        assertFalse(showsHomeSection(HomeFilter.FAVORITES, HomeFilter.RECENT))
        HomeFilter.entries.filter { it != HomeFilter.ALL }.forEach { assertFalse("ringkasan hanya di ALL", showsHomeOverview(it)) }
    }

    // --- Grid pintasan --------------------------------------------------------------------------------------------

    @Test
    fun `jumlah ubin pintasan genap dan dibatasi enam`() {
        assertEquals(listOf(0, 0, 2, 2, 4, 4, 6, 6, 6), (0..8).map { shortcutTileCount(it) })
        (0..20).forEach { n ->
            val count = shortcutTileCount(n)
            assertTrue("n=$n", count == 0 || count % HomeLayout.SHORTCUT_COLUMNS == 0)
            assertTrue("n=$n", count <= HomeLayout.SHORTCUT_MAX && count <= n)
        }
    }

    @Test
    fun `daftar berindeks dipratinjau lima baris dan penuh saat difilter`() {
        assertEquals(5, homeStreamRows(15, HomeFilter.ALL))
        assertEquals(3, homeStreamRows(3, HomeFilter.ALL))
        assertEquals(15, homeStreamRows(15, HomeFilter.ADDED))
        assertEquals("01", homeStreamIndex(0))
        assertEquals("15", homeStreamIndex(14))
    }

    // --- Angka panduan --------------------------------------------------------------------------------------------

    @Test
    fun `angka tata letak mengikuti panduan Spotify dan ritme Batch 772 tak berubah`() {
        assertEquals(56f, HomeLayout.SHORTCUT_HEIGHT_DP, 0.001f)
        assertEquals(20f, HomeLayout.SHORTCUT_GAP_DP, 0.001f)
        assertEquals(6f, HomeLayout.SHORTCUT_RADIUS_DP, 0.001f)
        assertEquals(8f, HomeLayout.ART_RADIUS_DP, 0.001f)
        assertEquals(20f, HomeLayout.PILL_GAP_DP, 0.001f)
        assertEquals(16f, HomeLayout.PILL_PADDING_H_DP, 0.001f)
        assertEquals(2, HomeLayout.SHORTCUT_COLUMNS)
        assertEquals(6, HomeLayout.SHORTCUT_MAX)
        assertTrue("target sentuh pil >= 48dp", HomeLayout.MIN_TOUCH_DP >= 48f)
        assertEquals(20f, HomeLayout.EDGE_DP, 0.001f)
        assertEquals(52f, HomeLayout.SECTION_SPACING_DP, 0.001f)
    }

    // --- Penjaga sumber -------------------------------------------------------------------------------------------

    private fun homeSource(): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }
            .firstOrNull { it.isDirectory }
            ?.let { File(it, "HomeScreen.kt").readText() }

    @Test
    fun `HomeScreen memasang pil filter dan grid pintasan lewat fungsi murni`() {
        val src = homeSource()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue("filter dipertahankan lintas rotasi", src!!.contains("rememberSaveable { mutableStateOf(HomeFilter.ALL.key) }"))
        assertTrue(src.contains("effectiveHomeFilter(HomeFilter.fromKey(selectedFilterKey), availableFilters)"))
        assertTrue(src.contains("shouldShowFilterRow(availableFilters)"))
        assertTrue(src.contains("shortcutTileCount(all.size)"))
        assertTrue(src.contains("contentType = \"filters\"") && src.contains("contentType = \"shortcuts\""))
        // Urutan item: sapaan -> pil -> pintasan -> kartu Lanjutkan -> seksi.
        val order = listOf("home_greeting", "home_filters", "home_shortcuts", "home_continue", "home_section_flashback")
            .map { src.indexOf("\"$it\"") }
        assertTrue("kunci item hilang: $order", order.all { it >= 0 })
        assertEquals(order.sorted(), order)
    }

    @Test
    fun `pil berperan RadioButton bertarget sentuh 48dp dan ubin pintasan berlabel aksi`() {
        val src = homeSource()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("role = Role.RadioButton"))
        assertTrue(src.contains("defaultMinSize(minHeight = HomeLayout.MIN_TOUCH_DP.dp)"))
        assertTrue(src.contains("clickable(onClickLabel = \"Putar \${tile.title}\", role = Role.Button, onClick = onClick)"))
        assertFalse("tanpa clickable polos", Regex("""clickable \{""").containsMatchIn(src))
    }

    @Test
    fun `ketuk ubin memakai jalur klik seksi yang sama dan sampul kartu memakai jari-jari panduan`() {
        val src = homeSource()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        assertTrue(src!!.contains("if (tile.expandQueue) onSectionSongClick(tile.songs, 0, songs) else onSongClick(tile.songs, 0)"))
        assertTrue(src.contains("RoundedCornerShape(HomeLayout.ART_RADIUS_DP.dp)"))
        assertTrue(".clip(ART_SHAPE)" in src && ".neuArtFillet(ART_SHAPE)" in src)
        assertFalse("sampul kartu tak lagi 20dp keras", src.contains(".neuCastOnly(RoundedCornerShape(Radius.xxl)"))
    }
}
