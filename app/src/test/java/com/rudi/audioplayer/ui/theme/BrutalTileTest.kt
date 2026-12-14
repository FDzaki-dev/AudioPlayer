package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.rudi.audioplayer.ui.LibraryRowMetrics
import com.rudi.audioplayer.ui.SettingsEdge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.pow

/**
 * Batch 762 — Klein Brutalist FASE 3 (`BrutalTile.kt`): tile/baris + bilah tab. Mencakup (1) logika murni ukuran potong + bayangan,
 * (2) geometri poligon, (3) ruang bayangan terhadap jarak tata letak nyata (baris lagu, grup Pengaturan), (4) kontras teks di atas
 * dasar tertekan/palung (dihitung dari token yang dikirim), (5) penjaga sumber: pencegat tunggal di mesin kedalaman, tema lain tak
 * tersentuh, anggaran GPU Batch 740 (statis, tanpa blur/animasi/bitmap).
 */
class BrutalTileTest {

    // ---------------------------------------------------------------------------------------------------------------------------
    // LOGIKA MURNI
    // ---------------------------------------------------------------------------------------------------------------------------

    @Test
    fun `potongan sudut mengikuti sisi pendek dan dijepit 6 sampai 16dp`() {
        assertEquals("baris 68dp -> 16% sisi pendek", 68f * 0.16f, BrutalTileMath.cutDp(360f, 68f), 1e-4f)
        assertEquals("tile kecil dijepit batas bawah", 6f, BrutalTileMath.cutDp(30f, 30f), 0f)
        assertEquals("kartu besar dijepit batas atas = potongan panel", UltramarineCutLg.value, BrutalTileMath.cutDp(400f, 400f), 0f)
        assertEquals(BrutalTileMath.CUT_MAX_DP, UltramarineCutLg.value, 0f)
        assertEquals("sisi pendek yang menentukan, bukan lebar", BrutalTileMath.cutDp(1000f, 50f), BrutalTileMath.cutDp(50f, 1000f), 0f)
    }

    @Test
    fun `potongan tak pernah melebihi setengah sisi pendek dan nol bila tanpa ukuran`() {
        assertEquals("sisi 10dp -> maks 5dp", 5f, BrutalTileMath.cutDp(10f, 10f), 0f)
        assertEquals(0f, BrutalTileMath.cutDp(0f, 100f), 0f)
        assertEquals(0f, BrutalTileMath.cutDp(-5f, 100f), 0f)
        var side = 1f
        while (side <= 600f) {
            assertTrue("sisi $side", BrutalTileMath.cutDp(side, side) <= side / 2f + 1e-4f)
            side += 7f
        }
    }

    @Test
    fun `potongan tak menurun saat tile membesar`() {
        var prev = 0f
        var side = 0f
        while (side <= 500f) {
            val cut = BrutalTileMath.cutDp(side, side)
            assertTrue("sisi $side: $cut < $prev", cut >= prev - 1e-4f)
            prev = cut
            side += 3f
        }
    }

    @Test
    fun `bayangan tile kecil 3-4dp, kartu besar sama dengan panel frostedGlass`() {
        assertEquals(3f, BrutalTileMath.shadowOffsetDp(360f, 68f, false), 0f)
        assertEquals(4f, BrutalTileMath.shadowOffsetDp(360f, 68f, true), 0f)
        assertEquals("kartu besar terang = bayangan panel terang", BrutalShadowOffset.value, BrutalTileMath.shadowOffsetDp(360f, 120f, false), 0f)
        assertEquals("kartu besar gelap = bayangan panel gelap", BrutalShadowOffsetDark.value, BrutalTileMath.shadowOffsetDp(360f, 120f, true), 0f)
        assertTrue(BrutalTileMath.isLarge(72f, 72f))
        assertFalse(BrutalTileMath.isLarge(500f, 71.9f))
        assertTrue("bayangan kunci bilah tab lebih tipis dari tile terkecil", BrutalKeyShadowOffset.value < BrutalTileMath.SHADOW_SMALL_DP)
    }

