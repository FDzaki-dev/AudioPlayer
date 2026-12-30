package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.rudi.audioplayer.data.SkinPalette
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val TAU = (2.0 * PI).toFloat()
private const val QUARTER = (PI / 2.0).toFloat()
private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

private data class Pt(val x: Float, val y: Float)

/** Bahan bingkai per tema: tiga nada logam + bentuk bintang medali. */
private class Metal(val light: Int, val mid: Int, val dark: Int, val points: Int, val ratio: Float, val angular: Boolean = false)

private fun metalOf(identity: ThemeIdentity): Metal = when (identity) {
    ThemeIdentity.APPLE -> Metal(0xFFF4F4F6.toInt(), 0xFF9A9AA4.toInt(), 0xFF34343C.toInt(), 8, 0.34f)
    ThemeIdentity.TACTILE -> Metal(0xFFD2D5DA.toInt(), 0xFF74787F.toInt(), 0xFF1F2126.toInt(), 6, 0.55f, true)
    ThemeIdentity.SKEU_DARK_LITE -> Metal(0xFFFBEAB0.toInt(), 0xFFB8893B.toInt(), 0xFF46300E.toInt(), 16, 0.5f)
    ThemeIdentity.CALM_RETRO -> Metal(0xFFC9F5BD.toInt(), 0xFF4E8A50.toInt(), 0xFF102312.toInt(), 4, 0.28f, true)
    ThemeIdentity.LIQUID_GLASS -> Metal(0xFFEFFAFF.toInt(), 0xFF7FB8D8.toInt(), 0xFF183650.toInt(), 6, 0.45f)
    ThemeIdentity.AURORA -> Metal(0xFFC4FFEA.toInt(), 0xFF4FB6A8.toInt(), 0xFF122F3C.toInt(), 8, 0.3f)
    ThemeIdentity.SPACE -> Metal(0xFFECE6FF.toInt(), 0xFF8A74D6.toInt(), 0xFF1F174A.toInt(), 12, 0.36f)
    ThemeIdentity.ULTRAMARINE -> Metal(WHITE, 0xFFC3C9E6.toInt(), 0xFF141C66.toInt(), 4, 0.5f, true)
    ThemeIdentity.SYNTHWAVE -> Metal(0xFFFFD6EE.toInt(), 0xFFD4509E.toInt(), 0xFF330F48.toInt(), 10, 0.42f, true)
}

/**
 * Wajah skin tema: bingkai cetak berlapis, ukiran manik dan guilloche, ornamen sudut, mahkota, serta medali.
 * Digambar SEKALI ke Bitmap (tanpa animasi, tanpa blur).
 */
internal object ThemeSkinPainter {
    /** [w]/[h]/[radius] dalam satuan gambar kanvas (dp). */
    fun paint(
        canvas: Canvas,
        w: Float,
        h: Float,
        radius: Float,
        skin: SkinPalette,
        res: Resources,
        stage: RectF? = null
    ) {
        when (skin.identity) {
            ThemeIdentity.APPLE -> AppleSkin(canvas, w, h, radius).card()
            ThemeIdentity.TACTILE -> TactileSkin(canvas, w, h, radius).card()
            ThemeIdentity.SKEU_DARK_LITE -> QuietLuxurySkin(canvas, w, h, radius, stage).card()
            ThemeIdentity.CALM_RETRO -> PhosphorSkin(canvas, w, h, radius, stage).card()
            ThemeIdentity.LIQUID_GLASS -> LiquidGlassSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.AURORA -> AuroraSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.SPACE -> SpaceSceneSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.ULTRAMARINE -> KleinSkin(canvas, w, h, radius, stage).card()
            else -> Engraver(canvas, w, h, radius, skin).card()
        }
    }

    /** Ornamen tombol Play bubble; [size] diameter dalam dp. */
    fun ornament(canvas: Canvas, size: Float, skin: SkinPalette, res: Resources) {
        when (skin.identity) {
            ThemeIdentity.APPLE -> AppleSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.TACTILE -> TactileSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.SKEU_DARK_LITE -> QuietLuxurySkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.CALM_RETRO -> PhosphorSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.LIQUID_GLASS -> LiquidGlassSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.AURORA -> AuroraSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.SPACE -> SpaceSceneSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.ULTRAMARINE -> KleinSkin(canvas, size, size, 0f).ornament()
            else -> Engraver(canvas, size, size, size / 2f, skin).bezel()
        }
    }
}

