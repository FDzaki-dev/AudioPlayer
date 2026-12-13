package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

// Batch 761 — Neo-Brutalist Klein MODE GELAP, FASE 2: relief CEKUNG (-Z) per panel (paket v4 bagian 4C + 7: `.nb-recessed-panel`,
// lubang baut bekisting, `.nb-engraved-divider`). Fase 1 (Batch 760) membuat panel = lempeng TIMBUL (+Z): border Ice 2dp +
// bayangan keras Klein. Fase ini menanam kaset CEKUNG di dalam lempeng itu (Nested Dual-Depth, paket 4C.4):
//
//   - dinding atas + kiri kaset = Deep Cavity Shadow `#03050A` (tebal 4dp), bibir bawah + kanan = Rim Highlight `#1E293B` (1,5dp):
//     satu sumber cahaya atas-kiri 45 derajat, tanpa blur, tanpa putih murni, matte (paket 4A + 4D);
//   - dasar kaset sedikit lebih gelap dari lempeng (`#03050A` alfa 0,28) supaya tampak masuk ke dalam;
//   - empat lubang baut 5dp di sudut (hanya panel besar), bibir terang 1dp di sisi bawah-kanan tiap lubang;
//   - pembagi alur ukiran 3dp (2dp gelap + 1dp bibir) menggantikan garis rambut pada pembagi Pengaturan.
//
// ANGGARAN GPU (Batch 740, permanen): STATIS — nol animasi, nol shader runtime, nol blur/RenderEffect. Geometri (jalur kaset +
// dua bingkai luar) dibangun SEKALI per ukuran di `drawWithCache`; tiap gambar hanya satu `clipPath` + 3 isi datar + 8 persegi.
// Tepi keras butuh resolusi penuh, jadi TIDAK dibakar ke bitmap kecil seperti bayangan lembut `TactileDepth`.
// Hanya mode gelap Klein (`isUltramarine && isDark`); mode terang dan identitas lain tak tersentuh.

/** Jarak kaset dari tepi panel: border 2dp + bibir lempeng 3dp. */
internal val BrutalCavityInset = BrutalBorderWidth + 3.dp

/** Tebal dinding gelap atas/kiri kaset. */
internal val BrutalCavityWall = 5.dp

/** Tebal bibir terang bawah/kanan kaset. */
internal val BrutalCavityRim = 2.dp

/** Sisi persegi lubang baut. */
internal val BrutalTieHole = 5.dp

/** Jarak pusat lubang baut dari tepi panel (di luar garis potong sudut `UltramarineCutLg` 16dp, di dalam kaset). */
internal val BrutalTieHoleMargin = 16.dp

/** Tinggi total pembagi alur: 2dp gelap + 1dp bibir. */
internal val BrutalGrooveDepth = 2.dp
internal val BrutalGrooveRim = 1.dp

/** Alfa pelat dasar kaset (di atas warna lempeng apa pun yang dipakai pemanggil). */
internal const val BrutalCavityFloorAlpha = 0.45f

/** Batch 764: bibir bawah/kanan terang (dulu #1E293B = 1,2:1 di atas lempeng, tak terlihat). */
private val BrutalReliefRimColor = UltramarineDarkIce.copy(alpha = 0.34f)

/** Logika murni (tanpa Compose) — dasar `BrutalReliefTest`. Semua ukuran dalam dp kecuali dinyatakan lain. */
internal object BrutalReliefMath {
    /** Kaset hanya untuk panel yang cukup besar; bilah (mini player) dan chip kecil tetap lempeng polos. */
    const val CAVITY_MIN_WIDTH_DP = 160f
    const val CAVITY_MIN_HEIGHT_DP = 96f

    /** Lubang baut hanya untuk panel besar (kartu penuh, sheet) supaya tak bertabrakan dengan isi bertepi rapat. */
    const val HOLES_MIN_WIDTH_DP = 220f
    const val HOLES_MIN_HEIGHT_DP = 140f

