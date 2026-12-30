package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.rudi.audioplayer.R
import kotlin.math.max

private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLAY_OFFSET = 86f
private const val KEY_GAP = 49f
private const val MINI_MAX_H = 90f
private const val RIM = 1.2f
private const val RIM_LEFT = 0xFF78FFCD.toInt()
private const val RIM_RIGHT = 0xFFBE7DFF.toInt()

/**
 * Skin Aurora: lanskap malam (tirai aurora, gunung, danau beku, cemara, kristal) dari pratinjau yang dikunci.
 * Adegan dipanggang sebagai PNG; rasio dijaga (potong kiri/atas, sisi kanan-bawah tetap utuh).
 * [stage] = area isi widget penuh (dp); null = ringkas/tinggi/bubble.
 */
internal class AuroraSkin(
    private val c: Canvas,
    private val w: Float,
    private val h: Float,
    private val radius: Float,
    private val res: Resources,
    private val stage: RectF? = null
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    fun card() {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        scene(if (stage == null && h < MINI_MAX_H) R.drawable.au_mini else R.drawable.au_scene)
        stage?.let { furnish(it) }
        c.restore()
    }

    /** Bibir gradien untuk tombol bulat bubble; [w] = diameter dp. */
    fun ornament() {
        val line = rim(RectF(0f, 0f, w, w))
        c.drawCircle(w / 2f, w / 2f, w / 2f - RIM, line)
    }

    private fun scene(@DrawableRes id: Int) {
        val bitmap = SkinSprites.get(res, id) ?: return
        val scale = max(w / bitmap.width, h / bitmap.height)
        val cropW = (w / scale).toInt().coerceIn(1, bitmap.width)
        val cropH = (h / scale).toInt().coerceIn(1, bitmap.height)
        val from = Rect(bitmap.width - cropW, bitmap.height - cropH, bitmap.width, bitmap.height)
        c.drawBitmap(bitmap, from, RectF(0f, 0f, w, h), paint)
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        plate(RectF(area.left, top, area.left + ROW, top + ROW))
        plate(RectF(area.left + ROW + 6f, top, area.right, top + ROW))
        val x = area.centerX()
        val y = top + PLAY_OFFSET
        key(R.drawable.au_key, x - KEY_GAP, y, 56f)
        key(R.drawable.au_key, x + KEY_GAP, y, 56f)
        key(R.drawable.au_play, x, y, 72f)
    }

    /** Bibir di luar kotak sampul/judul, karena isinya digambar widget di atasnya. */
    private fun plate(box: RectF) {
        val outer = RectF(box).apply { inset(-RIM / 2f, -RIM / 2f) }
        c.drawRoundRect(outer, 14.6f, 14.6f, rim(outer))
    }

    private fun rim(box: RectF) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = RIM
        shader = LinearGradient(box.left, 0f, box.right, 0f, RIM_LEFT, RIM_RIGHT, Shader.TileMode.CLAMP)
        alpha = 217
    }

    private fun key(@DrawableRes id: Int, x: Float, y: Float, side: Float) {
        val bitmap = SkinSprites.get(res, id) ?: return
        c.drawBitmap(bitmap, null, RectF(x - side / 2f, y - side / 2f, x + side / 2f, y + side / 2f), paint)
    }
}
