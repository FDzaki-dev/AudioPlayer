package com.rudi.audioplayer.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.LocalIsDarkTheme
import com.rudi.audioplayer.ui.theme.SkeuAccentLight
import com.rudi.audioplayer.ui.theme.SkeuGilt
import com.rudi.audioplayer.ui.theme.SkeuRubyHi
import com.rudi.audioplayer.ui.theme.SkeuRubyLo
import com.rudi.audioplayer.ui.theme.SkeuWine
import com.rudi.audioplayer.ui.theme.SkeuWineDeep
import com.rudi.audioplayer.ui.theme.SkeuWineLit
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import com.rudi.audioplayer.ui.theme.BrutalTileMath
import com.rudi.audioplayer.ui.theme.BrutalTileShape
import com.rudi.audioplayer.ui.theme.UltramarineAccent
import com.rudi.audioplayer.ui.theme.UltramarineBackground
import com.rudi.audioplayer.ui.theme.UltramarineDarkCavity
import com.rudi.audioplayer.ui.theme.UltramarineDarkIce
import com.rudi.audioplayer.ui.theme.UltramarineDarkKlein
import com.rudi.audioplayer.ui.theme.UltramarineInk
import com.rudi.audioplayer.ui.theme.UltramarineSecondaryText
import com.rudi.audioplayer.ui.theme.UltramarineSurfaceVariant
import com.rudi.audioplayer.ui.theme.brutalCutPath
import com.rudi.audioplayer.ui.theme.brutalEdgeBottomRight
import com.rudi.audioplayer.ui.theme.brutalEdgePath
import com.rudi.audioplayer.ui.theme.brutalEdgeTopLeft
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isUltramarineTheme

// Saklar statis: warna rata bertepi keras (0 gradien, 0 bitmap, 0 animasi). Ilusi sumur dan kubah berasal dari bentuk yang
// digeser searah cahaya kiri-atas. Resolusi `Switch` lewat package yang sama, jadi titik panggil tidak berubah.
// Geometri luar: track 52x30dp, kenop 22dp, jarak 4dp. Neumorphism = persegi membulat; tema lain = pil.

private val SwitchTrackWidth = 52.dp
private val SwitchTrackHeight = 30.dp
private val SwitchThumbSize = 22.dp
private val SwitchThumbGap = 4.dp

/** Palet satu saklar: pasangan OFF/ON di-lerp oleh `progress` (tanpa layer alpha tambahan). */
private data class NeuSwitchPalette(
    val offTop: Color,
    val offBottom: Color,
    val onTop: Color,
    val onBottom: Color,
    val halo: Color,
    val glow: Color,
    val thumbHiOff: Color,
    val thumbMidOff: Color,
    val thumbLoOff: Color,
    val thumbHiOn: Color,
    val thumbMidOn: Color,
    val thumbLoOn: Color,
    val jewelHi: Color,
    val jewelLo: Color,
    val pit: Color,
    val markOn: Color,
    val markOff: Color,
    val lip: Color,
    val lipAlpha: Float
)

