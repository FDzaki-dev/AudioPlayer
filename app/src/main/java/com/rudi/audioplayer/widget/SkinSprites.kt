package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import java.util.concurrent.ConcurrentHashMap

/** Sprite skin (drawable-nodpi) didekode sekali per proses; dipakai widget dan bubble. */
internal object SkinSprites {
    private val cache = ConcurrentHashMap<Int, Bitmap>()

    fun get(res: Resources, @DrawableRes id: Int): Bitmap? =
        cache[id] ?: BitmapFactory.decodeResource(res, id)?.also { cache[id] = it }
}
