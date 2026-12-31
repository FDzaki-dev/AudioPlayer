package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.RectF
import com.rudi.audioplayer.data.SkinPalette
import com.rudi.audioplayer.ui.theme.ThemeIdentity

/**
 * Pemilih skin: satu berkas gambar per identitas tema. Digambar SEKALI ke Bitmap (tanpa animasi, tanpa blur).
 */
internal object ThemeSkinPainter {
    /** [w]/[h]/[radius] dalam satuan gambar kanvas (dp). */
    fun paint(
        canvas: Canvas,
        w: Float,
        h: Float,
        radius: Float,
        skin: SkinPalette,
        res: Resources,
        stage: RectF? = null
    ) {
        when (skin.identity) {
            ThemeIdentity.APPLE -> AppleSkin(canvas, w, h, radius).card(stage)
            ThemeIdentity.TACTILE -> TactileSkin(canvas, w, h, radius).card(stage)
            ThemeIdentity.SKEU_DARK_LITE -> QuietLuxurySkin(canvas, w, h, radius, stage).card()
            ThemeIdentity.CALM_RETRO -> PhosphorSkin(canvas, w, h, radius, stage).card()
            ThemeIdentity.LIQUID_GLASS -> LiquidGlassSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.AURORA -> AuroraSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.SPACE -> SpaceSceneSkin(canvas, w, h, radius, res, stage).card()
            ThemeIdentity.ULTRAMARINE -> KleinSkin(canvas, w, h, radius, stage).card()
            ThemeIdentity.SYNTHWAVE -> SynthwaveSkin(canvas, w, h, radius, stage).card()
        }
    }

    /** Ornamen tombol Play bubble; [size] diameter dalam dp. */
    fun ornament(canvas: Canvas, size: Float, skin: SkinPalette, res: Resources) {
        when (skin.identity) {
            ThemeIdentity.APPLE -> AppleSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.TACTILE -> TactileSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.SKEU_DARK_LITE -> QuietLuxurySkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.CALM_RETRO -> PhosphorSkin(canvas, size, size, size / 2f).ornament()
            ThemeIdentity.LIQUID_GLASS -> LiquidGlassSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.AURORA -> AuroraSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.SPACE -> SpaceSceneSkin(canvas, size, size, size / 2f, res).ornament()
            ThemeIdentity.ULTRAMARINE -> KleinSkin(canvas, size, size, 0f).ornament()
            ThemeIdentity.SYNTHWAVE -> SynthwaveSkin(canvas, size, size, size / 2f).ornament()
        }
    }
}
