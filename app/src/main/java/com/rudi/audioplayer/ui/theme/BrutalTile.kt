package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

// Batch 762 — Neo-Brutalist Klein FASE 3 (kedua mode, otonom per mode): TILE/BARIS + BILAH TAB berbahasa brutalis. Fase 1-2 hanya
// menyentuh PANEL (`frostedGlass()`); semua tile yang lewat mesin kedalaman Neumorphism (`neuSurface`/`neuRowTile`/`neuPressTile`:
// baris lagu, baris/grup Pengaturan, kartu Beranda, kartu Statistik, header grup Library) dan bilah tab (`neuTrough`/`neuSlidingKey`)
// masih bulat + bayangan Gaussian lembut. Di sini identitas Klein mengganti ketiganya dengan:
//
//   - bentuk potong (kiri-atas + kanan-bawah, sama dengan `UltramarineShapes`) yang ukuran potongnya mengikuti sisi pendek tile
//     (`BrutalTileMath.cutDp`), bukan satu konstanta: baris 64dp -> potong ~10dp, kartu besar -> 16dp (batas panel `UltramarineCutLg`);
//   - border 2dp (tinta / Ice) + bayangan keras padat sebesar 3-5dp (Klein di mode gelap, tinta di mode terang), tanpa blur;
//   - TEKAN (`pressed`/`held`) = tile "tenggelam": bayangan dilepas, dasar menggelap, dinding atas/kiri 3dp (+ bibir bawah/kanan di
//     mode gelap) — bahasa cekung yang sama dengan kaset fase 2, dalam SATU frame (tanpa tween);
//   - bilah tab = palung bertepi (dasar digelapkan + dinding cekung) berisi kunci geser bersudut potong bertepi 2dp + bayangan 2dp.
//
// Pintu masuk tunggal = mesin kedalaman (`TactileDepth.kt`): pemanggil (SongRow, SettingsGroup, kartu Beranda, MainActivity) TIDAK
// diubah. Bentuk bundar penuh (`CircleShape`: tombol kembali/ikon) tetap di mesin lama — tombol = fase 4. Pelat hero Now Playing
// memilih keluar (`brutal = false`) sampai bingkai artnya didesain ulang.
// Batch 763 — FASE 4 (efek tekan 3D): keluhan user "efek press cuma ripple, timbul/cekung 3D-nya mana?!". Akar: (1) baris dalam grup
// Pengaturan hanya wash 7%; (2) semua tombol/Surface non-tile memakai `NeuDepthIndication` (redaman gradien lembut); (3) tile fase 3
// tenggelam gelap-di-atas-gelap (dasar #080D16 + dinding #03050A) dan TIDAK punya relief saat diam. Kini satu bahasa untuk semua:
//   DIAM  = TIMBUL: bayangan keras + bevel dalam (bibir terang atas/kiri [mode gelap], bibir gelap bawah/kanan);
//   TEKAN = CEKUNG: bayangan lepas, dasar bertinta Klein (`brutalPressedFace`), dinding gelap 4dp atas/kiri + bibir terang bawah/kanan
//           (bevel DIBALIK); tile bundar memakai busur, bukan strip. Tombol/Surface/baris Pengaturan: [BrutalPressIndication] +
//           [drawBrutalPressed] (tinta + dinding), tahan minimal [BrutalTileMath.PRESS_MIN_VISIBLE_MS] agar ketukan cepat tetap terbaca.
// Tidak menggeser tile saat ditekan (graphicsLayer translasi memindahkan area sentuh: `neuInstantPress` membandingkan posisi dgn slop
// 8dp -> getar jari membatalkan tekan = kedip). Efek dipertahankan di fase GAMBAR (0 animasi, 0 gradien, 0 bitmap).
// ANGGARAN GPU (Batch 740, permanen): STATIS — 0 animasi, 0 shader, 0 blur/RenderEffect, 0 bitmap cache (mesin lama merender bitmap
// bayangan Gaussian per ukuran; jalur ini hanya jalur datar + garis). Geometri dibangun sekali per ukuran di `drawWithCache`.

/** Dinding gelap atas/kiri tile yang tenggelam (di dalam border). Batch 763: 3dp -> 4dp (cekung harus terbaca di perangkat). */
internal val BrutalTileWall = 5.dp

