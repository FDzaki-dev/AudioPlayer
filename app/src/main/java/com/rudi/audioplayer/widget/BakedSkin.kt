package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.RectF
import com.rudi.audioplayer.ui.theme.ThemeIdentity

/** Skin yang memanggang sendiri latar dan muka tombolnya, berikut warna chevron bubble dan ruang emblem judul. */
internal enum class BakedSkin(
    val chevronFace: Int,
    val chevronRing: Int,
    val emblemEndDp: Int,
    val glyph: Int = 0xFFFFFFFF.toInt(),
    /** Glif tombol Play; beda dari [glyph] bila muka Play terang. */
    val mainGlyph: Int = glyph
) {
    KOTA(CrtWidgetPainter.CASING, CrtWidgetPainter.CORE, 52),
    APPLE(0xFF1C1C1E.toInt(), 0xFF0A84FF.toInt(), 52),
    TACTILE(0xFF141E36.toInt(), 0xFF7FA6FF.toInt(), 70),
    QUIET(0xFF160B06.toInt(), 0xFFE2BE6E.toInt(), 60, 0xFFFFE7A8.toInt()),
    PHOSPHOR(0xFF06180E.toInt(), 0xFF5CBE6E.toInt(), 58, 0xFFC9FFBE.toInt(), 0xFF050E08.toInt());

    /** [bubble] true = latar kapsul/lencana bubble, bukan bingkai widget. */
    fun card(canvas: Canvas, w: Float, h: Float, radius: Float, stage: RectF? = null, bubble: Boolean = false) = when (this) {
        KOTA -> KotaNadaSkin(canvas, w, h, radius).card(stage)
        APPLE -> AppleSkin(canvas, w, h, radius).card(stage)
        TACTILE -> TactileSkin(canvas, w, h, radius).card(stage, bubble)
        QUIET -> QuietLuxurySkin(canvas, w, h, radius).card(stage, bubble)
        PHOSPHOR -> PhosphorSkin(canvas, w, h, radius).card(stage, bubble)
    }

    fun key(canvas: Canvas, x: Float, y: Float, r: Float, main: Boolean) {
        val side = x * 2f
        when (this) {
            KOTA -> KotaNadaSkin(canvas, side, side, x).key(x, y, r, main)
            APPLE -> AppleSkin(canvas, side, side, x).key(x, y, r, main)
            TACTILE -> TactileSkin(canvas, side, side, x).key(x, y, r, main)
            QUIET -> QuietLuxurySkin(canvas, side, side, x).key(x, y, r, main)
            PHOSPHOR -> PhosphorSkin(canvas, side, side, x).key(x, y, r, main)
        }
    }

    companion object {
        /** null = tema ini memakai jalur skin rata. [identity] null = bawaan. */
        fun of(identity: ThemeIdentity?): BakedSkin? = when (identity) {
            null -> KOTA
            ThemeIdentity.APPLE -> APPLE
            ThemeIdentity.TACTILE -> TACTILE
            ThemeIdentity.SKEU_DARK_LITE -> QUIET
            ThemeIdentity.CALM_RETRO -> PHOSPHOR
            else -> null
        }
    }
}
