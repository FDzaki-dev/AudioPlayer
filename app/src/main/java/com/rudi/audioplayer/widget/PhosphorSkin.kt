package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val BRIGHT = 0xFFC9FFBE.toInt()
private const val MID = 0xFF5CBE6E.toInt()
private const val DEEP = 0xFF050E08.toInt()
private const val FACE = 0xFF06180E.toInt()
private const val CORE = 0xFFF5FFF0.toInt()
private const val AMBER = 0xFFFFBE46.toInt()

/** Ukuran acuan pratinjau B "Pusat Radar": widget 316x150 (isi 10..306, atas y=22), bubble 232x62. */
private const val DESIGN_LEFT = 10f
private const val DESIGN_RIGHT = 306f
/** Batas atas hiasan bawah dan batas bawahnya pada ukuran acuan. */
private const val ROWS_TOP_DESIGN = 86f
private const val CORNER_BOTTOM = 146f
private const val DESIGN_TOP = 22f
private const val DESIGN_BUBBLE_W = 232f
private const val DESIGN_BUBBLE_H = 62f
private const val ROWS_HALF = 53f
private const val PLAY_OFFSET = 86f
private const val FULL_STAGE_MIN = 270f
private const val TOP_ROOM_MIN = 20f
private const val BADGE_MAX = 56f
private const val SWEEP_STEPS = 40
private const val BEAM_CHUNKS = 16

/** Pusat radar pada ukuran acuan; bank jarak sepusat dengannya. */
private const val DESIGN_PLAY_X = 158f
private const val DESIGN_PLAY_Y = 108f
private const val DIAL_X = 278f
private const val DIAL_Y = 116f
private const val DIAL_BEARING = 42f

private val WIDGET_RINGS = floatArrayOf(25f, 44f, 66f, 88f, 128f, 162f)
private val BUBBLE_RINGS = floatArrayOf(24f, 40f, 58f, 80f, 106f, 134f)

/**
 * Skin Phosphor CRT "Pusat Radar": tombol Play jadi pusat cincin dan sapuan radar yang meliputi seluruh bidang,
 * pelat judul melengkung mengikuti cincin, dan celah kosong diisi instrumen asimetris (bank jarak, piringan arah). Digambar sekali; diam.
 */
internal class PhosphorSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {

