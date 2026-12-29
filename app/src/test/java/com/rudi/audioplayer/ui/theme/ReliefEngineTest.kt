package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 767 — mesin relief 3D agnostik tema (`ReliefEngine.kt`): tangga luminansi, urutan warna kedalaman,
 * skema yang benar-benar dikirim (`colorsFor`), dan penjaga "tanpa blur/bitmap".
 */
class ReliefEngineTest {

    private fun l(color: Color) = hslLightness(color)

    @Test
    fun `kedalaman ekstrusi mengikuti elevation`() {
        assertEquals(7, ReliefSpec.depthDp(16f))
        assertEquals(7, ReliefSpec.depthDp(8f))
        assertEquals(6, ReliefSpec.depthDp(7.9f))
        assertEquals(6, ReliefSpec.depthDp(4f))
        assertEquals(4, ReliefSpec.depthDp(2f))
    }

    @Test
    fun `withLightness mendarat di lightness yang diminta`() {
        listOf(Color(0xFF000000), Color(0xFF0A0F16), Color(0xFF251C1F), Color(0xFF151A38), Color(0xFFF4EEE5)).forEach { c ->
            listOf(0.025f, 0.09f, 0.14f, 0.5f, 0.9f).forEach { target ->
                assertEquals("warna $c target $target", target, l(withLightness(c, target)), 0.006f)
            }
        }
    }

    @Test
    fun `token gelap berurutan cekung, permukaan, garis pengunci, bibir cahaya`() {
        val t = reliefTokens(Color(0xFF1D222D), isDark = true)
        assertEquals("permukaan >= 14 persen tak diubah", Color(0xFF1D222D), t.face)
        assertTrue(l(t.cavity) < l(t.floor))
        assertTrue("selisih permukaan-dasar minimal 4 persen", l(t.face) - l(t.floor) >= ReliefSpec.STEP_MIN_L)
        assertTrue(l(t.wall) < l(t.face))
        assertTrue(l(t.face) < l(t.rim))
        assertTrue(l(t.rim) < l(t.bevel))
    }

    @Test
    fun `tangga dinding tiga tingkat makin gelap dari permukaan`() {
        listOf(true, false).forEach { dark ->
            val t = reliefTokens(Color(if (dark) 0xFF1D222D else 0xFFF4EEE5), isDark = dark)
            assertTrue(l(t.face) > l(t.wallTop))
            assertTrue(l(t.wallTop) > l(t.wallMid))
            assertTrue(l(t.wallMid) > l(t.wall))
        }
    }

    @Test
    fun `permukaan terlalu pekat diangkat, liftFace false mempertahankannya`() {
        val dark = Color(0xFF0A0F16)
        assertTrue(l(reliefTokens(dark, isDark = true).face) >= ReliefSpec.RAISED_MIN_L - 0.006f)
        assertEquals(dark, reliefTokens(dark, isDark = true, liftFace = false).face)
    }

    @Test
    fun `token terang memakai bibir putih dan bayangan lebih gelap dari permukaan`() {
        val face = Color(0xFFF4EEE5)
        val t = reliefTokens(face, isDark = false)
        assertEquals(face, t.face)
        assertEquals(Color.White, t.bevel)
        assertTrue(l(t.floor) < l(face))
        assertTrue(l(t.cavity) < l(t.rim))
        assertTrue(l(t.rim) < l(t.wall))
        assertTrue(l(t.wall) < l(face))
    }

    @Test
    fun `token aksen - dinding lebih gelap, bibir lebih terang`() {
        val accent = Color(0xFF6670FF)
        val t = accentReliefTokens(accent)
        assertEquals(accent, t.face)
        assertTrue(l(t.wall) < l(accent))
        assertTrue(l(t.bevel) > l(accent))
    }

    @Test
    fun `semua skema gelap punya tangga kanvas, permukaan, varian`() {
        ThemeIdentity.entries.forEach { id ->
            val c = colorsFor(id, true)
            // Synthwave: kanvas #0F1119 literal dari spesifikasi (L 0,078), sedikit di bawah lantai umum.
            val floor = if (id == ThemeIdentity.SYNTHWAVE) 0.075f else ReliefSpec.CANVAS_MIN_L - 0.006f
            assertTrue("$id kanvas ${l(c.background)}", l(c.background) >= floor)
            assertTrue("$id permukaan-kanvas", l(c.surface) - l(c.background) >= ReliefSpec.STEP_MIN_L - 0.006f)
            assertTrue("$id varian", l(c.surfaceVariant) >= l(c.surface))
        }
    }

