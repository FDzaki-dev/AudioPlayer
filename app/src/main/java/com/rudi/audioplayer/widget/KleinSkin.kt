package com.rudi.audioplayer.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.hypot
import kotlin.math.min

private const val REF_W = 310f
private const val REF_H = 150f
private const val MINI_H = 62f
private const val MINI_BELOW = 100f
private const val MIN_SCALE = 0.41f
private const val MAX_SCALE = 1.5f
private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLAY_OFFSET = 86f
private const val KEY_GAP = 49f
private const val GRID = 10f
private const val GRID_TOP = 2f
private const val GRID_LINE = 0.3f
private const val TOP_BAND = 22f
private const val EDGE_RATIO = 0.3f
private const val EDGE = 1.3f
private const val DROP = 2.6f
private const val HATCH_LEAD = 0.31f
private const val HATCH_STEP = 0.186f
private const val GRAIN_SIDE = 64
private const val GRAIN_TEXEL = 0.3f

private const val BLUE = 0xFF2F3C7E.toInt()
private const val DEEP = 0xFF222B5C.toInt()
private const val CREAM = 0xFFD6D3C9.toInt()
private const val ORANGE = 0xFFD9825F.toInt()
private const val BRIGHT = 0xFF5C6CB0.toInt()
private const val PALE = 0xFF8F97BC.toInt()
private const val ART_FACE = 0xFF252E62.toInt()
private const val GLINT = 0x66FFFFFF
private const val GRID_TONE = 0x59D6D3C9

internal const val KLEIN_INK = 0xFF141730.toInt()
internal const val KLEIN_PLATE = 0xFF1C2146.toInt()
internal const val KLEIN_ORANGE = ORANGE
internal const val KLEIN_CREAM = CREAM

/** Butiran cetak: ubin derau tetap (benih pasti), dibuat sekali per proses. */
private val grain: Bitmap by lazy {
    var seed = 0x2F6B1D
    val pixels = IntArray(GRAIN_SIDE * GRAIN_SIDE) {
        seed = seed * 1103515245 + 12345
        val v = (seed ushr 16) and 0xFF
        val tone = if (v > 127) 0xFFFFFF else 0x000000
        ((v % 14) shl 24) or tone
    }
    Bitmap.createBitmap(pixels, GRAIN_SIDE, GRAIN_SIDE, Bitmap.Config.ARGB_8888)
}

/**
 * Skin Klein Brutalist: kisi biru, bidang miring, panah, silang, garis arsir, dan balok isometrik bergaris tinta.
 * Semua digambar kode; tiap kelompok menempel di sudut/tepinya sendiri sehingga mengikuti ukuran widget.
 * Acuan koordinat = pratinjau 310x150 dp (penuh) dan tinggi 62 dp (ringkas/bubble).
 * [stage] = area isi widget penuh (dp); null = ringkas/tinggi/bubble.
 */
