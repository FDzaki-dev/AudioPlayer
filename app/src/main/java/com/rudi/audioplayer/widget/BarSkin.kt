package com.rudi.audioplayer.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import kotlin.math.min

private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()
private const val INK = 0xFF0A0F1E.toInt()

private enum class Cut { ROUND, CHAMFER, RECT }

/**
 * Ukuran bar (dp) yang diturunkan dari ukuran widget, proporsinya mengikuti pratinjau (kapsul 72, ceruk 54).
 * Dipakai bersama oleh bitmap bingkai dan view RemoteViews agar keduanya selalu berimpit.
 */
internal class BarMetrics(val widthDp: Int, val heightDp: Int) {
    val capsule = (heightDp - 4f).coerceIn(MIN_CAPSULE, MAX_CAPSULE)
    val slot = capsule * 0.75f
    val s = slot / 54f
    val pad = 2f + capsule * 0.115f
    val art = slot - 6f * s
    val pill = 112f * s
    val sideKey = (30f * s).toInt()
    val playKey = (42f * s).toInt()
    val plate = widthDp - 2f * pad - slot - 2f * GAP - pill
    val emblem = min(56f * s, plate * 0.45f)

    /** Judul boleh menimpa sisi pudar hiasan, seperti di pratinjau. */
    val textStart = 10f * s
    val textEnd = emblem * 0.55f
    val column: Float get() = plate - textStart - textEnd

    companion object {
        const val GAP = 4f
        private const val MIN_CAPSULE = 48f
        private const val MAX_CAPSULE = 72f
    }
}

private class BarPalette(
    val rim: IntArray,
    val body: IntArray,
    val plate: IntArray,
    val pill: IntArray,
    val play: IntArray,
    val playGlyph: Int,
    val side: IntArray,
    val sideGlyph: Int,
    val title: Int,
    val artist: Int,
    val cut: Cut = Cut.ROUND
)

private fun colors(vararg v: Long) = IntArray(v.size) { v[it].toInt() }

