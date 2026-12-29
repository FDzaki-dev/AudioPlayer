package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Batch 781 — ORNAMEN LATAR lima identitas yang tadinya hampa (user: "Perbanyak ornamen di seluruh tema yang masih hampa", "Perkuat
// masing-masing identitas tema"; urutan: Apple, Tactile, Calm Retro, Liquid Glass, Aurora). Tiap identitas = satu motif yang memang
// miliknya, bukan hiasan generik:
//  - APPLE       : cincin aktivitas (trek tipis + busur tebal) di pojok kanan-atas + halo aksen lembut kiri-bawah. Sengaja paling jarang.
//  - TACTILE     : pita kaca diagonal, penggaris putar bergerigi di tepi kanan, braket bezel di empat sudut.
//  - CALM_RETRO  : (Batch 783, PHOSPHOR CRT) graticule titik osiloskop, gelombang sinus fosfor + penanda puncak amber di sepertiga bawah,
//                  vignette tepi tabung, empat sekrup sudut bodi monitor, kisi ventilasi + LED daya amber di kanan-atas.
//  - LIQUID_GLASS: bola kaca bersorot (gradien radial + bibir + kilau) dan dua kapsul garis miring.
//  - AURORA      : tiga tirai pita aurora (hijau, teal, ungu) + bintang + pendar cakrawala.
// ANGGARAN GPU (Batch 740; perangkat Mali jank bila ornamen digambar ulang tiap frame): SEMUA statis. 0 animasi, 0 blur/RenderEffect, 0 bitmap;
// seluruh lapisan = `CompositingStrategy.Offscreen` sehingga digambar SEKALI lalu dikomposit sebagai satu tekstur (pola `UltramarineWellBackdrop`).
// Geometri dihitung sekali per ukuran (`drawWithCache`); titik massal lewat satu `drawPoints`.
// Batch 782 — SENGAJA TIDAK mengikuti `DecorBudget`: Batch 781 sempat menyembunyikan seluruh lapisan di level MINIMAL, padahal `FrameMonitor`
// menurunkan level setelah rentetan gulir berat di perangkat Mali => motif "kadang muncul kadang nggak" (user). Lapisan Offscreen statis berbiaya
// per-frame tetap (satu tekstur ter-cache), isinya tak mengubah biaya itu; menyembunyikannya tak menghemat apa pun selain motifnya.
// Alpha sengaja rendah (<= 0,22) agar teks di atasnya tetap terbaca; nilai awal = simulasi, BELUM dituning di perangkat.

/** Identitas yang memakai [ThemeOrnamentBackdrop]. Space + Klein punya latar sendiri (`SpaceCosmosBackdrop`, `UltramarineWellBackdrop`); Neumorphism = ruang art-deco (Batch 865). */
internal enum class OrnamentTheme {
    APPLE, TACTILE, CALM_RETRO, LIQUID_GLASS, AURORA, NEUMORPHISM;

    companion object {
        fun of(identity: ThemeIdentity): OrnamentTheme? = when (identity) {
            ThemeIdentity.APPLE -> APPLE
            ThemeIdentity.TACTILE -> TACTILE
            ThemeIdentity.CALM_RETRO -> CALM_RETRO
            ThemeIdentity.LIQUID_GLASS -> LIQUID_GLASS
            ThemeIdentity.AURORA -> AURORA
            ThemeIdentity.SKEU_DARK_LITE -> NEUMORPHISM
            else -> null
        }
    }
}

/** Hitungan murni (diuji di JVM): batas jumlah titik kisi dan sudut gerigi radar. */
internal object OrnamentMath {
    /** Batas atas titik kisi Calm Retro agar satu `drawPoints` tetap kecil di layar sangat tinggi. */
    const val MAX_GRID_POINTS = 4_000

    /** Jumlah kolom x baris kisi berjarak [step] (>= 1) yang menutupi [width] x [height]; tak pernah melewati [MAX_GRID_POINTS]. */
    fun gridSize(width: Float, height: Float, step: Float): Pair<Int, Int> {
        if (width <= 0f || height <= 0f || step <= 0f) return 0 to 0
        var cols = (width / step).toInt() + 1
        var rows = (height / step).toInt() + 1
        while (cols * rows > MAX_GRID_POINTS && rows > 1) rows--
        while (cols * rows > MAX_GRID_POINTS && cols > 1) cols--
        return cols to rows
    }

    /** Sudut (derajat) gerigi dari [from] sampai [to] (inklusif) tiap [step] derajat. */
    fun tickAngles(from: Float, to: Float, step: Float): List<Float> {
        if (step <= 0f || to < from) return emptyList()
        val out = ArrayList<Float>()
        var a = from
        while (a <= to + 0.001f) {
            out.add(a)
            a += step
        }
        return out
    }
}

/** True bila identitas aktif memakai latar ornamen: Scaffold AppNavHost harus transparan agar lapisan ini terlihat. */
@Composable
fun hasOrnamentBackdrop(): Boolean {
    val primary = MaterialTheme.colorScheme.primary
    return primary == AppleAccent || primary == AppleAccentLight ||
        isTactileTheme() || isCalmRetroTheme() || isLiquidGlassTheme() || isAuroraTheme()
}

/**
 * Latar ornamen statis. Anak PERTAMA `Box` root (MainActivity) = tergambar di belakang semua layar; Scaffold dibuat transparan
 * lewat [hasOrnamentBackdrop]. Identitas selain lima yang terdaftar di [OrnamentTheme]: tidak menggambar apa pun.
 */
@Composable
fun ThemeOrnamentBackdrop(identity: ThemeIdentity) {
    val kind = OrnamentTheme.of(identity)
    if (kind == null) return
    // Calm Retro + Aurora terkunci gelap (skema warna selalu gelap walau sistem terang), jadi tak mengikuti `LocalIsDarkTheme`.
    val dark = LocalIsDarkTheme.current || kind == OrnamentTheme.CALM_RETRO || kind == OrnamentTheme.AURORA
    // Quiet Luxury: garis emas (tersier) di gelap, burgundy di terang agar tetap terbaca.
    val accent = if (kind == OrnamentTheme.NEUMORPHISM && dark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    // Garis tipis Neumorphism digambar langsung: lapisan offscreen seluas layar justru menambah 1 lapis komposit penuh.
    val cached = kind != OrnamentTheme.NEUMORPHISM
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { if (cached) compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val art = OrnamentArt(kind, size, dark, accent, density)
                onDrawBehind { with(art) { drawOrnaments() } }
            }
    )
}

/** Geometri satu ukuran; `dp` = piksel per dp, `k` = pengali alpha (mode terang sedikit lebih rendah di atas latar putih). */
private class OrnamentArt(
    private val kind: OrnamentTheme,
    canvas: Size,
    private val dark: Boolean,
    private val accent: Color,
    private val dp: Float
) {
    private val w = canvas.width
    private val h = canvas.height
    private val k = if (dark) 1f else 0.8f

    // Titik massal dibangun SEKALI per ukuran (bukan tiap gambar).
    private val retroGrid: List<Offset> = if (kind == OrnamentTheme.CALM_RETRO) {
        val step = 28f * dp
        val (cols, rows) = OrnamentMath.gridSize(w, h, step)
        val inset = 14f * dp
        buildList { for (c in 0 until cols) for (r in 0 until rows) add(Offset(inset + c * step, inset + r * step)) }
    } else {
        emptyList()
    }
    // Batch 783 — gelombang osiloskop Phosphor CRT: sinus 3,5 siklus di sepertiga bawah; Path dibangun SEKALI per ukuran.
    private val scopeMidY = h * 0.80f
    private val scopeAmp = h * 0.032f
    private val scopeCycles = 3.5f
    private val scopeWave: Path? = if (kind == OrnamentTheme.CALM_RETRO) {
        Path().apply {
            val step = 4f * dp
            moveTo(0f, scopeMidY)
            var x = 0f
            while (x <= w) {
                lineTo(x, scopeMidY - scopeAmp * sin(x / w * scopeCycles * 2f * Math.PI.toFloat()))
                x += step
            }
        }
    } else {
        null
    }
    private val stars: List<Offset> = if (kind == OrnamentTheme.AURORA) {
        val rnd = Random(7)
        List(46) { Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.55f) }
    } else {
        emptyList()
    }
    private val brightStars: List<Offset> = if (kind == OrnamentTheme.AURORA) {
        val rnd = Random(11)
        List(9) { Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.42f) }
    } else {
        emptyList()
    }

    fun DrawScope.drawOrnaments() {
        if (w <= 0f || h <= 0f) return
        when (kind) {
            OrnamentTheme.APPLE -> drawApple()
            OrnamentTheme.TACTILE -> drawTactile()
            OrnamentTheme.CALM_RETRO -> drawCalmRetro()
            OrnamentTheme.LIQUID_GLASS -> drawLiquidGlass()
            OrnamentTheme.AURORA -> drawAurora()
            OrnamentTheme.NEUMORPHISM -> drawNeumorphism()
        }
    }

    // NEUMORPHISM — ruang "old money": kipas art-deco di sudut kanan-atas + panel dinding berbingkai ganda. Garis rata saja.
    private fun DrawScope.drawNeumorphism() {
        val line = Stroke(width = 1f * dp)
        val corner = Offset(w, 0f)
        for (i in 1..4) drawCircle(accent.copy(alpha = 0.16f * k), radius = w * 0.12f * i, center = corner, style = line)
        for (deg in 90..180 step 15) {
            val rad = deg * Math.PI.toFloat() / 180f
            val dir = Offset(cos(rad), sin(rad))
            drawLine(accent.copy(alpha = 0.12f * k), corner + dir * (w * 0.12f), corner + dir * (w * 0.48f), strokeWidth = 1f * dp)
        }
        for ((inset, alpha) in listOf(10f * dp to 0.18f, 16f * dp to 0.10f)) {
            drawRect(
                accent.copy(alpha = alpha * k),
                topLeft = Offset(inset, h * 0.58f + inset),
                size = Size(w - 2f * inset, h * 0.42f - 2f * inset),
                style = line
            )
        }
        // Batch 866 — ornamen berlian emas di tengah garis atas panel.
        val c = Offset(w / 2f, h * 0.58f + 10f * dp)
        val r = 5f * dp
        val diamond = Path().apply {
            moveTo(c.x, c.y - r)
            lineTo(c.x + r, c.y)
            lineTo(c.x, c.y + r)
            lineTo(c.x - r, c.y)
            close()
        }
        drawPath(diamond, accent.copy(alpha = 0.55f * k))
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // APPLE — cincin aktivitas
    // ---------------------------------------------------------------------------------------------------------------------------
    private fun DrawScope.drawApple() {
        val ringCenter = Offset(w * 0.90f, h * 0.085f)
        val radii = floatArrayOf(w * 0.15f, w * 0.25f, w * 0.35f)
        val sweeps = floatArrayOf(270f, 205f, 140f)
        val arcAlpha = floatArrayOf(0.20f, 0.15f, 0.11f)
        for (i in radii.indices) {
            val r = radii[i]
            drawCircle(color = accent.copy(alpha = 0.07f * k), radius = r, center = ringCenter, style = Stroke(width = 5f * dp))
            drawArc(
                color = accent.copy(alpha = arcAlpha[i] * k),
                startAngle = -90f,
                sweepAngle = sweeps[i],
                useCenter = false,
                topLeft = ringCenter - Offset(r, r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 5f * dp, cap = StrokeCap.Round)
            )
        }
        val halo = Offset(w * 0.04f, h * 0.93f)
        val haloRadius = w * 0.55f
        // Halo bertingkat: tiga cakram rata sepusat.
        for (i in 0 until 3) {
            drawCircle(color = accent.copy(alpha = 0.04f * k), radius = haloRadius * (1f - 0.27f * i), center = halo)
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // TACTILE — kaca premium + kontrol taktil
    // ---------------------------------------------------------------------------------------------------------------------------
    private fun DrawScope.drawTactile() {
        val glass = if (dark) Color.White else MidnightBlue
        // Tiga pita kaca (jajar genjang) naik ke kanan: posisi-x dasar, lebar, alpha.
        val bands = arrayOf(floatArrayOf(0.06f, 0.20f, 0.060f), floatArrayOf(0.44f, 0.12f, 0.045f), floatArrayOf(0.80f, 0.08f, 0.035f))
        val skew = w * 0.55f
        for (b in bands) {
            val x0 = w * b[0]
            val x1 = w * (b[0] + b[1])
            val path = Path().apply {
                moveTo(x0, h)
                lineTo(x1, h)
                lineTo(x1 + skew, 0f)
                lineTo(x0 + skew, 0f)
                close()
            }
            drawPath(path, glass.copy(alpha = b[2] * 0.5f * k))
            drawLine(glass.copy(alpha = b[2] * 1.6f * k), Offset(x0, h), Offset(x0 + skew, 0f), strokeWidth = 1f * dp)
        }
        // Penggaris putar bergerigi di tepi kanan (gerigi besar tiap 6).
        val ticks = 49
        val x = w - 6f * dp
        for (i in 0 until ticks) {
            val y = h * (0.08f + 0.84f * i / (ticks - 1))
            val major = i % 6 == 0
            val len = (if (major) 12f else 6f) * dp
            drawLine(accent.copy(alpha = (if (major) 0.20f else 0.11f) * k), Offset(x - len, y), Offset(x, y), strokeWidth = 1f * dp)
        }
        // Braket bezel di empat sudut.
        val inset = 16f * dp
        val arm = 20f * dp
        val bracket = accent.copy(alpha = 0.16f * k)
        val stroke = 1.5f * dp
        drawLine(bracket, Offset(inset, inset), Offset(inset + arm, inset), strokeWidth = stroke)
        drawLine(bracket, Offset(inset, inset), Offset(inset, inset + arm), strokeWidth = stroke)
        drawLine(bracket, Offset(w - inset, inset), Offset(w - inset - arm, inset), strokeWidth = stroke)
        drawLine(bracket, Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeWidth = stroke)
        drawLine(bracket, Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeWidth = stroke)
        drawLine(bracket, Offset(inset, h - inset), Offset(inset, h - inset - arm), strokeWidth = stroke)
        drawLine(bracket, Offset(w - inset, h - inset), Offset(w - inset - arm, h - inset), strokeWidth = stroke)
        drawLine(bracket, Offset(w - inset, h - inset), Offset(w - inset, h - inset - arm), strokeWidth = stroke)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // CALM RETRO — Lo-Fi Sci-Fi: kisi titik + radar HUD
    // ---------------------------------------------------------------------------------------------------------------------------
    private fun DrawScope.drawCalmRetro() {
        // 1) Graticule osiloskop: kisi titik phosphor-dim (dibangun sekali di `retroGrid`).
        drawPoints(retroGrid, PointMode.Points, PhosphorDim.copy(alpha = 0.55f), strokeWidth = 2f * dp, cap = StrokeCap.Round)
        // 2) Gelombang fosfor: sumbu tengah, pendar lebar lembut (`--glow-soft`), garis inti, penanda puncak amber.
        val wave = scopeWave
        if (wave != null) {
            drawLine(PhosphorDim.copy(alpha = 0.50f), Offset(0f, scopeMidY), Offset(w, scopeMidY), strokeWidth = 1f * dp)
            drawPath(wave, PhosphorCore.copy(alpha = PhosphorGlowAlpha * 0.5f), style = Stroke(width = 7f * dp))
            drawPath(wave, PhosphorCore.copy(alpha = 0.16f), style = Stroke(width = 1.8f * dp, cap = StrokeCap.Round))
            for (n in 0 until 4) {
                val cx = w * (0.25f + n) / scopeCycles
                if (cx < w) {
                    val top = scopeMidY - scopeAmp
                    drawLine(PhosphorAmber.copy(alpha = 0.30f), Offset(cx - 6f * dp, top - 5f * dp), Offset(cx + 6f * dp, top - 5f * dp), strokeWidth = 1.6f * dp, cap = StrokeCap.Round)
                }
            }
        }
        // 3) Kisi ventilasi + LED daya amber di kanan-atas.
        val louverW = 44f * dp
        val louverX = w - 28f * dp - louverW
        for (i in 0 until 6) {
            val y = 60f * dp + i * 6f * dp
            drawLine(PhosphorDim.copy(alpha = 0.70f), Offset(louverX, y), Offset(louverX + louverW, y), strokeWidth = 2.2f * dp, cap = StrokeCap.Round)
        }
        val led = Offset(louverX - 16f * dp, 60f * dp + 15f * dp)
        drawCircle(color = PhosphorAmber.copy(alpha = 0.08f), radius = 12f * dp, center = led)
        drawCircle(color = PhosphorAmber.copy(alpha = 0.12f), radius = 7f * dp, center = led)
        drawCircle(color = PhosphorAmber.copy(alpha = 0.60f), radius = 3f * dp, center = led)
        // 4) Sekrup sudut bodi monitor (kepala Phillips, silang miring).
        val screwR = 6f * dp
        val screwInset = 18f * dp
        val cross = screwR * 0.55f
        for (cx in floatArrayOf(screwInset, w - screwInset)) {
            for (cy in floatArrayOf(screwInset, h - screwInset)) {
                val c = Offset(cx, cy)
                drawCircle(color = PhosphorCasing, radius = screwR, center = c)
                drawCircle(color = PhosphorDim.copy(alpha = 0.75f), radius = screwR, center = c, style = Stroke(width = 1.2f * dp))
                drawLine(PhosphorDim.copy(alpha = 0.80f), c + Offset(-cross, -cross), c + Offset(cross, cross), strokeWidth = 1.4f * dp, cap = StrokeCap.Round)
                drawLine(PhosphorDim.copy(alpha = 0.80f), c + Offset(-cross, cross), c + Offset(cross, -cross), strokeWidth = 1.4f * dp, cap = StrokeCap.Round)
            }
        }
        // 5) Vignette tepi tabung kaca: terakhir, supaya ikut menggelapkan ornamen di pinggir.
        // Bingkai bertingkat: dua garis tebal di tepi, mata membacanya sebagai lengkung tabung.
        for (i in 1..2) {
            val band = 9f * dp * i
            drawRect(color = Color.Black.copy(alpha = 0.14f), size = Size(w, h), style = Stroke(width = band * 2f))
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // LIQUID GLASS — bola kaca + kapsul
    // ---------------------------------------------------------------------------------------------------------------------------
    private fun DrawScope.drawLiquidGlass() {
        val shine = if (dark) Color.White else accent
        // cx, cy (pecahan layar), jari-jari (pecahan lebar).
        val orbs = arrayOf(
            floatArrayOf(0.86f, 0.12f, 0.20f), floatArrayOf(0.10f, 0.30f, 0.12f), floatArrayOf(0.92f, 0.46f, 0.09f),
            floatArrayOf(0.18f, 0.70f, 0.22f), floatArrayOf(0.80f, 0.86f, 0.15f), floatArrayOf(0.50f, 0.97f, 0.10f)
        )
        for (o in orbs) {
            val c = Offset(w * o[0], h * o[1])
            val r = w * o[2]
            drawCircle(color = accent.copy(alpha = 0.04f * k), radius = r, center = c)
            drawCircle(color = shine.copy(alpha = 0.06f * k), radius = r * 0.55f, center = c - Offset(r * 0.25f, r * 0.25f))
            drawCircle(color = shine.copy(alpha = 0.11f * k), radius = r, center = c, style = Stroke(width = 1f * dp))
            drawArc(
                color = shine.copy(alpha = 0.26f * k),
                startAngle = 200f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = c - Offset(r * 0.82f, r * 0.82f),
                size = Size(r * 1.64f, r * 1.64f),
                style = Stroke(width = 2f * dp, cap = StrokeCap.Round)
            )
        }
        val pill = accent.copy(alpha = 0.10f * k)
        val stroke = Stroke(width = 1.2f * dp)
        val a = Size(w * 0.80f, 56f * dp)
        rotate(-16f, Offset(w * 0.65f, h * 0.52f)) {
            drawRoundRect(color = pill, topLeft = Offset(w * 0.25f, h * 0.52f - a.height / 2f), size = a, cornerRadius = CornerRadius(a.height / 2f), style = stroke)
        }
        val b = Size(w * 0.70f, 44f * dp)
        rotate(-16f, Offset(w * 0.15f, h * 0.20f)) {
            drawRoundRect(color = pill, topLeft = Offset(-w * 0.20f, h * 0.20f - b.height / 2f), size = b, cornerRadius = CornerRadius(b.height / 2f), style = stroke)
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // AURORA — tirai pita + bintang + cakrawala
    // ---------------------------------------------------------------------------------------------------------------------------
    private fun DrawScope.drawAurora() {
        drawStars()
        // baris: y dasar (pecahan tinggi), amplitudo, tinggi tirai, alpha.
        curtain(h * 0.10f, h * 0.050f, h * 0.29f, AuroraGreen, 0.14f)
        curtain(h * 0.20f, h * 0.060f, h * 0.25f, AuroraTeal, 0.11f)
        curtain(h * 0.30f, h * 0.050f, h * 0.22f, AuroraViolet, 0.10f)
        curtain(h * 0.06f, h * 0.030f, h * 0.17f, AuroraMagenta, 0.07f)
        for (i in 0 until 3) {
            val top = h * (0.80f + 0.06f * i)
            drawRect(color = AuroraTeal.copy(alpha = 0.02f), topLeft = Offset(0f, top), size = Size(w, h - top))
        }
    }

    private fun DrawScope.curtain(y0: Float, amp: Float, curtainHeight: Float, color: Color, alpha: Float) {
        val path = Path().apply {
            moveTo(-0.05f * w, y0)
            cubicTo(0.25f * w, y0 - amp, 0.55f * w, y0 + amp, 1.05f * w, y0 - amp * 0.4f)
            lineTo(1.05f * w, y0 - amp * 0.4f + curtainHeight)
            cubicTo(0.55f * w, y0 + amp + curtainHeight, 0.25f * w, y0 - amp + curtainHeight, -0.05f * w, y0 + curtainHeight)
            close()
        }
        drawPath(path, color.copy(alpha = alpha * 0.55f))
    }

    private fun DrawScope.drawStars() {
        drawPoints(stars, PointMode.Points, Color.White.copy(alpha = 0.40f), strokeWidth = 1.6f * dp, cap = StrokeCap.Round)
        drawPoints(brightStars, PointMode.Points, Color.White.copy(alpha = 0.65f), strokeWidth = 3f * dp, cap = StrokeCap.Round)
    }
}