internal class KleinSkin(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val stage: RectF? = null
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        ground()
        if (h < MINI_BELOW) compact() else full()
        grain()
        stage?.let { furnish(it) }
        c.restore()
    }

    /** Garis kilap atas pada muka tombol persegi bubble; [w] = sisi dp. */
    fun ornament() {
        stroke(GLINT, 1f, w * 0.14f, w * 0.1f, w * 0.86f, w * 0.1f)
    }

    private fun ground() {
        rect(BLUE, 0f, 0f, w, h)
        var x = GRID
        while (x < w) {
            stroke(GRID_TONE, GRID_LINE, x, 0f, x, h)
            x += GRID
        }
        var y = GRID_TOP
        while (y < h) {
            stroke(GRID_TONE, GRID_LINE, 0f, y, w, y)
            y += GRID
        }
        poly(DEEP, 0f, h * 0.57f, w * 0.21f, h * 0.57f, w * 0.37f, h, 0f, h)
        poly(DEEP, w * 0.56f, 0f, w, 0f, w, h, w * 0.79f, h, w * 0.77f, h * 0.93f)
    }

    private fun grain() {
        val tile = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        tile.setLocalMatrix(Matrix().apply { setScale(GRAIN_TEXEL, GRAIN_TEXEL) })
        val paint = Paint().apply { shader = tile }
        c.drawRect(0f, 0f, w, h, paint)
    }

    private fun full() {
        val s = min(h / REF_H, w / REF_W * 1.2f).coerceIn(MIN_SCALE, MAX_SCALE)
        // Widget penuh: hiasan atas mengecil mengikuti sisa ruang di atas kotak sampul/judul.
        val free = stage?.let { (it.centerY() - ROWS_HALF) / TOP_BAND } ?: s
        val top = free.coerceIn(MIN_SCALE, s)
        topEdge(top)
        topRight(top)
        leftPile(s)
        track(s)
        rightPile(s)
    }

    /** Silang, penggaris, dan panah krem panjang di tepi atas. */
    private fun topEdge(s: Float) {
        for (i in 0..3) cross(if (i == 2) ORANGE else CREAM, (24f + 12f * i) * s, 11f * s, 7f * s, 2.6f * s)
        ruler(12f * s, 72f * s, 17.5f * s)
        ruler(w * 84f / REF_W, w * 146f / REF_W, 18f * s)
        val a = w * 84f / REF_W
        val b = w * 150f / REF_W
        val d = w * 160f / REF_W
        val e = w * 184f / REF_W
        arrow(CREAM, 4f * s, a, 11f * s, b, 11f * s, d, 6f * s, e, 6f * s)
    }

    private fun topRight(s: Float) {
        hatch(w - 77.5f * s, w - 37f * s, 22f * s, 22f * s)
        cube(w - 88f * s, 7.2f * s, 10f * s, 8f * s, CREAM, BRIGHT, DEEP, false)
        cube(w - 68.5f * s, 13f * s, 5f * s, 4.5f * s, ORANGE, BRIGHT, DEEP, false)
        arrow(ORANGE, 3.4f * s, w - 29f * s, 18f * s, w - 17.3f * s, 8.8f * s)
    }

    private fun leftPile(s: Float) {
        val y = { ref: Float -> h - (REF_H - ref) * s }
        arrow(ORANGE, 5f * s, 44f * s, y(116f), 44f * s, y(104f), 60f * s, y(90f))
        cube(13f * s, y(128f), 14f * s, 18f * s, CREAM, BRIGHT, DEEP)
        cube(15f * s, y(104f), 14f * s, 19f * s, CREAM, BRIGHT, DEEP)
    }

    /** Lintasan bawah: ujung menempel di sudut, ruas tengah memanjang dengan chevron. */
    private fun track(s: Float) {
        val y = { ref: Float -> h - (REF_H - ref) * s }
        val right = { ref: Float -> w - (REF_W - ref) * s }
        arrow(CREAM, 5.4f * s, 40f * s, y(127f), 72f * s, y(142f), right(232f), y(142f), right(251f), y(131f))
        var x = 92f * s
        while (x < right(222f)) {
            poly(
                BLUE, x, y(140f), x + 3f * s, y(140f), x + 6f * s, y(142f),
                x + 3f * s, y(144f), x, y(144f), x + 3f * s, y(142f)
            )
            x += 10.5f * s
        }
    }

    private fun rightPile(s: Float) {
        val x = { ref: Float -> w - (REF_W - ref) * s }
        val y = { ref: Float -> h - (REF_H - ref) * s }
        cross(CREAM, x(264f), y(103f), 25.5f * s, 10f * s)
        cross(CREAM, x(240f), y(96f), 7f * s, 2.6f * s)
        cross(ORANGE, x(291f), y(88.5f), 10f * s, 3.6f * s)
        cube(x(281f), y(126f), 19f * s, 34f * s, CREAM, BRIGHT, DEEP)
        cube(x(301f), y(113.5f), 17f * s, 48f * s, BRIGHT, CREAM, PALE)
        cube(x(255f), y(139f), 11.5f * s, 14f * s, ORANGE, BRIGHT, DEEP)
        // Anak balok di sudut kiri: tumpukan depan.
        cube(34f * s, y(135f), 14f * s, 18f * s, ORANGE, BRIGHT, DEEP)
    }

    /** Komposisi pendek (widget ringkas & bubble). */
    private fun compact() {
        val s = (h / MINI_H).coerceIn(MIN_SCALE, MAX_SCALE)
        val right = { ref: Float -> w - (219f - ref) * s }
        for (i in 0..2) cross(CREAM, w * (70f + 12f * i) / 219f, 5f * s, 5f * s, 1.8f * s)
        arrow(ORANGE, 2.4f * s, w * 120f / 219f, 5f * s, w * 150f / 219f, 5f * s)
        hatch(right(171f), right(208f), 14f * s, 11f * s)
        cross(CREAM, right(190f), 15f * s, 16f * s, 6f * s)
        cross(ORANGE, right(207f), 25f * s, 6f * s, 2.2f * s)
        arrow(CREAM, 2.4f * s, 0f, h - 5f * s, right(168f), h - 5f * s, right(176f), h - 9f * s)
        cube(right(183f), h - 21f * s, 10f * s, 14f * s, CREAM, BRIGHT, DEEP)
        cube(right(212f), h - 18f * s, 9f * s, 14f * s, ORANGE, BRIGHT, DEEP)
        cube(right(202f), h - 26f * s, 9f * s, 22f * s, BRIGHT, CREAM, PALE)
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        slab(ART_FACE, area.left, top, area.left + ROW, top + ROW)
        val from = area.left + ROW + 6f
        slab(KLEIN_PLATE, from, top, area.right, top + ROW)
        rect(ORANGE, from, top + 0.7f, from + 4f, top + ROW - 0.7f)
        val x = area.centerX()
        val y = top + PLAY_OFFSET
        key(CREAM, x - KEY_GAP, y, 26f)
        key(CREAM, x + KEY_GAP, y, 26f)
        key(ORANGE, x, y, 38f)
    }

    private fun key(color: Int, x: Float, y: Float, side: Float) {
        val half = side / 2f
        slab(color, x - half, y - half, x + half, y + half)
    }

    /** Lempeng persegi: bayangan keras, tepi tinta, garis kilap atas. */
    private fun slab(color: Int, left: Float, top: Float, right: Float, bottom: Float) {
        rect(KLEIN_INK, left + DROP, top + DROP, right + DROP, bottom + DROP)
        rect(color, left, top, right, bottom)
        line.color = KLEIN_INK
        line.strokeWidth = EDGE
        c.drawRect(left, top, right, bottom, line)
        stroke(GLINT, 1f, left + 2.2f, top + 2.55f, right - 2.2f, top + 2.55f)
    }

    private fun cube(
        x: Float, y: Float, half: Float, depth: Float, top: Int, left: Int, right: Int, detail: Boolean = true
    ) {
        val r = half / 2f
        val hull = floatArrayOf(x, y - r, x + half, y, x + half, y + depth, x, y + r + depth, x - half, y + depth, x - half, y)
        poly(KLEIN_INK, *FloatArray(hull.size) { hull[it] + DROP })
        face(left, x - half, y, x, y + r, x, y + r + depth, x - half, y + depth)
        face(right, x + half, y, x, y + r, x, y + r + depth, x + half, y + depth)
        face(top, x, y - r, x + half, y, x, y + r, x - half, y)
        if (!detail) return
        stroke(KLEIN_INK, 0.6f, x - half * 0.5f, y - r * 0.33f, x + half * 0.5f, y + r * 0.33f)
        var k = 4f
        while (k < depth) {
            stroke(PALE, 0.4f, x + half * 0.12f, y + r * 0.88f + k, x + half * 0.88f, y + r * 0.12f + k)
            k += 3.5f
        }
        dot(x - half * 0.72f, y + r * 0.5f + depth * 0.45f, half * 0.09f)
        dot(x - half * 0.46f, y + r * 0.76f + depth * 0.45f, half * 0.09f)
    }

    private fun cross(color: Int, x: Float, y: Float, size: Float, thick: Float) {
        val a = size / 2f
        val b = thick / 2f
        val pts = floatArrayOf(
            x - b, y - a, x + b, y - a, x + b, y - b, x + a, y - b, x + a, y + b, x + b, y + b,
            x + b, y + a, x - b, y + a, x - b, y + b, x - a, y + b, x - a, y - b, x - b, y - b
        )
        val drop = min(DROP, thick * 0.6f)
        poly(KLEIN_INK, *FloatArray(pts.size) { pts[it] + drop })
        poly(color, *pts)
        line.color = KLEIN_INK
        line.strokeWidth = min(EDGE, thick * EDGE_RATIO)
        c.drawPath(shape(pts), line)
    }

    /** Panah garis patah dengan bayangan; kepala mengikuti arah ruas terakhir. [xy] = pasangan titik. */
    private fun arrow(color: Int, thick: Float, vararg xy: Float) {
        val n = xy.size
        val endX = xy[n - 2]
        val endY = xy[n - 1]
        val length = hypot(endX - xy[n - 4], endY - xy[n - 3]).coerceAtLeast(0.001f)
        val ux = (endX - xy[n - 4]) / length
        val uy = (endY - xy[n - 3]) / length
        val wing = thick * 1.4f
        val head = floatArrayOf(
            endX + ux * thick * 2f, endY + uy * thick * 2f,
            endX - uy * wing, endY + ux * wing,
            endX + uy * wing, endY - ux * wing
        )
        val drop = min(DROP, thick * 0.6f)
        val shade = FloatArray(n) { xy[it] + drop }
        stroke(KLEIN_INK, thick + EDGE * 2f, *shade)
        poly(KLEIN_INK, *FloatArray(head.size) { head[it] + drop })
        stroke(KLEIN_INK, thick + EDGE * 2f, *xy)
        face(color, *head)
        stroke(color, thick, *xy)
    }

    private fun hatch(left: Float, right: Float, skew: Float, height: Float) {
        c.save()
        c.clipPath(shape(floatArrayOf(left + skew, 0f, right + skew, 0f, right, height, left, height)))
        var x = left - skew * HATCH_LEAD
        while (x < right + skew) {
            stroke(CREAM, 0.9f, x, height, x + skew, height - skew)
            x += skew * HATCH_STEP
        }
        c.restore()
    }

    private fun ruler(from: Float, to: Float, y: Float) {
        stroke(CREAM, 0.4f, from, y, to, y)
        var x = from
        while (x <= to) {
            stroke(CREAM, 0.4f, x, y - 1.6f, x, y + 1.6f)
            x += 5f
        }
    }

    private fun shape(xy: FloatArray) = Path().apply {
        moveTo(xy[0], xy[1])
        for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
        close()
    }

    private fun poly(color: Int, vararg xy: Float) {
        fill.color = color
        c.drawPath(shape(xy), fill)
    }

    /** Bidang berisi warna dengan tepi tinta. */
    private fun face(color: Int, vararg xy: Float) {
        val path = shape(xy)
        fill.color = color
        c.drawPath(path, fill)
        line.color = KLEIN_INK
        line.strokeWidth = EDGE
        c.drawPath(path, line)
    }

    private fun stroke(color: Int, width: Float, vararg xy: Float) {
        line.color = color
        line.strokeWidth = width
        val path = Path().apply {
            moveTo(xy[0], xy[1])
            for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
        }
        c.drawPath(path, line)
    }

    private fun rect(color: Int, left: Float, top: Float, right: Float, bottom: Float) {
        fill.color = color
        c.drawRect(left, top, right, bottom, fill)
    }

    private fun dot(x: Float, y: Float, r: Float) {
        fill.color = KLEIN_INK
        c.drawCircle(x, y, r, fill)
    }
}
