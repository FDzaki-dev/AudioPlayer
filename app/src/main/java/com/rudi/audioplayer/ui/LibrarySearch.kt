package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.rudi.audioplayer.ui.theme.themedControlShape
import com.rudi.audioplayer.ui.theme.themedPanelShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Done
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.rudi.audioplayer.ui.theme.isLiquidGlassTheme
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.neuRowTile
import com.rudi.audioplayer.ui.theme.LocalIsDarkTheme
import com.rudi.audioplayer.ui.theme.SkeuAccentLight
import com.rudi.audioplayer.ui.theme.SkeuGilt
import com.rudi.audioplayer.ui.theme.Radius
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.data.Song
import kotlinx.collections.immutable.ImmutableSet

// Batch 518 — Wave 2 T8b (MOVE-ONLY): LibraryHeader/LibrarySearchField/LibraryFilterChips/SearchHistoryView/
// SearchSectionLabel/SearchResultsView + 2 val label tab dipindah dari LibraryScreen.kt. Badan identik
// karakter-per-karakter; satu-satunya beda = `private` -> `internal` pada 5 fungsi yang dipanggil dari
// LibraryScreen() (SearchSectionLabel + 2 val tetap private: hanya dipakai di file ini). Lihat CHANGELOG Batch 518.

@Composable
internal fun LibraryHeader(
    searchActive: Boolean,
    onToggleSearch: () -> Unit,
    onRescan: () -> Unit,
    onOpenFolderManager: () -> Unit,
    // Batch 635 — layar pendek (landscape HP, tinggi < 480dp): ringkasan + padding atas/bawah dibuang supaya daftar
    // mendapat ruang (screen recording 360291: daftar hanya ±1 baris). Default false = tampilan potret.
    compactHeight: Boolean = false,
    // Batch 775 — ringkasan pustaka ("1.248 lagu · 86 album · 54 artis"); kosong = baris ditahan agar tinggi tak melompat.
    summary: String = "",
    // Batch 775 — pilihan urutan tab aktif (Lagu/Album); kosong = tanpa ikon urutan. Menggantikan baris "Urutkan" sendiri.
    sortOptions: List<String> = emptyList(),
    sortSelectedIndex: Int = 0,
    onSortSelect: (Int) -> Unit = {},
    compactRows: Boolean = false,
    onToggleCompactRows: () -> Unit = {}
) {
    // Batch 775 — judul besar (pola `PlaylistHeroLayout` Batch 774: turunan `titleLarge` tema agar keluarga huruf tak berubah).
    val baseTitle = MaterialTheme.typography.titleLarge
    val titleStyle = remember(baseTitle, compactHeight) {
        if (compactHeight) baseTitle
        else baseTitle.copy(
            fontSize = LibraryLayout.TITLE_SP.sp,
            lineHeight = LibraryLayout.TITLE_LINE_SP.sp,
            letterSpacing = LibraryLayout.TITLE_TRACKING_SP.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
    val baseSummary = MaterialTheme.typography.bodySmall
    val summaryStyle = remember(baseSummary) {
        baseSummary.copy(fontSize = LibraryLayout.SUMMARY_SP.sp, lineHeight = LibraryLayout.SUMMARY_LINE_SP.sp)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = LibraryLayout.EDGE_DP.dp,
                end = 8.dp,
                top = (if (compactHeight) LibraryLayout.HEADER_TOP_COMPACT_DP else LibraryLayout.HEADER_TOP_DP).dp,
                bottom = (if (compactHeight) 0 else LibraryLayout.HEADER_BOTTOM_DP).dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (LocalTitleDocked.current) Spacer(modifier = Modifier.weight(1f))
        else Column(modifier = Modifier.weight(1f)) {
            Text(
                "Musik Saya",
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!compactHeight) {
                Spacer(modifier = Modifier.height(LibraryLayout.TITLE_SUMMARY_GAP_DP.dp))
                Text(
                    summary.ifEmpty { " " },
                    style = summaryStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onToggleSearch) {
            Icon(
                if (searchActive) Icons.Default.Close else Icons.Default.Search,
                contentDescription = "Cari"
            )
        }
        if (sortOptions.isNotEmpty()) {
            LibrarySortMenuButton(options = sortOptions, selectedIndex = sortSelectedIndex, onSelect = onSortSelect)
        }
        LibraryOverflowMenuButton(
            onOpenFolderManager = onOpenFolderManager,
            onRescan = onRescan,
            compactRows = compactRows,
            onToggleCompactRows = onToggleCompactRows
        )
    }
}

/** Batch 775 — ikon urutan di kepala (menu radio; pilihan aktif bertanda centang); label a11y memuat urutan aktif. */
@Composable
private fun LibrarySortMenuButton(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // Menu dibungkus `Box` sebesar tombol supaya popup berjangkar ke tombol, bukan ke seluruh baris (pelajaran Batch 726).
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.SwapVert,
                contentDescription = "Urutkan: ${options.getOrElse(selectedIndex) { "" }}"
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    trailingIcon = if (index == selectedIndex) {
                        { Icon(Icons.Default.Check, contentDescription = "Dipilih") }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

/** Batch 775 — menu opsi pustaka: "Kelola folder" + "Pindai ulang" (aksi jarang; dulu dua ikon permanen di kepala). */
@Composable
private fun LibraryOverflowMenuButton(
    onOpenFolderManager: () -> Unit,
    onRescan: () -> Unit,
    compactRows: Boolean,
    onToggleCompactRows: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Opsi pustaka")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Mode padat") },
                trailingIcon = { if (compactRows) Icon(Icons.Default.Check, contentDescription = "Aktif") },
                onClick = {
                    expanded = false
                    onToggleCompactRows()
                }
            )
            DropdownMenuItem(
                text = { Text("Kelola folder") },
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenFolderManager()
                }
            )
            DropdownMenuItem(
                text = { Text("Pindai ulang") },
                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                onClick = {
                    expanded = false
                    onRescan()
                }
            )
        }
    }
}

