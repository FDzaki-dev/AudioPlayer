package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val ACCENT = 0xFF7FA6FF.toInt()
private const val PALE = 0xFFCFE0FF.toInt()
private const val DIAL_INK = 0xFF2A1E10.toInt()
private const val NEEDLE_RED = 0xFFB8432E.toInt()
private const val TUNER_GLASS = 0xFF062A26.toInt()
private const val TUNER_EDGE = 0xFF3FD9B4.toInt()
private const val TUNER_INK = 0xFF9FF5DC.toInt()
private const val TUNER_NEEDLE = 0xFFFF7A45.toInt()
private const val LED_GREEN = 0xFF57E38A.toInt()
private const val LED_YELLOW = 0xFFFFD24A.toInt()
private const val LED_RED = 0xFFFF5A5F.toInt()

/** Ukuran acuan pratinjau yang disetujui: widget 316x150 (area isi 10..306, baris atas y=22), bubble 232x62. */
private const val DESIGN_LEFT = 10f
private const val DESIGN_RIGHT = 306f
private const val DESIGN_CENTER = 158f
/** Batas atas hiasan bawah dan batas bawahnya pada ukuran acuan. */
private const val ROWS_TOP_DESIGN = 86f
private const val CORNER_BOTTOM = 150f
private const val DESIGN_TOP = 22f
private const val DESIGN_BUBBLE_W = 232f
private const val DESIGN_BUBBLE_H = 62f
private const val ROWS_HALF = 53f
private const val FULL_STAGE_MIN = 270f
private const val BADGE_MAX = 56f
private val TUNER_MARKS = listOf("88", "96", "104", "FM")

/**
 * Skin Tactile "Amplifier Hi-Fi": panel aluminium, meter VU, tuner FM, LED stereo L/R, kisi ventilasi, kenop dan sakelar.
 * Koordinat mengikuti ukuran acuan lalu ditambatkan ke tepi kiri/kanan. Digambar sekali ke Bitmap; semua hiasan diam.
 */
internal class TactileSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {

