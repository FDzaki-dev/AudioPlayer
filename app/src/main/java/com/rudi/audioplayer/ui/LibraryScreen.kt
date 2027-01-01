package com.rudi.audioplayer.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.CompositionLocalProvider
import com.rudi.audioplayer.ui.theme.themedPanelShape
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.rudi.audioplayer.ui.theme.tactileEmboss
import com.rudi.audioplayer.ui.theme.skeuEmboss
import com.rudi.audioplayer.ui.theme.isTactileTheme
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isCalmRetroTheme
import com.rudi.audioplayer.ui.theme.isLiquidGlassTheme
import com.rudi.audioplayer.ui.theme.neuSurface
import com.rudi.audioplayer.ui.theme.frostedGlass
import com.rudi.audioplayer.ui.theme.calmScanlines
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.CustomFolderInfo
import com.rudi.audioplayer.data.AlbumSort
import com.rudi.audioplayer.data.LibraryFilterStore
import com.rudi.audioplayer.data.LibrarySort
import com.rudi.audioplayer.data.OnboardingHintStore
import com.rudi.audioplayer.data.PlayStatsStore
import com.rudi.audioplayer.data.Playlist
import com.rudi.audioplayer.data.RatingStore
import com.rudi.audioplayer.data.SearchHistoryStore
import com.rudi.audioplayer.data.SmartPlaylist
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.data.SongSort
import com.rudi.audioplayer.data.VaultStore
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Batch 775 — label urutan untuk ikon urutan di kepala (dialokasi sekali per proses, bukan tiap komposisi).
private val SONG_SORT_LABELS = SongSort.values().map { it.label }
private val ALBUM_SORT_LABELS = AlbumSort.values().map { it.label }

// Batch 777 — pemilih huruf pemisah daftar Lagu per urutan (instans tunggal: `remember(songs, sectionOf)` di SongListView
// tak menghitung ulang tiap komposisi). Urutan lain (Bawaan/Terbaru/Terpanjang) tak punya huruf = tanpa pemisah.
private val SECTION_BY_TITLE: (Song) -> String = { sectionLetter(it.title) }
private val SECTION_BY_ARTIST: (Song) -> String = { sectionLetter(it.artist) }
private val SECTION_BY_ALBUM: (Song) -> String = { sectionLetter(it.album) }

// Batch 538 (T11) — `selectedIds` bertipe `PersistentSet<Long>` (bukan tipe Bundle) -> disimpan sbg LongArray.
private val SelectedIdsSaver: Saver<PersistentSet<Long>, LongArray> = Saver(
    save = { it.toLongArray() },
    restore = { it.asList().toPersistentSet() }
)

