package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.DrawableRes
import java.util.concurrent.ConcurrentHashMap

/** Sprite skin (drawable-nodpi) didekode sekali per proses; dipakai widget dan bubble. */
internal object SkinSprites {
    private val cache = ConcurrentHashMap<Int, Bitmap>()

    fun get(res: Resources, @DrawableRes id: Int): Bitmap? =
        cache[id] ?: BitmapFactory.decodeResource(res, id)?.also { cache[id] = it }
}

/** Tempel sprite [id] ke kotak [into] (dp); dilewati bila gagal didekode. */
internal fun Canvas.sprite(res: Resources, @DrawableRes id: Int, into: RectF, paint: Paint) {
    val bitmap = SkinSprites.get(res, id) ?: return
    drawBitmap(bitmap, null, into, paint)
}
