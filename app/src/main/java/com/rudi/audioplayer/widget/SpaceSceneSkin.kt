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

private const val REF_W = 310f
private const val REF_H = 150f
private const val MIN_SCALE = 0.41f
private const val MAX_SCALE = 1.5f
private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLAY_OFFSET = 86f
private const val KEY_GAP = 49f
private const val RIM = 1.2f
private const val RIM_LEFT = 0xFF9678FF.toInt()
private const val RIM_RIGHT = 0xFFFF8CAA.toInt()

internal const val SPACE_PLATE = 0xFF0C0A1E.toInt()

/**
 * Skin Space berlapis: langit nebula diregangkan; komet & bulan kecil menempel di atas; bulan-roket di kiri bawah,
 * planet bercincin di kanan bawah, lintasan menghubungkan keduanya. Lapisan PNG dari pratinjau 310x150 dp.
 * [stage] = area isi widget penuh (dp); null = ringkas/tinggi/bubble.
 */
internal class SpaceSceneSkin(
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
        layers()
        stage?.let { furnish(it) }
        c.restore()
    }

    /** Cincin jendela berpaku untuk tombol bulat bubble; [w] = diameter dp. */
    fun ornament() {
        layer(R.drawable.sp_rim, RectF(0f, 0f, w, w))
    }

    private fun layers() {
        val s = min(h / REF_H, w / REF_W * 1.2f).coerceIn(MIN_SCALE, MAX_SCALE)
        layer(R.drawable.sp_sky, RectF(0f, 0f, w, h))
        top(R.drawable.sp_comet, w * 80f / REF_W, 140f * s, 30f * s)
        top(R.drawable.sp_moon, w * 232f / REF_W, 32f * s, 30f * s)
        layer(R.drawable.sp_planet, RectF(w - 114f * s, h - 64f * s, w, h))
        layer(R.drawable.sp_trail, RectF(56f * s, h - 40f * s, w - 68f * s, h))
        layer(R.drawable.sp_launch, RectF(0f, h - 70f * s, 100f * s, h))
    }

    private fun top(@DrawableRes id: Int, x: Float, width: Float, height: Float) {
        layer(id, RectF(x, 0f, x + width, height))
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        plate(RectF(area.left, top, area.left + ROW, top + ROW))
        plate(RectF(area.left + ROW + 6f, top, area.right, top + ROW))
        val x = area.centerX()
        val y = top + PLAY_OFFSET
        key(R.drawable.sp_port, x - KEY_GAP, y, 48f)
        key(R.drawable.sp_port, x + KEY_GAP, y, 48f)
        key(R.drawable.sp_port_play, x, y, 64f)
    }

    /** Bibir di luar kotak sampul/judul, karena isinya digambar widget di atasnya. */
    private fun plate(box: RectF) {
        val outer = RectF(box).apply { inset(-RIM / 2f, -RIM / 2f) }
        val line = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = RIM
            shader = LinearGradient(outer.left, 0f, outer.right, 0f, RIM_LEFT, RIM_RIGHT, Shader.TileMode.CLAMP)
            alpha = 217
        }
        c.drawRoundRect(outer, 14.6f, 14.6f, line)
    }

    private fun key(@DrawableRes id: Int, x: Float, y: Float, side: Float) {
        layer(id, RectF(x - side / 2f, y - side / 2f, x + side / 2f, y + side / 2f))
    }

    private fun layer(@DrawableRes id: Int, into: RectF) {
        c.sprite(res, id, into, paint)
    }
}
