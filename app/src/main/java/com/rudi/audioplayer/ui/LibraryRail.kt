package com.rudi.audioplayer.ui

import androidx.compose.ui.graphics.Color
import com.rudi.audioplayer.ui.theme.themedShape
import com.rudi.audioplayer.ui.theme.isSynthwaveTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.BorderStroke
import com.rudi.audioplayer.ui.theme.themedButtonShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.data.Song

/**
 * Batch 807 — akses lagu tanpa menggulir panjang di tab Lagu: (1) rel huruf A-Z di tepi kanan (ketuk/geser = lompat ke bagian huruf),
 * (2) strip "Terakhir diputar" di atas daftar. Logika di bawah murni (diuji JVM); komposabel di bawahnya digambar datar
 * (tanpa blur/bayangan ganda; anggaran GPU).
 */
internal data class RailStop(val label: String, val songIndex: Int)

internal object LibraryRailMetrics {
    /** Rel hanya muncul bila daftar cukup panjang dan punya >= [MIN_STOPS] huruf berbeda. */
    const val MIN_SONGS = 30
    const val MIN_STOPS = 3
    const val GUTTER_DP = 22
    const val LETTER_DP = 16
    const val LETTER_SP = 10
    const val RECENT_LIMIT = 12
    /** Jumlah baris terakhir yang digulir beranimasi menuju lagu diputar; sisanya dilompati. */
    const val GLIDE_ROWS = 8
    const val CHIP_WIDTH_DP = 148
}

/** Titik lompat rel: elemen pertama tiap huruf (label non-null dari [sectionStartLabels]); huruf kembar hanya sekali. */
internal fun railStops(sectionLabels: List<String?>): List<RailStop> =
    sectionLabels.mapIndexedNotNull { index, label -> label?.let { RailStop(it, index) } }.distinctBy { it.label }

internal fun showsRail(songCount: Int, stops: List<RailStop>): Boolean =
    songCount >= LibraryRailMetrics.MIN_SONGS && stops.size >= LibraryRailMetrics.MIN_STOPS

/** Titik lompat di posisi vertikal [fraction] (0 = atas rel, 1 = bawah); di luar rentang/NaN dijepit ke ujung terdekat. */
internal fun railStopAt(fraction: Float, stops: List<RailStop>): RailStop? {
    if (stops.isEmpty()) return null
    val safe = if (fraction.isNaN()) 0f else fraction
    val index = (safe * stops.size).toInt().coerceIn(0, stops.lastIndex)
    return stops[index]
}

/** Indeks item LazyColumn tujuan: lagu pertama = item 0 (kepala Putar Semua/strip ikut terlihat), selain itu lewati [headerItems]. */
internal fun railTargetItem(stop: RailStop, headerItems: Int): Int =
    if (stop.songIndex == 0) 0 else headerItems + stop.songIndex

/** Baris dianggap terlihat bila sebagian tingginya ada di dalam area daftar (0..[viewportEnd], di luar padding bawah). */
internal fun isRowOnScreen(offset: Int, size: Int, viewportEnd: Int): Boolean = offset + size > 0 && offset < viewportEnd

/** Item awal luncuran: dekat [target] di sisi asal gulir; null = sudah cukup dekat, tak perlu lompat. */
internal fun glideStartItem(firstVisible: Int, target: Int, glide: Int): Int? = when {
    target - firstVisible > glide -> target - glide
    firstVisible - target > glide -> target + glide
    else -> null
}

/** Lagu strip "Terakhir diputar": urutan [recentIds] (terbaru dulu), hanya yang ada di [visible], maksimal [limit]. */
internal fun recentStripSongs(recentIds: List<Long>, visible: List<Song>, limit: Int): List<Song> {
    if (recentIds.isEmpty() || visible.isEmpty() || limit <= 0) return emptyList()
    val byId = visible.associateBy { it.id }
    return recentIds.mapNotNull { byId[it] }.take(limit)
}

/** Rel huruf: tinggi = jumlah huruf x [LibraryRailMetrics.LETTER_DP]; `onJump(stop, dragging)` hanya saat huruf berganti. */
@Composable
internal fun LibraryAlphaRail(
    stops: List<RailStop>,
    onJump: (RailStop, Boolean) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var lastLabel by remember(stops) { mutableStateOf<String?>(null) }
    fun jumpAt(y: Float, height: Int, dragging: Boolean) {
        if (height <= 0) return
        val stop = railStopAt(y / height, stops) ?: return
        if (stop.label == lastLabel) return
        lastLabel = stop.label
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onJump(stop, dragging)
    }
    Column(
        modifier = modifier
            .width(LibraryRailMetrics.GUTTER_DP.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), themedShape(RoundedCornerShape(11.dp)))
            .blockParentHorizontalSwipe()
            .pointerInput(stops) {
                detectTapGestures(onTap = { offset ->
                    lastLabel = null
                    jumpAt(offset.y, size.height, false)
                })
            }
            .pointerInput(stops) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        lastLabel = null
                        jumpAt(offset.y, size.height, true)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        jumpAt(change.position.y, size.height, true)
                    },
                    onDragEnd = {
                        lastLabel = null
                        onDragEnd()
                    },
                    onDragCancel = {
                        lastLabel = null
                        onDragEnd()
                    }
                )
            }
            // Pembaca layar sudah punya navigasi judul per-huruf (LibrarySectionHeader); rel hanya untuk sentuhan.
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        stops.forEach { stop ->
            Box(modifier = Modifier.height(LibraryRailMetrics.LETTER_DP.dp), contentAlignment = Alignment.Center) {
                Text(
                    stop.label,
                    fontSize = LibraryRailMetrics.LETTER_SP.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}

/** Batch 849 — lompat ke baris lagu yang sedang diputar; pemanggil menampilkannya hanya saat baris itu di luar layar. */
@Composable
internal fun LibraryPlayingJumpButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val synth = isSynthwaveTheme()
    Button(
        shape = themedButtonShape(),
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = if (synth) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            ButtonDefaults.buttonColors()
        },
        border = if (synth) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Ke lagu diputar")
    }
}

/** Gelembung huruf besar selama rel digeser (datar, tanpa bayangan). */
@Composable
internal fun LibraryRailBubble(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(themedShape(RoundedCornerShape(16.dp)))
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
    }
}

/** Strip "Terakhir diputar" (teks saja, kartu datar): ketuk = putar lagu itu dengan antrean = isi strip. */
@Composable
internal fun LibraryRecentStrip(
    songs: List<Song>,
    currentSongId: Long?,
    enabled: Boolean,
    onSongClick: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)) {
        Text(
            "Terakhir diputar",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = libraryGlassSecondary(),
            modifier = Modifier
                .padding(start = LibraryLayout.EDGE_DP.dp, bottom = 6.dp)
                .semantics { heading() }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = LibraryLayout.EDGE_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                val playing = song.id == currentSongId
                Column(
                    modifier = Modifier
                        .width(LibraryRailMetrics.CHIP_WIDTH_DP.dp)
                        .clip(themedShape(RoundedCornerShape(12.dp)))
                        .background(libraryGlassVeil())
                        .background(if (playing) MaterialTheme.colorScheme.primary.copy(alpha = LibraryGlass.PRESSED_TINT) else Color.Transparent)
                        .clickable(enabled = enabled, onClickLabel = "Putar", role = Role.Button) { onSongClick(index) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = libraryGlassSecondary(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