// Batch 764 — keluhan user "cekung/timbul menyatu dengan background gelap". Akar (hitungan WCAG): permukaan #111827 vs kanvas
// 1,1:1, dinding #03050A vs permukaan 1,15:1, dan border Ice SERAGAM di 4 sisi menenggelamkan arah cahaya. Mode gelap kini:
// permukaan diam terangkat + tepi BERARAH (timbul: atas/kiri terang, bawah/kanan gelap; cekung: dibalik). Mode terang tak berubah.
// (Warna tepi atas/kiri/bawah/kanan di bawah diganti Batch 766: Ice -> Bevel/Rim paket v5; arah cahayanya tetap.)

// Batch 766 — paket v5 (Calm Dark + anti-kamuflase): permukaan timbul = Elevated Graphite Concrete (`UltramarineDarkSurface` #1B212E,
// satu tingkat di atas kanvas #12161F). Keterpisahan siluet TIDAK lagi dari kontras permukaan saja, melainkan dari DWI-TEPI + ekstrusi:
//   TIMBUL: tepi atas/kiri Bevel #3B465C, tepi bawah/kanan Void #05070B, bibir dalam Bevel (alfa 0,6), bayangan bertingkat
//           (dinding #080A10 + Klein + bibir slate #2D3648; lihat `drawHardShadow`);
//   CEKUNG: dasar lebih gelap dari kanvas (`UltramarineDarkRecessed` #0B0E14), tepi atas/kiri Void, tepi bawah/kanan Rim #2D3648,
//           bibir dalam bawah/kanan Bevel.
// Garis struktural panel/ikon tetap alabaster #CBD5E1 (`brutalEdgeColor`); hanya tepi berarah tile yang beralih ke slate.

/** Permukaan tile diam mode gelap = permukaan timbul paket v5 (identik dengan `surface` skema gelap). */
internal val BrutalDarkRaisedFace = UltramarineDarkSurface

internal fun brutalRestFace(face: Color, isDark: Boolean): Color =
    if (isDark && face == UltramarineDarkSurface) BrutalDarkRaisedFace else face

internal fun brutalEdgeTopLeft(isDark: Boolean, sunken: Boolean): Color =
    if (!isDark) brutalEdgeColor(false) else if (sunken) UltramarineDarkCavity else UltramarineDarkBevel

internal fun brutalEdgeBottomRight(isDark: Boolean, sunken: Boolean): Color =
    if (!isDark) brutalEdgeColor(false) else if (sunken) UltramarineDarkRim else UltramarineDarkCavity

/** Bibir relief tile TIMBUL saat diam (di dalam border). */
internal val BrutalBevel = 2.dp

/** Bayangan kunci geser bilah tab (lebih tipis dari tile: ruang kunci di dalam palung sempit). */
internal val BrutalKeyShadowOffset = 2.dp

/** Logika murni (tanpa Compose) — dasar `BrutalTileTest`. Semua ukuran dalam dp kecuali dinyatakan lain. */
internal object BrutalTileMath {
    /** Potongan sudut = 5% sisi pendek (nyaris persegi, seragam widget), dijepit 2..4dp (4 = `UltramarineCutLg` panel) dan tak pernah > setengah sisi pendek. */
    const val CUT_RATIO = 0.05f
    const val CUT_MIN_DP = 2f
    const val CUT_MAX_DP = 4f

    /** Tile dengan sisi pendek >= ini dianggap besar (kartu): bayangan setara panel (4dp terang / 5dp gelap). */
    const val LARGE_MIN_SIDE_DP = 72f
    const val SHADOW_SMALL_DP = 3f
    const val SHADOW_LARGE_DP = 4f
    const val DARK_EXTRA_DP = 1f

    /** Campuran dasar tertekan/palung: warna permukaan menuju dinding cekung (gelap kuat: 0,73 = permukaan timbul #1B212E -> dasar cekung #0B0E14; terang tipis agar teks tetap >= 4,5:1). */
    const val FLOOR_MIX_DARK = 0.73f
    const val FLOOR_MIX_LIGHT = 0.07f

