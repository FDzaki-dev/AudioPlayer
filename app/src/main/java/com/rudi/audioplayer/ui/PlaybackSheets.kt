package com.rudi.audioplayer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.Radius
import com.rudi.audioplayer.ui.theme.frostedGlass
import kotlinx.coroutines.launch

// Batch 744 — kerangka + komponen bersama sheet pemutaran di Now Playing ("Pengaturan Putar", "Sleep Timer"). Dulu dua
// AlertDialog bergulir (6 radio kecepatan bertumpuk + saklar + 2 radio + 4 saklar eksperimen; 5 TextButton menit).
// Kini bottom sheet standar: angka besar + chip grid + kontrol segmen, tanpa tombol "Tutup" (tutup = tarik/ketuk handle,
// ketuk scrim, atau Kembali). Pola sheet = SongInfoSheet (Batch 731-732): `sheetGesturesEnabled = false` + SheetDragHandle,
// bayangan luar dimatikan (di dalam ModalBottomSheet tak terlihat, Batch 553).

/**
 * Sheet pemutaran: judul tetap di atas, isi bergulir bila layar pendek/font besar. [content] menerima `close` = tutup
 * dengan animasi (aman dipanggil beruntun, `onDismiss` hanya sekali).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackSheetFrame(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val closeSheet: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = Color.Transparent,
        dragHandle = { SheetDragHandle(onDismiss = closeSheet) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().frostedGlass(outerShadow = false)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    content(this, closeSheet)
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

/** Satu pilihan (radio) berbentuk chip: terpilih = isi warna primer; target sentuh >= 48dp. */
@Composable
internal fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.08f),
        animationSpec = tween(durationMillis = 180),
        label = "choiceChipFill"
    )
    val content by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.80f),
        animationSpec = tween(durationMillis = 180),
        label = "choiceChipContent"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(fill)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

/** Grid chip: [columns] kolom lebar sama; baris terakhir yang tak penuh diisi sel kosong supaya lebarnya konsisten. */
@Composable
internal fun <T> ChoiceGrid(
    options: List<T>,
    columns: Int,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gridRows(options, columns).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { option ->
                    val selected = isSelected(option)
                    ChoiceChip(
                        label = label(option),
                        selected = selected,
                        onClick = {
                            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(gridFill(rowItems.size, columns)) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}
