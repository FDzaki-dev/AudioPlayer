package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min

/**
 * Skin Tactile "teras timbul": lapisan bertingkat tak simetris dari pojok kanan bawah dengan satu manik biru.
 * Pada ukuran pendek/kapsul teras menipis ke tepi bawah. Digambar sekali ke Bitmap.
 */
internal class TactileSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {
    private val low = radius > h * 0.4f || h < 90f
    private val band = min(w * 0.44f, h * 1.6f)

    fun card() {
        val body = RectF(0f, 0f, w, h)
        c.save()
        c.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        val backdrop = fill(0xFF111A2E.toInt()).apply {
            val tones = intArrayOf(0xFF18233F.toInt(), 0xFF111A2E.toInt(), 0xFF080D1A.toInt())
            shader = LinearGradient(0f, 0f, w, h, tones, null, Shader.TileMode.CLAMP)
        }
        c.drawRect(body, backdrop)
        terrace(0, 0xFF1B2A4D.toInt(), 0xF24A66A8.toInt())
        terrace(1, 0xFF223460.toInt(), 0xF25C7CC4.toInt())
        terrace(2, 0xFF2B4178.toInt(), 0xF27FA6FF.toInt())
        terrace(3, 0xFF35509A.toInt(), 0xF2A9C3FF.toInt())
        if (!low) pebble(w - band * 0.2f, h * 0.76f, min(h * 0.085f, 13f))
        val r = max(radius - 0.8f, 1f)
        c.drawRoundRect(RectF(0.8f, 0.8f, w - 0.8f, h - 0.8f), r, r, stroke(0x8C7FA6FF.toInt(), 1.2f))
        c.restore()
    }

    /** Lekuk taktil tak simetris untuk tombol Play bubble. */
    fun ornament() {
        val ring = RectF(2f, 2f, w - 2f, h - 2f)
        c.drawArc(ring, 190f, 130f, false, stroke(0xD9FFFFFF.toInt(), 2f))
        c.drawArc(ring, 20f, 90f, false, stroke(0x8C08101F.toInt(), 2.6f))
    }

    private fun terrace(level: Int, face: Int, edge: Int) {
        val u = 1f - level * 0.2f
        val from = w - band * u
        fun fit(y: Float) = if (low) h - (h - y) * 0.28f else y
        val line = Path().apply {
            moveTo(from, fit(h + 1f))
            cubicTo(
                from + band * u * 0.45f, fit(h * (0.55f + level * 0.1f)),
                w - band * u * 0.45f, fit(h * (0.82f + level * 0.04f) - h * 0.3f * u),
                w + 1f, fit(h * (0.12f + level * 0.19f))
            )
        }
        val area = Path(line).apply {
            lineTo(w + 2f, h + 2f)
            close()
        }
        c.save()
        c.translate(-1.5f, -3f)
        c.drawPath(area, fill(0x73000000))
        c.restore()
        c.drawPath(area, fill(face))
        c.drawPath(line, stroke(edge, 1f))
    }

    private fun pebble(x: Float, y: Float, r: Float) {
        c.drawCircle(x + 2f, y + 3f, r, fill(0x80000000.toInt()))
        c.drawCircle(x, y, r, fill(0xFF4F74D9.toInt()))
        c.drawCircle(x - r * 0.12f, y - r * 0.15f, r * 0.78f, fill(0xFF7FA6FF.toInt()))
        c.drawCircle(x - r * 0.35f, y - r * 0.42f, r * 0.24f, fill(0xE6FFFFFF.toInt()))
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }
}
