package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

// SYNTHWAVE NOIR (spesifikasi "04_Theme_Synthwave_Noir"). Token di bawah = nilai HEX spesifikasi apa adanya.
internal val SynthCanvas = Color(0xFF0F1119)
internal val SynthSurface = Color(0xFF181C2A)
internal val SynthRecessed = Color(0xFF08090E)
internal val SynthRimLight = Color(0xFF353D59)
internal val SynthRimDark = Color(0xFF05060A)
internal val SynthExtrude1 = Color(0xFF131622)
internal val SynthExtrude2 = Color(0xFF0C0E16)
internal val SynthExtrude3 = Color(0xFF06070B)
internal val SynthMagenta = Color(0xFF9E2A6B)
internal val SynthMagentaHi = Color(0xFFC84B91)
internal val SynthMagentaLo = Color(0xFF5C143D)
internal val SynthText = Color(0xFFD5D9E8)
internal val SynthTextMuted = Color(0xFF7E87A6)

// Turunan (tidak ada di spesifikasi): `#9E2A6B` hanya 2,4:1 sebagai teks/ikon di atas permukaan, jadi role `primary`
// memakai orchid yang diterangkan. Magenta asli tetap jadi BLOK warna (primaryContainer, cakram matahari).
internal val SynthAccent = Color(0xFFD468A5)
private val SynthSurfaceVariant = Color(0xFF1A1F2E)

internal val SynthwaveColors = darkColorScheme(
    primary = SynthAccent,
    onPrimary = SynthRecessed,
    primaryContainer = SynthMagenta,
    onPrimaryContainer = Color.White,
    inversePrimary = SynthMagenta,
    secondary = SynthTextMuted,
    onSecondary = SynthRecessed,
    secondaryContainer = SynthMagentaLo,
    onSecondaryContainer = SynthText,
    tertiary = Color(0xFF9AA6D6),
    onTertiary = SynthRecessed,
    tertiaryContainer = SynthRimLight,
    onTertiaryContainer = SynthText,
    background = SynthCanvas,
    onBackground = SynthText,
    surface = SynthSurface,
    onSurface = SynthText,
    surfaceVariant = SynthSurfaceVariant,
    onSurfaceVariant = SynthTextMuted,
    surfaceDim = SynthRecessed,
    surfaceBright = SynthRimLight,
    surfaceContainerLowest = SynthRecessed,
    surfaceContainerLow = SynthExtrude1,
    surfaceContainer = SynthSurface,
    surfaceContainerHigh = SynthSurfaceVariant,
    surfaceContainerHighest = SynthSurfaceVariant,
    inverseSurface = SynthText,
    inverseOnSurface = SynthCanvas,
    outline = SynthRimLight,
    outlineVariant = SynthRimLight,
    surfaceTint = SynthSurface,
    error = Color(0xFFFF7A85),
    onError = SynthRecessed,
    errorContainer = Color(0xFF5C1A24),
    onErrorContainer = Color(0xFFFFD9DC)
)

private val SynthCorner = RoundedCornerShape(2.dp)

internal val SynthwaveShapes = Shapes(
    extraSmall = SynthCorner,
    small = SynthCorner,
    medium = SynthCorner,
    large = SynthCorner,
    extraLarge = SynthCorner
)

// Display/heading = sans berjarak lebar; label teknis = monospace (font sistem, JetBrains Mono tidak dibundel).
private fun TextStyle.wide(tracking: Float) = copy(fontFamily = FontFamily.SansSerif, letterSpacing = tracking.em)
private fun TextStyle.tech() = copy(fontFamily = FontFamily.Monospace, letterSpacing = 0.02.em)

internal val SynthwaveTypography: Typography = AppleTypography.run {
    copy(
        displayLarge = displayLarge.wide(0.14f),
        displayMedium = displayMedium.wide(0.14f),
        displaySmall = displaySmall.wide(0.14f),
        headlineLarge = headlineLarge.wide(0.14f),
        headlineMedium = headlineMedium.wide(0.12f),
        headlineSmall = headlineSmall.wide(0.10f),
        titleLarge = titleLarge.wide(0.10f),
        titleMedium = titleMedium.wide(0.04f),
        titleSmall = titleSmall.wide(0.04f),
        labelLarge = labelLarge.tech(),
        labelMedium = labelMedium.tech(),
        labelSmall = labelSmall.tech()
    )
}

