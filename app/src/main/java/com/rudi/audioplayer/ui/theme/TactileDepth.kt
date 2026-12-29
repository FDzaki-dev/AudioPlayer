package com.rudi.audioplayer.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Batch 53 — repainted again for the user-supplied compose-amoled-hybrid-glass-final.md spec,
 * which supersedes Batch 52's flat literal Midnight Blue version of this same function.
 * Structure/signature is still unchanged (all call sites keep working unmodified) — token
 * *values* changed in Color.kt (TactileSurfaceVariant/TactileSurface are now the spec's own
 * GlassElevated/GlassBase §5 tokens, translucent-reading dark glass, not an opaque bevel), and
 * the gradient direction below changed from vertical to diagonal to honor spec §9's single
 * simulated light source.
 *  1. Hybrid glass + tactile depth (spec §4 + §11) — this function is this project's one shared
 *     "elevated tactile surface" primitive (mini player, hero artwork panel, quick-action cards,
 *     the theme picker's own live preview row — grep confirms every call site). Per spec §10 the
 *     surfaces it decorates sit between pure structural glass and a dedicated tactile control:
 *     they are touch-interactive panels, so a restrained tactile cue on top of the glass base is
 *     appropriate, but the cue must stay subtle (spec §11: "restrained shadow", never a heavy
 *     bevel) — hence the diagonal glass gradient plus a whisper-thin border, not a hardware-style
 *     3D extrusion.
 *  2. Lighting model (spec §9) — "Top-left -> bottom-right" for every component, consistently.
 *     `Brush.linearGradient(colors)` without explicit start/end already draws along that exact
 *     diagonal (its default Offset.Zero -> Offset.Infinite), so no manual Offset math is needed —
 *     swapping `verticalGradient` for `linearGradient` here is sufficient and keeps this in sync
 *     with every other diagonal brush in the theme package (see BlurUtils.kt's edgeBrush).
 *  3. Micro-interactions (spec §11: "Pressed: Elevation down, Scale down slightly, Highlight down,
 *     Surface becomes slightly deeper") — unchanged mechanism from prior batches
 *     (`animateDpAsState`/`animateFloatAsState`), still hand-drawn via `drawBehind` + `Outline`->
 *     `Path` rather than native `Modifier.shadow`, for the same reason as ever: a black-on-near-
 *     black native shadow is exactly the failure mode that took 5 batches to fix for Matte Noir
 *     (see PROJECT_STATE.md Batch 39-44) — this app's own alpha stays the single source of
 *     contrast truth instead of trusting platform shadow rendering.
 *  4. Restraint (spec §11 "Keep the animation immediate and short. No exaggerated bounce." + §18
 *     "Glow is an accent, not a material") — no glow/color accent is added here; accent stays
 *     reserved for selected/focused states elsewhere (NavigationBar selection, active controls),
 *     not this general-purpose elevation primitive.
 */
// Batch 57 — extracted as the shared mechanism behind both tactileEmboss() (unchanged
// behavior/signature/defaults below, delegates here with Tactile's own tokens) and the new
// skeuEmboss() (Skeuomorphism Dark Lite's own tokens). Structure/animation/drop-shadow math is
// identical for both identities — only the four surface colors differ — so this avoids a second
// hand-copied 55-line function drifting out of sync with the original the next time either one
// gets a polish pass.
@Composable
fun Modifier.tactileEmboss(
    shape: Shape = MaterialTheme.shapes.medium,
    elevation: Dp = 8.dp,
    pressed: Boolean = false
): Modifier {
    // Batch 61 — identitas Tactile otonom di kedua mode: token light/dark dipilih lewat LocalIsDarkTheme.
    // Batch 767 — kedalaman sepenuhnya dari mesin relief bersama ([neuDepth]); skala tekan diganti geser + cekung.
    val isDark = LocalIsDarkTheme.current
    return this.neuDepth(
        shape = shape,
        elevation = elevation,
        faceTop = if (isDark) TactileSurfaceVariant else TactileLightSurfaceVariant,
        faceBottom = if (isDark) TactileSurface else TactileLightSurface,
        pressed = pressed
    )
}

// Batch 79 — NEUMORPHISM. "Upgrade Skeuomorphism -> Neumorphism" atas instruksi eksplisit user:
// aksen Titanium tetap dominan (SkeuAccent dkk. TIDAK disentuh — tetap satu-satunya token di
// role M3 primary/surfaceTint), sedikit sentuhan Zamrud/Emerald baru (SkeuEmerald, Color.kt),
// dan "depth ultra realistic". Bukan penghalusan Hyper-Realism (Batch 73-75) — diganti total,
// draw order (back to front) beda arsitektur:
//   1-2. Dual soft-shadow, masing-masing 3-4 layer offset+alpha bertingkat (faux-blur via
//        tumpukan, DrawScope Compose tidak punya blur asli tanpa RenderEffect API 31+): sisi
//        GELAP (kanan-bawah normal) pakai SkeuAmbientOcclusion sbg layer terdekat/terkuat +
//        SkeuShadow sbg 2 layer terjauh/lebih tipis; sisi TERANG (kiri-atas normal) pakai
//        SkeuSpecular sbg layer terdekat/terkuat + SkeuHighlight sbg 2 layer terjauh. SEMUA
//        digambar SEBELUM .clip() (persis pola embossSurface()/Hyper-Realism lama) supaya boleh
//        meluber sedikit di luar tepi shape, itu yang bikin bayangannya kebaca "lembut", bukan
//        garis tegas.
//   3. Base surface — SATU warna flat (SkeuNeuSurfaceDark/Light, BARU, Color.kt) yang sengaja
//      hampir sewarna kanvas — bukan lagi gradient panel-logam 4-stop. Prinsip inti neumorphism:
//      panel terbaca "dipahat dari material yang sama dengan kanvas"; kedalaman 100% tanggung
//      jawab dual-shadow di atas, BUKAN dari kontras warna panel-vs-kanvas.
//   TIDAK ADA lagi (dihapus total dari Hyper-Realism): brushed-metal grain (neumorphism itu
//   MULUS, tanpa tekstur), outer bevel border, inner groove border (neumorphism TIDAK PUNYA
//   garis batas SAMA SEKALI — ciri paling khas gaya ini; kedalaman murni dari bayangan, bukan
//   garis. Ini penyederhanaan besar dari 7-layer Hyper-Realism lama, bukan penambahan).
// Pressed = CONCAVE, bukan cuma mengecil: `dir = -1f` membalik sisi mana yang terang/gelap
// (kanan-bawah jadi terang, kiri-atas jadi gelap) — bahasa visual baku neumorphism utk
// "permukaan masuk ke kanvas", beda dari Tactile/Hyper-Realism lama yg cuma meredupkan/
// mengecilkan elevasi tanpa membalik sisi.
// Sentuhan Zamrud: SATU titik kecil saja — inti sisi terang berbaur ke SkeuEmerald HANYA saat
// pressed (animatedFloat emeraldGlow, 0 saat normal) — kesan permata kecil di logam titanium yg
// menyala redup pas panel ditekan. Sengaja "sedikit" (1 layer, alpha rendah, cuma nyala saat
// interaksi) persis instruksi user "Titanium dominan, sedikit sentuhan zamrud" — Emerald TIDAK
// pernah dipakai di role M3 apa pun supaya mustahil menyebar tanpa sengaja.
// Batch 81 — tambahan: dual-shadow di bawah sekarang dibungkus clipRect() (lihat komentar di
// dalam fungsi) supaya "Ambient Light gak bocor" (bagian instruksi user yg belum tersentuh di
// Batch 79/80) — bayangan dijamin tidak meluber ke sibling lain, halo-nya proporsional ke
// `elevation` jadi tidak pernah memotong bentuk bayangannya sendiri.
// Batch 551 — dual-shadow tumpukan manual Batch 79-81 (5 layer drawPath offset + clipRect halo)
// DIGANTIKAN mesin kedalaman Neumorphism Boomly `neuDepth()` (bagian bawah file ini): permukaan
// pelat sekarang diangkat dari kanvas oleh LUMINANSI + bevel facet + bayangan Gaussian, dan
// pressed = sumur cekung (lantai gelap + bayangan dalam + bibir terang) alih-alih membalik
// diagonal terang/gelap. Yang DIPERTAHANKAN dari Batch 79-81: skala tekan 0.978f, warna panel
// `SkeuNeuSurfaceDark/Light`, dan glint Zamrud (identitas Titanium + sentuhan Emerald) apa
// adanya — tanda tangan publik tidak berubah. Token Skeu{Specular,AmbientOcclusion,Highlight,
// Shadow} dkk. di Color.kt tidak lagi dibaca fungsi ini (tidak dihapus: dipakai AlbumArtHero.kt).
// Batch 564 — AKSEN BURGUNDY = SISTEM, bukan bintik. Glint radial kecil (Batch 80/563) DIBUANG; gantinya 4 lapis
// yang sama-sama dihitung di `drawSkeuWine()`: (1) WASH anggur diagonal di seluruh permukaan (tile terbaca
// "kulit burgundy", bukan arang netral), (2) hairline GILT di tepi atas (kilau emas-champagne di bawah bevel),
// (3) REL penanda di tepi kiri (pita pembatas buku; hanya tile pendek, bukan pil/lingkaran/panel besar) + pendar
// ruby di sekitarnya, (4) tekan = anggur "membanjir" (wash + hairline menguat). [active] = keadaan tile AKTIF
// (mis. baris saklar yang ON): rel jadi ruby terang + pendar + wash menguat — keadaan saklar terbaca dari
// seluruh tile, bukan cuma dari kenopnya. Default false = perilaku tile biasa.
@Composable
fun Modifier.skeuEmboss(
    shape: Shape = MaterialTheme.shapes.medium,
    elevation: Dp = 8.dp,
    pressed: Boolean = false,
    active: Boolean = false
): Modifier {
    val isDark = LocalIsDarkTheme.current
    // Batch 856 — wash anggur diam dilebur ke warna muka (dulu gradien alpha seluas tile digambar tiap frame: satu-satunya
    // lapisan tambahan per tile dibanding tema Apple). Bobot = rata-rata gradien lama di sepanjang diagonal.
    val panelFill = remember(isDark) {
        lerp(
            if (isDark) SkeuNeuSurfaceDark else SkeuNeuSurfaceLight,
            if (isDark) SkeuWine else SkeuAccentLight,
            (if (isDark) 0.30f else 0.12f) * SKEU_WASH_MEAN
        )
    }

    val pressT by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 70 else 160),
        label = "skeuEmbossWinePress"
    )
    val activeT by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "skeuEmbossWineActive"
    )
    // Batch 563 — bentuk "old money": radius dp hardcode pemanggil (`Radius.xl/xxl`, `shapes.*`) dipangkas
    // ke <= 12dp; pil/lingkaran dibiarkan. `remember(shape)` + data class = kunci cache bitmap tetap stabil.
    val tailored = remember(shape) { SkeuCappedShape(shape) }

    return this
        .neuDepth(
            shape = tailored,
            elevation = elevation,
            faceTop = panelFill,
            faceBottom = panelFill,
            pressed = pressed
        )
        .drawBehind { drawSkeuWine(tailored, isDark, pressT, activeT) }
}

