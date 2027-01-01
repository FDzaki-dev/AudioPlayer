package com.rudi.audioplayer.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.staticCompositionLocalOf
import android.content.Context
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.animation.core.animate
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// Jangkar: bawah, tengah, atas.
private val ANCHORS = floatArrayOf(0f, 0.5f, 1f)
private const val FLING_SECONDS = 0.15f
private const val PREFS_NAME = "mini_player"
private const val KEY_LIFT = "lift"

private fun nearestAnchor(position: Float): Float = ANCHORS.minBy { abs(it - position) }

/** Batch 838 — mini player melayang di atas isi layar; geser vertikal untuk memindahkannya. */
@Composable
internal fun FloatingMiniPlayer(visible: Boolean, content: @Composable () -> Unit) {
    // 0 = menempel bawah, 1 = menempel atas. Pecahan agar tetap benar saat tinggi layar berubah.
    // Letak terakhir disimpan permanen agar pulih setelah aplikasi ditutup.
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var lift by rememberSaveable { mutableFloatStateOf(prefs.getFloat(KEY_LIFT, 0f).coerceIn(0f, 1f)) }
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
                .blockParentHorizontalSwipe()
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = { velocity ->
                        val target = nearestAnchor(lift - velocity * FLING_SECONDS / range)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        prefs.edit().putFloat(KEY_LIFT, target).apply()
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

/** true = judul layar dan mini player sudah ada di baris atas bersama (HP landscape). */
internal val LocalTitleDocked = staticCompositionLocalOf { false }

/** Baris judul landscape: judul tab di kiri, mini player di kanan; konten digeser ke bawahnya sehingga tak tertutup. */
@Composable
internal fun DockedTitleBar(title: () -> String, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(DockedTitleBarHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title(),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 20.dp).semantics { heading() }
        )
        Box(modifier = Modifier.width(420.dp)) { content() }
    }
}

internal val DockedTitleBarHeight = 72.dp