    /** Alfa dinding cekung mode terang (tinta penuh terlalu berat di atas kanvas terang). Batch 763: 0,32 -> 0,5. */
    const val WALL_ALPHA_LIGHT = 0.5f

    /** Tinta Klein pada dasar tertekan: seberapa jauh permukaan bergeser ke Klein (gelap tinggi agar cekung terbaca; teks tetap >= 4,5:1). */
    const val PRESS_MIX_DARK = 0.28f
    const val PRESS_MIX_LIGHT = 0.12f

    /** Relief tile timbul saat diam: bibir terang atas/kiri (hanya gelap — terang tak punya warna lebih terang dari permukaan). */
    const val BEVEL_HI_ALPHA_DARK = 0.6f
    const val BEVEL_LO_ALPHA_DARK = 0.85f
    const val BEVEL_LO_ALPHA_LIGHT = 0.16f

    /** Bibir terang bawah/kanan dasar cekung (mode gelap). */
    const val LIP_ALPHA_DARK = 1f

    /** Mode gelap: seberapa dalam permukaan turun ke Deep Cavity sebelum diberi tinta Klein. */
    const val PRESS_SINK_DARK = 0.85f

    /** Tombol aksen: penggelapan permukaan saat ditekan (ikon harus tetap terbaca). */
    const val ACCENT_SINK = 0.28f

    /** Ketukan secepat apa pun tetap menampilkan cekung selama ini (satu-dua frame tak terbaca mata). */
    const val PRESS_MIN_VISIBLE_MS = 90L

    /** Busur untuk tile bundar: separuh kiri-atas = 135..315 derajat (searah jarum jam dari jam 3), kanan-bawah = 315..135. */
    const val ARC_TOP_LEFT_START = 135f
    const val ARC_BOTTOM_RIGHT_START = 315f
    const val ARC_SWEEP = 180f

    fun cutDp(widthDp: Float, heightDp: Float): Float {
        val minSide = max(0f, min(widthDp, heightDp))
        return (minSide * CUT_RATIO).coerceIn(CUT_MIN_DP, CUT_MAX_DP).coerceAtMost(minSide / 2f)
    }

    fun isLarge(widthDp: Float, heightDp: Float): Boolean = min(widthDp, heightDp) >= LARGE_MIN_SIDE_DP

    fun shadowOffsetDp(widthDp: Float, heightDp: Float, isDark: Boolean): Float {
        val base = if (isLarge(widthDp, heightDp)) SHADOW_LARGE_DP else SHADOW_SMALL_DP
        return if (isDark) base + DARK_EXTRA_DP else base
    }

    fun floorMix(isDark: Boolean): Float = if (isDark) FLOOR_MIX_DARK else FLOOR_MIX_LIGHT

    fun pressMix(isDark: Boolean): Float = if (isDark) PRESS_MIX_DARK else PRESS_MIX_LIGHT

    /**
     * Poligon tile berpotong kiri-atas + kanan-bawah sebagai [x0, y0, ..., x5, y5] (6 titik searah jarum jam).
     * [mirrorX] = tata letak RTL: sudut yang dipotong ikut tercermin (sama dengan `CutCornerShape` topStart/bottomEnd).
     */
    fun cutPolygon(w: Float, h: Float, cut: Float, mirrorX: Boolean): FloatArray {
        val p = floatArrayOf(cut, 0f, w, 0f, w, h - cut, w - cut, h, 0f, h, 0f, cut)
        if (mirrorX) {
            var i = 0
            while (i < p.size) {
                p[i] = w - p[i]
                i += 2
            }
        }
        return p
    }
}

internal fun brutalEdgeColor(isDark: Boolean): Color = if (isDark) UltramarineDarkIce else UltramarineInk

internal fun brutalShadowColor(isDark: Boolean): Color = if (isDark) UltramarineDarkKlein else UltramarineInk

internal fun brutalWallColor(isDark: Boolean): Color =
    if (isDark) UltramarineDarkCavity else UltramarineInk.copy(alpha = BrutalTileMath.WALL_ALPHA_LIGHT)

/** Bibir terang bawah/kanan dasar cekung (mode terang tak punya warna lebih terang dari permukaan: transparan). */
internal fun brutalLipColor(isDark: Boolean): Color =
    if (isDark) UltramarineDarkBevel.copy(alpha = BrutalTileMath.LIP_ALPHA_DARK) else Color.Transparent

