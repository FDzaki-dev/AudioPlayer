package com.rudi.audioplayer.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.rudi.audioplayer.data.SkinPalette
import kotlin.math.PI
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

/**
 * Batch 831 — pelukis widget Aurora Borealis "cosmic violet": langit malam, tirai aurora, bintang, kaca tipis.
 * Nama objek dipertahankan agar kontrak dengan `WidgetUpdater` tidak berubah.
 */
internal object CrtWidgetPainter {
    const val CASING = 0xFF140D2E.toInt()
    const val BEZEL = 0xFF231650.toInt()
    const val GLASS = 0xFF07051A.toInt()
    const val CORE = 0xFFB49CFF.toInt()
    const val BRIGHT = 0xFFF3EFFF.toInt()
    const val DIM = 0xFF4B3D80.toInt()
    const val AMBER = 0xFFD46FC7.toInt()
    const val SECONDARY = 0xFFB7ABDD.toInt()
    private const val VIOLET = 0xFF7B4DFF.toInt()
    private const val TEAL = 0xFF2BC9C9.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    private fun alpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or ((a * 255f).toInt().coerceIn(0, 255) shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun line(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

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
        val radius = (min(w, h) * 0.24f).coerceIn(14f, 26f)
        val body = RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(body, radius, radius, Path.Direction.CW) })
        canvas.drawRect(body, fill(CASING))
        glow(canvas, w * 0.9f, 0f, max(w, h) * 0.7f, alpha(VIOLET, 0.45f))
        glow(canvas, w * 0.05f, h, max(w, h) * 0.55f, alpha(TEAL, 0.22f))
        val energy = if (playing) 1f else 0.6f
        curtain(canvas, w, h, 0.34f, 0.2f, alpha(VIOLET, 0.5f * energy), 0f)
        curtain(canvas, w, h, 0.24f, 0.14f, alpha(TEAL, 0.3f * energy), 1.9f)
        curtain(canvas, w, h, 0.16f, 0.1f, alpha(AMBER, 0.22f * energy), 4.1f)
        rays(canvas, w, h, seed, energy)
        stars(canvas, w, h, seed)
        sparkles(canvas, w, h)
        ridge(canvas, w, h, 0.9f, alpha(BEZEL, 0.75f), 0.6f)
        ridge(canvas, w, h, 0.95f, alpha(GLASS, 0.9f), 2.7f)
        canvas.restore()

