package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.min

private const val BLUE = 0xFF0A84FF.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()
private const val GRAPHITE = 0xFF1C1C1E.toInt()
private const val INK = 0xFFF2F2F7.toInt()
private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLANE_MIN_STAGE = 270f
private const val BADGE_MAX = 56f

/**
 * Skin Apple "Sutra Biru": tiga gelombang biru dari kanan bawah di atas grafit, bingkai logam, dan emblem asimetris
 * (equalizer + not, pesawat kertas, garis gelombang). Semua koordinat dp; digambar sekali ke Bitmap.
 */
internal class AppleSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {

    fun card(stage: RectF? = null) {
        val body = RectF(0f, 0f, w, h)
        c.save()
        c.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        c.drawRect(body, gradient(0f, 0f, w, h, intArrayOf(GRAPHITE, 0xFF16161A.toInt(), 0xFF0B0B0D.toInt())))
        wave(0.98f, 0.52f, 0xFF12325C.toInt(), 0xFF0A1A33.toInt())
        wave(1.06f, 0.66f, 0xFF0B5CC0.toInt(), 0xFF0A2A55.toInt())
        wave(1.14f, 0.82f, 0xFF3E9BFF.toInt(), 0xFF0A5FC4.toInt())
        stage?.let { furnish(it) }
        c.restore()
        val rim = gradient(0f, 0f, w, h, METAL).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        c.drawRoundRect(RectF(0.7f, 0.7f, w - 0.7f, h - 0.7f), radius, radius, rim)
        if (w <= BADGE_MAX) c.drawCircle(w / 2f, h / 2f, min(w, h) / 2f - 1f, stroke(BLUE, 2f))
    }

    /** Dua sabit logam tak sama panjang untuk tombol Play bubble. */
    fun ornament() {
        val outer = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        c.drawArc(outer, -30f, 145f, false, stroke(0xFFC9CBD1.toInt(), 2.4f))
        c.drawArc(outer, 170f, 70f, false, stroke(alpha(WHITE, 0.85f), 1.2f))
    }

    /** Muka tombol; glif digambar terpisah. */
    fun key(x: Float, y: Float, r: Float, main: Boolean) {
        c.drawCircle(x, y + 1.5f, r, fill(alpha(BLACK, 0.5f)))
        val colors = if (main) intArrayOf(0xFF5EB0FF.toInt(), BLUE, 0xFF0556B8.toInt())
        else intArrayOf(0xFF4A4B53.toInt(), GRAPHITE)
        c.drawCircle(x, y, r, gradient(x, y - r, x, y + r, colors))
        val rim = gradient(x - r, y - r, x + r, y + r, METAL).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        c.drawCircle(x, y, r - 0.6f, rim)
    }

    private fun wave(left: Float, right: Float, top: Int, bottom: Int) {
        val path = Path().apply {
            moveTo(0f, h * left)
            cubicTo(w * 0.3f, h * left, w * 0.55f, h * right, w, h * right)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        c.drawPath(path, gradient(0f, h * right, 0f, h, intArrayOf(top, bottom)))
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val title = RectF(area.left + ROW + 6f, top, area.right, top + ROW)
        c.drawRoundRect(title, 14f, 14f, fill(alpha(0xFF141418.toInt(), 0.92f)))
        c.drawRoundRect(title, 14f, 14f, stroke(alpha(WHITE, 0.3f), 1f))
        equalizer(title.right, title.top)
        soundLine(area.left + 24f, top - 11f)
        if (area.width() >= PLANE_MIN_STAGE) paperPlane(area.left, top + ROW)
    }

    private fun equalizer(right: Float, top: Float) {
        floatArrayOf(7f, 13f, 22f, 11f, 17f).forEachIndexed { i, height ->
            val x = right - 46f + i * 6f
            val color = if (i == 2) BLUE else alpha(INK, 0.55f)
            c.drawLine(x, top + 50f - height, x, top + 50f, stroke(color, 2.6f))
        }
        note(right - 13f, top + 20f, BLUE)
    }

    private fun note(x: Float, y: Float, color: Int) {
        c.drawCircle(x, y, 3.2f, fill(color))
        val stem = Path().apply {
            moveTo(x + 2.6f, y)
            lineTo(x + 2.6f, y - 11f)
            lineTo(x + 8f, y - 8f)
        }
        c.drawPath(stem, stroke(color, 1.6f))
    }

    /** Garis gelombang tak beraturan di tepi atas. */
    private fun soundLine(x: Float, y: Float) {
        val heights = floatArrayOf(1f, 3f, 7f, 4f, 2f, 5f, 9f, 3f, 1f, 2f, 4f, 1f)
        heights.forEachIndexed { i, half ->
            val px = x + i * 4f
            c.drawLine(px, y - half * 0.8f, px, y + half * 0.8f, stroke(alpha(if (i == 6) BLUE else INK, 0.7f), 1.4f))
        }
    }

    /** Pesawat kertas berjejak putus-putus membawa not, di sela kiri bawah. */
    private fun paperPlane(left: Float, rowBottom: Float) {
        val dots = listOf(6f to 38f, 13f to 39f, 20f to 36f, 25f to 31f, 28f to 26f, 33f to 23f)
        dots.forEach { (x, y) -> c.drawCircle(left + x, rowBottom + y, 1f, fill(alpha(INK, 0.6f))) }
        val x = left + 38f
        val y = rowBottom + 20f
        fun face(color: Int, vararg p: Float) {
            val path = Path().apply {
                moveTo(x + p[0], y + p[1])
                lineTo(x + p[2], y + p[3])
                lineTo(x + p[4], y + p[5])
                close()
            }
            c.drawPath(path, fill(color))
        }
        face(INK, 0f, 0f, 30f, -12f, 10f, 6f)
        face(0xFFB9BAC1.toInt(), 10f, 6f, 30f, -12f, 19f, 14f)
        face(BLUE, 10f, 6f, 11f, 15f, 15f, 10f)
        note(x + 33f, y + 8f, BLUE)
    }

    private fun alpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255f).toInt() shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun gradient(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray) =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP)
        }

    private companion object {
        val METAL = longArrayOf(0xFFF4F5F7, 0xFF8B8E96, 0xFFE9EAEE, 0xFF55565E, 0xFFC9CBD1)
            .map { it.toInt() }.toIntArray()
    }
}
