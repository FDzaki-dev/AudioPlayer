package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val REF_W = 310f
private const val REF_H = 150f
private const val MINI_H = 62f
private const val BADGE_W = 90f
private const val ROWS_HALF = 53f
private const val HEADER = 22f
private const val ROW = 62f
private const val WELL_GAP = 6f
private const val FRAME_OUT = 1.4f
private const val FRAME_CORNER = 14.5f
private const val MIN_SCALE = 0.45f
private const val MAX_SCALE = 1.5f
private const val SLIT_START = 0.18f
private const val SLIT_PITCH = 6

private const val SKY = 0xFF0F1119.toInt()
private const val GROUND = 0xFF08090E.toInt()
private const val PEACH = 0xFFE09682.toInt()
private const val MAGENTA = 0xFF9E2A6B.toInt()
private const val PINK = 0xFFD468A5.toInt()
private const val CYAN = 0xFF4E96AA.toInt()
private const val CREAM = 0xFFF4E9F2.toInt()
private const val PLUM = 0xFF5C1A48.toInt()
private const val ROSE = 0xFF97356F.toInt()

// Siluet lukisan: tiap array = satu poligon (x, y berurutan) dalam dp, titik acuan di pangkalnya.
private val TRUNK = arrayOf(
    floatArrayOf(-2.6f, 0f, -2.7f, -3.6f, -2.3f, -7.2f, -2.6f, -10.6f, -2.4f, -14f, -3.1f, -17.3f, -3.1f, -20.5f, -4f, -23.6f, -4.3f, -26.7f, -5.4f, -29.6f, -5.9f, -32.5f, -7.3f, -35.3f, -8.1f, -38f, -5.9f, -38f, -4.2f, -35.3f, -3.2f, -32.5f, -1.7f, -29.6f, -1.1f, -26.7f, 0.2f, -23.6f, 0.6f, -20.5f, 1.6f, -17.3f, 1.8f, -14f, 2.5f, -10.6f, 2.4f, -7.2f, 2.9f, -3.6f, 2.6f, 0f)
)
private val CROWN = arrayOf(
    floatArrayOf(-7f, -38f, -8.8f, -39.9f, -10.8f, -41.3f, -12.8f, -42.3f, -14.8f, -42.8f, -17f, -42.8f, -19.2f, -42.2f, -21.6f, -41.1f, -24f, -39.5f, -26.4f, -37.5f, -29f, -35f, -28.7f, -31.6f, -26.4f, -36.5f, -26.2f, -32.6f, -24f, -38.3f, -23.7f, -33.6f, -21.6f, -39.6f, -21.3f, -34.5f, -19.2f, -40.5f, -19f, -35.3f, -17f, -41f, -16.8f, -36.2f, -14.8f, -41.1f, -14.6f, -37.1f, -12.8f, -40.8f, -12.6f, -37.8f, -10.8f, -40.1f, -10.6f, -38.4f, -8.8f, -38.9f),
    floatArrayOf(-7f, -38f, -8.2f, -41.1f, -9.5f, -43.7f, -10.9f, -45.9f, -12.3f, -47.6f, -13.8f, -48.8f, -15.3f, -49.4f, -16.9f, -49.5f, -18.5f, -49.1f, -20.2f, -48.3f, -22f, -47f, -21.8f, -43.5f, -20.2f, -47.3f, -20.1f, -43.3f, -18.5f, -47.9f, -18.4f, -43f, -16.9f, -48f, -16.7f, -42.7f, -15.3f, -47.7f, -15.1f, -42.4f, -13.8f, -47f, -13.6f, -42.1f, -12.3f, -45.9f, -12.1f, -41.8f, -10.9f, -44.4f, -10.7f, -41.3f, -9.5f, -42.5f, -9.4f, -40.7f, -8.2f, -40.1f),
    floatArrayOf(-7f, -38f, -6.4f, -41.1f, -5.7f, -43.8f, -5f, -46.1f, -4.3f, -47.9f, -3.5f, -49.2f, -2.7f, -50.1f, -1.8f, -50.5f, -0.9f, -50.4f, 0f, -49.9f, 1f, -49f, 0.9f, -45.4f, 0f, -48.9f, -0.1f, -44.9f, -0.9f, -49.1f, -1f, -44.3f, -1.8f, -49f, -1.9f, -43.7f, -2.7f, -48.5f, -2.8f, -43.1f, -3.5f, -47.5f, -3.6f, -42.6f, -4.3f, -46.3f, -4.4f, -42.1f, -5f, -44.6f, -5.1f, -41.5f, -5.7f, -42.5f, -5.8f, -40.7f, -6.4f, -40.1f),
    floatArrayOf(-7f, -38f, -4.6f, -40.3f, -2.3f, -42.1f, 0f, -43.5f, 2.3f, -44.4f, 4.5f, -44.8f, 6.7f, -44.6f, 8.8f, -43.9f, 10.9f, -42.7f, 13f, -41.1f, 15f, -39f, 14.8f, -35.6f, 13f, -40.1f, 12.8f, -36.2f, 10.9f, -41.5f, 10.7f, -36.7f, 8.8f, -42.4f, 8.6f, -37.2f, 6.7f, -42.9f, 6.5f, -37.7f, 4.5f, -43f, 4.3f, -38.2f, 2.3f, -42.7f, 2.1f, -38.6f, 0f, -42f, -0.2f, -39f, -2.3f, -40.9f, -2.5f, -39.1f, -4.6f, -39.3f),
    floatArrayOf(-7f, -38f, -5.2f, -38.6f, -3.4f, -38.8f, -1.7f, -38.7f, 0f, -38.2f, 1.8f, -37.2f, 3.4f, -36f, 5.1f, -34.3f, 6.8f, -32.2f, 8.4f, -29.8f, 10f, -27f, 9.8f, -23.6f, 8.4f, -28.8f, 8.2f, -24.9f, 6.8f, -30.9f, 6.6f, -26.3f, 5.1f, -32.8f, 4.9f, -27.7f, 3.4f, -34.3f, 3.3f, -29.2f, 1.8f, -35.5f, 1.6f, -30.8f, 0f, -36.5f, -0.1f, -32.5f, -1.7f, -37.1f, -1.9f, -34.3f, -3.4f, -37.5f, -3.6f, -35.9f, -5.2f, -37.6f),
    floatArrayOf(-7f, -38f, -8.6f, -38.2f, -10.2f, -38.1f, -11.7f, -37.6f, -13.2f, -36.9f, -14.8f, -35.8f, -16.2f, -34.3f, -17.7f, -32.4f, -19.2f, -30.3f, -20.6f, -27.8f, -22f, -25f, -21.9f, -21.6f, -20.6f, -26.8f, -20.4f, -23f, -19.2f, -29f, -19f, -24.3f, -17.7f, -30.9f, -17.6f, -25.9f, -16.2f, -32.6f, -16.1f, -27.5f, -14.8f, -34f, -14.6f, -29.3f, -13.2f, -35.2f, -13.1f, -31.3f, -11.7f, -36.1f, -11.6f, -33.3f, -10.2f, -36.8f, -10f, -35.3f, -8.6f, -37.2f)
)
private val HULL = arrayOf(
    floatArrayOf(-13f, -4f, 12f, -4f, 8f, 0f, -9f, 0f)
)
private val SAIL = arrayOf(
    floatArrayOf(0f, -28f, 1f, -26f, 8f, -15f, 11f, -6f, 1f, -6f),
    floatArrayOf(-2f, -23f, -2f, -6f, -12f, -6f, -7f, -14f)
)
private val SPARK = arrayOf(
    floatArrayOf(0f, -5f, 1f, -1f, 5f, 0f, 1f, 1f, 0f, 5f, -1f, 1f, -5f, 0f, -1f, -1f)
)
private val GULL = arrayOf(
    floatArrayOf(-7f, -1f, -3.5f, -3f, 0f, 0f, 3.5f, -3f, 7f, -1f, 3.5f, -1.6f, 0f, 1.6f, -3.5f, -1.6f)
)

