package com.rudi.audioplayer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/** Batch 838 — mini player melayang di atas isi layar; geser vertikal untuk memindahkannya. */
@Composable
internal fun FloatingMiniPlayer(visible: Boolean, content: @Composable () -> Unit) {
    // 0 = menempel bawah, 1 = menempel atas. Pecahan agar tetap benar saat tinggi layar berubah.
    var lift by rememberSaveable { mutableFloatStateOf(0f) }
    var barHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val range = (constraints.maxHeight - barHeight).coerceAtLeast(1)
        val dragState = rememberDraggableState { delta -> lift = (lift - delta / range).coerceIn(0f, 1f) }
        Box(
            modifier = Modifier
                .offset { IntOffset(0, -(lift * range).roundToInt()) }
                .onSizeChanged { barHeight = it.height }
                .draggable(state = dragState, orientation = Orientation.Vertical)
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) { content() }
        }
    }
}