        val rim = line(alpha(CORE, 0.6f), 1f)
        canvas.drawRoundRect(body, radius, radius, rim)
        val inner = RectF(body).apply { inset(3.5f, 3.5f) }
        canvas.drawRoundRect(inner, radius - 3.5f, radius - 3.5f, line(alpha(CORE, 0.22f), 0.6f))
        // Semua ukuran berhias: tanpa pelat kepala/kaki, ornamen mengecil ke dalam bantalan tepi.
        header(canvas, w, spec, playing)
        footer(canvas, w, h, spec, playing, seed)
        return bitmap
    }

    private fun glow(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        // Cakram rata bertepi keras: separuh jari-jari, seperempat kepekatan.
        canvas.drawCircle(x, y, r * 0.55f, fill(alpha(color, (color ushr 24) / 255f * 0.35f)))
    }

    /** Satu tirai aurora: tepi atas bergelombang, memudar ke bawah. */
    private fun curtain(canvas: Canvas, w: Float, h: Float, top: Float, swing: Float, color: Int, phase: Float) {
        val path = Path()
        for (i in 0..CURTAIN_STEPS) {
            val t = i.toFloat() / CURTAIN_STEPS
            val y = h * (top + swing * sin(t * 2f * PI.toFloat() + phase))
            if (i == 0) path.moveTo(0f, y) else path.lineTo(w * t, y)
        }
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        canvas.drawPath(path, fill(alpha(color, (color ushr 24) / 255f * 0.35f)))
    }

    private const val CURTAIN_STEPS = 48

    private fun stars(canvas: Canvas, w: Float, h: Float, seed: Int) {
        var bits = seed or 1
        fun next(): Float {
            bits = bits * 1103515245 + 12345
            return ((bits ushr 16) and 0xFFFF) / 65535f
        }
        repeat((w * h / 900f).toInt().coerceIn(8, 60)) {
            canvas.drawCircle(next() * w, next() * h, 0.35f + next() * 0.65f, fill(alpha(WHITE, 0.15f + next() * 0.45f)))
        }
    }

    private fun header(canvas: Canvas, w: Float, spec: CrtFrameGeometry.Spec, playing: Boolean) {
        val textSize = (spec.header * 0.48f).coerceIn(6f, 11f)
        val compact = spec.header <= 0f
        val baseline = spec.padTop / 2f + textSize * 0.36f
        val brand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRIGHT
            this.textSize = textSize
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = 0.32f
        }
        val edge = max(spec.padX + 6f, 16f)
        val branded = w >= 100f
        if (branded) canvas.drawText("SONIX", edge, baseline, brand)
        val midY = baseline - textSize * 0.36f
        val moonX = w - edge - 4f
        val moonR = if (compact) 2.8f else (spec.header * 0.32f).coerceIn(4f, 7f)
        glow(canvas, moonX, midY, moonR * 3f, alpha(if (playing) TEAL else VIOLET, 0.65f))
        val moon = Path().apply { addCircle(moonX, midY, moonR, Path.Direction.CW) }
        val bite = Path().apply { addCircle(moonX - moonR * 0.55f, midY - moonR * 0.3f, moonR * 0.9f, Path.Direction.CW) }
        moon.op(bite, Path.Op.DIFFERENCE)
        canvas.drawPath(moon, fill(BRIGHT))

        val start = edge + if (branded) brand.measureText("SONIX") + 12f else 0f
        val end = moonX - moonR - 14f
        if (end - start < 40f) return
        val points = CONSTELLATION.map { (x, y) -> start + (end - start) * x to midY + y * moonR }
        val thread = line(alpha(CORE, 0.45f), 0.6f)
        for (i in 1 until points.size) {
            canvas.drawLine(points[i - 1].first, points[i - 1].second, points[i].first, points[i].second, thread)
        }
        points.forEach { (x, y) -> sparkle(canvas, x, y, 2.6f, alpha(BRIGHT, 0.9f)) }
    }

    private val CONSTELLATION = listOf(0f to 0.3f, 0.18f to -0.5f, 0.42f to 0.1f, 0.63f to -0.7f, 0.8f to 0.45f, 1f to -0.2f)

    /** Sinar vertikal khas borealis; posisi dan tinggi mengikuti [seed] (judul). */
    private fun rays(canvas: Canvas, w: Float, h: Float, seed: Int, energy: Float) {
        var bits = seed or 1
        var x = 8f
        var i = 0
        while (x < w) {
            bits = bits * 1103515245 + 12345
            val n = ((bits ushr 16) and 0xFF) / 255f
            val top = h * (0.02f + n * 0.3f)
            val bottom = top + h * (0.3f + n * 0.35f)
            val color = when (i % 3) { 0 -> TEAL; 1 -> CORE; else -> AMBER }
            val paint = line(alpha(color, 0.18f * energy), 2f + n * 5f)
            canvas.drawLine(x, top, x - h * 0.06f, bottom, paint)
            x += 9f + n * 12f
            i++
        }
    }

    private fun sparkle(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(x, y - r)
            quadTo(x, y, x + r, y)
            quadTo(x, y, x, y + r)
            quadTo(x, y, x - r, y)
            quadTo(x, y, x, y - r)
            close()
        }
        canvas.drawPath(path, fill(color))
    }

    private fun sparkles(canvas: Canvas, w: Float, h: Float) {
        for ((x, y, r) in SPARKLES) {
            glow(canvas, w * x, h * y, r * 2.2f, alpha(CORE, 0.55f))
            sparkle(canvas, w * x, h * y, r, BRIGHT)
        }
    }

    private val SPARKLES = listOf(Triple(0.62f, 0.12f, 4.5f), Triple(0.24f, 0.84f, 3f), Triple(0.95f, 0.72f, 3.5f))

    /** Siluet pegunungan di dasar widget. */
    private fun ridge(canvas: Canvas, w: Float, h: Float, base: Float, color: Int, phase: Float) {
        val path = Path().apply { moveTo(0f, h) }
        for (i in 0..RIDGE_STEPS) {
            val t = i.toFloat() / RIDGE_STEPS
            val peak = sin(t * 9f + phase) * 0.6f + sin(t * 23f + phase * 2f) * 0.4f
            path.lineTo(w * t, h * (base - 0.07f * peak))
        }
        path.lineTo(w, h)
        path.close()
        canvas.drawPath(path, fill(color))
    }

    private const val RIDGE_STEPS = 40

    /** Batang ekualiser cermin bergradien; rendah saat jeda. */
    private fun footer(canvas: Canvas, w: Float, h: Float, spec: CrtFrameGeometry.Spec, playing: Boolean, seed: Int) {
        val y = h - spec.padBottom / 2f
        val edge = max(spec.padX + 8f, 18f)
        val half = if (spec.footer > 0f) (spec.footer * 0.42f).coerceIn(3f, 10f) else (spec.padBottom * 0.32f).coerceIn(1.2f, 3f)
        val paint = line(CORE, 2.2f)
        var bits = seed or 1
        var x = edge
        while (x <= w - edge) {
            bits = bits * 1103515245 + 12345
            val n = ((bits ushr 16) and 0xFF) / 255f
            val envelope = sin((x - edge) / (w - 2f * edge) * PI.toFloat())
            val len = if (playing) max(0.6f, half * (0.25f + 0.75f * n) * envelope) else 0.6f
            canvas.drawLine(x, y - len, x, y + len, paint)
            x += 5f
        }
    }

    /** Sampul warna asli, sudut lembut, cincin aurora. [source] tidak diubah/di-recycle. */
    fun art(source: Bitmap, ringColor: Int = CORE): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = side.toFloat()
        val radius = s * 0.22f
        val box = RectF(0f, 0f, s, s)
        canvas.drawRoundRect(box, radius, radius, fill(GLASS))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        canvas.drawBitmap(source, Rect(x, y, x + side, y + side), box, paint)
        ring(canvas, s, radius, ringColor)
        return out
    }

    /** Bingkai rata untuk skin tema pilihan. */
    fun flatFrame(
        widthDp: Int,
        heightDp: Int,
        skin: SkinPalette,
        density: Float,
        res: Resources,
        stage: RectF? = null
    ): Bitmap {
        val scale = CrtFrameGeometry.renderScale(widthDp, heightDp, density)
        val bitmap = Bitmap.createBitmap(
            (widthDp * scale).toInt().coerceAtLeast(1),
            (heightDp * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        val radius = (min(widthDp, heightDp) * 0.24f).coerceIn(14f, 26f)
        ThemeSkinPainter.paint(canvas, widthDp.toFloat(), heightDp.toFloat(), radius, skin, res, stage)
        return bitmap
    }

    /** Sampul pengganti rata untuk skin tema pilihan. */
    fun flatNoArt(side: Int, skin: SkinPalette): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = side.toFloat()
        val radius = s * 0.22f
        canvas.drawRoundRect(RectF(0f, 0f, s, s), radius, radius, fill(skin.casing))
        canvas.drawCircle(s / 2f, s / 2f, s * 0.2f, fill(skin.accent))
        ring(canvas, s, radius, skin.accent)
        return out
    }

    /** Pengganti bila lagu tanpa sampul: bulan aurora. */
    fun noSignalArt(side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = side.toFloat()
        val c = s / 2f
        val radius = s * 0.22f
        val box = RectF(0f, 0f, s, s)
        canvas.drawRoundRect(box, radius, radius, fill(BEZEL))
        glow(canvas, c, c, s * 0.46f, alpha(VIOLET, 0.75f))
        canvas.drawCircle(c, c, s * 0.2f, fill(CORE))
        ring(canvas, s, radius)
        return out
    }

    private fun ring(canvas: Canvas, s: Float, radius: Float, color: Int = CORE) {
        val width = s * 0.022f
        val rect = RectF(width / 2f, width / 2f, s - width / 2f, s - width / 2f)
        val paint = line(color, width)
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
}