@Composable
fun LibraryScreen(
    rawSongs: List<Song>,
    loading: Boolean,
    onRescan: () -> Unit,
    favoriteIds: ImmutableSet<Long>,
    onToggleFavorite: (Long) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    playlists: List<Playlist>,
    onCreatePlaylist: (String) -> Playlist,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onAddSongToPlaylist: (String, Long) -> Boolean,
    onRemoveSongFromPlaylist: (String, Long) -> Unit,
    onMoveSongInPlaylist: (String, Int, Int) -> Unit,
    smartPlaylists: List<SmartPlaylist>,
    onCreateSmartPlaylist: (SmartPlaylist) -> SmartPlaylist,
    onUpdateSmartPlaylist: (SmartPlaylist) -> Unit,
    onDeleteSmartPlaylist: (String) -> Unit,
    customFolders: List<CustomFolderInfo>,
    onAddCustomFolder: (Uri) -> Unit,
    onRemoveCustomFolder: (String) -> Unit,
    onDeleteSongs: (List<Song>) -> Unit,
    onInfoMessage: (String) -> Unit,
    // Pending item dari audit Batch 163: SongRow di sini sebelumnya 0 indikator "sedang
    // diputar" sama sekali (beda dari QueueSheet yang sudah punya sejak lama). Default null
    // (bukan lupa ditambahkan di call site) supaya kalau ada fixture/preview lain yang masih
    // memanggil LibraryScreen(...) tanpa parameter ini, tetap compile — perilakunya jatuh ke
    // "tidak ada lagu yang di-highlight", sama seperti sebelum batch ini, bukan crash.
    currentSongId: Long? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val filterStore = remember { LibraryFilterStore(context) }
    // Batch 597 — pilihan urutan tab Lagu & Album (tersimpan di LibraryFilterStore).
    var songSort by remember { mutableStateOf(filterStore.getSongSort()) }
    var albumSort by remember { mutableStateOf(filterStore.getAlbumSort()) }
    val vaultStore = remember { VaultStore(context) }
    val ratingStore = remember { RatingStore(context) }
    val hintStore = remember(context) { OnboardingHintStore(context) }
    // Batch 538 (T11) — state tab/pencarian/seleksi/flag sheet RINGAN pakai `rememberSaveable` (tahan
    // rotasi). Efek samping tercatat: tab bottom-nav memakai `saveState`/`restoreState`, jadi state ini
    // juga bertahan saat pindah tab Home/Library/Settings. SENGAJA tetap `remember`: `songsPendingDelete`
    // (konfirmasi hapus destruktif), `songForPlaylistDialog` (`Song?` tak saveable), `searchHistory`/
    // `showLibraryHint` (turunan store), `filterVersion`, `undoHideIds`, `undoBarKey`.
    var showLibraryHint by remember { mutableStateOf(!hintStore.hasSeenLibraryHint()) }
    val searchHistoryStore = remember { SearchHistoryStore(context) }
    var searchHistory by remember { mutableStateOf(searchHistoryStore.getHistory()) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var songForPlaylistDialog by remember { mutableStateOf<Song?>(null) }
    var showFolderManager by rememberSaveable { mutableStateOf(false) }
    var filterVersion by remember { mutableIntStateOf(0) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable(stateSaver = SelectedIdsSaver) { mutableStateOf(persistentSetOf<Long>()) }
    var songForBulkPlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var songsPendingDelete by remember { mutableStateOf<List<Song>>(emptyList()) }
    // Shortcut FAB Batch 266 — laporan user (screenshot tab Favorit kosong): satu-satunya cara
    // sebelumnya WAJIB muter ke tab Lagu dulu buat nambah favorit manual.
    var showFavoritePicker by rememberSaveable { mutableStateOf(false) }

    fun exitSelectionMode() {
        selectionMode = false
        selectedIds = persistentSetOf()
    }

    fun toggleSelect(id: Long) {
        // Batch 272 — user minta eksplisit: selectionMode TIDAK BOLEH auto-exit lagi cuma
        // gara-gara selectedIds balik ke 0 (mis. user long-press 1 lagu lalu iseng
        // deselect lagu itu sendiri tanpa gerak sweep apapun). SATU-SATUNYA jalan keluar dari
        // selectionMode sekarang WAJIB lewat tombol Close eksplisit di SelectionActionBar
        // (`exitSelectionMode()`, `onClose`) — baris `if (selectedIds.isEmpty()) selectionMode
        // = false` yang lama SENGAJA DIHAPUS, bukan lupa.
        selectedIds = if (selectedIds.contains(id)) selectedIds.remove(id) else selectedIds.add(id)
    }

    // Roadmap #14 — vaulted songs excluded here the same way as hidden ones; the Vault itself
    // is managed from Settings, so this list won't reflect a vault change made there until this
    // screen is re-entered (remember block re-runs on remount) — same class of staleness the
    // project already accepts for other cross-screen store writes (see Backup/Restore, Batch 115).
    val songs = remember(rawSongs, filterVersion) { vaultStore.apply(filterStore.apply(rawSongs)) }

    // Batch 582 — User: "Tab Library agak stuttering tetapi hanya setiap awal buka aplikasi".
    // 4 nilai turunan di bawah (folderSummaries, hiddenSongsList, availableFolderNames,
    // availableGenreNames) dulu dihitung EAGER di komposisi pertama tab Library (di Main, kode
    // masih dingin), padahal HANYA dibaca di `if (showFolderManager)` (2 pertama) dan cabang
    // `selectedTab == 6` (2 terakhir). Kini `lazy(NONE)` di dalam `remember` dgn KUNCI SAMA:
    // dihitung hanya saat benar-benar dibaca (`.value`), hasil per kunci tetap sama persis.
    val folderSummaries = remember(rawSongs, filterVersion) {
        lazy(LazyThreadSafetyMode.NONE) {
            val excluded = filterStore.getExcludedFolders()
            rawSongs.groupBy { it.folderPath }
                .map { (path, group) ->
                    FolderSummary(
                        path = path,
                        name = group.first().folderName,
                        songCount = group.size,
                        excluded = excluded.contains(path)
                    )
                }
                .sortedBy { it.name.lowercase() }
        }
    }

    val hiddenSongsList = remember(rawSongs, filterVersion) {
        lazy(LazyThreadSafetyMode.NONE) {
            val hiddenIds = filterStore.getHiddenSongIds()
            rawSongs.filter { hiddenIds.contains(it.id) }
        }
    }

    // Chip options for the Smart Playlist builder's folder filter — same source (folderName,
    // not folderPath) the Folder tab already groups by, so what the user picks here matches
    // what they see there.
    val availableFolderNames = remember(rawSongs) {
        lazy(LazyThreadSafetyMode.NONE) { rawSongs.map { it.folderName }.distinct().sorted() }
    }

    // Gap List #11 — same precedent as availableFolderNames right above, for the Smart
    // Playlist builder's genre chip picker. mapNotNull drops songs with no genre tag.
    val availableGenreNames = remember(rawSongs) {
        lazy(LazyThreadSafetyMode.NONE) { rawSongs.mapNotNull { it.genre }.distinct().sorted() }
    }

    // Normalize searchable fields once per visible-library change. This avoids repeating
    // case-insensitive string normalization for every song on every search keystroke.
    val searchIndex = remember(songs) { LibrarySearchIndex(songs) }
    // Batch 582 — indeks pencarian kini lazy (lihat `LibrarySearchIndex`): bangun di thread latar
    // begitu UI pencarian dibuka supaya ketikan pertama tidak menunggu.
    LaunchedEffect(searchActive, searchIndex) {
        if (searchActive) {
            withContext(Dispatchers.Default) { searchIndex.warmUp() }
        }
    }
    val filteredSongs = remember(searchIndex, searchQuery) {
        searchIndex.search(searchQuery)
    }
    // Batch 597 — urutan pilihan user hanya untuk daftar penuh; hasil pencarian tetap urutan relevansi.
    val sortedSongs = remember(filteredSongs, songSort, searchQuery) {
        if (searchQuery.isBlank()) LibrarySort.sortSongs(filteredSongs, songSort) else filteredSongs
    }
    // Batch 807 — strip "Terakhir diputar" di atas daftar Lagu: id dibaca di IO (`prefs.all` menyalin seluruh peta), dihitung ulang tiap
    // lagu berganti; tanpa strip selama mencari.
    val recentIds by produceState(initialValue = emptyList<Long>(), currentSongId) {
        value = withContext(Dispatchers.IO) { PlayStatsStore(context).getRecentIds(LibraryRailMetrics.RECENT_LIMIT * 2) }
    }
    // HP landscape: strip disembunyikan agar daftar mendapat tinggi.
    val hideStrip = LocalTitleDocked.current
    val recentSongs = remember(recentIds, filteredSongs, searchQuery, hideStrip) {
        if (hideStrip) emptyList() else if (searchQuery.isBlank()) recentStripSongs(recentIds, filteredSongs, LibraryRailMetrics.RECENT_LIMIT) else emptyList()
    }

    val playNext: (Song) -> Unit = {
        onPlayNext(it)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onInfoMessage("Diputar setelah lagu ini")
    }
    val addToQueue: (Song) -> Unit = {
        onAddToQueue(it)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onInfoMessage("Ditambahkan ke antrean")
    }
    val addToPlaylist: (Song) -> Unit = { songForPlaylistDialog = it }
    var undoHideIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var undoBarKey by remember { mutableIntStateOf(0) }
    val hideSong: (Song) -> Unit = {
        filterStore.setSongHidden(it.id, true)
        filterVersion++
        undoHideIds = listOf(it.id)
        undoBarKey++
    }
    val bulkHide: () -> Unit = {
        selectedIds.forEach { id -> filterStore.setSongHidden(id, true) }
        filterVersion++
        undoHideIds = selectedIds.toList()
        undoBarKey++
        exitSelectionMode()
    }
    val undoHide: () -> Unit = {
        undoHideIds.forEach { id -> filterStore.setSongHidden(id, false) }
        undoHideIds = emptyList()
    }
    val bulkAddToPlaylist: () -> Unit = { songForBulkPlaylistDialog = true }
    val bulkDelete: () -> Unit = {
        songsPendingDelete = rawSongs.filter { selectedIds.contains(it.id) }
    }
    val deleteSong: (Song) -> Unit = { songsPendingDelete = listOf(it) }

    // Batch 635 — screen recording landscape (360291): header + chip + baris "Urutkan" memakan hampir seluruh tinggi
    // (~360dp) sehingga daftar lagu hanya ±1 baris. Tinggi jendela < 480dp (pola sama DiagnosticLogSheet) -> header
    // diringkas. Potret/tablet (tinggi >= 480dp) memakai kepala penuh.
    // Batch 775 — baris "Urutkan" (dan varian sejajar-chip landscape) DIBUANG: urutan = ikon di kepala untuk tab Lagu/Album.
    val compactHeight = LocalWindowInfo.current.containerDpSize.height < 480.dp
    // Batch 775 — ringkasan "N lagu · N album · N artis" dihitung di Dispatchers.Default (satu lintasan atas `songs`);
    // sebelum selesai kosong (kepala menahan satu baris sehingga tinggi tak melompat).
    val summaryText by produceState("", songs) {
        value = withContext(Dispatchers.Default) {
            formatLibrarySummary(
                librarySummaryOf(songs, { it.album.ifBlank { LIBRARY_UNKNOWN_ALBUM } }, { it.artist })
            )
        }
    }
    // Hasil pencarian selalu urutan relevansi (lihat `sortedSongs`) -> ikon urutan disembunyikan saat mencari.
    val headerSortOptions = when {
        searchActive -> emptyList<String>()
        selectedTab == 0 -> SONG_SORT_LABELS
        selectedTab == 1 -> ALBUM_SORT_LABELS
        else -> emptyList<String>()
    }
    val headerSortSelected = when (selectedTab) {
        0 -> songSort.ordinal
        1 -> albumSort.ordinal
        else -> 0
    }

    var compactRows by remember { mutableStateOf(filterStore.getCompactRows()) }
    var focusSearch by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalCompactRows provides compactRows) {
    // HP landscape: aksi dan kategori berdiri di kolom kiri, daftar memakai seluruh tinggi.
    val sideDock = compactHeight && LocalTitleDocked.current
    Row(modifier = Modifier.fillMaxSize()) {
    if (sideDock && !selectionMode && !searchActive) {
        Column(modifier = Modifier.width(184.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
            LibraryHeader(
                searchActive = false,
                onToggleSearch = { searchActive = true; focusSearch = true },
                onRescan = onRescan,
                onOpenFolderManager = { showFolderManager = true },
                compactHeight = true,
                sortOptions = headerSortOptions,
                sortSelectedIndex = headerSortSelected,
                compactRows = compactRows,
                onToggleCompactRows = {
                    compactRows = !compactRows
                    filterStore.setCompactRows(compactRows)
                },
                onSortSelect = { index ->
                    if (selectedTab == 0) {
                        val chosen = SongSort.values()[index]
                        songSort = chosen
                        filterStore.setSongSort(chosen)
                    } else if (selectedTab == 1) {
                        val chosen = AlbumSort.values()[index]
                        albumSort = chosen
                        filterStore.setAlbumSort(chosen)
                    }
                }
            )
            LibraryFilterChips(selectedTab = selectedTab, onSelect = { selectedTab = it }, compactHeight = true, vertical = true)
        }
    }
    Column(modifier = Modifier.weight(1f).fillMaxHeight().then(if (searchActive) Modifier.imePadding() else Modifier)) {
        if (selectionMode) {
            SelectionActionBar(
                count = selectedIds.size,
                onClose = { exitSelectionMode() },
                onAddToPlaylist = bulkAddToPlaylist,
                onHide = bulkHide,
                onDelete = bulkDelete
            )
        } else if (!sideDock || searchActive) {
            LibraryHeader(
                searchActive = searchActive,
                onToggleSearch = {
                    searchActive = !searchActive
                    if (!searchActive) searchQuery = ""
                },
                onRescan = onRescan,
                onOpenFolderManager = { showFolderManager = true },
                compactHeight = compactHeight,
                summary = summaryText,
                sortOptions = headerSortOptions,
                sortSelectedIndex = headerSortSelected,
                compactRows = compactRows,
                onToggleCompactRows = {
                    compactRows = !compactRows
                    filterStore.setCompactRows(compactRows)
                },
                onSortSelect = { index ->
                    if (selectedTab == 0) {
                        val chosen = SongSort.values()[index]
                        songSort = chosen
                        filterStore.setSongSort(chosen)
                    } else if (selectedTab == 1) {
                        val chosen = AlbumSort.values()[index]
                        albumSort = chosen
                        filterStore.setAlbumSort(chosen)
                    }
                }
            )
        }

        if (!searchActive && selectedTab == 0 && showLibraryHint) {
            FeatureHintBanner(
                text = LIBRARY_HINT_TEXT,
                onDismiss = {
                    showLibraryHint = false
                    hintStore.markLibraryHintSeen()
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // Batch 834 — isi mengambil sisa tinggi; dock kategori menempel di bawah seperti panel pemutar.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (searchActive) {
                if (searchQuery.isBlank()) {
                    SearchHistoryView(
                        history = searchHistory,
                        onSelect = { q -> searchQuery = q },
                        onClear = {
                            searchHistoryStore.clear()
                            searchHistory = emptyList()
                        }
                    )
                } else {
                    SearchResultsView(
                        query = searchQuery,
                        songs = filteredSongs,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = onToggleFavorite,
                        onSongClick = { list, index ->
                            searchHistoryStore.record(searchQuery)
                            searchHistory = searchHistoryStore.getHistory()
                            onSongClick(list, index)
                        },
                        onGroupSelect = { name -> searchQuery = name },
                        onPlayNext = playNext,
                        onAddToQueue = addToQueue,
                        onAddToPlaylist = addToPlaylist,
                        onHideSong = hideSong,
                        currentSongId = currentSongId
                    )
                }
            } else {
            when {
                loading -> ShimmerList()
                songs.isEmpty() -> EmptyState(
                    title = "Belum ada musik",
                    subtitle = "Tambahkan file audio ke penyimpanan perangkat, lalu pindai ulang.",
                    actionLabel = "Pindai Ulang",
                    onAction = onRescan
                )
                selectedTab == 4 -> {
                    // Batch 400 — Optimasi Compose: badan besar LibraryScreen (banyak `var` state
                    // tak-terkait di scope yang sama — searchHistory, showFolderManager,
                    // songForBulkPlaylistDialog, undoBarKey, dst) memaksa SELURUH `when` block ini
                    // re-run tiap kali salah satu state itu berubah, termasuk cabang tab Favorit
                    // ini kalau sedang aktif — persis kelas bug identityRootBrush (Batch 392) /
                    // accent wash NowPlayingScreen (Batch 398), bedanya di sini objeknya List hasil
                    // filter, bukan Brush. `remember` dgn key `filteredSongs`+`favoriteIds` (2 input
                    // NYATA operasi filter ini) memastikan list favorit cuma dihitung ulang saat
                    // salah satunya benar-benar berubah, bukan tiap recomposition state tak-terkait.
                    val favoriteSongs = remember(filteredSongs, favoriteIds) {
                        filteredSongs.filter { favoriteIds.contains(it.id) }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (favoriteSongs.isEmpty()) {
                            EmptyState(
                                title = "Belum ada favorit",
                                subtitle = "Ketuk ikon hati pada lagu untuk menambahkannya ke sini."
                            )
                        } else {
                            SongListView(
                                songs = favoriteSongs,
                                favoriteIds = favoriteIds,
                                onFavoriteToggle = onToggleFavorite,
                                onSongClick = onSongClick,
                                onPlayNext = playNext,
                                onAddToQueue = addToQueue,
                                onAddToPlaylist = addToPlaylist,
                                onHideSong = hideSong,
                                onDeleteSong = deleteSong,
                                selectionMode = selectionMode,
                                selectedIds = selectedIds,
                                onToggleSelect = { id -> toggleSelect(id) },
                                onEnterSelectionMode = { id -> selectionMode = true; selectedIds = persistentSetOf(id) },
                                onSweepSelectRange = { ids -> selectionMode = true; selectedIds = ids.toPersistentSet() },
                                currentSongId = currentSongId
                            )
                        }
                        if (!selectionMode) {
                            FloatingActionButton(
                                onClick = { showFavoritePicker = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(20.dp)
                            ) {
                                Icon(Icons.Default.Favorite, contentDescription = "Tambah lagu ke favorit")
                            }
                        }
                    }
                }
                selectedTab == 5 -> PlaylistTabView(
                    allSongs = rawSongs,
                    playlists = playlists,
                    onSongClick = onSongClick,
                    onCreatePlaylist = { name -> onCreatePlaylist(name) },
                    onDeletePlaylist = onDeletePlaylist,
                    onRenamePlaylist = onRenamePlaylist,
                    onRemoveSongFromPlaylist = onRemoveSongFromPlaylist,
                    onMoveSongInPlaylist = onMoveSongInPlaylist,
                    onAddSongToPlaylist = onAddSongToPlaylist,
                    onInfoMessage = onInfoMessage,
                    currentSongId = currentSongId
                )
                selectedTab == 6 -> SmartPlaylistTabView(
                    // Same allSongs = rawSongs precedent as the manual Playlist tab right above
                    // (tab 5) — hidden/excluded-folder filtering is a Library-tab-only display
                    // concern, not applied to either playlist kind.
                    allSongs = rawSongs,
                    availableFolders = availableFolderNames.value,
                    availableGenres = availableGenreNames.value,
                    smartPlaylists = smartPlaylists,
                    ratingOf = { id -> ratingStore.getRating(id) },
                    onSongClick = onSongClick,
                    onCreate = onCreateSmartPlaylist,
                    onUpdate = onUpdateSmartPlaylist,
                    onDelete = onDeleteSmartPlaylist,
                    currentSongId = currentSongId
                )
                filteredSongs.isEmpty() -> EmptyState(
                    title = "Tidak ditemukan",
                    subtitle = "Coba kata kunci lain."
                )
                selectedTab == 0 -> SongListView(
                    songs = sortedSongs,
                    // Hasil pencarian = urutan relevansi (bukan huruf) -> tanpa pemisah.
                    sectionOf = when {
                        searchQuery.isNotBlank() -> null
                        songSort == SongSort.TITLE -> SECTION_BY_TITLE
                        songSort == SongSort.ARTIST -> SECTION_BY_ARTIST
                        songSort == SongSort.ALBUM -> SECTION_BY_ALBUM
                        else -> null
                    },
                    // Panggung sudah memuat Putar/Acak; baris di daftar hanya saat panggung tersembunyi.
                    showPlayRow = true,
                    recentSongs = recentSongs,
                    favoriteIds = favoriteIds,
                    onFavoriteToggle = onToggleFavorite,
                    onSongClick = onSongClick,
                    onPlayNext = playNext,
                    onAddToQueue = addToQueue,
                    onAddToPlaylist = addToPlaylist,
                    onHideSong = hideSong,
                    onDeleteSong = deleteSong,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    onToggleSelect = { id -> toggleSelect(id) },
                    onEnterSelectionMode = { id -> selectionMode = true; selectedIds = persistentSetOf(id) },
                    onSweepSelectRange = { ids -> selectionMode = true; selectedIds = ids.toPersistentSet() },
                    currentSongId = currentSongId
                )
                // Batch 775 — grid tanpa penangan urutan sendiri: baris "Urutkan" grid dibuang, urutan Album di ikon kepala.
                selectedTab == 1 -> AlbumGridView(
                    songs = filteredSongs,
                    onSongClick = onSongClick,
                    albumSort = albumSort
                )
                selectedTab == 2 -> GroupedListView(
                    songs = filteredSongs,
                    groupOf = { it.artist },
                    favoriteIds = favoriteIds,
                    onFavoriteToggle = onToggleFavorite,
                    onSongClick = onSongClick,
                    onPlayNext = playNext,
                    onAddToQueue = addToQueue,
                    onAddToPlaylist = addToPlaylist,
                    onHideSong = hideSong,
                    onDeleteSong = deleteSong,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    onToggleSelect = { id -> toggleSelect(id) },
                    onEnterSelectionMode = { id -> selectionMode = true; selectedIds = persistentSetOf(id) },
                    onSweepSelectRange = { ids -> selectionMode = true; selectedIds = ids.toPersistentSet() },
                    currentSongId = currentSongId
                )
                else -> GroupedListView(
                    songs = filteredSongs,
                    groupOf = { it.folderName },
                    leadingIcon = Icons.Default.Folder,
                    favoriteIds = favoriteIds,
                    onFavoriteToggle = onToggleFavorite,
                    onSongClick = onSongClick,
                    onPlayNext = playNext,
                    onAddToQueue = addToQueue,
                    onAddToPlaylist = addToPlaylist,
                    onHideSong = hideSong,
                    onDeleteSong = deleteSong,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    onToggleSelect = { id -> toggleSelect(id) },
                    onEnterSelectionMode = { id -> selectionMode = true; selectedIds = persistentSetOf(id) },
                    onSweepSelectRange = { ids -> selectionMode = true; selectedIds = ids.toPersistentSet() },
                    currentSongId = currentSongId
                )
            }
            }
        }

        // Area jempol: kolom cari (atau pintunya) berada di bawah daftar, di atas keyboard.
        if (searchActive) {
            LibrarySearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = { searchActive = false; searchQuery = "" },
                autoFocus = focusSearch,
                onAutoFocused = { focusSearch = false }
            )
        } else if (!selectionMode && !compactHeight) {
            LibraryThumbSearchButton(onClick = { searchActive = true; focusSearch = true })
        }

        if (!searchActive && !sideDock) {
            LibraryFilterChips(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it },
                compactHeight = compactHeight
            )
        }
    }
    }
    }

    val pendingSong = songForPlaylistDialog
    if (showFavoritePicker) {
        SongPickerSheet(
            title = "Tambah ke Favorit",
            allSongs = rawSongs,
            alreadyAddedIds = favoriteIds,
            onConfirm = { ids ->
                ids.forEach { onToggleFavorite(it) }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onInfoMessage(if (ids.size == 1) "1 lagu ditambahkan ke favorit" else "${ids.size} lagu ditambahkan ke favorit")
            },
            onDismiss = { showFavoritePicker = false }
        )
    }
    if (pendingSong != null) {
        AddToPlaylistDialog(
            song = pendingSong,
            playlists = playlists,
            onAddToExisting = { playlist ->
                val added = onAddSongToPlaylist(playlist.id, pendingSong.id)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onInfoMessage(
                    if (added) "Ditambahkan ke \"${playlist.name}\"" else "Sudah ada di \"${playlist.name}\""
                )
                songForPlaylistDialog = null
            },
            onCreateAndAdd = { name ->
                val playlist = onCreatePlaylist(name)
                onAddSongToPlaylist(playlist.id, pendingSong.id)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onInfoMessage("Dibuat & ditambahkan ke \"${playlist.name}\"")
                songForPlaylistDialog = null
            },
            onDismiss = { songForPlaylistDialog = null }
        )
    }

    if (songForBulkPlaylistDialog && selectedIds.isNotEmpty()) {
        val firstSong = rawSongs.firstOrNull { selectedIds.contains(it.id) }
        if (firstSong != null) {
            AddToPlaylistDialog(
                song = firstSong,
                playlists = playlists,
                onAddToExisting = { playlist ->
                    selectedIds.forEach { id -> onAddSongToPlaylist(playlist.id, id) }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onInfoMessage("Ditambahkan ke \"${playlist.name}\"")
                    songForBulkPlaylistDialog = false
                    exitSelectionMode()
                },
                onCreateAndAdd = { name ->
                    val playlist = onCreatePlaylist(name)
                    selectedIds.forEach { id -> onAddSongToPlaylist(playlist.id, id) }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onInfoMessage("Dibuat & ditambahkan ke \"${playlist.name}\"")
                    songForBulkPlaylistDialog = false
                    exitSelectionMode()
                },
                onDismiss = { songForBulkPlaylistDialog = false }
            )
        }
    }

    if (songsPendingDelete.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { songsPendingDelete = emptyList() },
            title = { Text("Hapus dari Perangkat?") },
            text = {
                Text(
                    if (songsPendingDelete.size == 1)
                        "\"${songsPendingDelete.first().title}\" akan dihapus permanen dari penyimpanan HP. Aksi ini tidak bisa dibatalkan."
                    else
                        "${songsPendingDelete.size} lagu akan dihapus permanen dari penyimpanan HP. Aksi ini tidak bisa dibatalkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSongs(songsPendingDelete)
                    songsPendingDelete = emptyList()
                    exitSelectionMode()
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { songsPendingDelete = emptyList() }) { Text("Batal") }
            }
        )
    }

    if (undoHideIds.isNotEmpty()) {
        LaunchedEffect(undoBarKey) {
            kotlinx.coroutines.delay(4000)
            undoHideIds = emptyList()
        }
        Box(modifier = Modifier.fillMaxSize()) {
            val isTactile = isTactileTheme()
            // Batch 59 — same Tactile-only gap pattern fixed elsewhere this batch: Skeu fell
            // into the Apple-else flat-Surface branch here.
            val isSkeu = isSkeuTheme()
            // Batch 301 — user melaporkan tab Library masih flat total. Grep `isPanelTheme` di
            // seluruh app nemuin ini SATU-SATUNYA titik yang belum ikut fix Batch 300 (di luar 2
            // gesture badge NowPlayingScreen — transient overlay, di luar scope laporan tab):
            // cabang isTactile/isSkeu sendiri tapi Liquid Glass jatuh ke else generik (Modifier
            // polos + Surface warna solid opaque). Pola identik ContinueListeningCard/
            // StatSectionCard Batch 300 — isLiquidGlass -> .frostedGlass(), Surface color jadi
            // Transparent lewat isPanelTheme di bawah.
            val isLiquidGlass = isLiquidGlassTheme()
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth()
                    .then(
                        when {
                            isTactile -> Modifier.tactileEmboss(shape = themedPanelShape(), elevation = 10.dp)
                            isSkeu -> Modifier.skeuEmboss(shape = themedPanelShape(), elevation = 10.dp)
                            isLiquidGlass -> Modifier.frostedGlass()
                            // Batch 552 — Apple/Calm Retro/Aurora: kedalaman Neumorphism Boomly
                            // (`neuSurface()`), Surface selalu transparan.
                            else -> Modifier.neuSurface(shape = themedPanelShape(), elevation = 10.dp)
                        }
                    ),
                shape = themedPanelShape(),
                color = Color.Transparent,
                // Batch 48/49 lesson: don't rely on Surface's own contentColor-from-color
                // fallback when color is Transparent — set it explicitly so this never
                // regresses into invisible text like the LockScreen bug did.
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (undoHideIds.size == 1) "1 lagu disembunyikan" else "${undoHideIds.size} lagu disembunyikan",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = undoHide) { Text("Urungkan") }
                }
            }
        }
    }

    if (showFolderManager) {
        val addFolderLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri -> if (uri != null) onAddCustomFolder(uri) }

        FolderManagerSheet(
            folders = folderSummaries.value,
            hiddenSongs = hiddenSongsList.value,
            customFolders = customFolders,
            onDismiss = { showFolderManager = false },
            onToggleFolder = { path, excluded ->
                filterStore.setFolderExcluded(path, excluded)
                filterVersion++
            },
            onUnhideSong = { songId ->
                filterStore.setSongHidden(songId, false)
                filterVersion++
            },
            onAddCustomFolder = { addFolderLauncher.launch(null) },
            onRemoveCustomFolder = onRemoveCustomFolder
        )
    }

}

