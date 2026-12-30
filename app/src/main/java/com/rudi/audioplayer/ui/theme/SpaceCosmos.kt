package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.util.DecorBudget
import kotlin.math.max
import kotlin.random.Random

// SPACE, latar kosmos statis: void rata -> nebula cakram bertingkat -> planet -> bintang. nebula + planet bergradien, 0 animasi.
private const val SPACE_STAR_COUNT = 150
private const val SPACE_STAR_SEED = 656
private const val STAR_TINT_WHITE = 0
private const val STAR_TINT_CYAN = 1
private const val STAR_TINT_GOLD = 2

private class SpaceStarField(count: Int, seed: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val weight = FloatArray(count) // 0..1, 1 = paling terang/besar
    val tint = IntArray(count)

    init {
        val rnd = Random(seed)
        for (i in 0 until count) {
            x[i] = rnd.nextFloat()
            y[i] = rnd.nextFloat()
            val roll = rnd.nextFloat()
            weight[i] = roll * roll // dominasi bintang kecil, segelintir terang
            val tintRoll = rnd.nextFloat()
            tint[i] = when {
                tintRoll < 0.62f -> STAR_TINT_WHITE
                tintRoll < 0.86f -> STAR_TINT_CYAN
                else -> STAR_TINT_GOLD
            }
        }
    }
}

/** Latar kosmos tema Space. Dipasang SEKALI di root (MainActivity.kt), di bawah semua layar. */
@Composable
fun SpaceCosmosBackdrop() {
    val stars = remember { SpaceStarField(SPACE_STAR_COUNT, SPACE_STAR_SEED) }
    val level = DecorBudget.level
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                clip = false
                compositingStrategy = CompositingStrategy.Offscreen
            }
    ) {
        drawRect(brush = Brush.verticalGradient(listOf(SpaceVoidTop, SpaceBackground, SpaceVoidBottom)))
        drawNebula()
        drawPlanet()
        drawStars(stars, level != DecorBudget.MINIMAL)
    }
}

private fun DrawScope.drawCloud(center: Offset, radius: Float, color: Color, alpha: Float) {
    // Ujung memudar ke warna SAMA ber-alpha 0 (bukan Color.Transparent hitam) supaya tidak ada pinggiran abu-abu.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.35f),
                color.copy(alpha = 0f)
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawNebula() {
    val w = size.width
    val h = size.height
    val reach = max(w, h)
    // Posisi = keadaan t=0 desain Batch 656 (hanyutan sin/cos dihapus Batch 740: ~3 px/dtk, tak terlihat, tetapi memaksa
    // gambar ulang gradien layar penuh tiap frame).
    drawCloud(
        center = Offset(w * 0.14f, h * 0.17f),
        radius = reach * 0.95f,
        color = SpaceNebulaIndigo,
        alpha = 0.36f
    )
    drawCloud(
        center = Offset(w * 0.944f, h * 0.514f),
        radius = reach * 0.80f,
        color = SpaceNebulaViolet,
        alpha = 0.24f
    )
    drawCloud(
        center = Offset(w * 0.103f, h * 0.917f),
        radius = reach * 0.75f,
        color = SpaceNebulaRose,
        alpha = 0.17f
    )
    drawCloud(
        center = Offset(w * 0.86f, h * 1.02f),
        radius = reach * 0.55f,
        color = SpaceAccent,
        alpha = 0.12f
    )
}

private fun DrawScope.drawPlanet() {
    val w = size.width
    val r = w * 0.55f
    val center = Offset(w * 0.98f, size.height * 0.02f)
    // Badan planet: gelap, sisi menghadap cahaya nebula (kiri-bawah) sedikit lebih terang.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SpaceSurfaceVariant.copy(alpha = 0.80f), SpaceBackground.copy(alpha = 0.92f)),
            center = center + Offset(-r * 0.45f, r * 0.45f),
            radius = r * 1.5f
        ),
        radius = r,
        center = center
    )
    // Atmosfer: cincin cyan tipis tepat di tepi badan (stop 0.925 = r / (r * 1.08)), memudar ke luar & ke dalam.
    val glow = r * 1.08f
    drawCircle(
        brush = Brush.radialGradient(
            0.80f to SpaceAccent.copy(alpha = 0f),
            0.925f to SpaceAccent.copy(alpha = 0.30f),
            1.00f to SpaceAccent.copy(alpha = 0f),
            center = center,
            radius = glow
        ),
        radius = glow,
        center = center
    )
}

private fun DrawScope.drawStars(stars: SpaceStarField, halos: Boolean) {
    val unit = 1.dp.toPx()
    for (i in stars.x.indices) {
        val weight = stars.weight[i]
        val alpha = 0.45f + 0.45f * weight
        val color = when (stars.tint[i]) {
            STAR_TINT_CYAN -> SpaceAccent
            STAR_TINT_GOLD -> SpaceStarGold
            else -> SpaceStarWhite
        }
        val center = Offset(stars.x[i] * size.width, stars.y[i] * size.height)
        val radius = (0.55f + 1.25f * weight) * unit
        if (halos && weight > 0.72f) {
            drawCircle(color = color.copy(alpha = alpha * 0.16f), radius = radius * 4.2f, center = center)
        }
        drawCircle(color = color.copy(alpha = alpha), radius = radius, center = center)
    }
}
