package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.R
import kotlin.math.min

// Batch 758 — ULTRAMARINE, "sumur bertingkat" (stepwell/baoli): dua lapisan.
//
// (1) LATAR BERGAMBAR — `UltramarineWellBackdrop()`: gambar sumur dilihat dari atas (cincin segi-delapan bersudut potong yang
// menyempit ke air di dasar; cahaya dari kiri-atas, butir batu, patina), satu berkas WebP 720x1560 (~22 KB) di
// `res/drawable-nodpi/bg_ultramarine_stepwell.webp`, ditambah selubung gradien Abyss tipis supaya teks langsung di atas
// latar tetap >= 4,5:1 (terang piksel 99,9% setelah selubung: kontras teks #EAF0FF 5,9:1 — hitungan offline).
// ANGGARAN GPU (aturan permanen Batch 740): gambar STATIS di lapisan perangkat keras (`CompositingStrategy.Offscreen` =
// dirender sekali ke tekstur, tiap frame cuma 1x blit), 0 animasi, 0 shader runtime, 0 blur/RenderEffect.
//
// (2) RELIEF UNDAK — `stepwellRelief()`: tiap panel kaca (`frostedGlass()`, BlurUtils.kt) mendapat 3 undakan yang MENURUN ke
// dalam seperti dinding sumur: tiap undakan menggelapkan lantai sedikit (alpha kecil bertumpuk -> tengah panel = dasar sumur),
// dinding atas+kiri (menghadap menjauh dari cahaya kiri-atas) digaris bayangan, dinding bawah+kanan (menghadap cahaya)
// digaris sorot kapur — terbalik dari emboss timbul, itulah yang membuatnya terbaca CEKUNG, bukan tombol menonjol. Geometri
// cuma poligon 6 titik per undakan, dibangun SEKALI per ukuran (`drawWithCache`), digambar 3 isi + 6 garis hairline.

/** Ukuran sudut potong (dp) tiap tingkat `Shapes` Ultramarine — sumber tunggal bagi `UltramarineShapes` (Theme.kt) dan relief. */
internal val UltramarineCutXs = 3.dp
internal val UltramarineCutSm = 6.dp
internal val UltramarineCutMd = 10.dp
internal val UltramarineCutLg = 16.dp
internal val UltramarineCutXl = 22.dp

/** Jumlah undakan relief per panel dan lebar tiap undakan. Band total = 3 x 2,5dp = 7,5dp dari tepi panel. */
internal const val STEPWELL_STEPS = 3
internal val StepwellStepWidth = 2.5.dp

// Geser sejajar sisi potong 45 derajat ke dalam sejauh d memendekkan kaki potong sebesar d*(2 - sqrt(2)) = 0,5858 d.
private const val CUT_SHRINK_PER_INSET = 0.5858f
private const val STEP_FLOOR_ALPHA = 0.09f
private const val STEP_SHADOW_ALPHA = 0.55f
private const val STEP_LIGHT_ALPHA = 0.26f
private const val STEP_LIGHT_FALLOFF = 0.05f

/** Kaki potong undakan yang digeser [insetPx] ke dalam dari panel berkaki potong [cutPx]; tak pernah negatif. Murni -> teruji. */
internal fun stepwellCut(cutPx: Float, insetPx: Float): Float = (cutPx - CUT_SHRINK_PER_INSET * insetPx).coerceAtLeast(0f)

/** Banyak undakan yang muat: undakan dibuang bila inset dua sisinya melewati setengah sisi terpendek (panel kecil tak jadi bubur). */
internal fun stepwellFittingSteps(widthPx: Float, heightPx: Float, stepPx: Float, maxSteps: Int = STEPWELL_STEPS): Int {
    if (stepPx <= 0f) return 0
    var n = 0
    for (k in 1..maxSteps) {
        if (stepPx * k * 2f >= min(widthPx, heightPx) * 0.5f) break
        n = k
    }
    return n
}