private fun neuSwitchPalette(skeu: Boolean, isDark: Boolean, scheme: ColorScheme): NeuSwitchPalette = when {
    skeu && isDark -> NeuSwitchPalette(
        offTop = Color(0xFF070405),
        offBottom = Color(0xFF181012),
        onTop = SkeuWineDeep,
        onBottom = lerp(SkeuWine, SkeuWineLit, 0.5f),
        halo = SkeuWineLit,
        glow = SkeuRubyHi,
        thumbHiOff = Color(0xFFCFC2A9),
        thumbMidOff = Color(0xFF9E927E),
        thumbLoOff = Color(0xFF5F5545),
        thumbHiOn = Color(0xFFFBEBC8),
        thumbMidOn = Color(0xFFDDBF88),
        thumbLoOn = Color(0xFFA2804A),
        jewelHi = SkeuRubyHi,
        jewelLo = SkeuRubyLo,
        pit = Color(0xFF2B2219),
        markOn = SkeuGilt,
        markOff = Color(0xFF8A7B66),
        lip = Color(0xFFE9D7C4),
        lipAlpha = 0.22f
    )
    skeu -> NeuSwitchPalette(
        offTop = Color(0xFFC6BAAA),
        offBottom = Color(0xFFE0D6C8),
        onTop = Color(0xFF4A1224),
        onBottom = lerp(SkeuAccentLight, SkeuWineLit, 0.4f),
        halo = SkeuAccentLight,
        glow = SkeuRubyHi,
        thumbHiOff = Color(0xFFFFFBF2),
        thumbMidOff = Color(0xFFE8DEC9),
        thumbLoOff = Color(0xFFB9A98C),
        thumbHiOn = Color(0xFFFFF4DA),
        thumbMidOn = Color(0xFFEBD3A0),
        thumbLoOn = Color(0xFFB38F57),
        jewelHi = SkeuRubyHi,
        jewelLo = SkeuRubyLo,
        pit = Color(0xFF6B5A44),
        markOn = Color(0xFFF2DFB8),
        markOff = Color(0xFF6E5F52),
        lip = Color.White,
        lipAlpha = 0.75f
    )
    isDark -> NeuSwitchPalette(
        offTop = lerp(scheme.surface, Color.Black, 0.80f),
        offBottom = lerp(scheme.surface, Color.Black, 0.45f),
        onTop = lerp(scheme.primary, Color.Black, 0.70f),
        onBottom = lerp(scheme.primary, Color.Black, 0.25f),
        halo = scheme.primary,
        glow = lerp(scheme.primary, Color.White, 0.35f),
        thumbHiOff = lerp(scheme.onSurface, Color.White, 0.10f),
        thumbMidOff = lerp(scheme.onSurface, scheme.surface, 0.35f),
        thumbLoOff = lerp(scheme.onSurface, Color.Black, 0.55f),
        thumbHiOn = lerp(scheme.onSurface, Color.White, 0.45f),
        thumbMidOn = lerp(scheme.onSurface, Color.White, 0.10f),
        thumbLoOn = lerp(scheme.onSurface, Color.Black, 0.40f),
        jewelHi = lerp(scheme.primary, Color.White, 0.55f),
        jewelLo = lerp(scheme.primary, Color.Black, 0.40f),
        pit = Color(0xFF1A1A1A),
        markOn = lerp(scheme.primary, Color.White, 0.85f),
        markOff = scheme.onSurface.copy(alpha = 0.55f),
        lip = Color.White,
        lipAlpha = 0.20f
    )
    else -> NeuSwitchPalette(
        offTop = lerp(scheme.surface, Color.Black, 0.20f),
        offBottom = lerp(scheme.surface, Color.Black, 0.06f),
        onTop = lerp(scheme.primary, Color.Black, 0.35f),
        onBottom = scheme.primary,
        halo = scheme.primary,
        glow = lerp(scheme.primary, Color.White, 0.40f),
        thumbHiOff = Color.White,
        thumbMidOff = lerp(Color.White, Color.Black, 0.06f),
        thumbLoOff = lerp(Color.White, Color.Black, 0.24f),
        thumbHiOn = Color.White,
        thumbMidOn = lerp(Color.White, Color.Black, 0.04f),
        thumbLoOn = lerp(Color.White, Color.Black, 0.20f),
        jewelHi = lerp(scheme.primary, Color.White, 0.50f),
        jewelLo = lerp(scheme.primary, Color.Black, 0.35f),
        pit = Color(0xFF8A8A8A),
        markOn = Color.White,
        markOff = scheme.onSurface.copy(alpha = 0.50f),
        lip = Color.White,
        lipAlpha = 0.80f
    )
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val skeu = isSkeuTheme()
    val klein = isUltramarineTheme()
    val trackShape: Shape = if (klein) BrutalTileShape else if (skeu) RoundedCornerShape(9.dp) else CircleShape
    val pal = remember(skeu, isDark, scheme.primary, scheme.surface, scheme.onSurface) {
        neuSwitchPalette(skeu, isDark, scheme)
    }

    // Posisi statis: kenop langsung berpindah, tanpa animasi per frame.
    val progress = if (checked) 1f else 0f

    val interactionSource = remember { MutableInteractionSource() }
    val interactive = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onValueChange = onCheckedChange
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(if (onCheckedChange != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .size(SwitchTrackWidth, SwitchTrackHeight)
            .alpha(if (enabled) 1f else 0.38f)
            // di luar clip: halo + bibir luar sumur boleh melebar keluar bidang track
            .drawBehind {
                if (!klein) drawNeuSwitchHalo(pal, progress, if (skeu) 9.dp.toPx() else size.height / 2f)
            }
            .clip(trackShape)
            .then(interactive)
            .then(
                if (klein) Modifier.kleinSwitchBody(isDark) { progress }
                else Modifier.drawBehind { drawNeuSwitchBody(pal, progress, skeu) }
            )
    )
}

// Batch 764 — saklar Klein Brutalist: palung potong CEKUNG + kenop persegi potong TIMBUL berbayangan keras. Statis per
// ukuran; hanya posisi kenop mengikuti [progress] (dibaca di fase gambar).
private fun Modifier.kleinSwitchBody(isDark: Boolean, progress: () -> Float): Modifier = drawWithCache {
    val d = 1.dp.toPx()
    val w = size.width
    val h = size.height
    val ts = SwitchThumbSize.toPx()
    val gap = SwitchThumbGap.toPx()
    val cut = BrutalTileMath.CUT_MIN_DP * d
    val trackTop = brutalEdgePath(w, h, cut, false, true)
    val trackBottom = brutalEdgePath(w, h, cut, false, false)
    val thumb = brutalCutPath(ts, ts, cut, false)
    val thumbTop = brutalEdgePath(ts, ts, cut, false, true)
    val thumbBottom = brutalEdgePath(ts, ts, cut, false, false)
    val floorOff = if (isDark) UltramarineDarkCavity else UltramarineSurfaceVariant
    val floorOn = if (isDark) UltramarineDarkKlein else UltramarineAccent
    val knobOff = if (isDark) UltramarineSecondaryText else UltramarineBackground
    val knobOn = if (isDark) UltramarineDarkIce else UltramarineBackground
    val wall = Color.Black.copy(alpha = if (isDark) 0.60f else 0.28f)
    val stroke = Stroke(width = 4f * d)
    onDrawBehind {
        val p = progress()
        drawRect(lerp(floorOff, floorOn, p))
        drawRect(wall, size = Size(w, 6f * d))
        drawRect(wall, size = Size(6f * d, h))
        drawPath(trackTop, brutalEdgeTopLeft(isDark, true), style = stroke)
        drawPath(trackBottom, brutalEdgeBottomRight(isDark, true), style = stroke)
        translate(left = gap + (w - 2f * gap - ts) * p, top = (h - ts) / 2f) {
            translate(left = 2f * d, top = 2f * d) { drawPath(thumb, if (isDark) Color.Black else UltramarineInk) }
            drawPath(thumb, lerp(knobOff, knobOn, p))
            clipPath(thumb) {
                drawPath(thumbTop, brutalEdgeTopLeft(isDark, false), style = stroke)
                drawPath(thumbBottom, brutalEdgeBottomRight(isDark, false), style = stroke)
            }
        }
    }
}

/** Cincin pendar saat ON + bibir luar sumur. Ilusi timbul-tenggelam dari dua garis rata yang digeser. Digambar SEBELUM clip. */
private fun DrawScope.drawNeuSwitchHalo(pal: NeuSwitchPalette, p: Float, trackR: Float) {
    val d = 1.dp.toPx()
    val w = size.width
    val h = size.height
    if (p > 0f) {
        val grow = 3f * d
        drawRoundRect(
            color = pal.halo.copy(alpha = 0.14f * p),
            topLeft = Offset(-grow, -grow),
            size = Size(w + 2f * grow, h + 2f * grow),
            cornerRadius = CornerRadius(trackR + grow)
        )
    }
    val e = 0.75f * d
    val line = Stroke(width = 1.5f * d)
    val cr = CornerRadius(trackR)
    drawRoundRect(Color.Black.copy(alpha = 0.55f), Offset(-e, -e), size, cr, style = line)
    drawRoundRect(pal.lip.copy(alpha = pal.lipAlpha), Offset(e, e), size, cr, style = line)
}

/** Lantai + dinding + tanda pahat + kenop, seluruhnya warna rata. Digambar DI DALAM clip bentuk track. */
private fun DrawScope.drawNeuSwitchBody(pal: NeuSwitchPalette, p: Float, skeu: Boolean) {
    val d = 1.dp.toPx()
    val w = size.width
    val h = size.height
    val ts = SwitchThumbSize.toPx()
    val gap = SwitchThumbGap.toPx()
    val trackR = if (skeu) 9.dp.toPx() else h / 2f
    val thumbR = if (skeu) 7.dp.toPx() else ts / 2f
    val tx = gap + (w - 2f * gap - ts) * p
    val ty = (h - ts) / 2f
    val cr = CornerRadius(trackR)

    // ---- LANTAI + DINDING: separuh bawah lebih terang, pita gelap di atas = sumur yang masuk ke permukaan ----
    drawRect(lerp(pal.offTop, pal.onTop, p))
    drawRect(lerp(pal.offBottom, pal.onBottom, p), topLeft = Offset(0f, h * 0.55f), size = Size(w, h * 0.45f))
    drawRect(Color.Black.copy(alpha = 0.40f), size = Size(w, 4f * d))
    drawRect(pal.lip.copy(alpha = pal.lipAlpha * 0.55f), topLeft = Offset(0f, h - 2f * d), size = Size(w, 2f * d))
    drawRoundRect(Color.Black.copy(alpha = 0.40f), cornerRadius = cr, style = Stroke(width = 2f * d))

    // ---- TANDA PAHAT: "I" (ON, sisi kiri kosong) atau cincin "O" (OFF, sisi kanan kosong) ----
    val cy = h / 2f
    val cxL = gap + ts / 2f
    val cxR = w - gap - ts / 2f
    if (p > 0.5f) {
        drawLine(pal.markOn, Offset(cxL, cy - 4.2f * d), Offset(cxL, cy + 4.2f * d), strokeWidth = 1.7f * d, cap = StrokeCap.Round)
    } else {
        drawCircle(pal.markOff, radius = 3.6f * d, center = Offset(cxR, cy), style = Stroke(width = 1.5f * d))
    }

    // ---- KENOP ----
    val hi = lerp(pal.thumbHiOff, pal.thumbHiOn, p)
    val mid = lerp(pal.thumbMidOff, pal.thumbMidOn, p)
    val lo = lerp(pal.thumbLoOff, pal.thumbLoOn, p)
    val tcr = CornerRadius(thumbR)
    drawRoundRect(Color.Black.copy(alpha = 0.32f), Offset(tx + 1.5f * d, ty + 2.5f * d), Size(ts, ts), tcr)
    // Kubah: dasar gelap, muka terang digeser ke arah cahaya, lalu muka tengah -> tersisa dua sabit bertepi keras.
    drawRoundRect(lo, Offset(tx, ty), Size(ts, ts), tcr)
    drawRoundRect(hi, Offset(tx, ty), Size(ts - 1.5f * d, ts - 1.5f * d), tcr)
    drawRoundRect(mid, Offset(tx + 1.5f * d, ty + 1.5f * d), Size(ts - 3f * d, ts - 3f * d), tcr)
    // Piringan cekung: kebalikan arah cahaya badan luar.
    val inset = 4f * d
    val dishR = CornerRadius((thumbR - inset).coerceAtLeast(1f))
    val dish = ts - 2f * inset
    drawRoundRect(lo, Offset(tx + inset, ty + inset), Size(dish, dish), dishR)
    drawRoundRect(mid, Offset(tx + inset + d, ty + inset + d), Size(dish - d, dish - d), dishR)

    // pusat kenop: lubang pahatan (OFF) atau permata ruby (ON)
    val c = Offset(tx + ts / 2f, ty + ts / 2f)
    val jr = 3.4f * d
    if (p > 0.5f) {
        drawCircle(pal.jewelLo, radius = jr, center = c)
        drawCircle(pal.jewelHi, radius = jr * 0.68f, center = Offset(c.x - 0.6f * d, c.y - 0.7f * d))
        drawCircle(Color.White.copy(alpha = 0.75f), radius = 0.75f * d, center = Offset(c.x - 1.0f * d, c.y - 1.1f * d))
    } else {
        drawCircle(pal.pit, radius = jr, center = c)
    }
}
