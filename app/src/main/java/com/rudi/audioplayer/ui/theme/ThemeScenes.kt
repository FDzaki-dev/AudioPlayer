package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Batch 868 — adegan latar penuh untuk Apple, Tactile, Quiet Luxury, dan Liquid Glass. Statis, warna rata bertepi keras (tanpa
// gradien/blur/bitmap). Geometri + `Path` dibangun SEKALI per ukuran (dipanggil dari blok `drawWithCache`); lapisan pemanggil
// Offscreen, jadi dirasterisasi sekali. Bagian tengah layar sengaja tenang; detail terpadat di sudut atas dan sepertiga bawah.

/** Masukan satu adegan. `dp` = piksel per dp; `bg` = warna latar tema; `accent` = warna utama adegan. */
internal class SceneSpec(val size: Size, val dp: Float, val dark: Boolean, val bg: Color, val accent: Color)

internal abstract class ThemeScene(spec: SceneSpec) {
    protected val w = spec.size.width
    protected val h = spec.size.height
    protected val dp = spec.dp
    protected val dark = spec.dark
    protected val bg = spec.bg
    protected val accent = spec.accent

    /** Warna padat antara latar dan [color]; mode terang dibuat lebih pucat agar teks tetap terbaca. */
    protected fun tone(color: Color, amount: Float): Color = lerp(bg, color, amount * if (dark) 1f else LIGHT_SCALE)

    protected fun light(alpha: Float): Color = Color.White.copy(alpha = if (dark) alpha else (alpha * 3f).coerceAtMost(0.9f))

    protected fun shade(alpha: Float): Color = Color.Black.copy(alpha = if (dark) alpha else alpha * 0.3f)

    abstract fun DrawScope.draw()

    private companion object {
        const val LIGHT_SCALE = 0.72f
    }
}

private fun polar(center: Offset, radius: Float, degrees: Float): Offset {
    val rad = degrees * (Math.PI.toFloat() / 180f)
    return Offset(center.x + cos(rad) * radius, center.y + sin(rad) * radius)
}

private fun circleBounds(center: Offset, radius: Float) =
    Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)

private fun DrawScope.ring(center: Offset, radius: Float, color: Color, width: Float) =
    drawCircle(color = color, radius = radius, center = center, style = Stroke(width = width))

private fun DrawScope.arc(center: Offset, radius: Float, start: Float, sweep: Float, color: Color, width: Float) =
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = width, cap = StrokeCap.Round)
    )

// ---------------------------------------------------------------------------------------------------------------------------
// 1. APPLE — wallpaper lipatan mengalir + tumpukan cakram di pojok kanan-atas
// ---------------------------------------------------------------------------------------------------------------------------
internal class AppleScene(spec: SceneSpec) : ThemeScene(spec) {
    private val indigo = Color(0xFF5E4BD8)
    private val sky = Color(0xFF38BDF8)
    private val teal = Color(0xFF2DD4BF)
    private val pink = Color(0xFFE4579B)

    /** Satu lipatan: isi = bidang di bawah kurva, tepi = kurvanya saja (untuk garis kilau). */
    private class Fold(val fill: Path, val edge: Path, val color: Color)

    // y kiri, kontrol 1, kontrol 2, y kanan (pecahan tinggi).
    private val folds = listOf(
        fold(0.720f, 0.610f, 0.800f, 0.585f, tone(indigo, 0.26f)),
        fold(0.705f, 0.800f, 0.640f, 0.690f, tone(accent, 0.36f)),
        fold(0.795f, 0.700f, 0.890f, 0.745f, tone(sky, 0.36f)),
        fold(0.850f, 0.930f, 0.750f, 0.845f, tone(accent, 0.58f)),
        fold(0.935f, 0.850f, 0.975f, 0.895f, tone(indigo, 0.62f))
    )

