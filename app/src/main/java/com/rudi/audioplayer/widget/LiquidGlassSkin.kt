package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.rudi.audioplayer.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

private const val REF_W = 340f
private const val REF_H = 176f
private const val REF_TOP = 35f
private const val ROWS_HALF = 53f
private const val ROW = 62f
private const val PLAY_OFFSET = 86f
private const val KEY_GAP = 49f
private const val SPRITE_MIN = 0.35f

/** Kotak sprite pada kanvas rancangan 340x176 dp (sama dengan pratinjau yang dikunci). */
private val DRIP = RectF(0f, 0f, 172f, 92f)
private val RIPPLE = RectF(196f, 0f, 340f, 62f)
private val SHARD = RectF(160f, 0f, 188f, 28f)
private val PRISM = RectF(0f, 80f, 104f, 176f)
private val SPECTRUM = RectF(48f, 132f, 340f, 176f)
private val BUBBLES = RectF(236f, 54f, 340f, 176f)

/**
 * Skin Liquid Glass: lelehan kaca kiri-atas, tetesan beriak kanan-atas, prisma yang mengurai cahaya ke gelembung.
 * Detail kaca dipanggang sebagai sprite PNG (drawable-nodpi); di sini hanya ditempel. Tanpa blur/animasi.
 * [stage] = area isi widget penuh (dp); null = ukuran ringkas/bubble (tanpa bingkai kaca posisional).
 */
internal class LiquidGlassSkin(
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
        sprite(R.drawable.lg_bg, RectF(0f, 0f, w, h))
        val area = stage
        if (area == null) compact() else full(area)
        c.restore()
    }

    /** Kubah kaca di atas muka tombol Play bubble; [size] diameter dp. */
    fun ornament() {
        // Sprite 64 dp berisi cakram berdiameter 40 dp.
        val side = w * 64f / 40f
        val pad = (w - side) / 2f
        sprite(R.drawable.lg_play, RectF(pad, pad, pad + side, pad + side))
    }

    private fun full(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val upper = min(top / REF_TOP, w / REF_W).coerceIn(0.6f, 1f)
        val lower = ((w / 2f - 62f) / 108f).coerceIn(SPRITE_MIN, 1f)
        val from = 52f * lower
        sprite(R.drawable.lg_spectrum, RectF(from - 4f * lower, h - SPECTRUM.height() * lower, w, h))
        topDecor(upper)
        sprite(R.drawable.lg_prism, RectF(0f, h - PRISM.height() * lower, PRISM.width() * lower, h))
        bubbles(lower)
        plate(RectF(area.left, top, area.left + ROW, top + ROW))
        plate(RectF(area.left + ROW + 6f, top, area.right, top + ROW))
        val x = area.centerX()
        val y = top + PLAY_OFFSET
        key(R.drawable.lg_key, x - KEY_GAP, y, 48f)
        key(R.drawable.lg_key, x + KEY_GAP, y, 48f)
        key(R.drawable.lg_play, x, y, 64f)
    }

    private fun compact() {
        val scale = (min(w / REF_W, h / REF_H) * 1.25f).coerceIn(SPRITE_MIN, 1f)
        topDecor(scale)
        bubbles(scale)
    }

    private fun topDecor(scale: Float) {
        sprite(R.drawable.lg_drip, RectF(0f, 0f, DRIP.width() * scale, DRIP.height() * scale))
        sprite(R.drawable.lg_ripple, RectF(w - RIPPLE.width() * scale, 0f, w, RIPPLE.height() * scale))
        if (w >= 280f) {
            val x = w * SHARD.left / REF_W
            sprite(R.drawable.lg_shard, RectF(x, 0f, x + SHARD.width() * scale, SHARD.height() * scale))
        }
    }

    private fun bubbles(scale: Float) {
        sprite(R.drawable.lg_bubbles, RectF(w - BUBBLES.width() * scale, h - BUBBLES.height() * scale, w, h))
    }

    /** Bibir kaca di sekeliling sampul dan pelat judul; isinya digambar widget di atasnya. */
    private fun plate(box: RectF) {
        val line = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { style = Paint.Style.STROKE }
        val shadow = RectF(box).apply { offset(1f, 2.5f) }
        line.color = 0x59000008
        line.strokeWidth = 4f
        c.drawRoundRect(shadow, 15f, 15f, line)
        val rim = RectF(box).apply { inset(-0.8f, -0.8f) }
        line.strokeWidth = 1.4f
        line.color = 0xFFFFFFFF.toInt()
        line.shader = LinearGradient(
            rim.left, rim.top, rim.right, rim.bottom,
            intArrayOf(0xE6EBF2FF.toInt(), 0x558CA0E6, 0x33788CC8, 0xB36EDCFF.toInt()),
            floatArrayOf(0f, 0.3f, 0.7f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rim, 14.8f, 14.8f, line)
    }

    private fun key(@DrawableRes id: Int, x: Float, y: Float, side: Float) {
        sprite(id, RectF(x - side / 2f, y - side / 2f, x + side / 2f, y + side / 2f))
    }

    private fun sprite(@DrawableRes id: Int, into: RectF) {
        val bitmap = cached(id) ?: return
        c.drawBitmap(bitmap, null, into, paint)
    }

    private fun cached(@DrawableRes id: Int): Bitmap? =
        cache[id] ?: BitmapFactory.decodeResource(res, id)?.also { cache[id] = it }

    private companion object {
        /** Sembilan sprite kecil, didekode sekali per proses. */
        val cache = ConcurrentHashMap<Int, Bitmap>()
    }
}
