package com.rudi.audioplayer.widget

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

private const val WHITE = 0xFFFFFF
private const val BLACK = 0x000000
private const val GOLD = 0xE8C66E
private const val ROSE = 0xFF48A0
private val AURORA_TONES = intArrayOf(0x2FD8AE, 0x56A8E0, 0x9870F0, 0xD068C0)

/**
 * Lingkungan bingkai, emblem, dan detail bar. Semua koordinat dalam satuan pratinjau
 * (tinggi kapsul = 158), sehingga skalanya ditentukan pemanggil. Warna ditulis RGB tanpa alfa.
 */
internal class BarScenery(private val c: Canvas, private val skin: BarSkin) {

    private fun paint(rgb: Int, a: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        color = (rgb and 0xFFFFFF) or ((a * 255f).toInt() shl 24)
    }

    private fun pen(rgb: Int, width: Float, a: Float = 1f, dash: FloatArray? = null) = paint(rgb, a).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        if (dash != null) pathEffect = DashPathEffect(dash, 0f)
    }

    private fun shaded(x: Float, y0: Float, y1: Float, top: Int, bottom: Int) = paint(top).apply {
        shader = LinearGradient(x, y0, x, y1, top or -0x1000000, bottom or -0x1000000, Shader.TileMode.CLAMP)
    }

    private fun rect(x: Float, y: Float, w: Float, h: Float, p: Paint, r: Float = 0f) = c.drawRoundRect(RectF(x, y, x + w, y + h), r, r, p)
    private fun dot(x: Float, y: Float, r: Float, p: Paint) = c.drawCircle(x, y, r, p)
    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, p: Paint) = c.drawLine(x0, y0, x1, y1, p)

    private fun poly(p: Paint, vararg v: Float, close: Boolean = true) {
        val path = Path().apply {
            moveTo(v[0], v[1])
            for (i in 2 until v.size step 2) lineTo(v[i], v[i + 1])
            if (close) close()
        }
        c.drawPath(path, p)
    }

    private fun curve(p: Paint, x: Float, y: Float, vararg v: Float) {
        val path = Path().apply {
            moveTo(x, y)
            for (i in v.indices step 6) cubicTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5])
        }
        c.drawPath(path, p)
    }

    private fun stars(count: Int, w: Float) {
        for (k in 0 until count) {
            dot(20f + (k * 83 % 997) / 997f * w, 6f + (k * 47 % 149).toFloat(), if (k % 9 == 0) 2.2f else 1.1f, paint(WHITE, 0.85f))
        }
    }

    /** Lingkungan badan bingkai selebar [w]; dipotong pemanggil ke bentuk kapsul. */
    fun environment(w: Float) {
        when (skin) {
            BarSkin.KOTA -> skyline(w)
            BarSkin.APPLE -> for (k in 0..7) curve(
                pen(if (k % 2 == 1) 0x5CB4FF else 0xE4E4EA, if (k % 2 == 1) 3f else 1.5f, 0.55f),
                0f, 54f + k * 14f, w * 0.25f, -36f + k * 20f, w * 0.55f, 184f + k * 4f, w, 34f + k * 15f
            )
            BarSkin.TACTILE -> {
                var y = 4f
                while (y < 158f) {
                    line(0f, y, w, y, pen(WHITE, 1f, if (y.toInt() % 3 == 0) 0.38f else 0.18f))
                    y += 4f
                }
                floatArrayOf(34f, 66f, 98f, w - 98f, w - 66f).forEach { x ->
                    rect(x, 4f, 26f, 5f, paint(0x060A16), 2f)
                    rect(x, 148f, 26f, 5f, paint(0x060A16), 2f)
                }
            }
            BarSkin.QUIET -> walnut(w)
            BarSkin.PHOSPHOR -> scanGrid(w)
            BarSkin.LIQUID -> {
                dot(90f, 144f, 90f, paint(0xE060B0, 0.75f))
                dot(w * 0.32f, -6f, 80f, paint(0x8C6CF0, 0.75f))
                dot(w * 0.7f, 164f, 110f, paint(0x38C8E8, 0.75f))
                dot(w - 70f, 14f, 90f, paint(0xFF9C70, 0.75f))
                floatArrayOf(0.14f, 0.54f, 0.69f, 0.96f).forEachIndexed { i, x ->
                    dot(w * x, if (i % 2 == 0) 8f else 150f, 7f, paint(WHITE, 0.5f))
                }
            }
            BarSkin.AURORA -> curtains(w)
            BarSkin.SPACE -> {
                c.drawOval(RectF(-30f, -32f, 370f, 60f), paint(0xB050D0, 0.4f))
                c.drawOval(RectF(w * 0.36f, 110f, w * 0.36f + 520f, 198f), paint(0x2890E0, 0.4f))
                c.drawOval(RectF(w - 270f, -20f, w + 30f, 60f), paint(0xE0609C, 0.4f))
                stars(130, w - 30f)
                floatArrayOf(0.4f, 0.11f, 0.81f).forEachIndexed { i, x ->
                    val y = if (i == 0) 12f else 150f
                    line(w * x, y, w * x + 34f, y - 12f, pen(WHITE, 2f, 0.7f))
                }
            }
            BarSkin.KLEIN -> bauhaus(w)
            BarSkin.SYNTHWAVE -> horizon(w)
        }
    }

    private fun skyline(w: Float) {
        stars(70, w - 30f)
        val heights = intArrayOf(22, 38, 16, 46, 28, 34, 18)
        var k = 0
        var x = 12f
        while (x < w) {
            val h = heights[k % 7].toFloat()
            rect(x, 158f - h, 21f, h, paint(0x5A40C0))
            for (r in 0 until (h / 9f).toInt()) for (col in 0..1) {
                if ((k + r + col) % 3 != 0) rect(x + 5f + col * 9f, 162f - h + r * 8f, 4f, 4f, paint(0xFFD27A))
            }
            x += 27f
            k++
        }
    }

    private fun walnut(w: Float) {
        for (k in 0..14) {
            val y = 2f + k * 11f
            val p = if (k % 3 != 0) pen(0xC8864A, 2.5f, 0.7f) else pen(0x120703, 5f, 0.7f)
            curve(p, 0f, y, w * 0.2f, y - 14f, w * 0.32f, y + 22f, w * 0.5f, y + 2f, w * 0.66f, y - 18f, w * 0.82f, y - 18f, w, y + 6f)
        }
        for (r in intArrayOf(4, 8, 12)) {
            c.drawOval(RectF(140f - r * 3, 152f - r, 140f + r * 3, 152f + r), pen(0xD8985A, 1.5f, 0.7f))
            c.drawOval(RectF(w * 0.69f - r * 3, 8f - r, w * 0.69f + r * 3, 8f + r), pen(0xD8985A, 1.5f, 0.7f))
        }
    }

    private fun scanGrid(w: Float) {
        var x = 10f
        while (x < w) {
            line(x, 0f, x, 158f, pen(0x5CBE6E, 1f, 0.4f))
            x += 28f
        }
        for (y in 6..158 step 19) line(0f, y.toFloat(), w, y.toFloat(), pen(0x5CBE6E, 1f, 0.4f))
        for (y in 2..156 step 6) rect(0f, y.toFloat(), w, 2f, paint(BLACK, 0.4f))
        poly(
            pen(0xC9FFBE, 2f, 0.9f), 10f, 150f, 320f, 150f, 328f, 141f, 336f, 155f, 344f, 135f, 352f, 159f, 360f, 147f, 368f, 150f,
            w - 10f, 150f, close = false
        )
    }

    private fun curtains(w: Float) {
        stars(50, w - 30f)
        var k = 0
        var x = 20f
        while (x < w) {
            val tone = AURORA_TONES[(k / 2) % 4]
            line(x, -26f + k % 3 * 9f, x - 22f, 114f + k % 4 * 14f, pen(tone, 22f, 0.32f))
            line(x, k % 3 * 9f - 6f, x - 16f, 84f, pen(tone, 5f, 0.55f))
            x += 38f
            k++
        }
        val ridge = floatArrayOf(0f, 164f, 0.09f, 136f, 0.15f, 152f, 0.25f, 128f, 0.36f, 160f, 0.47f, 140f, 0.58f, 156f, 0.72f, 132f, 0.83f, 158f, 0.92f, 134f, 1f, 164f)
        for (i in ridge.indices step 2) ridge[i] *= w
        poly(paint(0x05081C), *ridge)
        poly(pen(0xA8FFE6, 1.5f), *ridge, close = false)
    }

    private fun bauhaus(w: Float) {
        poly(paint(0x2A66FF, 0.9f), 0f, 0f, 180f, 0f, 50f, 164f, 0f, 164f)
        dot(166f, 154f, 44f, paint(0xFF7A30))
        poly(paint(0xF4EEDC), w * 0.66f, 164f, w * 0.66f + 38f, 98f, w * 0.66f + 76f, 164f)
        rect(w - 30f, 0f, 30f, 164f, paint(0xFF7A30))
        dot(w * 0.7f, -2f, 26f, paint(0xF4EEDC))
        rect(320f, 144f, 190f, 8f, paint(0xF4EEDC))
        for (i in 0..7) for (j in 0..1) dot(w * 0.52f + i * 14f, 2f + j * 9f, 2.5f, paint(0xF4EEDC))
    }

    private fun horizon(w: Float) {
        stars(45, w - 30f)
        poly(paint(0x120620), 0f, 128f, 70f, 104f, 150f, 128f, 260f, 112f, 350f, 128f)
        poly(pen(0x8C9CFF, 2f), 0f, 128f, 70f, 104f, 150f, 128f, 260f, 112f, 350f, 128f, close = false)
        line(0f, 128f, w, 128f, pen(0xFF8CC8, 3f))
        for (y in floatArrayOf(135f, 144f, 156f)) line(0f, y, w, y, pen(ROSE, 2f, 0.9f))
        for (i in -13..13) line(w / 2f + i * 40f, 128f, w / 2f + i * 92f, 164f, pen(ROSE, 1.8f, 0.9f))
    }

    /** Emblem pada kotak acuan 116 x 112, digambar di atas pelat judul. */
    fun emblem() {
        when (skin) {
            BarSkin.KOTA -> city()
            BarSkin.APPLE -> ribbons()
            BarSkin.TACTILE -> meter()
            BarSkin.QUIET -> turntable()
            BarSkin.PHOSPHOR -> radar()
            BarSkin.LIQUID -> bubbles()
            BarSkin.AURORA -> peaks()
            BarSkin.SPACE -> planet()
            BarSkin.KLEIN -> solids()
            BarSkin.SYNTHWAVE -> sunset()
        }
    }

    private fun city() {
        dot(78f, 26f, 32f, paint(0xF0DCA8, 0.1f))
        dot(78f, 26f, 23f, paint(0xF0DCA8, 0.18f))
        dot(78f, 26f, 16f, paint(0xF6E6B4))
        dot(86f, 20f, 14f, paint(0x160C42))
        dot(70f, 30f, 2.5f, paint(0xD8C48C))
        val towers = intArrayOf(0, 82, 17, 19, 92, 14, 34, 56, 15, 51, 76, 19, 72, 62, 14, 88, 46, 19, 109, 80, 13)
        for (k in 0 until towers.size / 3) {
            val x = towers[k * 3].toFloat()
            val top = towers[k * 3 + 1].toFloat()
            val width = towers[k * 3 + 2].toFloat()
            rect(x, top, width, 112f - top, shaded(x, top, 112f, 0x6A50D0, 0x2A1C6C))
            rect(x, top, width, 2f, paint(0xC4B2FF))
            for (r in 0 until ((108f - top) / 9f).toInt()) for (col in 0..1) {
                rect(x + 3f + col * 6f, top + 7f + r * 9f, 3f, 4f, paint(0xFFD27A, if ((k + r + col) % 3 != 0) 1f else 0.25f))
            }
        }
        line(98f, 46f, 98f, 32f, pen(0xC4B2FF, 1.5f))
        dot(98f, 31f, 2.5f, paint(0xFF8CA8))
    }

    private fun ribbons() {
        val tones = intArrayOf(0x3EA4FF, 0x0A6AD8, 0x084A9C)
        floatArrayOf(54f, 74f, 90f).forEachIndexed { i, y ->
            val body = Path().apply {
                moveTo(-10f, y + 16f)
                cubicTo(22f, y - 28f, 52f, y + 40f, 122f, y - 12f)
                lineTo(122f, y + 6f)
                cubicTo(56f, y + 56f, 26f, y - 8f, -10f, y + 30f)
                close()
            }
            c.drawPath(body, paint(tones[i], 0.92f))
            curve(pen(0xBFE0FF, 1.5f, 0.9f), -10f, y + 16f, 22f, y - 28f, 52f, y + 40f, 122f, y - 12f)
        }
    }

    private fun meter() {
        rect(8f, 8f, 106f, 94f, shaded(8f, 8f, 102f, 0xFFF2CC, 0xE0C690), 10f)
        rect(8f, 8f, 106f, 18f, paint(WHITE, 0.35f), 10f)
        c.drawArc(RectF(17f, 48f, 105f, 136f), 208f, 124f, false, pen(0x3A2C18, 2.5f))
        c.drawArc(RectF(17f, 48f, 105f, 136f), 304f, 28f, false, pen(0xC4362A, 5f))
        for (k in 0..10) {
            c.save()
            c.rotate(-42f + k * 8.4f, 61f, 92f)
            line(61f, 40f, 61f, if (k % 5 == 0) 49f else 45f, pen(if (k > 7) 0xC4362A else 0x3A2C18, 2f))
            c.restore()
        }
        c.drawText("VU", 20f, 88f, paint(0x3A2C18).apply { textSize = 15f; isFakeBoldText = true })
        line(61f, 92f, 86f, 40f, pen(0xC4362A, 3f))
        dot(61f, 92f, 10f, paint(0x5A6486))
        dot(61f, 92f, 10f, pen(0xD0D8F0, 2f))
        dot(58f, 89f, 3f, paint(WHITE, 0.6f))
    }

    private fun turntable() {
        dot(56f, 62f, 50f, paint(0x0E0A08))
        dot(56f, 62f, 50f, pen(0x6A5030, 1.5f))
        for (r in 22..46 step 4) dot(56f, 62f, r.toFloat(), pen(WHITE, 1f, 0.13f))
        c.drawArc(RectF(16f, 22f, 96f, 102f), 196f, 58f, false, pen(WHITE, 7f, 0.22f))
        dot(56f, 62f, 18f, paint(0xB4506A))
        dot(56f, 62f, 14f, pen(0xFFE6A8, 1f))
        dot(56f, 62f, 4f, paint(0xFFE6A8))
        poly(pen(GOLD, 5f), 102f, 14f, 98f, 62f, 78f, 82f, close = false)
        dot(102f, 14f, 11f, shaded(102f, 3f, 25f, 0xFFF0B8, 0xA87428))
        dot(102f, 14f, 4f, paint(0x6E4712))
        rect(68f, 76f, 18f, 11f, paint(GOLD), 2f)
    }

    private fun radar() {
        dot(58f, 56f, 52f, paint(0x0C2414))
        dot(58f, 56f, 52f, pen(0xC9FFBE, 3f))
        dot(58f, 56f, 46f, paint(0x04130A))
        for (r in floatArrayOf(12f, 24f, 36f, 46f)) dot(58f, 56f, r, pen(0x5CBE6E, 1.2f, 0.6f))
        line(12f, 56f, 104f, 56f, pen(0x5CBE6E, 1f, 0.45f))
        line(58f, 10f, 58f, 102f, pen(0x5CBE6E, 1f, 0.45f))
        c.drawArc(RectF(12f, 10f, 104f, 102f), 270f, 56f, true, paint(0x5CBE6E, 0.32f))
        line(58f, 56f, 96f, 30f, pen(0xC9FFBE, 3f))
        dot(80f, 46f, 8f, paint(0xC9FFBE, 0.3f))
        dot(80f, 46f, 4f, paint(WHITE))
        dot(38f, 80f, 3f, paint(0xC9FFBE))
        for (k in 0 until 24) {
            c.save()
            c.rotate(k * 15f, 58f, 56f)
            line(58f, 6f, 58f, 10f, pen(0xC9FFBE, 1.5f))
            c.restore()
        }
    }

    private fun bubbles() {
        val set = floatArrayOf(68f, 46f, 40f, 18f, 82f, 19f, 104f, 92f, 12f, 20f, 30f, 7f)
        for (i in set.indices step 3) {
            val x = set[i]
            val y = set[i + 1]
            val r = set[i + 2]
            dot(x, y, r, shaded(x, y - r, y + r, 0xC0D4FF, 0x3A50A0))
            dot(x, y, r, pen(WHITE, 2f))
            c.drawOval(RectF(x - r * 0.64f, y - r * 0.65f, x + r * 0.04f, y - r * 0.25f), paint(WHITE))
            c.drawArc(RectF(x - r * 0.75f, y - r * 0.75f, x + r * 0.75f, y + r * 0.75f), 30f, 110f, false, pen(0xBFEFFF, r * 0.14f, 0.8f))
        }
    }

    private fun peaks() {
        for (k in 0..4) {
            val x = 8f + k * 23f
            val tone = if (k == 1) 0x38C0C8 else AURORA_TONES[if (k == 0) 0 else k - 1]
            val drop = k % 2 * 14f
            line(x + 8f, drop - 4f, x - 6f, 72f, pen(tone, 19f, 0.28f))
            line(x + 8f, drop + 4f, x - 4f, 60f, pen(tone, 8f, 0.5f))
            line(x + 8f, drop + 10f, x - 2f, 46f, pen(tone, 2.5f, 0.9f))
        }
        poly(paint(0x1A2250), -6f, 112f, 30f, 76f, 44f, 88f, 72f, 52f, 118f, 112f)
        poly(paint(0x0C1030), 72f, 52f, 118f, 112f, 72f, 112f)
        poly(paint(0xE4F2FF), 72f, 52f, 85f, 69f, 77f, 67f, 72f, 74f, 66f, 66f, 59f, 68f)
        poly(paint(0xCFE4FF), 30f, 76f, 39f, 84f, 31f, 83f, 23f, 84f)
    }

    private fun planet() {
        val ring = RectF(8f, 46f, 116f, 78f)
        c.save()
        c.rotate(-16f, 62f, 62f)
        c.drawArc(ring, 180f, 180f, false, pen(0xB88858, 8f))
        dot(62f, 58f, 34f, shaded(62f, 24f, 92f, 0xF08CA8, 0x46205C))
        line(31f, 46f, 93f, 46f, pen(0xFFD0C0, 5f, 0.45f))
        line(29f, 60f, 95f, 60f, pen(0x7A3868, 7f, 0.6f))
        dot(50f, 42f, 8f, paint(WHITE, 0.25f))
        c.drawArc(ring, 0f, 180f, false, pen(GOLD, 8f))
        c.restore()
        dot(16f, 20f, 9f, paint(0x86B4E4))
        dot(13f, 17f, 3f, paint(WHITE, 0.6f))
    }

    private fun solids() {
        rect(44f, 60f, 72f, 46f, shaded(44f, 60f, 106f, 0x2A6CFF, 0x062A90))
        poly(paint(0xF4EEDC), 42f, 10f, 4f, 94f, 42f, 94f)
        poly(paint(0xA89E84), 42f, 10f, 80f, 94f, 42f, 94f)
        line(42f, 10f, 42f, 94f, pen(WHITE, 1.5f))
        dot(88f, 34f, 24f, shaded(88f, 10f, 58f, 0xFFB070, 0xB03000))
        dot(80f, 26f, 6f, paint(WHITE, 0.5f))
        rect(14f, 90f, 100f, 12f, shaded(14f, 90f, 102f, 0xFFFFFF, 0x8A8674), 6f)
    }

    private fun sunset() {
        dot(62f, 54f, 50f, paint(0xFF5090, 0.14f))
        c.drawArc(RectF(20f, 26f, 104f, 110f), 180f, 180f, true, shaded(62f, 26f, 68f, 0xFFD070, 0xE0288C))
        rect(18f, 38f, 88f, 2.5f, paint(0x140718))
        rect(18f, 46f, 88f, 3.5f, paint(0x140718))
        rect(18f, 55f, 88f, 4.5f, paint(0x140718))
        poly(paint(0x1A0A28), -8f, 70f, 22f, 44f, 44f, 70f)
        poly(pen(0x8C9CFF, 1.5f), -8f, 70f, 22f, 44f, 44f, 70f, close = false)
        poly(paint(0x1A0A28), 82f, 70f, 104f, 48f, 124f, 70f)
        poly(pen(0x8C9CFF, 1.5f), 82f, 70f, 104f, 48f, 124f, 70f, close = false)
        line(-10f, 70f, 126f, 70f, pen(0xFF8CC8, 2.5f))
        for (y in floatArrayOf(76f, 84f, 95f, 110f)) line(-10f, y, 126f, y, pen(0xE0489A, 1.3f))
        for (i in -4..4) line(58f + i * 9f, 70f, 58f + i * 32f, 112f, pen(0xE0489A, 1.3f))
    }

    /** Detail minor khas tema di sekitar pelat, pil, dan tombol Play ([px], [py], radius [pr]). */
    fun details(plate: RectF, pill: RectF, px: Float, py: Float, pr: Float) {
        val ring = pr + 9f
        val box = RectF(px - ring, py - ring, px + ring, py + ring)
        val l = plate.left
        val t = plate.top
        val b = plate.bottom
        val span = plate.width()
        when (skin) {
            BarSkin.KOTA -> {
                for (k in 0 until ((span - 90f) / 13f).toInt()) {
                    val x = l + 50f + k * 13f
                    line(x, b + 14f, x, b + 14f - floatArrayOf(4f, 8f, 11f, 6f)[k % 4], pen(0xFFD27A, 5f))
                }
                dot(px, py, ring, pen(0xC4B2FF, 2f, dash = floatArrayOf(2f, 9f)))
            }
            BarSkin.APPLE -> {
                dot(px, py, ring, pen(0x5CB4FF, 2.5f, 0.7f))
                for (x in floatArrayOf(pill.left + 12f, pill.right - 12f)) for (i in -1..1) dot(x, py + i * 12f, 2.5f, paint(0x5CB4FF))
            }
            BarSkin.TACTILE -> {
                for (x in floatArrayOf(l + 5f, plate.right - 5f)) for (y in floatArrayOf(t - 11f, b + 11f)) {
                    dot(x, y, 6f, paint(0x8894B4))
                    line(x - 4f, y - 4f, x + 4f, y + 4f, pen(0x0D1224, 1.5f))
                }
                for (k in 0 until 36) {
                    c.save()
                    c.rotate(k * 10f, px, py)
                    line(px + ring - 4f, py, px + ring + 2f, py, pen(0xB0CBFF, 2f))
                    c.restore()
                }
                dot(l + 24f, b - 22f, 4f, paint(0xFF8A5C))
                dot(l + 38f, b - 22f, 4f, paint(0x6CE084))
            }
            BarSkin.QUIET -> {
                for (x in floatArrayOf(l + 16f, plate.right - 16f)) poly(paint(0xFFE6A8), x, py - 6f, x + 6f, py, x, py + 6f, x - 6f, py)
                dot(px, py, ring - 2f, pen(0xFFE6A8, 1.2f))
                dot(px, py, ring + 3f, pen(0xFFE6A8, 1.2f, 0.6f))
            }
            BarSkin.PHOSPHOR -> {
                for (k in 0 until ((span * 0.65f) / 16f).toInt()) {
                    line(l + 34f + k * 16f, t + 8f, l + 34f + k * 16f, t + if (k % 5 == 0) 20f else 14f, pen(0x5CBE6E, 2f))
                }
                poly(pen(0xC9FFBE, 3f), l + 16f, t + 34f, l + 16f, t + 16f, l + 34f, t + 16f, close = false)
                poly(pen(0xC9FFBE, 3f), l + 16f, b - 34f, l + 16f, b - 16f, l + 34f, b - 16f, close = false)
                dot(px, py, ring, pen(0x5CBE6E, 2f, dash = floatArrayOf(14f, 8f)))
            }
            BarSkin.LIQUID -> {
                curve(pen(WHITE, 4f, 0.8f), 62f, 13f, span * 0.4f, 3f, span * 0.7f, 3f, plate.right - 200f, 13f)
                dot(px, py, ring, pen(WHITE, 1.5f, 0.6f))
                dot(px - ring * 0.6f, py - ring * 0.77f, 4f, paint(WHITE))
            }
            BarSkin.AURORA -> {
                line(l + 34f, t + 7f, l + span * 0.55f, t + 7f, pen(0xA8FFE6, 2f, 0.7f))
                line(l + 34f, b - 7f, l + span * 0.33f, b - 7f, pen(0xD068C0, 2f, 0.8f))
                for (k in 0..2) {
                    val x = l + span * 0.58f + k * 30f
                    poly(paint(0xA8FFE6), x, b, x + 5f, b - 5f, x + 10f, b, x + 5f, b + 5f)
                }
                c.drawArc(box, 180f, 90f, false, pen(0xA8FFE6, 3f))
                c.drawArc(box, 0f, 90f, false, pen(0xA8FFE6, 3f))
            }
            BarSkin.SPACE -> {
                c.drawOval(RectF(px - ring - 10f, py - ring + 4f, px + ring + 10f, py + ring - 4f), pen(0xB49CFF, 1.8f, dash = floatArrayOf(3f, 7f)))
                dot(px + pr + 4f, py - 23f, 5f, paint(0xB4F6FF))
                for (k in 0 until ((span - 130f) / 14f).toInt()) {
                    line(l + 58f + k * 14f, b + 14f, l + 58f + k * 14f, b + if (k % 5 == 0) 4f else 8f, pen(0xB4F6FF, 1.5f))
                }
            }
            BarSkin.KLEIN -> {
                line(l + 16f, t + 34f, l + 38f, t + 12f, pen(0xFF7A30, 4f))
                line(l + 16f, t + 50f, l + 54f, t + 12f, pen(0xFF7A30, 4f, 0.6f))
                intArrayOf(0xFF7A30, 0xF4EEDC, 0x4A86FF).forEachIndexed { k, tone -> rect(l + span * 0.48f + k * 26f, b + 3f, 12f, 12f, paint(tone)) }
                for (x in floatArrayOf(pill.left + 20f, pill.right - 20f)) dot(x, py, 4f, paint(0xF4EEDC))
            }
            BarSkin.SYNTHWAVE -> {
                floatArrayOf(70f, 46f, 24f).forEachIndexed { k, width ->
                    line(l + 16f, t + 14f + k * 8f, l + 16f + width, t + 14f + k * 8f, pen(if (k == 1) 0x8C9CFF else 0xFF8CC8, 3f))
                }
                dot(px, py, ring - 2f, pen(0xFF8CC8, 2f))
                dot(px, py, ring + 4f, pen(0x8C9CFF, 1f, 0.7f))
            }
        }
    }
}