    @Test
    fun `skema terang, aksen primary, dan Klein gelap tidak berubah`() {
        assertEquals(AppleLightBackground, colorsFor(ThemeIdentity.APPLE, false).background)
        assertEquals(TactileLightSurface, colorsFor(ThemeIdentity.TACTILE, false).surface)
        assertEquals(TactileAccent, colorsFor(ThemeIdentity.TACTILE, true).primary)
        assertEquals(SkeuAccent, colorsFor(ThemeIdentity.SKEU_DARK_LITE, true).primary)
        assertEquals(AuroraAccent, colorsFor(ThemeIdentity.AURORA, true).primary)
        assertEquals(SpaceAccent, colorsFor(ThemeIdentity.SPACE, true).primary)
        val klein = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        assertEquals(UltramarineDarkBackground, klein.background)
        assertEquals(UltramarineDarkSurface, klein.surface)
        assertEquals(UltramarineDarkSurfaceVariant, klein.surfaceVariant)
    }

    @Test
    fun `penjaga sumber - mesin bersama tanpa blur dan bitmap`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        listOf("ReliefEngine.kt", "TactileDepth.kt").forEach { name ->
            val code = File(dir, name).readText()
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .lines().joinToString("\n") { it.substringBefore("//") }
            listOf("BlurMaskFilter", "ImageBitmap", "RenderEffect").forEach { banned ->
                assertFalse("$name tak boleh memuat $banned", code.contains(banned))
            }
        }
    }

    @Test
    fun `sumur tekan baris - ukuran sumur dan batas minimum`() {
        assertEquals(88f, ReliefRowMath.wellExtent(100f, 6f)!!, 0.001f)
        assertEquals(ReliefRowMath.WELL_MIN_PX, ReliefRowMath.wellExtent(20f, 6f)!!, 0.001f)
        assertTrue("baris terlalu kecil dilewati", ReliefRowMath.wellExtent(15f, 6f) == null)
        assertTrue(ReliefRowMath.wellExtent(0f, 3f) == null)
    }

    @Test
    fun `sumur tekan baris - ketukan cepat tetap terbaca (tahan minimal)`() {
        assertTrue(ReliefSpec.ROW_HOLD_MS in 60L..200L)
        assertEquals(ReliefSpec.ROW_HOLD_MS, ReliefRowMath.holdRemainingMs(0L))
        assertEquals(ReliefSpec.ROW_HOLD_MS - 40L, ReliefRowMath.holdRemainingMs(40L))
        assertEquals(0L, ReliefRowMath.holdRemainingMs(ReliefSpec.ROW_HOLD_MS))
        assertEquals(0L, ReliefRowMath.holdRemainingMs(5_000L))
    }

    @Test
    fun `sumur tekan baris - lantai lebih gelap dari permukaan, bibir pantul searah cahaya`() {
        val dark = reliefTokens(Color(0xFF1D222D), isDark = true)
        assertTrue("lantai gelap lebih gelap dari permukaan", l(dark.floor) < l(dark.face))
        assertTrue("bayangan dalam lebih gelap dari lantai", l(dark.cavity) < l(dark.floor))
        assertEquals(dark.rim, reliefWellLip(dark, isDark = true))
        assertTrue("bibir gelap lebih terang dari lantai", l(reliefWellLip(dark, isDark = true)) > l(dark.floor))
        val light = reliefTokens(Color(0xFFF4EEE5), isDark = false)
        assertTrue(l(light.floor) < l(light.face))
        assertTrue(l(light.cavity) < l(light.floor))
        assertEquals("bibir terang = putih", Color.White, reliefWellLip(light, isDark = false))
    }

    @Test
    fun `penjaga sumber - sumur baris digambar di fase gambar dan Pengaturan memakainya di tema non-Klein`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        fun codeOnly(text: String): String = text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
            .lines().joinToString("\n") { it.substringBefore("//") }
        val engine = codeOnly(File(dir, "ReliefEngine.kt").readText())
        assertFalse("graphicsLayer memindahkan area sentuh (neuInstantPress batal oleh slop)", engine.contains("graphicsLayer"))
        assertTrue("sumur hanya digambar saat ditekan", engine.contains("if (t > 0.01f)"))
        val settings = codeOnly(File(dir!!.parentFile, "SettingsComponents.kt").readText())
        assertTrue(settings.contains("reliefRowWell(RoundedCornerShape(Radius.md), tokens, reliefWellLip(tokens, dark), press)"))
        assertTrue(settings.contains("rememberHeldPress(touching)"))
    }

    @Test
    fun `jalur diam reliefCast - ambang dan luas`() {
        assertTrue(ReliefCastMath.isRest(0f))
        assertTrue(ReliefCastMath.isRest(ReliefCastMath.REST_EPSILON))
        assertFalse(ReliefCastMath.isRest(0.01f))
        assertTrue(ReliefCastMath.hasExtrusion(2.475f, 2))
        assertFalse(ReliefCastMath.hasExtrusion(0.2f, 2))
        // Sampul album 473x473 px, kedalaman 5: luas siluet lama = 5x luas tile (dasar klaim overdraw)
        assertEquals(473f * 473f * 5f, ReliefCastMath.legacyFillPx(473f, 473f, 5), 1f)
        assertTrue(ReliefCastMath.RING_CACHE_CAPACITY >= 16)
    }

    @Test
    fun `reliefCast diam menggambar cincin bersama - bukan tumpukan siluet penuh`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan", dir != null)
        fun codeOnly(text: String): String = text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
            .lines().joinToString("\n") { it.substringBefore("//") }
        val engine = codeOnly(File(dir, "ReliefEngine.kt").readText())
        val cast = engine.substringAfter("internal fun Modifier.reliefCast(").substringBefore("internal object ReliefCastMath")
        val rest = cast.substringAfter("if (ReliefCastMath.isRest(t))").substringBefore("} else {")
        assertTrue("jalur diam memakai cincin ber-cache", rest.contains("drawPath(restRings.value.rim, tokens.wall)"))
        assertFalse("jalur diam tak boleh menumpuk siluet penuh", rest.contains("drawExtrusion") || rest.contains("drawOutline") || rest.contains("translate("))
        assertTrue("jalur tekan tetap memakai ekstrusi bergeser", cast.substringAfter("} else {").contains("drawExtrusion"))
        assertTrue("cache cincin bersama dibatasi (LRU akses-berurut)", engine.contains("entries.remove(entries.keys.first())") && engine.contains("ReliefCastMath.RING_CACHE_CAPACITY") && engine.contains("CastRingCache.rings("))
        assertFalse("subkelas anonim LinkedHashMap ditandai SpotBugs (UMAC)", engine.contains("removeEldestEntry"))
    }

    @Test
    fun `reliefFace - ambang gambar pahatan diam dan sumur tekan`() {
        assertTrue(ReliefFaceMath.showsRest(0f))
        assertTrue(ReliefFaceMath.showsRest(0.98f))
        assertFalse(ReliefFaceMath.showsRest(ReliefFaceMath.REST_VISIBLE_BELOW))
        assertFalse(ReliefFaceMath.showsRest(1f))
        assertFalse("tile statis tak pernah menggambar sumur", ReliefFaceMath.showsSunk(false, 1f))
        assertFalse(ReliefFaceMath.showsSunk(true, 0f))
        assertFalse(ReliefFaceMath.showsSunk(true, ReliefFaceMath.SUNK_VISIBLE_ABOVE))
        assertTrue(ReliefFaceMath.showsSunk(true, 0.02f))
        assertTrue(ReliefFaceMath.showsSunk(true, 1f))
        assertTrue(ReliefFaceMath.CHISEL_CACHE_CAPACITY >= 32)
    }

    @Test
    fun `penjaga sumber - reliefFace membagi pahatan antar-tile dan membangun sumur malas`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan", dir != null)
        fun codeOnly(text: String): String = text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
            .lines().joinToString("\n") { it.substringBefore("//") }
        val engine = codeOnly(File(dir, "ReliefEngine.kt").readText())
        val face = engine.substringAfter("internal fun Modifier.reliefFace(").substringBefore("internal object ReliefFaceMath")
        assertTrue("pasangan diam dibagi lewat cache", face.contains("FaceChiselCache.pair(chiselKey(outline, FACE_REST"))
        assertTrue("pasangan sumur dibagi lewat cache", face.contains("FaceChiselCache.pair(chiselKey(outline, FACE_SUNK"))
        assertEquals("kedua pasangan dibangun malas (sumur tak dibangun sebelum ditekan)", 2, Regex("""lazy\(LazyThreadSafetyMode\.NONE\)""").findAll(face).count())
        assertFalse("tile tak boleh lagi membangun Path pahatan sendiri per node", face.contains("chisel("))
        assertTrue("sumur hanya digambar bila tile bisa tenggelam", face.contains("ReliefFaceMath.showsSunk(canSink, t)"))
        assertTrue("cache pahatan dibatasi (LRU akses-berurut)", engine.contains("ReliefFaceMath.CHISEL_CACHE_CAPACITY") && engine.contains("FaceChiselCache"))
        assertFalse("subkelas anonim LinkedHashMap ditandai SpotBugs (UMAC)", engine.contains("removeEldestEntry"))
        assertFalse("graphicsLayer memindahkan area sentuh (neuInstantPress batal oleh slop)", engine.contains("graphicsLayer"))
    }
}
