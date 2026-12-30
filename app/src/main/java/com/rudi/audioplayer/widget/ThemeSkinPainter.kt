package com.rudi.audioplayer.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.rudi.audioplayer.data.SkinPalette
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Wajah skin tema untuk widget dan bubble: gradasi + motif khas tiap identitas, digambar SEKALI ke Bitmap (tanpa animasi,
 * tanpa blur). Motif ditaruh di tepi dengan alfa rendah agar teks tetap terbaca.
 */
internal object ThemeSkinPainter {
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()

    /** [w]/[h]/[radius] dalam satuan gambar kanvas (dp). */
    fun paint(canvas: Canvas, w: Float, h: Float, radius: Float, skin: SkinPalette) {
        val body = RectF(1f, 1f, w - 1f, h - 1f)
        val clip = Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(
            body,
            shaded(
                LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(mix(skin.casing, skin.accent, 0.24f), skin.casing, mix(skin.casing, BLACK, 0.4f)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            )
        )
        glow(canvas, w * 0.92f, 0f, max(w, h) * 0.6f, skin.accent, 0.3f)
        motif(canvas, w, h, skin)
        // Kilau tepi atas: memberi kesan permukaan melengkung.
        canvas.drawRect(
            0f, 0f, w, h * 0.45f,
            shaded(LinearGradient(0f, 0f, 0f, h * 0.45f, alpha(WHITE, 0.11f), alpha(WHITE, 0f), Shader.TileMode.CLAMP))
        )
        canvas.restore()
        canvas.drawRoundRect(
            body, radius, radius,
            stroke(WHITE, 1.4f).apply {
                shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(alpha(skin.accent, 0.95f), alpha(skin.accent, 0.25f), alpha(skin.accent, 0.7f)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
    }

    private fun motif(c: Canvas, w: Float, h: Float, skin: SkinPalette) {
        val a = skin.accent
        when (skin.identity) {
            ThemeIdentity.APPLE -> {
                // Lengkung lensa halus.
                c.drawCircle(w * 0.5f, -w * 0.62f, w * 0.82f, fill(alpha(WHITE, 0.055f)))
                c.drawCircle(w * 0.9f, h * 1.05f, h * 0.55f, stroke(alpha(a, 0.3f), 1f))
                c.drawCircle(w * 0.9f, h * 1.05f, h * 0.38f, stroke(alpha(a, 0.18f), 1f))
            }
            ThemeIdentity.TACTILE -> {
                // Kisi titik timbul (speaker grille).
                var x = w - 44f
                while (x < w - 6f) {
                    var y = h - 30f
                    while (y < h - 6f) {
                        c.drawCircle(x + 0.6f, y + 0.6f, 1.3f, fill(alpha(BLACK, 0.55f)))
                        c.drawCircle(x, y, 1.1f, fill(alpha(a, 0.55f)))
                        y += 6f
                    }
                    x += 6f
                }
                inset(c, w, h, 4f, alpha(WHITE, 0.12f))
                inset(c, w, h, 5f, alpha(BLACK, 0.45f))
            }
            ThemeIdentity.SKEU_DARK_LITE -> {
                // Garis serat diagonal + bingkai emas ganda.
                var x = -h
                while (x < w) {
                    c.drawLine(x, h, x + h, 0f, stroke(alpha(a, 0.07f), 0.8f))
                    x += 7f
                }
                inset(c, w, h, 4f, alpha(a, 0.55f))
                inset(c, w, h, 6.5f, alpha(a, 0.22f))
            }
            ThemeIdentity.CALM_RETRO -> {
                // Kisi osiloskop + garis pindai fosfor + satu jejak sinyal.
                var x = 0f
                while (x < w) {
                    c.drawLine(x, 0f, x, h, stroke(alpha(a, 0.07f), 0.6f))
                    x += 16f
                }
                var y = 0f
                while (y < h) {
                    c.drawLine(0f, y, w, y, stroke(alpha(BLACK, 0.28f), 1f))
                    y += 3f
                }
                wave(c, w, h * 0.86f, h * 0.07f, 0f, stroke(alpha(a, 0.5f), 1.2f))
            }
            ThemeIdentity.LIQUID_GLASS -> {
                bubble(c, w * 0.1f, h * 0.95f, h * 0.5f, a)
                bubble(c, w * 0.82f, h * 0.2f, h * 0.34f, mix(a, WHITE, 0.4f))
                bubble(c, w * 0.66f, h * 0.9f, h * 0.18f, a)
            }
            ThemeIdentity.AURORA -> {
                curtain(c, w, h, 0.28f, 0f, a)
                curtain(c, w, h, 0.5f, 2.1f, 0xFF8B7CFF.toInt())
                curtain(c, w, h, 0.7f, 4.2f, 0xFF3FD6E8.toInt())
                stars(c, w, h * 0.45f, 18)
            }
            ThemeIdentity.SPACE -> {
                glow(c, 0f, h, max(w, h) * 0.55f, 0xFF7A5CFF.toInt(), 0.35f)
                stars(c, w, h, 34)
                val px = w * 0.9f
                val py = h * 0.82f
                val r = min(w, h) * 0.2f
                c.drawCircle(
                    px, py, r,
                    shaded(RadialGradient(px - r * 0.4f, py - r * 0.4f, r * 1.5f, mix(a, BLACK, 0.2f), mix(skin.casing, BLACK, 0.3f), Shader.TileMode.CLAMP))
                )
                c.save()
                c.rotate(-18f, px, py)
                c.drawOval(RectF(px - r * 1.9f, py - r * 0.45f, px + r * 1.9f, py + r * 0.45f), stroke(alpha(a, 0.6f), 1f))
                c.restore()
            }
            ThemeIdentity.ULTRAMARINE -> {
                // Blok keras brutalis dengan bayangan padat.
                block(c, w - 34f, h - 22f, 24f, 14f, alpha(WHITE, 0.55f))
                block(c, w - 56f, h - 16f, 14f, 8f, alpha(a, 0.3f))
                c.drawRect(0f, h - 4f, w, h, fill(alpha(WHITE, 0.7f)))
                inset(c, w, h, 4f, alpha(WHITE, 0.28f))
            }
            ThemeIdentity.SYNTHWAVE -> {
                val horizon = h * 0.72f
                val sunX = w * 0.84f
                val r = h * 0.3f
                c.drawCircle(
                    sunX, horizon - r * 0.4f, r,
                    shaded(LinearGradient(0f, horizon - r * 1.4f, 0f, horizon, alpha(0xFFFFB35C.toInt(), 0.6f), alpha(a, 0.6f), Shader.TileMode.CLAMP))
                )
                var y = horizon - r * 0.7f
                while (y < horizon) {
                    c.drawRect(sunX - r, y, sunX + r, y + 1.6f, fill(skin.casing))
                    y += 5f
                }
                c.drawRect(0f, horizon, w, h, fill(alpha(BLACK, 0.35f)))
                val grid = stroke(alpha(a, 0.4f), 0.8f)
                for (i in -6..6) c.drawLine(w / 2f + i * w * 0.05f, horizon, w / 2f + i * w * 0.16f, h, grid)
                var gy = horizon
                var step = 2f
                while (gy < h) {
                    c.drawLine(0f, gy, w, gy, grid)
                    gy += step
                    step *= 1.6f
                }
            }
        }
    }

    private fun inset(c: Canvas, w: Float, h: Float, by: Float, color: Int) {
        val r = (min(w, h) * 0.22f - by).coerceAtLeast(2f)
        c.drawRoundRect(RectF(by, by, w - by, h - by), r, r, stroke(color, 1f))
    }

    private fun block(c: Canvas, x: Float, y: Float, bw: Float, bh: Float, color: Int) {
        c.drawRect(x + 4f, y + 4f, x + bw + 4f, y + bh + 4f, fill(alpha(BLACK, 0.6f)))
        c.drawRect(x, y, x + bw, y + bh, fill(color))
    }

    private fun bubble(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        c.drawCircle(x, y, r, shaded(RadialGradient(x - r * 0.35f, y - r * 0.35f, r * 1.4f, alpha(color, 0.34f), alpha(color, 0.03f), Shader.TileMode.CLAMP)))
        c.drawCircle(x, y, r, stroke(alpha(WHITE, 0.2f), 0.9f))
        c.drawCircle(x - r * 0.4f, y - r * 0.42f, r * 0.12f, fill(alpha(WHITE, 0.5f)))
    }

    private fun curtain(c: Canvas, w: Float, h: Float, top: Float, phase: Float, color: Int) {
        val path = wavePath(w, h * top, h * 0.14f, phase).apply {
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        c.drawPath(path, shaded(LinearGradient(0f, h * (top - 0.14f), 0f, h * (top + 0.42f), alpha(color, 0.34f), alpha(color, 0f), Shader.TileMode.CLAMP)))
    }

    private fun wave(c: Canvas, w: Float, y: Float, amp: Float, phase: Float, paint: Paint) =
        c.drawPath(wavePath(w, y, amp, phase), paint)

    private fun wavePath(w: Float, y: Float, amp: Float, phase: Float) = Path().apply {
        for (i in 0..32) {
            val t = i / 32f
            val py = y + amp * sin(t * 6.283f + phase)
            if (i == 0) moveTo(0f, py) else lineTo(w * t, py)
        }
    }

    /** Sebaran tetap (benih konstan) agar hasil panggang selalu sama. */
    private fun stars(c: Canvas, w: Float, h: Float, count: Int) {
        var bits = 877
        fun next(): Float {
            bits = bits * 1103515245 + 12345
            return ((bits ushr 16) and 0xFFFF) / 65535f
        }
        repeat(count) {
            c.drawCircle(next() * w, next() * h, 0.4f + next() * 0.8f, fill(alpha(WHITE, 0.2f + next() * 0.5f)))
        }
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, strength: Float) {
        if (r <= 0f) return
        c.drawCircle(x, y, r, shaded(RadialGradient(x, y, r, alpha(color, strength), alpha(color, 0f), Shader.TileMode.CLAMP)))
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