private fun brutalBevelHighColor(isDark: Boolean): Color =
    if (isDark) UltramarineDarkBevel.copy(alpha = BrutalTileMath.BEVEL_HI_ALPHA_DARK) else Color.Transparent

private fun brutalBevelLowColor(isDark: Boolean): Color =
    if (isDark) UltramarineDarkCavity.copy(alpha = BrutalTileMath.BEVEL_LO_ALPHA_DARK)
    else UltramarineInk.copy(alpha = BrutalTileMath.BEVEL_LO_ALPHA_LIGHT)

/** Tinta tekan: Klein (gelap: blok Electric Klein; terang: Klein Ultramarine). */
internal fun brutalTintColor(isDark: Boolean): Color = if (isDark) UltramarineDarkKlein else UltramarineAccent

/** Permukaan tile yang ditekan: [face] bergeser ke tinta Klein (jelas berbeda dari diam, dan bukan sekadar lebih gelap). */
internal fun brutalPressedFace(face: Color, isDark: Boolean): Color =
    lerp(
        if (isDark) lerp(face, UltramarineDarkCavity, BrutalTileMath.PRESS_SINK_DARK) else face,
        brutalTintColor(isDark),
        BrutalTileMath.pressMix(isDark)
    )

/** Dasar tile tertekan / palung bilah tab: [base] digeser menuju dinding cekung. */
internal fun brutalFloor(base: Color, isDark: Boolean): Color =
    lerp(base, if (isDark) UltramarineDarkCavity else UltramarineInk, BrutalTileMath.floorMix(isDark))

internal fun brutalCutPath(w: Float, h: Float, cut: Float, mirrorX: Boolean): Path {
    val p = BrutalTileMath.cutPolygon(w, h, cut, mirrorX)
    return Path().apply {
        moveTo(p[0], p[1])
        var i = 2
        while (i < p.size) {
            lineTo(p[i], p[i + 1])
            i += 2
        }
        close()
    }
}

/** Bentuk tile Klein: potongan menyesuaikan ukuran (lihat [BrutalTileMath.cutDp]). Outline `Generic` konveks (clip aman di API 31+). */
internal object BrutalTileShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val d = density.density
        val cut = BrutalTileMath.cutDp(size.width / d, size.height / d) * d
        return Outline.Generic(brutalCutPath(size.width, size.height, cut, layoutDirection == LayoutDirection.Rtl))
    }
}

/** Bundar penuh (tombol ikon) tetap bundar (Batch 763: kini ikut mesin brutalis); bentuk lain -> [BrutalTileShape] potong adaptif. */
internal fun brutalTileShapeFor(shape: Shape): Shape = if (shape == CircleShape) CircleShape else BrutalTileShape

/** Bayangan keras tile: salinan bentuk, digeser kanan-bawah sebesar [BrutalTileMath.shadowOffsetDp] (gelap: tumpukan ekstrusi v5, lihat `drawHardShadow`). Digambar di belakang, di luar batas. */
private fun Modifier.brutalTileShadow(shape: Shape, isDark: Boolean): Modifier = drawWithCache {
    val d = density
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = BrutalTileMath.shadowOffsetDp(size.width / d, size.height / d, isDark) * d
    val color = brutalShadowColor(isDark)
    onDrawBehind {
        drawHardShadow(outline, shift, color)
    }
}

/** Pita relief satu sisi: separuh kiri-atas ([topLeft] = true) atau kanan-bawah. Persegi = dua strip; bundar = busur searah tepi. */
private fun DrawScope.drawEdgeBand(color: Color, topLeft: Boolean, inset: Float, thick: Float, round: Boolean) {
    if (color.alpha <= 0f || thick <= 0f) return
    val w = size.width
    val h = size.height
    if (round) {
        val d = min(w, h) - 2f * inset - thick
        if (d <= 0f) return
        drawArc(
            color = color,
            startAngle = if (topLeft) BrutalTileMath.ARC_TOP_LEFT_START else BrutalTileMath.ARC_BOTTOM_RIGHT_START,
            sweepAngle = BrutalTileMath.ARC_SWEEP,
            useCenter = false,
            topLeft = Offset((w - d) / 2f, (h - d) / 2f),
            size = Size(d, d),
            style = Stroke(width = thick)
        )
    } else if (topLeft) {
        drawRect(color, Offset(inset, inset), Size(w - inset, thick))
        drawRect(color, Offset(inset, inset), Size(thick, h - inset))
    } else {
        drawRect(color, Offset(inset, h - inset - thick), Size(w - inset, thick))
        drawRect(color, Offset(w - inset - thick, inset), Size(thick, h - inset))
    }
}

