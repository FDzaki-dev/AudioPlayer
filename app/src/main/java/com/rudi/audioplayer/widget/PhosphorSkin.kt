package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

private const val BRIGHT = 0xFFC9FFBE.toInt()
private const val MID = 0xFF5CBE6E.toInt()
private const val DEEP = 0xFF050E08.toInt()
private const val ROW = 62f
private const val ROWS_HALF = 53f
private const val PLAY_OFFSET = 86f

/**
 * Skin Phosphor CRT, sengaja tak simetris: bingkai berat di kiri-bawah, radar dari layar osiloskop kanan.
 * [stage] = area isi widget penuh (dp); null (ringkas/tinggi/bubble) = tanpa simbol.
 * Pendar ditiru dengan garis lebar beralfa (tanpa blur). Digambar sekali ke Bitmap.
 */
internal class PhosphorSkin(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val stage: RectF? = null
) {
    private val low = h < 90f
    private val py = stage?.let { it.centerY() - ROWS_HALF + PLAY_OFFSET } ?: (h * 0.7f)

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        screen()
        radar()
        stage?.let { furnish(it) }
        frame()
        stage?.let { header(it) }
        c.restore()
    }

    /** Cincin fosfor untuk tombol Play bubble. */
    fun ornament() {
        val mid = w / 2f
        c.drawCircle(mid, mid, mid - 2.4f, stroke(MID and 0x55FFFFFF, 4.4f))
        c.drawCircle(mid, mid, mid - 2.4f, stroke(BRIGHT, 1.6f))
    }

    private fun screen() {
        val base = paint(DEEP)
        base.shader = RadialGradient(
            if (low) w - 60f else w / 2f, py, max(w * 0.6f, 1f), 0xFF13522A.toInt(), DEEP, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, base)
        val scan = paint(0x4D000000)
        for (i in 0 until ceil(h / 3f).toInt()) {
            val y = i * 3f
            c.drawRect(0f, y, w, y + 1f, scan)
        }
    }

    private fun radar() {
        val x = if (low) w - 14f else w - 42f
        val y = if (low) h else py
        val line = stroke(MID, 0.7f)
        for (ring in 1..16) {
            val r = 22f + ring * 15f
            val box = RectF(x - r, y - r, x + r, y + r)
            val step = if (ring % 2 != 0) 12 else 30
            val sweep = if (ring % 2 != 0) 7f else 24f
            line.alpha = max(30, 170 - ring * 9)
            for (a in 0 until 360 step step) c.drawArc(box, a.toFloat(), sweep, false, line)
        }
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val cover = RectF(area.left, top, area.left + ROW, top + ROW)
        val well = RectF(area.left + ROW + 6f, top, area.right, top + ROW)
        for (box in listOf(cover, well)) {
            box.inset(-1.4f, -1.4f)
            glow(Path().apply { addRoundRect(box, 14.5f, 14.5f, Path.Direction.CW) }, 1.6f)
        }
        val cx = area.centerX()
        glow(Path().apply { addCircle(cx, py, 22f, Path.Direction.CW) }, 2.4f)

        val leftRoom = cx - 74f - area.left
        if (leftRoom >= 60f) cassette(area.left + 12f, py - 12f)
        if (leftRoom >= 100f) floppy(area.left + 72f, py - 12f)
        val scopeX = w - 42f
        if (scopeX - 30f >= cx + 62f) scope(scopeX, py - 1f, 30f)
        if (scopeX - 30f >= cx + 95f) joystick(cx + 75f, py)
        wave()
    }

    private fun header(area: RectF) {
        if (area.centerY() - ROWS_HALF < 20f) return
        for (i in 0..4) {
            val x = 24f + i * 6f
            c.drawRect(x, 21f - (4f + i * 3f), x + 4f, 21f, paint(BRIGHT))
        }
        antenna(w - 74f)
    }

    /** Bingkai tebal di kiri dan bawah, tipis di atas dan kanan. */
    private fun frame() {
        val left = if (low) 7f else 10f
        val top = if (low) 3f else 4f
        val bottom = if (low) 7f else 11f
        val corner = max(radius - 6f, 1f)
        val inner = RectF(left, top, w - top, h - bottom)
        val ring = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW)
            addRoundRect(inner, corner, corner, Path.Direction.CW)
        }
        val metal = paint(MID)
        metal.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                0xFF1C3E24.toInt(), 0xFFBEF0B4.toInt(), 0xFF468C54.toInt(), 0xFF122A1A.toInt(),
                0xFF78C880.toInt(), 0xFFD7FFCD.toInt(), 0xFF2E643A.toInt(), 0xFF82CD8A.toInt()
            ),
            floatArrayOf(0f, 0.14f, 0.3f, 0.45f, 0.6f, 0.74f, 0.88f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(ring, metal)
        c.drawRoundRect(inner, corner, corner, stroke(0xFF020804.toInt(), 1.8f))
        inner.inset(2.2f, 2.2f)
        c.drawRoundRect(inner, max(corner - 2f, 1f), max(corner - 2f, 1f), stroke(MID, 0.7f))
        if (!low) {
            for (i in 0..2) c.drawCircle(5f, h * 0.66f + i * 8f, 1.8f, paint(DEEP))
        }
    }

    private fun cassette(x: Float, y: Float) {
        val path = Path().apply {
            addRoundRect(RectF(x, y, x + 48f, y + 30f), 4f, 4f, Path.Direction.CW)
            addRoundRect(RectF(x + 7f, y + 7f, x + 41f, y + 20f), 6f, 6f, Path.Direction.CW)
            addCircle(x + 14f, y + 13.5f, 4f, Path.Direction.CW)
            addCircle(x + 34f, y + 13.5f, 4f, Path.Direction.CW)
            moveTo(x + 9f, y + 30f)
            lineTo(x + 13f, y + 23f)
            lineTo(x + 35f, y + 23f)
            lineTo(x + 39f, y + 30f)
        }
        glow(path, 1.4f)
    }

    private fun floppy(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + 22f, y)
            lineTo(x + 28f, y + 6f)
            lineTo(x + 28f, y + 29f)
            lineTo(x, y + 29f)
            close()
            addRect(x + 6f, y, x + 20f, y + 9f, Path.Direction.CW)
            addRect(x + 5f, y + 15f, x + 23f, y + 29f, Path.Direction.CW)
            moveTo(x + 8f, y + 20f)
            lineTo(x + 20f, y + 20f)
            moveTo(x + 8f, y + 24f)
            lineTo(x + 20f, y + 24f)
        }
        glow(path, 1.4f)
        c.drawRect(x + 15f, y + 2f, x + 18f, y + 7f, paint(BRIGHT))
    }

    private fun joystick(x: Float, y: Float) {
        glow(Path().apply { addRoundRect(RectF(x, y + 16f, x + 18f, y + 24f), 2f, 2f, Path.Direction.CW) }, 1.3f)
        c.drawLine(x + 9f, y + 16f, x + 6f, y + 10f, stroke(BRIGHT, 1.8f))
        c.drawCircle(x + 6f, y + 9f, 4f, paint(BRIGHT))
    }

    private fun scope(x: Float, y: Float, r: Float) {
        c.drawCircle(x, y, r, paint(DEEP))
        glow(Path().apply { addCircle(x, y, r, Path.Direction.CW) }, 1.6f)
        val figure = Path()
        val span = r * 0.73f
        for (i in 0..315) {
            val t = i / 315f * 2f * PI.toFloat()
            val fx = x + span * sin(5f * t + 0.7f)
            val fy = y + span * sin(4f * t)
            if (i == 0) figure.moveTo(fx, fy) else figure.lineTo(fx, fy)
        }
        c.drawPath(figure, stroke(BRIGHT, 0.7f))
    }

    /** Gelombang meledak di kiri lalu mereda ke kanan. */
    private fun wave() {
        val path = Path()
        for (i in 0..floor(w - 100f).toInt()) {
            val x = 20f + i
            val swing = if (x > 78f) 6.5f * exp(-((x - 104f) / 34f) * ((x - 104f) / 34f)) else 0f
            val y = h - 18f + swing * sin(x * 0.55f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        glow(path, 1f)
    }

    private fun antenna(x: Float) {
        val path = Path().apply {
            moveTo(x, 23f)
            lineTo(x, 14f)
            moveTo(x - 6f, 23f)
            lineTo(x, 17f)
            lineTo(x + 6f, 23f)
            for (r in floatArrayOf(6f, 10f)) {
                val box = RectF(x - r, 13.5f - r, x + r, 13.5f + r)
                arcTo(box, -35f, 70f, true)
                arcTo(box, 145f, 70f, true)
            }
        }
        glow(path, 1.4f)
        c.drawCircle(x, 13.5f, 2.5f, paint(BRIGHT))
    }

    private fun glow(path: Path, width: Float) {
        c.drawPath(path, stroke(0x265CBE6E, width + 5f))
        c.drawPath(path, stroke(0x595CBE6E, width + 2.2f))
        c.drawPath(path, stroke(BRIGHT, width))
    }

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = paint(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }
}