private class StepRing(val floor: Path, val shadowEdge: Path, val lightEdge: Path)

private fun buildStepRing(width: Float, height: Float, inset: Float, cut: Float): StepRing {
    val x0 = inset
    val y0 = inset
    val x1 = width - inset
    val y1 = height - inset
    // Sudut potong kiri-atas + kanan-bawah (sama dengan `UltramarineShapes`); dua sudut lain siku.
    val floor = Path().apply {
        moveTo(x0 + cut, y0)
        lineTo(x1, y0)
        lineTo(x1, y1 - cut)
        lineTo(x1 - cut, y1)
        lineTo(x0, y1)
        lineTo(x0, y0 + cut)
        close()
    }
    // Dinding menghadap menjauh dari cahaya (atas + kiri + potongan kiri-atas) -> bayangan.
    val shadowEdge = Path().apply {
        moveTo(x1, y0)
        lineTo(x0 + cut, y0)
        lineTo(x0, y0 + cut)
        lineTo(x0, y1)
    }
    // Dinding menghadap cahaya (kanan + potongan kanan-bawah + bawah) -> sorot.
    val lightEdge = Path().apply {
        moveTo(x1, y0)
        lineTo(x1, y1 - cut)
        lineTo(x1 - cut, y1)
        lineTo(x0, y1)
    }
    return StepRing(floor, shadowEdge, lightEdge)
}

/**
 * Relief undak sumur untuk panel berbentuk `UltramarineShapes` ([cut] = kaki potong panel itu). Digambar DI BELAKANG konten
 * (`onDrawBehind`) sehingga pemanggil menaruhnya setelah `background(...)` dan sebelum `border(...)`. Statis; tanpa
 * animasi/blur. Ukuran 0 atau panel terlalu kecil = tak menggambar apa pun.
 */
internal fun Modifier.stepwellRelief(
    cut: Dp = UltramarineCutLg,
    stepWidth: Dp = StepwellStepWidth
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val stepPx = stepWidth.toPx()
    val cutPx = cut.toPx()
    val count = stepwellFittingSteps(w, h, stepPx)
    val rings = ArrayList<StepRing>(count)
    for (k in 1..count) {
        val inset = stepPx * k
        rings.add(buildStepRing(w, h, inset, stepwellCut(cutPx, inset)))
    }
    val hairline = 1.dp.toPx()
    val floorColor = UltramarineAbyss.copy(alpha = STEP_FLOOR_ALPHA)
    val shadowColor = UltramarineAbyss.copy(alpha = STEP_SHADOW_ALPHA)
    onDrawBehind {
        rings.forEachIndexed { index, ring ->
            drawPath(ring.floor, color = floorColor)
            drawPath(ring.shadowEdge, color = shadowColor, style = Stroke(width = hairline))
            // Sorot memudar ke dalam: undakan terdalam paling redup (cahaya makin tak sampai ke dasar).
            val lightAlpha = (STEP_LIGHT_ALPHA - STEP_LIGHT_FALLOFF * index).coerceAtLeast(0.05f)
            drawPath(ring.lightEdge, color = UltramarineChalk.copy(alpha = lightAlpha), style = Stroke(width = hairline))
        }
    }
}

/**
 * Latar tema Ultramarine: gambar sumur statis + selubung. Dipasang sebagai anak PERTAMA `Box` root (MainActivity) sehingga
 * tergambar di belakang semua layar; Scaffold dibuat transparan khusus tema ini. Gambar dekoratif (tanpa deskripsi).
 */
@Composable
fun UltramarineWellBackdrop() {
    val scrim = remember {
        Brush.verticalGradient(
            listOf(
                UltramarineAbyss.copy(alpha = UltramarineScrimTopAlpha),
                UltramarineAbyss.copy(alpha = UltramarineScrimBottomAlpha)
            )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        Image(
            painter = painterResource(R.drawable.bg_ultramarine_stepwell),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(scrim))
    }
}
