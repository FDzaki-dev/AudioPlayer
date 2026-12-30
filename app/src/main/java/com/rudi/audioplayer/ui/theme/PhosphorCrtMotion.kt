package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Hiasan tema Phosphor CRT di Now Playing, statis: satu pita pindai bergradien + satu jejak osiloskop beku (t = 0).
 * Tanpa jam; brush dan Path dibangun sekali per ukuran.
 */
@Composable
fun PhosphorCrtMotion(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val trace = Path()
            val centerY = size.height * PhosphorMotion.TRACE_CENTER
            val amplitude = size.height * PhosphorMotion.TRACE_AMPLITUDE
            for (i in 0..PhosphorMotion.TRACE_SEGMENTS) {
                val x01 = i.toFloat() / PhosphorMotion.TRACE_SEGMENTS
                val y = centerY - PhosphorMotion.traceOffset(x01, 0f) * amplitude
                if (i == 0) trace.moveTo(0f, y) else trace.lineTo(x01 * size.width, y)
            }
            val glow = Stroke(width = PhosphorMotion.GLOW_STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val line = Stroke(width = PhosphorMotion.LINE_STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bandSize = Size(size.width, size.height * PhosphorMotion.BAND_FRACTION)
            val bandTop = size.height * 0.28f
            val band = Brush.verticalGradient(
                colors = listOf(Color.Transparent, PhosphorCore.copy(alpha = PhosphorMotion.BAND_ALPHA), Color.Transparent),
                startY = bandTop,
                endY = bandTop + bandSize.height
            )
            onDrawBehind {
                drawRect(band, Offset(0f, bandTop), bandSize)
                drawPath(trace, PhosphorCore.copy(alpha = PhosphorGlowAlpha * 0.35f), style = glow)
                drawPath(trace, PhosphorCore.copy(alpha = PhosphorMotion.TRACE_ALPHA), style = line)
            }
        }
    )
}

/** Angka + matematika murni animasi Phosphor CRT (JVM, diuji `PhosphorCrtMotionTest`). */
internal object PhosphorMotion {
    const val NANOS_PER_SECOND = 1_000_000_000f

    /** Jeda antar-frame jam (ms): >= 33 = maks 30 fps (penjaga `DecorBudgetTest`). */
    const val FRAME_GAP_MS = 33L

    /** Satu putaran pita pindai dari atas ke bawah (detik). */
    const val BAND_PERIOD_S = 7f

    /** Tinggi pita = pecahan tinggi layar, dan alpha puncak gradiennya. */
    const val BAND_FRACTION = 0.16f
    const val BAND_ALPHA = 0.07f

    /** Jejak osiloskop: posisi tengah + amplitudo (pecahan tinggi), jumlah segmen garis, siklus gelombang selebar layar, kecepatan gulir (Hz). */
    const val TRACE_CENTER = 0.72f
    const val TRACE_AMPLITUDE = 0.045f
    const val TRACE_SEGMENTS = 96
    const val TRACE_CYCLES = 2.5f
    const val TRACE_SPEED_HZ = 0.15f
    const val TRACE_ALPHA = 0.30f
    const val GLOW_STROKE_DP = 5f
    const val LINE_STROKE_DP = 1.5f

    /** Batas atas |[traceOffset]|: sin + 0,35 sin <= 1,35 (dikali kembang-kempis <= 1 dan selubung <= 1). */
    const val TRACE_PEAK = 1.35f

    /** Tinggi lapisan jejak = pecahan tinggi layar, berpusat di [TRACE_CENTER]; harus memuat puncak jejak + setengah tebal pendar (diuji). */
    const val TRACE_REGION_FRACTION = 0.16f

    /** Bias vertikal `BiasAlignment` agar tengah lapisan jejak tepat di [TRACE_CENTER] (pecahan tinggi induk). */
    fun traceRegionBias(): Float = 2f * (TRACE_CENTER - TRACE_REGION_FRACTION / 2f) / (1f - TRACE_REGION_FRACTION) - 1f

    /** Sisi atas pita pada detik [t]: mulai tepat di atas layar (-[bandHeight]) lalu turun sampai lepas di bawah ([height]), lalu mengulang. */
    fun bandTop(t: Float, height: Float, bandHeight: Float): Float {
        val cycle = t / BAND_PERIOD_S
        val progress = cycle - floor(cycle)
        return progress * (height + bandHeight) - bandHeight
    }

    /** Simpangan jejak (tanpa satuan, |nilai| <= [TRACE_PEAK]) di posisi [x01] (0..1) pada detik [t]; nol di kedua tepi (selubung sin(pi x)). */
    fun traceOffset(x01: Float, t: Float): Float {
        val angle = (2.0 * PI * (x01 * TRACE_CYCLES - t * TRACE_SPEED_HZ)).toFloat()
        val signal = sin(angle) + 0.35f * sin(2.7f * angle + 1.3f)
        val breathe = 0.65f + 0.35f * sin(t * 0.9f)
        val envelope = sin(PI * x01).toFloat()
        return signal * breathe * envelope
    }
}