    fun card(stage: RectF? = null, bubble: Boolean = false) {
        val body = RectF(0f, 0f, w, h)
        c.save()
        c.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        aluminium(body)
        if (stage != null) furnish(stage) else if (bubble && w > BADGE_MAX) furnishBubble()
        c.restore()
        val rim = linear(
            0f, 0f, w, h,
            0xFFF4F5F7.toInt(), 0xFF8B8E96.toInt(), 0xFFE9EAEE.toInt(), 0xFF55565E.toInt(), 0xFFC9CBD1.toInt()
        )
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 1.4f
        c.drawRoundRect(RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f), radius, radius, rim)
        if (w <= BADGE_MAX) c.drawCircle(w / 2f, h / 2f, min(w, h) / 2f - 1f, stroke(ACCENT, 2f))
    }

    /** Lekuk taktil tak simetris untuk tombol Play bubble. */
    fun ornament() {
        val ring = RectF(2f, 2f, w - 2f, h - 2f)
        c.drawArc(ring, 190f, 130f, false, stroke(0xD9FFFFFF.toInt(), 2f))
        c.drawArc(ring, 20f, 90f, false, stroke(0x8C08101F.toInt(), 2.6f))
    }

    /** Muka tombol; glif digambar terpisah. */
    fun key(x: Float, y: Float, r: Float, main: Boolean) {
        c.drawCircle(x, y + 1.5f, r, fill(0x80000000.toInt()))
        val face = if (main) linear(x, y - r, x, y + r, 0xFFA9C3FF.toInt(), ACCENT, 0xFF4A6FCC.toInt())
        else linear(x, y - r, x, y + r, 0xFF2E3D63.toInt(), 0xFF141E36.toInt())
        c.drawCircle(x, y, r, face)
        c.drawCircle(x, y, r - 0.6f, stroke(rgba(200, 218, 255, 0.45f), 1f))
    }

    private fun aluminium(body: RectF) {
        c.drawRect(body, linear(0f, 0f, w, h, 0xFF2A3859.toInt(), 0xFF1A2542.toInt(), 0xFF0E1528.toInt()))
        var y = 1
        while (y < h) {
            val grain = rgba(200, 218, 255, 0.018f + ((y * 37) % 11) * 0.004f)
            c.drawRect(0f, y.toFloat(), w, y + 0.7f, fill(grain))
            y += 2
        }
        val clear = rgba(255, 255, 255, 0f)
        c.drawRect(body, linear(0f, 0f, w, 0f, clear, rgba(190, 210, 255, 0.10f), clear))
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val dy = top - DESIGN_TOP
        val full = area.width() >= FULL_STAGE_MIN
        shifted(area.centerX() - DESIGN_CENTER, dy) { bay(RectF(84f, 88f, 232f, 130f), 21f) }
        val title = RectF(area.left + 68f, top, area.right, top + 62f)
        c.drawRoundRect(title, 14f, 14f, fill(rgba(14, 22, 40, 0.93f)))
        c.drawRoundRect(title, 14f, 14f, stroke(rgba(255, 255, 255, 0.3f), 1f))
        shifted(area.left - DESIGN_LEFT, dy) {
            stereo(24f, 6f, 20)
            if (full) {
                fitted(dy, DESIGN_LEFT, CORNER_BOTTOM) {
                    toggle(30f, -1f)
                    toggle(58f, 1f)
                }
            }
        }
        shifted(area.right - DESIGN_RIGHT, dy) {
            vuMeter()
            if (full) {
                fitted(dy, DESIGN_RIGHT, CORNER_BOTTOM) {
                    knob(272f, 117f)
                    widgetTuner()
                }
                vent(263f, 4f, 36f, 16f)
            }
        }
    }

    private fun furnishBubble() {
        val dy = (h - DESIGN_BUBBLE_H) / 2f
        shifted(0f, dy) {
            bay(RectF(52f, 13f, 182f, 49f), 18f)
            bubbleTuner()
            stereo(64f, 50f, 23)
        }
        shifted(w - DESIGN_BUBBLE_W, dy) { vent(186f, 4.5f, 27f, 11f) }
    }

    /** Gambar hiasan bawah dengan skala yang menjaganya di dalam kartu; porosnya ([pivotX], tepi atas baris tombol). */
    private inline fun fitted(dy: Float, pivotX: Float, bottom: Float, draw: () -> Unit) {
        val fit = CrtFrameGeometry.cornerFit(h - dy - ROWS_TOP_DESIGN, bottom - ROWS_TOP_DESIGN)
        c.save()
        c.scale(fit, fit, pivotX, ROWS_TOP_DESIGN)
        draw()
        c.restore()
    }

    private inline fun shifted(dx: Float, dy: Float, draw: () -> Unit) {
        c.save()
        c.translate(dx, dy)
        draw()
        c.restore()
    }

    private fun bay(box: RectF, corner: Float) {
        c.drawRoundRect(box, corner, corner, fill(rgba(4, 8, 18, 0.55f)))
        c.drawRoundRect(box, corner, corner, stroke(rgba(190, 210, 255, 0.22f), 0.8f))
    }

    private fun stereo(x: Float, y: Float, count: Int) {
        listOf("L" to count * 0.82f, "R" to count * 0.68f).forEachIndexed { row, (label, lit) ->
            c.drawText(label, x, y + row * 5f + 4f, text(PALE, 5f))
            for (i in 0 until count) {
                val color = if (i < count * 0.6f) LED_GREEN else if (i < count * 0.8f) LED_YELLOW else LED_RED
                val paint = fill(color)
                if (i >= lit) paint.alpha = 56
                val left = x + 7f + i * 5f
                c.drawRect(left, y + row * 5f, left + 3.4f, y + row * 5f + 3.6f, paint)
            }
        }
    }

    private fun widgetTuner() {
        val glass = RectF(170f, 4f, 257f, 20f)
        c.drawRoundRect(glass, 4f, 4f, fill(TUNER_GLASS))
        c.drawRoundRect(glass, 4f, 4f, stroke(TUNER_EDGE, 0.9f))
        for (i in 0..15) {
            val x = 176f + i * 5f
            c.drawRect(x, 14f, x + 0.7f, 14f + if (i % 5 == 0) 4f else 2.5f, fill(rgba(159, 245, 220, 0.8f)))
        }
        val label = text(TUNER_INK, 5.5f).apply { textAlign = Paint.Align.CENTER }
        TUNER_MARKS.forEachIndexed { i, mark -> c.drawText(mark, 180f + i * 67f / 3f, 11.2f, label) }
        c.drawRect(225.6f, 6f, 227.2f, 19f, fill(TUNER_NEEDLE))
    }

    private fun bubbleTuner() {
        val glass = RectF(58f, 1.5f, 140f, 10f)
        c.drawRoundRect(glass, 2.5f, 2.5f, fill(TUNER_GLASS))
        c.drawRoundRect(glass, 2.5f, 2.5f, stroke(TUNER_EDGE, 0.8f))
        TUNER_MARKS.forEachIndexed { i, mark -> c.drawText(mark, 63f + i * 21f, 7.6f, text(TUNER_INK, 5f)) }
        c.drawRect(116.6f, 2.5f, 118.1f, 9f, fill(TUNER_NEEDLE))
    }

    /** Pelat frais dengan tiga kisi mendatar bertingkat dan satu sekrup. */
    private fun vent(x: Float, y: Float, width: Float, height: Float) {
        val plate = RectF(x, y, x + width, y + height)
        val metal = linear(x, y, x + width, y + height, 0xFF55658F.toInt(), 0xFF2C3A5E.toInt(), 0xFF1B2645.toInt())
        c.drawRoundRect(plate, 4f, 4f, metal)
        c.drawRoundRect(plate, 4f, 4f, stroke(rgba(207, 224, 255, 0.55f), 0.8f))
        val step = (height - 4f) / 3f
        floatArrayOf(1f, 0.74f, 0.5f).forEachIndexed { i, share ->
            val top = y + 2.3f + i * step
            val length = (width - 10f) * share
            val left = x + width - 5f - length
            val slot = RectF(left, top, left + length, top + step * 0.55f)
            c.drawRoundRect(slot, step * 0.27f, step * 0.27f, fill(0xFF04070F.toInt()))
            val lip = fill(rgba(232, 240, 255, 0.55f))
            c.drawRect(left + 1f, top + step * 0.55f, left + length - 1f, top + step * 0.55f + 0.6f, lip)
        }
        c.drawCircle(x + 4f, y + height - 4f, 1.4f, fill(0xFFB9C5E6.toInt()))
    }

    private fun vuMeter() {
        val face = RectF(244f, 30f, 300f, 68f)
        val glow = fill(Color.WHITE)
        glow.shader = RadialGradient(
            272f, 70f, 4f, 272f, 60f, 44f,
            longArrayOf(Color.pack(0xFFFFF3D2.toInt()), Color.pack(0xFFC9A66A.toInt())), null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(face, 6f, 6f, glow)
        c.drawRoundRect(face, 6f, 6f, stroke(0xFF8E9CC2.toInt(), 1.6f))
        for (i in 0..10) {
            val a = Math.PI * (1.25 + i * 0.05)
            val outer = if (i % 5 == 0) 32f else 30f
            c.drawLine(
                272f + cos(a).toFloat() * 27f, 70f + sin(a).toFloat() * 27f,
                272f + cos(a).toFloat() * outer, 70f + sin(a).toFloat() * outer, stroke(DIAL_INK, 0.8f)
            )
        }
        c.drawArc(RectF(244f, 42f, 300f, 98f), 297f, 18f, false, stroke(NEEDLE_RED, 2.2f))
        c.drawLine(272f, 68f, 284f, 43f, stroke(NEEDLE_RED, 1.3f))
        c.drawCircle(272f, 67f, 3f, fill(DIAL_INK))
        c.drawText("VU", 252f, 63f, text(DIAL_INK, 7f))
    }

    private fun toggle(x: Float, direction: Float) {
        val y = 116f
        c.drawCircle(x, y, 9f, linear(x - 9f, y - 9f, x + 9f, y + 9f, 0xFFDCE6FF.toInt(), 0xFF4F5D85.toInt()))
        c.drawCircle(x, y, 5f, fill(0xFF131C34.toInt()))
        val lever = linear(x - 3f, 0f, x + 3f, 0f, 0xFFF4F7FF.toInt(), 0xFF8794B8.toInt()).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(x, y, x, y + direction * 14f, lever)
        c.drawCircle(x, y - 13f, 2.2f, fill(if (direction < 0f) 0xFF38456B.toInt() else ACCENT))
    }

    private fun knob(x: Float, y: Float) {
        for (i in 0..16) {
            val a = Math.PI * (0.78 + i * 1.44 / 16)
            val px = x + cos(a).toFloat() * 30f
            val py = y + sin(a).toFloat() * 30f
            val lit = i <= 11
            if (lit) c.drawCircle(px, py, 3.6f, fill(rgba(127, 166, 255, 0.28f)))
            c.drawCircle(px, py, 1.6f, fill(if (lit) PALE else 0xFF38456B.toInt()))
        }
        c.drawCircle(x, y + 4f, 25f, fill(rgba(0, 0, 0, 0.55f)))
        val skirt = RectF(x - 25f, y - 25f, x + 25f, y + 25f)
        for (i in 0 until 60) {
            c.drawArc(skirt, i * 6f, 6f, true, fill(if (i % 2 == 1) 0xFF8593B8.toInt() else 0xFF3C486C.toInt()))
        }
        val cap = linear(
            x - 20f, y - 20f, x + 20f, y + 20f,
            0xFFF2F6FF.toInt(), 0xFF8E9CC2.toInt(), 0xFFD8E1F8.toInt(), 0xFF56648C.toInt(), 0xFFB9C5E6.toInt()
        )
        c.drawCircle(x, y, 21f, cap)
        c.drawCircle(x, y, 15f, stroke(rgba(30, 40, 70, 0.35f), 0.8f))
        c.drawCircle(x, y, 9f, stroke(rgba(30, 40, 70, 0.3f), 0.8f))
        c.drawLine(x + 7f, y - 9f, x + 12f, y - 16f, stroke(0xFF2F5FD0.toInt(), 3f))
    }

    private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color.argb((a * 255f).toInt(), r, g, b)

    private fun text(color: Int, size: Float) = fill(color).apply {
        textSize = size
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg colors: Int) =
        fill(Color.WHITE).apply { shader = LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP) }
}
