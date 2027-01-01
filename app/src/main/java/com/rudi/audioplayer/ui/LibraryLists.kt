package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedArtShape
import com.rudi.audioplayer.ui.theme.themedControlShape
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.rudi.audioplayer.ui.theme.isCalmRetroTheme
import com.rudi.audioplayer.ui.theme.calmScanlines
import com.rudi.audioplayer.ui.theme.neuCastOnly
import com.rudi.audioplayer.ui.theme.neuArtFillet
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.AlbumSort
import com.rudi.audioplayer.data.LibrarySort
import com.rudi.audioplayer.data.Song
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.launch

// Batch 517 — Wave 2 T8a (MOVE-ONLY): AlbumGridView/SongListView/GroupedListView/SongRow dipindah dari
// LibraryScreen.kt. Badan fungsi identik karakter-per-karakter; satu-satunya beda = `private` -> `internal`
// pada 4 deklarasi fungsi (dipanggil dari LibraryScreen.kt / SearchResultsView). Lihat CHANGELOG Batch 517.

/** Keterangan ubin sejajar awal sisi lurus sampul, bukan ujung sudut lengkungnya. */
private val TILE_CONTOUR_INSET = 6.dp

/**
 * Batch 777 — baris aksi di atas daftar Lagu: "Putar Semua" (primer) + "Acak" (tonal), tinggi 48dp = target sentuh penuh. Antrean
 * Acak = salinan teracak (`playlistPlayQueue`, sama dengan playlist); urutan daftar asli tak berubah.
 */
@Composable
private fun LibraryPlayRow(enabled: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LibraryLayout.EDGE_DP.dp, vertical = LibraryLayout.PLAY_ROW_V_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(LibraryLayout.PLAY_GAP_DP.dp)
    ) {
        Button(
            shape = themedControlShape(),
            onClick = onPlay,
            enabled = enabled,
            modifier = Modifier.weight(1f).height(LibraryLayout.PLAY_BUTTON_DP.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(LibraryLayout.PLAY_ICON_DP.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Putar Semua", maxLines = 1)
        }
        FilledTonalButton(
            shape = themedControlShape(),
            onClick = onShuffle,
            enabled = enabled,
            modifier = Modifier.weight(1f).height(LibraryLayout.PLAY_BUTTON_DP.dp)
        ) {
            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(LibraryLayout.PLAY_ICON_DP.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Acak", maxLines = 1)
        }
    }
}

/** Batch 777 — huruf pemisah bagian (A, B, ... #) di atas baris pertama tiap bagian; teks sejajar tepi kepala (20dp). */
@Composable
private fun LibrarySectionHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = Modifier
            .padding(
                start = LibraryLayout.EDGE_DP.dp,
                top = LibraryLayout.SECTION_TOP_DP.dp,
                bottom = LibraryLayout.SECTION_BOTTOM_DP.dp
            )
            // Judul bagian bagi pembaca layar (lompat per-huruf lewat navigasi heading).
            .semantics { heading() }
    )
}

/**
 * Batch 790 — TEKSTUR per baris daftar (AKAR jank gulir, log v789: GPU-bound, gpu p90 13-21 ms, ui p90 2-5 ms, 0 `Skipped frames`).
 * Tiap baris menggambar ±12 operasi tiap frame (2 cincin cast + muka + 2 pahatan [+ gradien aksen Neumorphism] + sampul ber-clip + teks);
 * 8-10 baris terlihat = ±100 operasi/frame, sebagian jalur non-cembung yang mahal di GPU Mali. Dengan lapisan offscreen, baris dirender
 * SEKALI ke tekstur lalu tiap frame gulir hanya satu kuad bertekstur per baris; dirender ulang hanya saat isinya berubah (tekan, status
 * diputar, sampul selesai dimuat). Dipasang pada simpul TERLUAR baris (margin 12/6dp ikut di dalam lapisan) supaya ekstrusi + bayangan
 * tile yang melewati tepi tile (<= 5dp) tidak terpotong batas tekstur; tampilan identik.
 */
private val RowLayerBlock: GraphicsLayerScope.() -> Unit = { compositingStrategy = CompositingStrategy.Offscreen }

private fun Modifier.cachedRowLayer(): Modifier = this.graphicsLayer(block = RowLayerBlock)

