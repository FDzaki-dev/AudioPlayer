package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.rudi.audioplayer.R
import kotlin.math.min

private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLAY_OFFSET = 86f
private const val KEY_GAP = 49f
private const val REF_W = 310f
private const val REF_H = 150f
private const val LAND_H = 70f
private const val LEFT_W = 94f
private const val RIGHT_W = 124f
private const val RIGHT_H = 95f
private const val MIN_SCALE = 0.41f
private const val MAX_SCALE = 1.5f
private const val RIM = 1.2f
private const val RIM_LEFT = 0xFF78FFCD.toInt()
private const val RIM_RIGHT = 0xFFBE7DFF.toInt()

internal const val AURORA_PLATE = 0xFF0E102C.toInt()

/**
 * Skin Aurora: lanskap malam (tirai aurora, gunung, danau beku, cemara, kristal) dari pratinjau yang dikunci.
 * Lapisan PNG dari pratinjau, disusun ulang mengikuti ukuran widget.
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
        landscape()
        stage?.let { furnish(it) }
        c.restore()
    }

    /** Bibir gradien untuk tombol bulat bubble; [w] = diameter dp. */
    fun ornament() {
        val line = rim(RectF(0f, 0f, w, w))
        c.drawCircle(w / 2f, w / 2f, w / 2f - RIM, line)
    }

    /** Lapisan: langit & salju diregangkan; gunung menempel di bawah; cemara & kristal menempel di sudut. */
    private fun landscape() {
        val s = min(h / REF_H, w / REF_W * 1.2f).coerceIn(MIN_SCALE, MAX_SCALE)
        layer(R.drawable.au_sky, RectF(0f, 0f, w, h))
        layer(R.drawable.au_land, RectF(0f, h - LAND_H * s, w, h))
        layer(R.drawable.au_left, RectF(0f, h - LAND_H * s, LEFT_W * s, h))
        layer(R.drawable.au_right, RectF(w - RIGHT_W * s, h - RIGHT_H * s, w, h))
        layer(R.drawable.au_snow, RectF(0f, 0f, w, h))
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
        layer(id, RectF(x - side / 2f, y - side / 2f, x + side / 2f, y + side / 2f))
    }

    private fun layer(@DrawableRes id: Int, into: RectF) {
        c.sprite(res, id, into, paint)
    }
}
