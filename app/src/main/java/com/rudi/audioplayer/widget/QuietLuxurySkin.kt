package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Muka tombol Play tema ini pada layout ringkas. */
internal const val QUIET_PLAY_FACE = 0xFF8E2F48.toInt()

private const val INK = 0xFF2A1408.toInt()
private const val CREAM = 0xFFFFE7A8.toInt()
private const val PALE_GOLD = 0xFFFFF1C4.toInt()
private const val GLINT_GOLD = 0xFFF2C65A.toInt()
private const val VINYL = 0xFF0C0806.toInt()
private const val RUBY = 0xFF8E2F48.toInt()

/** Ukuran acuan pratinjau: widget 316x150 (area isi 10..306, baris atas y=22), bubble 232x62. */
private const val DESIGN_LEFT = 10f
private const val DESIGN_RIGHT = 306f
private const val DESIGN_CENTER = 158f
/** Batas atas hiasan bawah dan batas bawahnya pada ukuran acuan. */
private const val ROWS_TOP_DESIGN = 86f
private const val CORNER_BOTTOM = 150f
private const val DESIGN_TOP = 22f
private const val DESIGN_BUBBLE_W = 232f
private const val DESIGN_BUBBLE_H = 62f
private const val ROWS_HALF = 53f
private const val FULL_STAGE_MIN = 270f
private const val BADGE_MAX = 56f
private const val SEAL_TEETH = 14

/** Kilauan bubble: (x, y, jari-jari) pada ukuran acuan 232x62, di atas palung tombol (y < 13). */
private val GLINTS = listOf(
    Triple(96f, 6.5f, 4.6f),
    Triple(110f, 4.5f, 2.4f),
    Triple(123f, 7f, 3.6f),
    Triple(140f, 5.5f, 4.8f),
    Triple(155f, 8f, 2.6f)
)
private val DUST = listOf(103f to 9.5f, 116f to 9f, 131f to 3.5f, 149f to 3.5f, 162f to 5f)

/** Batas atas/bawah tiap senar harpa, dari senar terpendek di kiri. */
private val STRING_TOP = floatArrayOf(38f, 41f, 43.5f, 45f, 45.5f, 45f, 43f, 39.5f, 35.5f)
private val STRING_BOTTOM = floatArrayOf(43f, 47.5f, 52f, 56.5f, 61f, 66f, 71f, 74f, 72f)

/**
 * Skin Quiet Luxury "Piringan Walnut": kayu walnut, inlay dan pelat emas, piringan hitam, kenop 33/45,
 * serta harpa emas yang tertanam di pelat judul. Digambar sekali ke Bitmap; semua hiasan diam.
 */
internal class QuietLuxurySkin(private val c: Canvas, private val w: Float, private val h: Float, private val radius: Float) {

