package com.rudi.audioplayer.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Batch 767 — MESIN RELIEF 3D MODULAR, AGNOSTIK TEMA (spesifikasi `Modular_3D_Relief_Engine_Spec.txt`).
// Tiga pilar anti-kamuflase: (1) tangga luminansi cekung < kanvas < timbul, (2) pahatan cahaya 45 derajat
// dari kiri-atas TANPA blur, (3) garis pengunci tepi ganda. Warna diturunkan dari permukaan tema aktif
// (rona tema tetap), geometri sama untuk semua bentuk (kotak, membulat, bundar).
// Murni vektor: tanpa bitmap, tanpa thread latar, tanpa gradien.

/** Angka tangga luminansi (lightness HSL) dan geometri relief. */
internal object ReliefSpec {
    /** Batch 864 — tile rata + garis tepi 1dp, tanpa bayangan/pahatan (diukur: efek tile = beban GPU utama). */
    val TILE_PLAIN = true

    const val CANVAS_MIN_L = 0.09f
    const val RAISED_MIN_L = 0.14f
    const val STEP_MIN_L = 0.04f
    const val VARIANT_STEP_L = 0.03f
    const val FLOOR_DELTA_L = 0.12f
    const val FLOOR_MIN_L = 0.04f
    const val CAVITY_DELTA_L = 0.03f
    const val EXTRUDE_1_L = 0.02f
    const val EXTRUDE_2_L = 0.05f
    const val EXTRUDE_3_L = 0.08f
    const val BEVEL_DELTA_L = 0.18f
    const val RIM_DELTA_L = 0.14f

    const val LIFT_MAX_SATURATION = 0.5f
    const val EDGE_MAX_SATURATION = 0.35f

    /** Kanvas dengan luminance di atas ini = skema terang (tangga gelap tak diterapkan). */
    const val LIGHT_SCHEME_LUMINANCE = 0.2f

    const val RAISED_SHEEN_ALPHA = 0.07f
    const val LIT_EDGE_DP = 2f
    const val SHADE_EDGE_DP = 2f
    const val PUSH_INSET_DP = 5f
    const val WELL_INSET_DP = 5f
    const val ACCENT_DEPTH_DP = 6
    const val PRESS_IN_MS = 60
    const val PRESS_OUT_MS = 120

    // Batch 769 — sumur tekan BARIS di dalam kartu timbul (baris Pengaturan + sheet Kontrol Lanjutan): jarak sumur ke tepi baris,
    // tebal bayangan dalam kiri-atas, geser isi (fase gambar saja), dan lama tahan minimal agar ketukan cepat tetap terbaca.
    const val ROW_WELL_PAD_H_DP = 6f
    const val ROW_WELL_PAD_V_DP = 3f
    const val ROW_WELL_INSET_DP = 4f
    const val ROW_PUSH_DP = 1f
    const val ROW_HOLD_MS = 100L

    /** Kedalaman ekstrusi total (dp, termasuk 1dp garis pengunci) menurut `elevation` pemanggil. */
    fun depthDp(elevationDp: Float): Int = when {
        elevationDp >= 8f -> 7
        elevationDp >= 4f -> 6 // Batch 844: elevasi dinaikkan; 6dp = batas margin baris (ROW_MARGIN_V_DP)
        else -> 4
    }
}

/** Warna satu permukaan relief. */
@Immutable
internal data class ReliefTokens(
    val face: Color,
    val floor: Color,
    val cavity: Color,
    val bevel: Color,
    val rim: Color,
    val wall: Color,
    /** Batch 842 — tangga dinding: lapis 1 (terdekat) dan 2; [wall] = lapis 3 ke bawah. */
    val wallTop: Color = wall,
    val wallMid: Color = wall,
    /** true = relief bertingkat literal Synthwave ([drawSynthRelief]); warna token dipakai apa adanya. */
    val stepped: Boolean = false
)

internal fun hslLightness(color: Color): Float =
    (maxOf(color.red, color.green, color.blue) + minOf(color.red, color.green, color.blue)) / 2f

