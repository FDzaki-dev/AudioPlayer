package com.rudi.audioplayer.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Batch 786 — geometri bingkai CRT widget (murni, diuji JVM). Padding samping tetap = padding XML (kolom judul/marquee tak berubah);
 * sisa TINGGI widget diubah menjadi pelat kepala (merek + lampu + status) dan pelat kaki (ventilasi + VU + kenop) yang ikut membesar.
 */
internal object CrtFrameGeometry {
    enum class Mode(val basePadX: Float, val basePadY: Float, val contentMin: Float) {
        STRIP(8f, 7f, 146f),
        SLIM(8f, 7f, 34f),
        COMPACT(8f, 8f, 44f),
        FULL(10f, 10f, 112f),
        TALL(10f, 10f, 200f)
    }

    const val HEADER_MIN = 12f
    const val HEADER_MAX = 26f
    const val FOOTER_MIN = 10f
    const val FOOTER_MAX = 30f
    const val MAX_PIXELS = 650_000f
    const val MAX_SCALE = 2f

    data class Spec(val padX: Float, val padY: Float, val header: Float, val footer: Float) {
        val padTop: Float get() = padY + header
        val padBottom: Float get() = padY + footer
    }

    /** Semua angka dp. [cornerInset] = jarak aman sudut sistem, [extraContent] = baris tambahan (judul strip). */
    fun compute(mode: Mode, heightDp: Float, cornerInset: Float = 0f, extraContent: Float = 0f): Spec {
        val padX = max(mode.basePadX, cornerInset)
        val padY = max(mode.basePadY, cornerInset)
        val surplus = heightDp - 2f * padY - mode.contentMin - extraContent
        val header = if (surplus >= HEADER_MIN) min(surplus, (surplus * 0.45f).coerceIn(HEADER_MIN, HEADER_MAX)) else 0f
        val rest = surplus - header
        val footer = if (rest >= FOOTER_MIN) min(rest, (surplus * 0.4f).coerceIn(FOOTER_MIN, FOOTER_MAX)) else 0f
        return Spec(padX, padY, header, footer)
    }

    /** Skala px/dp bitmap bingkai: maks [MAX_SCALE] dan luas maks [MAX_PIXELS] (batas memori RemoteViews). */
    fun renderScale(widthDp: Int, heightDp: Int, density: Float): Float =
        min(min(density, MAX_SCALE), sqrt(MAX_PIXELS / (widthDp.coerceAtLeast(1) * heightDp.coerceAtLeast(1))))
}