/** Sepuluh tema bar widget satu baris; urutan dan warna mengikuti pratinjau yang dikunci. */
internal enum class BarSkin(private val p: BarPalette) {
    KOTA(BarPalette(colors(0xFFC4B2FF, 0xFF6B46D6, 0xFF2E1A70), colors(0xFF24165A, 0xFF0C0826), colors(0xFF0E0830, 0xFF2A1762),
        colors(0xFF2C1C6C, 0xFF140C3A), colors(0xFFAA86FF, 0xFF5B30E0), WHITE, colors(0xFF443480, 0xFF1A1048), WHITE,
        WHITE, 0xFFB7ABDD.toInt())),
    APPLE(BarPalette(colors(0xFFE4E4EA, 0xFF77777F, 0xFF34343A), colors(0xFF303034, 0xFF141416), colors(0xFF0C0C0E, 0xFF232327),
        colors(0xFF3A3A40, 0xFF1C1C20), colors(0xFF5CB4FF, 0xFF0066D6), WHITE, colors(0xFF5C5C64, 0xFF26262A), WHITE,
        WHITE, 0xFFAEAEB6.toInt())),
    TACTILE(BarPalette(colors(0xFFE6ECFA, 0xFF7C8BB4, 0xFF2F3B60), colors(0xFF3E4E74, 0xFF18203A), colors(0xFF080C18, 0xFF17203A),
        colors(0xFF36466C, 0xFF182038), colors(0xFFB0CBFF, 0xFF4A70D8), INK, colors(0xFF465378, 0xFF161E36), WHITE,
        WHITE, 0xFFAAB8D8.toInt())),
    QUIET(BarPalette(colors(0xFFFFE6A8, 0xFFB98A3C, 0xFF6E4712), colors(0xFF5A301A, 0xFF1C0C06), colors(0xFF130704, 0xFF2A1009),
        colors(0xFF2E140A, 0xFF150804), colors(0xFFB4506A, 0xFF5E162C), 0xFFFFE7A8.toInt(), colors(0xFF4A3222, 0xFF170B05),
        0xFFFFE7A8.toInt(), 0xFFFFE7A8.toInt(), 0xFFC9A46E.toInt())),
    PHOSPHOR(BarPalette(colors(0xFFD6FFD2, 0xFF4E9A62, 0xFF163A22), colors(0xFF1B4228, 0xFF07180D), colors(0xFF020A05, 0xFF0C2414),
        colors(0xFF133820, 0xFF07160C), colors(0xFFE6FFE0, 0xFF6CD884), INK, colors(0xFF2C5038, 0xFF0A1C10), 0xFFC9FFBE.toInt(),
        0xFFC9FFBE.toInt(), 0xFF5CBE6E.toInt())),
    LIQUID(BarPalette(colors(0xFFF4F7FF, 0xFF8298E0, 0xFF44548E), colors(0xFF8A5C9E, 0xFF2A2E62), colors(0xFF101434, 0xFF1A2A52),
        colors(0xFF5A68A4, 0xFF2A3666), colors(0xFFFFFFFF, 0xFFBCCEFF), 0xFF1B2456.toInt(), colors(0xFF98A8E0, 0xFF3A4888), WHITE,
        WHITE, 0xFFC4CCF0.toInt())),
    AURORA(BarPalette(colors(0xFFB6FFEA, 0xFF34C4AE, 0xFFC86CD8), colors(0xFF1E2458, 0xFF0A0E2A), colors(0xFF050A22, 0xFF161C4C),
        colors(0xFF242A68, 0xFF10143A), colors(0xFFA8FFE6, 0xFF22B89A), 0xFF07261E.toInt(), colors(0xFF4A5296, 0xFF1A1E50), WHITE,
        WHITE, 0xFFAEB8E8.toInt(), Cut.CHAMFER)),
    SPACE(BarPalette(colors(0xFFD4E4FF, 0xFF6674C8, 0xFF2A2064), colors(0xFF201652, 0xFF070518), colors(0xFF080520, 0xFF1C1048),
        colors(0xFF261C68, 0xFF100A34), colors(0xFFB4F6FF, 0xFF24B4DC), INK, colors(0xFF46388A, 0xFF170F42), WHITE,
        WHITE, 0xFFB0AEE0.toInt())),
    KLEIN(BarPalette(colors(0xFFFFFBEE, 0xFFD6CEB8, 0xFF98907C), colors(0xFF1048CC, 0xFF001C78), colors(0xFF04081A, 0xFF0A1234),
        colors(0xFF0A1238, 0xFF03081C), colors(0xFFFF9E5E, 0xFFE24200), INK, colors(0xFF2E66E4, 0xFF001E80), WHITE,
        0xFFF4EEDC.toInt(), 0xFF9CB2F0.toInt(), Cut.CHAMFER)),
    SYNTHWAVE(BarPalette(colors(0xFFFFB6DA, 0xFFB0307A, 0xFF3A1446), colors(0xFF2C1030, 0xFF08040E), colors(0xFF070410, 0xFF2A0E2A),
        colors(0xFF2C3048, 0xFF10121E), colors(0xFFF694C8, 0xFFA8246E), INK, colors(0xFF4E5670, 0xFF171A2A), WHITE,
        0xFFDCE0F0.toInt(), 0xFF97A0BC.toInt(), Cut.RECT));

    val title: Int get() = p.title
    val artist: Int get() = p.artist