/** Dinding CEKUNG di DALAM border (tinggi: gelap tebal atas/kiri [BrutalTileWall], bibir terang bawah/kanan). Dipakai tile tertekan + palung. */
internal fun DrawScope.drawBrutalWalls(isDark: Boolean, inset: Float, round: Boolean) {
    drawEdgeBand(brutalWallColor(isDark), true, inset, BrutalTileWall.toPx(), round)
    drawEdgeBand(brutalLipColor(isDark), false, inset, BrutalCavityRim.toPx(), round)
}

/** Relief TIMBUL tile diam: bibir terang atas/kiri (gelap saja), bibir gelap bawah/kanan — kebalikan [drawBrutalWalls]. */
private fun DrawScope.drawBrutalBevel(isDark: Boolean, inset: Float, round: Boolean) {
    drawEdgeBand(brutalBevelHighColor(isDark), true, inset, BrutalBevel.toPx(), round)
    drawEdgeBand(brutalBevelLowColor(isDark), false, inset, BrutalBevel.toPx(), round)
}

/**
 * Keadaan TEKAN untuk area tanpa permukaan sendiri (baris Pengaturan, indication global): tinta Klein tembus pandang + dinding
 * cekung. [inset] = lebar border pemilik (0 bila tak ada). Dipanggil dari fase gambar; tak mengalokasikan apa pun.
 */
internal fun DrawScope.drawBrutalPressed(isDark: Boolean, inset: Float = 0f) {
    drawRect(brutalTintColor(isDark).copy(alpha = BrutalTileMath.pressMix(isDark)))
    drawBrutalWalls(isDark, inset, false)
}

private fun Modifier.brutalRelief(pressed: Boolean, round: Boolean, isDark: Boolean): Modifier = drawBehind {
    val inset = BrutalBorderWidth.toPx()
    if (pressed) drawBrutalWalls(isDark, inset, round) else drawBrutalBevel(isDark, inset, round)
}

private fun Modifier.brutalInsetWalls(isDark: Boolean): Modifier = drawBehind {
    drawBrutalWalls(isDark, BrutalBorderWidth.toPx(), false)
}

/** Separuh tepi poligon potong: atas/kiri ([topLeft]) atau kanan/bawah. */
internal fun brutalEdgePath(w: Float, h: Float, cut: Float, mirrorX: Boolean, topLeft: Boolean): Path {
    val p = BrutalTileMath.cutPolygon(w, h, cut, mirrorX)
    val order = if (topLeft) intArrayOf(4, 5, 0, 1) else intArrayOf(1, 2, 3, 4)
    return Path().apply {
        moveTo(p[2 * order[0]], p[2 * order[0] + 1])
        for (i in 1 until order.size) lineTo(p[2 * order[i]], p[2 * order[i] + 1])
    }
}

/** Garis tepi 2dp BERARAH di atas isi (pasang SESUDAH `.clip`: separuh luar garis terpotong). */
internal fun Modifier.brutalEdges(isDark: Boolean, sunken: Boolean, round: Boolean): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val d = density
    val cut = BrutalTileMath.cutDp(w / d, h / d) * d
    val mirror = layoutDirection == LayoutDirection.Rtl
    val topPath = brutalEdgePath(w, h, cut, mirror, true)
    val bottomPath = brutalEdgePath(w, h, cut, mirror, false)
    val topColor = brutalEdgeTopLeft(isDark, sunken)
    val bottomColor = brutalEdgeBottomRight(isDark, sunken)
    val stroke = Stroke(width = BrutalBorderWidth.toPx() * 2f)
    onDrawWithContent {
        drawContent()
        if (round) {
            drawArc(topColor, BrutalTileMath.ARC_TOP_LEFT_START, BrutalTileMath.ARC_SWEEP, false, style = stroke)
            drawArc(bottomColor, BrutalTileMath.ARC_BOTTOM_RIGHT_START, BrutalTileMath.ARC_SWEEP, false, style = stroke)
        } else {
            drawPath(topPath, topColor, style = stroke)
            drawPath(bottomPath, bottomColor, style = stroke)
        }
    }
}

