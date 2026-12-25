package com.rudi.audioplayer.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Batch 841 — menahan gerak mendatar agar tidak bocor ke swipe tab induk. Untuk kontrol bergeser VERTIKAL (mini player,
 * rel A-Z, pegangan urut ulang). Pasang SEBELUM detektor geser milik kontrol: pada pass Main ia berjalan sesudahnya.
 */
internal fun Modifier.blockParentHorizontalSwipe(): Modifier = pointerInput(Unit) {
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