@Composable
private fun SelectionActionBar(
    count: Int,
    onClose: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit
) {
    // Batch 272 — count BISA 0 sekarang (selectionMode tidak lagi auto-exit saat kosong,
    // lihat toggleSelect()). Aksi massal (Playlist/Hide/Hapus) DISABLE saat count==0 — bukan
    // cuma kosmetik, mencegah bulkHide()/bulkDelete() beneran jalan atas 0 lagu (mis.
    // songsPendingDelete jadi list kosong, berpotensi munculkan dialog konfirmasi "hapus 0
    // lagu" yang aneh). Tombol Close (`onClose`) TETAP SELALU aktif — itu satu-satunya jalan
    // keluar yang sah sekarang, harus tetap bisa dipakai kapan saja.
    val hasSelection = count > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = "Batal")
        }
        Text(
            "$count dipilih",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onAddToPlaylist, enabled = hasSelection) {
            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Tambah ke Playlist")
        }
        IconButton(onClick = onHide, enabled = hasSelection) {
            Icon(Icons.Default.VisibilityOff, contentDescription = "Sembunyikan")
        }
        IconButton(onClick = onDelete, enabled = hasSelection) {
            Icon(Icons.Default.DeleteForever, contentDescription = "Hapus dari Perangkat", tint = MaterialTheme.colorScheme.error)
        }
    }
}