/** Bingkai CEKUNG di atas gambar (sampul Now Playing): tepi berarah + dinding atas/kiri. */
internal fun Modifier.brutalSunkenFrame(isDark: Boolean): Modifier =
    this.brutalEdges(isDark, true, false).drawWithContent {
        drawContent()
        drawBrutalWalls(isDark, BrutalBorderWidth.toPx(), false)
    }

/** Tombol aksi utama (play/pause): blok aksen bersudut potong, timbul saat diam, cekung saat ditekan. Statis. */
internal fun Modifier.brutalAccentKey(accent: Color, pressed: Boolean, isDark: Boolean): Modifier = this
    .then(if (pressed) Modifier else Modifier.brutalTileShadow(BrutalTileShape, isDark))
    .clip(BrutalTileShape)
    .brutalEdges(isDark, pressed, false)
    .background(
        if (pressed) lerp(accent.copy(alpha = 1f), UltramarineDarkCavity, BrutalTileMath.ACCENT_SINK) else accent.copy(alpha = 1f)
    )
    .brutalRelief(pressed, false, isDark)

/**
 * Tile brutalis. Mengisi fungsi `neuDepth` untuk identitas Klein: permukaan OPAK [face] digambar di sini, jadi node ini TIDAK boleh
 * punya `.background()` permukaan lagi (sama kontrak `neuRowTile`); `.clip(shape)` ada di dalamnya, sehingga modifier sesudahnya
 * (highlight baris diputar, `clickable`) ter-clip ke bentuk tile. Urutan: bayangan (luar, di belakang; hilang saat [pressed]) ->
 * border (di atas isi) -> clip -> permukaan (bertinta Klein saat [pressed]) -> relief (bevel timbul / dinding cekung).
 */