    /** Bingkai bar seukuran widget; posisi sampul, pelat, dan pil mengikuti [BarMetrics]. */
    fun frame(m: BarMetrics, density: Float): Bitmap {
        val scale = CrtFrameGeometry.renderScale(m.widthDp, m.heightDp, density)
        val bitmap = Bitmap.createBitmap(
            (m.widthDp * scale).toInt().coerceAtLeast(1), (m.heightDp * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bitmap)
        c.scale(scale, scale)
        val w = m.widthDp.toFloat()
        val mid = m.heightDp / 2f
        shell(c, RectF(2f, mid - m.capsule / 2f, w - 2f, mid + m.capsule / 2f), m.capsule * 0.06f)
        val top = mid - m.slot / 2f
        val bottom = top + m.slot
        artSlot(c, RectF(m.pad, top, m.pad + m.slot, bottom), m.s)
        val pill = RectF(w - m.pad - m.pill, top, w - m.pad, bottom)
        panel(c, pill, p.pill, m.slot / 2f)
        val plate = RectF(m.pad + m.slot + BarMetrics.GAP, top, pill.left - BarMetrics.GAP, bottom)
        panel(c, plate, p.plate, 18f * m.s)
        emblem(c, plate, m)
        return bitmap
    }

    private fun shell(c: Canvas, box: RectF, rim: Float) {
        val r = box.height() / 2f
        c.drawRoundRect(RectF(box).apply { offset(0f, 1.5f) }, r, r, fill(alpha(BLACK, 0.4f)))
        c.drawRoundRect(box, r, r, gradient(box, p.rim, diagonal = true))
        val inner = RectF(box).apply { inset(rim, rim) }
        c.drawRoundRect(inner, r - rim, r - rim, gradient(inner, p.body))
        c.save()
        c.clipPath(Path().apply { addRoundRect(inner, r - rim, r - rim, Path.Direction.CW) })
        texture(c, inner)
        c.restore()
        c.drawRoundRect(inner, r - rim, r - rim, stroke(alpha(BLACK, 0.55f), 0.8f))
    }

    /** Detail halus badan bingkai: bintang, serat walnut, garis pindai. */
    private fun texture(c: Canvas, box: RectF) {
        when (this) {
            KOTA, SPACE, AURORA -> repeat(40) { i ->
                val x = box.left + (i * 83 % 101) / 101f * box.width()
                val y = box.top + (i * 47 % 97) / 97f * box.height()
                c.drawCircle(x, y, if (i % 7 == 0) 0.8f else 0.4f, fill(alpha(WHITE, 0.55f)))
            }
            QUIET -> repeat(9) { i ->
                val y = box.top + 4f + i * 8f
                val grain = Path().apply {
                    moveTo(box.left, y)
                    cubicTo(box.width() * 0.3f, y - 4f, box.width() * 0.6f, y + 5f, box.right, y - 1f)
                }
                c.drawPath(grain, stroke(alpha(0xFFC8864A.toInt(), 0.16f), 0.8f))
            }
            PHOSPHOR -> {
                var y = box.top
                while (y < box.bottom) {
                    c.drawRect(box.left, y, box.right, y + 1f, fill(alpha(BLACK, 0.28f)))
                    y += 3f
                }
            }
            else -> Unit
        }
    }

    private fun artSlot(c: Canvas, box: RectF, scale: Float) {
        val r = if (p.cut == Cut.ROUND) 14f else 4f
        val outer = shape(box, r)
        c.drawPath(outer, gradient(box, p.rim, diagonal = true))
        val inner = RectF(box).apply { inset(3f * scale - 0.5f, 3f * scale - 0.5f) }
        c.drawRoundRect(inner, r - 2f, r - 2f, fill(0xFF22232B.toInt()))
    }

    private fun panel(c: Canvas, box: RectF, fillColors: IntArray, round: Float) {
        val path = shape(box, round)
        c.drawPath(path, gradient(box, fillColors))
        c.save()
        c.clipPath(path)
        c.drawRect(box.left, box.top, box.right, box.top + 3f, fill(alpha(BLACK, 0.3f)))
        c.restore()
        c.drawPath(path, stroke(p.rim[1], 1.2f).apply {
            shader = LinearGradient(box.left, box.top, box.right, box.bottom, p.rim, null, Shader.TileMode.CLAMP)
        })
    }

    private fun shape(box: RectF, round: Float) = Path().apply {
        when (p.cut) {
            Cut.ROUND -> addRoundRect(box, round, round, Path.Direction.CW)
            Cut.RECT -> addRoundRect(box, 5f, 5f, Path.Direction.CW)
            Cut.CHAMFER -> {
                moveTo(box.left + NOTCH, box.top)
                lineTo(box.right, box.top)
                lineTo(box.right, box.bottom - NOTCH)
                lineTo(box.right - NOTCH, box.bottom)
                lineTo(box.left, box.bottom)
                lineTo(box.left, box.top + NOTCH)
                close()
            }
        }
    }

    /** Hiasan sisi kanan pelat, selalu digambar; kotak acuan 56 x 54, sisi kirinya memudar ke warna pelat. */
    private fun emblem(c: Canvas, plate: RectF, m: BarMetrics) {
        c.save()
        c.clipPath(shape(plate, 18f * m.s))
        if (this == KOTA || this == SPACE || this == AURORA) stars(c, plate)
        val scale = m.emblem / 56f
        val left = plate.right - m.emblem
        c.save()
        c.translate(left, plate.bottom - 54f * scale)
        c.scale(scale, scale)
        when (this) {
            KOTA -> city(c)
            APPLE -> waves(c)
            TACTILE -> meter(c)
            QUIET -> vinyl(c)
            PHOSPHOR -> radar(c)
            LIQUID -> bubbles(c)
            AURORA -> aurora(c)
            SPACE -> planet(c)
            KLEIN -> solids(c)
            SYNTHWAVE -> sunset(c)
        }
        c.restore()
        val fade = RectF(left, plate.top + 2f, left + m.emblem * 0.45f, plate.bottom - 2f)
        val tone = p.plate[1]
        c.drawRect(fade, fill(tone).apply {
            shader = LinearGradient(fade.left, 0f, fade.right, 0f, alpha(tone, 0.85f), alpha(tone, 0f), Shader.TileMode.CLAMP)
        })
        c.restore()
        c.drawPath(shape(plate, 18f * m.s), stroke(alpha(p.rim[0], 0.55f), 0.8f))
    }

    private fun stars(c: Canvas, box: RectF) = repeat(18) { i ->
        val x = box.left + (i * 61 % 89) / 89f * box.width()
        val y = box.top + (i * 37 % 53) / 53f * box.height()
        c.drawCircle(x, y, if (i % 5 == 0) 0.9f else 0.5f, fill(alpha(WHITE, 0.6f)))
    }

    private fun city(c: Canvas) {
        c.drawCircle(42f, 14f, 13f, fill(alpha(0xFFF0DCA8.toInt(), 0.12f)))
        c.drawCircle(42f, 14f, 8f, fill(0xFFF0DCA8.toInt()))
        c.drawCircle(46f, 11f, 7f, fill(0xFF1A0F48.toInt()))
        floatArrayOf(38f, 45f, 28f, 40f, 33f, 24f, 42f).forEachIndexed { i, top ->
            val x = 2f + i * 7.6f
            c.drawRect(x, top, x + 6.6f, 54f, fill(if (i % 2 == 0) 0xFF4A329C.toInt() else 0xFF35237A.toInt()))
            c.drawRect(x, top, x + 6.6f, top + 1f, fill(alpha(0xFFC4B2FF.toInt(), 0.8f)))
            repeat(if (i % 2 == 0) 3 else 1) { n ->
                c.drawRect(x + 1.5f, top + 3f + n * 5f, x + 3f, top + 5.5f + n * 5f, fill(0xFFFFD27A.toInt()))
                c.drawRect(x + 4f, top + 3f + n * 5f, x + 5.5f, top + 5.5f + n * 5f, fill(alpha(0xFFFFD27A.toInt(), 0.6f)))
            }
        }
    }

    private fun waves(c: Canvas) {
        fun ribbon(y: Float, color: Int) = c.drawPath(Path().apply {
            moveTo(0f, y + 8f)
            cubicTo(16f, y - 8f, 28f, y + 20f, 56f, y)
            lineTo(56f, y + 9f)
            cubicTo(30f, y + 28f, 18f, y + 1f, 0f, y + 14f)
            close()
        }, fill(color))
        ribbon(20f, 0xFF2A93FF.toInt())
        ribbon(30f, alpha(0xFF0A6AD8.toInt(), 0.9f))
        c.drawPath(Path().apply { moveTo(0f, 28f); cubicTo(16f, 12f, 28f, 40f, 56f, 20f) }, stroke(alpha(WHITE, 0.55f), 0.8f))
        c.drawPath(Path().apply { moveTo(0f, 38f); cubicTo(16f, 22f, 28f, 50f, 56f, 30f) }, stroke(alpha(WHITE, 0.35f), 0.8f))
    }

    private fun meter(c: Canvas) {
        c.drawRoundRect(RectF(6f, 6f, 52f, 46f), 5f, 5f, fill(0xFFF2DEAE.toInt()))
        c.drawArc(RectF(10f, 16f, 48f, 54f), 215f, 80f, false, stroke(0xFF3A2C18.toInt(), 1.2f))
        c.drawArc(RectF(10f, 16f, 48f, 54f), 295f, 30f, false, stroke(0xFFC4362A.toInt(), 1.8f))
        for (i in 0..10) {
            c.save()
            c.rotate(-40f + i * 8f, 29f, 42f)
            c.drawLine(29f, 21f, 29f, if (i % 5 == 0) 25f else 23.5f, stroke(if (i > 7) 0xFFC4362A.toInt() else 0xFF3A2C18.toInt(), 0.8f))
            c.restore()
        }
        c.drawText("VU", 10f, 40f, fill(0xFF3A2C18.toInt()).apply { textSize = 7f; isFakeBoldText = true })
        c.drawRoundRect(RectF(6f, 6f, 52f, 46f), 5f, 5f, stroke(0xFF8A7448.toInt(), 1.2f))
        c.drawLine(29f, 42f, 39f, 17f, stroke(0xFFC4362A.toInt(), 1.4f))
        c.drawCircle(29f, 42f, 4f, fill(0xFF5A6486.toInt()))
    }

    private fun vinyl(c: Canvas) {
        c.drawCircle(30f, 30f, 24f, fill(0xFF15100C.toInt()))
        for (r in 12..22 step 3) c.drawCircle(30f, 30f, r.toFloat(), stroke(alpha(WHITE, 0.1f), 0.6f))
        c.drawArc(RectF(11f, 11f, 49f, 49f), 190f, 55f, false, stroke(alpha(WHITE, 0.3f), 3f))
        c.drawCircle(30f, 30f, 9f, fill(0xFF9C3450.toInt()))
        c.drawCircle(30f, 30f, 7f, stroke(alpha(0xFFE8C66E.toInt(), 0.6f), 0.6f))
        c.drawCircle(30f, 30f, 2f, fill(0xFFE8C66E.toInt()))
        c.drawPath(Path().apply { moveTo(50f, 8f); lineTo(48f, 30f); lineTo(39f, 39f) }, stroke(0xFFE8C66E.toInt(), 2.2f))
        c.drawCircle(50f, 8f, 4f, fill(0xFFC89A48.toInt()))
    }

    private fun radar(c: Canvas) {
        c.drawCircle(29f, 27f, 24f, fill(0xFF06180C.toInt()))
        c.drawArc(RectF(7f, 5f, 51f, 49f), 270f, 56f, true, fill(alpha(0xFF6CE084.toInt(), 0.3f)))
        c.drawCircle(29f, 27f, 24f, stroke(0xFF8CE89C.toInt(), 2f))
        c.drawCircle(29f, 27f, 16f, stroke(alpha(0xFF8CE89C.toInt(), 0.45f), 0.8f))
        c.drawCircle(29f, 27f, 8f, stroke(alpha(0xFF8CE89C.toInt(), 0.45f), 0.8f))
        c.drawLine(7f, 27f, 51f, 27f, stroke(alpha(0xFF8CE89C.toInt(), 0.3f), 0.6f))
        c.drawLine(29f, 5f, 29f, 49f, stroke(alpha(0xFF8CE89C.toInt(), 0.3f), 0.6f))
        c.drawLine(29f, 27f, 47f, 15f, stroke(0xFFE6FFE0.toInt(), 1.4f))
        c.drawCircle(40f, 23f, 2f, fill(WHITE))
        c.drawCircle(19f, 37f, 1.3f, fill(WHITE))
    }

    private fun bubbles(c: Canvas) {
        fun bubble(x: Float, y: Float, r: Float) {
            c.drawCircle(x, y, r, fill(alpha(0xFF6E8CE0.toInt(), 0.75f)))
            c.drawCircle(x, y, r, stroke(alpha(WHITE, 0.7f), 0.9f))
            c.drawOval(RectF(x - r * 0.6f, y - r * 0.65f, x, y - r * 0.3f), fill(WHITE))
        }
        bubble(32f, 22f, 18f)
        bubble(10f, 40f, 8f)
        bubble(49f, 44f, 5f)
    }

    private fun aurora(c: Canvas) {
        intArrayOf(0xFF2FD8AE.toInt(), 0xFF56A8E0.toInt(), 0xFF9870F0.toInt(), 0xFFD068C0.toInt()).forEachIndexed { i, col ->
            val x = 6f + i * 13f
            c.drawLine(x, 2f + i % 2 * 5f, x - 4f, 32f, stroke(alpha(col, 0.35f), 9f))
            c.drawLine(x, 4f + i % 2 * 5f, x - 3f, 26f, stroke(alpha(col, 0.55f), 3.5f))
        }
        c.drawPath(Path().apply {
            moveTo(0f, 54f); lineTo(17f, 41f); lineTo(23f, 45f); lineTo(36f, 30f); lineTo(56f, 54f); close()
        }, fill(0xFF0C1030.toInt()))
        c.drawPath(Path().apply { moveTo(36f, 30f); lineTo(40f, 35f); lineTo(36f, 37f); lineTo(32f, 35f); close() }, fill(0xFFDCEBFF.toInt()))
    }

    private fun planet(c: Canvas) {
        val ring = RectF(5f, 22f, 55f, 38f)
        c.save()
        c.rotate(-16f, 30f, 30f)
        c.drawArc(ring, 180f, 180f, false, stroke(0xFFB88858.toInt(), 3.5f))
        c.drawCircle(30f, 28f, 16f, gradient(RectF(14f, 12f, 46f, 44f), colors(0xFFE882A0, 0xFF4A2268), diagonal = true))
        c.drawLine(16f, 24f, 44f, 24f, stroke(alpha(WHITE, 0.25f), 2.5f))
        c.drawLine(17f, 32f, 43f, 32f, stroke(alpha(WHITE, 0.15f), 1.8f))
        c.drawCircle(24f, 20f, 3.5f, fill(alpha(WHITE, 0.3f)))
        c.drawArc(ring, 0f, 180f, false, stroke(0xFFE0AC6C.toInt(), 3.5f))
        c.restore()
        c.drawCircle(8f, 9f, 3.5f, fill(0xFF86B4E4.toInt()))
    }

    private fun solids(c: Canvas) {
        c.drawRect(24f, 30f, 56f, 50f, fill(0xFF1048CC.toInt()))
        c.drawPath(Path().apply { moveTo(21f, 6f); lineTo(2f, 46f); lineTo(21f, 46f); close() }, fill(0xFFEDE5CC.toInt()))
        c.drawPath(Path().apply { moveTo(21f, 6f); lineTo(38f, 46f); lineTo(21f, 46f); close() }, fill(0xFFA89E84.toInt()))
        c.drawCircle(41f, 17f, 11f, gradient(RectF(30f, 6f, 52f, 28f), colors(0xFFFF9A5A, 0xFF8E2400), diagonal = true))
        c.drawRoundRect(RectF(8f, 45f, 54f, 50f), 2.5f, 2.5f, gradient(RectF(8f, 45f, 54f, 50f), colors(0xFFFFFFFF, 0xFF8A8674)))
    }

    private fun sunset(c: Canvas) {
        val sun = RectF(10f, 6f, 50f, 46f)
        c.drawArc(sun, 180f, 180f, true, gradient(RectF(10f, 6f, 50f, 34f), colors(0xFFFFC46A, 0xFFE0348A)))
        for (i in 0..3) c.drawRect(10f, 14f + i * 3.6f, 50f, 15f + i * 3.6f + i * 0.3f, fill(p.plate[0]))
        c.drawPath(Path().apply { moveTo(0f, 34f); lineTo(14f, 22f); lineTo(24f, 34f); close() }, fill(0xFF1A0A28.toInt()))
        c.drawPath(Path().apply { moveTo(0f, 34f); lineTo(14f, 22f); lineTo(24f, 34f) }, stroke(0xFF8C9CFF.toInt(), 0.8f))
        val grid = stroke(alpha(0xFFE0489A.toInt(), 0.75f), 0.8f)
        floatArrayOf(34f, 38f, 44f, 52f).forEach { c.drawLine(0f, it, 56f, it, grid) }
        for (i in -3..3) c.drawLine(30f + i * 4f, 34f, 30f + i * 15f, 54f, grid)
    }

    /** Muka tombol berbingkai + glif, seukuran [sizeDp] agar selalu konsentris. */
    fun keyFace(context: Context, sizeDp: Int, main: Boolean, @DrawableRes glyph: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val side = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.scale(density, density)
        val x = sizeDp / 2f
        val r = x - 1f
        val box = RectF(x - r, x - r, x + r, x + r)
        c.drawCircle(x, x + 1f, r, fill(alpha(BLACK, 0.45f)))
        c.drawCircle(x, x, r, gradient(box, p.rim, diagonal = true))
        val face = r - if (main) 2.6f else 2f
        c.drawCircle(x, x, face, gradient(box, if (main) p.play else p.side))
        c.drawOval(RectF(x - face * 0.72f, x - face * 0.92f, x + face * 0.72f, x - face * 0.12f), fill(alpha(WHITE, 0.14f)))
        context.getDrawable(glyph)?.mutate()?.let {
            c.scale(1f / density, 1f / density)
            val g = (sizeDp * (if (main) 0.43f else 0.47f) * density).toInt()
            val at = (side - g) / 2
            it.setTint(if (main) p.playGlyph else p.sideGlyph)
            it.setBounds(at, at, at + g, at + g)
            it.draw(c)
        }
        return bitmap
    }

    /** Sampul untuk ceruk bar; tanpa sampul = piringan kecil beraksen tema. [source] tidak diubah. */
    fun art(source: Bitmap?): Bitmap {
        val side = source?.let { min(it.width, it.height).coerceAtLeast(1) } ?: PLACEHOLDER_PX
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val s = side.toFloat()
        val r = s * if (p.cut == Cut.ROUND) 0.22f else 0.06f
        if (source != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            paint.shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setTranslate(-(source.width - side) / 2f, -(source.height - side) / 2f) })
            }
            c.drawRoundRect(RectF(0f, 0f, s, s), r, r, paint)
        } else {
            c.drawRoundRect(RectF(0f, 0f, s, s), r, r, gradient(RectF(0f, 0f, s, s), colors(0xFF383942, 0xFF1C1D24)))
            c.drawCircle(s / 2f, s / 2f, s * 0.22f, stroke(p.play[0], s * 0.05f))
            c.drawCircle(s / 2f, s / 2f, s * 0.06f, fill(p.play[0]))
        }
        return out
    }

    private fun alpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255f).toInt() shl 24)

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun gradient(box: RectF, stops: IntArray, diagonal: Boolean = false) = fill(stops[0]).apply {
        shader = LinearGradient(
            box.left, box.top, if (diagonal) box.right else box.left, box.bottom, stops, null, Shader.TileMode.CLAMP
        )
    }

    companion object {
        private const val NOTCH = 9f
        private const val PLACEHOLDER_PX = 160

        const val MIN_WIDTH_DP = 280

        fun of(identity: ThemeIdentity?): BarSkin = when (identity) {
            null -> KOTA
            ThemeIdentity.APPLE -> APPLE
            ThemeIdentity.TACTILE -> TACTILE
            ThemeIdentity.SKEU_DARK_LITE -> QUIET
            ThemeIdentity.CALM_RETRO -> PHOSPHOR
            ThemeIdentity.LIQUID_GLASS -> LIQUID
            ThemeIdentity.AURORA -> AURORA
            ThemeIdentity.SPACE -> SPACE
            ThemeIdentity.ULTRAMARINE -> KLEIN
            ThemeIdentity.SYNTHWAVE -> SYNTHWAVE
        }
    }
}