@Composable
internal fun AlbumGridView(
    songs: List<Song>,
    onSongClick: (List<Song>, Int) -> Unit,
    albumSort: AlbumSort = AlbumSort.NAME,
    // Batch 597 — null = tanpa baris "Urutkan" (pemakai lain tetap seperti sebelumnya).
    onAlbumSortChange: ((AlbumSort) -> Unit)? = null
) {
    var selectedAlbum by remember(songs) { mutableStateOf<String?>(null) }
    val grouped = remember(songs) { songs.groupBy { it.album.ifBlank { LIBRARY_UNKNOWN_ALBUM } } }
    val sortedAlbumKeys = remember(grouped, albumSort) { LibrarySort.sortAlbumKeys(grouped, albumSort) }

    if (selectedAlbum == null) {
        Column {
        if (onAlbumSortChange != null) {
            LibrarySortBar(
                options = AlbumSort.values().map { it.label },
                selectedIndex = albumSort.ordinal,
                onSelect = { index -> onAlbumSortChange(AlbumSort.values()[index]) }
            )
        }
        // Layar lebar: jumlah kolom mengikuti lebar supaya sampul tidak raksasa; potret tetap 2 kolom.
        val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize
        LazyVerticalGrid(
            modifier = Modifier.weight(1f),
            columns = if (window.width > window.height) GridCells.Adaptive(150.dp) else GridCells.Fixed(2),
            // Batch 775 — grid lebih lega: celah 14/20dp (dulu 12/16), bawah 16dp agar kartu terakhir tak menempel mini player.
            contentPadding = PaddingValues(
                start = LibraryLayout.EDGE_DP.dp,
                end = LibraryLayout.EDGE_DP.dp,
                top = LibraryLayout.ALBUM_GRID_TOP_DP.dp,
                bottom = LibraryLayout.LIST_BOTTOM_DP.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(LibraryLayout.ALBUM_GAP_H_DP.dp),
            verticalArrangement = Arrangement.spacedBy(LibraryLayout.ALBUM_GAP_V_DP.dp)
        ) {
            items(sortedAlbumKeys, key = { it }, contentType = { "album" }) { album ->
                val albumSongs = grouped[album].orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Buka album", role = Role.Button) { selectedAlbum = album }
                ) {
                    AlbumArt(
                        artworkUri = albumSongs.first().uri,
                        crossfade = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            // Batch 559 — art OPAK: bayangan jatuh saja (`neuCastOnly`, pola
                            // AlbumArtHero Batch 552), SEBELUM `.clip`; geometri kartu tak berubah.
                            // Batch 775 — jari-jari 16dp (dulu sepertiga sampul = blob).
                            .neuCastOnly(themedArtShape(), elevation = 8.dp)
                            .clip(themedArtShape())
                    )
                    Spacer(modifier = Modifier.height(LibraryLayout.ALBUM_ART_TEXT_GAP_DP.dp))
                    Text(album, modifier = Modifier.padding(horizontal = TILE_CONTOUR_INSET), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(LibraryLayout.ALBUM_TEXT_GAP_DP.dp))
                    // Batch 775 — baris kedua "Artis · N lagu" (dulu hanya "N lagu").
                    Text(
                        albumSubtitle(albumSongs.map { it.artist }, albumSongs.size),
                        modifier = Modifier.padding(horizontal = TILE_CONTOUR_INSET),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
        }
    } else {
        val albumSongs = grouped[selectedAlbum].orEmpty()
        Column {
            TextButton(onClick = { selectedAlbum = null }) { Text("< Kembali ke Album") }
            LazyColumn {
                itemsIndexed(albumSongs, key = { _, song -> song.id }, contentType = { _, _ -> "album-song" }) { index, song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = songRowClickLabel(selectionMode = false, isSelected = false), role = Role.Button) {
                                onSongClick(albumSongs, index)
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(formatDuration(song.duration), style = MaterialTheme.typography.bodySmall, color = libraryGlassSecondary())
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun SongListView(
    songs: List<Song>,
    favoriteIds: ImmutableSet<Long>,
    onFavoriteToggle: (Long) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit = {},
    selectionMode: Boolean = false,
    selectedIds: ImmutableSet<Long> = persistentSetOf(),
    onToggleSelect: (Long) -> Unit = {},
    onEnterSelectionMode: (Long) -> Unit = {},
    onSweepSelectRange: (ImmutableSet<Long>) -> Unit = {},
    currentSongId: Long? = null,
    // Batch 777 — huruf pemisah (null = tanpa) dan baris "Putar Semua"/"Acak" (hanya tab Lagu). Keduanya ikut tergulir sebagai
    // item/lapis DI DALAM item yang sama: indeks item = indeks lagu tetap (sweep-select, kunci, `rowBoundsInRoot` tak bergeser).
    sectionOf: ((Song) -> String)? = null,
    showPlayRow: Boolean = false,
    // Batch 807 — strip "Terakhir diputar" (kosong = tanpa strip); dihitung pemanggil. Item header ikut tergulir (indeks lagu tak bergeser).
    recentSongs: List<Song> = emptyList()
) {
    val haptic = LocalHapticFeedback.current
    val sectionLabels = remember(songs, sectionOf) {
        if (sectionOf == null) null else sectionStartLabels(songs, sectionOf)
    }
    // Batch 807 — rel huruf A-Z: hanya bila ada huruf pemisah (urutan Judul/Artis/Album, tanpa pencarian) dan daftar cukup panjang.
    val listState = rememberLazyListState()
    val railScope = rememberCoroutineScope()
    val stopsForRail = remember(sectionLabels) { sectionLabels?.let { railStops(it) } ?: emptyList() }
    val railVisible = showsRail(songs.size, stopsForRail)
    val headerItems = (if (showPlayRow && songs.isNotEmpty()) 1 else 0) + (if (recentSongs.isNotEmpty()) 1 else 0)
    var railBubble by remember { mutableStateOf<String?>(null) }
    // Batch 849 — derivedStateOf: gulir hanya memicu recomposition saat baris lagu diputar masuk/keluar layar.
    val playingIndex = remember(songs, currentSongId) { songs.indexOfFirst { it.id == currentSongId } }
    val playingOffScreen by remember(playingIndex, currentSongId) {
        derivedStateOf {
            val info = listState.layoutInfo
            val viewportEnd = info.viewportEndOffset - info.afterContentPadding
            playingIndex >= 0 && info.visibleItemsInfo.isNotEmpty() &&
                info.visibleItemsInfo.none { it.key == currentSongId && isRowOnScreen(it.offset, it.size, viewportEnd) }
        }
    }
    // Batch 70 — root-coordinate bounds of every currently-composed row, refreshed as
    // LazyColumn recycles/composes items. Keyed by index (not song id) since that's what a
    // contiguous "from here to here" range is naturally expressed in.
    // Batch 741 — peta biasa, BUKAN `mutableStateMapOf`: ia hanya dibaca di dalam penangan gestur (`indexAt`, onDrag), tak pernah
    // saat komposisi, tetapi `onGloballyPositioned` tiap baris menulisnya di SETIAP frame gulir (belasan baris x tiap frame);
    // tiap `put` pada peta snapshot membuat salinan struktur persisten + mencatat penulisan snapshot. Semua akses di thread utama.
    val rowBoundsInRoot = remember(songs) { HashMap<Int, ClosedFloatingPointRange<Float>>() }
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var sweepAnchorIndex by remember { mutableStateOf<Int?>(null) }
    var sweepLastIndex by remember { mutableStateOf<Int?>(null) }
    // Batch 73 — fix "sweep-select kepentok, long-press baru mereset bukan melanjutkan": a
    // second sweep gesture (e.g. user hit the edge of the visible list, lifted their finger,
    // and long-pressed again to keep extending the selection) used to always start from
    // `persistentSetOf(songs[idx].id)` — a brand-new single-item set — discarding whatever was
    // already selected from the PREVIOUS sweep/tap. `selectedIds` is read via
    // rememberUpdatedState because this pointerInput block is only relaunched when `songs`
    // changes, not when `selectedIds` changes — without this, onDragStart/onDrag would close
    // over a stale snapshot of the selection from whenever the gesture detector was last
    // (re)installed, silently undoing selection changes made by taps in between sweeps too.
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    // Snapshot of the selection that existed before the CURRENT sweep gesture began — every
    // sweep-in-progress update below is (this base) UNION (range just swept), so lifting the
    // finger and starting a new long-press-drag extends on top of prior selections instead of
    // replacing them. Captured once per gesture in onDragStart, not read continuously, so that
    // dragging back-and-forth within one continuous gesture still behaves like a plain range
    // select (shrinking the range removes rows again) rather than only ever growing.
    var sweepBaseSelection by remember { mutableStateOf(persistentSetOf<Long>()) }
    // Batch 562 — user: "drag to select tidak bisa men cancel music yang sudah ter centang". Akar:
    // tiap update sweep SELALU `base.add/addAll(...)` (union) -> menyapu baris yang sudah tercentang
    // tak pernah bisa mencabut centangnya. Fix (pola iOS/Foto): mode sapuan ditentukan SEKALI di
    // `onDragStart` — baris awal sudah terpilih -> mode BATAL (`remove/removeAll`), belum -> mode PILIH
    // (union, perilaku lama). Mengecilkan sapuan tetap memulihkan baris (base disimpan, bukan diakumulasi).
    var sweepDeselect by remember { mutableStateOf(false) }
    // Root cause (user report): a stationary long-press (held, then released with ZERO
    // movement) looked like it did nothing — worse, felt like it actively CANCELLED itself.
    // Sequence: onDragStart below fires normally (Batch 72 already fixed the earlier "long
    // press does nothing AT ALL" bug by removing SongRow's competing onLongClick), selects the
    // row, sets selectionMode=true. But `onDrag` never runs (no movement = no
    // PointerInputChange to consume), so the ORIGINATING down/up touch itself is never
    // consumed by this detector — SongRow's own plain `clickable` (still listening to that same
    // down/up pair for its own click, since `clickable` has no long-press timing of its own,
    // just a press-then-release) sees a perfectly normal, unconsumed tap and fires `onClick`
    // a beat later. Because `selectionMode` is now (correctly) true, SongRow's own
    // `if (selectionMode) onToggleSelect() else onClick()` routes that phantom tap to
    // `onToggleSelect` — which immediately toggles the row BACK OFF. Net visible result: select
    // → instant self-deselect, i.e. nothing. Fix: latch which row id the sweep gesture just
    // touched; the very next click/toggle for THAT id is swallowed once (self-clearing), every
    // other row and every later, genuine tap behaves exactly as before.
    var suppressClickForId by remember { mutableStateOf<Long?>(null) }

    fun indexAt(rootY: Float): Int? = rowBoundsInRoot.entries.firstOrNull { rootY in it.value }?.key

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            // Batch 775 — napas di atas baris pertama + bawah (baris terakhir tak menempel mini player/tepi layar).
            // Batch 807 — lajur kosong di kanan selama rel tampil: baris (ikon favorit) tak tertutup rel.
            contentPadding = PaddingValues(
                top = LibraryLayout.LIST_TOP_DP.dp,
                end = if (railVisible) LibraryRailMetrics.GUTTER_DP.dp else 0.dp,
                bottom = LibraryLayout.LIST_BOTTOM_DP.dp
            ),
            modifier = Modifier
                .onGloballyPositioned { containerCoordinates = it }
                .pointerInput(songs) {
                    // Batch 1 (v263 session) — Pending Queue item 2: user reported sweep-select in
                    // tab Lagu as over-sensitive vs iOS's standard feel. Root cause: `indexAt()`
                    // flips `sweepLastIndex` the INSTANT the Y coordinate crosses a row's exact
                    // pixel boundary — completely normal finger tremor while holding roughly still
                    // near a boundary line reads as several rapid crossings, so selection flickered
                    // in/out on rows the user never meant to touch. Fix: hysteresisPx — once a row
                    // is committed, the touch must travel that much PAST the previous row's boundary
                    // (not just 1px past it) before the next row is allowed to commit. Doesn't
                    // change fast/deliberate swipes at all (those clear the margin trivially), only
                    // damps the tiny-jitter-near-a-boundary case.
                    val hysteresisPx = 6.dp.toPx()
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            val root = containerCoordinates?.localToRoot(offset) ?: return@detectDragGesturesAfterLongPress
                            val idx = indexAt(root.y) ?: return@detectDragGesturesAfterLongPress
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            sweepAnchorIndex = idx
                            sweepLastIndex = idx
                            sweepBaseSelection = currentSelectedIds.toPersistentSet()
                            sweepDeselect = sweepBaseSelection.contains(songs[idx].id)
                            suppressClickForId = songs[idx].id
                            onSweepSelectRange(
                                if (sweepDeselect) sweepBaseSelection.remove(songs[idx].id)
                                else sweepBaseSelection.add(songs[idx].id)
                            )
                        },
                        onDrag = { change, _ ->
                            val anchor = sweepAnchorIndex ?: return@detectDragGesturesAfterLongPress
                            change.consume()
                            // Real movement confirmed — this is an actual sweep, not a stationary
                            // press, so the anchor row's own click will never fire (SongRow's
                            // `clickable` self-cancels once touch slop is exceeded). Clear the latch
                            // now instead of leaving it set until some unrelated future tap on this
                            // same row, which would otherwise get silently swallowed by mistake.
                            suppressClickForId = null
                            val root = containerCoordinates?.localToRoot(change.position) ?: return@detectDragGesturesAfterLongPress
                            val lastIdx = sweepLastIndex ?: return@detectDragGesturesAfterLongPress
                            val idx = indexAt(root.y) ?: return@detectDragGesturesAfterLongPress
                            if (idx == lastIdx) return@detectDragGesturesAfterLongPress
                            val lastBounds = rowBoundsInRoot[lastIdx]
                            if (lastBounds != null) {
                                val committed = if (idx > lastIdx) root.y > lastBounds.endInclusive + hysteresisPx
                                else root.y < lastBounds.start - hysteresisPx
                                if (!committed) return@detectDragGesturesAfterLongPress
                            }
                            sweepLastIndex = idx
                            val range = minOf(anchor, idx)..maxOf(anchor, idx)
                            val sweptIds = range.map { songs[it].id }
                            onSweepSelectRange(
                                if (sweepDeselect) sweepBaseSelection.removeAll(sweptIds)
                                else sweepBaseSelection.addAll(sweptIds)
                            )
                        },
                        onDragEnd = { sweepAnchorIndex = null; sweepLastIndex = null },
                        // Defensive cleanup only — the stationary-press case is expected to clear
                        // `suppressClickForId` itself via the swallowed click (see wiring below), and
                        // the real-drag case already clears it in `onDrag` above. This just prevents
                        // a leak into some unrelated future tap on the same row in any edge case
                        // where neither of those paths runs (e.g. gesture cancelled by an ancestor
                        // before either fires).
                        onDragCancel = { sweepAnchorIndex = null; sweepLastIndex = null; suppressClickForId = null }
                    )
                },
            // Batch 364 — kurva fling ala iOS (glide lebih panjang & mulus, lihat
            // IosScrollPhysics.kt). Rubber-band overscroll-nya sendiri sudah otomatis app-wide lewat
            // LocalOverscrollFactory (Theme.kt), tidak perlu disentuh di sini. Layar ini duluan krn
            // paling sering di-scroll user (daftar lagu utama) — sisanya di PENDING_IosFlingBehavior.md.
            flingBehavior = rememberIosFlingBehavior(),
            // Batch 516 [laporan user v515: "drag to select ... gak ikut jari dan malah scrolling normal"] —
            // scroll bawaan LazyColumn dan detektor sweep di atas berebut gerakan jari yang SAMA setelah
            // long-press; kalau scroll yang menang, jari "menyeret list", bukan menyapu pilihan. Selama sweep
            // aktif (`sweepAnchorIndex` != null: dari onDragStart sampai onDragEnd/onDragCancel), scroll user
            // dimatikan supaya gerakan jari cuma dibaca detektor sweep. DUGAAN penyebab (dari pembacaan kode,
            // BELUM dibuktikan di device) — lihat CHANGELOG Batch 516. Scroll normal (geser cepat tanpa
            // long-press) tidak tersentuh: `sweepAnchorIndex` baru terisi SETELAH long-press terkonfirmasi.
            userScrollEnabled = sweepAnchorIndex == null
        ) {
            if (showPlayRow && songs.isNotEmpty()) {
                item(key = "library-play-row") {
                    // Tetap tampil (dinonaktifkan) saat mode pilih: bila baris ini hilang, seluruh daftar melompat ke atas di bawah jari
                    // yang sedang menyapu pilihan.
                    LibraryPlayRow(
                        enabled = !selectionMode,
                        onPlay = { onSongClick(songs, 0) },
                        onShuffle = { playlistPlayQueue(songs, shuffle = true)?.let { onSongClick(it, 0) } }
                    )
                }
            }
            if (recentSongs.isNotEmpty()) {
                // Batch 807 — tetap tampil (dinonaktifkan) saat mode pilih, alasan sama dengan baris Putar Semua (daftar tak melompat).
                item(key = "library-recent-strip") {
                    LibraryRecentStrip(
                        songs = recentSongs,
                        currentSongId = currentSongId,
                        enabled = !selectionMode,
                        onSongClick = { index -> onSongClick(recentSongs, index) }
                    )
                }
            }
            // Batch 818 — baris berjudul seksi punya susunan beda: tipe terpisah agar slot hanya dipakai ulang antar baris sejenis.
            itemsIndexed(songs,
                key = { _, song -> song.id },
                contentType = { index, _ -> if (sectionLabels?.get(index) != null) "song-section" else "song" }
            ) { index, song ->
                // Batch 78 — fix: rowBoundsInRoot only ever got entries WRITTEN (onGloballyPositioned),
                // never REMOVED. Once a row scrolled far enough to leave composition (LazyColumn
                // recycling), its bounds entry stayed in the map forever at its last known (now stale)
                // position — Batch 70 flagged this exact scroll-during-sweep scenario as "belum
                // ditest" without root-causing it. Concretely: user sweeps, lifts finger, scrolls the
                // list normally (unclaimed by detectDragGesturesAfterLongPress since it never reaches
                // long-press threshold), then long-presses again — indexAt() does
                // `entries.firstOrNull { rootY in it.value }` over a map that can contain both live
                // entries (current on-screen positions) AND stale ones (disposed rows' old positions,
                // which now overlap completely different rows after the scroll) — whichever the map
                // happens to hit first wins, so the sweep could silently anchor on/extend through the
                // wrong songs. DisposableEffect removes each row's own entry the moment it leaves
                // composition, so the map only ever holds bounds for rows actually on screen right now.
                DisposableEffect(index) {
                    onDispose { rowBoundsInRoot.remove(index) }
                }
                Column {
                    sectionLabels?.get(index)?.let { LibrarySectionHeader(it) }
                    SongRow(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val top = coords.positionInRoot().y
                            rowBoundsInRoot[index] = top..(top + coords.size.height)
                        },
                        song = song,
                        isFavorite = favoriteIds.contains(song.id),
                        onFavoriteToggle = { onFavoriteToggle(song.id) },
                        onClick = {
                            if (suppressClickForId == song.id) suppressClickForId = null
                            else onSongClick(songs, index)
                        },
                        onPlayNext = { onPlayNext(song) },
                        onAddToQueue = { onAddToQueue(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                        onHideSong = { onHideSong(song) },
                        onDeleteSong = { onDeleteSong(song) },
                        selectionMode = selectionMode,
                        isSelected = selectedIds.contains(song.id),
                        onToggleSelect = {
                            if (suppressClickForId == song.id) suppressClickForId = null
                            else onToggleSelect(song.id)
                        },
                        onEnterSelectionMode = { onEnterSelectionMode(song.id) },
                        isPlaying = song.id == currentSongId
                    )
                }
                // Batch 558 — divider antar baris dibuang: baris = tile berkedalaman (Batch 557), celah
                // 6dp + bayangan sudah jadi pemisah.
            }
        }
        if (railVisible) {
            LibraryAlphaRail(
                stops = stopsForRail,
                onJump = { stop, dragging ->
                    if (dragging) railBubble = stop.label
                    railScope.launch { listState.scrollToItem(railTargetItem(stop, headerItems)) }
                },
                onDragEnd = { railBubble = null },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
            railBubble?.let { LibraryRailBubble(it, Modifier.align(Alignment.Center)) }
        }
        if (playingOffScreen && !selectionMode) {
            LibraryPlayingJumpButton(
                onClick = {
                    railScope.launch {
                        // Batch 851 — menganimasikan ratusan baris = frame jatuh: lompat ke dekat tujuan, lalu luncurkan sisanya.
                        val target = railTargetItem(RailStop("", playingIndex), headerItems)
                        glideStartItem(listState.firstVisibleItemIndex, target, LibraryRailMetrics.GLIDE_ROWS)
                            ?.let { listState.scrollToItem(it) }
                        listState.animateScrollToItem(target, -listState.layoutInfo.viewportSize.height / 3)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
internal fun GroupedListView(
    songs: List<Song>,
    groupOf: (Song) -> String,
    favoriteIds: ImmutableSet<Long>,
    onFavoriteToggle: (Long) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit = {},
    selectionMode: Boolean = false,
    selectedIds: ImmutableSet<Long> = persistentSetOf(),
    onToggleSelect: (Long) -> Unit = {},
    onEnterSelectionMode: (Long) -> Unit = {},
    onSweepSelectRange: (ImmutableSet<Long>) -> Unit = {},
    currentSongId: Long? = null,
    // Batch 775 — ikon avatar grup (Folder = ikon folder); null = lingkaran berhuruf awal (Artis).
    leadingIcon: ImageVector? = null
) {
    var selectedGroup by remember(songs) { mutableStateOf<String?>(null) }
    val grouped = remember(songs) { songs.groupBy(groupOf) }
    val sortedGroupKeys = remember(grouped) { grouped.keys.sorted() }

    if (selectedGroup == null) {
        LazyColumn(
            contentPadding = PaddingValues(top = LibraryLayout.LIST_TOP_DP.dp, bottom = LibraryLayout.LIST_BOTTOM_DP.dp)
        ) {
            items(sortedGroupKeys, key = { it }, contentType = { "group" }) { group ->
                // Batch 775 — baris grup memakai metrik baris lagu (margin/padding/tinggi 82dp, teks sejajar sampul lagu) +
                // avatar 56dp + chevron: dulu `ListItem` (padding dalam 16dp sendiri -> teks menjorok 36dp vs 22dp baris lagu)
                // tanpa penanda apa pun. Margin 12 + padding 10 tetap memuat bayangan tile (BrutalTileTest).
                val count = grouped[group]?.size ?: 0
                Row(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .cachedRowLayer()
                        .padding(horizontal = LibraryRowMetrics.ROW_MARGIN_H_DP.dp, vertical = if (LocalCompactRows.current) CompactRowMetrics.MARGIN_V_DP.dp else LibraryRowMetrics.ROW_MARGIN_V_DP.dp)
                        .libraryGlassTile(
                            shape = themedControlShape(),
                            onClickLabel = "Buka grup"
                        ) { selectedGroup = group }
                        .padding(
                            start = LibraryRowMetrics.ROW_PADDING_H_DP.dp,
                            end = LibraryRowMetrics.ROW_PADDING_END_DP.dp,
                            top = if (LocalCompactRows.current) CompactRowMetrics.PADDING_V_DP.dp else LibraryRowMetrics.ROW_PADDING_V_DP.dp,
                            bottom = if (LocalCompactRows.current) CompactRowMetrics.PADDING_V_DP.dp else LibraryRowMetrics.ROW_PADDING_V_DP.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibraryGroupAvatar(name = group, icon = leadingIcon)
                    Spacer(modifier = Modifier.width(LibraryRowMetrics.ART_TEXT_GAP_DP.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            groupDisplayName(group),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(LibraryRowMetrics.TEXT_LINE_GAP_DP.dp))
                        Text(
                            "$count lagu",
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            color = libraryGlassSecondary()
                        )
                    }
                    // Dekoratif: baris sendiri sudah tombol "Buka grup" (pembaca layar tak perlu ikon panah).
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(LibraryLayout.GROUP_CHEVRON_DP.dp)
                    )
                    Spacer(modifier = Modifier.width(LibraryRowMetrics.TRAILING_GAP_DP.dp))
                }
            }
        }
    } else {
        val groupSongs = grouped[selectedGroup].orEmpty()
        Column {
            TextButton(onClick = { selectedGroup = null }) { Text("< Kembali") }
            SongListView(
                songs = groupSongs,
                favoriteIds = favoriteIds,
                onFavoriteToggle = onFavoriteToggle,
                onSongClick = onSongClick,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onHideSong = onHideSong,
                onDeleteSong = onDeleteSong,
                selectionMode = selectionMode,
                selectedIds = selectedIds,
                onToggleSelect = onToggleSelect,
                onEnterSelectionMode = onEnterSelectionMode,
                onSweepSelectRange = onSweepSelectRange,
                currentSongId = currentSongId
            )
        }
    }
}

/**
 * Batch 775 — avatar baris grup: lingkaran berhuruf awal (Artis) atau kotak membulat berikon (Folder), ukuran = sampul lagu agar
 * ritme kolom kiri tab Library sama. Warna dari `colorScheme.primary` 12% (tanpa gradien/bayangan: nol beban GPU), dekoratif.
 */
@Composable
private fun LibraryGroupAvatar(name: String, icon: ImageVector?) {
    Box(
        modifier = Modifier
            .size(if (LocalCompactRows.current) CompactRowMetrics.ART_SIZE_DP.dp else LibraryRowMetrics.ART_SIZE_DP.dp)
            .clip(if (icon == null) CircleShape else themedArtShape())
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            // Nama grup sudah dibacakan oleh judul baris; huruf/ikon avatar hanya dekorasi.
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(LibraryLayout.GROUP_ICON_DP.dp)
            )
        } else {
            Text(
                groupInitial(name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SongRow(
    song: Song,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onHideSong: () -> Unit,
    onDeleteSong: () -> Unit = {},
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onEnterSelectionMode: () -> Unit = {},
    // Pending item Batch 163: sebelumnya SongRow 0 indikator "sedang diputar" sama sekali,
    // beda dari QueueRow yang sudah punya (primary 12% alpha bg + bold title). Default false —
    // 0 caller lama di luar 3 titik yang sudah diupdate (SongListView/GroupedListView/
    // SearchResultsView) yang perlu berubah.
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    // Batch 726 — Info Lagu / Edit Info Lagu dikelola di dalam SongRow (tanpa callback baru di tiap
    // lapisan); penyimpan tag datang dari `LocalSongTagSaver` (null di luar layar Library).
    var showInfo by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    val tagSaver = LocalSongTagSaver.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // v3 upgrade lanjutan — spread Pilar A (CRT scanlines, Batch 133) dari AlbumArtHero (Now
    // Playing) ke sini: kandidat "Card list lagu" yang spec sebut eksplisit tapi sengaja
    // ditunda batch itu ("gak usah greedy", pola sama presedan aberrasi CTA Batch 129->130-131).
    // SongRow ini 1 titik dipakai ulang di semua tampilan daftar lagu (tab Lagu/GroupedListView/
    // SearchResultsView — 3 call site, grep-confirmed), jadi 1 edit di sini otomatis menjangkau
    // ketiganya, tidak perlu disentuh 1-1.
    val isCalmRetro = isCalmRetroTheme()

    val compact = LocalCompactRows.current
    val artShape = themedArtShape()

    Box(modifier = modifier.cachedRowLayer()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Batch 557 — baris = tile berkedalaman (`neuRowTile()`, semua tema). Margin 12/3dp +
                // padding dalam 8/5dp = total 20/8dp SAMA dgn padding lama: posisi teks/art/durasi
                // dan tinggi baris (64dp) TIDAK berubah. Highlight "sedang diputar" di bawah kini
                // ter-clip ke bentuk tile.
                .padding(horizontal = LibraryRowMetrics.ROW_MARGIN_H_DP.dp, vertical = if (compact) CompactRowMetrics.MARGIN_V_DP.dp else LibraryRowMetrics.ROW_MARGIN_V_DP.dp)
                // Batch 561 — `held = isSelected`: baris TERPILIH tetap terbenam. Long-press -> sweep-select
                // mengonsumsi gerakan jari (clickable dibatalkan), jadi tanpa ini sumur lenyap persis saat
                // mode pilih/drag dimulai dan baris yang disapu tak berkedalaman sama sekali.
                .libraryGlassTile(
                    shape = themedControlShape(),
                    held = isSelected,
                    // Batch 745 — pembaca layar: label aksi + peran tombol; status diputar/dipilih di bawah.
                    onClickLabel = songRowClickLabel(selectionMode, isSelected),
                    onClick = { if (selectionMode) onToggleSelect() else onClick() }
                )
                .semantics {
                    songRowStateDescription(isPlaying, selectionMode, isSelected)?.let { stateDescription = it }
                }
                // Klik ada di dalam `libraryGlassTile` (rona + garis aksen saat disentuh); highlight di bawah sesudahnya.
                // Batch 163 pending-item fix: samakan pola highlight "sedang diputar" dengan
                // `QueueRow` (primary 12% alpha bg). Batch 559: background kini SESUDAH `neuPressTile`
                // (clickable ada di dalamnya); ripple digambar di atas konten, jadi tetap kelihatan.
                .background(if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                // Batch 72: this used to also carry onLongClick -> onEnterSelectionMode()
                // (Batch 66) — a second, INDEPENDENT long-press recognizer on the exact same
                // touch as SongListView's new sweep-select detectDragGesturesAfterLongPress
                // (Batch 70, wraps the whole LazyColumn). Two unrelated long-press gesture
                // families racing for the same physical touch is why sweep-select "did
                // literally nothing" — combinedClickable's own press/ripple tracking marks the
                // pointer consumed as part of recognizing ITS long click, which cancels the
                // outer sweep detector's awaitLongPressOrCancellation before it can ever fire.
                // Sweep's own onDragStart already reproduces plain "press-and-hold this row"
                // (calls onSweepSelectRange with just that one id when the finger never
                // leaves it), so this isn't lost functionality — "Pilih" in the row's overflow
                // menu (search onEnterSelectionMode() below) remains as the explicit-tap entry
                // point into selection mode.
                // Batch 775 — ujung kanan lebih tipis (tombol opsi sudah membawa 12dp ruang ikon) -> kolom teks lebih lebar.
                .padding(
                    start = LibraryRowMetrics.ROW_PADDING_H_DP.dp,
                    end = LibraryRowMetrics.ROW_PADDING_END_DP.dp,
                    top = if (compact) CompactRowMetrics.PADDING_V_DP.dp else LibraryRowMetrics.ROW_PADDING_V_DP.dp,
                    bottom = if (compact) CompactRowMetrics.PADDING_V_DP.dp else LibraryRowMetrics.ROW_PADDING_V_DP.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                // Batch 745 — kotak centang dekoratif: baris sendiri sudah menjadi tombol pilih (aksi + status
                // "Dipilih"), tanpa ini pembaca layar menemukan kotak centang TANPA nama.
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    modifier = Modifier.clearAndSetSemantics { }
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            AlbumArt(
                artworkUri = song.uri,
                // Batch 741 — tanpa pemudaran 200 ms di daftar yang digulir cepat (lihat KDoc `AlbumArt`).
                crossfade = false,
                modifier = Modifier
                    .size(if (compact) CompactRowMetrics.ART_SIZE_DP.dp else LibraryRowMetrics.ART_SIZE_DP.dp)
                    // Batch 775 — jari-jari 12dp (dulu 20dp: sampul hampir lingkaran).
                    .clip(artShape)
                    // Batch 569 — fillet gilt Neumorphism (tema lain: no-op); setelah clip, bentuk SAMA.
                    .neuArtFillet(artShape)
                    .then(if (isCalmRetro) Modifier.calmScanlines() else Modifier)
            )
            Spacer(modifier = Modifier.width(LibraryRowMetrics.ART_TEXT_GAP_DP.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPlaying) {
                        Icon(
                            Icons.Default.GraphicEq,
                            // Batch 745 — status sudah dibacakan sebagai `stateDescription` baris (hindari dobel).
                            contentDescription = null,
                            // Batch 229 — Iconography 4/7 (action vs decorative icon), konsisten
                            // dgn fix QueueSheet.kt: badge status murni, bukan `primary`.
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        song.title,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Normal,
                        // Judul aktif tetap warna teks utama: aksen kurang terbaca di atas latar; penandanya ikon, tebal, dan rona.
                        color = MaterialTheme.colorScheme.onSurface,
                        // Batch 756 — judul diam + elipsis (video: marquee semua baris bersamaan tertangkap setengah
                        // jalan, awal judul terpotong; Batch 755 sudah memutuskan hal sama untuk Beranda). TalkBack
                        // tetap membaca teks penuh.
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(LibraryRowMetrics.TEXT_LINE_GAP_DP.dp))
                // Batch 756 — durasi pindah dari slot kanan ke baris artis ("Artis · 4:43"): slot kanan tinggal
                // favorit + opsi sehingga judul dapat ±50dp lebih lebar dan durasi panjang ("480:13") tak lagi
                // menjepit judul. Artis boleh terpotong elipsis, durasi tidak.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Batch 777 — penanda favorit (hati kecil): tombol hati 48dp dibuang dari baris (kolom teks +48dp);
                    // mengubah favorit kini lewat menu ⋮ (item pertama). Dibacakan sebagai "Favorit" lewat baris yang menyatu.
                    if (isFavorite) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Favorit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(LibraryLayout.FAVORITE_MARK_DP.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        song.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = libraryGlassSecondary(),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        "  ·  " + formatDuration(song.duration),
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.bodySmall,
                        color = libraryGlassSecondary(),
                        // Batch 745 — "03:45" dibaca mentah oleh pembaca layar; ganti dengan kalimat durasi.
                        modifier = Modifier.semantics { contentDescription = a11yDuration(song.duration) }
                    )
                }
            }
            Spacer(modifier = Modifier.width(LibraryRowMetrics.TRAILING_GAP_DP.dp))
            if (!selectionMode) {
                // Batch 265 (v263 session Batch2) — user lapor "gak bisa pilih lagu langsung dari
                // tab favorit/playlist". Root cause SUNGGUHAN, bukan gap per-tab: `showMenu`
                // (DropdownMenu di bawah, isinya termasuk "Pilih" -> onEnterSelectionMode()) TIDAK
                // PERNAH di-set true di MANA PUN di file ini — grep `showMenu` cuma nongol di
                // deklarasi + di dalam DropdownMenu itu sendiri, 0 trigger. Menu ini sepenuhnya
                // unreachable, di SEMUA tab yang lewat SongRow (Lagu/Favorit/Artis/Folder/Search
                // — 1 composable dipakai ulang, grep-confirmed komentar Batch 133 di atas), bukan
                // cuma Favorit/Playlist seperti dugaan awal (Batch 262/264). Playlist tab sendiri
                // TETAP belum tersentuh — itu `PlaylistTabView`, composable lain total, tidak
                // lewat SongRow sama sekali, root cause ini tidak menjangkaunya.
                // Batch 726 — AKAR menu muncul di tepi kiri layar (video user): DropdownMenu dulu
                // saudara `Row` di dalam `Box` selebar baris, jadi popup berjangkar ke SELURUH baris
                // (tepi kiri x=0), bukan ke tombol ⋮. Kini dibungkus `Box` sebesar tombol ⋮ sehingga
                // popup berjangkar ke tombol dan Compose memilih posisi yang muat di layar.
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Opsi lagu lainnya"
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        // Batch 777 — favorit dari tombol hati di baris -> item pertama menu (haptik sama seperti tombol lama
                        // dan Now Playing: aksi yang sama, umpan balik yang sama).
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Hapus dari Favorit" else "Tambah ke Favorit") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                showMenu = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFavoriteToggle()
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        DropdownMenuItem(
                            text = { Text("Putar Berikutnya") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                            onClick = { showMenu = false; onPlayNext() }
                        )
                        DropdownMenuItem(
                            text = { Text("Tambah ke Antrean") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                            onClick = { showMenu = false; onAddToQueue() }
                        )
                        DropdownMenuItem(
                            text = { Text("Tambah ke Playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                            onClick = { showMenu = false; onAddToPlaylist() }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        // Batch 726 — menu sebelumnya tak punya metadata/berbagi sama sekali.
                        DropdownMenuItem(
                            text = { Text("Info Lagu") },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = { showMenu = false; showInfo = true }
                        )
                        if (tagSaver != null) {
                            DropdownMenuItem(
                                text = { Text("Edit Info Lagu") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { showMenu = false; showEdit = true }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Bagikan") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "audio/*"
                                    putExtra(Intent.EXTRA_STREAM, song.uri)
                                    putExtra(Intent.EXTRA_TITLE, song.title)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan lagu"))
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        DropdownMenuItem(
                            text = { Text("Sembunyikan") },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                            onClick = { showMenu = false; onHideSong() }
                        )
                        DropdownMenuItem(
                            text = { Text("Pilih") },
                            leadingIcon = { Icon(Icons.Default.CheckCircleOutline, contentDescription = null) },
                            onClick = { showMenu = false; onEnterSelectionMode() }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        DropdownMenuItem(
                            text = { Text("Hapus dari Perangkat", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = { showMenu = false; onDeleteSong() }
                        )
                    }
                }
            }
        }

        if (showInfo) {
            val onEditInfo: (() -> Unit)? =
                if (tagSaver != null) ({ showInfo = false; showEdit = true }) else null
            SongInfoSheet(song = song, onDismiss = { showInfo = false }, onEdit = onEditInfo)
        }
        if (showEdit && tagSaver != null) {
            SongInfoEditSheet(
                song = song,
                onDismiss = { showEdit = false },
                onSave = { tags ->
                    tagSaver(song, tags)
                    showEdit = false
                }
            )
        }
    }
}