    private fun fold(left: Float, c1: Float, c2: Float, right: Float, color: Color): Fold {
        val edge = Path().apply {
            moveTo(0f, h * left)
            cubicTo(w * 0.32f, h * c1, w * 0.66f, h * c2, w, h * right)
        }
        val fill = Path().apply {
            moveTo(0f, h * left)
            cubicTo(w * 0.32f, h * c1, w * 0.66f, h * c2, w, h * right)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        return Fold(fill, edge, color)
    }

    private val sun = Offset(w * 0.93f, h * 0.075f)

    override fun DrawScope.draw() {
        // Cakram sepusat: empat undakan warna, tiap undakan bertepi terang.
        val discs = floatArrayOf(0.66f, 0.50f, 0.35f, 0.21f)
        val colors = arrayOf(tone(indigo, 0.12f), tone(indigo, 0.22f), tone(accent, 0.34f), tone(sky, 0.46f))
        for (i in discs.indices) {
            drawCircle(color = colors[i], radius = w * discs[i], center = sun)
            ring(sun, w * discs[i], light(0.07f), 1f * dp)
        }
        arc(sun, w * 0.43f, 100f, 62f, tone(pink, 0.80f), 7f * dp)
        arc(sun, w * 0.43f, 170f, 24f, tone(teal, 0.80f), 7f * dp)
        arc(sun, w * 0.58f, 118f, 40f, tone(accent, 0.70f), 3f * dp)
        drawCircle(color = tone(pink, 0.72f), radius = 7f * dp, center = polar(sun, w * 0.58f, 108f))

        arc(sun, w * 0.92f, 104f, 62f, tone(indigo, 0.48f), 1.2f * dp)
        arc(sun, w * 1.04f, 100f, 58f, tone(accent, 0.34f), 1f * dp)
        arc(sun, w * 1.16f, 98f, 52f, tone(indigo, 0.26f), 1f * dp)
        val moon = Offset(0f, h * 0.455f)
        drawCircle(tone(indigo, 0.11f), radius = w * 0.36f, center = moon)
        drawCircle(tone(accent, 0.15f), radius = w * 0.23f, center = moon)
        ring(moon, w * 0.36f, light(0.09f), 1f * dp)
        ring(moon, w * 0.23f, light(0.11f), 1f * dp)
        arc(moon, w * 0.295f, 300f, 74f, tone(teal, 0.62f), 4f * dp)

        for (i in folds.indices) {
            val f = folds[i]
            drawPath(f.fill, f.color)
            drawPath(f.edge, light(0.16f), style = Stroke(width = 1.2f * dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// 2. TACTILE — konsol studio: kenop bergerigi raksasa, kisi speaker, bank fader, sambungan pelat, sekrup
// ---------------------------------------------------------------------------------------------------------------------------
internal class TactileScene(spec: SceneSpec) : ThemeScene(spec) {
    private val steel = if (dark) Color(0xFF8FA6D6) else Color(0xFF39496E)
    private val knob = Offset(w * 0.96f, h * 0.115f)
    private val knobR = w * 0.40f

    /** Lubang speaker dikelompokkan per ukuran supaya tiap kelompok cukup satu `drawPoints`. */
    private val holes: List<List<Offset>> = buildHoles()
    private val holeRims: List<List<Offset>> = holes.map { group -> group.map { Offset(it.x, it.y + 1.2f * dp) } }

    private fun buildHoles(): List<List<Offset>> {
        val groups = List(HOLE_SIZES) { ArrayList<Offset>() }
        val origin = Offset(0f, h * 0.90f)
        val reach = w * 0.62f
        val step = 13f * dp
        var row = 0
        var y = origin.y - reach
        while (y <= h) {
            var x = step * 0.7f + if (row % 2 == 0) 0f else step / 2f
            while (x <= reach) {
                val t = hypot(x - origin.x, y - origin.y) / reach
                if (t < 1f) groups[(t * HOLE_SIZES).toInt()].add(Offset(x, y))
                x += step
            }
            y += step * 0.87f
            row++
        }
        return groups
    }

    override fun DrawScope.draw() {
        drawPlates()
        seam(h * 0.335f)
        seam(h * 0.645f)
        drawKnob()
        drawGrille()
        drawFaders()
        screw(Offset(20f * dp, 20f * dp), 35f)
        screw(Offset(20f * dp, h * 0.335f + 18f * dp), 80f)
        screw(Offset(w - 20f * dp, h * 0.645f - 18f * dp), 10f)
        screw(Offset(20f * dp, h - 20f * dp), 58f)
        screw(Offset(w - 20f * dp, h - 20f * dp), 125f)
    }

    /** Tiga pelat logam beda nada; pelat tengah disikat halus, dengan meter LED dua kanal di dasarnya. */
    private fun DrawScope.drawPlates() {
        drawRect(tone(steel, 0.07f), size = Size(w, h * 0.335f))
        drawRect(tone(steel, 0.045f), topLeft = Offset(0f, h * 0.335f), size = Size(w, h * 0.31f))
        drawRect(tone(steel, 0.09f), topLeft = Offset(0f, h * 0.645f), size = Size(w, h * 0.355f))
        var y = h * 0.335f + 7f * dp
        while (y < h * 0.645f) {
            drawLine(light(0.016f), Offset(0f, y), Offset(w, y), strokeWidth = 1f * dp)
            y += 5f * dp
        }
        val segment = w * 0.48f / METER_SEGMENTS
        val levels = intArrayOf(17, 14)
        for (channel in levels.indices) {
            val top = h * 0.645f - (34f - 11f * channel) * dp
            for (i in 0 until METER_SEGMENTS) {
                val lit = i < levels[channel]
                val color = if (i >= METER_SEGMENTS - 4) Color(0xFFE4576B) else accent
                drawRect(
                    tone(if (lit) color else steel, if (lit) 0.80f else 0.18f),
                    topLeft = Offset(w * 0.40f + segment * i, top),
                    size = Size(segment * 0.66f, 6f * dp)
                )
            }
        }
    }

    private fun DrawScope.seam(y: Float) {
        drawLine(shade(0.75f), Offset(0f, y), Offset(w, y), strokeWidth = 3f * dp)
        drawLine(light(0.11f), Offset(0f, y + 2f * dp), Offset(w, y + 2f * dp), strokeWidth = 1f * dp)
    }

    private fun DrawScope.drawKnob() {
        // Skala luar.
        var a = 70f
        var n = 0
        while (a <= 200f) {
            val major = n % 5 == 0
            val outer = knobR + (if (major) 34f else 27f) * dp
            drawLine(
                if (major) tone(accent, 0.90f) else tone(steel, 0.38f),
                polar(knob, knobR + 18f * dp, a), polar(knob, outer, a),
                strokeWidth = (if (major) 2f else 1f) * dp, cap = StrokeCap.Round
            )
            a += 5f
            n++
        }
        arc(knob, knobR + 11f * dp, 104f, 66f, tone(accent, 0.95f), 3.5f * dp)
        drawCircle(shade(0.55f), radius = knobR + 3f * dp, center = Offset(knob.x - 7f * dp, knob.y + 14f * dp))
        drawCircle(tone(steel, 0.20f), radius = knobR, center = knob)
        // Gerigi tepi: pasangan garis terang/gelap.
        for (tooth in 0 until 90) {
            val t = tooth * 4f
            drawLine(tone(steel, 0.44f), polar(knob, knobR * 0.88f, t), polar(knob, knobR, t), strokeWidth = 2.4f * dp)
            drawLine(shade(0.55f), polar(knob, knobR * 0.88f, t + 2f), polar(knob, knobR, t + 2f), strokeWidth = 1.6f * dp)
        }
        drawCircle(tone(steel, 0.13f), radius = knobR * 0.86f, center = knob)
        drawCircle(tone(steel, 0.19f), radius = knobR * 0.70f, center = knob)
        // Alur bubut konsentris di muka kenop.
        for (i in 1..11) ring(knob, knobR * (0.14f + 0.047f * i), light(if (i % 2 == 0) 0.075f else 0.030f), 1f * dp)
        arc(knob, knobR * 0.86f, 195f, 90f, light(0.22f), 2f * dp)
        arc(knob, knobR * 0.86f, 20f, 100f, shade(0.60f), 3f * dp)
        arc(knob, knobR * 0.70f, 25f, 90f, light(0.14f), 1.5f * dp)
        drawCircle(tone(steel, 0.10f), radius = knobR * 0.16f, center = knob)
        ring(knob, knobR * 0.16f, light(0.18f), 1.2f * dp)
        drawLine(tone(accent, 1f), polar(knob, knobR * 0.34f, 137f), polar(knob, knobR * 0.64f, 137f), strokeWidth = 6f * dp, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawGrille() {
        val origin = Offset(0f, h * 0.90f)
        drawCircle(shade(0.60f), radius = w * 0.66f, center = Offset(origin.x + 4f * dp, origin.y + 6f * dp))
        drawCircle(tone(steel, 0.18f), radius = w * 0.65f, center = origin)
        ring(origin, w * 0.65f, light(0.22f), 1.2f * dp)
        ring(origin, w * 0.63f, shade(0.60f), 2f * dp)
        for (i in holes.indices) {
            val size = (7.5f - i * 1.25f) * dp
            drawPoints(holeRims[i], PointMode.Points, light(0.30f), strokeWidth = size, cap = StrokeCap.Round)
            drawPoints(holes[i], PointMode.Points, if (dark) Color.Black else tone(steel, 0.55f), strokeWidth = size, cap = StrokeCap.Round)
        }
    }

    private fun DrawScope.drawFaders() {
        val levels = floatArrayOf(0.62f, 0.34f, 0.78f, 0.48f)
        val top = h * 0.695f
        val length = h * 0.215f
        for (i in levels.indices) {
            val x = w * (0.700f + 0.078f * i)
            for (n in 0..10) {
                val y = top + length * n / 10f
                drawLine(tone(steel, 0.30f), Offset(x - 13f * dp, y), Offset(x - 7f * dp, y), strokeWidth = 1f * dp)
            }
            drawLine(shade(0.85f), Offset(x, top), Offset(x, top + length), strokeWidth = 5f * dp, cap = StrokeCap.Round)
            val capY = top + length * (1f - levels[i])
            drawLine(tone(accent, 0.85f), Offset(x, capY), Offset(x, top + length), strokeWidth = 2.5f * dp, cap = StrokeCap.Round)
            val cap = Size(22f * dp, 30f * dp)
            val at = Offset(x - cap.width / 2f, capY - cap.height / 2f)
            val round = CornerRadius(4f * dp)
            drawRoundRect(shade(0.55f), topLeft = Offset(at.x - 2f * dp, at.y + 6f * dp), size = cap, cornerRadius = round)
            drawRoundRect(tone(steel, 0.34f), topLeft = at, size = cap, cornerRadius = round)
            drawRect(tone(steel, 0.20f), topLeft = Offset(at.x, capY), size = Size(cap.width, cap.height / 2f - 3f * dp))
            drawLine(light(0.30f), Offset(at.x + 3f * dp, at.y + 1f * dp), Offset(at.x + cap.width - 3f * dp, at.y + 1f * dp), strokeWidth = 1.2f * dp)
            drawLine(tone(accent, 1f), Offset(at.x + 3f * dp, capY), Offset(at.x + cap.width - 3f * dp, capY), strokeWidth = 2f * dp)
        }
    }

    private fun DrawScope.screw(c: Offset, turn: Float) {
        val r = 7f * dp
        drawCircle(shade(0.60f), radius = r + 2f * dp, center = c)
        drawCircle(tone(steel, 0.30f), radius = r, center = c)
        arc(c, r - 1f * dp, 200f, 100f, light(0.35f), 1.2f * dp)
        for (i in 0 until 6) {
            drawLine(shade(0.90f), polar(c, r * 0.48f, turn + i * 60f), polar(c, r * 0.48f, turn + i * 60f + 60f), strokeWidth = 1.6f * dp, cap = StrokeCap.Round)
        }
    }

    private companion object {
        const val HOLE_SIZES = 4
        const val METER_SEGMENTS = 22
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// 3. QUIET LUXURY — ruang tamu lama: kertas dinding damask, kipas art-deco, pilaster beralur, lis, panel kayu timbul
// ---------------------------------------------------------------------------------------------------------------------------
internal class QuietLuxuryScene(spec: SceneSpec, private val gilt: Color) : ThemeScene(spec) {
    private val wine = if (dark) Color(0xFF6E1B30) else accent
    private val walnut = if (dark) Color(0xFF6A4A34) else Color(0xFF9C7E4E)
    private val railY = h * 0.655f
    private val side = 18f * dp

    /** Emas lebih pekat di mode terang: garis tipis pucat hilang di perkamen. */
    private fun gold(amount: Float): Color = lerp(bg, gilt, if (dark) amount else (amount * LIGHT_GOLD).coerceAtMost(1f))

    private val lattice = Path()
    private val petals = Path()
    private val seeds = ArrayList<Offset>()

    init {
        val cw = w / 6f
        val ch = cw * 1.35f
        var row = 0
        var y = 0f
        while (y < railY) {
            var x = if (row % 2 == 0) 0f else cw / 2f
            while (x <= w) {
                diamond(lattice, Offset(x, y), cw / 2f, ch / 2f)
                fleuron(Offset(x, y), 8f * dp)
                seeds.add(Offset(x, y))
                x += cw
            }
            y += ch / 2f
            row++
        }
    }

    private fun diamond(path: Path, c: Offset, rx: Float, ry: Float) {
        path.moveTo(c.x, c.y - ry)
        path.lineTo(c.x + rx, c.y)
        path.lineTo(c.x, c.y + ry)
        path.lineTo(c.x - rx, c.y)
        path.close()
    }

    /** Empat kelopak runcing mengelilingi [c]. */
    private fun fleuron(c: Offset, r: Float) {
        for (i in 0 until 4) {
            val deg = 90f * i - 90f
            val tip = polar(c, r * if (i % 2 == 0) 1.5f else 1f, deg)
            val a = polar(c, r * 0.72f, deg - 38f)
            val b = polar(c, r * 0.72f, deg + 38f)
            petals.moveTo(c.x, c.y)
            petals.cubicTo(a.x, a.y, a.x, a.y, tip.x, tip.y)
            petals.cubicTo(b.x, b.y, b.x, b.y, c.x, c.y)
            petals.close()
        }
    }

    private val fanCenter = Offset(w / 2f, -w * 0.10f)
    private val fanR = w * 0.56f
    private val fanWedges: List<Path> = List(WEDGES) { i ->
        val step = 180f / WEDGES
        Path().apply {
            moveTo(fanCenter.x, fanCenter.y)
            val a = polar(fanCenter, fanR, step * i)
            val b = polar(fanCenter, fanR, step * (i + 1))
            val c1 = polar(fanCenter, fanR * 1.10f, step * i + step * 0.25f)
            val c2 = polar(fanCenter, fanR * 1.10f, step * i + step * 0.75f)
            lineTo(a.x, a.y)
            cubicTo(c1.x, c1.y, c2.x, c2.y, b.x, b.y)
            close()
        }
    }

    private val panels: List<Rect> = run {
        val top = railY + 30f * dp
        val bottom = h - 14f * dp
        val left = side + 12f * dp
        val gap = 12f * dp
        val width = (w - 2f * left - gap) / 2f
        List(2) { Rect(left + it * (width + gap), top, left + it * (width + gap) + width, bottom) }
    }
    private val bevel = 14f * dp

    /** Empat sisi miring panel: atas, kiri, kanan, bawah. */
    private val bevels: List<List<Path>> = panels.map { r ->
        val i = Rect(r.left + bevel, r.top + bevel, r.right - bevel, r.bottom - bevel)
        listOf(
            quad(Offset(r.left, r.top), Offset(r.right, r.top), Offset(i.right, i.top), Offset(i.left, i.top)),
            quad(Offset(r.left, r.top), Offset(i.left, i.top), Offset(i.left, i.bottom), Offset(r.left, r.bottom)),
            quad(Offset(r.right, r.top), Offset(r.right, r.bottom), Offset(i.right, i.bottom), Offset(i.right, i.top)),
            quad(Offset(r.left, r.bottom), Offset(i.left, i.bottom), Offset(i.right, i.bottom), Offset(r.right, r.bottom))
        )
    }
    private val medallions: List<Path> = panels.map { r -> Path().apply { diamond(this, r.center, r.width * 0.26f, r.width * 0.40f) } }
    private val medallionCores: List<Path> = panels.map { r -> Path().apply { diamond(this, r.center, r.width * 0.15f, r.width * 0.24f) } }

    private fun quad(a: Offset, b: Offset, c: Offset, d: Offset) = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }

    override fun DrawScope.draw() {
        drawRect(tone(wine, 0.16f), size = Size(w, railY))
        drawPath(lattice, gold(0.17f), style = Stroke(width = 1f * dp))
        drawPath(petals, gold(0.13f))
        drawPoints(seeds, PointMode.Points, gold(0.45f), strokeWidth = 3f * dp, cap = StrokeCap.Round)
        drawFan()
        drawWainscot()
        drawPilaster(0f)
        drawPilaster(w - side)
        drawRail()
    }

    private fun DrawScope.drawFan() {
        for (i in fanWedges.indices) {
            drawPath(fanWedges[i], tone(if (i % 2 == 0) wine else walnut, if (i % 2 == 0) 0.62f else 0.40f))
            drawPath(fanWedges[i], gold(0.72f), style = Stroke(width = 1.2f * dp))
        }
        drawCircle(bg, radius = fanR * 0.56f, center = fanCenter)
        drawCircle(tone(wine, 0.30f), radius = fanR * 0.50f, center = fanCenter)
        ring(fanCenter, fanR * 0.56f, gold(0.80f), 2f * dp)
        ring(fanCenter, fanR * 0.50f, gold(0.55f), 1f * dp)
        ring(fanCenter, fanR * 0.34f, gold(0.45f), 1f * dp)
        for (bead in 0 until 15) {
            val a = 6f + bead * 12f
            drawCircle(gold(0.75f), radius = 1.8f * dp, center = polar(fanCenter, fanR * 0.53f, a))
            drawLine(gold(0.30f), polar(fanCenter, fanR * 0.36f, a), polar(fanCenter, fanR * 0.48f, a), strokeWidth = 1f * dp)
        }
        ring(fanCenter, fanR * 1.16f, gold(0.30f), 1f * dp)
        ring(fanCenter, fanR * 1.20f, gold(0.18f), 1f * dp)
    }

    private fun DrawScope.drawPilaster(x: Float) {
        drawRect(tone(walnut, 0.30f), topLeft = Offset(x, 0f), size = Size(side, h))
        for (i in 0 until 3) {
            val fx = x + side * (0.22f + 0.28f * i)
            drawLine(shade(0.55f), Offset(fx, 0f), Offset(fx, h), strokeWidth = 2.4f * dp)
            drawLine(light(0.10f), Offset(fx + 1.8f * dp, 0f), Offset(fx + 1.8f * dp, h), strokeWidth = 0.8f * dp)
        }
        val edge = if (x == 0f) side else x
        drawLine(gold(0.60f), Offset(edge, 0f), Offset(edge, h), strokeWidth = 1.2f * dp)
    }

    private fun DrawScope.drawRail() {
        drawRect(shade(0.55f), topLeft = Offset(0f, railY + 18f * dp), size = Size(w, 6f * dp))
        drawRect(tone(walnut, 0.52f), topLeft = Offset(0f, railY - 4f * dp), size = Size(w, 14f * dp))
        drawRect(tone(walnut, 0.30f), topLeft = Offset(0f, railY + 10f * dp), size = Size(w, 8f * dp))
        drawLine(gold(0.90f), Offset(0f, railY - 4f * dp), Offset(w, railY - 4f * dp), strokeWidth = 1.6f * dp)
        drawLine(gold(0.55f), Offset(0f, railY + 10f * dp), Offset(w, railY + 10f * dp), strokeWidth = 1f * dp)
        var x = 3f * dp
        while (x < w) {
            drawRect(tone(walnut, 0.62f), topLeft = Offset(x, railY + 11f * dp), size = Size(5f * dp, 6f * dp))
            x += 10f * dp
        }
    }

    private fun DrawScope.drawWainscot() {
        drawRect(tone(walnut, 0.22f), topLeft = Offset(0f, railY), size = Size(w, h - railY))
        val faces = floatArrayOf(0.55f, 0.40f, 0.14f, 0.07f)
        for (p in panels.indices) {
            val r = panels[p]
            for (i in 0 until 4) drawPath(bevels[p][i], tone(walnut, faces[i]))
            val inner = Offset(r.left + bevel, r.top + bevel)
            val innerSize = Size(r.width - 2f * bevel, r.height - 2f * bevel)
            drawRect(tone(walnut, 0.27f), topLeft = inner, size = innerSize)
            val inlay = 9f * dp
            drawRect(
                gold(0.55f), topLeft = Offset(inner.x + inlay, inner.y + inlay),
                size = Size(innerSize.width - 2f * inlay, innerSize.height - 2f * inlay), style = Stroke(width = 1f * dp)
            )
            for (cx in floatArrayOf(inner.x + inlay, inner.x + innerSize.width - inlay)) {
                for (cy in floatArrayOf(inner.y + inlay, inner.y + innerSize.height - inlay)) {
                    drawCircle(bg, radius = 6f * dp, center = Offset(cx, cy))
                    ring(Offset(cx, cy), 6f * dp, gold(0.65f), 1f * dp)
                    drawCircle(gold(0.80f), radius = 2f * dp, center = Offset(cx, cy))
                }
            }
            drawPath(medallions[p], tone(wine, 0.75f))
            drawPath(medallions[p], gold(0.75f), style = Stroke(width = 1.4f * dp))
            drawPath(medallionCores[p], gold(0.60f), style = Stroke(width = 1f * dp))
            drawCircle(gold(0.85f), radius = 3.5f * dp, center = r.center)
        }
    }

    private companion object {
        const val WEDGES = 11
        const val LIGHT_GOLD = 2f
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// 4. LIQUID GLASS — kolam cairan berlapis + tetes lensa yang benar-benar membiaskan lapisan di belakangnya
// ---------------------------------------------------------------------------------------------------------------------------
internal class LiquidGlassScene(spec: SceneSpec) : ThemeScene(spec) {
    private val orchid = Color(0xFFC86BE8)
    private val cyan = Color(0xFF45C4E8)

    private class Layer(val path: Path, val color: Color)

    private class Lens(val center: Offset, val radius: Float, val clip: Path)

    private fun blob(build: Path.() -> Unit) = Path().apply(build)

    private val layers: List<Layer> = listOf(
        // Kolam atas: menggantung dari tepi atas dengan dua juntaian.
        Layer(blob {
            moveTo(w * 0.18f, 0f)
            cubicTo(w * 0.34f, h * 0.075f, w * 0.44f, h * 0.020f, w * 0.55f, h * 0.085f)
            cubicTo(w * 0.62f, h * 0.130f, w * 0.60f, h * 0.190f, w * 0.69f, h * 0.190f)
            cubicTo(w * 0.79f, h * 0.190f, w * 0.72f, h * 0.105f, w * 0.83f, h * 0.110f)
            cubicTo(w * 0.93f, h * 0.115f, w * 0.90f, h * 0.245f, w, h * 0.255f)
            lineTo(w, 0f)
            close()
        }, tone(accent, 0.30f)),
        Layer(blob {
            moveTo(w * 0.42f, 0f)
            cubicTo(w * 0.52f, h * 0.060f, w * 0.66f, h * 0.020f, w * 0.72f, h * 0.075f)
            cubicTo(w * 0.80f, h * 0.140f, w * 0.90f, h * 0.060f, w, h * 0.155f)
            lineTo(w, 0f)
            close()
        }, tone(orchid, 0.36f)),
        wave(0.690f, 0.610f, 0.770f, 0.660f, tone(accent, 0.22f)),
        wave(0.745f, 0.835f, 0.670f, 0.755f, tone(orchid, 0.28f)),
        wave(0.830f, 0.740f, 0.905f, 0.815f, tone(accent, 0.46f)),
        wave(0.885f, 0.960f, 0.820f, 0.910f, tone(cyan, 0.34f)),
        wave(0.955f, 0.895f, 0.990f, 0.935f, tone(accent, 0.62f))
    )

    private fun wave(left: Float, c1: Float, c2: Float, right: Float, color: Color) = Layer(
        blob {
            moveTo(0f, h * left)
            cubicTo(w * 0.34f, h * c1, w * 0.64f, h * c2, w, h * right)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }, color
    )

    /** Pita tipis melintang: memberi garis yang tampak membengkok saat lewat di bawah lensa. */
    private val contours: List<Path> = List(CONTOURS) { i ->
        val y = h * 0.17f + i * 9f * dp
        blob {
            moveTo(0f, y + h * 0.075f)
            cubicTo(w * 0.30f, y - h * 0.050f, w * 0.62f, y + h * 0.140f, w, y + h * 0.010f)
        }
    }

    private val lenses: List<Lens> = listOf(
        lens(0.84f, 0.235f, 0.155f),
        lens(0.13f, 0.290f, 0.095f),
        lens(0.21f, 0.775f, 0.225f),
        lens(0.80f, 0.700f, 0.105f),
        lens(0.70f, 0.900f, 0.155f),
        lens(0.62f, 0.120f, 0.045f)
    )

    private fun lens(x: Float, y: Float, r: Float): Lens {
        val c = Offset(w * x, h * y)
        return Lens(c, w * r, Path().apply { addOval(circleBounds(c, w * r)) })
    }

    private fun DrawScope.backdrop() {
        for (i in layers.indices) {
            drawPath(layers[i].path, layers[i].color)
            drawPath(layers[i].path, light(0.10f), style = Stroke(width = 1f * dp))
        }
        for (i in contours.indices) {
            drawPath(contours[i], tone(if (i < CONTOURS / 2) accent else cyan, 0.52f - 0.055f * i), style = Stroke(width = 1.4f * dp))
        }
    }

    override fun DrawScope.draw() {
        backdrop()
        for (i in lenses.indices) drawLens(lenses[i])
        // Percikan kecil di sekitar lensa besar.
        droplet(Offset(w * 0.46f, h * 0.735f), 7f * dp)
        droplet(Offset(w * 0.51f, h * 0.765f), 4f * dp)
        droplet(Offset(w * 0.30f, h * 0.330f), 5f * dp)
        droplet(Offset(w * 0.69f, h * 0.222f), 9f * dp)
    }

    private fun DrawScope.drawLens(lens: Lens) {
        val c = lens.center
        val r = lens.radius
        drawCircle(shade(0.34f), radius = r, center = Offset(c.x + r * 0.07f, c.y + r * 0.15f))
        // Bias: isi lensa = latar yang sama, diperbesar dari pusat lensa.
        clipPath(lens.clip) {
            drawRect(bg, topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2f, r * 2f))
            scale(MAGNIFY, pivot = c) { backdrop() }
            drawCircle(accent.copy(alpha = 0.10f), radius = r, center = c)
            drawCircle(light(0.045f), radius = r * 0.92f, center = Offset(c.x - r * 0.10f, c.y - r * 0.14f))
        }
        ring(c, r, light(0.34f), 1.4f * dp)
        ring(c, r - 4f * dp, light(0.09f), 3f * dp)
        arc(c, r * 0.80f, 195f, 62f, light(0.55f), r * 0.065f)
        arc(c, r * 0.80f, 268f, 8f, light(0.55f), r * 0.065f)
        arc(c, r * 0.84f, 28f, 78f, tone(cyan, 0.95f), r * 0.035f)
        arc(c, r * 0.93f, 40f, 50f, tone(orchid, 0.95f), r * 0.020f)
        drawCircle(light(0.75f), radius = r * 0.050f, center = Offset(c.x - r * 0.40f, c.y - r * 0.46f))
    }

    private fun DrawScope.droplet(c: Offset, r: Float) {
        drawCircle(shade(0.30f), radius = r, center = Offset(c.x + r * 0.15f, c.y + r * 0.30f))
        drawCircle(tone(accent, 0.45f), radius = r, center = c)
        ring(c, r, light(0.35f), 1f * dp)
        drawCircle(light(0.75f), radius = r * 0.22f, center = Offset(c.x - r * 0.35f, c.y - r * 0.38f))
    }

    private companion object {
        const val CONTOURS = 7
        const val MAGNIFY = 1.28f
    }
}