@Composable
internal fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    autoFocus: Boolean = false,
    onAutoFocused: () -> Unit = {}
) {
    // Fokus hanya bila dibuka lewat tombol bawah; pemulihan layar tidak memunculkan keyboard sendiri.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
            onAutoFocused()
        }
    }
    // Batch 36: field ini sebelumnya tidak set ImeAction sama sekali — hasil pencarian sudah
    // live/reaktif per keystroke, tapi tombol "Selesai/Cari" di keyboard tidak melakukan
    // apa-apa, jadi satu-satunya cara nutup keyboard adalah tombol back atau tap di luar field.
    // ImeAction.Search + hide() di sini murni soal menutup keyboard supaya hasil pencarian
    // kelihatan penuh — tidak mengubah logika pencarian itu sendiri.
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .focusRequester(focusRequester),
        singleLine = true,
        placeholder = { Text("Cari judul atau artis...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Tutup pencarian")
            }
        },
        shape = themedControlShape(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() })
    )
}

// Batch 413: LibraryFilterChips menerima `selectedTab: Int` sebagai parameter yang dibaca
// langsung di badan fungsi (`selectedTab in 3..6`, `selectedTab == index`) — artinya SELURUH
// badan composable ini re-run tiap kali user ganti tab, termasuk 2 `listOf(...)` literal di
// bawah yang isinya TETAP SAMA (bukan turunan dari `selectedTab`/parameter apa pun). Sebelum
// batch ini keduanya dideklarasi ulang (alokasi List + array baru) di badan fungsi tiap
// recomposition; dipindah jadi top-level val (pola sama `LRC_LINE_REGEX` di
// `ui/lyrics/LyricsView.kt`/`fileStampFormat` `RingtoneEncoder.kt`) supaya dialokasikan SEKALI
// per proses, bukan sekali per tab switch. Zero behavior change — isi, urutan, dan index yang
// dipakai (`LIBRARY_MORE_TAB_LABELS[selectedTab - 3]`) identik persis dengan sebelumnya.
private val LIBRARY_PRIMARY_TAB_LABELS = listOf("Lagu", "Album", "Artis")
private val LIBRARY_MORE_TAB_LABELS = listOf("Folder", "Favorit", "Playlist", "Otomatis") // indices 3, 4, 5, 6

// Batch 565 — chip filter Neumorphism ikut sistem anggur/ruby/gilt (dulu datar: `primary` polos vs `surface` polos, tanpa
// depth sama sekali). Neumorphism: chip = tile timbul `neuRowTile` (permukaan anggur-arang + wash anggur + hairline gilt;
// bevel + bayangan jatuh), TERPILIH = sumur cekung + wash menguat (`pressed = active = selected`, pola tab aktif), label
// terpilih = gilt (gelap) / burgundy tua (terang) — kontras dihitung offline >= 4.5:1 (terburuk 8.7:1 gelap / 4.6:1
// terang; wash maksimum, uji sensitivitas latar 15% lebih gelap utk sumur); bentuk persegi membulat 10dp (bukan
// pil) sesuai identitas Batch 563. Tema lain: `clip + background` PERSIS seperti sebelumnya (0 perubahan).
@Composable
private fun Modifier.libraryChipSurface(selected: Boolean, chipRadius: Dp): Modifier =
    if (isSkeuTheme()) {
        this.neuRowTile(
            shape = themedControlShape(),
            elevation = 3.dp,
            pressed = selected,
            active = selected
        )
    } else {
        this
            .clip(themedControlShape())
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
    }