private const val SKEU_WASH_MEAN = 0.36f

/** Batch 564 — lapisan aksen burgundy tile Neumorphism (lihat komentar [skeuEmboss]). Digambar DI ATAS permukaan
 *  mesin kedalaman, di dalam `.clip(shape)`-nya, di BAWAH konten. [press]/[active] 0..1. */
private fun DrawScope.drawSkeuWine(shape: Shape, isDark: Boolean, press: Float, active: Float) {
    val w = size.width
    val h = size.height
    if (w < 8f || h < 8f) return
    val lit = (active + press * 0.8f).coerceIn(0f, 1f)
    val wine = if (isDark) SkeuWine else SkeuAccentLight
    val gilt = if (isDark) SkeuGilt else SkeuGiltDeep
    val ruby = if (isDark) SkeuRubyHi else SkeuWineLit

    // 1. WASH tambahan hanya saat tile aktif/ditekan; keadaan diam sudah ada di warna muka (0 overdraw).
    if (lit > 0f) {
        drawRect(color = wine, alpha = (if (isDark) 0.30f else 0.12f) * 0.55f * lit * SKEU_WASH_MEAN)
    }

    // 2. HAIRLINE gilt tepi atas, tepat di bawah bevel 1.5dp (memudar di kedua ujung).
    val gx0 = w * 0.07f
    val gx1 = w * 0.93f
    val giltA = (if (isDark) 0.42f else 0.30f) * (1f + 0.5f * lit)
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to gilt.copy(alpha = 0f),
            0.5f to gilt.copy(alpha = giltA.coerceAtMost(0.7f)),
            1.0f to gilt.copy(alpha = 0f),
            startX = gx0,
            endX = gx1
        ),
        topLeft = Offset(gx0, 1.5.dp.toPx()),
        size = Size(gx1 - gx0, 0.75.dp.toPx())
    )

    // 3. REL penanda kiri: hanya tile berukuran baris (40-140dp tinggi) & bukan pil/lingkaran.
    if (lit <= 0f || h < 40.dp.toPx() || h > 140.dp.toPx()) return
    val outline = shape.createOutline(size, layoutDirection, this)
    if (outline is Outline.Rounded && outline.roundRect.topLeftCornerRadius.x >= min(w, h) / 2f - 0.5f) return
    // Batch 840 — rel tepi kiri hanya untuk tile aktif/ditekan (syarat `lit` di atas).
    val railW = 3.dp.toPx()
    val railH = (h * 0.42f).coerceIn(14.dp.toPx(), 30.dp.toPx())
    val railY = (h - railH) / 2f
    val railA = 0.62f + 0.38f * lit
    // pendar di sekitar rel (setengah lingkaran lebar, bukan titik): redup saat idle, terang saat aktif.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(ruby.copy(alpha = 0.10f + 0.30f * lit), ruby.copy(alpha = 0f)),
            center = Offset(0f, h / 2f),
            radius = (h * 0.9f).coerceAtLeast(24.dp.toPx())
        )
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(ruby.copy(alpha = railA), wine.copy(alpha = railA)),
            startY = railY,
            endY = railY + railH
        ),
        topLeft = Offset(-railW, railY),
        size = Size(railW * 2f, railH),
        cornerRadius = CornerRadius(railW)
    )
}