    fun showCavity(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= CAVITY_MIN_WIDTH_DP && heightDp >= CAVITY_MIN_HEIGHT_DP

    fun showTieHoles(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= HOLES_MIN_WIDTH_DP && heightDp >= HOLES_MIN_HEIGHT_DP

    /** Pusat 4 lubang baut (kiri-atas, kanan-atas, kiri-bawah, kanan-bawah) sebagai [x0, y0, x1, y1, x2, y2, x3, y3] dalam px. */
    fun tieHoleCenters(widthPx: Float, heightPx: Float, marginPx: Float): FloatArray = floatArrayOf(
        marginPx, marginPx,
        widthPx - marginPx, marginPx,
        marginPx, heightPx - marginPx,
        widthPx - marginPx, heightPx - marginPx
    )
}

private fun Outline.toBrutalPath(): Path {
    val o = this
    return when (o) {
        is Outline.Rectangle -> Path().apply { addRect(o.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(o.roundRect) }
        is Outline.Generic -> o.path
    }
}

/**
 * Kaset cekung di dalam panel. Dipasang SESUDAH `background(...)` dan SEBELUM `border(...)` (lihat `frostedGlass()`): tergambar di
 * belakang konten anak, di atas warna lempeng. Bentuk kaset = [shape] pada ukuran panel dikurangi [BrutalCavityInset] di tiap sisi.
 * Teknik bayangan-dalam: bingkai "di luar kaset" (EvenOdd) digeser lalu dipotong ke kaset — geser kanan-bawah = dinding gelap
 * atas/kiri, geser kiri-atas = bibir terang bawah/kanan.
 */
internal fun Modifier.brutalCavity(shape: Shape): Modifier = drawWithCache {
    val widthPx = size.width
    val heightPx = size.height
    if (!BrutalReliefMath.showCavity(widthPx / density, heightPx / density)) {
        onDrawBehind { }
    } else {
        val inset = BrutalCavityInset.toPx()
        val wall = BrutalCavityWall.toPx()
        val rim = BrutalCavityRim.toPx()
        val inner = shape.createOutline(
            Size(widthPx - 2f * inset, heightPx - 2f * inset),
            layoutDirection,
            this
        ).toBrutalPath()
        val cavity = Path().apply { addPath(inner, Offset(inset, inset)) }
        val pad = 48f * density
        fun outside(dx: Float, dy: Float): Path = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(-pad + dx, -pad + dy, widthPx + pad + dx, heightPx + pad + dy))
            addPath(cavity, Offset(dx, dy))
        }
        val rimFrame = outside(-rim, -rim)
        val wallFrame = outside(wall, wall)
        val holes = if (BrutalReliefMath.showTieHoles(widthPx / density, heightPx / density)) {
            BrutalReliefMath.tieHoleCenters(widthPx, heightPx, BrutalTieHoleMargin.toPx())
        } else {
            null
        }
        val half = BrutalTieHole.toPx() / 2f
        val holeSize = Size(2f * half, 2f * half)
        val holeRim = BrutalGrooveRim.toPx()
        onDrawBehind {
            clipPath(cavity) {
                drawPath(cavity, UltramarineDarkCavity.copy(alpha = BrutalCavityFloorAlpha))
                drawPath(rimFrame, BrutalReliefRimColor)
                drawPath(wallFrame, UltramarineDarkCavity)
            }
            if (holes != null) {
                var i = 0
                while (i < holes.size) {
                    val cx = holes[i]
                    val cy = holes[i + 1]
                    drawRect(BrutalReliefRimColor, Offset(cx - half + holeRim, cy - half + holeRim), holeSize)
                    drawRect(UltramarineDarkCavity, Offset(cx - half, cy - half), holeSize)
                    i += 2
                }
            }
        }
    }
}

/**
 * Pembagi alur ukiran (paket 7: `.nb-engraved-divider`): 2dp Deep Cavity di atas + 1dp Rim di bawah, selebar penuh. Statis,
 * satu `drawBehind` dua persegi. Dipakai `SettingsDivider` hanya di mode gelap Klein.
 */
@Composable
internal fun EngravedGrooveDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BrutalGrooveDepth + BrutalGrooveRim)
            .drawBehind {
                val groove = BrutalGrooveDepth.toPx()
                drawRect(UltramarineDarkCavity, Offset.Zero, Size(size.width, groove))
                drawRect(BrutalReliefRimColor, Offset(0f, groove), Size(size.width, BrutalGrooveRim.toPx()))
            }
    )
}