@Composable
internal fun Modifier.brutalTile(
    face: Color = MaterialTheme.colorScheme.surface,
    pressed: Boolean = false,
    shape: Shape = BrutalTileShape,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier = this
    .then(if (pressed) Modifier else Modifier.brutalTileShadow(shape, isDark))
    .clip(shape)
    .brutalEdges(isDark, pressed, shape == CircleShape)
    .background(if (pressed) brutalPressedFace(face, isDark) else brutalRestFace(face, isDark))
    .brutalRelief(pressed, shape == CircleShape, isDark)

/**
 * Palung bilah tab: dasar [base] digelapkan + dinding cekung, dalam border. Pengganti `neuTrough` untuk Klein; sudah memuat `.clip`
 * (modifier sesudahnya — kunci geser, ikon — ter-clip ke palung).
 */
@Composable
internal fun Modifier.brutalTrough(
    base: Color,
    shape: Shape = BrutalTileShape,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier = this
    .clip(shape)
    .brutalEdges(isDark, true, shape == CircleShape)
    .background(brutalFloor(base, isDark))
    .brutalInsetWalls(isDark)

/**
 * Kunci geser bilah tab (pengganti `neuSlidingKey` untuk Klein): blok [base] bersudut potong + border 2dp + bayangan keras
 * [BrutalKeyShadowOffset]. Digambar di BELAKANG ikon/label. [position] = pusat kunci dalam satuan tab (0,5 = tengah tab pertama),
 * dibaca di fase GAMBAR lewat `rememberUpdatedState` (0 rekomposisi per frame; lambda baru tiap rekomposisi tak membuang cache).
 */
@Composable
internal fun Modifier.brutalSlidingKey(
    base: Color,
    count: Int,
    widthFraction: Float,
    heightFraction: Float,
    isDark: Boolean,
    position: () -> Float
): Modifier {
    val pos = rememberUpdatedState(position)
    return this.drawWithCache {
        val d = density
        val slotW = size.width / count.coerceAtLeast(1)
        val kw = slotW * widthFraction
        val kh = size.height * heightFraction
        if (kw < 4f || kh < 4f) {
            onDrawBehind { }
        } else {
            val cut = BrutalTileMath.cutDp(kw / d, kh / d) * d
            val keyPath = brutalCutPath(kw, kh, cut, layoutDirection == LayoutDirection.Rtl)
            val borderPx = BrutalBorderWidth.toPx()
            val shift = BrutalKeyShadowOffset.toPx()
            val mirror = layoutDirection == LayoutDirection.Rtl
            val topPath = brutalEdgePath(kw, kh, cut, mirror, true)
            val bottomPath = brutalEdgePath(kw, kh, cut, mirror, false)
            val topColor = brutalEdgeTopLeft(isDark, false)
            val bottomColor = brutalEdgeBottomRight(isDark, false)
            val shadow = brutalShadowColor(isDark)
            val top = (size.height - kh) / 2f
            val half = kw / 2f
            onDrawBehind {
                val cx = (pos.value.invoke() * slotW).coerceIn(half, max(half, size.width - half))
                translate(left = cx - half, top = top) {
                    translate(left = shift, top = shift) { drawPath(keyPath, shadow) }
                    drawPath(keyPath, base)
                    clipPath(keyPath) {
                        drawPath(topPath, topColor, style = Stroke(width = borderPx * 2f))
                        drawPath(bottomPath, bottomColor, style = Stroke(width = borderPx * 2f))
                    }
                }
            }
        }
    }
}

/** Bayangan keras panel di LUAR `.clip(...)` pemanggil (mis. mini player): ukuran/warna sama persis dengan `frostedGlass()` Klein. */
@Composable
internal fun Modifier.brutalPanelShadow(shape: Shape, isDark: Boolean = LocalIsDarkTheme.current): Modifier =
    this.brutalShadow(shape, brutalShadowColor(isDark), if (isDark) BrutalShadowOffsetDark else BrutalShadowOffset)

/**
 * Batch 763 — pengganti `NeuDepthIndication` (redaman gradien lembut = "cuma ripple") untuk identitas Klein: pada tekan, area klik jadi
 * CEKUNG — tinta Klein tembus pandang + dinding gelap atas/kiri + bibir terang bawah/kanan ([drawBrutalPressed]), MASUK instan dan
 * bertahan minimal [BrutalTileMath.PRESS_MIN_VISIBLE_MS] (ketukan cepat tetap terbaca). Berlaku untuk semua tombol/Surface/clickable yang
 * membaca `LocalIndication` (IconButton, FilledIconButton, saklar, chip, baris Pengaturan toggle); tile `neuPressTile` memakai
 * `indication = null` karena sudah tenggelam sendiri. Dua instans tetap ([Dark]/[Light]); `equals`/`hashCode` eksplisit (log_fail_425).
 */
internal class BrutalPressIndication private constructor(private val isDark: Boolean) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = BrutalPressNode(interactionSource, isDark)

    override fun equals(other: Any?): Boolean = other is BrutalPressIndication && other.isDark == isDark

    override fun hashCode(): Int = if (isDark) -3 else -4

    companion object {
        val Dark = BrutalPressIndication(true)
        val Light = BrutalPressIndication(false)

        fun of(isDark: Boolean): BrutalPressIndication = if (isDark) Dark else Light
    }
}

private class BrutalPressNode(
    private val interactionSource: InteractionSource,
    private val isDark: Boolean
) : Modifier.Node(), DrawModifierNode {
    private var pressed by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            var held = 0
            var downAtNanos = 0L
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        held++
                        downAtNanos = System.nanoTime()
                        pressed = true
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        held = (held - 1).coerceAtLeast(0)
                        if (held == 0) {
                            val remainingMs = BrutalTileMath.PRESS_MIN_VISIBLE_MS - (System.nanoTime() - downAtNanos) / 1_000_000L
                            if (remainingMs > 0L) {
                                launch {
                                    delay(remainingMs)
                                    if (held == 0) pressed = false
                                }
                            } else {
                                pressed = false
                            }
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (pressed) drawBrutalPressed(isDark)
    }
}
