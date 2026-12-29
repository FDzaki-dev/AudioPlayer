package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import kotlin.random.Random

/** Satu pita cakram yang tergambar, sebagai pecahan diameter. Selang antar pita = celah. */
private class SolarBand(val from: Float, val to: Float, val color: Color)

// Di latar cakram diredam: teks daftar bisa lewat di atasnya.
private const val BACKDROP_SUN_ALPHA = 0.65f

// Celah menebal ke arah bawah; warna turun dari orchid ke magenta ke plum.
private val SolarBands = listOf(
    SolarBand(0.000f, 0.300f, SynthMagentaHi),
    SolarBand(0.300f, 0.520f, SynthMagenta),
    SolarBand(0.538f, 0.610f, SynthMagenta),
    SolarBand(0.638f, 0.710f, SynthMagenta),
    SolarBand(0.750f, 0.820f, SynthMagentaLo),
    SolarBand(0.872f, 0.930f, SynthMagentaLo),
    SolarBand(0.990f, 1.000f, SynthMagentaLo)
)

/** "Sliced Solar Disc". Celah benar-benar tidak digambar, jadi apa pun di belakangnya (kisi, latar) tembus. */
internal fun DrawScope.drawSolarDisc(center: Offset, radius: Float, alpha: Float = 1f) {
    if (radius <= 0f) return
    val top = center.y - radius
    val diameter = radius * 2f
    SolarBands.forEach { band ->
        clipRect(top = top + diameter * band.from, bottom = top + diameter * band.to) {
            drawCircle(band.color, radius, center, alpha = alpha)
        }
    }
}

/**
 * Latar Synthwave Noir: kisi terpahat di kanvas, lalu sumur cekung (-Z) berisi cakram matahari, punggung gunung garis,
 * dan horizon grid perspektif. Statis; geometri dibangun sekali per ukuran.
 */
internal class SynthwaveScene(spec: SceneSpec) : ThemeScene(spec) {
    private val wellTop = h * 0.50f
    private val horizon = h * 0.73f
    private val sunRadius = w * 0.27f
    private val sunCenter = Offset(w * 0.5f, horizon - sunRadius * 0.72f)

    private val stars: List<Offset> = Random(84).let { rnd ->
        List(34) { Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.34f) }
    }

    private val ridge = listOf(
        ridgeOf(0f to 0.000f, 0.10f to 0.055f, 0.17f to 0.028f, 0.25f to 0.072f, 0.40f to 0.000f),
        ridgeOf(0.60f to 0.000f, 0.73f to 0.064f, 0.81f to 0.030f, 0.89f to 0.050f, 1f to 0.000f)
    )

    /** Titik (x pecahan lebar, tinggi pecahan layar di atas cakrawala). */
    private fun ridgeOf(vararg points: Pair<Float, Float>): Path = Path().apply {
        moveTo(w * points.first().first, horizon)
        points.forEach { (x, rise) -> lineTo(w * x, horizon - h * rise) }
        close()
    }

    override fun DrawScope.draw() {
        drawCanvasGrid()
        drawPoints(stars, PointMode.Points, SynthText.copy(alpha = 0.28f), strokeWidth = 1.4f * dp, cap = StrokeCap.Round)
        drawWell()
        drawSolarDisc(sunCenter, sunRadius, BACKDROP_SUN_ALPHA)
        drawGround()
        ridge.forEach {
            drawPath(it, SynthRecessed)
            drawPath(it, SynthRimLight, style = Stroke(width = 1.2f * dp))
        }
        drawPerspectiveGrid()
        drawLine(SynthMagentaHi, Offset(0f, horizon), Offset(w, horizon), strokeWidth = 1.6f * dp)
    }

    private fun DrawScope.engraved(from: Offset, to: Offset, lit: Offset) {
        drawLine(SynthRimDark, from, to, strokeWidth = 1f * dp)
        drawLine(SynthRimLight.copy(alpha = 0.30f), from + lit, to + lit, strokeWidth = 1f * dp)
    }

    private fun DrawScope.drawCanvasGrid() {
        val cell = 44f * dp
        var x = cell / 2f
        while (x < w) {
            engraved(Offset(x, 0f), Offset(x, wellTop), Offset(dp, 0f))
            x += cell
        }
        for (row in 0 until (wellTop / cell).toInt()) {
            val y = cell * (row + 1)
            engraved(Offset(0f, y), Offset(w, y), Offset(0f, dp))
        }
    }

    private fun DrawScope.drawWell() {
        drawRect(SynthRecessed, Offset(0f, wellTop), Size(w, h - wellTop))
        // Dinding atas sumur: tiga undakan ke dalam, lalu bibir terang di luar.
        listOf(SynthExtrude1, SynthExtrude2, SynthExtrude3).forEachIndexed { index, color ->
            drawRect(color, Offset(0f, wellTop + 3f * dp * index), Size(w, 3f * dp))
        }
        drawRect(SynthRimDark, Offset(0f, wellTop), Size(w, 2f * dp))
        drawRect(SynthRimLight, Offset(0f, wellTop - 1f * dp), Size(w, 1f * dp))
    }

    private fun DrawScope.drawGround() {
        drawRect(SynthRecessed, Offset(0f, horizon), Size(w, h - horizon))
    }

    private fun DrawScope.drawPerspectiveGrid() {
        val line = lerp(SynthRecessed, SynthMagenta, 0.55f)
        val vanishing = Offset(w * 0.5f, horizon)
        for (i in -9..9) {
            drawLine(line, vanishing, Offset(w * 0.5f + w * 0.17f * i, h), strokeWidth = 1f * dp)
        }
        val depth = h - horizon
        val rows = 9
        for (i in 1..rows) {
            val t = i / rows.toFloat()
            val y = horizon + depth * t * t
            drawLine(line, Offset(0f, y), Offset(w, y), strokeWidth = 1f * dp)
        }
    }
}

/** Sampul default Synthwave: sumur cekung, cakram terbelah, cakrawala + kisi. Murah: hanya garis dan persegi/lingkaran. */
internal fun DrawScope.drawSynthArtwork() {
    val d = size.minDimension
    if (d <= 0f) return
    val horizon = size.height / 2f + d * 0.18f
    val line = lerp(SynthRecessed, SynthMagenta, 0.55f)
    val stroke = (d * 0.008f).coerceAtLeast(1f)
    drawRect(SynthRecessed)
    drawSolarDisc(Offset(size.width / 2f, horizon - d * 0.22f), d * 0.30f)
    drawRect(SynthRecessed, Offset(0f, horizon), Size(size.width, size.height - horizon))
    drawLine(SynthMagentaHi, Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = stroke * 1.5f)
    for (i in -4..4) {
        drawLine(line, Offset(size.width / 2f, horizon), Offset(size.width / 2f + d * 0.24f * i, size.height), stroke)
    }
    for (row in 1..4) {
        val t = row / 4f
        val y = horizon + (size.height - horizon) * t * t
        drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
    }
}