/**
 * Skin Synthwave "Senja Palem": matahari terbenam di kiri, garis cakrawala, palem di kanan, perahu layar, camar, emblem delta, dan kisi laut yang tak simetris.
 * [stage] = area isi widget penuh (dp); null = ringkas/tinggi/bubble. Digambar sekali ke Bitmap.
 */
internal class SynthwaveSkin(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val stage: RectF? = null
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        c.drawColor(SKY)
        val area = stage
        if (area == null) compact() else full(area)
        c.restore()
    }

    /** Busur kilap pada tombol Play bubble; [w] = diameter dp. */
    fun ornament() {
        line.color = PINK
        line.strokeWidth = 1.4f
        c.drawArc(RectF(2f, 2f, w - 2f, w - 2f), 200f, 100f, false, line)
    }

    private fun full(area: RectF) {
        val s = min(h / REF_H, w / REF_W * 1.2f).coerceIn(MIN_SCALE, MAX_SCALE)
        val horizon = h - 18f * s
        sunset(42f * s, horizon, 30f * s)
        sea(42f * s, horizon, s)
        grid(w * 0.66f, horizon, s)
        // Perahu hanya bila sela kiri cukup lebar agar tak menabrak tombol.
        if (area.centerX() - 66f - area.left >= 66f * s) {
            shapes(HULL, 66f * s, horizon, s, ROSE)
            shapes(SAIL, 66f * s, horizon, s, CREAM)
        }
        // Perahu jauh dan bintang: hanya di sela kanan, ukuran sengaja berbeda-beda.
        if (w * 0.73f - 3f * s > area.centerX() + 65f) {
            shapes(HULL, w * 0.77f, horizon, 0.4f * s, PLUM)
            shapes(SAIL, w * 0.77f, horizon, 0.4f * s, PINK)
            shapes(SPARK, w * 0.76f, horizon - 36f * s, 0.9f * s, CREAM)
            shapes(SPARK, w * 0.73f, horizon - 25f * s, 0.45f * s, CYAN)
        }
        shapes(SPARK, 13f * s, horizon - 34f * s, 0.6f * s, PINK)
        // Kilauan di celah kosong: letak dan ukuran sengaja tak berpasangan.
        shapes(SPARK, w * 0.27f, horizon - 40f * s, 0.8f * s, PEACH)
        shapes(SPARK, w * 0.755f, horizon - 12f * s, 0.4f * s, CREAM)
        shapes(SPARK, w * 0.87f, horizon - 45f * s, 0.5f * s, PINK)
        shapes(SPARK, w * 0.34f, h - 7f * s, 0.6f * s, CREAM)
        shapes(SPARK, w * 0.52f, h - 4f * s, 0.35f * s, PINK)
        shapes(SPARK, w * 0.92f, h - 6f * s, 0.45f * s, CYAN)
        shapes(CROWN, w - 44f * s, horizon + 2f * s, 0.7f * s, PLUM)
        shapes(TRUNK, w - 44f * s, horizon + 2f * s, 0.7f * s, PLUM)
        shapes(TRUNK, w - 17f * s, horizon + 5f * s, s, ROSE)
        shapes(CROWN, w - 17f * s, horizon + 5f * s, s, ROSE)
        val top = area.centerY() - ROWS_HALF
        titleFrame(area, top)
        if (top >= HEADER * MIN_SCALE) {
            val q = min(s, top / HEADER)
            shapes(GULL, 24f * q, 11f * q, q, CREAM)
            shapes(GULL, 41f * q, 7f * q, 0.7f * q, PINK)
            shapes(GULL, 52f * q, 14f * q, 0.5f * q, CYAN)
            emblem(w - 56f * q, 3f * q, q)
            clouds(w * 0.36f, 7f * q, q)
            shapes(SPARK, w * 0.63f, 12f * q, 0.7f * q, PEACH)
            shapes(SPARK, w * 0.26f, 10f * q, 0.5f * q, CREAM)
            shapes(SPARK, w * 0.70f, 5f * q, 0.35f * q, CYAN)
            shapes(SPARK, w * 0.74f, 14f * q, 0.9f * q, PINK)
        }
    }

    /** Ringkas & bubble: lukisan kecil di ujung kanan agar tak tertutup tombol. */
    private fun compact() {
        val s = (h / MINI_H).coerceIn(MIN_SCALE, MAX_SCALE)
        val horizon = h - 14f * s
        sunset(w - 24f * s, horizon, 13f * s)
        sea(w - 24f * s, horizon, 0.6f * s)
        shapes(TRUNK, w - 9f * s, horizon + 3f * s, 0.55f * s, ROSE)
        shapes(CROWN, w - 9f * s, horizon + 3f * s, 0.55f * s, ROSE)
        if (w < BADGE_W) return
        grid(w * 0.4f, horizon, 0.7f * s)
        shapes(SPARK, w * 0.26f, 6f * s, 0.55f * s, CREAM)
        shapes(SPARK, w * 0.66f, 8f * s, 0.7f * s, PINK)
        shapes(SPARK, w * 0.82f, 13f * s, 0.45f * s, CREAM)
        shapes(SPARK, w * 0.63f, h - 6f * s, 0.4f * s, CYAN)
    }

    /** Pantulan matahari di laut: garis pendek yang menyempit dan bergeser. */
    private fun sea(x: Float, horizon: Float, s: Float) {
        line.strokeWidth = 1.6f * s
        for (i in 0..3) {
            line.color = if (i < 2) PEACH else MAGENTA
            val half = (22f - i * 5f) * s
            val shift = (if (i % 2 != 0) 4f else -3f) * s
            val y = horizon + (3.5f + i * 3.6f) * s
            c.drawLine(x - half + shift, y, x + half + shift, y, line)
        }
    }

    /** Kisi perspektif dengan titik hilang di luar pusat. */
    private fun grid(x: Float, horizon: Float, s: Float) {
        line.color = PLUM
        line.strokeWidth = 0.8f
        for (i in -4..6) c.drawLine(x + i * 7f * s, horizon, x + i * 26f * s, h, line)
        var y = horizon + 3f * s
        var gap = 4f * s
        for (i in 0..2) {
            c.drawLine(x - 70f * s, y, w, y, line)
            y += gap
            gap *= 1.6f
        }
    }

    /** Emblem delta: segitiga bergaris ganda berisi matahari terbit; [x],[y] = sudut kiri atas. */
    private fun emblem(x: Float, y: Float, s: Float) {
        fun delta(inset: Float) = Path().apply {
            moveTo(x + inset * 1.7f * s, y + inset * s)
            lineTo(x + (28f - inset * 1.7f) * s, y + inset * s)
            lineTo(x + 14f * s, y + (18f - inset * 1.4f) * s)
            close()
        }
        line.color = PINK
        line.strokeWidth = 1.3f * s
        c.drawPath(delta(0f), line)
        line.color = CYAN
        line.strokeWidth = 0.7f * s
        c.drawPath(delta(2.4f), line)
        fill.color = PEACH
        c.drawArc(RectF(x + 9f * s, y + 4f * s, x + 19f * s, y + 14f * s), 180f, 180f, true, fill)
        line.color = CREAM
        c.drawLine(x + 32f * s, y + 2f * s, x + 46f * s, y + 2f * s, line)
        c.drawLine(x + 32f * s, y + 6f * s, x + 40f * s, y + 6f * s, line)
    }

    /** Pembatas pelat judul; digambar sedikit di LUAR view pelat agar tidak tertutup olehnya. */
    private fun titleFrame(area: RectF, top: Float) {
        val box = RectF(area.left + ROW + WELL_GAP, top, area.right, top + ROW).apply { inset(-FRAME_OUT, -FRAME_OUT) }
        line.color = PINK
        line.strokeWidth = FRAME_OUT
        c.drawRoundRect(box, FRAME_CORNER, FRAME_CORNER, line)
    }

    /** Awan bergaris tiga lapis, panjang tak sama. */
    private fun clouds(x: Float, y: Float, s: Float) {
        line.strokeWidth = 2f * s
        line.color = ROSE
        c.drawLine(x, y, x + 34f * s, y, line)
        line.color = PLUM
        c.drawLine(x + 12f * s, y + 4f * s, x + 58f * s, y + 4f * s, line)
        line.color = CYAN
        c.drawLine(x + 42f * s, y - 3f * s, x + 52f * s, y - 3f * s, line)
    }

    private fun shapes(art: Array<FloatArray>, x: Float, y: Float, s: Float, color: Int) {
        fill.color = color
        for (points in art) {
            val path = Path()
            path.moveTo(x + points[0] * s, y + points[1] * s)
            for (i in 1 until points.size / 2) path.lineTo(x + points[i * 2] * s, y + points[i * 2 + 1] * s)
            path.close()
            c.drawPath(path, fill)
        }
    }

    /** Matahari bercelah (baris 1dp, persik ke magenta) lalu tanah dan cakrawala. */
    private fun sunset(x: Float, horizon: Float, r: Float) {
        val crown = horizon - r
        for (row in crown.toInt() until horizon.toInt()) {
            val t = (row - crown) / (2f * r)
            if (t > SLIT_START && row % SLIT_PITCH < (2f + (t - SLIT_START) * 3f).toInt()) continue
            val rise = horizon - row
            val half = sqrt(max(r * r - rise * rise, 0f))
            fill.color = ColorUtils.blendARGB(PEACH, MAGENTA, t.coerceIn(0f, 1f))
            c.drawRect(x - half, row.toFloat(), x + half, row + 1f, fill)
        }
        fill.color = GROUND
        c.drawRect(0f, horizon, w, h, fill)
        line.color = CYAN
        line.strokeWidth = 1f
        c.drawLine(0f, horizon, w, horizon, line)
    }
}
