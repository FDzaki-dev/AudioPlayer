package com.rudi.audioplayer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private const val FADE_OUT_MS = 90
private const val FADE_IN_MS = 160
private val SWIPE_COMMIT = 56.dp

/** Tab tujuan ([target]) terpisah dari tab yang sedang tersusun ([shown]): keduanya baru sama setelah fade keluar selesai. */
@Stable
internal class TabSwitchState(initial: Int, val count: Int) {
    private val start = initial.coerceIn(0, count - 1)
    var target by mutableIntStateOf(start)
        private set
    var shown by mutableIntStateOf(start)
        private set

    fun select(index: Int) {
        if (index in 0 until count) target = index
    }

    fun commit() {
        shown = target
    }
}

/** Arah usapan: -1 tab sebelumnya, +1 berikutnya, 0 bila belum melewati [threshold]. */
internal fun swipeStep(drag: Float, threshold: Float, rtl: Boolean): Int {
    if (abs(drag) < threshold) return 0
    val forward = (drag < 0f) != rtl
    return if (forward) 1 else -1
}

@Composable
internal fun rememberTabSwitchState(initial: Int, count: Int): TabSwitchState {
    // Tab aktif bertahan lewat rotasi dan kunci layar.
    val saved = rememberSaveable { mutableIntStateOf(initial) }
    val state = remember { TabSwitchState(saved.intValue, count) }
    LaunchedEffect(state.target) { saved.intValue = state.target }
    return state
}

/**
 * Hanya SATU tab yang tersusun. Pindah tab: tab lama memudar habis -> ganti isi saat tak terlihat -> tab baru memudar masuk,
 * jadi dua halaman tidak pernah bertumpuk dan tidak bergeser. State tiap tab (posisi gulir, dsb.) disimpan.
 */
@Composable
internal fun TabFadeHost(
    state: TabSwitchState,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    val holder = rememberSaveableStateHolder()
    val alpha = remember { Animatable(1f) }
    val threshold = with(LocalDensity.current) { SWIPE_COMMIT.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(state.target) {
        if (state.shown != state.target) {
            alpha.animateTo(0f, tween(FADE_OUT_MS))
            state.commit()
            // Satu frame untuk menyusun tab baru selagi masih tak terlihat.
            withFrameMillis { }
        }
        alpha.animateTo(1f, tween(FADE_IN_MS))
    }
    GuardedTabSwipe { restoreSlop ->
        Box(
            modifier
                .pointerInput(state, threshold, rtl) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = { state.select(state.target + swipeStep(drag, threshold, rtl)) }
                    ) { change, amount ->
                        change.consume()
                        drag += amount
                    }
                }
                .graphicsLayer {
                    this.alpha = alpha.value
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
        ) {
            restoreSlop {
                val page = state.shown
                holder.SaveableStateProvider(page) { content(page) }
            }
        }
    }
}
