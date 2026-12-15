package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.R
import kotlin.math.max
import kotlin.math.min

// Batch 759 — tema kunci `ultramarine` kini NEO-BRUTALIST KLEIN (menggantikan latar sumur Batch 758): dua lapisan.
//
// (1) LATAR — `UltramarineWellBackdrop()`: satu WebP datar 1080x2436 (~50 KB): kanvas Glacial Mist, grid 12 kolom, blok beton
// terdistorsi, terowongan wireframe Klein, huruf raksasa, halftone kasar, tanda silang, blok pahlawan Klein di dasar (di balik
// mini player + bilah tab). Tanpa gradien/selubung. Teks gelap langsung di atas latar hanya melintasi beton/garis terang;
// bidang Klein padat ditaruh di tepi dan dasar layar yang bebas teks.
// ANGGARAN GPU (Batch 740): gambar STATIS di lapisan perangkat keras, 0 animasi, 0 shader runtime, 0 blur/RenderEffect.
//
// (2) BAYANGAN PADAT — `brutalShadow()`: salinan bentuk panel berwarna padat (tinta di mode terang), digeser kanan-bawah, tanpa blur.
// Batch 766: mode gelap = tumpukan ekstrusi paket v5 (dinding gelap + lapis Klein + bibir slate), lihat `drawHardShadow`.
//
// Batch 760 — MODE GELAP (paket Klein v3 Dark Mode): latar kedua = `bg_klein_brutalist_dark.webp` (Abyssal Void, parit grid ganda,
// huruf pahat tenggelam, terowongan wireframe Ice/Cyan, blok Klein di dasar). Dipilih lewat `LocalIsDarkTheme`; kedua gambar
// tetap STATIS (anggaran GPU sama), hanya satu yang didekode pada satu waktu.
// Batch 780 — user: "Background tema klein terlalu menyita fokus/perhatian". Kedua WebP DITENANGKAN (dipanggang ke gambar, 0 biaya runtime):
// tiap piksel dicampur ke warna kanvas (terang #F1F5F9, gelap #12161F) dengan kekuatan 80% (terang) / 72% (gelap) di pita konten
// (±12%-80% tinggi), 35% di atas, dan hanya 12% / 15% di dasar supaya blok Klein di balik mini player + bilah tab tetap jadi jangkar
// identitas. Komposisi (grid, terowongan, huruf raksasa, halftone, tanda silang) sama, kini jadi tekstur redup, bukan objek utama.
// Ukuran berkas tetap dalam anggaran (terang ~53 KB, gelap ~178 KB < 300 KB, dijaga SettingsPagesTest).
// Batch 766 — latar gelap di-recolor ke palet v5 (kanvas Deep Basalt Slate #12161F, Klein #1B3B96, garis Alabaster #CBD5E1, Frost
// #67B7DC, dasar cekung #0B0E14); komposisi gambar sama, WebP lossless 1080x2436.

/** Ukuran sudut potong (dp) tiap tingkat `Shapes` — sumber tunggal bagi `UltramarineShapes` (Theme.kt). */
internal val UltramarineCutXs = 3.dp
internal val UltramarineCutSm = 6.dp
internal val UltramarineCutMd = 10.dp
internal val UltramarineCutLg = 16.dp
internal val UltramarineCutXl = 22.dp

internal val BrutalBorderWidth = 2.dp
internal val BrutalShadowOffset = 4.dp
/** Mode gelap: bayangan keras sedikit lebih tebal (paket: 5-6px) supaya tumpukan ekstrusi (dinding + Klein + bibir) muat di atas kanvas. */
internal val BrutalShadowOffsetDark = 5.dp

/**
 * Batch 766 — ekstrusi BERTINGKAT paket v5 (mode gelap): dinding gelap `#080A10` di dalam, lapis Klein di tengah, bibir slate `#2D3648`
 * di terluar (paket: 3px + 2px + 1px = 6px). Tiap lapis dalam dp; jumlah tiga lapis SELALU sama dengan total offset sehingga bayangan
 * tak pernah melebihi jarak yang sudah dijaga tes (antar baris, margin kanan, tepi grup Pengaturan).
 */
internal object BrutalExtrusionMath {
    const val RIM_DP = 1f

    /** Total >= ini mendapat lapis Klein 2dp (kartu/panel gelap 5dp: 2 + 2 + 1); di bawahnya 1dp (tile kecil 4dp: 2 + 1 + 1). */
    const val KLEIN_WIDE_MIN_TOTAL_DP = 5f

    /** [dinding, Klein, bibir] dalam dp; semuanya >= 0 dan berjumlah [totalDp] (total negatif dianggap 0). */
    fun layersDp(totalDp: Float): FloatArray {
        val total = max(0f, totalDp)
        val rim = min(RIM_DP, total)
        val klein = min(if (total >= KLEIN_WIDE_MIN_TOTAL_DP) 2f else 1f, total - rim)
        return floatArrayOf(total - rim - klein, klein, rim)
    }
}

/**
 * Menggambar bayangan keras [outline] digeser [shift] px ke kanan-bawah. Warna Klein gelap ([UltramarineDarkKlein]) = tumpukan
 * ekstrusi v5 ([BrutalExtrusionMath]: bibir terluar dulu, lalu Klein, lalu dinding, tiap lapis digeser lebih sedikit sehingga hanya
 * jalur tipis di tepinya yang tersisa); warna lain (tinta mode terang) = satu salinan padat seperti sebelumnya. Statis: tanpa blur.
 */
internal fun DrawScope.drawHardShadow(outline: Outline, shift: Float, color: Color) {
    if (color != UltramarineDarkKlein) {
        translate(left = shift, top = shift) { drawOutline(outline = outline, color = color) }
        return
    }
    val layers = BrutalExtrusionMath.layersDp(shift / density)
    val wall = layers[0] * density
    val klein = layers[1] * density
    translate(left = shift, top = shift) { drawOutline(outline = outline, color = UltramarineDarkRim) }
    translate(left = wall + klein, top = wall + klein) { drawOutline(outline = outline, color = UltramarineDarkKlein) }
    translate(left = wall, top = wall) { drawOutline(outline = outline, color = UltramarineDarkExtrudeWall) }
}

/**
 * Hard drop shadow: digambar DI BELAKANG konten, jadi pasang SEBELUM `background(...)` yang opak (latar tembus pandang akan
 * memperlihatkan bayangan di dalam panel). Geometri dibangun sekali per ukuran. Warna Klein gelap = ekstrusi bertingkat ([drawHardShadow]).
 */
internal fun Modifier.brutalShadow(
    shape: Shape,
    color: Color = UltramarineInk,
    offset: Dp = BrutalShadowOffset
): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val shift = offset.toPx()
    onDrawBehind {
        drawHardShadow(outline, shift, color)
    }
}

/**
 * Latar tema Neo-Brutalist Klein. Anak PERTAMA `Box` root (MainActivity) sehingga tergambar di belakang semua layar; Scaffold
 * dibuat transparan khusus tema ini. Dipotong rata BAWAH supaya blok Klein tetap di balik bilah bawah pada rasio layar lain.
 * Batch 760 — gambar mengikuti mode (`LocalIsDarkTheme`): terang = `bg_klein_brutalist`, gelap = `bg_klein_brutalist_dark`.
 */
@Composable
fun UltramarineWellBackdrop() {
    val backdrop = if (LocalIsDarkTheme.current) R.drawable.bg_klein_brutalist_dark else R.drawable.bg_klein_brutalist
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        Image(
            painter = painterResource(backdrop),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            alignment = Alignment.BottomCenter,
            contentScale = ContentScale.Crop
        )
    }
}
