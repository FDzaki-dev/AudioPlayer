package com.rudi.audioplayer.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import com.rudi.audioplayer.data.SkinPalette
import kotlin.math.min

/** Latar bubble: [ThemeSkinPainter] dipanggang sekali per ukuran, `draw` hanya menempel bitmap. */
internal class ThemeSkinDrawable(
    private val skin: SkinPalette,
    private val density: Float,
    private val cornerDp: Float
) : Drawable() {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var baked: Bitmap? = null

    private fun radiusDp(w: Float, h: Float) = min(cornerDp, min(w, h) / 2f)

    override fun onBoundsChange(bounds: Rect) {
        baked = null
        if (bounds.width() <= 0 || bounds.height() <= 0) return
        val bitmap = Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(density, density)
        val w = bounds.width() / density
        val h = bounds.height() / density
        ThemeSkinPainter.paint(canvas, w, h, radiusDp(w, h), skin)
        baked = bitmap
    }

    override fun draw(canvas: Canvas) {
        baked?.let { canvas.drawBitmap(it, bounds.left.toFloat(), bounds.top.toFloat(), paint) }
    }

    override fun getOutline(outline: Outline) {
        val radius = radiusDp(bounds.width() / density, bounds.height() / density) * density
        outline.setRoundRect(bounds, radius)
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