/**
 * Batch 566 — PERMATA bersorot (keluarga sama dgn permata kenop saklar Batch 564), digambar LANGSUNG tanpa bitmap:
 * bayangan jatuh + pendar luar + cincin [rim] (gilt) + badan radial [hi] -> [lo] bercahaya dari kiri-atas + sorot
 * spekular. [radius] = jari-jari badan (px); cincin = radius + 1.1dp. [halo] 0..1 = kekuatan pendar luar. Dipakai titik
 * PIN terisi (`LockScreen`) dan permata geser waveform Now Playing; warna dikirim pemanggil (ruby, atau turunan aksen).
 */
internal fun DrawScope.drawSkeuGem(
    center: Offset,
    radius: Float,
    rim: Color,
    hi: Color,
    lo: Color,
    halo: Float = 1f
) {
    if (radius < 1f) return
    val d = 1.dp.toPx()
    drawCircle(
        color = Color.Black.copy(alpha = 0.40f),
        radius = radius + 1.4f * d,
        center = Offset(center.x, center.y + 1.2f * d)
    )
    if (halo > 0.01f) {
        drawCircle(color = hi.copy(alpha = 0.28f * halo), radius = radius + 3.2f * d, center = center)
    }
    drawCircle(
        brush = Brush.linearGradient(
            0.0f to rim.copy(alpha = 0.95f),
            1.0f to rim.copy(alpha = 0.35f),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius + 1.1f * d,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(hi, lo),
            center = Offset(center.x - 0.28f * radius, center.y - 0.32f * radius),
            radius = radius * 1.5f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.75f),
        radius = (0.16f * radius).coerceAtLeast(0.6f * d),
        center = Offset(center.x - 0.30f * radius, center.y - 0.34f * radius)
    )
}

/** Batch 566 — SUMUR bulat kecil (dudukan permata / titik kosong): bibir luar gelap kiri-atas -> terang kanan-bawah,
 *  lantai gelap, bayangan dinding menguat ke tepi. Pasangan [drawSkeuGem]; tanpa bitmap. */
internal fun DrawScope.drawSkeuSocket(center: Offset, radius: Float, isDark: Boolean) {
    if (radius < 1f) return
    val d = 1.dp.toPx()
    drawCircle(
        brush = Brush.linearGradient(
            0.0f to Color.Black.copy(alpha = 0.55f),
            1.0f to Color.White.copy(alpha = if (isDark) 0.22f else 0.60f),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius + 1.1f * d,
        center = center
    )
    drawCircle(
        color = if (isDark) Color(0xFF120B0E) else Color(0xFFD9CCC0),
        radius = radius,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            0.45f to Color.Transparent,
            1.00f to Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
            center = Offset(center.x + 0.35f * radius, center.y + 0.40f * radius),
            radius = radius * 1.6f
        ),
        radius = radius,
        center = center
    )
}

/**
 * Batch 563 — pembungkus bentuk Neumorphism "old money": sudut membulat yang radiusnya > [capDp] dipangkas
 * ke [capDp] (default 12dp); pil/lingkaran (radius >= setengah sisi terpendek) TIDAK disentuh. Idempoten
 * (memangkas ulang bentuk yang sudah <= batas = tak berubah) sehingga aman bagi pemanggil yang sudah memakai
 * `MaterialTheme.shapes.*` baru. Bentuk non-membulat (Rectangle/Generic) diteruskan apa adanya. Data class:
 * `equals` mengikuti [base] (RoundedCornerShape punya equals) -> aman sebagai kunci cache gambar mesin relief.
 */
internal data class SkeuCappedShape(val base: Shape, val capDp: Float = 12f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outline = base.createOutline(size, layoutDirection, density)
        if (outline !is Outline.Rounded) return outline
        val rr = outline.roundRect
        val capPx = capDp * density.density
        val pill = min(rr.width, rr.height) / 2f
        fun cap(r: CornerRadius): CornerRadius =
            if (r.x >= pill - 0.5f || r.y >= pill - 0.5f) r else CornerRadius(min(r.x, capPx), min(r.y, capPx))
        return Outline.Rounded(
            RoundRect(
                left = rr.left,
                top = rr.top,
                right = rr.right,
                bottom = rr.bottom,
                topLeftCornerRadius = cap(rr.topLeftCornerRadius),
                topRightCornerRadius = cap(rr.topRightCornerRadius),
                bottomRightCornerRadius = cap(rr.bottomRightCornerRadius),
                bottomLeftCornerRadius = cap(rr.bottomLeftCornerRadius)
            )
        )
    }
}