    fun card(stage: RectF? = null, bubble: Boolean = false) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        screen()
        when {
            stage != null -> furnish(stage)
            w <= BADGE_MAX -> rings(w / 2f, h / 2f, floatArrayOf(9f, 16f, 23f), -30f, 80f, w)
            bubble -> furnishBubble()
            else -> rings(w / 2f, h * 0.7f, WIDGET_RINGS, -24f, 70f, 200f)
        }
        c.restore()
        c.drawRoundRect(RectF(0.8f, 0.8f, w - 0.8f, h - 0.8f), radius, radius, stroke(alpha(MID, 0.9f), 1.6f))
    }

    /** Cincin radar kecil untuk tombol Play (jalur ornamen). */
    fun ornament() {
        val mid = w / 2f
        c.drawCircle(mid, mid, mid - 2.4f, stroke(alpha(MID, 0.35f), 4.4f))
        c.drawCircle(mid, mid, mid - 2.4f, stroke(BRIGHT, 1.6f))
    }

    /** Muka tombol; glif digambar terpisah. Play = cakram terang berpendar, sisi = cakram gelap bergaris. */
    fun key(x: Float, y: Float, r: Float, main: Boolean) {
        if (main) {
            c.drawCircle(x, y, r, fill(alpha(BRIGHT, 0.14f)))
            c.drawCircle(x, y, r * 0.91f, fill(alpha(BRIGHT, 0.3f)))
            c.drawCircle(x, y, r * 0.8f, fill(BRIGHT))
        } else {
            c.drawCircle(x, y, r - 0.8f, fill(FACE))
            c.drawCircle(x, y, r - 0.8f, stroke(BRIGHT, 1.3f))
        }
    }

    private fun screen() {
        val base = fill(Color.WHITE).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h, intArrayOf(0xFF10341E.toInt(), 0xFF081C10.toInt(), DEEP),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w, h, base)
        val scan = fill(0x46000000)
        var y = 0f
        while (y < h) {
            c.drawRect(0f, y, w, y + 1f, scan)
            y += 3f
        }
        val grid = stroke(alpha(MID, 0.16f), 0.5f)
        var x = 0f
        while (x < w) {
            c.drawLine(x, 0f, x, h, grid)
            x += 20f
        }
        y = 5f
        while (y < h) {
            c.drawLine(0f, y, w, y, grid)
            y += 20f
        }
    }

    private fun rings(cx: Float, cy: Float, radii: FloatArray, from: Float, span: Float, reach: Float) {
        val box = RectF(cx - reach, cy - reach, cx + reach, cy + reach)
        val step = span / SWEEP_STEPS
        for (i in 0 until SWEEP_STEPS) {
            val fade = 0.42f * (1f - i / SWEEP_STEPS.toFloat()).pow(1.6f)
            c.drawArc(box, from - (i + 1) * step, step, true, fill(alpha(MID, fade)))
        }
        radii.forEachIndexed { i, r ->
            c.drawCircle(cx, cy, r, stroke(alpha(MID, (0.75f - i * 0.11f).coerceAtLeast(0.15f)), 0.8f))
        }
        azimuth(cx, cy, radii[2])
        sweepLine(cx, cy, cx + reach * cos(rad(from)), cy + reach * sin(rad(from)))
    }

    private fun azimuth(cx: Float, cy: Float, r: Float) {
        val tick = stroke(alpha(MID, 0.5f), 0.6f)
        for (deg in 0 until 360 step 6) {
            val length = if (deg % 30 == 0) 3.5f else 1.8f
            val dx = cos(rad(deg.toFloat()))
            val dy = sin(rad(deg.toFloat()))
            c.drawLine(cx + r * dx, cy + r * dy, cx + (r + length) * dx, cy + (r + length) * dy, tick)
        }
    }

    /** Garis sapuan: makin jauh dari pusat makin terang. */
    private fun sweepLine(x0: Float, y0: Float, x1: Float, y1: Float) {
        for (i in 0 until BEAM_CHUNKS) {
            val a = i / BEAM_CHUNKS.toFloat()
            val b = (i + 1) / BEAM_CHUNKS.toFloat()
            val path = Path().apply {
                moveTo(x0 + (x1 - x0) * a, y0 + (y1 - y0) * a)
                lineTo(x0 + (x1 - x0) * b, y0 + (y1 - y0) * b)
            }
            beam(path, 1f, 0.2f + 0.8f * i / (BEAM_CHUNKS - 1))
        }
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val dy = top - DESIGN_TOP
        val cx = area.centerX()
        val py = top + PLAY_OFFSET
        rings(cx, py, WIDGET_RINGS, -24f, 70f, 200f)
        titlePlate(area, top, cx, py)
        bracket(area.left + 31f, top + 31f, 33f, 9f)
        val full = area.width() >= FULL_STAGE_MIN
        shifted(area.left - DESIGN_LEFT, dy) {
            if (full) fitted(dy, DESIGN_LEFT, CORNER_BOTTOM) { rangeBank() }
            if (top >= TOP_ROOM_MIN) scale()
        }
        shifted(area.right - DESIGN_RIGHT, dy) {
            if (full) {
                target()
                fitted(dy, DESIGN_RIGHT, CORNER_BOTTOM) {
                    bearingDial()
                    readout()
                }
            }
            if (top >= TOP_ROOM_MIN) trackStatus()
        }
    }

    /** Tepi bawah pelat naik melengkung mengitari tombol Play, sejajar cincin radar. */
    private fun titlePlate(area: RectF, top: Float, cx: Float, py: Float) {
        val left = area.left + 68f
        val bottom = top + 62f
        val plate = Path().apply {
            moveTo(left, top)
            lineTo(area.right, top)
            lineTo(area.right, bottom)
            lineTo(cx + 24f, bottom)
            arcTo(RectF(cx - 34f, py - 34f, cx + 34f, py + 34f), -45f, -90f, false)
            lineTo(left, bottom)
            close()
        }
        c.drawPath(plate, fill(alpha(0xFF020C06.toInt(), 0.9f)))
        beam(plate, 1f, 0.8f)
    }

    private fun furnishBubble() {
        rings(w / 2f, h / 2f, BUBBLE_RINGS, -22f, 60f, 150f)
        val dy = (h - DESIGN_BUBBLE_H) / 2f
        shifted(0f, dy) { bracket(30f, 31f, 22f, 6f) }
        shifted(w - DESIGN_BUBBLE_W, dy) { bubbleMeter() }
    }

    private fun bracket(x: Float, y: Float, r: Float, length: Float) {
        val line = stroke(BRIGHT, 0.9f)
        for (sx in floatArrayOf(-1f, 1f)) {
            for (sy in floatArrayOf(-1f, 1f)) {
                c.drawLine(x + sx * r, y + sy * (r - length), x + sx * r, y + sy * r, line)
                c.drawLine(x + sx * r, y + sy * r, x + sx * (r - length), y + sy * r, line)
            }
        }
    }

    /** Kiri: tiga lintasan sepusat radar (segmen level, skala halus, pita jarak) dan angka jangkauan. */
    private fun rangeBank() {
        val x = DESIGN_PLAY_X
        val y = DESIGN_PLAY_Y
        for (i in 0 until 10) {
            arc(x, y, 98f, 165f + i * 2.65f, 1.9f, 7f, if (i < 7) BRIGHT else alpha(MID, 0.3f))
        }
        arc(x, y, 108f, 165f, 26f, 0.6f, alpha(BRIGHT, 0.9f))
        val tick = stroke(alpha(BRIGHT, 0.9f), 0.5f)
        for (i in 0..26) {
            val length = when {
                i % 13 == 0 -> 4f
                i % 5 == 0 -> 2.6f
                else -> 1.4f
            }
            radial(x, y, 108f, 108f + length, 165f + i, tick)
        }
        arc(x, y, 117f, 172f, 19f, 2.2f, BRIGHT)
        arc(x, y, 117f, 165f, 5.5f, 2.2f, AMBER)
        c.drawText("RNG", 14f, 100f, mono(MID, 5.5f))
        c.drawText("30", 14f, 113f, mono(BRIGHT, 12f))
        c.drawText("NM", 14f, 121f, mono(MID, 5.5f))
        c.drawLine(14f, 126f, 30f, 126f, stroke(alpha(MID, 0.8f), 0.6f))
    }

    /** Kanan: piringan arah 72 takik dengan jarum pada bearing sasaran. */
    private fun bearingDial() {
        val x = DIAL_X
        val y = DIAL_Y
        c.drawCircle(x, y, 27f, fill(0xFF030E08.toInt()))
        c.drawCircle(x, y, 26.5f, stroke(alpha(MID, 0.9f), 0.6f))
        for (i in 0 until 72) {
            val major = i % 6 == 0
            val length = when {
                i % 18 == 0 -> 4f
                major -> 2.8f
                else -> 1.4f
            }
            val color = if (major) BRIGHT else alpha(MID, 0.55f)
            radial(x, y, 25.5f, 25.5f - length, i * 5f - 90f, stroke(color, 0.5f))
        }
        arc(x, y, 18.5f, -90f, 132f, 2.6f, BRIGHT)
        arc(x, y, 18.5f, 46f, 214f, 0.6f, alpha(MID, 0.8f))
        arc(x, y, 13f, 110f, 95f, 0.6f, alpha(MID, 0.8f))
        val angle = DIAL_BEARING - 90f
        val needle = Path().apply {
            moveTo(x + 22f * cos(rad(angle)), y + 22f * sin(rad(angle)))
            lineTo(x + 2.2f * cos(rad(angle + 90f)), y + 2.2f * sin(rad(angle + 90f)))
            lineTo(x + 7f * cos(rad(angle + 180f)), y + 7f * sin(rad(angle + 180f)))
            lineTo(x + 2.2f * cos(rad(angle - 90f)), y + 2.2f * sin(rad(angle - 90f)))
            close()
        }
        c.drawPath(needle, fill(BRIGHT))
        c.drawCircle(x, y, 2.4f, fill(0xFF030E08.toInt()))
        c.drawCircle(x, y, 2.4f, stroke(AMBER, 1f))
    }

    /** Kolom data rata kanan di samping piringan. */
    private fun readout() {
        val label = mono(MID, 5.5f).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("BRG", 245f, 99f, label)
        c.drawText("042\u00B0", 245f, 109f, mono(BRIGHT, 8.5f).apply { textAlign = Paint.Align.RIGHT })
        c.drawLine(231f, 113.5f, 245f, 113.5f, stroke(alpha(MID, 0.8f), 0.6f))
        c.drawText("SIG", 245f, 123f, label)
        for (i in 0..4) {
            val x = 230f + i * 3.2f
            c.drawRect(x, 126f, x + 2.2f, 134f, fill(if (i < 4) BRIGHT else alpha(MID, 0.3f)))
        }
    }

    /** Penanda sasaran di pelat judul, dengan garis tunjuk ke labelnya. */
    private fun target() {
        c.drawPath(diamond(264f, 44f, 4.5f), fill(BRIGHT))
        c.drawPath(diamond(264f, 44f, 2.6f), fill(0xFF020C06.toInt()))
        c.drawCircle(264f, 44f, 1f, fill(AMBER))
        val leader = stroke(alpha(BRIGHT, 0.9f), 0.6f)
        c.drawLine(268f, 48f, 275f, 55f, leader)
        c.drawLine(275f, 55f, 298f, 55f, leader)
        c.drawText("T-042", 298f, 52.5f, mono(BRIGHT, 5.8f).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("1.8 NM", 298f, 63f, mono(MID, 5f).apply { textAlign = Paint.Align.RIGHT })
    }

    /** Kiri atas: penggaris linear dengan satu penunjuk. */
    private fun scale() {
        c.drawLine(24f, 15f, 114f, 15f, stroke(alpha(BRIGHT, 0.9f), 0.6f))
        for (i in 0..30) {
            val length = when {
                i % 10 == 0 -> 6f
                i % 5 == 0 -> 4f
                else -> 2f
            }
            val x = 24f + i * 3f
            c.drawLine(x, 15f, x, 15f - length, stroke(alpha(BRIGHT, if (i % 5 == 0) 1f else 0.6f), 0.5f))
        }
        val caret = Path().apply {
            moveTo(66f, 8f)
            lineTo(63.6f, 4.4f)
            lineTo(68.4f, 4.4f)
            close()
        }
        c.drawPath(caret, fill(AMBER))
    }

    private fun trackStatus() {
        c.drawLine(206f, 15f, 292f, 15f, stroke(alpha(BRIGHT, 0.9f), 0.6f))
        c.drawText("TRK 01", 206f, 12f, mono(MID, 5.8f))
        for (i in 0..2) {
            val x = 266f + i * 9.2f
            c.drawRect(x, 8f, x + 7.4f, 12f, fill(if (i < 2) BRIGHT else alpha(MID, 0.3f)))
        }
    }

    private fun bubbleMeter() {
        for (i in 0 until 7) {
            arc(117f, 31f, 71f, -15f + i * 4.4f, 3.2f, 5f, if (i > 1) BRIGHT else alpha(MID, 0.35f))
        }
        arc(117f, 31f, 76.5f, -17f, 34f, 0.6f, alpha(BRIGHT, 0.8f))
    }

    /** Busur berujung rata. */
    private fun arc(x: Float, y: Float, r: Float, start: Float, sweep: Float, width: Float, color: Int) {
        val paint = stroke(color, width).apply { strokeCap = Paint.Cap.BUTT }
        c.drawArc(RectF(x - r, y - r, x + r, y + r), start, sweep, false, paint)
    }

    private fun radial(x: Float, y: Float, from: Float, to: Float, deg: Float, paint: Paint) {
        val dx = cos(rad(deg))
        val dy = sin(rad(deg))
        c.drawLine(x + from * dx, y + from * dy, x + to * dx, y + to * dy, paint)
    }

    private fun diamond(x: Float, y: Float, r: Float) = Path().apply {
        moveTo(x, y - r)
        lineTo(x + r, y)
        lineTo(x, y + r)
        lineTo(x - r, y)
        close()
    }

    private fun mono(color: Int, size: Float) = fill(color).apply {
        textSize = size
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    /** Garis fosfor: dua lapis pendar (tanpa blur), badan terang, inti putih. */
    private fun beam(path: Path, width: Float, strength: Float) {
        c.drawPath(path, stroke(alpha(MID, 0.10f * strength), width + 5f))
        c.drawPath(path, stroke(alpha(MID, 0.26f * strength), width + 2.2f))
        c.drawPath(path, stroke(alpha(BRIGHT, strength), width))
        c.drawPath(path, stroke(alpha(CORE, 0.9f * strength), width * 0.35f))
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

    private fun rad(deg: Float) = Math.toRadians(deg.toDouble()).toFloat()

    private fun alpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255f).toInt() shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
}