/** Batch 786 — pelukis widget bertema Phosphor CRT. Nilai warna = token `ui/theme/Color.kt` (dijaga tes). */
internal object CrtWidgetPainter {
    const val CASING = 0xFF181D1B.toInt()
    const val BEZEL = 0xFF111514.toInt()
    const val GLASS = 0xFF080C0A.toInt()
    const val CORE = 0xFF84BCA2.toInt()
    const val BRIGHT = 0xFFB8DFCD.toInt()
    const val DIM = 0xFF3E594E.toInt()
    const val AMBER = 0xFFC99A63.toInt()
    const val SECONDARY = 0xFF6C9985.toInt()

    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    private fun alpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or ((a * 255f).toInt().coerceIn(0, 255) shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun line(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun shaded(shader: Shader) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }

    /** Bingkai lengkap seukuran widget. Semua koordinat dalam dp (kanvas diskalakan). */
    fun frame(widthDp: Int, heightDp: Int, spec: CrtFrameGeometry.Spec, playing: Boolean, seed: Int, density: Float): Bitmap {
        val scale = CrtFrameGeometry.renderScale(widthDp, heightDp, density)
        val bitmap = Bitmap.createBitmap(
            (widthDp * scale).toInt().coerceAtLeast(1),
            (heightDp * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        val w = widthDp.toFloat()
        val h = heightDp.toFloat()
        val radius = (min(w, h) * 0.2f).coerceIn(9f, 16f)
        val screen = RectF(spec.padX - 2.5f, spec.padTop - 2.5f, w - spec.padX + 2.5f, h - spec.padBottom + 2.5f)

        casing(canvas, w, h, radius)
        if (screen.width() > 8f && screen.height() > 8f) screen(canvas, screen, (radius - 4f).coerceAtLeast(5f))
        if (w >= 60f && h >= 54f) screws(canvas, w, h, radius)
        if (spec.header > 0f) header(canvas, w, spec, playing)
        if (spec.footer > 0f) footer(canvas, w, h, spec, playing, seed)
        return bitmap
    }

    private fun casing(canvas: Canvas, w: Float, h: Float, radius: Float) {
        val body = RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f)
        val gradient = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF2C3632.toInt(), CASING, 0xFF0D100F.toInt()),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(body, radius, radius, shaded(gradient))
        val brush = line(alpha(WHITE, 0.035f), 0.5f)
        var y = 3f
        while (y < h - 3f) {
            canvas.drawLine(3f, y, w - 3f, y, brush)
            y += 3f
        }
        canvas.drawRoundRect(body, radius, radius, line(0xFF050706.toInt(), 1f))
        val inner = RectF(1.6f, 1.6f, w - 1.6f, h - 1.6f)
        val bevel = line(WHITE, 0.8f).apply {
            shader = LinearGradient(0f, 0f, w, h, alpha(BRIGHT, 0.45f), alpha(BLACK, 0.6f), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(inner, radius - 1f, radius - 1f, bevel)
    }

    private fun screen(canvas: Canvas, screen: RectF, radius: Float) {
        val lip = RectF(screen).apply { inset(-2f, -2f) }
        canvas.drawRoundRect(lip, radius + 2f, radius + 2f, fill(BEZEL))
        val rim = line(WHITE, 1f).apply {
            shader = LinearGradient(
                0f, lip.top, 0f, lip.bottom, alpha(BLACK, 0.8f), alpha(CORE, 0.35f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(lip, radius + 2f, radius + 2f, rim)

        val glowRadius = max(screen.width(), screen.height()) * 0.65f
        canvas.drawRoundRect(
            screen, radius, radius,
            shaded(RadialGradient(screen.centerX(), screen.centerY(), glowRadius, 0xFF13231C.toInt(), GLASS, Shader.TileMode.CLAMP))
        )
        val clip = Path().apply { addRoundRect(screen, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        grid(canvas, screen)
        trace(canvas, screen)
        val scan = fill(alpha(BLACK, 0.28f))
        var y = screen.top
        while (y < screen.bottom) {
            canvas.drawRect(screen.left, y, screen.right, y + 0.8f, scan)
            y += 2.4f
        }
        canvas.drawRoundRect(
            screen, radius, radius,
            shaded(
                RadialGradient(
                    screen.centerX(), screen.centerY(), glowRadius,
                    intArrayOf(alpha(BLACK, 0f), alpha(BLACK, 0f), alpha(BLACK, 0.6f)),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
                )
            )
        )
        canvas.drawRect(
            screen,
            shaded(
                LinearGradient(
                    screen.left, screen.top, screen.left + screen.width() * 0.45f, screen.top + screen.height() * 0.7f,
                    alpha(WHITE, 0.09f), alpha(WHITE, 0f), Shader.TileMode.CLAMP
                )
            )
        )
        canvas.restore()
        brackets(canvas, screen)
    }

    private fun grid(canvas: Canvas, screen: RectF) {
        val minor = line(alpha(DIM, 0.32f), 0.5f)
        val axis = line(alpha(DIM, 0.75f), 0.7f)
        var x = screen.centerX() % GRID_STEP
        while (x < screen.right) {
            canvas.drawLine(x, screen.top, x, screen.bottom, minor)
            x += GRID_STEP
        }
        var y = screen.centerY() % GRID_STEP
        while (y < screen.bottom) {
            canvas.drawLine(screen.left, y, screen.right, y, minor)
            y += GRID_STEP
        }
        canvas.drawLine(screen.left, screen.centerY(), screen.right, screen.centerY(), axis)
        canvas.drawLine(screen.centerX(), screen.top, screen.centerX(), screen.bottom, axis)
        var tick = screen.centerX() % TICK_STEP
        while (tick < screen.right) {
            canvas.drawLine(tick, screen.centerY() - 1.8f, tick, screen.centerY() + 1.8f, axis)
            tick += TICK_STEP
        }
    }

    private const val GRID_STEP = 14f
    private const val TICK_STEP = 3.5f

    private fun trace(canvas: Canvas, screen: RectF) {
        val center = screen.bottom - screen.height() * 0.16f
        val amplitude = min(screen.height() * 0.09f, 14f)
        val path = Path()
        for (i in 0..TRACE_SEGMENTS) {
            val t = i.toFloat() / TRACE_SEGMENTS
            val wave = sin(t * 2f * PI.toFloat() * 4f) * 0.7f + sin(t * 2f * PI.toFloat() * 11f) * 0.3f
            val y = center - wave * sin(t * PI.toFloat()) * amplitude
            val x = screen.left + screen.width() * t
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, line(alpha(CORE, 0.18f), 4f))
        canvas.drawPath(path, line(alpha(CORE, 0.6f), 0.9f))
    }

    private const val TRACE_SEGMENTS = 96

    private fun brackets(canvas: Canvas, screen: RectF) {
        val paint = line(alpha(CORE, 0.8f), 1f)
        val len = min(8f, min(screen.width(), screen.height()) / 4f)
        val box = RectF(screen).apply { inset(1.2f, 1.2f) }
        for (sx in intArrayOf(1, -1)) {
            for (sy in intArrayOf(1, -1)) {
                val x = if (sx > 0) box.left else box.right
                val y = if (sy > 0) box.top else box.bottom
                canvas.drawLine(x, y + sy * 3f, x, y + sy * len, paint)
                canvas.drawLine(x + sx * 3f, y, x + sx * len, y, paint)
            }
        }
    }

    private fun screws(canvas: Canvas, w: Float, h: Float, radius: Float) {
        val r = 1.9f
        val offset = radius - (radius - r - 0.9f) / SQRT_2
        for (x in floatArrayOf(offset, w - offset)) {
            for (y in floatArrayOf(offset, h - offset)) {
                canvas.drawCircle(x, y, r + 0.6f, fill(0xFF050706.toInt()))
                canvas.drawCircle(x, y, r, shaded(LinearGradient(x - r, y - r, x + r, y + r, 0xFF7C8B84.toInt(), 0xFF252C29.toInt(), Shader.TileMode.CLAMP)))
                val slot = line(0xFF0A0D0C.toInt(), 0.6f)
                canvas.drawLine(x - r * 0.6f, y - r * 0.6f, x + r * 0.6f, y + r * 0.6f, slot)
                canvas.drawLine(x - r * 0.6f, y + r * 0.6f, x + r * 0.6f, y - r * 0.6f, slot)
            }
        }
    }

    private const val SQRT_2 = 1.4142135f

    private fun led(canvas: Canvas, x: Float, y: Float, r: Float, on: Boolean) {
        val color = if (on) AMBER else DIM
        if (on) {
            canvas.drawCircle(x, y, r * 3f, shaded(RadialGradient(x, y, r * 3f, alpha(AMBER, 0.6f), alpha(AMBER, 0f), Shader.TileMode.CLAMP)))
        }
        canvas.drawCircle(x, y, r + 0.8f, fill(0xFF050706.toInt()))
        canvas.drawCircle(x, y, r, fill(color))
        canvas.drawCircle(x - r * 0.3f, y - r * 0.3f, r * 0.3f, fill(alpha(WHITE, 0.7f)))
    }

    private fun header(canvas: Canvas, w: Float, spec: CrtFrameGeometry.Spec, playing: Boolean) {
        val centerY = (spec.padTop - 2.5f - 2f) / 2f + 1f
        val textSize = (spec.header * 0.5f).coerceIn(7f, 11f)
        val ledX = max(spec.padX + 3f, 15f)
        if (w < 100f) {
            led(canvas, w / 2f, centerY, 2.5f, playing)
            return
        }
        led(canvas, ledX, centerY, 2.5f, playing)
        val brand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRIGHT
            this.textSize = textSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.18f
            setShadowLayer(3f, 0f, 0f, alpha(CORE, 0.8f))
        }
        val baseline = centerY + textSize * 0.36f
        val brandText = if (w >= 220f) "SONIX CRT-01" else "SONIX"
        val brandStart = ledX + 8f
        canvas.drawText(brandText, brandStart, baseline, brand)
        if (w < 160f) return
        val status = Paint(brand).apply {
            color = if (playing) AMBER else SECONDARY
            textAlign = Paint.Align.RIGHT
            this.textSize = textSize * 0.9f
        }
        val statusText = if (playing) "\u25B6 PLAY" else "\u25A0 STANDBY"
        val statusEnd = w - max(spec.padX + 2f, 13f)
        canvas.drawText(statusText, statusEnd, baseline, status)
        val ventStart = brandStart + brand.measureText(brandText) + 6f
        val ventEnd = statusEnd - status.measureText(statusText) - 6f
        var y = centerY - 3f
        while (ventEnd - ventStart > 10f && y <= centerY + 3f) {
            canvas.drawLine(ventStart, y, ventEnd, y, line(0xFF060908.toInt(), 1.3f))
            canvas.drawLine(ventStart, y + 1f, ventEnd, y + 1f, line(alpha(WHITE, 0.09f), 0.6f))
            y += 3f
        }
    }

    private fun footer(canvas: Canvas, w: Float, h: Float, spec: CrtFrameGeometry.Spec, playing: Boolean, seed: Int) {
        val top = h - spec.padBottom + 2.5f + 2.5f
        val bottom = h - 3.5f
        if (bottom - top < 5f) return
        val centerY = (top + bottom) / 2f
        val half = min((bottom - top) / 2f, 9f)
        val left = max(spec.padX + 4f, 15f)
        val right = w - left
        if (right - left < 12f) return
        val withKnobs = w >= 150f && half >= 4.5f
        val knobR = half.coerceAtMost(8f)
        val knobSpace = if (withKnobs) knobR * 4f + 10f else 0f
        val ventWidth = if (w >= 100f) min((right - left) * 0.28f, 70f) else right - left

        var x = left
        while (x <= left + ventWidth) {
            canvas.drawLine(x, centerY - half * 0.75f, x, centerY + half * 0.75f, line(0xFF050807.toInt(), 2f))
            canvas.drawLine(x + 1.3f, centerY - half * 0.75f, x + 1.3f, centerY + half * 0.75f, line(alpha(WHITE, 0.1f), 0.6f))
            x += 5f
        }
        if (w >= 100f) meter(canvas, RectF(left + ventWidth + 8f, centerY - half, right - knobSpace, centerY + half), playing, seed)
        if (withKnobs) {
            knob(canvas, right - knobR, centerY, knobR, 0.8f + seed.mod(7) * 0.2f)
            knob(canvas, right - knobR * 3f - 6f, centerY, knobR, -0.9f + seed.mod(5) * 0.3f)
        }
    }

    /** VU meter statis: tinggi batang dari [seed] (judul) sehingga berbeda tiap lagu; jeda = batang rendah. */
    private fun meter(canvas: Canvas, box: RectF, playing: Boolean, seed: Int) {
        if (box.width() < 16f || box.height() < 6f) return
        canvas.drawRoundRect(box, 2f, 2f, fill(GLASS))
        canvas.drawRoundRect(box, 2f, 2f, line(DIM, 0.7f))
        val count = ((box.width() - 4f) / 4f).toInt()
        var bits = seed or 1
        for (i in 0 until count) {
            bits = bits * 1103515245 + 12345
            val level = if (playing) 0.25f + ((bits ushr 16) and 0xFF) / 340f else 0.15f
            val x = box.left + 2f + i * 4f
            val barTop = box.bottom - 1.5f - (box.height() - 3f) * level
            canvas.drawRect(x, barTop, x + 2.6f, box.bottom - 1.5f, fill(if (level > 0.78f) AMBER else alpha(CORE, 0.9f)))
        }
    }

    private fun knob(canvas: Canvas, x: Float, y: Float, r: Float, angle: Float) {
        canvas.drawCircle(x, y + 0.8f, r, fill(alpha(BLACK, 0.7f)))
        canvas.drawCircle(x, y, r, shaded(LinearGradient(x - r, y - r, x + r, y + r, 0xFF55635D.toInt(), BEZEL, Shader.TileMode.CLAMP)))
        canvas.drawCircle(x, y, r * 0.68f, fill(CASING))
        canvas.drawCircle(x, y, r * 0.68f, line(alpha(CORE, 0.5f), 0.6f))
        canvas.drawLine(x, y, x + sin(angle) * r * 0.65f, y - cos(angle) * r * 0.65f, line(AMBER, 1.2f))
    }

    /** Sampul duotone fosfor + garis pindai + bingkai tabung. [source] tidak diubah/di-recycle. */
    fun art(source: Bitmap): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = side.toFloat()
        val radius = s * 0.14f
        val box = RectF(0f, 0f, s, s)
        canvas.drawRoundRect(box, radius, radius, fill(GLASS))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(duotone())
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        canvas.drawBitmap(source, Rect(x, y, x + side, y + side), box, paint)
        tube(canvas, s, radius)
        return out
    }

    /** Luminansi sampul dipetakan ke ramp kaca -> fosfor terang. */
    private fun duotone(): ColorMatrix {
        val from = intArrayOf((GLASS shr 16) and 0xFF, (GLASS shr 8) and 0xFF, GLASS and 0xFF)
        val to = intArrayOf((BRIGHT shr 16) and 0xFF, (BRIGHT shr 8) and 0xFF, BRIGHT and 0xFF)
        val m = FloatArray(20)
        for (row in 0 until 3) {
            val k = (to[row] - from[row]) / 255f
            m[row * 5] = k * 0.299f
            m[row * 5 + 1] = k * 0.587f
            m[row * 5 + 2] = k * 0.114f
            m[row * 5 + 4] = from[row].toFloat()
        }
        m[18] = 1f
        return ColorMatrix(m)
    }

    /** Pengganti bila lagu tanpa sampul: gulungan pita. */
    fun noSignalArt(side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = side.toFloat()
        val c = s / 2f
        val radius = s * 0.14f
        canvas.drawRoundRect(RectF(0f, 0f, s, s), radius, radius, fill(GLASS))
        canvas.drawCircle(c, c, s * 0.34f, line(alpha(CORE, 0.85f), s * 0.03f))
        canvas.drawCircle(c, c, s * 0.26f, line(DIM, s * 0.012f))
        canvas.drawCircle(c, c, s * 0.11f, line(CORE, s * 0.025f))
        for (i in 0 until 3) {
            val angle = i * 2f * PI.toFloat() / 3f
            canvas.drawLine(
                c + sin(angle) * s * 0.11f, c - cos(angle) * s * 0.11f,
                c + sin(angle) * s * 0.26f, c - cos(angle) * s * 0.26f,
                line(CORE, s * 0.03f)
            )
        }
        canvas.drawCircle(c, c, s * 0.035f, fill(AMBER))
        tube(canvas, s, radius)
        return out
    }

    private fun tube(canvas: Canvas, s: Float, radius: Float) {
        val scan = fill(alpha(BLACK, 0.3f)).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
        val step = (s / 40f).coerceAtLeast(3f)
        var y = 0f
        while (y < s) {
            canvas.drawRect(0f, y, s, y + step * 0.35f, scan)
            y += step
        }
        val outer = s * 0.05f
        val frame = RectF(outer / 2f, outer / 2f, s - outer / 2f, s - outer / 2f)
        canvas.drawRoundRect(frame, radius, radius, line(BEZEL, outer))
        val glow = RectF(frame).apply { inset(outer * 0.6f, outer * 0.6f) }
        canvas.drawRoundRect(glow, radius * 0.8f, radius * 0.8f, line(alpha(CORE, 0.85f), s * 0.014f))
    }
}