// ============================================================================
// Batch 783 — PHOSPHOR CRT: dua lingkaran bias kini = pendar konvergensi tabung (amber hangat kiri/atas alpha 0,16, fosfor dingin kanan/bawah
// alpha 0,20 = `--glow-soft` blueprint; dulu rose/denim 0,35 = terlalu menusuk di latar fosfor). Nama fungsi dipertahankan (pemakai tak berubah).
// CALM RETRO — bias aberrasi CTA (Batch 129). Terjemahan Compose dari CSS box-shadow ganda di
// spec (`.calm-play-button`) — Compose tidak punya colored box-shadow native, jadi didekati
// lewat 2 lingkaran radial-gradient tipis diposisikan offset kiri-atas (Dusty Rose)/kanan-bawah
// (Dusty Denim), fade ke transparent (meniru blur lembut spec tanpa RenderEffect API 31+, pola
// sama "hand-drawn, bukan bitmap" seperti tactileEmboss()/skeuEmboss()). HANYA dipakai identitas
// Calm Retro (isCalmRetroTheme()), tidak menyentuh mekanisme embossSurface() identitas lain.
// Alpha 0.35f — dalam rentang 30%-40% yang diminta eksplisit spec §"Panduan Desain Penting" #1
// ("opacity rendah ... agar tidak berubah menjadi neon yang tajam").
// Batch 399 — Optimasi Compose: kelas bug sama Batch 392/395/396/397/398 (allocation dibangun
// ulang tiap recomposition tanpa `remember`), tapi titik penyebarannya beda — bukan
// `Brush.*Gradient()` LANGSUNG di badan sebuah screen (grep app-wide sudah 0 sisa sejak Batch
// 398), melainkan fungsi Modifier EXTENSION di file ini yang dipanggil ulang dari scope panas.
// Ditemukan lewat audit lanjutan: `calmAberration()` dipanggil `MiniPlayerBar.kt` (baris
// `isCalmRetro -> Modifier.calmAberration(bias = 2.dp)`) — MiniPlayerBar sengaja koleksi
// `playbackProgress` LOKAL tiap detik selama musik main (desain Batch 353), jadi SELURUH badan
// fungsi itu (termasuk `when` yang memanggil `calmAberration()` ini) recompose 1x/detik. Sebelum
// fix ini, tiap tick memanggil ulang `this.drawBehind { ... }` — lambda BARU (capture `biasPx`)
// tiap panggilan, ekuivalen 1 instance `DrawBehindElement` baru tiap detik untuk identitas Calm
// Retro, padahal `bias` itu sendiri konstan (literal `2.dp` di MiniPlayerBar, `3.dp` default di
// 2 pemanggil lain — NowPlayingScreen.kt/SettingsScreen.kt, keduanya TIDAK dalam scope panas
// tick 1x/detik sejak Batch 353 memisahkan posisi/durasi keluar dari body composable besar).
// Fix: Modifier hasil `drawBehind` dibungkus `remember(bias)` — begitu `bias` sama (kasus
// SEMUA 3 pemanggil, tiap panggilan pakai literal Dp tetap), instance yang sama dipakai ulang
// alih-alih dibangun dari nol. `size`/`center`/`radius` di dalam lambda draw TETAP dihitung
// fresh tiap draw call sungguhan (DrawScope, bukan sesuatu yang bisa/perlu di-remember —
// bergantung ukuran layout aktual) — cuma WADAH Modifier-nya yang sekarang stabil lintas
// recomposition tak-terkait. **Zero behavior change**: 2 lingkaran radial-gradient aberrasi
// tetap identik visual & posisi, cuma alokasi objek berkurang saat `bias` tidak berubah.
@Composable
fun Modifier.calmAberration(bias: Dp = 3.dp): Modifier {
    val aberrationModifier = remember(bias) {
        Modifier.drawBehind {
            val off = bias.toPx()
            val radius = size.minDimension / 2f + off * 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CalmRetroAberrationLeft.copy(alpha = PhosphorGlowAlpha * 0.8f), Color.Transparent),
                    center = center - Offset(off, off),
                    radius = radius
                ),
                radius = radius,
                center = center - Offset(off, off)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CalmRetroAberrationRight.copy(alpha = PhosphorGlowAlpha), Color.Transparent),
                    center = center + Offset(off, off),
                    radius = radius
                ),
                radius = radius,
                center = center + Offset(off, off)
            )
        }
    }
    return this.then(aberrationModifier)
}

// ============================================================================
// CALM RETRO v3 upgrade (palet_warna_calm_retro_v3.md) — 2 pilar baru dari 4 pilar identitas
// yang belum pernah digarap sebelumnya (v2 cuma pilar B/aberrasi, sudah ada di atas sejak
// Batch 129). Pilar A & D ditambahkan di sini; pilar C (tipografi monospace) murni per-Text
// di NowPlayingScreen.kt (tidak butuh primitive baru), diterapkan HANYA ke durasi/waktu sesuai
// larangan eksplisit spec §4 ("JANGAN" pakai efek/font berbeda di judul/lirik).

// PILAR A — Soft CRT Scanlines. Garis horizontal berulang 4px (setengah transparan/setengah
// gelap tipis, meniru CSS `linear-gradient(...50%, rgba(0,0,0,0.3) 50%)` literal spec), teknik
// `TileMode.Repeated` (GPU-side brush, bukan loop draw manual — murah dipanggil tiap frame).
// Dipasang di atas Album Art (permukaan terbesar/paling sering dilihat), BUKAN di teks lirik/
// judul (larangan eksplisit spec). alpha 0.03f = literal "opacity: 0.03" spec.
@Composable
fun Modifier.calmScanlines(): Modifier {
    return this.drawWithContent {
        drawContent()
        val lineHeight = 4.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.50f to Color.Black,
                    1.00f to Color.Black
                ),
                startY = 0f,
                endY = lineHeight,
                tileMode = TileMode.Repeated
            ),
            alpha = 0.03f
        )
    }
}

// PILAR D — Organic Grain Overlay. Spec minta "monochromatic noise" bertekstur pasir/debu di
// SELURUH kanvas app dengan opacity maksimal 4%. Compose tidak punya raster-noise generator
// bawaan tanpa RenderEffect (API 31+, di luar minSdk 23 project ini) — didekati dengan speckle
// field seeded (bukan bitmap, pola sama "hand-drawn" seperti calmAberration()/skeuEmboss()):
// posisi & alpha tiap speck dihitung SEKALI per ukuran layar lewat drawWithCache (bukan re-roll
// tiap frame — biaya render tetap murah), rentang alpha 0.015f-0.04f (di bawah plafon 4% spec),
// warna putih polos (monokrom). Dipasang di root Surface (MainActivity.kt) HANYA saat identitas
// Calm Retro aktif — 1 titik cakupan seluruh app, sama seperti root ambient wash identitas lain.
@Composable
fun Modifier.calmGrain(): Modifier {
    val density = LocalDensity.current
    return this.drawWithCache {
        val cellPx = with(density) { 32.dp.toPx() }.coerceAtLeast(1f)
        val cols = (size.width / cellPx).toInt().coerceAtLeast(1)
        val rows = (size.height / cellPx).toInt().coerceAtLeast(1)
        val rnd = Random(42)
        val specks = buildList {
            for (cx in 0 until cols) {
                for (cy in 0 until rows) {
                    val x = cx * cellPx + rnd.nextFloat() * cellPx
                    val y = cy * cellPx + rnd.nextFloat() * cellPx
                    val alpha = 0.015f + rnd.nextFloat() * 0.025f
                    val r = 0.6f + rnd.nextFloat() * 0.8f
                    add(Triple(Offset(x, y), alpha, r))
                }
            }
        }
        onDrawWithContent {
            drawContent()
            specks.forEach { (offset, alpha, r) ->
                drawCircle(color = Color.White.copy(alpha = alpha), radius = r, center = offset)
            }
        }
    }
}