    @Test
    fun `bayangan tile muat di jarak antar baris dan margin tata letak nyata`() {
        val small = BrutalTileMath.shadowOffsetDp(360f, LibraryRowMetrics.rowHeightDp().toFloat() - LibraryRowMetrics.rowGapDp(), true)
        assertTrue("bayangan gelap $small harus < jarak antar baris ${LibraryRowMetrics.rowGapDp()}", small < LibraryRowMetrics.rowGapDp())
        assertTrue("bayangan harus muat di margin kanan baris", small < LibraryRowMetrics.ROW_MARGIN_H_DP)
        assertTrue("bayangan kartu besar harus muat di tepi grup Pengaturan", BrutalShadowOffsetDark.value < SettingsEdge.value)
        assertTrue("dinding tenggelam harus lebih tipis dari tile terkecil", BrutalTileWall.value < 6f)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // GEOMETRI
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun area(p: FloatArray): Float {
        var sum = 0f
        val n = p.size / 2
        for (i in 0 until n) {
            val j = (i + 1) % n
            sum += p[2 * i] * p[2 * j + 1] - p[2 * j] * p[2 * i + 1]
        }
        return abs(sum) / 2f
    }

    @Test
    fun `poligon tile enam titik dalam batas, luas = persegi panjang dikurangi dua segitiga potong`() {
        val w = 360f
        val h = 68f
        val cut = 10f
        val p = BrutalTileMath.cutPolygon(w, h, cut, false)
        assertEquals(12, p.size)
        for (i in p.indices step 2) {
            assertTrue("x[$i]", p[i] in 0f..w)
            assertTrue("y[$i]", p[i + 1] in 0f..h)
        }
        // sudut kiri-atas (0,0) dan kanan-bawah (w,h) terpotong; kanan-atas (w,0) dan kiri-bawah (0,h) tetap siku.
        val pts = (0 until 6).map { p[2 * it] to p[2 * it + 1] }
        assertTrue(pts.contains(w to 0f))
        assertTrue(pts.contains(0f to h))
        assertFalse(pts.contains(0f to 0f))
        assertFalse(pts.contains(w to h))
        assertEquals(w * h - cut * cut, area(p), 1e-2f)
    }

    @Test
    fun `cermin RTL memotong kanan-atas dan kiri-bawah dengan luas yang sama`() {
        val w = 200f
        val h = 80f
        val cut = 12f
        val ltr = BrutalTileMath.cutPolygon(w, h, cut, false)
        val rtl = BrutalTileMath.cutPolygon(w, h, cut, true)
        val pts = (0 until 6).map { rtl[2 * it] to rtl[2 * it + 1] }
        assertFalse(pts.contains(w to 0f))
        assertFalse(pts.contains(0f to h))
        assertTrue(pts.contains(0f to 0f))
        assertTrue(pts.contains(w to h))
        assertEquals(area(ltr), area(rtl), 1e-2f)
    }

    @Test
    fun `potongan nol menghasilkan persegi panjang utuh`() {
        assertEquals(50f * 20f, area(BrutalTileMath.cutPolygon(50f, 20f, 0f, false)), 1e-3f)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // WARNA / KONTRAS
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val argb = color.toArgb()
        return 0.2126 * channel((argb shr 16) and 0xFF) + 0.7152 * channel((argb shr 8) and 0xFF) + 0.0722 * channel(argb and 0xFF)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun `teks utama dan sekunder tetap 4,5 banding 1 di atas dasar tertekan dan palung`() {
        val darkFloor = brutalFloor(UltramarineDarkSurface, true)
        val lightFloor = brutalFloor(UltramarineSurface, false)
        assertTrue("gelap onSurface ${ratio(UltramarineDarkIce, darkFloor)}", ratio(UltramarineDarkIce, darkFloor) >= 4.5)
        assertTrue("gelap secondary ${ratio(UltramarineDarkSilver, darkFloor)}", ratio(UltramarineDarkSilver, darkFloor) >= 4.5)
        assertTrue("terang onSurface ${ratio(UltramarineText, lightFloor)}", ratio(UltramarineText, lightFloor) >= 4.5)
        assertTrue("terang secondary ${ratio(UltramarineSecondaryText, lightFloor)}", ratio(UltramarineSecondaryText, lightFloor) >= 4.5)
    }

    @Test
    fun `dasar tertekan lebih gelap dari permukaan di kedua mode`() {
        assertTrue(luminance(brutalFloor(UltramarineDarkSurface, true)) < luminance(UltramarineDarkSurface))
        assertTrue(luminance(brutalFloor(UltramarineSurface, false)) < luminance(UltramarineSurface))
        assertTrue("mode gelap menggelap lebih kuat dari terang", BrutalTileMath.floorMix(true) > BrutalTileMath.floorMix(false))
    }

    @Test
    fun `garis tepi dan bayangan terbaca di atas kanvas, warna sesuai paket`() {
        assertEquals(UltramarineDarkIce, brutalEdgeColor(true))
        assertEquals(UltramarineInk, brutalEdgeColor(false))
        assertEquals(UltramarineDarkKlein, brutalShadowColor(true))
        assertEquals(UltramarineInk, brutalShadowColor(false))
        assertTrue("tepi gelap >= 3:1 vs kanvas", ratio(brutalEdgeColor(true), UltramarineDarkBackground) >= 3.0)
        assertTrue("tepi terang >= 3:1 vs kanvas", ratio(brutalEdgeColor(false), UltramarineBackground) >= 3.0)
        // Batch 766: Klein kalem (#1B3B96) = 1,82:1 di atas kanvas Basalt (paket v5); keterbacaan siluet datang dari TUMPUKAN ekstrusi
        // (lapis Klein + bibir slate #2D3648 1,49:1 + dinding), bukan dari satu lapis Klein yang menyilaukan.
        assertTrue("bayangan Klein gelap terbaca di kanvas Basalt", ratio(brutalShadowColor(true), UltramarineDarkBackground) >= 1.7)
        assertTrue("bibir terluar ekstrusi terpisah dari kanvas", ratio(UltramarineDarkRim, UltramarineDarkBackground) >= 1.4)
        assertTrue("tanpa putih murni di mode gelap", brutalEdgeColor(true) != Color.White)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // PENJAGA SUMBER
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun uiDir(): File? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui").map { File(it) }.firstOrNull { it.isDirectory }

    private fun codeOnly(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }

    @Test
    fun `penjaga sumber - pencegat tunggal di mesin kedalaman, neuDepth tak disentuh`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "theme/TactileDepth.kt").readText()
        assertTrue(src.contains("if (brutal && isUltramarineTheme()) {"))
        assertTrue(src.contains("return this.brutalTile(face = surface, pressed = pressed == true, shape = brutalTileShapeFor(shape))"))
        assertTrue(src.contains("this.brutalTrough(base = base, shape = brutalTileShapeFor(shape), isDark = isDark)"))
        assertTrue(src.contains("return this.brutalSlidingKey(base, count, widthFraction, heightFraction, isDark, position)"))
        assertTrue("neuRowTile harus meneruskan brutal ke neuSurface", src.contains("pressed = pressed, brutal = brutal)"))
        // neuDepth dipakai pratinjau picker tema untuk identitas LAIN (warna + mode pratinjau): tak boleh bercabang ke Klein.
        val neuDepthBody = src.substringAfter("fun Modifier.neuDepth(").substringBefore("/** Kartu datar tema non-panel")
        assertFalse("neuDepth tak boleh membaca identitas aktif", neuDepthBody.contains("isUltramarineTheme"))
        // tile hanya diganti untuk Klein: tiap pencegat dijaga isUltramarineTheme().
        assertEquals(4, Regex("isUltramarineTheme\\(\\)").findAll(codeOnly(src)).count())
    }

    @Test
    fun `penjaga sumber - tak ada yang memilih keluar dari tile Klein`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val offenders = dir!!.walkTopDown().filter { it.isFile && it.extension == "kt" }.mapNotNull { f ->
            val n = Regex("brutal = false").findAll(codeOnly(f.readText())).count()
            if (n > 0) f.name to n else null
        }.toList()
        assertEquals(emptyList<Pair<String, Int>>(), offenders)
        val hero = File(dir, "AlbumArtHero.kt").readText()
        assertTrue(hero.contains(".neuRowTile(shape = heroShape, elevation = 16.dp)"))
        assertTrue(hero.contains("Modifier.brutalSunkenFrame(isDark)"))
        val rows = File(dir, "LibraryLists.kt").readText()
        assertTrue("baris lagu tetap lewat neuPressTile (tile brutalis datang dari mesin)", rows.contains(".neuPressTile("))
        assertFalse(rows.contains("brutalTile("))
    }

