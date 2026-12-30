package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min

private const val BLUE = 0xFF0A84FF.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()
private const val STEPS = 60

private data class Point(val x: Float, val y: Float)

/**
 * Skin Apple "titanium cair": pita logam tak simetris yang tebal di pojok kanan bawah dan meruncing ke atas, garis ukir
 * yang mengikutinya, tetesan logam, serta satu garis biru. Pada ukuran pendek/kapsul pita menipis ke tepi bawah agar
 * judul dan tombol tetap bersih. Digambar sekali ke Bitmap.
 */
internal class AppleSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {
    private val low = radius > h * 0.4f || h < 90f
    private val band = if (low) min(w * 0.4f, max(h * 1.8f, 60f)) else min(w * 0.36f, h * 1.2f)
    private val start = w - band

    fun card() {
        val body = RectF(0f, 0f, w, h)
        c.save()
        c.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        c.drawRect(body, gradient(intArrayOf(0xFF26262B.toInt(), 0xFF1C1C1E.toInt(), 0xFF0B0B0D.toInt())))
        ribbon()
        if (!low) drops()
        accent()
        border(0.8f, metal(), 1.6f)
        border(2.1f, solid(WHITE, 0.16f), 0.5f)
        c.restore()
    }

    /** Dua sabit logam tak sama panjang untuk tombol Play bubble. */
    fun ornament() {
        val outer = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        c.drawArc(outer, -30f, 145f, false, stroke(metal(), 2.4f))
        c.drawArc(outer, 170f, 70f, false, stroke(solid(WHITE, 0.85f), 1.2f))
    }

    private fun ribbon() {
        val top = curve(
            Point(start, h + 1f), Point(start + band * 0.62f, h * 0.86f),
            Point(w - band * 0.2f, h * 0.36f), Point(w + 1f, h * 0.1f)
        )
        val bottom = curve(
            Point(w - band * 0.34f, h + 1f), Point(w - band * 0.14f, h * 0.88f),
            Point(w - band * 0.1f, h * 0.7f), Point(w + 1f, h * 0.52f)
        )
        val rise = if (low) 0.8f else 2f
        for (k in 1..7) {
            val line = top.map { Point(it.x - k * 4.5f, it.y - k * rise) }
            c.drawPath(path(line), stroke(solid(WHITE, 0.17f * (1f - k / 8f)), 0.55f))
        }
        val shadow = top.map { Point(it.x - 1.6f, it.y - 2.2f) } + bottom.reversed()
        c.drawPath(path(shadow).apply { close() }, solid(BLACK, 0.6f))
        c.drawPath(path(top + bottom.reversed()).apply { close() }, metal())
        fun between(t: Float) = path(top.zip(bottom) { a, b -> Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) })
        c.drawPath(between(0f), stroke(solid(WHITE), 0.9f))
        c.drawPath(between(0.14f), stroke(solid(0xFF3A3B42.toInt(), 0.75f), 1.4f))
        c.drawPath(between(0.24f), stroke(solid(WHITE, 0.85f), 0.8f))
        c.drawPath(between(0.72f), stroke(solid(0xFF55565E.toInt(), 0.6f), 0.7f))
        c.drawPath(between(1f), stroke(solid(WHITE, 0.5f), 0.5f))
    }

    private fun drops() {
        drop(w - band * 0.44f, h * 0.56f, h * 0.046f)
        drop(w - band * 0.63f, h * 0.69f, h * 0.03f)
        drop(w - band * 0.76f, h * 0.62f, h * 0.018f)
    }

    private fun drop(x: Float, y: Float, r: Float) {
        c.drawCircle(x + 1f, y + 1.6f, r, solid(BLACK, 0.6f))
        c.drawCircle(x, y, r, solid(0xFF6E6F78.toInt()))
        c.drawCircle(x - r * 0.1f, y - r * 0.12f, r * 0.82f, solid(0xFFB9BAC1.toInt()))
        c.drawCircle(x - r * 0.22f, y - r * 0.26f, r * 0.52f, solid(0xFFD9DAE0.toInt()))
        c.drawCircle(x - r * 0.34f, y - r * 0.4f, r * 0.2f, solid(WHITE))
    }

    private fun accent() {
        val y = h - if (low) 4f else 6f
        val end = start - 2f
        val line = bezier(Point(radius * 0.8f, y), Point(end * 0.35f, y + 3f), Point(end * 0.68f, y - 4f), Point(end, y))
        c.drawPath(path(line), stroke(solid(BLUE), 1.3f))
        c.drawCircle(end, y, 2.4f, solid(BLUE))
    }

    /** Pita memakai tinggi yang dipampatkan pada ukuran pendek. */
    private fun curve(a: Point, b: Point, d: Point, e: Point): List<Point> {
        fun fit(p: Point) = if (low) Point(p.x, h - (h - p.y) * 0.28f) else p
        return bezier(fit(a), fit(b), fit(d), fit(e))
    }

    private fun bezier(a: Point, b: Point, d: Point, e: Point) = (0..STEPS).map { i ->
        val s = i / STEPS.toFloat()
        val r = 1f - s
        Point(
            r * r * r * a.x + 3 * r * r * s * b.x + 3 * r * s * s * d.x + s * s * s * e.x,
            r * r * r * a.y + 3 * r * r * s * b.y + 3 * r * s * s * d.y + s * s * s * e.y
        )
    }

    private fun path(points: List<Point>) = Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    }

    private fun border(inset: Float, paint: Paint, width: Float) {
        val r = max(radius - inset, 1f)
        c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, stroke(paint, width))
    }

    private fun solid(color: Int, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = (alpha * 255f).toInt()
    }

    private fun gradient(colors: IntArray) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
    }

    private fun metal(): Paint = gradient(
        longArrayOf(0xFFF7F7F9, 0xFFB9BAC1, 0xFF55565E, 0xFFD9DAE0, 0xFF6E6F78, 0xFFC9CAD1, 0xFF3A3B42)
            .map { it.toInt() }.toIntArray()
    )

    private fun stroke(paint: Paint, width: Float) = paint.apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeJoin = Paint.Join.ROUND
    }
}