// ============================================================================
// AURORA — Batch 306, tema ke-6. Permintaan user eksplisit: "100% karya hasil ide sendiri tanpa
// contek gaya desain visual apapun" — jadi mekanisme di bawah ini SENGAJA tidak meniru
// tactileEmboss()/skeuEmboss() (shadow/bevel) di atas, calmScanlines()/calmGrain() (retro
// artifact), atau hazeEffect() BlurUtils.kt (blur asli) — kedalaman/identitas di sini datang
// dari WARNA YANG MENGALIR (animated hue-shift), sebuah mekanisme yang belum pernah dipakai di
// app ini sama sekali sampai batch ini.
//
// FASE 1/N dari rollout tema baru (pola sama persis LiquidGlassTypography/LiquidGlassShapes
// Batch 279 — "purely additif, 0 pemakaian di luar file definisi, 0 perubahan visual sampai
// fase registrasi identitas"): fungsi ini BELUM dipanggil dari mana pun (0 call site), dan
// ThemeIdentity.AURORA BELUM ditambahkan ke enum — sengaja dipisah krn `colorsFor()` di
// Theme.kt pakai `when` EXHAUSTIVE (bukan `when` + `else` seperti dispatcher typography/shapes),
// jadi begitu 1 entry enum baru ditambah, SEMUA cabang termasuk warna/typography/shapes WAJIB
// terisi sekaligus di batch yang sama — pola sama kenapa Liquid Glass dulu juga menunda
// registrasi enum ke fase terpisah (isLiquidGlassTheme() sendiri baru muncul Batch 281, fase 3).
//
// Konsep yang sudah dikonfirmasi user sebelum batch ini: (1) Aurora terkunci GELAP PERMANEN
// (aurora borealis = fenomena malam — pola sama CalmRetroColors, bukan otonom 2 mode ala
// Apple/Tactile/Skeu/LiquidGlass), (2) cakupan efek AMBIENT BACKGROUND SAJA dulu (bukan
// rim-glow di tiap panel — itu eksplisit "dipertimbangkan lagi nanti" oleh user, BUKAN dibatalkan
// permanen, BUKAN juga dikerjakan diam-diam duluan).
//
// Mekanisme: BUKAN posisi gradien yang bergeser (menggeser fraction stop berisiko 2 stop
// bertabrakan di 0f/1f, red flag rendering) — sebagai gantinya 5 titik stop TETAP di
// (0/0.22/0.48/0.74/1.0), dan WARNA di 3 stop tengah saling di-lerp() antar 2 hue aurora
// bersebelahan seiring `phase` (0f<->1f, infinite, Reverse — bolak-balik halus, bukan
// Restart yang lompat patah di ujung siklus). Stop pertama & terakhir tetap Color.Transparent
// permanen supaya wash ini berbaur ke tepi kanvas, bukan kotak warna bertepi tegas.
// (Batch 784: mekanisme fase kini `Animatable` + loop terstruktur yang bisa dijeda; lihat blok Batch 784 di bawah.)
// Durasi 20000ms (20 detik) SATU ARAH, direverse (~40 detik/siklus penuh) — sengaja lambat/tenang
// krn ini elemen ambient di BELAKANG seluruh konten, bukan aksen yang butuh menarik perhatian;
// titik awal, seperti semua tuning ambient lain di file/project ini, WAJIB dikonfirmasi ulang
// begitu tampil di device sungguhan.
//
// BELUM dipasang ke root Surface (MainActivity.kt, protected/parsial) — itu fase berikutnya,
// sesudah ThemeIdentity.AURORA + AuroraColors terdaftar (fase 2).
// Batch 784 — kebijakan user "animasi hanya di layar Now Playing saat lagu diputar": aliran warna HANYA berjalan selama [animated]
// bernilai true (dari `MainActivity`: `AmbientMotion.animating`); gerbang tutup = loop dibatalkan dan fase BEKU di nilai terakhir
// (latar statis, tanpa lompatan), gerbang buka lagi = lanjut dari fase itu dengan kecepatan sama (20 dtk per 0..1, bolak-balik).
// `Animatable` + loop terstruktur menggantikan `rememberInfiniteTransition` (tak bisa dijeda tanpa mereset fase). Fase dibaca di FASE
// GAMBAR (`drawBehind`), bukan komposisi: tiap frame hanya menggambar ulang kotak root, 0 rekomposisi (pelajaran Batch 328).
// `animated` default true = perilaku lama bagi pemanggil lain; dibaca lewat `snapshotFlow` sehingga perubahan gerbang tak merekomposisi.
@Composable
fun Modifier.auroraGlow(animated: () -> Boolean = { true }): Modifier {
    val phase = remember { Animatable(0f) }
    val gate by rememberUpdatedState(animated)
    LaunchedEffect(Unit) {
        snapshotFlow { gate() }.collectLatest { on ->
            if (!on) return@collectLatest
            while (isActive) {
                val target = if (phase.value < 0.5f) 1f else 0f
                val legMs = (abs(target - phase.value) * AURORA_LEG_MS).toInt().coerceAtLeast(1)
                phase.animateTo(target, tween(durationMillis = legMs, easing = LinearEasing))
            }
        }
    }
    return this.drawBehind { drawRect(brush = auroraGlowBrush(phase.value)) }
}

/** Durasi satu arah penuh (fase 0 -> 1) aliran warna Aurora: 20 dtk, sengaja lambat/tenang (elemen ambient di belakang konten). */
private const val AURORA_LEG_MS = 20_000f

private fun auroraGlowBrush(phase: Float): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.00f to Color.Transparent,
        0.22f to lerp(AuroraGreen, AuroraTeal, phase).copy(alpha = AuroraGlowAlpha),
        0.48f to lerp(AuroraTeal, AuroraViolet, phase).copy(alpha = AuroraGlowAlpha * 0.85f),
        0.74f to lerp(AuroraViolet, AuroraMagenta, phase).copy(alpha = AuroraGlowAlpha * 0.6f),
        1.00f to Color.Transparent
    )
)

// ============================================================================
// Batch 767 — PINTU MESIN KEDALAMAN BERSAMA (semua identitas). Gambar relief ada di `ReliefEngine.kt`
// (spesifikasi Modular 3D Relief: tangga luminansi, pahatan 45 derajat tanpa blur, garis pengunci tepi).
// Menggantikan mesin bayangan Gaussian ber-bitmap (Batch 551-700). Identitas Klein tetap lewat `BrutalTile.kt`.
// ============================================================================

/**
 * Lempeng timbul (+Z) berkedalaman: ekstrusi padat di belakang -> `.clip(shape)` -> permukaan + pahatan 45 derajat.
 * [pressed] non-null = elemen interaktif (bergeser masuk lalu cekung saat true); null = statis.
 * [faceTop]/[faceBottom] = warna permukaan tema (mesin memakai titik tengahnya dan menegakkan tangga luminansi);
 * [isDark] default = mode tema aktif (preview picker tema mengirim mode preview-nya sendiri).
 */
