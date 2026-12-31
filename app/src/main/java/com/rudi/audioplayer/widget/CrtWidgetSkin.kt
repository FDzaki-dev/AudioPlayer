package com.rudi.audioplayer.widget

import com.rudi.audioplayer.util.AppLogger
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import com.rudi.audioplayer.data.SkinPalette
import kotlin.math.max
import kotlin.math.min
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

    /** Jarak kartu dari tepi bitmap; busur kartu sepusat di dalam busur potong sistem. */
    const val SAFE_DP = 2f
    const val SYSTEM_RADIUS_MAX = 28f
    private const val MIN_FIT = 0.6f

    /** Radius kartu (setelah masuk [SAFE_DP]): tak pernah lebih tajam dari potongan widget milik sistem. */
    fun cardRadius(widthDp: Float, heightDp: Float, systemRadiusDp: Float): Float {
        val short = min(widthDp, heightDp)
        val own = (short * 0.24f).coerceIn(14f, 26f)
        val outer = max(own, min(systemRadiusDp, SYSTEM_RADIUS_MAX))
        return (min(outer, short / 2f) - SAFE_DP).coerceAtLeast(0f)
    }

    /** Skala hiasan sudut bawah: 1 bila [room] cukup untuk [need], mengecil bila widget pendek. */
    fun cornerFit(room: Float, need: Float): Float = (room / need).coerceIn(MIN_FIT, 1f)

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

/** Batch 906 — palet dasar widget serta pelukis sampul dan bingkai skin rata; latar bawaan ada di KotaNadaSkin. */
internal object CrtWidgetPainter {
    const val CASING = 0xFF140D2E.toInt()
    const val BEZEL = 0xFF231650.toInt()
    const val GLASS = 0xFF07051A.toInt()
    const val CORE = 0xFFB49CFF.toInt()
    const val BRIGHT = 0xFFF3EFFF.toInt()
    const val SECONDARY = 0xFFB7ABDD.toInt()
    private const val VIOLET = 0xFF7B4DFF.toInt()

    private fun alpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or ((a * 255f).toInt().coerceIn(0, 255) shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun line(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun glow(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        // Cakram rata bertepi keras: separuh jari-jari, seperempat kepekatan.
        canvas.drawCircle(x, y, r * 0.55f, fill(alpha(color, (color ushr 24) / 255f * 0.35f)))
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
        paintSafe(canvas, widthDp.toFloat(), heightDp.toFloat(), stage) { w, h, radius, inner ->
            ThemeSkinPainter.paint(canvas, w, h, radius, skin, res, inner)
        }
        return bitmap
    }

    /**
     * Pengaman kliping rounded widget, dipakai SEMUA bingkai: kartu digambar [CrtFrameGeometry.SAFE_DP] ke dalam
     * dengan radius mengikuti sistem. [stage] tetap menunjuk posisi view yang sama di layar.
     */
    fun paintSafe(
        canvas: Canvas,
        width: Float,
        height: Float,
        stage: RectF?,
        draw: (Float, Float, Float, RectF?) -> Unit
    ) {
        val safe = CrtFrameGeometry.SAFE_DP
        val radius = CrtFrameGeometry.cardRadius(width, height, systemRadiusDp())
        canvas.save()
        canvas.translate(safe, safe)
        draw(width - 2f * safe, height - 2f * safe, radius, stage?.let { RectF(it).apply { offset(-safe, -safe) } })
        canvas.restore()
    }

    private fun systemRadiusDp(): Float {
        val system = Resources.getSystem()
        return try {
            system.getDimension(android.R.dimen.system_app_widget_background_radius) / system.displayMetrics.density
        } catch (e: Resources.NotFoundException) {
            AppLogger.w("WidgetSkin", "Radius sudut widget tak terbaca: ${e.message}")
            CrtFrameGeometry.SYSTEM_RADIUS_MAX
        }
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
