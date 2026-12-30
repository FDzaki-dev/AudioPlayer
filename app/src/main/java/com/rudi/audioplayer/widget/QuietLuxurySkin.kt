package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal const val QUIET_PLAY_FACE = 0xFF8E2F48.toInt()

private const val INK = 0xFF2A1408.toInt()
private const val CREAM = 0xFFFFE7A8.toInt()
private const val ROW = 62f
private const val ROWS_HALF = 53f
private const val PLAY_OFFSET = 86f
private const val SIDE_CLEAR = 74f

/**
 * Skin Quiet Luxury: bingkai emas, guilloche dari tombol Play, mahkota, not, dan piringan hitam.
 * [stage] = area isi widget penuh (dp); null (ringkas/tinggi/bubble) = tanpa ornamen posisional.
 * Digambar sekali ke Bitmap.
 */
internal class QuietLuxurySkin(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val stage: RectF? = null
) {
    private val low = h < 90f
    private val rowTop = stage?.let { it.centerY() - ROWS_HALF }
    private val px = stage?.centerX() ?: if (low) w - 60f else w / 2f
    private val py = rowTop?.let { it + PLAY_OFFSET } ?: (h / 2f)

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        backdrop()
        guilloche()
        stage?.let { furnish(it) }
        frame()
        if (w >= 100f) {
            crown()
            val y = if (low) 9f else 14f
            val r = if (low) 4f else 6f
            star(13f, y, r)
            star(w - 13f, y, r)
            star(13f, h - y, r)
            star(w - 13f, h - y, r)
        }
        c.restore()
    }

    /** Cincin emas ganda untuk tombol Play bubble. */
    fun ornament() {
        val mid = w / 2f
        c.drawCircle(mid, mid, mid - 1.8f, gold(Paint.Style.STROKE, 2.6f))
        c.drawCircle(mid, mid, mid - 4.4f, gold(Paint.Style.STROKE, 0.8f))
    }

    private fun backdrop() {
        val base = paint(0xFF140B0D.toInt())
        base.shader = RadialGradient(px, py, max(w * 0.55f, 1f), 0xFF70283B.toInt(), 0xFF140B0D.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, base)
    }

    private fun guilloche() {
        val line = gold(Paint.Style.STROKE, 0.6f)
        for (ring in 1..28) {
            val base = 27f + ring * 7f
            val path = Path()
            for (i in 0..240) {
                val a = i / 240f * 2f * PI.toFloat()
                val r = base + 3.4f * sin(24f * a + ring * 0.55f)
                val x = px + r * cos(a)
                val y = py + r * sin(a)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            line.alpha = max(35, 190 - ring * 7)
            c.drawPath(path, line)
        }
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val cover = RectF(area.left, top, area.left + ROW, top + ROW)
        val well = RectF(area.left + ROW + 6f, top, area.right, top + ROW)
        for (box in listOf(cover, well)) {
            box.inset(-1.4f, -1.4f)
            c.drawRoundRect(box, 14.5f, 14.5f, gold(Paint.Style.STROKE, 2.2f))
        }
        c.drawCircle(px, py + 3f, 25f, paint(0x80000000.toInt()))
        c.drawCircle(px, py, 24f, gold())

        val leftStart = area.left + 4f
        val left = px - SIDE_CLEAR - leftStart
        if (left >= 46f) {
            clef(leftStart + left * 0.25f, py + 2f)
            note(leftStart + left * 0.62f, py + 8f, 0.9f, false)
            note(leftStart + left * 0.9f, py - 8f, 0.8f, true)
            star(leftStart + left * 0.45f, py - 10f, 5f)
            star(leftStart + left * 0.05f, py - 14f, 3f)
            star(leftStart + left * 0.76f, py + 15f, 3.5f)
        }
        val rightStart = px + SIDE_CLEAR
        val right = area.right - 4f - rightStart
        if (right >= 46f) {
            vinyl(rightStart + right * 0.72f, py, min(20f, right * 0.27f))
            note(rightStart + right * 0.08f, py + 9f, 0.85f, false)
            note(rightStart + right * 0.3f, py - 9f, 0.75f, false)
            star(rightStart + right * 0.45f, py + 14f, 5f)
            star(rightStart + right * 0.98f, py - 13f, 4f)
        }
        for (dx in intArrayOf(-62, -44, 44, 62)) star(w / 2f + dx, max(top - 9f, 9f), 3f)
        star(w / 2f, h - 14f, 5f)
    }

    private fun frame() {
        val t = if (low) 5f else 7f
        val ring = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW)
            val inner = max(radius - t, 1f)
            addRoundRect(RectF(t, t, w - t, h - t), inner, inner, Path.Direction.CW)
        }
        c.drawPath(ring, gold())
        edge(t, 0xFF1A0D06.toInt(), 1.6f)
        edge(t * 0.55f, 0xFF5A3D19.toInt(), 0.8f)
        edge(t + 2.4f, 0xFFC9A35C.toInt(), 0.7f)
    }

    private fun edge(inset: Float, color: Int, width: Float) {
        val r = max(radius - inset, 1f)
        c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, stroke(color, width))
    }

    private fun crown() {
        val top = if (low) 2f else 5f
        val tall = if (low) 7f else ((rowTop ?: 24f) - 7f).coerceIn(7f, 17f)
        val half = if (low) 11f else 17f
        val x = w / 2f
        val base = top + tall
        val path = Path().apply {
            moveTo(x - half, base)
            lineTo(x - half * 1.1f, top + tall * 0.25f)
            lineTo(x - half * 0.5f, top + tall * 0.6f)
            lineTo(x, top)
            lineTo(x + half * 0.5f, top + tall * 0.6f)
            lineTo(x + half * 1.1f, top + tall * 0.25f)
            lineTo(x + half, base)
            close()
        }
        c.drawPath(path, paint(CREAM))
        c.drawPath(path, stroke(INK, 1.4f))
        val dot = if (low) 1.3f else 2.4f
        jewel(x - half * 1.1f, top + tall * 0.25f, dot)
        jewel(x, top, dot)
        jewel(x + half * 1.1f, top + tall * 0.25f, dot)
        if (!low) c.drawCircle(x, base - tall * 0.34f, 2.2f, paint(QUIET_PLAY_FACE))
    }

    private fun jewel(x: Float, y: Float, r: Float) {
        c.drawCircle(x, y, r + 0.8f, paint(INK))
        c.drawCircle(x, y, r, paint(CREAM))
    }

    private fun star(x: Float, y: Float, r: Float) {
        val k = r * 0.24f
        val path = Path().apply {
            moveTo(x, y - r)
            lineTo(x + k, y - k)
            lineTo(x + r, y)
            lineTo(x + k, y + k)
            lineTo(x, y + r)
            lineTo(x - k, y + k)
            lineTo(x - r, y)
            lineTo(x - k, y - k)
            close()
        }
        c.drawPath(path, gold())
    }

    private fun note(x: Float, y: Float, scale: Float, beamed: Boolean) {
        val fill = gold()
        val stem = gold(Paint.Style.STROKE, 1.6f * scale)
        val heads = if (beamed) floatArrayOf(-6f, 6f) else floatArrayOf(0f)
        for (dx in heads) {
            val hx = x + dx * scale
            c.drawOval(RectF(hx - 4f * scale, y - 3f * scale, hx + 3f * scale, y + 3f * scale), fill)
            c.drawLine(hx + 2.4f * scale, y, hx + 2.4f * scale, y - 15f * scale, stem)
        }
        if (beamed) {
            c.drawLine(x - 3.6f * scale, y - 14f * scale, x + 8.4f * scale, y - 14f * scale, gold(Paint.Style.STROKE, 3f * scale))
        } else {
            val flag = Path().apply {
                moveTo(x + 2.4f * scale, y - 15f * scale)
                quadTo(x + 10f * scale, y - 10f * scale, x + 7f * scale, y - 4f * scale)
            }
            c.drawPath(flag, stem)
        }
    }

    /** Kunci G sebagai Path (tidak bergantung pada font perangkat). */
    private fun clef(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x + 1f, y + 3f)
            cubicTo(x - 5f, y + 3f, x - 4f, y - 6f, x + 2f, y - 6f)
            cubicTo(x + 11f, y - 6f, x + 11f, y + 9f, x, y + 9f)
            cubicTo(x - 12f, y + 9f, x - 11f, y - 6f, x - 2f, y - 13f)
            cubicTo(x + 7f, y - 20f, x + 5f, y - 29f, x + 1f, y - 26f)
            cubicTo(x - 4f, y - 22f, x - 1f, y - 12f, x + 1f, y - 2f)
            lineTo(x + 4f, y + 14f)
            cubicTo(x + 6f, y + 22f, x - 4f, y + 23f, x - 4f, y + 17f)
        }
        c.drawPath(path, gold(Paint.Style.STROKE, 2.2f))
        c.drawCircle(x - 2f, y + 17f, 2.4f, gold())
    }

    private fun vinyl(x: Float, y: Float, r: Float) {
        c.drawCircle(x, y + 3f, r + 1.5f, paint(0x80000000.toInt()))
        c.drawCircle(x, y, r + 1.5f, gold())
        c.drawCircle(x, y, r, paint(0xFF0C0A0B.toInt()))
        for (i in 0..3) c.drawCircle(x, y, r * (0.88f - i * 0.12f), stroke(0xFF3B3437.toInt(), 0.6f))
        val shine = RectF(x - r * 0.8f, y - r * 0.8f, x + r * 0.8f, y + r * 0.8f)
        c.drawArc(shine, 200f, 45f, false, stroke(0xFF8D8185.toInt(), 1.6f))
        c.drawArc(shine, 20f, 45f, false, stroke(0xFF8D8185.toInt(), 1.6f))
        c.drawCircle(x, y, r * 0.38f, paint(QUIET_PLAY_FACE))
        c.drawCircle(x, y, r * 0.15f, gold())
        c.drawCircle(x, y, r * 0.06f, paint(INK))
    }

    private val goldShader = LinearGradient(
        0f, 0f, 1f, 0f,
        intArrayOf(
            0xFF6B4A20.toInt(), 0xFFFFF1C4.toInt(), 0xFFB8893F.toInt(), 0xFF5A3D19.toInt(),
            0xFFE8C87E.toInt(), 0xFFFFF6D6.toInt(), 0xFF9A7033.toInt(), 0xFFE4C27A.toInt()
        ),
        floatArrayOf(0f, 0.12f, 0.27f, 0.42f, 0.55f, 0.7f, 0.84f, 1f),
        Shader.TileMode.CLAMP
    ).apply {
        setLocalMatrix(Matrix().apply { setValues(floatArrayOf(w * 1.2f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)); postSkew(-0.45f, 0f) })
    }

    private fun gold(style: Paint.Style = Paint.Style.FILL, width: Float = 0f) = paint(0xFFE8C87E.toInt()).apply {
        shader = goldShader
        this.style = style
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = paint(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }
}
