package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.rudi.audioplayer.util.AmbientMotion
import com.rudi.audioplayer.util.DecorBudget
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Batch 785 — animasi tema Phosphor CRT (id tersimpan `calm_retro`), HANYA di layar Now Playing: (1) pita pindai fosfor yang turun pelan
 * (rolling scan band) dan (2) jejak osiloskop yang bergulir dengan amplitudo "bernapas". Kebijakan user: animasi hanya hidup saat Now
 * Playing tampil DAN lagu diputar, jadi jam dijalankan hanya selama gerbang [AmbientMotion.animating] terbuka; gerbang tutup = jam berhenti
 * dan gambar BEKU di bingkai terakhir (tanpa lompatan, lanjut dari jam terakhir saat hidup lagi). Dipasang `NowPlayingScreen` DI ATAS wash latar
 * dan DI BAWAH konten (tak menangkap sentuhan), karena latar root tertutup wash 75-97% opak di layar itu.
 *
 * Anggaran GPU (Batch 740): jam <= 30 fps (jeda [PhosphorMotion.FRAME_GAP_MS] >= 33 ms), tanpa blur/RenderEffect/bitmap/lapisan offscreen;
 * satu strip gradien + satu Path ~96 titik per frame; brush/Path dibangun sekali per ukuran (`drawWithCache`), jam dibaca di fase gambar (0 rekomposisi).
 */
@Composable
fun PhosphorCrtMotion(modifier: Modifier = Modifier) {
    val clock = remember { mutableFloatStateOf(0f) }
    val animated = AmbientMotion.animating
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        val base = clock.floatValue
        val origin = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now -> clock.floatValue = base + (now - origin) / PhosphorMotion.NANOS_PER_SECOND }
            delay(AmbientMotion.frameGapMs(PhosphorMotion.FRAME_GAP_MS, DecorBudget.level))
        }
    }
    // Batch 793 — AREA GAMBAR-ULANG SEMPIT: dulu satu `Spacer` layar penuh yang digambar ulang tiap frame = HWUI menandai SELURUH layar kotor
    // (log v792: gpu p90 Now Playing tetap 23 ms walau latar/konten sudah tekstur). Kini dua lapisan kecil: (1) pita = gradien statis yang
    // hanya DIGESER (`translationY` dibaca di blok lapisan, 0 gambar-ulang); (2) jejak = lapisan setinggi [PhosphorMotion.TRACE_REGION_FRACTION]
    // di sekitar garis tengah. Hanya dua pita sempit itu yang kotor per frame. Tampilan identik.
    Box(modifier = modifier) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(PhosphorMotion.BAND_FRACTION)
                .graphicsLayer {
                    val bandHeight = size.height
                    translationY = PhosphorMotion.bandTop(clock.floatValue, bandHeight / PhosphorMotion.BAND_FRACTION, bandHeight)
                }
                .drawWithCache {
                    val bandBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            PhosphorCore.copy(alpha = PhosphorMotion.BAND_ALPHA),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                    onDrawBehind { drawRect(brush = bandBrush) }
                }
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(PhosphorMotion.TRACE_REGION_FRACTION)
                .align(BiasAlignment(0f, PhosphorMotion.traceRegionBias()))
                .graphicsLayer { } // lapisan sendiri (RenderNode, tanpa tekstur): hanya area ini yang kotor tiap frame
                .drawWithCache {
                    val w = size.width
                    val regionHeight = size.height
                    val screenHeight = regionHeight / PhosphorMotion.TRACE_REGION_FRACTION
                    val trace = Path()
                    val glowStroke = Stroke(width = PhosphorMotion.GLOW_STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val lineStroke = Stroke(width = PhosphorMotion.LINE_STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    onDrawBehind {
                        val t = clock.floatValue
                        trace.reset()
                        val centerY = regionHeight / 2f
                        val amplitude = screenHeight * PhosphorMotion.TRACE_AMPLITUDE
                        for (i in 0..PhosphorMotion.TRACE_SEGMENTS) {
                            val x01 = i.toFloat() / PhosphorMotion.TRACE_SEGMENTS
                            val y = centerY - PhosphorMotion.traceOffset(x01, t) * amplitude
                            if (i == 0) trace.moveTo(0f, y) else trace.lineTo(x01 * w, y)
                        }
                        drawPath(trace, PhosphorCore.copy(alpha = PhosphorGlowAlpha * 0.35f), style = glowStroke)
                        drawPath(trace, PhosphorCore.copy(alpha = PhosphorMotion.TRACE_ALPHA), style = lineStroke)
                    }
                }
        )
    }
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