    fun card(stage: RectF? = null, bubble: Boolean = false) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        walnut()
        if (stage != null) furnish(stage) else if (bubble && w > BADGE_MAX) furnishBubble()
        c.restore()
        val badge = w <= BADGE_MAX
        val width = if (badge) 2.4f else 2f
        val inset = width / 2f
        c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), radius, radius, goldStroke(0f, 0f, w, h, width))
    }

    /** Mahkota kecil di tepi atas tombol Play bubble. */
    fun ornament() {
        val crown = Path().apply {
            moveTo(w * 0.36f, h * 0.2f)
            lineTo(w * 0.36f, h * 0.07f)
            lineTo(w * 0.44f, h * 0.13f)
            lineTo(w * 0.5f, h * 0.04f)
            lineTo(w * 0.56f, h * 0.13f)
            lineTo(w * 0.64f, h * 0.07f)
            lineTo(w * 0.64f, h * 0.2f)
            close()
        }
        c.drawPath(crown, gold(0f, 0f, w, h))
    }

    /** Muka tombol; glif digambar terpisah. */
    fun key(x: Float, y: Float, r: Float, main: Boolean) {
        disc(x, y, r, gold(x - r, y - r, x + r, y + r))
        val face = if (main) linear(x, y - r, x, y + r, 0xFFB84A66.toInt(), RUBY, 0xFF4E1324.toInt())
        else linear(x, y - r, x, y + r, 0xFF3A2416.toInt(), 0xFF160B06.toInt())
        c.drawCircle(x, y, r - 2.2f, face)
    }

    private fun walnut() {
        c.drawRect(0f, 0f, w, h, linear(0f, 0f, w, h, 0xFF5A3420.toInt(), 0xFF3A1F12.toInt(), 0xFF1E0F09.toInt()))
        for (i in 0 until 26) {
            val y = i * h / 24f
            val grain = Path().apply {
                moveTo(0f, y)
                cubicTo(
                    w * 0.3f, y + 7f * sin(i.toFloat()), w * 0.62f, y - 9f * cos(i * 1.7f),
                    w, y + 4f * sin(i * 2.3f)
                )
            }
            val color = if (i % 3 != 0) rgba(20, 8, 3, 0.35f) else rgba(214, 150, 90, 0.16f)
            c.drawPath(grain, stroke(color, 0.6f + (i % 4) * 0.4f))
        }
    }

    private fun furnish(area: RectF) {
        val top = area.centerY() - ROWS_HALF
        val dy = top - DESIGN_TOP
        val full = area.width() >= FULL_STAGE_MIN
        shifted(area.centerX() - DESIGN_CENTER, dy) { bay(RectF(84f, 88f, 232f, 130f), 21f) }
        val title = RectF(area.left + 68f, top, area.right, top + 62f)
        c.drawRoundRect(title, 14f, 14f, fill(rgba(22, 9, 6, 0.92f)))
        c.drawRoundRect(title, 14f, 14f, goldStroke(title.left, title.top, title.right, title.bottom, 1.2f))
        shifted(area.left - DESIGN_LEFT, dy) {
            ribbons()
            waxSeal(40f, 11.5f, 9f)
            if (full) fitted(dy, DESIGN_LEFT, CORNER_BOTTOM) { knobs() }
        }
        shifted(area.right - DESIGN_RIGHT, dy) {
            harp()
            if (full) {
                fitted(dy, DESIGN_RIGHT, CORNER_BOTTOM) { turntable() }
                inlay(132f, 296f, 11.5f)
            }
        }
    }

    private fun furnishBubble() {
        shifted(0f, (h - DESIGN_BUBBLE_H) / 2f) {
            bay(RectF(52f, 13f, 182f, 49f), 18f)
            glints()
            waxSeal(82f, 6.4f, 6.2f)
            inlay(62f, 188f, 55.5f)
        }
        shifted(w - DESIGN_BUBBLE_W, (h - DESIGN_BUBBLE_H) / 2f) {
            disc(200f, 12f, 7f, gold(193f, 5f, 207f, 19f))
            c.drawCircle(200f, 12f, 5.6f, fill(VINYL))
            c.drawCircle(200f, 12f, 3.8f, stroke(rgba(255, 231, 168, 0.3f), 0.5f))
            c.drawCircle(200f, 12f, 2f, fill(RUBY))
        }
    }

    /** Gambar hiasan bawah dengan skala yang menjaganya di dalam kartu; porosnya ([pivotX], tepi atas baris tombol). */
    private inline fun fitted(dy: Float, pivotX: Float, bottom: Float, draw: () -> Unit) {
        val fit = CrtFrameGeometry.cornerFit(h - dy - ROWS_TOP_DESIGN, bottom - ROWS_TOP_DESIGN)
        c.save()
        c.scale(fit, fit, pivotX, ROWS_TOP_DESIGN)
        draw()
        c.restore()
    }

    private inline fun shifted(dx: Float, dy: Float, draw: () -> Unit) {
        c.save()
        c.translate(dx, dy)
        draw()
        c.restore()
    }

    private fun bay(box: RectF, corner: Float) {
        c.drawRoundRect(box, corner, corner, fill(rgba(8, 2, 1, 0.55f)))
        c.drawRoundRect(box, corner, corner, goldStroke(box.left, box.top, box.right, box.bottom, 0.8f))
    }

    /** Segel lilin marun bergerigi dengan cincin emas dan bintang (pratinjau P2 "Segel Marun"). */
    private fun waxSeal(x: Float, y: Float, r: Float) {
        val wax = Path()
        for (i in 0 until SEAL_TEETH) {
            val from = i * 2.0 * PI / SEAL_TEETH
            val mid = (i + 0.5) * 2.0 * PI / SEAL_TEETH
            val to = (i + 1) * 2.0 * PI / SEAL_TEETH
            if (i == 0) wax.moveTo(x + r * 0.9f * cos(from).toFloat(), y + r * 0.9f * sin(from).toFloat())
            wax.quadTo(
                x + r * 1.12f * cos(mid).toFloat(), y + r * 1.12f * sin(mid).toFloat(),
                x + r * 0.9f * cos(to).toFloat(), y + r * 0.9f * sin(to).toFloat()
            )
        }
        wax.close()
        c.drawCircle(x, y + r * 0.16f, r, fill(rgba(0, 0, 0, 0.45f)))
        c.drawPath(wax, linear(x - r, y - r, x + r, y + r, 0xFFB84A66.toInt(), RUBY, 0xFF5A172A.toInt()))
        val ring = r * 0.6f
        c.drawCircle(x, y, ring, goldStroke(x - ring, y - ring, x + ring, y + ring, r * 0.13f))
        sparkle(x, y, r * 0.42f)
    }

    /** Dua pita emas bergelombang berujung ekor walet; hanya widget. */
    private fun ribbons() {
        val upper = Path().apply {
            moveTo(46f, 7.5f)
            cubicTo(62f, 4.5f, 78f, 11f, 94f, 9.6f)
            cubicTo(104f, 8.8f, 110f, 7f, 118f, 7f)
            lineTo(113f, 9.6f)
            lineTo(118f, 12f)
            cubicTo(106f, 12f, 96f, 15f, 80f, 13.8f)
            cubicTo(66f, 12.6f, 58f, 9.6f, 46f, 11.6f)
            close()
        }
        val lower = Path().apply {
            moveTo(46f, 12.4f)
            cubicTo(60f, 10.6f, 70f, 17f, 84f, 15.8f)
            cubicTo(90f, 15.2f, 93f, 14f, 98f, 14f)
            lineTo(93f, 16.4f)
            lineTo(98f, 19f)
            cubicTo(88f, 19f, 82f, 21f, 72f, 19.6f)
            cubicTo(62f, 18.2f, 56f, 15f, 46f, 16.4f)
            close()
        }
        listOf(upper, lower).forEach { ribbon ->
            c.drawPath(ribbon, gold(46f, 4f, 118f, 21f))
            c.drawPath(ribbon, stroke(rgba(74, 46, 10, 0.7f), 0.45f))
        }
    }

    /** Kilauan emas diam di bubble, menempati bekas tempat pita. */
    private fun glints() {
        GLINTS.forEach { (x, y, r) ->
            val reach = r * 1.5f
            val glow = fill(Color.WHITE).apply {
                shader = RadialGradient(
                    x, y, reach, rgba(255, 206, 96, 0.42f), rgba(255, 206, 96, 0f), Shader.TileMode.CLAMP
                )
            }
            c.drawCircle(x, y, reach, glow)
            sparkle(x, y, r, GLINT_GOLD)
            sparkle(x, y, r * 0.45f)
        }
        DUST.forEach { (x, y) -> c.drawCircle(x, y, 0.7f, fill(GLINT_GOLD)) }
    }

    /** Dua garis inlay emas dengan satu belah ketupat di luar titik tengah. */
    private fun inlay(from: Float, to: Float, y: Float) {
        val mark = from + (to - from) * 0.68f
        val line = goldStroke(from, 0f, to, 0f, 1.1f)
        floatArrayOf(-2f, 2f).forEachIndexed { i, offset ->
            c.drawLine(from + i * 14f, y + offset, mark - 7f, y + offset, line)
            c.drawLine(mark + 7f, y + offset, to - i * 8f, y + offset, line)
        }
        val diamond = Path().apply {
            moveTo(mark, y - 4.5f)
            lineTo(mark + 4.5f, y)
            lineTo(mark, y + 4.5f)
            lineTo(mark - 4.5f, y)
            close()
        }
        c.drawPath(diamond, fill(CREAM))
    }

    private fun turntable() {
        val x = 270f
        val y = 116f
        disc(x, y, 30f, gold(x - 30f, y - 30f, x + 30f, y + 30f))
        c.drawCircle(x, y, 27f, fill(VINYL))
        var groove = 25f
        while (groove > 11f) {
            c.drawCircle(x, y, groove, stroke(rgba(255, 231, 168, 0.16f), 0.5f))
            groove -= 2.6f
        }
        val shine = stroke(rgba(255, 255, 255, 0.35f), 3f)
        c.drawArc(RectF(x - 22f, y - 22f, x + 22f, y + 22f), 206f, 40f, false, shine)
        c.drawCircle(x, y, 9f, fill(RUBY))
        c.drawCircle(x, y, 1.8f, fill(CREAM))
        disc(303f, 96f, 5.5f, gold(297f, 90f, 309f, 102f))
        val arm = Path().apply {
            moveTo(303f, 96f)
            lineTo(299f, 118f)
            lineTo(287f, 126f)
        }
        c.drawPath(arm, goldStroke(280f, 90f, 305f, 130f, 2.4f))
        c.save()
        c.translate(286f, 127f)
        c.rotate(34.4f)
        c.drawRect(-4f, -2.5f, 4f, 2.5f, fill(CREAM))
        c.restore()
    }

    private fun knobs() {
        fun knob(x: Float, y: Float, r: Float, angle: Float) {
            disc(x, y, r, gold(x - r, y - r, x + r, y + r))
            c.drawCircle(x, y, r * 0.68f, fill(INK))
            c.drawLine(x, y, x + sin(angle) * r * 0.66f, y - cos(angle) * r * 0.66f, stroke(CREAM, 1.6f))
        }
        knob(32f, 112f, 13f, -0.8f)
        knob(62f, 124f, 9f, 0.9f)
        c.drawText("33", 23f, 138f, serif(CREAM, 7f))
        c.drawText("45", 68f, 108f, serif(CREAM, 7f))
    }

    /** Harpa emas: pendar, bayangan, badan berukir, pasak, sembilan senar, dan garis inlay yang menyambung ke kakinya. */
    private fun harp() {
        halo()
        baseInlay()
        val body = harpBody()
        c.save()
        c.translate(2f, 2.5f)
        c.drawPath(body, fill(rgba(0, 0, 0, 0.5f)))
        c.restore()
        strings()
        // Garis tepi dulu, isi menimpanya: sambungan antarbagian tak tampak bersilang.
        c.drawPath(body, stroke(rgba(74, 46, 10, 0.9f), 1f))
        c.drawPath(body, gold(258f, 30f, 300f, 80f))
        engraving()
        fittings()
        sparkle(250f, 66f, 4.5f)
        sparkle(255f, 48f, 2.4f)
        sparkle(303f, 44f, 2f)
    }

    private fun halo() {
        val glow = fill(Color.WHITE).apply {
            shader = RadialGradient(
                280f, 55f, 36f, rgba(226, 190, 110, 0.28f), rgba(226, 190, 110, 0f), Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(280f, 55f, 36f, glow)
    }

    private fun baseInlay() {
        val fade = linear(190f, 0f, 288f, 0f, rgba(226, 190, 110, 0f), rgba(255, 231, 168, 0.85f)).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        c.drawLine(190f, 79.5f, 288f, 79.5f, fade)
        c.drawLine(214f, 76.5f, 284f, 76.5f, fade)
    }

    private fun harpBody() = Path().apply {
        // Kotak suara.
        moveTo(257f, 33f)
        cubicTo(262f, 30f, 266f, 36f, 270f, 44f)
        lineTo(298f, 74f)
        lineTo(298f, 79f)
        lineTo(290f, 79f)
        cubicTo(282f, 62f, 268f, 46f, 257f, 37f)
        close()
        // Leher melengkung.
        moveTo(257f, 33f)
        cubicTo(266f, 26f, 272f, 43f, 281f, 40f)
        cubicTo(288f, 38f, 289f, 27f, 298f, 27f)
        lineTo(299f, 33f)
        cubicTo(291f, 33f, 292f, 44f, 282f, 46f)
        cubicTo(271f, 48f, 267f, 33f, 260f, 37f)
        close()
        addRoundRect(RectF(294.5f, 29f, 299.5f, 77f), 2.5f, 2.5f, Path.Direction.CW)
        addRoundRect(RectF(288f, 77f, 305f, 81f), 2f, 2f, Path.Direction.CW)
    }

    private fun strings() {
        STRING_TOP.forEachIndexed { i, top ->
            val x = 265f + i * 3.6f
            val color = if (i % 4 == 1) 0xFFD9758C.toInt() else rgba(255, 241, 196, 0.9f)
            c.drawLine(x + 0.8f, top + 1f, x + 0.8f, STRING_BOTTOM[i], stroke(rgba(0, 0, 0, 0.55f), 0.6f))
            c.drawLine(x, top, x, STRING_BOTTOM[i], stroke(color, 0.6f))
        }
    }

    private fun engraving() {
        val groove = stroke(rgba(74, 46, 10, 0.75f), 0.55f)
        c.drawLine(296.2f, 36f, 296.2f, 72f, groove)
        c.drawLine(297.8f, 36f, 297.8f, 72f, groove)
        val inlayLine = Path().apply {
            moveTo(261f, 36f)
            cubicTo(272f, 46f, 285f, 62f, 294f, 77f)
        }
        c.drawPath(inlayLine, groove)
        listOf(268f to 43.5f, 276f to 52.5f, 283f to 61.5f, 289f to 70f).forEach { (x, y) ->
            c.drawCircle(x, y, 1.1f, fill(RUBY))
            c.drawCircle(x, y, 1.1f, stroke(PALE_GOLD, 0.35f))
        }
        val crest = Path().apply {
            moveTo(261f, 33.5f)
            cubicTo(268f, 31f, 272f, 42f, 281f, 41.5f)
            cubicTo(288f, 40f, 290f, 30f, 297f, 29.5f)
        }
        c.drawPath(crest, stroke(rgba(255, 250, 224, 0.85f), 0.6f))
    }

    private fun fittings() {
        STRING_TOP.forEachIndexed { i, top ->
            val x = 265f + i * 3.6f
            c.drawCircle(x, top - 1.6f, 1f, fill(PALE_GOLD))
            c.drawCircle(x, top - 1.6f, 0.4f, fill(INK))
        }
        listOf(34f, 73f).forEach { y ->
            c.drawRoundRect(RectF(293.4f, y, 300.6f, y + 2.6f), 1f, 1f, gold(293f, y, 301f, y + 3f))
        }
        disc(297f, 27f, 3.8f, gold(293f, 23f, 301f, 31f))
        c.drawCircle(258f, 34f, 3f, goldStroke(255f, 31f, 261f, 37f, 1.4f))
        c.drawCircle(258f, 34f, 1f, fill(PALE_GOLD))
        c.drawCircle(297f, 53f, 3f, fill(RUBY))
        c.drawCircle(297f, 53f, 3f, stroke(CREAM, 0.8f))
        c.drawCircle(296f, 52f, 0.8f, fill(rgba(255, 255, 255, 0.85f)))
    }

    private fun sparkle(x: Float, y: Float, r: Float, color: Int = PALE_GOLD) {
        val star = Path().apply {
            moveTo(x, y - r)
            quadTo(x, y, x + r, y)
            quadTo(x, y, x, y + r)
            quadTo(x, y, x - r, y)
            quadTo(x, y, x, y - r)
        }
        c.drawPath(star, fill(color))
    }

    private fun disc(x: Float, y: Float, r: Float, face: Paint) {
        c.drawCircle(x, y + 2f, r, fill(rgba(0, 0, 0, 0.5f)))
        c.drawCircle(x, y, r, face)
    }

    private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color.argb((a * 255f).toInt(), r, g, b)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun serif(color: Int, size: Float) = fill(color).apply {
        textSize = size
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
    }

    private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg colors: Int) =
        fill(Color.WHITE).apply { shader = LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP) }

    private fun gold(x0: Float, y0: Float, x1: Float, y1: Float) =
        linear(x0, y0, x1, y1, PALE_GOLD, 0xFFC9A04E.toInt(), CREAM, 0xFF7E5A20.toInt(), 0xFFE2BE6E.toInt())

    private fun goldStroke(x0: Float, y0: Float, x1: Float, y1: Float, width: Float) =
        gold(x0, y0, x1, y1).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
        }
}
