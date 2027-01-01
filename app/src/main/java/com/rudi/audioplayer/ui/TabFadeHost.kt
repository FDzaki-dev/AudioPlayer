package com.rudi.audioplayer.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val CROSS_FADE_MS = 240
private const val GLIDE_WAIT_MS = 600L
private const val FOLLOW_RATIO = 0.3f
private const val EDGE_RATIO = 0.08f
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

private fun settleSpring() = spring<Float>(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)

private fun dragResistance(drag: Float, index: Int, count: Int, rtl: Boolean): Float {
    val forward = (drag < 0f) != rtl
    val atEdge = if (forward) index == count - 1 else index == 0
    return if (atEdge) EDGE_RATIO else FOLLOW_RATIO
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
 * Cross-fade antar tab: halaman lama dan baru tersusun bersamaan HANYA selama transisi, sesudahnya satu halaman.
 * Saat diusap halaman mengikuti jari. State tiap tab (posisi gulir, dsb.) disimpan.
 */
@Composable
internal fun TabFadeHost(
    state: TabSwitchState,
    modifier: Modifier = Modifier,
    awaitGlide: suspend () -> Unit = {},
    content: @Composable (Int) -> Unit
) {
    val holder = rememberSaveableStateHolder()
    val progress = remember { Animatable(1f) }
    var outgoing by remember { mutableIntStateOf(-1) }
    var inStart by remember { mutableFloatStateOf(0f) }
    var outStart by remember { mutableFloatStateOf(1f) }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val threshold = with(density) { SWIPE_COMMIT.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(state.target) {
        launch { offset.animateTo(0f, settleSpring()) }
        if (state.shown != state.target) {
            // Umpan balik ketukan (sumur mulai meluncur) digambar dulu, baru halaman tujuan disusun.
            withFrameMillis { }
            // Dibatasi waktu: bila sumur tak bergerak/tertahan, halaman tetap berganti.
            withTimeoutOrNull(GLIDE_WAIT_MS) { awaitGlide() }
            // Pindah lagi di tengah transisi: lanjutkan dari alpha yang sedang tampak, bukan dari 0/1.
            val p = progress.value
            val shownAlpha = inStart + (1f - inStart) * p
            val returningAlpha = if (state.target == outgoing) outStart * (1f - p) else 0f
            progress.snapTo(0f)
            outStart = shownAlpha
            inStart = returningAlpha
            outgoing = state.shown
            state.commit()
            // Dua frame: yang pertama kembali SEBELUM halaman baru tersusun; baru pada yang kedua frame beratnya lewat.
            // Tanpa ini durasi fade termakan waktu susun dan animasinya meloncat. Halaman lama tetap tampil selama menunggu.
            withFrameMillis { }
            withFrameMillis { }
        }
        progress.animateTo(1f, tween(CROSS_FADE_MS, easing = FastOutSlowInEasing))
        outgoing = -1
    }
    GuardedTabSwipe { restoreSlop ->
        Box(
            modifier
                .pointerInput(state, threshold, rtl) {
                    var drag = 0f
                    fun settle() {
                        scope.launch { offset.animateTo(0f, settleSpring()) }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragCancel = { settle() },
                        onDragEnd = {
                            val before = state.target
                            state.select(before + swipeStep(drag, threshold, rtl))
                            if (state.target == before) settle()
                        }
                    ) { change, amount ->
                        change.consume()
                        drag += amount
                        // Halaman mengikuti jari; di tab paling ujung tahanannya lebih berat.
                        val x = drag * dragResistance(drag, state.target, state.count, rtl)
                        scope.launch { offset.snapTo(x) }
                    }
                }
                .graphicsLayer { translationX = offset.value }
        ) {
            restoreSlop {
                val current = state.shown
                listOf(outgoing, current).filter { it >= 0 }.distinct().forEach { page ->
                    // `key` menjaga komposisi halaman saat ia berpindah peran dari "kini" ke "keluar".
                    key(page) {
                        val leaving = page != current
                        Box(
                            Modifier
                                .graphicsLayer {
                                    val p = progress.value
                                    // Lantai 0.01: halaman baru sudah ikut digambar selagi menunggu, bukan di frame pertama fade.
                                    alpha = if (leaving) outStart * (1f - p) else (inStart + (1f - inStart) * p).coerceAtLeast(0.01f)
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                }
                                .then(if (leaving) Modifier.clearAndSetSemantics { } else Modifier)
                        ) {
                            holder.SaveableStateProvider(page) { content(page) }
                        }
                    }
                }
            }
        }
    }
}