@Composable
fun Modifier.neuDepth(
    shape: Shape,
    elevation: Dp,
    faceTop: Color,
    faceBottom: Color,
    pressed: Boolean? = null,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier {
    val face = lerp(faceTop, faceBottom, 0.5f)
    val tokens = remember(face, isDark) { reliefTokens(face, isDark) }
    val press: State<Float>? = if (pressed != null) reliefPress(pressed, "neuDepthPress") else null
    return this
        .reliefCast(shape, tokens, ReliefSpec.depthDp(elevation.value), press)
        .clip(shape)
        .reliefFace(shape, tokens, press)
}

/** Progres tekan 0..1: masuk 60ms (instan di ujung jari), keluar 120ms. */
@Composable
private fun reliefPress(pressed: Boolean, label: String): State<Float> = animateFloatAsState(
    targetValue = if (pressed) 1f else 0f,
    animationSpec = tween(durationMillis = if (pressed) ReliefSpec.PRESS_IN_MS else ReliefSpec.PRESS_OUT_MS),
    label = label
)

/** Kartu datar tema non-panel (Apple, Calm Retro, Aurora) — warna permukaan dari `colorScheme.surface`.
 *  Pasangkan dengan `Surface(color = Color.Transparent, tonalElevation = 0.dp)` (pola yang sama
 *  dgn cabang Tactile/Neumorphism): fill digambar di sini, bukan oleh Surface.
 *  Batch 762 — identitas Klein Brutalist: tile brutalis ([brutalTile]: bentuk potong + border + bayangan keras; tekan = tenggelam)
 *  menggantikan kedalaman Gaussian, untuk semua pemanggil sekaligus. [brutal] = false memilih keluar (pelat hero Now Playing);
 *  Batch 763: bentuk bundar penuh (`CircleShape`) ikut tile brutalis tetap bundar (relief busur). Tema lain: 0 perubahan. */
@Composable
fun Modifier.neuSurface(shape: Shape, elevation: Dp = 8.dp, pressed: Boolean? = null, brutal: Boolean = true): Modifier {
    val surface = MaterialTheme.colorScheme.surface
    if (brutal && isUltramarineTheme()) {
        return this.brutalTile(face = surface, pressed = pressed == true, shape = brutalTileShapeFor(shape))
    }
    return this.neuDepth(shape = shape, elevation = elevation, faceTop = surface, faceBottom = surface, pressed = pressed)
}

/**
 * Batch 557 — TILE baris (baris Pengaturan + baris daftar lagu): satu pintu untuk semua identitas.
 * Tactile -> [tactileEmboss], Neumorphism -> [skeuEmboss], Apple/Calm Retro/Liquid Glass/Aurora ->
 * [neuSurface]. Liquid Glass SENGAJA `neuSurface()` (bukan `frostedGlass()`): blur Haze per baris
 * yang ikut di-scroll terlalu mahal (lihat catatan performa `BlurUtils.kt`). Fill digambar mesin
 * kedalaman, jadi node ini TIDAK boleh punya `.background()` permukaan lagi; pasang `.clickable`
 * SESUDAH modifier ini supaya ripple ter-clip ke bentuk tile.
 * Batch 564 — [active]: keadaan tile aktif (mis. baris saklar ON); hanya Neumorphism yang
 * menggambarnya (rel ruby + pendar + wash anggur menguat), tema lain mengabaikan.
 */
@Composable
fun Modifier.neuRowTile(
    shape: Shape = RoundedCornerShape(Radius.xl),
    elevation: Dp = 4.dp,
    pressed: Boolean? = null,
    active: Boolean = false,
    // Batch 762 — false = tetap kedalaman lama di identitas Klein (lihat [neuSurface]); default true = ikut tile brutalis.
    brutal: Boolean = true
): Modifier = when {
    isTactileTheme() -> this.tactileEmboss(shape = shape, elevation = elevation, pressed = pressed == true)
    isSkeuTheme() -> this.skeuEmboss(shape = shape, elevation = elevation, pressed = pressed == true, active = active)
    else -> this.neuSurface(shape = shape, elevation = elevation, pressed = pressed, brutal = brutal)
}

/**
 * Batch 559 — tile baris yang bisa DITEKAN: [neuRowTile] + sumur cekung selama jari menekan
 * (Tactile/Neumorphism ikut skala emboss 0.985/0.978). Tanpa ripple/overlay (Batch 560), clip dari
 * mesin kedalaman. Pasang `.padding()` isi SESUDAH modifier ini; jangan tambah `.clickable` lagi.
 * Batch 561 — sumur TIDAK lagi dibaca dari `PressInteraction` milik `clickable`: di dalam kontainer
 * scroll (LazyColumn) Compose menunda `Press` ~100ms (`tapIndicationDelay`) dan tap singkat baru
 * mengirim Press+Release sekaligus saat jari diangkat -> sumur nyaris tak terlihat. Kini sumur
 * dipicu [neuInstantPress] (saat jari MENYENTUH, tanpa jeda; batal bila jari bergeser > touch slop
 * = mulai scroll, atau bila anak seperti tombol favorit sudah mengonsumsi sentuhan). [held] = tetap
 * terbenam walau jari sudah lepas/bergeser (baris TERPILIH di mode pilih; sweep-select mengonsumsi
 * gerakan jari sehingga tanpa ini sumur lenyap tepat saat drag-select dimulai).
 */
@Composable
fun Modifier.neuPressTile(
    shape: Shape = RoundedCornerShape(Radius.xl),
    elevation: Dp = 4.dp,
    held: Boolean = false,
    // Batch 745 — aksesibilitas: label aksi + peran untuk pembaca layar (null = perilaku lama persis).
    // `onClick` TETAP parameter terakhir supaya pemanggil dengan lambda di ekor tidak berubah.
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val touching = remember { mutableStateOf(false) }
    return this
        .neuRowTile(shape = shape, elevation = elevation, pressed = touching.value || held)
        .clickable(
            interactionSource = interactionSource,
            // Batch 560 — TANPA indication: sumur cekung milik tile sudah jadi feedback tekan;
            // `NeuDepthIndication` (LocalIndication) di atasnya akan jadi dobel.
            indication = null,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick
        )
        // Batch 561 — SESUDAH `.clickable` (= lebih dalam di rantai): pada pass Main node ini jalan
        // SEBELUM `clickable` milik tile dan SESUDAH anak (IconButton favorit/menu, Checkbox), sehingga
        // `requireUnconsumed = true` hanya lolos untuk sentuhan yang memang milik tile ini.
        .neuInstantPress(touching)
}

/**
 * Batch 561 — penanda "jari sedang menyentuh" TANPA jeda: [touching] jadi true pada event down
 * pertama dan false saat jari diangkat / dibatalkan / bergeser lebih dari touch slop (gerakan itu
 * = scroll atau drag, bukan tap). Tidak mengonsumsi apa pun, jadi `clickable`, scroll, dan
 * `detectDragGesturesAfterLongPress` (sweep-select) tetap jalan persis seperti semula.
 * [pass]/[requireUnconsumed]: default Main + true untuk node yang dipasang SESUDAH `clickable` tile;
 * komponen tanpa anak yang mengonsumsi (tombol play/pause) memakai Initial + false.
 */
internal fun Modifier.neuInstantPress(
    touching: MutableState<Boolean>,
    pass: PointerEventPass = PointerEventPass.Main,
    requireUnconsumed: Boolean = true
): Modifier = this.pointerInput(touching, pass, requireUnconsumed) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = requireUnconsumed, pass = pass)
        touching.value = true
        try {
            val slop = viewConfiguration.touchSlop
            while (true) {
                val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || (change.position - down.position).getDistance() > slop) break
            }
        } finally {
            touching.value = false
        }
    }
}