    @Test
    fun `penjaga sumber - mini player Klein bayangan keras di luar clip dan bentuk dalam bersudut potong`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val mini = File(dir, "MiniPlayerBar.kt").readText()
        val shadow = mini.indexOf("isUltramarine -> Modifier.brutalPanelShadow(barShape)")
        val clip = mini.indexOf("\n            .clip(barShape)\n")
        assertTrue("bayangan keras harus ada", shadow >= 0)
        assertTrue("bayangan keras harus SEBELUM .clip(barShape) (di dalam clip ia terpotong habis)", clip > shadow)
        assertTrue("frostedGlass tak boleh menggambar bayangan yang tak terlihat", mini.contains("Modifier.frostedGlass(outerShadow = !isUltramarine)"))
        assertTrue(mini.contains("isUltramarine -> MaterialTheme.shapes.small"))
        assertTrue(mini.contains("val artShape = if (isUltramarine) MaterialTheme.shapes.small else RoundedCornerShape(Radius.ml)"))
        assertTrue(mini.contains("isUltramarine -> Modifier.border(BrutalBorderWidth, brutalEdge, miniPlayPauseShape)"))
        assertTrue("tema lain tetap bulat", mini.contains("else -> CircleShape"))
    }

    @Test
    fun `penjaga sumber - tile statis sesuai anggaran GPU Batch 740 (tanpa blur, animasi, bitmap, gradien, putih murni)`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val code = codeOnly(File(dir, "theme/BrutalTile.kt").readText())
        listOf(
            ".blur(", "RenderEffect", "BlurEffect(", "BlurMaskFilter", "rememberInfiniteTransition", "infiniteRepeatable",
            "withFrameNanos", "animate", "Bitmap", "Brush.", "Color.White", "0xFFFFFFFF"
        ).forEach { banned ->
            assertFalse("BrutalTile.kt tak boleh memuat \"$banned\"", code.contains(banned))
        }
        assertTrue("geometri bayangan/kunci dibangun sekali per ukuran", code.contains("drawWithCache"))
        assertTrue("tile bundar tetap bundar (relief busur), bentuk lain potong adaptif", code.contains("if (shape == CircleShape) CircleShape else BrutalTileShape"))
        assertFalse("indication tekan instan: tanpa Animatable/tween", code.contains("Animatable") || code.contains("tween("))
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // BATCH 763 — EFEK TEKAN 3D (timbul diam -> cekung tekan)
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun blueLead(color: Color): Int {
        val argb = color.toArgb()
        return (argb and 0xFF) - ((argb shr 16) and 0xFF)
    }

    @Test
    fun `dasar tertekan bergeser ke tinta Klein di kedua mode dan teks tetap terbaca`() {
        val darkPressed = brutalPressedFace(UltramarineDarkSurface, true)
        val lightPressed = brutalPressedFace(UltramarineSurface, false)
        assertTrue("gelap makin biru", blueLead(darkPressed) > blueLead(UltramarineDarkSurface))
        assertTrue("terang makin biru", blueLead(lightPressed) > blueLead(UltramarineSurface))
        assertEquals(UltramarineDarkKlein, brutalTintColor(true))
        assertEquals(UltramarineAccent, brutalTintColor(false))
        assertTrue("Ice ${ratio(UltramarineDarkIce, darkPressed)}", ratio(UltramarineDarkIce, darkPressed) >= 4.5)
        assertTrue("Silver ${ratio(UltramarineDarkSilver, darkPressed)}", ratio(UltramarineDarkSilver, darkPressed) >= 4.5)
        // aksen (primary) sebagai teks/ikon di atas tile yang sedang ditekan: transien, cukup >= 2,8:1.
        assertTrue("aksen gelap ${ratio(UltramarineDarkAccent, darkPressed)}", ratio(UltramarineDarkAccent, darkPressed) >= 2.8)
        assertTrue("Teks terang ${ratio(UltramarineText, lightPressed)}", ratio(UltramarineText, lightPressed) >= 4.5)
        assertTrue("Sekunder terang ${ratio(UltramarineSecondaryText, lightPressed)}", ratio(UltramarineSecondaryText, lightPressed) >= 4.5)
        assertTrue("aksen terang ${ratio(UltramarineAccent, lightPressed)}", ratio(UltramarineAccent, lightPressed) >= 4.5)
        assertTrue("gelap menekan lebih kuat dari terang", BrutalTileMath.pressMix(true) > BrutalTileMath.pressMix(false))
    }

    @Test
    fun `ekstrusi bertingkat v5 - tiga lapis berjumlah sama dengan offset dan bibir terluar 1dp`() {
        listOf(0f, 1f, 2f, 3f, 4f, 5f, 6f).forEach { total ->
            val l = BrutalExtrusionMath.layersDp(total)
            assertEquals("jumlah lapis total $total", total, l.sum(), 1e-4f)
            l.forEachIndexed { i, v -> assertTrue("lapis $i total $total = $v", v >= 0f) }
        }
        val small = BrutalExtrusionMath.layersDp(BrutalTileMath.shadowOffsetDp(360f, 68f, true))
        assertEquals("tile kecil gelap 4dp = dinding 2 + Klein 1 + bibir 1", listOf(2f, 1f, 1f), small.toList())
        val large = BrutalExtrusionMath.layersDp(BrutalShadowOffsetDark.value)
        assertEquals("panel/kartu gelap 5dp = dinding 2 + Klein 2 + bibir 1", listOf(2f, 2f, 1f), large.toList())
        assertEquals(listOf(0f, 0f, 0f), BrutalExtrusionMath.layersDp(-3f).toList())
        assertTrue("dinding tidak lebih tipis dari lapis Klein", large[0] >= large[1] && small[0] >= small[1])
    }

    @Test
    fun `dasar cekung gelap mendarat di Recessed Obsidian Well paket v5`() {
        val floor = brutalFloor(UltramarineDarkSurface, true)
        assertTrue("dasar ${ratio(floor, UltramarineDarkRecessed)} harus <= 1,1:1 dari Recessed", ratio(floor, UltramarineDarkRecessed) <= 1.1)
        assertTrue("dasar cekung lebih gelap dari kanvas", luminance(floor) < luminance(UltramarineDarkBackground))
    }

    @Test
    fun `penjaga sumber - bayangan gelap = tumpukan ekstrusi, tile dan panel memakai penggambar yang sama`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val well = codeOnly(File(dir, "theme/UltramarineWell.kt").readText())
        val tile = codeOnly(File(dir, "theme/BrutalTile.kt").readText())
        val fn = well.substringAfter("fun DrawScope.drawHardShadow(").substringBefore("fun Modifier.brutalShadow(")
        val rim = fn.indexOf("UltramarineDarkRim")
        val klein = fn.indexOf("color = UltramarineDarkKlein")
        val wall = fn.indexOf("UltramarineDarkExtrudeWall")
        assertTrue("tiga lapis harus ada", rim >= 0 && klein >= 0 && wall >= 0)
        assertTrue("urutan gambar: bibir terluar -> Klein -> dinding (tiap lapis digeser lebih sedikit)", rim < klein && klein < wall)
        assertTrue("brutalShadow (panel + mini player) memakai drawHardShadow", well.contains("drawHardShadow(outline, shift, color)"))
        assertTrue("bayangan tile memakai drawHardShadow", tile.contains("drawHardShadow(outline, shift, color)"))
        assertFalse("BrutalTile.kt tak lagi menggambar bayangan satu lapis sendiri", tile.contains("drawOutline("))
    }

    @Test
    fun `relief dibalik - dinding cekung lebih gelap dari permukaan, bibir terang hanya di mode gelap`() {
        assertTrue(luminance(brutalWallColor(true)) < luminance(UltramarineDarkSurface))
        assertEquals("dinding gelap solid", 1f, brutalWallColor(true).alpha, 0f)
        assertTrue("dinding terang = tinta berkekuatan >= 0,5", brutalWallColor(false).alpha >= 0.5f)
        assertTrue("bibir terang gelap tampak", brutalLipColor(true).alpha > 0f)
        assertEquals("mode terang tak punya warna lebih terang dari permukaan", 0f, brutalLipColor(false).alpha, 0f)
        assertTrue("dinding lebih tebal dari bibir dan bevel timbul", BrutalTileWall.value > BrutalCavityRim.value && BrutalTileWall.value > BrutalBevel.value)
        assertTrue("dinding tertekan tetap lebih tipis dari tile terkecil", BrutalTileWall.value < 6f)
    }

    @Test
    fun `mode gelap - tepi berarah dibalik saat cekung dan permukaan diam terangkat dari kanvas`() {
        // Batch 766 (paket v5): timbul = atas/kiri Bevel #3B465C + bawah/kanan Void; cekung = dibalik, bibir pantul Rim #2D3648.
        assertEquals(UltramarineDarkBevel, brutalEdgeTopLeft(true, false))
        assertEquals(UltramarineDarkCavity, brutalEdgeBottomRight(true, false))
        assertEquals(UltramarineDarkCavity, brutalEdgeTopLeft(true, true))
        assertEquals(UltramarineDarkRim, brutalEdgeBottomRight(true, true))
        assertEquals("mode terang tetap tinta seragam", brutalEdgeTopLeft(false, true), brutalEdgeBottomRight(false, false))
        val rest = brutalRestFace(UltramarineDarkSurface, true)
        assertEquals("permukaan timbul = Elevated Graphite Concrete", UltramarineDarkSurface, BrutalDarkRaisedFace)
        assertTrue("permukaan timbul lebih terang dari kanvas", luminance(rest) > luminance(UltramarineDarkBackground))
        assertTrue("aksen ${ratio(UltramarineDarkAccent, rest)}", ratio(UltramarineDarkAccent, rest) >= 3.0)
        assertTrue("Silver ${ratio(UltramarineDarkSilver, rest)}", ratio(UltramarineDarkSilver, rest) >= 4.5)
        assertTrue("cekung lebih gelap dari diam", luminance(brutalPressedFace(UltramarineDarkSurface, true)) < luminance(rest))
    }

    @Test
    fun `busur tile bundar saling melengkapi 360 derajat`() {
        val tl = BrutalTileMath.ARC_TOP_LEFT_START
        val br = BrutalTileMath.ARC_BOTTOM_RIGHT_START
        val sweep = BrutalTileMath.ARC_SWEEP
        assertEquals("kiri-atas berakhir tepat di awal kanan-bawah", br, (tl + sweep) % 360f, 0f)
        assertEquals("kanan-bawah berakhir tepat di awal kiri-atas", tl, (br + sweep) % 360f, 0f)
        assertEquals(360f, 2f * sweep, 0f)
    }

    @Test
    fun `indication Klein punya dua instans tetap dengan equals dan hashCode eksplisit`() {
        assertTrue(BrutalPressIndication.of(true) === BrutalPressIndication.Dark)
        assertTrue(BrutalPressIndication.of(false) === BrutalPressIndication.Light)
        assertEquals(BrutalPressIndication.Dark, BrutalPressIndication.of(true))
        assertFalse(BrutalPressIndication.Dark == BrutalPressIndication.Light)
        assertFalse(BrutalPressIndication.Dark.hashCode() == BrutalPressIndication.Light.hashCode())
        assertTrue("ketukan cepat harus tetap terlihat 60-200 ms", BrutalTileMath.PRESS_MIN_VISIBLE_MS in 60L..200L)
    }

    @Test
    fun `penjaga sumber - indication global, baris Pengaturan, dan tile bundar memakai efek cekung Klein`() {
        val dir = uiDir()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val theme = File(dir, "theme/Theme.kt").readText()
        assertTrue(theme.contains("if (identity == ThemeIdentity.ULTRAMARINE) BrutalPressIndication.of(isDark) else NeuDepthIndication"))
        assertTrue("LocalRippleConfiguration tetap null", theme.contains("LocalRippleConfiguration provides null"))
        val settings = codeOnly(File(dir, "SettingsComponents.kt").readText())
        // Batch 769 — wash datar 7% (`drawRect(wash)`) diganti sumur relief bersama; Klein tetap `drawBrutalPressed` di `settingsRowDepth`.
        assertEquals("settingsPressable + settingsToggleable", 2, Regex("\\.settingsRowDepth\\(touching\\)").findAll(settings).count())
        assertTrue("Klein tetap cekung brutalis", Regex("isUltramarineTheme\\(\\)\\)\\s*\\{\\s*return this\\.drawBehind \\{ if \\(touching\\.value\\) drawBrutalPressed\\(dark\\) \\}").containsMatchIn(settings))
        assertFalse("wash datar (cuma ripple) tak boleh kembali", settings.contains("drawRect(wash)"))
        val tile = codeOnly(File(dir, "theme/BrutalTile.kt").readText())
        assertTrue("tile timbul diam punya bevel, tertekan punya dinding", tile.contains("if (pressed) drawBrutalWalls(isDark, inset, round) else drawBrutalBevel(isDark, inset, round)"))
        assertTrue("dasar tertekan bertinta Klein", tile.contains(".background(if (pressed) brutalPressedFace(face, isDark) else brutalRestFace(face, isDark))"))
        assertFalse("tile tak boleh digeser (graphicsLayer memindahkan area sentuh -> neuInstantPress batal oleh slop)", tile.contains("graphicsLayer"))
    }
}
