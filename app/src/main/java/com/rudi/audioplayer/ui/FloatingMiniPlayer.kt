package com.rudi.audioplayer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.animation.core.animate
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// Jangkar: bawah, tengah, atas.
private val ANCHORS = floatArrayOf(0f, 0.5f, 1f)
private const val FLING_SECONDS = 0.15f

private fun nearestAnchor(position: Float): Float = ANCHORS.minBy { abs(it - position) }

/** Batch 838 — mini player melayang di atas isi layar; geser vertikal untuk memindahkannya. */
@Composable
internal fun FloatingMiniPlayer(visible: Boolean, content: @Composable () -> Unit) {
    // 0 = menempel bawah, 1 = menempel atas. Pecahan agar tetap benar saat tinggi layar berubah.
    var lift by rememberSaveable { mutableFloatStateOf(0f) }
    var barHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val range = (constraints.maxHeight - barHeight).coerceAtLeast(1)
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        var settleJob by remember { mutableStateOf<Job?>(null) }
        val gripColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        val dragState = rememberDraggableState { delta -> lift = (lift - delta / range).coerceIn(0f, 1f) }
        Box(
            modifier = Modifier
                .offset { IntOffset(0, -(lift * range).roundToInt()) }
                .onSizeChanged { barHeight = it.height }
                // Batch 840 — gerak mendatar yang tak dipakai bar tidak boleh bocor ke swipe tab induk (bilah navigasi ikut bergerak).
                // Dipasang SEBELUM draggable: pada pass Main berjalan sesudahnya, jadi geser vertikal tetap diklaim lebih dulu.
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (abs(change.position.x - down.position.x) >= slop) change.consume()
                        }
                    }
                }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = { velocity ->
                        val target = nearestAnchor(lift - velocity * FLING_SECONDS / range)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        settleJob = scope.launch { animate(lift, target) { value, _ -> lift = value } }
                    }
                )
                .drawWithContent {
                    drawContent()
                    // Pegangan kecil di tepi atas: tanda bahwa bar bisa digeser.
                    if (size.height > 0f) {
                        val grip = Size(32.dp.toPx(), 4.dp.toPx())
                        drawRoundRect(
                            color = gripColor,
                            topLeft = Offset((size.width - grip.width) / 2f, 2.dp.toPx()),
                            size = grip,
                            cornerRadius = CornerRadius(grip.height / 2f)
                        )
                    }
                }
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) { content() }
        }
    }
}