@Composable
private fun libraryChipLabelColor(selected: Boolean): Color = when {
    selected && isSkeuTheme() -> if (LocalIsDarkTheme.current) SkeuGilt else SkeuAccentLight
    selected -> MaterialTheme.colorScheme.onPrimary
    else -> MaterialTheme.colorScheme.onSurface
}

@Composable
internal fun LibraryFilterChips(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    // Batch 635 — layar pendek: jarak vertikal baris chip dipersempit. Batch 775 — parameter `trailing` (baris "Urutkan" sejajar
    // chip pada layar pendek) dibuang: urutan kini ikon di kepala untuk SEMUA tinggi layar.
    compactHeight: Boolean = false,
    // HP landscape: dock berdiri di kiri daftar agar tinggi daftar tak terpakai.
    vertical: Boolean = false
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreSelected = selectedTab in 3..6
    val moreChipLabel = if (moreSelected) LIBRARY_MORE_TAB_LABELS[selectedTab - 3] else "Lainnya"
    // Batch 287 — Liquid Glass fase 3 sisa langkah: audit pill/chip lebar. Chip filter tab ini
    // (lebar≠tinggi, teks pendek dgn padding, BUKAN tombol persegi/lingkaran) genuinely pill
    // secara visual tapi radius-nya `Radius.xxl` (20dp FIXED) — cuma KEBETULAN terlihat pill
    // di ukuran teks pendek ini, bukan stadium sungguhan yg auto-adaptif ke tinggi berapa pun
    // (`Radius.liquidPill`=999dp dijamin selalu stadium PENUH apa pun metrik font/padding live
    // di device, `xxl` fixed bisa saja tidak pas kalau line-height berbeda). SENGAJA opt-in
    // per-identitas (`isLiquidGlassTheme()`, pola sama seluruh redesign ini) — tema lain TETAP
    // `Radius.xxl` seperti sebelumnya, 0 perubahan visual buat mereka.
    val chipRadius = if (isLiquidGlassTheme()) Radius.liquidPill else Radius.xxl

    // Batch 834 — dock kategori seragam dengan NowPlayingDock: di bawah daftar, slot sama lebar, ikon + label.
    val onSurface = MaterialTheme.colorScheme.onSurface
    // Batch 840 — sudut konsentris: radius tile 10dp + padding 8dp (ruang untuk dinding ubin 6dp).
    val dockShape = themedPanelShape()
    val dockModifier = Modifier
        .clip(dockShape)
        .background(onSurface.copy(alpha = 0.06f))
        .border(1.dp, onSurface.copy(alpha = 0.12f), dockShape)
        .padding(8.dp)
    val items: @Composable (Modifier) -> Unit = { slot ->
            LIBRARY_PRIMARY_TAB_LABELS.forEachIndexed { index, label ->
                val selected = selectedTab == index
                Column(
                    modifier = Modifier
                        .then(slot)
                        .heightIn(min = 48.dp)
                        .libraryChipSurface(selected, chipRadius)
                        // Batch 751 — `selectable(Role.Tab)`: pembaca layar mengumumkan "dipilih"/"tidak dipilih".
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(horizontal = 4.dp, vertical = LibraryRowMetrics.CHIP_PADDING_V_DP.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val tint = libraryChipLabelColor(selected)
                    if (!compactHeight) {
                        val icon = if (selected) Icons.Default.Done else DOCK_ICONS[index]
                        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall, color = tint, textAlign = TextAlign.Center)
                }
            }
            Box(slot) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .libraryChipSurface(moreSelected, chipRadius)
                        // Batch 751 — slot "Lainnya" membuka menu: tombol + status "Dipilih" saat salah satu isinya aktif.
                        .semantics { if (moreSelected) stateDescription = "Dipilih" }
                        .clickable(onClickLabel = "Buka tab lainnya", role = Role.Button) { showMoreMenu = true }
                        .padding(horizontal = 4.dp, vertical = LibraryRowMetrics.CHIP_PADDING_V_DP.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val tint = libraryChipLabelColor(moreSelected)
                    if (!compactHeight) {
                        val icon = if (moreSelected) Icons.Default.Done else Icons.Default.ExpandMore
                        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
                    }
                    Text(moreChipLabel, style = MaterialTheme.typography.labelSmall, color = tint, textAlign = TextAlign.Center)
                }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    LIBRARY_MORE_TAB_LABELS.forEachIndexed { offset, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                onSelect(3 + offset)
                                showMoreMenu = false
                            }
                        )
                    }
                }
            }
    }
    if (vertical) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().then(dockModifier),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) { items(Modifier.fillMaxWidth()) }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = LibraryLayout.EDGE_DP.dp,
                    vertical = (if (compactHeight) LibraryLayout.CHIP_ROW_V_COMPACT_DP else LibraryLayout.CHIP_ROW_V_DP).dp
                )
                .then(dockModifier),
            horizontalArrangement = Arrangement.spacedBy(LibraryLayout.CHIP_GAP_DP.dp)
        ) { items(Modifier.weight(1f)) }
    }
}

