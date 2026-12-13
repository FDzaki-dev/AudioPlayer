package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
// ANGGARAN GPU (Batch 740, permanen): STATIS — 0 animasi, 0 shader, 0 blur/RenderEffect, 0 bitmap cache (mesin lama merender bitmap
// bayangan Gaussian per ukuran; jalur ini hanya jalur datar + garis). Geometri dibangun sekali per ukuran di `drawWithCache`.

/** Dinding gelap atas/kiri tile yang tenggelam (di dalam border). */
internal val BrutalTileWall = 3.dp

/** Bayangan kunci geser bilah tab (lebih tipis dari tile: ruang kunci di dalam palung sempit). */
internal val BrutalKeyShadowOffset = 2.dp

/** Logika murni (tanpa Compose) — dasar `BrutalTileTest`. Semua ukuran dalam dp kecuali dinyatakan lain. */
internal object BrutalTileMath {
    /** Potongan sudut = 16% sisi pendek, dijepit 6..16dp (16 = `UltramarineCutLg` panel) dan tak pernah > setengah sisi pendek. */
    const val CUT_RATIO = 0.16f
    const val CUT_MIN_DP = 6f
    const val CUT_MAX_DP = 16f

    /** Tile dengan sisi pendek >= ini dianggap besar (kartu): bayangan setara panel (4dp terang / 5dp gelap). */
    const val LARGE_MIN_SIDE_DP = 72f
    const val SHADOW_SMALL_DP = 3f
    const val SHADOW_LARGE_DP = 4f
    const val DARK_EXTRA_DP = 1f

    /** Campuran dasar tertekan/palung: warna permukaan menuju dinding cekung (gelap kuat, terang tipis agar teks tetap >= 4,5:1). */
    const val FLOOR_MIX_DARK = 0.55f
    const val FLOOR_MIX_LIGHT = 0.07f

    /** Alfa dinding cekung mode terang (tinta penuh terlalu berat di atas kanvas terang). */
    const val WALL_ALPHA_LIGHT = 0.32f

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

private fun brutalWallColor(isDark: Boolean): Color =
    if (isDark) UltramarineDarkCavity else UltramarineInk.copy(alpha = BrutalTileMath.WALL_ALPHA_LIGHT)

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

/** Bundar penuh (tombol ikon) tetap di mesin lama sampai fase 4 (tombol timbul-ke-cekung). */
internal fun brutalTileEligible(shape: Shape): Boolean = shape != CircleShape

/** Bayangan keras tile: salinan bentuk, digeser kanan-bawah sebesar [BrutalTileMath.shadowOffsetDp]. Digambar di belakang, di luar batas. */
private fun Modifier.brutalTileShadow(shape: Shape, isDark: Boolean): Modifier = drawWithCache {
    val d = density
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = BrutalTileMath.shadowOffsetDp(size.width / d, size.height / d, isDark) * d
    val color = brutalShadowColor(isDark)
    onDrawBehind {
        translate(left = shift, top = shift) {
            drawOutline(outline = outline, color = color)
        }
    }
}

/** Dinding cekung di DALAM border: gelap atas/kiri [BrutalTileWall]; mode gelap + bibir terang bawah/kanan (sama kaset fase 2). */
private fun Modifier.brutalInsetWalls(isDark: Boolean): Modifier = drawBehind {
    val inset = BrutalBorderWidth.toPx()
    val wall = BrutalTileWall.toPx()
    val color = brutalWallColor(isDark)
    drawRect(color, Offset(inset, inset), Size(size.width - inset, wall))
    drawRect(color, Offset(inset, inset), Size(wall, size.height - inset))
    if (isDark) {
        val rim = BrutalCavityRim.toPx()
        drawRect(UltramarineDarkSurfaceVariant, Offset(inset, size.height - inset - rim), Size(size.width - inset, rim))
        drawRect(UltramarineDarkSurfaceVariant, Offset(size.width - inset - rim, inset), Size(rim, size.height - inset))
    }
}

/**
 * Tile brutalis. Mengisi fungsi `neuDepth` untuk identitas Klein: permukaan OPAK [face] digambar di sini, jadi node ini TIDAK boleh
 * punya `.background()` permukaan lagi (sama kontrak `neuRowTile`); `.clip(shape)` ada di dalamnya, sehingga modifier sesudahnya
 * (highlight baris diputar, `clickable`) ter-clip ke bentuk tile. Urutan: bayangan (luar, di belakang) -> border (di atas isi) ->
 * clip -> permukaan -> dinding cekung bila [pressed].
 */
@Composable
internal fun Modifier.brutalTile(
    face: Color = MaterialTheme.colorScheme.surface,
    pressed: Boolean = false,
    shape: Shape = BrutalTileShape,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier = this
    .then(if (pressed) Modifier else Modifier.brutalTileShadow(shape, isDark))
    .border(BrutalBorderWidth, brutalEdgeColor(isDark), shape)
    .clip(shape)
    .background(if (pressed) brutalFloor(face, isDark) else face)
    .then(if (pressed) Modifier.brutalInsetWalls(isDark) else Modifier)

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
    .border(BrutalBorderWidth, brutalEdgeColor(isDark), shape)
    .clip(shape)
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
            val edge = brutalEdgeColor(isDark)
            val shadow = brutalShadowColor(isDark)
            val top = (size.height - kh) / 2f
            val half = kw / 2f
            onDrawBehind {
                val cx = (pos.value.invoke() * slotW).coerceIn(half, max(half, size.width - half))
                translate(left = cx - half, top = top) {
                    translate(left = shift, top = shift) { drawPath(keyPath, shadow) }
                    drawPath(keyPath, base)
                    clipPath(keyPath) { drawPath(keyPath, edge, style = Stroke(width = borderPx * 2f)) }
                }
            }
        }
    }
}

/** Bayangan keras panel di LUAR `.clip(...)` pemanggil (mis. mini player): ukuran/warna sama persis dengan `frostedGlass()` Klein. */
@Composable
internal fun Modifier.brutalPanelShadow(shape: Shape, isDark: Boolean = LocalIsDarkTheme.current): Modifier =
    this.brutalShadow(shape, brutalShadowColor(isDark), if (isDark) BrutalShadowOffsetDark else BrutalShadowOffset)