private class Engraver(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val skin: SkinPalette
) {
    private val metal = metalOf(skin.identity)
    private val t = max(5f, min(h * 0.1f, 8f))
    private val pill = radius > h * 0.4f
    private val body = RectF(0f, 0f, w, h)

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        c.drawRect(body, gradient(intArrayOf(skin.casing, shade(skin.casing, 0.55f))))
        val medalRadius = min(h * 0.3f, w * 0.14f)
        val medalX = w - t - h * 0.42f
        val showMedal = !pill && w >= h * 1.3f
        if (showMedal) guilloche(medalX, h / 2f, medalRadius)
        molding()
        beads()
        if (!pill) corners()
        crest(t, 1f)
        crest(h - t, -1f)
        if (showMedal) medal(medalX, h / 2f, medalRadius)
        c.restore()
    }

    fun bezel() {
        val mid = w / 2f
        c.drawCircle(mid, mid, mid - 1.6f, stroke(metalPaint(), 2.6f))
        c.drawCircle(mid, mid, mid - 0.4f, stroke(solid(metal.dark), 0.8f))
        c.drawCircle(mid, mid, mid - 3.2f, stroke(solid(metal.dark), 0.8f))
        for (i in 0 until 24) {
            val q = i * TAU / 24
            c.drawCircle(mid + cos(q) * (mid - 5f), mid + sin(q) * (mid - 5f), 0.7f, solid(metal.light))
        }
    }

    private fun molding() {
        ring(t * 0.5f, metalPaint(), t)
        ring(0.4f, solid(metal.dark), 0.8f)
        ring(t * 0.28f, solid(metal.light, 0.85f), 0.55f)
        ring(t * 0.72f, solid(metal.dark, 0.9f), 1.1f)
        ring(t, solid(metal.light, 0.7f), 0.5f)
        ring(t + 1.6f, solid(metal.dark, 0.8f), 0.8f)
    }

    /** Manik ukir berjarak sama sepanjang garis tengah bingkai. */
    private fun beads() {
        val inset = t * 0.5f
        val r = max(radius - inset, 1f)
        val points = arc(w - inset - r, inset + r, r, -QUARTER, 0f) +
            arc(w - inset - r, h - inset - r, r, 0f, QUARTER) +
            arc(inset + r, h - inset - r, r, QUARTER, 2 * QUARTER) +
            arc(inset + r, inset + r, r, 2 * QUARTER, 3 * QUARTER)
        var travelled = 0f
        (points + points.first()).zipWithNext { a, b ->
            val segment = hypot(b.x - a.x, b.y - a.y)
            val step = t * 0.62f
            val count = ceil((segment - travelled) / step).toInt().coerceAtLeast(0)
            for (i in 0 until count) {
                val u = (travelled + i * step) / segment
                val x = a.x + (b.x - a.x) * u
                val y = a.y + (b.y - a.y) * u
                c.drawCircle(x + 0.25f, y + 0.25f, t * 0.11f, solid(metal.dark))
                c.drawCircle(x, y, t * 0.09f, solid(metal.light))
            }
            travelled += count * step - segment
        }
    }

    private fun guilloche(cx: Float, cy: Float, r: Float) {
        for (k in 0..2) {
            val pts = (0 until 360).map { i ->
                val a = i * TAU / 360
                val rr = r * (1.55f + k * 0.22f) + r * 0.12f * sin(18 * a + k * 2.1f)
                Pt(cx + rr * cos(a), cy + rr * sin(a))
            }
            c.drawPath(path(pts, true), stroke(solid(skin.accent, 0.16f), 0.45f))
        }
    }

    private fun corners() {
        val s = min(h * 0.3f, 30f)
        val o = t + 2.2f
        for (right in listOf(false, true)) {
            for (bottom in listOf(false, true)) {
                val at = { u: Float, v: Float ->
                    Pt(if (right) w - o - u * s else o + u * s, if (bottom) h - o - v * s else o + v * s)
                }
                if (metal.angular) deco(at) else scroll(at)
            }
        }
    }

    /** Sudut art-deco: tiga garis pahat bertingkat + paku persegi. */
    private fun deco(at: (Float, Float) -> Pt) {
        listOf(0f, 0.14f, 0.28f).forEachIndexed { k, off ->
            val len = 1.25f - k * 0.32f
            engrave(listOf(at(off, len), at(off, off + 0.16f), at(off + 0.16f, off), at(len, off)), if (k == 0) 1.2f else 0.8f)
        }
        engrave(listOf(at(0.4f, 0.4f), at(0.56f, 0.4f), at(0.56f, 0.56f), at(0.4f, 0.56f)), 0.9f, true)
    }

    /** Sudut ukiran sulur: batang melengkung, gelung, dan daun, dicerminkan pada diagonal. */
    private fun scroll(at: (Float, Float) -> Pt) {
        for (mirrored in listOf(false, true)) {
            val q = { u: Float, v: Float -> if (mirrored) at(v, u) else at(u, v) }
            engrave(bezier(q(0.05f, 0.05f), q(0.55f, -0.08f), q(1.05f, 0.02f), q(1.5f, 0.04f)), 1f)
            val curl = (0 until 38).map { i ->
                val reach = 0.2f * (1f - i / 40f)
                val angle = i / 40f * 3f * PI.toFloat() - QUARTER
                q(0.92f + reach * cos(angle), 0.25f + reach * sin(angle))
            }
            engrave(curl, 0.9f)
            leaf(q(0.2f, 0.1f), q(0.72f, 0.36f), -0.28f)
            leaf(q(0.55f, 0.06f), q(0.98f, 0.02f), 0.3f)
        }
        leaf(at(0.04f, 0.04f), at(0.62f, 0.62f), 0.2f)
        leaf(at(0.04f, 0.04f), at(0.62f, 0.62f), -0.2f)
    }

    /** Mahkota di tengah tepi atas/bawah; [dir] +1 ke bawah, -1 ke atas. */
    private fun crest(y: Float, dir: Float) {
        val cx = w / 2f
        val k = min(h * 0.12f, 11f)
        for (i in listOf(-3, -2, -1, 1, 2, 3)) {
            val a = QUARTER + i * 0.36f
            val reach = if (i < 0) -i else i
            val tip = Pt(cx + cos(a) * k * (2.1f - reach * 0.25f), y + dir * sin(a) * k * (1.05f - reach * 0.08f))
            if (metal.angular) {
                engrave(listOf(Pt(cx + i * 1.2f, y), tip), 0.9f)
            } else {
                leaf(Pt(cx, y), tip, if (i * dir < 0) 0.22f else -0.22f)
            }
        }
        val top = Pt(cx, y - dir * 0.5f)
        val end = Pt(cx, y + dir * k * 1.45f)
        leaf(top, end, 0.34f)
        leaf(top, end, -0.34f)
        for (d in listOf(-1f, 1f)) {
            engrave(
                bezier(
                    Pt(cx + d * k * 1.6f, y + dir), Pt(cx + d * k * 2.6f, y + dir * k * 0.7f),
                    Pt(cx + d * k * 3.6f, y + dir * 0.4f), Pt(cx + d * k * 5f, y + dir * 1.2f)
                ),
                0.8f
            )
        }
    }

    private fun medal(cx: Float, cy: Float, r: Float) {
        val alpha = 0.9f
        c.drawCircle(cx + 1f, cy + 1.4f, r * 1.13f, solid(BLACK, 0.5f))
        val teeth = max(24, (r * 2.2f).toInt())
        val gear = (0 until 2 * teeth).map { i ->
            val rr = r * if (i % 2 == 0) 1.14f else 1.04f
            Pt(cx + rr * cos(i * PI.toFloat() / teeth), cy + rr * sin(i * PI.toFloat() / teeth))
        }
        c.drawPath(path(gear, true), metalPaint(alpha))
        c.drawCircle(cx, cy, r, metalPaint(alpha, reversed = true))
        c.drawCircle(cx, cy, r * 0.84f, solid(metal.dark, alpha))
        c.drawCircle(cx, cy, r * 0.84f, stroke(solid(metal.light, 0.7f), 0.6f))
        for (i in 0 until 32) {
            val q = i * TAU / 32
            c.drawCircle(cx + cos(q) * r * 0.92f, cy + sin(q) * r * 0.92f, r * 0.028f, solid(metal.light, alpha))
        }
        val lattice = stroke(solid(metal.mid, 0.5f), 0.35f)
        val oval = RectF(cx - r * 0.8f, cy - r * 0.3f, cx + r * 0.8f, cy + r * 0.3f)
        for (k in 0 until 12) {
            c.save()
            c.rotate(k * 15f, cx, cy)
            c.drawOval(oval, lattice)
            c.restore()
        }
        star(cx, cy, r * 0.54f, metal.ratio, PI.toFloat() / metal.points, alpha)
        star(cx, cy, r * 0.76f, metal.ratio * 0.7f, 0f, alpha)
        if (skin.identity == ThemeIdentity.SPACE) {
            val orbit = (0 until 60).map { i ->
                val u = i * TAU / 60
                Pt(cx + r * 0.98f * cos(u), cy + r * 0.28f * sin(u) - r * 0.3f * cos(u))
            }
            c.drawPath(path(orbit, true), stroke(metalPaint(alpha), 1.2f))
        }
        c.drawCircle(cx, cy, r * 0.19f, metalPaint(alpha))
        c.drawCircle(cx, cy, r * 0.13f, solid(skin.accent, alpha))
        c.drawCircle(cx - r * 0.04f, cy - r * 0.04f, r * 0.04f, solid(WHITE, alpha))
    }

    /** Bintang bersegi: tiap sinar dibelah terang/sedang sehingga tampak dipahat. */
    private fun star(cx: Float, cy: Float, r: Float, ratio: Float, offset: Float, alpha: Float) {
        val half = PI.toFloat() / metal.points
        val centre = Pt(cx, cy)
        for (i in 0 until metal.points) {
            val q = offset + i * TAU / metal.points - QUARTER
            val tip = Pt(cx + r * cos(q), cy + r * sin(q))
            for (side in listOf(-1f, 1f)) {
                val valley = Pt(cx + r * ratio * cos(q + side * half), cy + r * ratio * sin(q + side * half))
                c.drawPath(path(listOf(centre, valley, tip), true), solid(if (side < 0) metal.light else metal.mid, alpha))
                c.drawLine(valley.x, valley.y, tip.x, tip.y, stroke(solid(metal.dark, alpha), 0.35f))
            }
        }
    }

    private fun leaf(a: Pt, b: Pt, bend: Float) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        fun control(along: Float, k: Float) = Pt(a.x + dx * along - dy * bend * k, a.y + dy * along + dx * bend * k)
        val outline = bezier(a, control(0.3f, 1f), control(0.7f, 1f), b) + bezier(b, control(0.7f, 0.25f), control(0.3f, 0.25f), a)
        val shape = path(outline, true)
        c.save()
        c.translate(0.6f, 0.6f)
        c.drawPath(shape, solid(BLACK, 0.55f))
        c.restore()
        c.drawPath(shape, metalPaint())
        c.drawPath(path(bezier(a, control(0.3f, 0.6f), control(0.7f, 0.6f), b), false), stroke(solid(metal.dark, 0.8f), 0.4f))
    }

    /** Garis pahat: bayangan gelap bergeser + muka logam. */
    private fun engrave(points: List<Pt>, width: Float, closed: Boolean = false) {
        val shape = path(points, closed)
        c.save()
        c.translate(0.6f, 0.6f)
        c.drawPath(shape, stroke(solid(BLACK, 0.6f), width))
        c.restore()
        c.drawPath(shape, stroke(metalPaint(), width))
    }

    private fun ring(inset: Float, paint: Paint, width: Float) {
        val r = max(radius - inset, 1f)
        c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, stroke(paint, width))
    }

    private fun arc(cx: Float, cy: Float, r: Float, from: Float, to: Float) = (0..24).map { i ->
        val a = from + (to - from) * i / 24
        Pt(cx + r * cos(a), cy + r * sin(a))
    }

    private fun bezier(a: Pt, b: Pt, d: Pt, e: Pt) = (0..20).map { i ->
        val s = i / 20f
        val r = 1f - s
        Pt(
            r * r * r * a.x + 3 * r * r * s * b.x + 3 * r * s * s * d.x + s * s * s * e.x,
            r * r * r * a.y + 3 * r * r * s * b.y + 3 * r * s * s * d.y + s * s * s * e.y
        )
    }

    private fun path(points: List<Pt>, closed: Boolean) = Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        if (closed) close()
    }

    private fun solid(color: Int, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = (alpha * 255f).toInt()
    }

    private fun gradient(colors: IntArray, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
        this.alpha = (alpha * 255f).toInt()
    }

    private fun metalPaint(alpha: Float = 1f, reversed: Boolean = false): Paint {
        val tones = intArrayOf(metal.light, metal.mid, metal.dark, metal.mid, metal.light, metal.mid, metal.dark)
        if (reversed) tones.reverse()
        return gradient(tones, alpha)
    }

    private fun stroke(paint: Paint, width: Float) = paint.apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeJoin = Paint.Join.ROUND
    }

    private fun shade(color: Int, keep: Float): Int {
        fun channel(shift: Int) = (((color ushr shift) and 0xFF) * keep).toInt() shl shift
        return BLACK or channel(16) or channel(8) or channel(0)
    }
}