private val DOCK_ICONS = listOf(Icons.Default.MusicNote, Icons.Default.Album, Icons.Default.Person)

@Composable
internal fun SearchHistoryView(
    history: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit
) {
    if (history.isEmpty()) {
        EmptyState(
            title = "Cari lagu, album, atau artis",
            subtitle = "Riwayat pencarian kamu akan muncul di sini."
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Pencarian Terbaru",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onClear) { Text("Hapus") }
        }
        LazyColumn {
            items(history, key = { it }) { query ->
                ListItem(
                    headlineContent = { Text(query) },
                    leadingContent = { Icon(Icons.Default.History, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .animateItem()
                        .clickable(onClickLabel = "Cari ulang", role = Role.Button) { onSelect(query) }
                        .padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

/** Search results grouped by type — Artis / Album / Lagu — like big-name music apps, instead of one flat list. */
@Composable
internal fun SearchResultsView(
    query: String,
    songs: List<Song>,
    favoriteIds: ImmutableSet<Long>,
    onToggleFavorite: (Long) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onGroupSelect: (String) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onHideSong: (Song) -> Unit,
    currentSongId: Long? = null
) {
    val matchedSongs = remember(songs, query) {
        songs.filter {
            it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
        }
    }
    val matchedArtists = remember(songs, query) {
        songs.map { it.artist }.distinct()
            .filter { it.isNotBlank() && it.contains(query, ignoreCase = true) }
            .sorted()
            .take(6)
    }
    val matchedAlbums = remember(songs, query) {
        songs.map { it.album }.distinct()
            .filter { it.isNotBlank() && it.contains(query, ignoreCase = true) }
            .sorted()
            .take(6)
    }

    if (matchedSongs.isEmpty() && matchedArtists.isEmpty() && matchedAlbums.isEmpty()) {
        EmptyState(title = "Tidak ditemukan", subtitle = "Coba kata kunci lain.")
        return
    }

    LazyColumn {
        if (matchedArtists.isNotEmpty()) {
            item { SearchSectionLabel("Artis") }
            items(matchedArtists, key = { it }) { artist ->
                ListItem(
                    headlineContent = {
                        Text(artist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingContent = { Icon(Icons.Default.Person, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .animateItem()
                        .clickable(onClickLabel = "Buka artis", role = Role.Button) { onGroupSelect(artist) }
                        .padding(horizontal = 20.dp)
                )
            }
        }
        if (matchedAlbums.isNotEmpty()) {
            item { SearchSectionLabel("Album") }
            items(matchedAlbums, key = { it }) { album ->
                ListItem(
                    headlineContent = {
                        Text(album, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingContent = { Icon(Icons.Default.Album, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .animateItem()
                        .clickable(onClickLabel = "Buka album", role = Role.Button) { onGroupSelect(album) }
                        .padding(horizontal = 20.dp)
                )
            }
        }
        if (matchedSongs.isNotEmpty()) {
            item { SearchSectionLabel("Lagu") }
            itemsIndexed(matchedSongs, key = { _, song -> song.id }) { index, song ->
                SongRow(
                    song = song,
                    isFavorite = favoriteIds.contains(song.id),
                    onFavoriteToggle = { onToggleFavorite(song.id) },
                    onClick = { onSongClick(matchedSongs, index) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onHideSong = { onHideSong(song) },
                    isPlaying = song.id == currentSongId
                )
                // Batch 558 — divider dibuang (baris = tile berkedalaman, Batch 557).
            }
        }
    }
}

/** Pintu cari di area jempol (tepat di atas dock kategori). Ikon cari di kepala tetap ada. */
@Composable
internal fun LibraryThumbSearchButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LibraryLayout.EDGE_DP.dp, vertical = 4.dp)
            .libraryGlassTile(shape = themedControlShape(), onClickLabel = "Cari lagu", onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text("Cari lagu atau artis", style = MaterialTheme.typography.bodyMedium)
    }
}
