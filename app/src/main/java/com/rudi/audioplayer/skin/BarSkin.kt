package com.rudi.audioplayer.skin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.widget.CrtFrameGeometry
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
    val capsule = (heightDp - 8f).coerceIn(MIN_CAPSULE, MAX_CAPSULE)
    val slot = capsule * 0.73f
    val s = slot / 54f
    val pad = 2f + capsule * 0.115f
    val art = slot - 6f * s
    val pill = 112f * s
    val sideKey = (30f * s).toInt()
    val playKey = (42f * s).toInt()
    val plate = widthDp - 2f * pad - slot - 2f * GAP - pill
    /** Satuan pratinjau dalam dp (tinggi kapsul = 158). */
    val unit = capsule / 158f
    val emblem = min(116f * unit, plate * 0.45f)

    /** Judul berhenti sebelum emblem. */
    /** Lajur kiri pelat (46 satuan pratinjau) disisakan untuk detail tema. */
    val textStart = 46f * unit
    val textEnd = emblem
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
        val body = RectF(2f, mid - m.capsule / 2f, w - 2f, mid + m.capsule / 2f)
        shell(c, body, m)
        val top = mid - m.slot / 2f
        val bottom = top + m.slot
        val art = RectF(m.pad, top, m.pad + m.slot, bottom)
        val pill = RectF(w - m.pad - m.pill, top, w - m.pad, bottom)
        val plate = RectF(art.right + BarMetrics.GAP, top, pill.left - BarMetrics.GAP, bottom)
        artSlot(c, art, m.s)
        panel(c, plate, 18f * m.s, p.plate)
        panel(c, pill, m.slot / 2f, p.pill)
        // Detail dan emblem digambar dalam satuan pratinjau.
        c.save()
        c.translate(body.left, body.top)
        c.scale(m.unit, m.unit)
        fun units(r: RectF) = RectF(
            (r.left - body.left) / m.unit, (r.top - body.top) / m.unit, (r.right - body.left) / m.unit, (r.bottom - body.top) / m.unit
        )
        val pillU = units(pill)
        val plateU = units(plate)
        BarScenery(c, this).details(plateU, pillU, pillU.centerX(), pillU.centerY(), m.playKey / 2f / m.unit)
        c.restore()
        emblem(c, plate, m)
        return bitmap
    }

    /** Kapsul bertepi tebal: bayangan jatuh, sisi bawah gelap, badan berlingkungan, bibir bevel. */
    private fun shell(c: Canvas, box: RectF, m: BarMetrics) {
        val r = box.height() / 2f
        val rim = m.capsule * 0.065f
        c.drawRoundRect(RectF(box).apply { offset(0f, DEPTH + 1f) }, r, r, fill(alpha(BLACK, 0.45f)))
        c.drawRoundRect(RectF(box).apply { offset(0f, DEPTH) }, r, r, fill(p.rim[2]))
        c.drawRoundRect(box, r, r, bevel(box))
        val inner = RectF(box).apply { inset(rim, rim) }
        c.drawRoundRect(inner, r - rim, r - rim, gradient(inner, p.body))
        c.save()
        c.clipPath(Path().apply { addRoundRect(inner, r - rim, r - rim, Path.Direction.CW) })
        c.translate(box.left, box.top)
        c.scale(m.unit, m.unit)
        BarScenery(c, this).environment(box.width() / m.unit)
        c.restore()
        c.drawRoundRect(inner, r - rim, r - rim, stroke(alpha(BLACK, 0.55f), 1.4f))
        val lip = RectF(box).apply { inset(0.8f, 0.8f) }
        c.drawRoundRect(lip, r, r, stroke(alpha(WHITE, 0.4f), 0.6f))
    }

    private fun bevel(box: RectF) = fill(p.rim[1]).apply {
        shader = LinearGradient(
            box.left, box.top, box.left + box.height() * 0.25f, box.bottom,
            intArrayOf(p.rim[0], p.rim[1], p.rim[2], p.rim[1]), floatArrayOf(0f, 0.3f, 0.75f, 1f), Shader.TileMode.CLAMP
        )
    }

    private fun artSlot(c: Canvas, box: RectF, scale: Float) {
        val r = if (p.cut == Cut.ROUND) 14f else 4f
        c.drawPath(shape(RectF(box).apply { offset(0f, 2f) }, r), fill(alpha(BLACK, 0.5f)))
        c.drawPath(shape(box, r), bevel(box))
        val inner = RectF(box).apply { inset(3f * scale - 0.5f, 3f * scale - 0.5f) }
        c.drawRoundRect(inner, r - 2f, r - 2f, fill(0xFF22232B.toInt()))
    }

    /** Panel timbul yang sedikit tembus agar lingkungan bingkai tetap terbaca. */
    private fun panel(c: Canvas, box: RectF, round: Float, colors: IntArray) {
        val path = shape(box, round)
        c.drawPath(shape(RectF(box).apply { offset(0f, 2.5f) }, round), fill(alpha(BLACK, 0.45f)))
        c.drawPath(path, gradient(box, IntArray(colors.size) { alpha(colors[it], 0.76f) }))
        c.save()
        c.clipPath(path)
        c.drawRect(box.left, box.top, box.right, box.top + 6f, gradient(RectF(box.left, box.top, box.right, box.top + 6f),
            intArrayOf(alpha(BLACK, 0.55f), alpha(BLACK, 0f))))
        c.restore()
        c.drawPath(path, stroke(p.rim[1], 2f).apply { shader = bevel(box).shader })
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

    /** Emblem kanan pelat dengan bayangan jatuh agar tampak menonjol. */
    private fun emblem(c: Canvas, plate: RectF, m: BarMetrics) {
        val scale = m.emblem / 116f
        c.save()
        c.clipPath(shape(plate, 18f * m.s))
        c.translate(plate.right - m.emblem - 2f, plate.bottom - 112f * scale)
        c.drawOval(RectF(m.emblem * 0.08f, 100f * scale - 5f, m.emblem, 112f * scale + 2f), fill(alpha(BLACK, 0.45f)))
        c.scale(scale, scale)
        BarScenery(c, this).emblem()
        c.restore()
    }

    /** Muka tombol berbingkai + glif, seukuran [sizeDp] agar selalu konsentris. */
    fun keyFace(context: Context, sizeDp: Int, main: Boolean, @DrawableRes glyph: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val side = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.scale(density, density)
        val x = sizeDp / 2f
        val r = x - 2f
        val y = x - 1f
        val box = RectF(x - r, y - r, x + r, y + r)
        c.drawCircle(x, y + 3f, r, fill(alpha(BLACK, 0.5f)))
        c.drawCircle(x, y + 2f, r, fill(p.rim[2]))
        c.drawCircle(x, y, r, bevel(box))
        val face = r - if (main) 2.6f else 2f
        c.drawCircle(x, y, face + 0.8f, fill(alpha(BLACK, 0.4f)))
        val colors = if (main) p.play else p.side
        c.drawCircle(x, y + 0.4f, face, fill(colors[1]).apply {
            shader = RadialGradient(x - face * 0.2f, y - face * 0.45f, face * 1.6f, colors, null, Shader.TileMode.CLAMP)
        })
        c.drawOval(RectF(x - face * 0.6f, y - face * 0.85f, x + face * 0.6f, y - face * 0.2f), fill(alpha(WHITE, 0.3f)))
        context.getDrawable(glyph)?.mutate()?.let {
            c.scale(1f / density, 1f / density)
            val g = (sizeDp * (if (main) 0.43f else 0.47f) * density).toInt()
            val at = (side - g) / 2
            val up = density.toInt()
            it.setTint(if (main) p.playGlyph else p.sideGlyph)
            it.setBounds(at, at - up, at + g, at - up + g)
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
        c.save()
        if (p.cut == Cut.CHAMFER) {
            // Sudut sampul ikut serong agar tidak menyembul dari bingkainya.
            val n = s * ART_NOTCH
            c.clipPath(Path().apply {
                moveTo(n, 0f); lineTo(s, 0f); lineTo(s, s - n); lineTo(s - n, s); lineTo(0f, s); lineTo(0f, n); close()
            })
        }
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
        c.restore()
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
        private const val ART_NOTCH = 0.2f
        private const val PLACEHOLDER_PX = 160

        const val MIN_WIDTH_DP = 280
        private const val DEPTH = 3f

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
