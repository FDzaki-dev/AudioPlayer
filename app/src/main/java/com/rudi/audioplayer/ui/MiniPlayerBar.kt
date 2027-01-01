package com.rudi.audioplayer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudi.audioplayer.R
import com.rudi.audioplayer.playback.PlaybackProgress
import com.rudi.audioplayer.playback.PlaybackUiState
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.widget.BarMetrics
import com.rudi.audioplayer.widget.BarSkin
import kotlin.math.abs
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val DISMISS_WIDTH_FRACTION = 0.45f
private const val DISMISS_AXIS_RATIO = 2f

/** Mini player memakai bar 10 tema yang sama dengan widget satu baris ([BarSkin] + [BarMetrics]). */
@Composable
fun MiniPlayerBar(
    uiState: PlaybackUiState,
    // Dikoleksi di sini saja supaya tick posisi tidak merekomposisi pemanggil.
    playbackProgress: StateFlow<PlaybackProgress>,
    themeIdentity: ThemeIdentity?,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    // Geser mendatar melewati ambang = hentikan playback dan hilangkan bar.
    onDismiss: () -> Unit
) {
    val song = uiState.currentSong ?: return
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val compactHeight = LocalWindowInfo.current.containerDpSize.height < 480.dp
    val bar = BarSkin.of(themeIdentity)
    val progress = playbackProgress.collectAsStateWithLifecycle()

    val dismissOffsetPx = remember { mutableFloatStateOf(0f) }
    val dismissOffset = remember { Animatable(0f) }
    val totalDismissDragPx = remember { mutableFloatStateOf(0f) }
    val dismissScope = rememberCoroutineScope()
    val dismissThresholdPx = remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val height = if (compactHeight) 64.dp else 80.dp

    BoxWithConstraints(
        modifier = Modifier
            .graphicsLayer {
                val offset = dismissOffsetPx.floatValue
                translationX = offset
                val dragProgress = (abs(offset) / dismissThresholdPx.floatValue).coerceIn(0f, 1f)
                alpha = 1f - dragProgress * 0.55f
                val scale = 1f - dragProgress * 0.06f
                scaleX = scale
                scaleY = scale
            }
            // Di landscape bar tidak ditarik selebar layar.
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = SettingsEdge, vertical = if (compactHeight) 4.dp else 8.dp)
            .height(height)
            .pointerInput(Unit) {
                // Batch 477 — FIX BUG (laporan user: "mini player nya gak ada drag/button cancel
                // sama sekali"): root cause SAMA PERSIS dgn Batch 350 (NowPlayingScreen.kt, vinyl
                // vertikal-vs-horizontal) — 2 gesture recognizer terpisah (drag-dismiss di sini vs
                // tap-expand milik .clickable() di bawah) bersaing di 1 titik sentuh yang sama, 0
                // wasit tunggal. `detectHorizontalDragGestures` (lama) & `.clickable()` SAMA-SAMA
                // jalan di pass Main (default) — Main pass urut child→parent, `.clickable()`
                // (posisi lebih "dalam"/belakangan di modifier chain) SELALU lihat tiap change
                // LEBIH DULU sebelum drag detector (lebih "luar") sempat consume() di gilirannya
                // sendiri — akibatnya `.clickable()` TIDAK PERNAH melihat change yang sudah
                // di-consume, tap-nya menang mutlak, swipe kelihatan 0 efek sama sekali.
                // Fix: pola IDENTIK Batch 350 — wasit dipindah ke `PointerEventPass.Initial` (jalan
                // LEBIH DULU, top-down, SEBELUM pass Main manapun termasuk punya `.clickable()`).
                // Selama akumulasi gerak < touchSlop: 0 consume sama sekali (tap plain lolos utuh
                // ke `.clickable()` di bawah — onExpand+ripple normal, 0 regresi item (c) resume
                // point Batch 476). Begitu > touchSlop: barulah tiap change di-consume() DI SINI —
                // `.clickable()` otomatis cancel sendiri begitu lihat change yang sudah consumed
                // (mekanisme baku Compose, SAMA seperti vinyl auto-cancel Batch 350), ripple ikut
                // batal otomatis tanpa kode tambahan. Formula/threshold 120px/spring MediumBouncy-
                // Low/haptic Batch 476 0 disentuh sama sekali, murni pindah wasit gesture-nya —
                // `detectHorizontalDragGestures` diganti loop manual krn API bawaan itu 0 overload
                // yang terima `pass=`.
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    totalDismissDragPx.floatValue = 0f
                    var totalY = 0f
                    var dragging = false
                    val threshold = size.width * DISMISS_WIDTH_FRACTION
                    dismissThresholdPx.floatValue = threshold
                    var thresholdHapticFired = false
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val dragAmount = change.position.x - change.previousPosition.x
                        if (!dragging) {
                            totalDismissDragPx.floatValue += dragAmount
                            totalY += change.position.y - change.previousPosition.y
                            val absX = abs(totalDismissDragPx.floatValue)
                            // Kunci sumbu: hanya gerak yang jelas mendatar yang boleh menutup; vertikal = pindah posisi.
                            if (absX > slop && absX > abs(totalY) * DISMISS_AXIS_RATIO) {
                                dragging = true
                                dismissScope.launch { dismissOffset.stop() }
                            } else if (abs(totalY) > slop) {
                                break
                            }
                        } else {
                            change.consume()
                            totalDismissDragPx.floatValue += dragAmount
                            dismissOffsetPx.floatValue = totalDismissDragPx.floatValue
                            // Batch 480 — tick HALUS real-time SEKALI persis saat melewati
                            // threshold 120px yang SAMA dgn pengecekan di !change.pressed di
                            // bawah (0 angka baru): sinyal "lepas sekarang = dismiss" SELAGI
                            // masih menggeser, terpisah dari haptic LongPress yg sudah ada di
                            // bawah (itu konfirmasi dismiss BENERAN terjadi saat jari diangkat).
                            if (!thresholdHapticFired &&
                                abs(dismissOffsetPx.floatValue) > threshold
                            ) {
                                thresholdHapticFired = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        if (!change.pressed) {
                            if (dragging) {
                                if (abs(totalDismissDragPx.floatValue) > threshold) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDismiss()
                                } else {
                                    dismissScope.launch {
                                        dismissOffset.snapTo(dismissOffsetPx.floatValue)
                                        // Batch 581 — snap-back kembali ke spring default (tanpa pantulan).
                                        dismissOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) {
                                            dismissOffsetPx.floatValue = value
                                        }
                                    }
                                }
                            }
                            break
                        }
                    }
                }
            }
            .clickable(
                // Batch 744 — pembaca layar mengumumkan AKSI-nya ("Buka pemutar"), bukan hanya "ketuk dua kali".
                onClickLabel = "Buka pemutar",
                role = Role.Button,
                onClick = onExpand
            )
            // Batch 744 — WCAG 2.5.1 (gestur berbasis lintasan butuh alternatif satu-sentuhan): swipe-dismiss di atas
            // tidak bisa dilakukan pengguna TalkBack/Switch Access, jadi aksi yang sama dibuka di menu aksi aksesibilitas.
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Tutup pemutar mini") {
                        onDismiss()
                        true
                    }
                )
            }
    ) {
        val widthDp = maxWidth.value.toInt()
        val metrics = remember(widthDp, height) { BarMetrics(widthDp, height.value.toInt()) }
        val frame = remember(bar, metrics, density) { bar.frame(metrics, density).asImageBitmap() }
        Image(frame, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = metrics.pad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val artShape = when (bar) {
                BarSkin.AURORA, BarSkin.KLEIN -> CutCornerShape(topStartPercent = 20, bottomEndPercent = 20)
                BarSkin.SYNTHWAVE -> RoundedCornerShape(percent = 6)
                else -> RoundedCornerShape(percent = 22)
            }
            Box(Modifier.size(metrics.slot.dp), contentAlignment = Alignment.Center) {
                AlbumArt(artworkUri = song.uri, modifier = Modifier.size(metrics.art.dp).clip(artShape))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = BarMetrics.GAP.dp)
                    .height(metrics.slot.dp)
                    .padding(start = metrics.textStart.dp, end = metrics.textEnd.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth()) {
                    Text(
                        song.title,
                        maxLines = 1,
                        color = Color(bar.title),
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        // Satu putaran saat diputar; dijeda = diam (anggaran GPU).
                        modifier = Modifier.basicMarquee(iterations = if (uiState.isPlaying) 1 else 0)
                    )
                    Text(
                        song.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color(bar.artist),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
                // Garis progres dekoratif; posisi dibaca di fase gambar.
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(2.dp)
                        .drawBehind {
                            val now = progress.value
                            val fraction = if (now.duration > 0) (now.position.toFloat() / now.duration).coerceIn(0f, 1f) else 0f
                            drawRect(Color(bar.artist).copy(alpha = 0.25f))
                            drawRect(Color(bar.title), size = Size(size.width * fraction, size.height))
                        }
                )
            }
            Row(
                modifier = Modifier.width(metrics.pill.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val prevFace = remember(bar, metrics, context) {
                    bar.keyFace(context, metrics.sideKey, false, R.drawable.ic_widget_previous).asImageBitmap()
                }
                val nextFace = remember(bar, metrics, context) {
                    bar.keyFace(context, metrics.sideKey, false, R.drawable.ic_widget_next).asImageBitmap()
                }
                val playGlyph = if (uiState.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                val playFace = remember(bar, metrics, context, playGlyph) {
                    bar.keyFace(context, metrics.playKey, true, playGlyph).asImageBitmap()
                }
                val playInteraction = remember { MutableInteractionSource() }
                Image(prevFace, contentDescription = "Sebelumnya", modifier = keyModifier(metrics.sideKey.dp, onPrevious))
                Image(
                    playFace,
                    contentDescription = null,
                    modifier = Modifier
                        .size(metrics.playKey.dp)
                        .bouncyPress(playInteraction, pressedScale = 0.82f)
                        .clickable(interactionSource = playInteraction, indication = null, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayPause()
                        }
                        .semantics { contentDescription = if (uiState.isPlaying) "Jeda" else "Putar" }
                )
                Image(nextFace, contentDescription = "Berikutnya", modifier = keyModifier(metrics.sideKey.dp, onNext))
            }
        }
    }
}

private fun keyModifier(size: Dp, onClick: () -> Unit) = Modifier.size(size).clickable(role = Role.Button, onClick = onClick)
