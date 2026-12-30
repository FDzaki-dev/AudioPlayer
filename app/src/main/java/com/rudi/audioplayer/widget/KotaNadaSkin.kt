package com.rudi.audioplayer.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private const val VIOLET = 0xFFB49CFF.toInt()
private const val PINK = 0xFFD46FC7.toInt()
private const val DEEP_VIOLET = 0xFF7B4DFF.toInt()
private const val MOONLIGHT = 0xFFF3EFFF.toInt()
private const val TEAL = 0xFF2BC9C9.toInt()
private const val AMBER = 0xFFFFC978.toInt()
private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val MAIN_GLYPH_DP = 20f
private const val SIDE_GLYPH_DP = 18f
private const val REF_H = 150f

private class Tower(val offset: Float, val color: Int, val height: Float, val width: Float)

private val TOWERS = listOf(
    Tower(0f, 0xFF3A2468.toInt(), 62f, 11f),
    Tower(5f, 0xFF1E1244.toInt(), 46f, 13f),
    Tower(0f, 0xFF0B0720.toInt(), 30f, 15f)
)

/**
 * Skin bawaan "Kota Nada": kota malam berbentuk equalizer, dipakai widget dan bubble saat tak ada skin dipilih.
 * Semua koordinat dp; digambar sekali ke Bitmap (statis).
 */
internal class KotaNadaSkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {

    /** [stage] = area isi widget penuh; null = ringkas/tinggi/strip/bubble (hanya lanskap). */
    fun card(stage: RectF? = null) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        scene()
        stage?.let { furnish(it) }
        c.restore()
        c.drawRoundRect(RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f), radius, radius, stroke(alpha(VIOLET, 0.6f), 1f))
    }

    private fun scene() {
        val sky = fill(0xFF070B22.toInt()).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0xFF070B22.toInt(), 0xFF1C1650.toInt(), 0xFF6A2C78.toInt(), 0xFFD46F8F.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w, h, sky)
        stars()
        c.drawCircle(w - 38f, 12f, 8f, fill(MOONLIGHT))
        c.drawCircle(w - 42f, 9f, 7f, fill(0xFF0D102C.toInt()))
        TOWERS.forEachIndexed { layer, tower -> skyline(layer, tower) }
    }

    private fun stars() {
        var seed = 7L
        fun next(): Float {
            seed = seed * 16807L % Int.MAX_VALUE
            return seed.toFloat() / Int.MAX_VALUE
        }
        repeat(34) {
            val x = next() * w
            val y = next() * h * 0.5f
            val r = 0.3f + next() * 0.7f
            c.drawCircle(x, y, r, fill(alpha(0xFFFFFFFF.toInt(), 0.2f + next() * 0.5f)))
        }
    }

    private fun skyline(layer: Int, tower: Tower) {
        val scale = min(h / REF_H, 1.5f)
        var x = tower.offset
        var i = 0
        while (x < w) {
            val edge = abs(x / w - 0.5f) * 2f
            val tall = tower.height * scale * (0.3f + edge * 0.6f + 0.25f * abs(sin(i * 2.7f + layer)))
            c.drawRect(x, h - tall, x + tower.width, h, fill(tower.color))
            if (layer == 0) c.drawRect(x, h - tall - 3f, x + tower.width, h - tall - 1.6f, fill(VIOLET))
            else windows(i, x, h - tall, tower.width, if (layer == 2) AMBER else TEAL)
            x += tower.width + 2f
            i++
        }
    }

    private fun windows(index: Int, x: Float, top: Float, width: Float, color: Int) {
        var y = top + 4f
        while (y < h - 4f) {
            if ((index * 7 + y).toInt() % 3 == 0) {
                c.drawRect(x + 3f, y, x + 5f, y + 2.4f, fill(color))
                c.drawRect(x + width - 5f, y, x + width - 3f, y + 2.4f, fill(color))
            }
            y += 6f
        }
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val title = RectF(area.left + ROW + 6f, top, area.right, top + ROW)
        plate(title)
        emblem(title.right, title.top)
        constellation(area.left + 22f, top - 15f)
    }

    private fun plate(box: RectF) {
        c.drawRoundRect(box, 14f, 14f, fill(alpha(0xFF0E0926.toInt(), 0.92f)))
        val rim = stroke(VIOLET, 1.2f)
        rim.shader = LinearGradient(box.left, 0f, box.right, 0f, VIOLET, PINK, Shader.TileMode.CLAMP)
        c.drawRoundRect(box, 14f, 14f, rim)
    }

    /** Emblem asimetris "menara siaran + not" di sudut kanan bawah pelat judul. */
    private fun emblem(right: Float, top: Float) {
        val mast = Path().apply {
            moveTo(right - 31f, top + 55f)
            lineTo(right - 24f, top + 28f)
            lineTo(right - 20f, top + 55f)
            moveTo(right - 29f, top + 47f)
            lineTo(right - 21f, top + 43f)
            moveTo(right - 27f, top + 39f)
            lineTo(right - 22.5f, top + 37f)
        }
        c.drawPath(mast, stroke(alpha(VIOLET, 0.85f), 1.2f))
        val bx = right - 24f
        val by = top + 27f
        c.drawCircle(bx, by, 2.4f, fill(AMBER))
        fun wave(r: Float, start: Float, sweep: Float, color: Int) =
            c.drawArc(RectF(bx - r, by - r, bx + r, by + r), start, sweep, false, stroke(color, 1.1f))
        wave(7f, 140f, 90f, TEAL)
        wave(12f, 150f, 75f, alpha(TEAL, 0.6f))
        wave(6f, -40f, 60f, alpha(PINK, 0.8f))
        c.drawCircle(right - 13f, top + 48f, 2.8f, fill(PINK))
        val note = Path().apply {
            moveTo(right - 10.6f, top + 48f)
            lineTo(right - 10.6f, top + 35f)
            quadTo(right - 4f, top + 37f, right - 6f, top + 43f)
        }
        c.drawPath(note, stroke(PINK, 1.3f))
        sparkle(right - 43f, top + 49f, 4f)
    }

    private fun constellation(x: Float, y: Float) {
        val points = listOf(0f to 9f, 17f to 2f, 30f to 11f, 52f to 6f, 58f to 0f)
        points.zipWithNext { a, b ->
            c.drawLine(x + a.first, y + a.second, x + b.first, y + b.second, stroke(alpha(VIOLET, 0.55f), 0.6f))
        }
        points.forEachIndexed { i, p -> sparkle(x + p.first, y + p.second, if (i == 1) 3.6f else 2f) }
    }

    private fun sparkle(x: Float, y: Float, r: Float) {
        val star = Path().apply {
            moveTo(x, y - r)
            quadTo(x, y, x + r, y)
            quadTo(x, y, x, y + r)
            quadTo(x, y, x - r, y)
            quadTo(x, y, x, y - r)
        }
        c.drawPath(star, fill(MOONLIGHT))
    }

    /** Muka tombol timbul; glif digambar oleh view di atasnya. */
    fun key(x: Float, y: Float, r: Float, main: Boolean) {
        c.drawCircle(x, y + 2f, r, fill(alpha(0xFF000000.toInt(), 0.45f)))
        val colors = if (main) intArrayOf(0xFFC9B6FF.toInt(), DEEP_VIOLET, 0xFF3B1E8C.toInt())
        else intArrayOf(0xFF3A2C72.toInt(), 0xFF18103C.toInt())
        c.drawCircle(x, y, r, fill(DEEP_VIOLET).apply {
            shader = LinearGradient(x, y - r, x, y + r, colors, null, Shader.TileMode.CLAMP)
        })
        val rim = stroke(VIOLET, 1.4f)
        rim.shader = LinearGradient(
            x - r, y - r, x + r, y + r, intArrayOf(MOONLIGHT, DEEP_VIOLET, PINK), null, Shader.TileMode.CLAMP
        )
        c.drawCircle(x, y, r - 0.8f, rim)
        c.drawCircle(x, y, r - 5f, stroke(alpha(0xFFFFFFFF.toInt(), 0.14f), 0.8f))
    }

    private fun alpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255f).toInt() shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    companion object {
        /**
         * Muka tombol + glif dalam satu bitmap seukuran tombol layout ([sizeDp]), sehingga keduanya selalu konsentris
         * dan tidak bergantung pada ukuran widget yang dilaporkan launcher.
         */
        fun keyFace(context: Context, sizeDp: Int, main: Boolean, @DrawableRes glyph: Int, apple: Boolean): Bitmap {
            val density = context.resources.displayMetrics.density
            val side = (sizeDp * density).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(density, density)
            val half = sizeDp / 2f
            if (apple) AppleSkin(canvas, sizeDp.toFloat(), sizeDp.toFloat(), half).key(half, half - 1f, half - 2f, main)
            else KotaNadaSkin(canvas, sizeDp.toFloat(), sizeDp.toFloat(), half).key(half, half - 1f, half - 2f, main)
            context.getDrawable(glyph)?.mutate()?.let {
                canvas.scale(1f / density, 1f / density)
                val box = ((if (main) MAIN_GLYPH_DP else SIDE_GLYPH_DP) * density).toInt()
                val left = (side - box) / 2
                val top = (side - box) / 2 - density.toInt()
                it.setTint(Color.WHITE)
                it.setBounds(left, top, left + box, top + box)
                it.draw(canvas)
            }
            return bitmap
        }

        /** Bingkai widget seukuran [widthDp] x [heightDp]. */
        fun frame(widthDp: Int, heightDp: Int, density: Float, stage: RectF?): Bitmap {
            val scale = CrtFrameGeometry.renderScale(widthDp, heightDp, density)
            val bitmap = Bitmap.createBitmap(
                (widthDp * scale).toInt().coerceAtLeast(1),
                (heightDp * scale).toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            val radius = (min(widthDp, heightDp) * 0.24f).coerceIn(14f, 26f)
            KotaNadaSkin(canvas, widthDp.toFloat(), heightDp.toFloat(), radius).card(stage)
            return bitmap
        }
    }
}

/** Latar kapsul/lingkaran bubble, atau muka tombol bila [keyMain] terisi; dipanggang sekali per ukuran. */
internal class BakedSkinDrawable(
    private val density: Float,
    private val apple: Boolean,
    private val keyMain: Boolean? = null
) : Drawable() {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var baked: Bitmap? = null

    override fun onBoundsChange(bounds: Rect) {
        baked = null
        if (bounds.width() <= 0 || bounds.height() <= 0) return
        val bitmap = Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(density, density)
        val w = bounds.width() / density
        val h = bounds.height() / density
        val radius = min(w, h) / 2f
        if (apple) {
            val skin = AppleSkin(canvas, w, h, radius)
            if (keyMain == null) skin.card() else skin.key(w / 2f, h / 2f, radius - 2f, keyMain)
        } else {
            val skin = KotaNadaSkin(canvas, w, h, radius)
            if (keyMain == null) skin.card() else skin.key(w / 2f, h / 2f, radius - 2f, keyMain)
        }
        baked = bitmap
    }

    override fun draw(canvas: Canvas) {
        baked?.let { canvas.drawBitmap(it, bounds.left.toFloat(), bounds.top.toFloat(), paint) }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
