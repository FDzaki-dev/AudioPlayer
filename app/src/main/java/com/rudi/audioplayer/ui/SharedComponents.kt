package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedShape
import com.rudi.audioplayer.ui.theme.themedButtonShape
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.Radius

// Batch 507 (T1, docs/PENDING_CodeTidyPlan.md) — komponen bersama dipindah dari LibraryScreen.kt.
// MOVE-ONLY: badan fungsi identik dengan sebelumnya; satu-satunya perubahan `ShimmerList`
// private -> internal (masih dipanggil LibraryScreen.kt). Paket sama (`ui`) => 0 ubah import
// di pemakai.

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
        .fillMaxSize()
        .padding(32.dp)
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            // Batch 275 — kategori "Repeated Components" (POLISH_AUDIT.md): audit Button
            // lintas screen nemu `EmptyState` (dipakai BANYAK tempat) tidak ikut kena
            // `bouncyPress` tap-feedback yang sudah jadi standar app-wide (Motion, Batch 256)
            // — 1 fix di sini otomatis nyebar ke SEMUA pemanggil `EmptyState` dengan CTA.
            val actionInteraction = remember { MutableInteractionSource() }
            Button(
                shape = themedButtonShape(),
                onClick = onAction,
                interactionSource = actionInteraction,
                modifier = Modifier.bouncyPress(actionInteraction)
            ) { Text(actionLabel) }
        }
    }
}

/**
 * Batch 808 — audit recomposition: `ShimmerBrush()` (dihapus Batch 811) membaca `translateAnim` di fase KOMPOSISI -> pemakainya terkomposisi ulang tiap frame
 * selama kerangka muat tampil. Versi ini mengembalikan State (tak dibaca di komposisi); nilainya dibaca di fase GAMBAR oleh [shimmerBackground].
 */
@Composable
private fun rememberShimmerTranslate(): State<Float> = remember { mutableFloatStateOf(SHIMMER_GLINT_AT) }

/** Posisi kilap statis kerangka muat, pecahan lebar kotak. */
private const val SHIMMER_GLINT_AT = 0.55f

/** Kerangka muat statis: isi rata + satu pita kilap bertepi keras. Tanpa animasi, jadi tidak membangunkan frame. */
private fun Modifier.shimmerBackground(translate: State<Float>, colors: List<Color>): Modifier = drawBehind {
    val x = size.width * translate.value
    drawRect(colors[0])
    drawRect(colors[1], topLeft = Offset(x, 0f), size = Size(size.width * 0.14f, size.height))
}

@Composable
private fun ShimmerRow() {
    val translate = rememberShimmerTranslate()
    val base = MaterialTheme.colorScheme.surfaceVariant
    val colors = remember(base) { listOf(base, base.copy(alpha = 0.5f), base) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(themedShape(RoundedCornerShape(Radius.xxl)))
                .shimmerBackground(translate, colors)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .clip(themedShape(RoundedCornerShape(Radius.xs)))
                    .shimmerBackground(translate, colors)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .clip(themedShape(RoundedCornerShape(Radius.xs)))
                    .shimmerBackground(translate, colors)
            )
        }
    }
}

@Composable
internal fun ShimmerList() {
    Column { repeat(8) { ShimmerRow() } }
}

/** Batch 811 — isian shimmer untuk kerangka di luar berkas ini: satu transisi, dipasang ke banyak kotak, dibaca di fase gambar. */
@Composable
internal fun rememberShimmerFill(): Modifier {
    val translate = rememberShimmerTranslate()
    val base = MaterialTheme.colorScheme.surfaceVariant
    val colors = remember(base) { listOf(base, base.copy(alpha = 0.5f), base) }
    return Modifier.shimmerBackground(translate, colors)
}