/**
 * Batch 561 — KUNCI AKSEN timbul untuk tombol aksi utama (play/pause NowPlaying), SEMUA tema.
 * Batch 767 — primitif aksen mesin relief: diam = lempeng aksen timbul (dinding = aksen digelapkan, bibir =
 * aksen diterangkan, garis pengunci dari tema); tekan = bergeser masuk menjadi sumur aksen (bayangan dalam
 * aksen gelap + bibir terang). Permukaan = [accent] apa adanya (kontras ikon tak berubah). Sudah mengandung
 * `.clip(shape)`; konten digambar di atasnya.
 */
@Composable
fun Modifier.neuAccentKey(
    shape: Shape,
    accent: Color,
    elevation: Dp = 10.dp,
    pressed: Boolean,
    isDark: Boolean = LocalIsDarkTheme.current,
    bezel: Color? = null
): Modifier {
    // Batch 764 — identitas Klein Brutalist: tombol aksi = blok potong berbayangan keras ([brutalAccentKey]); warna aksen tetap.
    if (isUltramarineTheme()) {
        return this.brutalAccentKey(accent, pressed, isDark)
    }
    val canvas = MaterialTheme.colorScheme.background
    val outerRim = remember(canvas, isDark) { reliefTokens(canvas, isDark).rim }
    val tokens = accentReliefTokens(accent)
    val press = reliefPress(pressed, "neuAccentKeyPress")
    val depth = min(ReliefSpec.depthDp(elevation.value), ReliefSpec.ACCENT_DEPTH_DP)
    return this
        .reliefCast(shape, tokens.copy(rim = outerRim), depth, press)
        .clip(shape)
        .reliefFace(shape, tokens, press, insetDp = ReliefSpec.WELL_INSET_DP)
        .drawBehind { if (bezel != null) drawNeuBezel(shape, bezel, press.value) }
}

// Batch 565 — [bezel] (dipakai HANYA Neumorphism = gilt): cincin tipis 1.25dp inset 5dp, menjadikan tombol aksi utama
// "medali". Memudar setengah saat ditekan.
private fun DrawScope.drawNeuBezel(shape: Shape, bezel: Color, t: Float) {
    val inset = 5.dp.toPx()
    val rw = size.width - 2f * inset
    val rh = size.height - 2f * inset
    if (rw <= 8f || rh <= 8f) return
    val ringA = 1f - 0.5f * t
    translate(left = inset, top = inset) {
        drawOutline(
            outline = shape.createOutline(Size(rw, rh), layoutDirection, this),
            brush = Brush.linearGradient(
                0.00f to bezel.copy(alpha = 0.85f * ringA),
                0.50f to bezel.copy(alpha = 0.22f * ringA),
                1.00f to bezel.copy(alpha = 0.60f * ringA),
                start = Offset(0f, 0f),
                end = Offset(rw, rh)
            ),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }
}

/** Ekstrusi SAJA untuk konten OPAK yang menggambar dirinya sendiri (hero album art): tanpa permukaan/pahatan,
 *  tanpa `.clip()` — pasang SEBELUM `.clip(shape)` milik pemanggil. Warna diturunkan dari kanvas tema. */
@Composable
fun Modifier.neuCastOnly(
    shape: Shape,
    elevation: Dp = 8.dp,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier {
    val canvas = MaterialTheme.colorScheme.background
    val tokens = remember(canvas, isDark) { reliefTokens(canvas, isDark) }
    return this.reliefCast(shape, tokens, ReliefSpec.depthDp(elevation.value), null)
}

/** Ekstrusi untuk panel KACA (tint di atasnya tembus pandang) — dipakai `frostedGlass()` SEBELUM `.background(tint)`. */
@Composable
internal fun Modifier.neuHollowShadow(
    shape: Shape,
    tint: Color,
    elevation: Dp = 8.dp,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier {
    val tokens = remember(tint, isDark) { reliefTokens(tint, isDark) }
    return this.reliefCastHollow(shape, tokens, ReliefSpec.depthDp(elevation.value))
}

/** Pahatan tepi untuk panel KACA — dipakai `frostedGlass()` SETELAH `.background(tint)` supaya tak tertimbun tint. */
@Composable
internal fun Modifier.neuBevelOnly(
    shape: Shape,
    tint: Color,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier {
    val tokens = remember(tint, isDark) { reliefTokens(tint, isDark) }
    return this.reliefFace(shape, tokens, press = null, paintFace = false)
}

/**
 * Batch 555 — PALUNG CEKUNG (-Z) permanen untuk bilah tab bawah: dasar gelap + bayangan dalam padat kiri-atas +
 * bibir pantul kanan-bawah. [base] = warna permukaan bilah tema aktif. Sudah mengandung `.clip(shape)`.
 * Batch 762 — identitas Klein Brutalist: palung bertepi bersudut potong ([brutalTrough]).
 */
@Composable
fun Modifier.neuTrough(
    shape: Shape,
    base: Color,
    isDark: Boolean = LocalIsDarkTheme.current
): Modifier = if (isUltramarineTheme()) {
    this.brutalTrough(base = base, shape = brutalTileShapeFor(shape), isDark = isDark)
} else {
    val tokens = remember(base, isDark) { reliefTokens(base, isDark) }
    this
        .clip(shape)
        .reliefFace(shape, tokens, press = null, sunken = true, insetDp = ReliefSpec.WELL_INSET_DP)
}

/**
 * Batch 555 — KUNCI TIMBUL yang meluncur di dalam [neuTrough]: ekstrusi padat + permukaan [base] apa adanya
 * (kontras label tak berubah) + pahatan 45 derajat. Digambar DI BELAKANG konten node; node ini tak boleh punya
 * latar opak sendiri. [count] = jumlah tab; [widthFraction] = lebar relatif SATU slot tab; [heightFraction] =
 * tinggi relatif tinggi node; [position] = pusat kunci dalam satuan tab, dibaca di fase GAMBAR.
 * [wine] = true (HANYA Neumorphism): lapisan aksen burgundy ([drawSkeuKeyWine]) di atas permukaan kunci.
 */
@Composable
fun Modifier.neuSlidingKey(
    shape: Shape,
    base: Color,
    count: Int,
    widthFraction: Float,
    heightFraction: Float,
    elevation: Dp = 4.dp,
    isDark: Boolean = LocalIsDarkTheme.current,
    wine: Boolean = false,
    position: () -> Float
): Modifier {
    // Batch 762 — identitas Klein Brutalist: kunci datar bersudut potong + border + bayangan keras ([brutalSlidingKey]); warna
    // permukaan = [base] apa adanya (kontras ikon/label tak berubah). Tema lain jatuh ke mesin relief di bawah.
    if (isUltramarineTheme()) {
        return this.brutalSlidingKey(base, count, widthFraction, heightFraction, isDark, position)
    }
    val tokens = remember(base, isDark) { reliefTokens(base, isDark, liftFace = false) }
    return this.reliefKey(
        shape = shape,
        tokens = tokens,
        count = count,
        widthFraction = widthFraction,
        heightFraction = heightFraction,
        depthDp = ReliefSpec.depthDp(elevation.value),
        position = position,
        overlayKey = wine to isDark
    ) { kw, kh -> if (wine) drawSkeuKeyWine(kw, kh, isDark) }
}

/** Batch 565 — lapisan aksen burgundy kunci geser bilah tab Neumorphism (lihat KDoc [neuSlidingKey]). [kw]/[kh] =
 *  ukuran KUNCI (bukan node); dipanggil di dalam `translate` + `clipPath(keyPath)`, jadi koordinat (0,0) = pojok
 *  kiri-atas kunci. Tanpa bitmap/BlurMaskFilter: 3 gradien langsung. */
private fun DrawScope.drawSkeuKeyWine(kw: Float, kh: Float, isDark: Boolean) {
    if (kw < 8f || kh < 8f) return
    val wine = if (isDark) SkeuWine else SkeuAccentLight
    val gilt = if (isDark) SkeuGilt else SkeuGiltDeep
    val ruby = if (isDark) SkeuRubyHi else SkeuWineLit
    // 1. WASH anggur diagonal (arah cahaya tema): pekat kiri-atas, habis di kanan-bawah.
    drawRect(
        brush = Brush.linearGradient(
            0.00f to wine.copy(alpha = if (isDark) 0.46f else 0.16f),
            0.65f to wine.copy(alpha = if (isDark) 0.14f else 0.05f),
            1.00f to wine.copy(alpha = 0f),
            start = Offset(0f, 0f),
            end = Offset(kw, kh)
        ),
        size = Size(kw, kh)
    )
    // 2. PENDAR ruby di belakang ikon (pusat sedikit di atas tengah, tempat ikon duduk): permata menyala dari dalam.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(ruby.copy(alpha = if (isDark) 0.20f else 0.09f), ruby.copy(alpha = 0f)),
            center = Offset(kw / 2f, kh * 0.40f),
            radius = kw * 0.46f
        ),
        size = Size(kw, kh)
    )
    // 3. HAIRLINE gilt tepi atas, tepat di bawah bevel (memudar di kedua ujung) — keluarga sama dgn `drawSkeuWine`.
    val inset = kw * 0.14f
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to gilt.copy(alpha = 0f),
            0.5f to gilt.copy(alpha = if (isDark) 0.55f else 0.42f),
            1.0f to gilt.copy(alpha = 0f),
            startX = inset,
            endX = kw - inset
        ),
        topLeft = Offset(inset, 1.5.dp.toPx()),
        size = Size(kw - 2f * inset, 0.75.dp.toPx())
    )
}

