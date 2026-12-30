package com.rudi.audioplayer.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import com.rudi.audioplayer.data.SkinPalette
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import kotlin.math.min

/**
 * Wajah skin tema untuk widget dan bubble: latar tenang + BINGKAI khas tiap identitas, digambar SEKALI ke Bitmap.
 * Seluruh gimmick hidup di pita tepi selebar [Frame.t] agar tidak tertutup atau menutupi tombol, sampul, dan teks.
 */
internal object ThemeSkinPainter {
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()
    private const val CORNER_45 = 0.293f

    private class Frame(val c: Canvas, val w: Float, val h: Float, val radius: Float, val skin: SkinPalette) {
        val body = RectF(0f, 0f, w, h)
        val t = (min(w, h) * 0.12f).coerceIn(5f, 7f)
        val mid = t / 2f

        /** Titik tengah pita pada tiap sudut (mengikuti lengkung, termasuk bentuk kapsul). */
        val corners: List<Pair<Float, Float>> = (mid + (radius - mid).coerceAtLeast(0f) * CORNER_45).let { d ->
            listOf(d to d, w - d to d, d to h - d, w - d to h - d)
        }

        /** Posisi x pada sisi lurus atas/bawah; [at] 0..1. */
        fun along(at: Float) = radius + (w - 2f * radius).coerceAtLeast(0f) * at
    }