/** Warna dengan rona yang sama pada lightness [lightness]; saturasi dibatasi [maxSaturation]. */
internal fun withLightness(color: Color, lightness: Float, maxSaturation: Float = ReliefSpec.EDGE_MAX_SATURATION): Color {
    val r = color.red
    val g = color.green
    val b = color.blue
    val hi = maxOf(r, g, b)
    val lo = minOf(r, g, b)
    val delta = hi - lo
    val oldL = (hi + lo) / 2f
    val saturation = if (delta <= 0f) 0f else (delta / (1f - abs(2f * oldL - 1f))).coerceIn(0f, 1f)
    val hue = when {
        delta <= 0f -> 0f
        hi == r -> 60f * (((g - b) / delta).mod(6f))
        hi == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    val l = lightness.coerceIn(0f, 1f)
    val chroma = (1f - abs(2f * l - 1f)) * min(saturation, maxSaturation)
    val x = chroma * (1f - abs((hue / 60f).mod(2f) - 1f))
    val m = l - chroma / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(chroma, x, 0f)
        hue < 120f -> Triple(x, chroma, 0f)
        hue < 180f -> Triple(0f, chroma, x)
        hue < 240f -> Triple(0f, x, chroma)
        hue < 300f -> Triple(x, 0f, chroma)
        else -> Triple(chroma, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}

/** Angkat [color] sampai lightness minimal [minLightness]; tak pernah menggelapkan. */
internal fun atLeastLightness(color: Color, minLightness: Float): Color =
    if (hslLightness(color) >= minLightness - 0.004f) color
    else withLightness(color, minLightness, ReliefSpec.LIFT_MAX_SATURATION)

/** Token relief dari satu warna permukaan tema. [liftFace] = false mempertahankan permukaan apa adanya. */
internal fun reliefTokens(surface: Color, isDark: Boolean, liftFace: Boolean = true): ReliefTokens {
    val opaque = surface.copy(alpha = 1f)
    synthwaveReliefTokens(opaque)?.let { return it }
    return if (isDark) {
        val face = if (liftFace) atLeastLightness(opaque, ReliefSpec.RAISED_MIN_L) else opaque
        val l = hslLightness(face)
        val floorL = max(l - ReliefSpec.FLOOR_DELTA_L, ReliefSpec.FLOOR_MIN_L)
        ReliefTokens(
            face = face,
            floor = withLightness(face, floorL),
            cavity = withLightness(face, floorL - ReliefSpec.CAVITY_DELTA_L),
            bevel = withLightness(face, l + ReliefSpec.BEVEL_DELTA_L),
            rim = withLightness(face, l + ReliefSpec.RIM_DELTA_L),
            wall = withLightness(face, l - ReliefSpec.EXTRUDE_3_L),
            wallTop = withLightness(face, l - ReliefSpec.EXTRUDE_1_L),
            wallMid = withLightness(face, l - ReliefSpec.EXTRUDE_2_L)
        )
    } else {
        val l = hslLightness(opaque)
        ReliefTokens(
            face = opaque,
            floor = withLightness(opaque, l - 0.07f),
            cavity = withLightness(opaque, l - 0.30f),
            bevel = Color.White,
            rim = withLightness(opaque, l - 0.24f),
            wall = withLightness(opaque, l - 0.17f),
            wallTop = withLightness(opaque, l - 0.07f),
            wallMid = withLightness(opaque, l - 0.12f)
        )
    }
}

/** Token aksen: dinding = aksen digelapkan, bibir = aksen diterangkan; rona tema tetap. */
internal fun accentReliefTokens(accent: Color): ReliefTokens {
    val face = accent.copy(alpha = 1f)
    synthwaveAccentTokens(face)?.let { return it }
    val wall = lerp(face, Color.Black, 0.40f)
    val lip = lerp(face, Color.White, 0.45f)
    return ReliefTokens(
        face = face,
        floor = face,
        cavity = wall,
        bevel = lip,
        rim = lip,
        wall = wall,
        wallTop = lerp(face, Color.Black, 0.15f),
        wallMid = lerp(face, Color.Black, 0.28f)
    )
}

private fun reliefContrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

/** Terangkan [foreground] secukupnya sampai terbaca >= 4,5:1 di atas [first] dan [second] (skema gelap).
 *  Dua parameter eksplisit: `Color` = value class, dilarang sebagai `vararg` (log CI 741). */
internal fun readableOnDark(foreground: Color, first: Color, second: Color): Color {
    var color = foreground
    var mix = 0f
    while (mix < 1f && (reliefContrast(color, first) < 4.6f || reliefContrast(color, second) < 4.6f)) {
        mix += 0.05f
        color = lerp(foreground, Color.White, mix.coerceAtMost(1f))
    }
    return color
}

/**
 * Pilar 1 untuk skema warna gelap: kanvas >= 9%, permukaan >= 14% dan >= kanvas + 4%, varian di atasnya.
 * `primary` TIDAK diubah (dipakai penanda identitas tema). Skema terang diteruskan apa adanya.
 */
internal fun ColorScheme.onReliefLadder(): ColorScheme {
    if (background.luminance() > ReliefSpec.LIGHT_SCHEME_LUMINANCE) return this
    val canvas = atLeastLightness(background, ReliefSpec.CANVAS_MIN_L)
    val raised = atLeastLightness(
        surface,
        max(ReliefSpec.RAISED_MIN_L, hslLightness(canvas) + ReliefSpec.STEP_MIN_L)
    )
    val variant = atLeastLightness(surfaceVariant, hslLightness(raised) + ReliefSpec.VARIANT_STEP_L)
    return copy(
        background = canvas,
        surface = raised,
        surfaceVariant = variant,
        secondary = readableOnDark(secondary, canvas, raised),
        onSurfaceVariant = readableOnDark(onSurfaceVariant, raised, variant),
        tertiary = readableOnDark(tertiary, raised, variant),
        error = readableOnDark(error, canvas, raised)
    )
}

// ---------------------------------------------------------------------------------------------------------------------------
// PRIMITIF GAMBAR
// ---------------------------------------------------------------------------------------------------------------------------

/** Pembungkus blok `drawWithCache` yang `equals`-nya = kesamaan KUNCI: rekomposisi dengan kunci sama tak
 *  membangun ulang cache gambar. Kunci = SEMUA masukan blok kecuali state yang dibaca di fase gambar. */
private class ReliefDrawBlock(
    private val keys: List<Any?>,
    private val block: CacheDrawScope.() -> DrawResult
) : (CacheDrawScope) -> DrawResult {
    override fun invoke(scope: CacheDrawScope): DrawResult = scope.block()

    override fun equals(other: Any?): Boolean = other is ReliefDrawBlock && other.keys == keys

    override fun hashCode(): Int = keys.hashCode()
}

private fun Modifier.reliefDraw(vararg keys: Any?, block: CacheDrawScope.() -> DrawResult): Modifier =
    this.drawWithCache(ReliefDrawBlock(keys.toList(), block))

private fun Outline.toReliefPath(): Path = when (val outline = this) {
    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
    is Outline.Generic -> outline.path
}

private fun shifted(base: Path, shift: Float): Path = Path().apply { addPath(base, Offset(0f, shift)) }

private fun difference(from: Path, cut: Path): Path = Path().apply { op(from, cut, PathOperation.Difference) }

/** Sabit pahatan: bagian bentuk yang tak tertutup salinannya yang digeser. [shift] > 0 = tepi kiri-atas,
 *  [shift] < 0 = tepi kanan-bawah. */
private fun chisel(base: Path, shift: Float): Path = difference(base, shifted(base, shift))

/** Batch 840 — ekstrusi padat lurus ke bawah (dulu 45 derajat, tile tampak bergeser ke kanan): dinding berlapis + garis pengunci di ujung terluar. */
private fun DrawScope.drawExtrusion(outline: Outline, step: Float, depth: Int, tokens: ReliefTokens) {
    if (step * depth < 0.5f) return
    for (i in depth downTo 1) {
        val color = when {
            i == 1 -> tokens.wallTop
            i == 2 -> tokens.wallMid
            i >= depth - 1 -> tokens.rim
            else -> tokens.wall
        }
        translate(0f, step * i) { drawOutline(outline, color) }
    }
}

/**
 * Lempeng timbul (+Z): ekstrusi di belakang elemen. Saat [press] naik, SELURUH elemen bergeser masuk sejauh
 * ekstrusinya (hanya di fase gambar, area sentuh tetap). Pasang SEBELUM `.clip(shape)`.
 *
 * Batch 787 — AKAR jank gulir (anggaran GPU): dulu tiap bingkai menggambar `depthDp` (3-5) siluet PENUH opak berlapis di
 * bawah muka yang opak juga = 3-5x luas tile terbuang sebagai overdraw (grid Album: 5 lapis x ~7 tile). Kini DIAM (press = 0)
 * hanya menggambar dua CINCIN tipis di luar bentuk (bibir terjauh + dinding), dibangun SEKALI per ukuran dan dipakai bersama
 * semua tile berukuran sama ([CastRingCache]). Selama ditekan/kembali (press > 0) tetap jalur lama (tumpukan siluet bergeser).
 */
internal fun Modifier.reliefCast(shape: Shape, tokens: ReliefTokens, depthDp: Int, press: State<Float>?): Modifier =
    if (ReliefSpec.TILE_PLAIN) this else reliefDraw("cast", shape, tokens, depthDp, press) {
        val outline = shape.createOutline(size, layoutDirection, this)
        val unit = 1.dp.toPx()
        val restRings = lazy(LazyThreadSafetyMode.NONE) {
            CastRingCache.rings(castRingKey(outline, unit, depthDp)) { buildCastRings(outline, unit, depthDp) }
        }
        onDrawWithContent {
            val t = press?.value ?: 0f
            if (ReliefCastMath.isRest(t)) {
                if (ReliefCastMath.hasExtrusion(unit, depthDp)) {
                    // Batch 861 — diam: satu siluet bayangan (bibir terjauh), bukan 4 lapis bertingkat.
                    drawPath(restRings.value.rim, tokens.wall)
                }
                drawContent()
            } else {
                val shift = depthDp * unit * t
                translate(0f, shift) {
                    drawExtrusion(outline, unit * (1f - t), depthDp, tokens)
                    this@onDrawWithContent.drawContent()
                }
            }
        }
    }

/** Ambang murni jalur diam [reliefCast] (diuji di JVM tanpa Compose). */
internal object ReliefCastMath {
    /** Di bawah ini press dianggap 0 (geser < 0,005dp pada kedalaman 10dp = tak terlihat). */
    const val REST_EPSILON = 0.0005f

    /** Kapasitas cache cincin (ukuran tile berbeda per layar: baris lagu, sampul album, tombol, dst). */
    const val RING_CACHE_CAPACITY = 48

    fun isRest(press: Float): Boolean = press <= REST_EPSILON

    /** Ekstrusi < 0,5 px tak terlihat (aturan sama dengan [drawExtrusion]). */
    fun hasExtrusion(unitPx: Float, depthDp: Int): Boolean = unitPx * depthDp >= 0.5f

    /** Luas ekstrusi lama (siluet penuh x [depthDp]) dibanding cincin baru: dasar klaim penghematan di CHANGELOG. */
    fun legacyFillPx(widthPx: Float, heightPx: Float, depthDp: Int): Float = widthPx * heightPx * depthDp
}

/** Dua cincin ekstrusi diam: [rim] = bibir terjauh, [wall] = dinding berlapis; keduanya hanya DI LUAR bentuk. */
private class CastRings(val rim: Path, val wall: Path, val mid: Path, val top: Path)

/** Kunci cincin: geometri bentuk (Rect/RoundRect bernilai-sama), px per dp, kedalaman. Bentuk Generic tak di-cache (kunci null). */
private data class CastRingKey(val bounds: Any, val unit: Float, val depth: Int)

private fun castRingKey(outline: Outline, unit: Float, depth: Int): CastRingKey? = when (outline) {
    is Outline.Rectangle -> CastRingKey(outline.rect, unit, depth)
    is Outline.Rounded -> CastRingKey(outline.roundRect, unit, depth)
    is Outline.Generic -> null
}

/** Sama dengan cincin `reliefCastHollow` (terbukti di panel kaca): bibir = salinan terjauh dikurangi bentuk, dinding = gabungan salinan 1..depth-1 dikurangi bentuk. */
private fun buildCastRings(outline: Outline, unit: Float, depth: Int): CastRings {
    val base = outline.toReliefPath()
    fun copy(i: Int): Path = Path().apply { addPath(base, Offset(0f, unit * i)) }
    val rim = difference(copy(depth), base)
    val deep = Path().apply { for (i in 3 until depth - 1) addPath(base, Offset(0f, unit * i)) }
    val mid = if (depth > 2) difference(copy(2), base) else Path()
    val top = if (depth > 1) difference(copy(1), base) else Path()
    return CastRings(rim, difference(deep, base), mid, top)
}

/** Urutan lukis jauh -> dekat: bibir pengunci, lapis 3, lapis 2, lapis 1. */
private fun DrawScope.drawCastRings(rings: CastRings, tokens: ReliefTokens) {
    drawPath(rings.rim, if (tokens.stepped) tokens.wall else tokens.rim)
    drawPath(rings.wall, tokens.wall)
    drawPath(rings.mid, tokens.wallMid)
    drawPath(rings.top, tokens.wallTop)
}

/** LRU kecil bersama seluruh node: Path hanya DIBACA saat menggambar, jadi aman dipakai ulang antar-tile berukuran sama. */
private object CastRingCache {
    // Akses-berurut (true): kunci pertama = paling lama tak dipakai. Tanpa subkelas anonim `removeEldestEntry` (ditandai SpotBugs UMAC).
    private val entries = LinkedHashMap<CastRingKey, CastRings>(32, 0.75f, true)

    fun rings(key: CastRingKey?, build: () -> CastRings): CastRings {
        if (key == null) return build()
        return synchronized(entries) {
            entries[key] ?: build().also { built ->
                entries[key] = built
                if (entries.size > ReliefCastMath.RING_CACHE_CAPACITY) entries.remove(entries.keys.first())
            }
        }
    }
}

/** Ekstrusi untuk panel tembus pandang: hanya bagian DI LUAR bentuk yang digambar (isi kaca tak digelapkan). */
internal fun Modifier.reliefCastHollow(shape: Shape, tokens: ReliefTokens, depthDp: Int): Modifier =
    reliefDraw("castHollow", shape, tokens, depthDp) {
        val rings = buildCastRings(shape.createOutline(size, layoutDirection, this), 1.dp.toPx(), depthDp)
        onDrawBehind { drawCastRings(rings, tokens) }
    }

/**
 * Permukaan relief di dalam bentuk. Diam = bibir cahaya kiri-atas + tepi gelap kanan-bawah. Cekung ([sunken]
 * atau [press] = 1) = dasar gelap + bayangan dalam padat kiri-atas + bibir pantul kanan-bawah.
 * [paintFace] = false untuk panel kaca (tint sudah digambar pemanggil; tepi dilebihkan 1dp untuk border tema).
 *
 * Batch 790 — AKAR jank gulir/tab (log v789: GPU-bound, ui p90 2-5 ms, 0 `Skipped frames`, gpu p90 13-21 ms bahkan di dekor=minimal):
 * dulu tiap tile membangun 2-4 `Path` pahatan SENDIRI (`chisel` = salinan geser + `PathOperation.Difference` di thread Main) dan
 * seluruhnya dibangun walau tile diam (dua sumur tekan tak terpakai sampai ditekan). Kini: (1) jalur sumur tekan dibangun MALAS
 * (hanya saat tekan pertama); (2) kedua pasang `Path` dibagi antar-tile berukuran sama ([FaceChiselCache], pola [CastRingCache]) =
 * satu `Path` tiap geometri -> 0 operasi path per baris yang masuk layar dan geometri Skia dipakai ulang lintas tile.
 */
internal fun Modifier.reliefFace(
    shape: Shape,
    tokens: ReliefTokens,
    press: State<Float>?,
    sunken: Boolean = false,
    paintFace: Boolean = true,
    insetDp: Float = ReliefSpec.PUSH_INSET_DP
): Modifier = reliefDraw("face", shape, tokens, press, sunken, paintFace, insetDp) {
    val edge = min(size.width, size.height)
    if (edge < 4f) {
        onDrawBehind { }
    } else {
        val outline = shape.createOutline(size, layoutDirection, this)
        val cover = if (paintFace) 0f else 1.dp.toPx()
        val cap = edge / 8f
        val lit = min(ReliefSpec.LIT_EDGE_DP.dp.toPx() + cover, cap)
        val shade = min(ReliefSpec.SHADE_EDGE_DP.dp.toPx() + cover, cap)
        val canSink = sunken || press != null
        val edgeLit = hslLightness(tokens.rim) > hslLightness(tokens.face)
        val edgeStroke = Stroke(width = 3.dp.toPx())
        val inset = min(insetDp.dp.toPx(), cap)
        val restChisels = lazy(LazyThreadSafetyMode.NONE) {
            FaceChiselCache.pair(chiselKey(outline, FACE_REST, lit, shade)) { buildRestChisels(outline, lit, shade) }
        }
        val sunkChisels = lazy(LazyThreadSafetyMode.NONE) {
            FaceChiselCache.pair(chiselKey(outline, FACE_SUNK, inset, lit)) { buildSunkChisels(outline, inset, lit) }
        }
        // Batch 860 — kilap muka timbul dilebur ke warna isi (dulu `drawRect` putih kedua seluas tile = +1 overdraw).
        val sheen = if (edgeLit && !tokens.stepped) ReliefSpec.RAISED_SHEEN_ALPHA else 0f
        fun faceAt(t: Float): Color =
            Color.White.copy(alpha = sheen * (1f - t)).compositeOver(lerp(tokens.face, tokens.floor, t))
        val restFace = faceAt(0f)
        // Stroke 2dp terpusat di tepi; separuh luar dipotong `.clip(shape)` pemanggil -> terlihat 1dp.
        val hairline = Stroke(2.dp.toPx())
        // Batch 861 — tile persegi membulat: tepi diam = 2 pita persegi (terpotong `.clip(shape)` pemanggil), tanpa Path
        // pahatan dan tanpa stroke keliling. Pil/lingkaran dan panel kaca tetap memakai pahatan lama.
        val flat = paintFace && (outline is Outline.Rectangle ||
            (outline is Outline.Rounded && outline.roundRect.topLeftCornerRadius.x < edge / 2f - 0.5f))
        onDrawBehind {
            val t = if (sunken) 1f else press?.value ?: 0f
            if (paintFace) drawRect(if (t == 0f) restFace else faceAt(t))
            if (tokens.stepped) {
                drawSynthRelief(outline, tokens, t)
                return@onDrawBehind
            }
            if (ReliefSpec.TILE_PLAIN) {
                drawOutline(outline, tokens.bevel, alpha = 0.55f, style = hairline)
                return@onDrawBehind
            }
            // Batch 842 — garis tepi 1dp rim-light (hanya bila rim lebih terang dari muka, yaitu skema gelap); separuh luar terpotong clip.
            if (paintFace && edgeLit && !flat) {
                // Batch 845 — garis tepi terang; memudar saat cekung.
                drawOutline(outline, tokens.bevel, alpha = 1f - 0.75f * t, style = edgeStroke)
            }
            if (flat && ReliefFaceMath.showsRest(t)) {
                drawRect(tokens.bevel, size = Size(size.width, lit), alpha = 1f - t)
                drawRect(tokens.cavity, Offset(0f, size.height - shade), Size(size.width, shade), alpha = 1f - t)
            } else if (ReliefFaceMath.showsRest(t)) {
                val rest = restChisels.value
                drawPath(rest.first, tokens.cavity, alpha = 1f - t)
                drawPath(rest.second, tokens.bevel, alpha = 1f - t)
            }
            if (ReliefFaceMath.showsSunk(canSink, t)) {
                val sunk = sunkChisels.value
                drawPath(sunk.first, tokens.rim, alpha = t)
                drawPath(sunk.second, tokens.cavity, alpha = t)
            }
        }
    }
}

/** Ambang murni gambar [reliefFace] (diuji di JVM tanpa Compose). */
internal object ReliefFaceMath {
    /** Kapasitas cache pahatan (ukuran tile berbeda per layar: baris, kartu, tombol, kunci tab, dst). */
    const val CHISEL_CACHE_CAPACITY = 64

    /** Pahatan diam (tepi gelap + bibir cahaya) digambar selama progres tekan di bawah ini. */
    const val REST_VISIBLE_BELOW = 0.99f

    /** Sumur tekan (bibir pantul + bayangan dalam) digambar selama progres tekan di atas ini. */
    const val SUNK_VISIBLE_ABOVE = 0.01f

    fun showsRest(press: Float): Boolean = press < REST_VISIBLE_BELOW

    /** Sumur hanya ada untuk tile yang bisa tenggelam ([sunken] atau punya progres tekan); tile statis tak pernah membangunnya. */
    fun showsSunk(canSink: Boolean, press: Float): Boolean = canSink && press > SUNK_VISIBLE_ABOVE
}

private const val FACE_REST = 0
private const val FACE_SUNK = 1

/** Sepasang `Path` pahatan. Diam: first = tepi gelap kanan-bawah, second = bibir cahaya kiri-atas. Sumur: first = bibir pantul, second = bayangan dalam. */
private class ChiselPair(val first: Path, val second: Path)

/** Kunci pahatan: jenis pasangan, geometri bentuk (Rect/RoundRect bernilai-sama), dan dua tebal (px). Bentuk Generic tak di-cache (kunci null). */
private data class ChiselKey(val kind: Int, val bounds: Any, val first: Float, val second: Float)

private fun chiselKey(outline: Outline, kind: Int, first: Float, second: Float): ChiselKey? = when (outline) {
    is Outline.Rectangle -> ChiselKey(kind, outline.rect, first, second)
    is Outline.Rounded -> ChiselKey(kind, outline.roundRect, first, second)
    is Outline.Generic -> null
}

private fun buildRestChisels(outline: Outline, lit: Float, shade: Float): ChiselPair {
    val base = outline.toReliefPath()
    return ChiselPair(chisel(base, -shade), chisel(base, lit))
}

private fun buildSunkChisels(outline: Outline, inset: Float, lit: Float): ChiselPair {
    val base = outline.toReliefPath()
    return ChiselPair(chisel(base, -lit), chisel(base, inset))
}

/** LRU kecil bersama seluruh node: `Path` hanya DIBACA saat menggambar, jadi aman dipakai ulang antar-tile berukuran sama. */
private object FaceChiselCache {
    // Akses-berurut (true): kunci pertama = paling lama tak dipakai. Tanpa subkelas anonim `removeEldestEntry` (ditandai SpotBugs UMAC).
    private val entries = LinkedHashMap<ChiselKey, ChiselPair>(32, 0.75f, true)

    fun pair(key: ChiselKey?, build: () -> ChiselPair): ChiselPair {
        if (key == null) return build()
        return synchronized(entries) {
            entries[key] ?: build().also { built ->
                entries[key] = built
                if (entries.size > ReliefFaceMath.CHISEL_CACHE_CAPACITY) entries.remove(entries.keys.first())
            }
        }
    }
}

/**
 * Kunci timbul yang meluncur di dalam palung (bilah tab). [position] = pusat kunci dalam satuan tab, dibaca
 * di fase gambar. [overlay] digambar di dalam bentuk kunci (lebar, tinggi); semua masukannya WAJIB ada di [overlayKey].
 */
internal fun Modifier.reliefKey(
    shape: Shape,
    tokens: ReliefTokens,
    count: Int,
    widthFraction: Float,
    heightFraction: Float,
    depthDp: Int,
    position: () -> Float,
    overlayKey: Any,
    overlay: DrawScope.(Float, Float) -> Unit
): Modifier = reliefDraw("key", shape, tokens, count, widthFraction, heightFraction, depthDp, overlayKey) {
    val slot = size.width / count.coerceAtLeast(1)
    val kw = slot * widthFraction
    val kh = size.height * heightFraction
    if (kw < 4f || kh < 4f) {
        onDrawBehind { }
    } else {
        val outline = shape.createOutline(Size(kw, kh), layoutDirection, this)
        val base = outline.toReliefPath()
        val unit = 1.dp.toPx()
        val cap = min(kw, kh) / 8f
        val litPath = chisel(base, min(ReliefSpec.LIT_EDGE_DP.dp.toPx(), cap))
        val shadePath = chisel(base, -min(ReliefSpec.SHADE_EDGE_DP.dp.toPx(), cap))
        onDrawBehind {
            val x = (position() * slot - kw / 2f).coerceIn(0f, max(0f, size.width - kw)).roundToInt().toFloat()
            val y = ((size.height - kh) / 2f).roundToInt().toFloat()
            translate(x, y) {
                drawExtrusion(outline, unit, depthDp, tokens)
                drawPath(base, tokens.face)
                clipPath(base) {
                    drawPath(shadePath, tokens.cavity)
                    drawPath(litPath, tokens.bevel)
                    overlay(kw, kh)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// SUMUR TEKAN BARIS (Batch 769)
// ---------------------------------------------------------------------------------------------------------------------------

/** Hitungan murni sumur tekan baris (diuji JVM tanpa Compose). */
internal object ReliefRowMath {
    /** Sisi sumur terkecil (px) yang masih digambar; di bawah ini baris dilewati (tak ada ruang untuk relief). */
    const val WELL_MIN_PX = 8f

    /** Sisa waktu tahan (ms) agar ketukan cepat tetap terlihat; 0 bila jari sudah menahan cukup lama. */
    fun holdRemainingMs(heldMs: Long): Long = (ReliefSpec.ROW_HOLD_MS - heldMs).coerceAtLeast(0L)

    /** Panjang sumur pada satu sumbu = sisi baris dikurangi jarak di kedua ujung; null bila terlalu kecil. */
    fun wellExtent(total: Float, pad: Float): Float? = (total - 2f * pad).takeIf { it >= WELL_MIN_PX }
}

/** Bibir pantul kanan-bawah sumur: gelap = rim yang diterangkan; terang = putih (cahaya memantul di tepi cekung). */
internal fun reliefWellLip(tokens: ReliefTokens, isDark: Boolean): Color = if (isDark) tokens.rim else tokens.bevel

/**
 * Progres tekan 0..1 untuk elemen yang sentuhannya dilaporkan [touching] (mis. `neuInstantPress`): masuk 60ms, lalu bertahan
 * minimal [ReliefSpec.ROW_HOLD_MS] sejak jari menyentuh sebelum keluar 120ms. Dibaca di fase gambar -> 0 rekomposisi per frame.
 */
@Composable
internal fun rememberHeldPress(touching: State<Boolean>): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(touching) {
        var downAtNanos = 0L
        snapshotFlow { touching.value }.collectLatest { down ->
            if (down) {
                downAtNanos = System.nanoTime()
                progress.animateTo(1f, tween(durationMillis = ReliefSpec.PRESS_IN_MS))
            } else {
                val wait = ReliefRowMath.holdRemainingMs((System.nanoTime() - downAtNanos) / 1_000_000L)
                if (wait > 0L) delay(wait)
                progress.animateTo(0f, tween(durationMillis = ReliefSpec.PRESS_OUT_MS))
            }
        }
    }
    return progress.asState()
}

/**
 * Sumur CEKUNG yang muncul di dalam sebuah baris SELAMA ditekan ([press] > 0): lantai gelap, bayangan dalam padat di tepi kiri-atas,
 * bibir pantul di tepi kanan-bawah, dan isi baris bergeser [ReliefSpec.ROW_PUSH_DP] ke bawah-kanan (hanya di fase gambar: area sentuh
 * tetap). Diam = tidak menggambar apa pun (baris tetap rata dengan kartu timbulnya). Sumur diberi jarak ke tepi baris supaya tidak
 * menimpa garis timbul kartu. Pasang PALING LUAR pada rantai baris (sebelum padding/clickable).
 */
internal fun Modifier.reliefRowWell(
    shape: Shape,
    tokens: ReliefTokens,
    lip: Color,
    press: State<Float>
): Modifier = reliefDraw("rowWell", shape, tokens, lip, press) {
    val padH = ReliefSpec.ROW_WELL_PAD_H_DP.dp.toPx()
    val padV = ReliefSpec.ROW_WELL_PAD_V_DP.dp.toPx()
    val w = ReliefRowMath.wellExtent(size.width, padH)
    val h = ReliefRowMath.wellExtent(size.height, padV)
    if (w == null || h == null) {
        onDrawWithContent { drawContent() }
    } else {
        val base = shape.createOutline(Size(w, h), layoutDirection, this).toReliefPath()
        val cap = min(w, h) / 6f
        val inset = min(ReliefSpec.ROW_WELL_INSET_DP.dp.toPx(), cap)
        val lit = min(ReliefSpec.LIT_EDGE_DP.dp.toPx(), cap)
        val shadePath = chisel(base, inset)
        val lipPath = chisel(base, -lit)
        val push = ReliefSpec.ROW_PUSH_DP.dp.toPx()
        onDrawWithContent {
            val t = press.value
            if (t > 0.01f) {
                translate(padH, padV) {
                    drawPath(base, tokens.floor, alpha = t)
                    drawPath(shadePath, tokens.cavity, alpha = t)
                    drawPath(lipPath, lip, alpha = t)
                }
                translate(0f, push * t) { this@onDrawWithContent.drawContent() }
            } else {
                drawContent()
            }
        }
    }
}
