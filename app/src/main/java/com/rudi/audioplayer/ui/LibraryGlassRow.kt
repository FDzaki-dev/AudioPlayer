package com.rudi.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.neuInstantPress

/** Baris daftar Library tembus sebagian. Angka opasitas dan warna teks dikunci di sini. */
internal object LibraryGlass {
    /** Ubin dua pertiga pekat (67%): warna permukaan, agar baris jadi pegangan fokus tanpa menutup latar sepenuhnya. */
    const val TILE_ALPHA = 0.67f
    const val PRESSED_TINT = 0.16f
    const val EDGE_ALPHA = 0.40f

    /** Teks sekunder didekatkan ke warna teks utama karena tak ada lagi permukaan padat di belakangnya. */
    const val SECONDARY_BOOST = 0.88f

    fun secondaryText(muted: Color, main: Color): Color = lerp(muted, main, SECONDARY_BOOST)
}

@Composable
internal fun libraryGlassSecondary(): Color =
    LibraryGlass.secondaryText(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.onSurface)

@Composable
internal fun libraryGlassVeil(): Color = MaterialTheme.colorScheme.surface.copy(alpha = LibraryGlass.TILE_ALPHA)

/**
 * Pengganti ubin padat untuk baris Library: selubung tipis + garis tepi rambut. Saat disentuh atau [held] (terpilih)
 * baris diberi rona aksen dan garis tepi aksen, menggantikan efek cekung ubin lama.
 */
@Composable
internal fun Modifier.libraryGlassTile(
    shape: Shape,
    held: Boolean = false,
    onClickLabel: String? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val touching = remember { mutableStateOf(false) }
    val active = touching.value || held
    val form = shape
    val accent = MaterialTheme.colorScheme.primary
    val edge = if (active) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = LibraryGlass.EDGE_ALPHA)
    return this
        .clip(form)
        .background(libraryGlassVeil())
        .background(if (active) accent.copy(alpha = LibraryGlass.PRESSED_TINT) else Color.Transparent)
        .border(1.dp, edge, form)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = onClick
        )
        .neuInstantPress(touching)
}