    /** [w]/[h]/[radius] dalam satuan gambar kanvas (dp). */
    fun paint(canvas: Canvas, w: Float, h: Float, radius: Float, skin: SkinPalette) {
        val frame = Frame(canvas, w, h, radius, skin)
        val clip = Path().apply { addRoundRect(frame.body, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(
            frame.body,
            shaded(
                LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(mix(skin.casing, skin.accent, 0.14f), skin.casing, mix(skin.casing, BLACK, 0.35f)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            )
        )
        when (skin.identity) {
            ThemeIdentity.APPLE -> apple(frame)
            ThemeIdentity.TACTILE -> tactile(frame)
            ThemeIdentity.SKEU_DARK_LITE -> luxury(frame)
            ThemeIdentity.CALM_RETRO -> crt(frame)
            ThemeIdentity.LIQUID_GLASS -> glass(frame)
            ThemeIdentity.AURORA -> aurora(frame)
            ThemeIdentity.SPACE -> space(frame)
            ThemeIdentity.ULTRAMARINE -> brutalist(frame)
            ThemeIdentity.SYNTHWAVE -> neon(frame)
        }
        canvas.restore()
    }

    /** Rangka aluminium + kapsul kamera di bibir atas. */
    private fun apple(f: Frame) {
        metal(f, 0xFFF2F2F7.toInt(), 0xFF6E6E73.toInt())
        ring(f, f.t, alpha(BLACK, 0.7f), 1f)
        val cx = f.w / 2f
        f.c.drawRoundRect(RectF(cx - 15f, 0.8f, cx + 15f, f.t - 0.4f), f.mid, f.mid, fill(BLACK))
        f.c.drawCircle(cx + 9f, f.mid, 1.4f, fill(0xFF2C4A7A.toInt()))
    }

    /** Sasis perangkat keras: empat sekrup dan alur pegangan. */
    private fun tactile(f: Frame) {
        metal(f, 0xFF8A8D93.toInt(), 0xFF26282C.toInt())
        ring(f, f.t, alpha(BLACK, 0.8f), 1.4f)
        for (i in -4..4) {
            val x = f.w / 2f + i * 4f
            f.c.drawLine(x, f.h - f.t + 1f, x, f.h - 1f, stroke(alpha(BLACK, 0.7f), 1.6f))
        }
        f.corners.forEach { (x, y) -> screw(f, x, y) }
    }

    /** Bingkai emas ganda, jahitan, dan permata di keempat sisi. */
    private fun luxury(f: Frame) {
        ring(f, 0f, mix(f.skin.casing, BLACK, 0.5f), f.t * 2f)
        ring(f, 1f, f.skin.accent, 1.4f)
        ring(f, f.t, alpha(f.skin.accent, 0.8f), 0.8f)
        ring(f, f.mid + 0.4f, alpha(f.skin.accent, 0.6f), 0.9f, DashPathEffect(floatArrayOf(4f, 3f), 0f))
        listOf(f.w / 2f to f.mid, f.w / 2f to f.h - f.mid, f.mid to f.h / 2f, f.w - f.mid to f.h / 2f)
            .forEach { (x, y) -> diamond(f, x, y, f.mid + 1f) }
    }

    /** Bezel tabung CRT: lampu daya, celah ventilasi, dan tepi layar menyala. */
    private fun crt(f: Frame) {
        metal(f, 0xFF4A463C.toInt(), 0xFF15130F.toInt())
        ring(f, f.t, alpha(f.skin.accent, 0.75f), 1.2f)
        for (i in 0..6) {
            val x = f.along(0.12f) + i * 3.5f
            f.c.drawLine(x, 1.4f, x, f.t - 1.6f, stroke(BLACK, 1.5f))
        }
        lamp(f, f.along(0.86f), f.h - f.mid, f.skin.accent)
    }

    /** Tabung kaca tebal dengan kilau dan tetesan yang menempel di bibir. */
    private fun glass(f: Frame) {
        ring(f, 0f, alpha(WHITE, 0.2f), f.t * 2f)
        ring(f, 0.8f, alpha(WHITE, 0.75f), 1f)
        ring(f, f.t, alpha(f.skin.accent, 0.6f), 1f)
        f.c.drawLine(f.along(0.08f), 2.4f, f.along(0.42f), 2.4f, stroke(alpha(WHITE, 0.85f), 1.8f))
        listOf(0.68f to f.mid + 0.5f, 0.76f to f.mid - 0.8f, 0.22f to f.h - f.mid).forEachIndexed { i, (at, y) ->
            drop(f, f.along(at), y, f.mid + 0.8f - i * 0.7f)
        }
    }

    /** Lingkar cahaya kutub berputar warna dengan manik-manik terang. */
    private fun aurora(f: Frame) {
        val colors = intArrayOf(0xFF3DFFB0.toInt(), 0xFF3FD6E8.toInt(), 0xFF8B7CFF.toInt(), 0xFFFF6FD8.toInt(), 0xFF3DFFB0.toInt())
        sweep(f, colors, f.t * 2f, 0.4f)
        sweep(f, colors, 3f, 1f)
        for (i in 1..5) {
            lamp(f, f.along(i / 6f), f.mid, colors[i % 4])
            lamp(f, f.along(i / 6f), f.h - f.mid, colors[(i + 2) % 4])
        }
    }

    /** Lintasan orbit sebagai bingkai; planet bercincin dan bulan menumpang di garisnya. */
    private fun space(f: Frame) {
        ring(f, 0f, 0xFF090B22.toInt(), f.t * 2f)
        ring(f, f.mid, alpha(f.skin.accent, 0.85f), 1f)
        ring(f, f.t, alpha(WHITE, 0.2f), 0.7f)
        for (i in 0..11) f.c.drawCircle(f.along(i / 11f), if (i % 2 == 0) 1.6f else f.h - 2f, 0.8f, fill(alpha(WHITE, 0.85f)))
        val px = f.along(0.8f)
        lamp(f, px, f.mid, 0xFFB08CFF.toInt())
        f.c.drawOval(RectF(px - f.t * 1.4f, f.mid - 1.8f, px + f.t * 1.4f, f.mid + 1.8f), stroke(WHITE, 0.9f))
        f.c.drawCircle(f.along(0.18f), f.h - f.mid, f.mid - 0.4f, fill(0xFFD9DCE8.toInt()))
    }

    /** Bingkai putih tebal bersudut keras, pita peringatan, dan baut kotak. */
    private fun brutalist(f: Frame) {
        ring(f, 0f, WHITE, f.t * 2f)
        ring(f, f.t, BLACK, 2.4f)
        f.c.save()
        f.c.clipRect(f.along(0.58f), 0f, f.along(0.9f), f.t)
        var x = f.along(0.58f) - f.t
        while (x < f.along(0.9f)) {
            f.c.drawLine(x, f.t, x + f.t, 0f, stroke(BLACK, 3f))
            x += 7f
        }
        f.c.restore()
        f.corners.forEach { (cx, cy) -> f.c.drawRect(cx - 2.4f, cy - 2.4f, cx + 2.4f, cy + 2.4f, fill(BLACK)) }
    }

    /** Dua tabung neon (merah muda dan sian) dengan sambungan di tengah. */
    private fun neon(f: Frame) {
        val cyan = 0xFF4DF3FF.toInt()
        ring(f, 0f, 0xFF12061F.toInt(), f.t * 2f)
        ring(f, 2f, alpha(f.skin.accent, 0.35f), 4f)
        ring(f, 2f, f.skin.accent, 1.4f)
        ring(f, f.t, alpha(cyan, 0.3f), 3f)
        ring(f, f.t, cyan, 0.9f)
        listOf(f.mid + 0.5f, f.h - f.mid - 0.5f).forEach { y ->
            f.c.drawRect(f.w / 2f - 7f, y - f.mid - 0.5f, f.w / 2f + 7f, y + f.mid + 0.5f, fill(0xFF12061F.toInt()))
            lamp(f, f.w / 2f - 7f, y, f.skin.accent)
            lamp(f, f.w / 2f + 7f, y, cyan)
        }
    }

    private fun ring(f: Frame, inset: Float, color: Int, width: Float, dash: DashPathEffect? = null) {
        val r = (f.radius - inset).coerceAtLeast(2f)
        val paint = stroke(color, width).apply { pathEffect = dash }
        f.c.drawRoundRect(RectF(inset, inset, f.w - inset, f.h - inset), r, r, paint)
    }

    private fun metal(f: Frame, light: Int, dark: Int) {
        val paint = stroke(WHITE, f.t * 2f).apply {
            shader = LinearGradient(0f, 0f, f.w, f.h, intArrayOf(light, dark, light, dark), null, Shader.TileMode.CLAMP)
        }
        f.c.drawRoundRect(f.body, f.radius, f.radius, paint)
    }

    private fun sweep(f: Frame, colors: IntArray, width: Float, strength: Float) {
        val paint = stroke(WHITE, width).apply {
            shader = SweepGradient(f.w / 2f, f.h / 2f, colors, null)
            alpha = (strength * 255f).toInt()
        }
        val inset = if (strength < 1f) 0f else 2f
        val r = (f.radius - inset).coerceAtLeast(2f)
        f.c.drawRoundRect(RectF(inset, inset, f.w - inset, f.h - inset), r, r, paint)
    }

    private fun screw(f: Frame, x: Float, y: Float) {
        val r = f.mid + 0.6f
        f.c.drawCircle(x, y, r, shaded(RadialGradient(x - 1f, y - 1f, r * 1.6f, WHITE, 0xFF4A4D52.toInt(), Shader.TileMode.CLAMP)))
        f.c.drawLine(x - r * 0.65f, y + r * 0.65f, x + r * 0.65f, y - r * 0.65f, stroke(BLACK, 1f))
    }

    private fun diamond(f: Frame, x: Float, y: Float, r: Float) {
        val path = Path().apply {
            moveTo(x, y - r)
            lineTo(x + r * 1.5f, y)
            lineTo(x, y + r)
            lineTo(x - r * 1.5f, y)
            close()
        }
        f.c.drawPath(path, fill(f.skin.accent))
        f.c.drawCircle(x, y, 1f, fill(WHITE))
    }

    private fun lamp(f: Frame, x: Float, y: Float, color: Int) {
        val r = f.t
        f.c.drawCircle(x, y, r, shaded(RadialGradient(x, y, r, alpha(color, 0.8f), alpha(color, 0f), Shader.TileMode.CLAMP)))
        f.c.drawCircle(x, y, f.mid * 0.6f, fill(color))
    }

    private fun drop(f: Frame, x: Float, y: Float, r: Float) {
        f.c.drawCircle(x, y, r, shaded(RadialGradient(x - r * 0.3f, y - r * 0.3f, r * 1.3f, alpha(WHITE, 0.7f), alpha(f.skin.accent, 0.45f), Shader.TileMode.CLAMP)))
        f.c.drawCircle(x - r * 0.35f, y - r * 0.35f, r * 0.25f, fill(WHITE))
    }

    private fun shaded(shader: Shader) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.shader = shader }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun alpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)

    private fun mix(from: Int, to: Int, t: Float): Int {
        fun channel(shift: Int): Int {
            val f = (from ushr shift) and 0xFF
            val g = (to ushr shift) and 0xFF
            return (f + (g - f) * t).toInt() and 0xFF
        }
        return BLACK or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
}
