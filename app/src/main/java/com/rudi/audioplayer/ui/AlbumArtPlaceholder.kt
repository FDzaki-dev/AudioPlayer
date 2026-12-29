package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.rudi.audioplayer.ui.theme.drawSynthArtwork
import com.rudi.audioplayer.ui.theme.isSynthwaveTheme

/**
 * Batch 778 — placeholder "tanpa sampul": piringan hitam + lengan pemutar bergaya 3D, warna mengikuti `colorScheme` tema.
 * Statis (tanpa animasi/blur/bitmap); warna rata dan geometri di-cache per ukuran (`drawWithCache`) agar murah di daftar panjang.
 * Bentuk tepi tetap milik pemanggil (clip pada modifier [AlbumArt]); seluruh elemen muat di dalam klip lingkaran.
 */
@Composable
internal fun BoxScope.AlbumArtPlaceholder() {
    if (isSynthwaveTheme()) {
        Spacer(modifier = Modifier.matchParentSize().drawBehind { drawSynthArtwork() })
        return
    }
    val scheme = MaterialTheme.colorScheme
    val base = scheme.surfaceVariant
    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val metal = lerp(base, scheme.onSurface, 0.8f)
    Spacer(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val art = VinylArt(size, base, accent, onAccent, metal)
                onDrawBehind { with(art) { drawVinyl() } }
            }
    )
}

/** Geometri + warna satu ukuran; `d` = sisi pendek dan komposisi dipusatkan (kotak 32x44dp tetap proporsional). */
private class VinylArt(
    canvas: Size,
    base: Color,
    private val accent: Color,
    private val onAccent: Color,
    private val metal: Color
) {
    private val d = canvas.minDimension
    private val origin = Offset((canvas.width - d) / 2f, (canvas.height - d) / 2f)

    // Nama sengaja bukan `center`: di fungsi ekstensi DrawScope, `center` milik DrawScope yang menang.
    private val disc = at(0.47f, 0.53f)
    private val discRadius = d * 0.37f
    private val labelRadius = discRadius * 0.46f
    private val discTopLeft = disc - Offset(discRadius, discRadius)
    private val discSize = Size(discRadius * 2f, discRadius * 2f)

    private val backdrop = lerp(base, accent, 0.14f)
    private val vinyl = lerp(Color.Black, accent, 0.16f)
    private val labelShade = lerp(accent, Color.Black, 0.22f)

    // Segitiga kanan-bawah bertepi keras = ilusi cahaya dari kiri-atas. Dibangun sekali per ukuran.
    private val shade = Path().apply {
        moveTo(canvas.width, 0f)
        lineTo(canvas.width, canvas.height)
        lineTo(0f, canvas.height)
        close()
    }

    private fun at(x: Float, y: Float) = Offset(origin.x + d * x, origin.y + d * y)

    fun DrawScope.drawVinyl() {
        if (d <= 0f) return
        drawRect(color = backdrop)
        drawPath(shade, Color.Black, alpha = 0.14f)
        drawDisc()
        drawNote()
        val shadow = Color.Black.copy(alpha = 0.26f)
        drawTonearm(Offset(d * 0.015f, d * 0.025f), shadow, shadow)
        drawTonearm(Offset.Zero, metal, metal)
        val pivot = at(0.81f, 0.20f)
        drawCircle(color = metal, radius = d * 0.062f, center = pivot)
        drawCircle(color = accent, radius = d * 0.028f, center = pivot)
    }

    private fun DrawScope.drawDisc() {
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = discRadius * 1.02f,
            center = disc + Offset(d * 0.025f, d * 0.04f)
        )
        drawCircle(color = vinyl, radius = discRadius, center = disc)
        // Pantulan khas piringan: dua juring terang berseberangan.
        val sheen = Color.White.copy(alpha = 0.07f)
        drawArc(sheen, 195f, 50f, useCenter = true, topLeft = discTopLeft, size = discSize)
        drawArc(sheen, 15f, 50f, useCenter = true, topLeft = discTopLeft, size = discSize)
        val groove = Stroke(width = (d * 0.007f).coerceAtLeast(1f))
        val grooveColor = Color.White.copy(alpha = 0.11f)
        drawCircle(color = grooveColor, radius = discRadius * 0.82f, center = disc, style = groove)
        drawCircle(color = grooveColor, radius = discRadius * 0.66f, center = disc, style = groove)
        // Bibir cahaya kiri-atas (terang) dan kanan-bawah (redup) = kesan timbul.
        val rim = Stroke(width = (d * 0.014f).coerceAtLeast(1f), cap = StrokeCap.Round)
        drawArc(Color.White.copy(alpha = 0.38f), 180f, 100f, useCenter = false, topLeft = discTopLeft, size = discSize, style = rim)
        drawArc(Color.White.copy(alpha = 0.14f), 10f, 70f, useCenter = false, topLeft = discTopLeft, size = discSize, style = rim)
        // Label: cakram gelap + cakram aksen digeser ke arah cahaya = sabit bayangan tanpa gradien.
        drawCircle(color = labelShade, radius = labelRadius, center = disc)
        val lift = labelRadius * 0.10f
        drawCircle(color = accent, radius = labelRadius - lift, center = disc - Offset(lift, lift))
    }

    /** Not balok pada label: geometri ikon Material `MusicNote` (grid 24). */
    private fun DrawScope.drawNote() {
        val s = d * 0.25f / 24f
        val start = disc - Offset(12f * s, 12f * s)
        drawCircle(color = onAccent, radius = 4f * s, center = start + Offset(10f * s, 17f * s))
        drawRect(color = onAccent, topLeft = start + Offset(12f * s, 3f * s), size = Size(2f * s, 14f * s))
        drawRect(color = onAccent, topLeft = start + Offset(12f * s, 3f * s), size = Size(6f * s, 4f * s))
    }

    private fun DrawScope.drawTonearm(shift: Offset, arm: Color, head: Color) {
        val pivot = at(0.81f, 0.20f) + shift
        val elbow = at(0.80f, 0.45f) + shift
        val tip = at(0.71f, 0.56f) + shift
        drawLine(arm, pivot, elbow, strokeWidth = d * 0.032f, cap = StrokeCap.Round)
        drawLine(arm, elbow, tip, strokeWidth = d * 0.032f, cap = StrokeCap.Round)
        drawLine(head, elbow + (tip - elbow) * 0.55f, tip, strokeWidth = d * 0.062f, cap = StrokeCap.Round)
    }
}
