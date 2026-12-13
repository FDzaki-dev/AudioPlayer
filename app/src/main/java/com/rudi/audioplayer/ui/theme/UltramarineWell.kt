package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.R

// Batch 759 — tema kunci `ultramarine` kini NEO-BRUTALIST KLEIN (menggantikan latar sumur Batch 758): dua lapisan.
//
// (1) LATAR — `UltramarineWellBackdrop()`: satu WebP datar 1080x2436 (~50 KB): kanvas Glacial Mist, grid 12 kolom, blok beton
// terdistorsi, terowongan wireframe Klein, huruf raksasa, halftone kasar, tanda silang, blok pahlawan Klein di dasar (di balik
// mini player + bilah tab). Tanpa gradien/selubung. Teks gelap langsung di atas latar hanya melintasi beton/garis terang;
// bidang Klein padat ditaruh di tepi dan dasar layar yang bebas teks.
// ANGGARAN GPU (Batch 740): gambar STATIS di lapisan perangkat keras, 0 animasi, 0 shader runtime, 0 blur/RenderEffect.
//
// (2) BAYANGAN PADAT — `brutalShadow()`: salinan bentuk panel berwarna tinta, digeser kanan-bawah, tanpa blur.

/** Ukuran sudut potong (dp) tiap tingkat `Shapes` — sumber tunggal bagi `UltramarineShapes` (Theme.kt). */
internal val UltramarineCutXs = 3.dp
internal val UltramarineCutSm = 6.dp
internal val UltramarineCutMd = 10.dp
internal val UltramarineCutLg = 16.dp
internal val UltramarineCutXl = 22.dp

internal val BrutalBorderWidth = 2.dp
internal val BrutalShadowOffset = 4.dp

/**
 * Hard drop shadow: digambar DI BELAKANG konten, jadi pasang SEBELUM `background(...)` yang opak (latar tembus pandang akan
 * memperlihatkan bayangan di dalam panel). Geometri dibangun sekali per ukuran.
 */
internal fun Modifier.brutalShadow(shape: Shape, offset: Dp = BrutalShadowOffset): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = offset.toPx()
    onDrawBehind {
        translate(left = shift, top = shift) {
            drawOutline(outline = outline, color = UltramarineInk)
        }
    }
}

/**
 * Latar tema Neo-Brutalist Klein. Anak PERTAMA `Box` root (MainActivity) sehingga tergambar di belakang semua layar; Scaffold
 * dibuat transparan khusus tema ini. Dipotong rata BAWAH supaya blok Klein tetap di balik bilah bawah pada rasio layar lain.
 */
@Composable
fun UltramarineWellBackdrop() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        Image(
            painter = painterResource(R.drawable.bg_klein_brutalist),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Crop
        )
    }
}