@Composable
fun isSynthwaveTheme(): Boolean = MaterialTheme.colorScheme.primary == SynthAccent

/** Sudut 2dp untuk semua tile Synthwave; lingkaran (elemen fokus) dipertahankan. */
internal fun synthShapeFor(shape: Shape): Shape = if (shape == CircleShape) CircleShape else SynthCorner

private val SynthSurfaces = setOf(SynthCanvas, SynthSurface, SynthSurfaceVariant, SynthRecessed, SynthExtrude1)

/** Token relief literal untuk permukaan Synthwave; null = bukan permukaan tema ini. */
internal fun synthwaveReliefTokens(surface: Color): ReliefTokens? {
    if (surface !in SynthSurfaces) return null
    return ReliefTokens(
        face = surface,
        floor = SynthRecessed,
        cavity = SynthRimDark,
        bevel = SynthRimLight,
        rim = SynthRimLight,
        wall = SynthExtrude3,
        wallTop = SynthExtrude1,
        wallMid = SynthExtrude2,
        stepped = true
    )
}

/** Tombol aksen: garis kunci orchid + dinding plum tua. */
internal fun synthwaveAccentTokens(accent: Color): ReliefTokens? {
    if (accent != SynthAccent && accent != SynthMagenta) return null
    return ReliefTokens(
        face = accent,
        floor = accent,
        cavity = SynthMagentaLo,
        bevel = SynthMagentaHi,
        rim = SynthMagentaHi,
        wall = SynthMagentaLo,
        stepped = true
    )
}

/**
 * Relief 3D statis. Diam (+Z): rim terang di atas-kiri, tiga lapis ekstrusi di bawah-kanan. Ditekan (-Z, [press] = 1):
 * bayangan rongga di atas-kiri, rim pantul di bawah-kanan. Hanya persegi/lingkaran rata, tanpa blur.
 */
internal fun DrawScope.drawSynthRelief(outline: Outline, tokens: ReliefTokens, press: Float) {
    val step = 1.dp.toPx()
    val round = outline is Outline.Rounded && outline.roundRect.topLeftCornerRadius.x >= size.minDimension / 2f - 0.5f
    if (round) {
        drawOutline(outline, if (press > 0.5f) tokens.cavity else tokens.bevel, style = Stroke(width = step * 3f))
        return
    }
    val w = size.width
    val h = size.height
    val rest = 1f - press
    if (rest > 0.01f) {
        val layers = listOf(tokens.wall, tokens.wallMid, tokens.wallTop)
        layers.forEachIndexed { index, color ->
            val inset = step * (layers.size - index)
            drawRect(color, Offset(0f, h - inset), Size(w, step), alpha = rest)
            drawRect(color, Offset(w - inset, 0f), Size(step, h), alpha = rest)
        }
        drawRect(tokens.bevel, size = Size(w, step), alpha = rest)
        drawRect(tokens.bevel, size = Size(step, h), alpha = rest)
    }
    if (press > 0.01f) {
        drawRect(tokens.cavity, size = Size(w, step * 3f), alpha = press)
        drawRect(tokens.cavity, size = Size(step * 3f, h), alpha = press)
        drawRect(tokens.bevel, Offset(0f, h - step), Size(w, step), alpha = press)
        drawRect(tokens.bevel, Offset(w - step, 0f), Size(step, h), alpha = press)
    }
}

/** Bentuk hardcode milik layar: Synthwave memaksanya ke sudut 2dp; tema lain memakai [default] apa adanya. */
@Composable
fun themedShape(default: Shape): Shape = if (isSynthwaveTheme()) synthShapeFor(default) else default

/** Tombol M3 berbentuk pil penuh dan tidak membaca `Shapes` tema, jadi bentuknya diteruskan eksplisit. */
@Composable
fun themedButtonShape(): Shape = themedShape(ButtonDefaults.shape)
