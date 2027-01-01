package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Warna bilah/rel timbul dan sumur cekung tab terpilih (mockup nav 3D v5, ACC), diturunkan dari warna tema aktif. */
internal data class NavDeckColors(
    val faceTop: Color,
    val faceMid: Color,
    val faceBottom: Color,
    val edge: Color,
    val highlight: Color,
    val wellTop: Color,
    val wellMid: Color,
    val wellBottom: Color,
    val wellLip: Color
)

@Composable
internal fun navDeckColors(base: Color): NavDeckColors {
    val accent = MaterialTheme.colorScheme.primary
    val dark = LocalIsDarkTheme.current
    return NavDeckColors(
        faceTop = lerp(base, Color.White, if (dark) 0.10f else 0.50f),
        faceMid = lerp(base, Color.Black, if (dark) 0.05f else 0.00f),
        faceBottom = lerp(base, Color.Black, if (dark) 0.22f else 0.06f),
        edge = lerp(base, Color.Black, if (dark) 0.62f else 0.28f),
        highlight = lerp(base, Color.White, if (dark) 0.34f else 0.90f),
        wellTop = if (dark) lerp(Color.Black, accent, 0.05f) else lerp(base, Color.Black, 0.22f),
        wellMid = if (dark) lerp(Color.Black, accent, 0.22f) else lerp(base, Color.Black, 0.08f),
        wellBottom = if (dark) lerp(Color.Black, accent, 0.48f) else lerp(base, accent, 0.18f),
        wellLip = lerp(accent, Color.White, if (dark) 0.30f else 0.70f)
    )
}

/** Pelat TIMBUL kapsul: bayangan jatuh lunak, ketebalan dua tingkat, muka bergradasi, rim terang di atas. */
internal fun Modifier.navRaisedDeck(colors: NavDeckColors): Modifier = drawWithCache {
    val radius = CornerRadius(size.minDimension / 2f)
    val face = Brush.verticalGradient(0f to colors.faceTop, 0.5f to colors.faceMid, 1f to colors.faceBottom)
    val rimWidth = 1.5.dp.toPx()
    val rim = Brush.verticalGradient(
        0f to colors.highlight,
        0.35f to colors.highlight.copy(alpha = 0.35f),
        1f to colors.highlight.copy(alpha = 0.18f)
    )
    val rimStyle = Stroke(rimWidth)
    // Hanya bagian yang TERLIHAT di luar muka yang diisi (dihitung sekali per ukuran) -> tanpa overdraw.
    fun capsule(dy: Float) = Path().apply { addRoundRect(RoundRect(0f, dy, size.width, size.height + dy, radius)) }
    val body = capsule(0f)
    val below = capsule(4.dp.toPx())
    val edgeSliver = Path().apply { op(below, body, PathOperation.Difference) }
    val covered = Path().apply { op(below, body, PathOperation.Union) }
    val shadowSliver = Path().apply { op(capsule(6.dp.toPx()), covered, PathOperation.Difference) }
    onDrawBehind {
        drawPath(shadowSliver, Color.Black, alpha = 0.40f)
        drawPath(edgeSliver, colors.edge)
        drawRoundRect(face, size = size, cornerRadius = radius)
        drawRoundRect(
            rim,
            Offset(rimWidth / 2f, rimWidth / 2f),
            Size(size.width - rimWidth, size.height - rimWidth),
            CornerRadius(radius.x - rimWidth / 2f),
            style = rimStyle
        )
    }
}

/** Geometri + kuas sumur CEKUNG kapsul; dibangun sekali per ukuran. */
private class NavWell(val width: Float, val height: Float, density: Density, private val colors: NavDeckColors) {
    private val collar = with(density) { 3.dp.toPx() }
    private val unit = density.density // px per dp
    private val radius = CornerRadius(minOf(width, height) / 2f)
    private val path = Path().apply { addRoundRect(RoundRect(0f, 0f, width, height, radius)) }
    private val lip = Path().apply {
        val raised = Path().apply { addRoundRect(RoundRect(0f, -2f * unit, width, height - 2f * unit, radius)) }
        op(path, raised, PathOperation.Difference)
    }
    private val fill = Brush.verticalGradient(
        0f to lerp(colors.wellTop, Color.Black, 0.45f), 0.22f to colors.wellTop, 0.55f to colors.wellMid, 1f to colors.wellBottom, startY = 0f, endY = height
    )
    private val ring = Brush.verticalGradient(
        0f to colors.edge, 1f to lerp(colors.faceTop, colors.highlight, 0.15f), startY = -collar, endY = height + collar
    )
    private val lipBrush = Brush.verticalGradient(
        0.55f to colors.wellLip.copy(alpha = 0f), 0.9f to colors.wellLip, startY = 0f, endY = height
    )

    fun draw(scope: DrawScope) = with(scope) {
        // Cincin = garis saja (bukan isi penuh yang lalu ditimpa); bayangan dalam sudah di dalam gradien isi.
        drawRoundRect(
            ring,
            Offset(-collar / 2f, -collar / 2f),
            Size(width + collar, height + collar),
            CornerRadius(radius.x + collar / 2f),
            style = Stroke(collar)
        )
        drawPath(path, fill)
        drawPath(lip, lipBrush)
    }
}

/** Sumur meluncur di bilah bawah; geometri sama dengan klip aksen `CustomNavBarTabItem`. [position] dibaca di fase gambar. */
internal fun Modifier.navSlidingWell(
    colors: NavDeckColors,
    count: Int,
    widthFraction: Float,
    heightFraction: Float,
    position: () -> Float
): Modifier = drawWithCache {
    val slot = size.width / count.coerceAtLeast(1)
    val well = NavWell(slot * widthFraction, size.height * heightFraction, this, colors)
    onDrawBehind {
        val left = (position() * slot - well.width / 2f).coerceIn(0f, (size.width - well.width).coerceAtLeast(0f))
        translate(left, (size.height - well.height) / 2f) { well.draw(this) }
    }
}

/** Sumur rel yang meluncur di antara [slots] (koordinat isi rel); [position] = indeks pecahan, dibaca di fase gambar. */
internal fun Modifier.navRailWell(colors: NavDeckColors, slots: List<Rect>, position: () -> Float): Modifier = drawWithCache {
    val first = slots.firstOrNull()
    val well = if (first == null || first.isEmpty) null else NavWell(first.width, first.height, this, colors)
    onDrawBehind {
        if (well != null) {
            val at = position().coerceIn(0f, (slots.size - 1).toFloat())
            val from = slots[at.toInt()]
            val to = slots[(at.toInt() + 1).coerceAtMost(slots.size - 1)]
            val t = at - at.toInt()
            translate(from.left + (to.left - from.left) * t, from.top + (to.top - from.top) * t) { well.draw(this) }
        }
    }
}
