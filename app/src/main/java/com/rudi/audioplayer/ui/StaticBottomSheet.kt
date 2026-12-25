package com.rudi.audioplayer.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch

/**
 * Panel bawah yang DIAM: tak bisa ditarik/diregangkan (`sheetGesturesEnabled = false`) dan daftar di dalamnya tanpa efek regang.
 * Handle tetap berfungsi (ketuk atau tarik ke bawah = tutup dengan animasi).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StaticBottomSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val close: () -> Unit = {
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
        dragHandle = { SheetDragHandle(onDismiss = close) }
    ) {
        CompositionLocalProvider(LocalOverscrollFactory provides null) { content() }
    }
}