/**
 * Batch 560 — pengganti ripple SELURUH app: saat jari menekan, area klik TERBENAM — redaman tipis +
 * bayangan dalam padat di tepi kiri-atas dan bibir pantul di tepi kanan-bawah (Batch 767), masuk 60ms,
 * keluar 120ms.
 * Dipasang di `AudioPlayerTheme` lewat `LocalIndication` + `LocalRippleConfiguration = null` (yang
 * kedua mematikan ripple M3 yang di-hardcode komponen, mis. `IconButton`). Bentuk mengikuti clip
 * pemilik klik (persegi bila tak ada clip). Tile `neuPressTile()` memakai `indication = null`: sumur
 * miliknya sendiri sudah jadi feedback tekan. Pola `IndicationNodeFactory` sama dgn
 * `NoRippleIndication` (equals/hashCode WAJIB eksplisit, log_fail_425).
 */
object NeuDepthIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        NeuDepthIndicationNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -2
}

private class NeuDepthIndicationNode(
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {
    private val depth = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var held = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        held++
                        launch { depth.animateTo(1f, tween(durationMillis = ReliefSpec.PRESS_IN_MS)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        held = (held - 1).coerceAtLeast(0)
                        if (held == 0) launch { depth.animateTo(0f, tween(durationMillis = ReliefSpec.PRESS_OUT_MS)) }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val p = depth.value
        if (p <= 0.001f) return
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return
        // Batch 767 — pahatan padat tanpa gradien: bayangan dalam kiri-atas + bibir pantul kanan-bawah.
        val band = ReliefSpec.PUSH_INSET_DP.dp.toPx().coerceAtMost(minOf(w, h) / 4f)
        val lip = ReliefSpec.LIT_EDGE_DP.dp.toPx().coerceAtMost(band)
        val shade = Color.Black.copy(alpha = 0.45f * p)
        val lit = Color.White.copy(alpha = 0.16f * p)
        drawRect(color = Color.Black.copy(alpha = 0.10f * p))
        drawRect(color = shade, size = Size(w, band))
        drawRect(color = shade, topLeft = Offset(0f, band), size = Size(band, h - band))
        drawRect(color = lit, topLeft = Offset(band, h - lip), size = Size(w - band, lip))
        drawRect(color = lit, topLeft = Offset(w - lip, band), size = Size(lip, h - band - lip))
    }
}

/**
 * Batch 569 — FILLET gilt tipis di tepi thumbnail art (keluarga fillet hero album art Batch 566): garis emas diagonal
 * terang -> redup -> terang, `Stroke` 1.6dp berpusat di tepi (separuh luar ter-clip `.clip(shape)` pemanggil = 0.8dp
 * tampak), digambar DI ATAS isi art. HANYA Neumorphism; tema lain mengembalikan `this` (0 perubahan). WAJIB dipanggil
 * SETELAH `.clip(shape)` dengan [shape] yang SAMA, dan SEBELUM `AlbumArt` menambah `background` (urutan rantai = art
 * tergambar dulu, fillet menimpanya).
 */
@Composable
fun Modifier.neuArtFillet(shape: Shape): Modifier {
    if (!isSkeuTheme()) return this
    val gilt = if (LocalIsDarkTheme.current) SkeuGilt else SkeuGiltDeep
    return this.drawWithContent {
        drawContent()
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            brush = Brush.linearGradient(
                0.0f to gilt.copy(alpha = 0.90f),
                0.5f to gilt.copy(alpha = 0.18f),
                1.0f to gilt.copy(alpha = 0.60f),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}
