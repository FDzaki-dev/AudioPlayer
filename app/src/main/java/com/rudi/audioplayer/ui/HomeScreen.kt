package com.rudi.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.data.LibraryFilterStore
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.data.VaultStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.rudi.audioplayer.ui.theme.tactileEmboss
import com.rudi.audioplayer.ui.theme.skeuEmboss
import com.rudi.audioplayer.ui.theme.isTactileTheme
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isLiquidGlassTheme
import com.rudi.audioplayer.ui.theme.neuSurface
import com.rudi.audioplayer.ui.theme.neuCastOnly
import com.rudi.audioplayer.ui.theme.neuArtFillet
import com.rudi.audioplayer.ui.theme.frostedGlass
import com.rudi.audioplayer.ui.theme.Radius
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior
import kotlinx.collections.immutable.ImmutableSet
import java.util.Calendar
import kotlin.math.roundToInt

// Batch 755 — ritme tata letak Beranda. Dulu judul seksi menempel pada baris artis seksi di atasnya (12dp) dan judul seksi
// memakai gaya SAMA dengan judul kartu (titleMedium) sehingga hierarki rata; kini judul seksi 20sp > judul kartu 14sp >
// artis 12sp, dan jarak antar-seksi dilonggarkan.
//
// Batch 772 [user: "refactor tab beranda agar sama lega nya dengan app Spotify"] — nilai ritme dipindah ke `HomeLayout` (HomeModels.kt,
// dites JVM) dan dilonggarkan: jarak seksi 22 -> 32dp, judul seksi -> kartu 10 -> 14dp, jarak antar-kartu 14 -> 12dp (kartu lebih
// besar sehingga 2,3 kartu terlihat), ukuran kartu 120dp tetap -> mengikuti lebar layar (132..176dp). Isi/urutan seksi tak berubah.
//
// Batch 773 [user: `SpotifyHomeScreen.kt` + "Adaptasi panduan konfigurasi beranda ini!!"] — struktur panduan diadopsi: baris pil filter
// (`HomeFilter`), grid pintasan 2 kolom (maks 6 ubin, ketuk = putar seksi dari lagu pertama lewat callback seksi yang sama), jari-jari
// sampul kartu 8dp, judul seksi 20sp > judul kartu 13sp > artis 12sp. Ritme seksi/tepi Batch 772 tetap.
private val EDGE = HomeLayout.EDGE_DP.dp
private val SECTION_SPACING = HomeLayout.SECTION_SPACING_DP.dp
private val SECTION_HEADER_GAP = HomeLayout.SECTION_HEADER_GAP_DP.dp
private val CARD_GAP = HomeLayout.CARD_GAP_DP.dp
/** Keterangan kartu sejajar sisi lurus sampul yang bersudut lengkung. */
private val CARD_CONTOUR_INSET = 6.dp

/** Ukuran kartu lagu Beranda menurut lebar layar (lihat [HomeLayout.cardSizeDp]); berubah hanya saat konfigurasi berubah. */
@Composable
private fun rememberHomeCardSize(): Dp {
    val widthDp = LocalWindowInfo.current.containerDpSize.width.value.roundToInt()
    return remember(widthDp) { HomeLayout.cardSizeDp(widthDp).dp }
}

/** Sampul kartu lagu + kerangka memuat: jari-jari 8dp panduan Spotify (Batch 773; dulu `Radius.xxl` 20dp). Satu instans bersama. */
private val ART_SHAPE = RoundedCornerShape(HomeLayout.ART_RADIUS_DP.dp)

/** Judul seksi: bobot/tracking milik identitas tema (titleLarge), ukurannya 20sp (panduan Spotify; Batch 772: 22sp). */
@Composable
private fun sectionTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleLarge
    return remember(base) { base.copy(fontSize = 20.sp, lineHeight = 26.sp) }
}

/** Judul kartu lagu: bobot identitas tema (titleMedium), ukuran 13sp (panduan Spotify) agar judul seksi jelas lebih besar. */
@Composable
private fun cardTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleMedium
    return remember(base) { base.copy(fontSize = 13.sp, lineHeight = 18.sp) }
}

/** Artis kartu lagu: 12sp, warna sekunder diberikan pemanggil. */
@Composable
private fun cardArtistStyle(): TextStyle {
    val base = MaterialTheme.typography.bodySmall
    return remember(base) { base.copy(fontSize = 12.sp, lineHeight = 16.sp) }
}

/** Label pil filter 13sp (panduan Spotify); bobot dipilih per status terpilih oleh pemanggil. */
@Composable
private fun filterPillStyle(): TextStyle {
    val base = MaterialTheme.typography.bodySmall
    return remember(base) { base.copy(fontSize = 13.sp, lineHeight = 18.sp) }
}

/** Judul ubin pintasan 12sp tebal (panduan Spotify), maks 2 baris. */
@Composable
private fun shortcutTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleMedium
    return remember(base) { base.copy(fontSize = 12.sp, lineHeight = 16.sp) }
}

/** Satu ubin pintasan = satu seksi berisi (judul + daftar lagunya); [expandQueue] meniru jalur klik seksi aslinya (Batch 743). */
private class HomeShortcut(val title: String, val songs: List<Song>, val expandQueue: Boolean)

/** Kandidat pintasan berurutan prioritas (Favorit, Baru Diputar, Paling Sering, Baru Ditambahkan, Mix, Kilas Balik) -> dipangkas genap maks 6. */
private fun buildHomeShortcuts(
    favorites: List<Song>,
    recent: List<Song>,
    mostPlayed: List<Song>,
    added: List<Song>,
    artistMix: Pair<String, List<Song>>?,
    flashback: Pair<String, List<Song>>?
): List<HomeShortcut> {
    val all = buildList {
        if (favorites.isNotEmpty()) add(HomeShortcut("Favorit", favorites, expandQueue = false))
        if (recent.isNotEmpty()) add(HomeShortcut("Baru Diputar", recent, expandQueue = true))
        if (mostPlayed.isNotEmpty()) add(HomeShortcut("Paling Sering Diputar", mostPlayed, expandQueue = true))
        if (added.isNotEmpty()) add(HomeShortcut("Baru Ditambahkan", added, expandQueue = true))
        artistMix?.let { (name, list) -> if (list.isNotEmpty()) add(HomeShortcut("Mix: $name", list, expandQueue = true)) }
        flashback?.let { (label, list) -> if (list.isNotEmpty()) add(HomeShortcut("Kilas Balik: $label", list, expandQueue = true)) }
    }
    return all.take(shortcutTileCount(all.size))
}

@Composable
fun HomeScreen(
    rawSongs: List<Song>,
    loading: Boolean,
    favoriteIds: ImmutableSet<Long>,
    onSongClick: (List<Song>, Int) -> Unit,
    // Batch 743 — seksi OTOMATIS (bukan playlist buatan): (isi seksi, indeks, pustaka tersaring) -> antrean diperluas.
    onSectionSongClick: (List<Song>, Int, List<Song>) -> Unit,
    resumePreview: (List<Song>) -> Song?,
    onResumeClick: (List<Song>) -> Unit,
    recentSongsProvider: (List<Song>) -> List<Song>,
    mostPlayedProvider: (List<Song>) -> List<Song>,
    topArtistMixProvider: (List<Song>) -> Pair<String, List<Song>>?,
    flashbackProvider: (List<Song>) -> Pair<String, List<Song>>?,
    statsVersion: Int,
    onShuffleAll: (List<Song>) -> Unit,
    onOpenStats: () -> Unit,
    onOpenEqualizer: () -> Unit,
    // Batch 755 — id lagu yang sedang termuat di pemutar (mini player); kartu "Lanjutkan" disembunyikan bila lagu yang sama.
    currentSongId: Long? = null
) {
    val context = LocalContext.current
    // Batch 788 — AKAR jank pindah tab: seluruh turunan Beranda (filter sembunyi + vault, Favorit, 15 terbaru, 4 provider statistik,
    // Lanjutkan) dulu dihitung sinkron di Main tiap masuk tab. Kini di Dispatchers.Default; saat kunci berubah nilai lama tetap
    // tampil sampai hasil baru siap (tanpa kilatan). Roadmap #14 — lagu vault tetap dikeluarkan (VaultStore.apply = no-op bila kosong).
    val computed by produceState<HomeSections?>(initialValue = null, rawSongs, favoriteIds, statsVersion) {
        value = withContext(Dispatchers.Default) {
            computeHomeSections(
                visibleSongs = VaultStore(context).apply(LibraryFilterStore(context).apply(rawSongs)),
                favoriteIds = favoriteIds,
                resumePreview = resumePreview,
                recentSongs = recentSongsProvider,
                mostPlayed = mostPlayedProvider,
                topArtistMix = topArtistMixProvider,
                flashback = flashbackProvider
            )
        }
    }
    val ready = computed != null
    val sections = computed ?: emptyHomeSections()
    val songs = sections.songs
    val continueSong = sections.continueSong
    val favoriteSongs = sections.favoriteSongs
    val recentlyAdded = sections.recentlyAdded
    val recentlyPlayed = sections.recentlyPlayed
    val mostPlayed = sections.mostPlayed
    val artistMix = sections.artistMix
    val flashback = sections.flashback

    // Batch 773 — filter pil: kunci disimpan lintas rotasi/process recreation; filter yang seksinya kosong jatuh ke ALL.
    var selectedFilterKey by rememberSaveable { mutableStateOf(HomeFilter.ALL.key) }
    val availableFilters = remember(favoriteSongs, recentlyPlayed, mostPlayed, recentlyAdded) {
        availableHomeFilters(favoriteSongs.isNotEmpty(), recentlyPlayed.isNotEmpty(), mostPlayed.isNotEmpty(), recentlyAdded.isNotEmpty())
    }
    val filter = effectiveHomeFilter(HomeFilter.fromKey(selectedFilterKey), availableFilters)
    val shortcutTiles = remember(favoriteSongs, recentlyPlayed, mostPlayed, recentlyAdded, artistMix, flashback) {
        buildHomeShortcuts(favoriteSongs, recentlyPlayed, mostPlayed, recentlyAdded, artistMix, flashback)
    }

    val titleDocked = LocalTitleDocked.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Batch 367 — PENDING_IosFlingBehavior.md item 1/14: kurva fling ala iOS (rubber-band
        // overscroll-nya sendiri sudah app-wide lewat LocalOverscrollFactory, Theme.kt, tidak
        // perlu disentuh di sini). Lihat IosScrollPhysics.kt.
        flingBehavior = rememberIosFlingBehavior()
    ) {
        if (!titleDocked) item(key = "home_greeting", contentType = "greeting") {
            HomeGreeting(
                showShuffleAll = songs.isNotEmpty(),
                onShuffleAll = { onShuffleAll(songs) }
            )
        }

        if (shouldShowFilterRow(availableFilters)) {
            item(key = "home_filters", contentType = "filters") {
                HomeFilterRow(
                    filters = availableFilters,
                    selected = filter,
                    onSelect = { selectedFilterKey = it.key }
                )
            }
        }

        if (showsHomeOverview(filter) && shortcutTiles.isNotEmpty()) {
            item(key = "home_shortcuts", contentType = "shortcuts") {
                HomeShortcutGrid(
                    tiles = shortcutTiles,
                    onShuffle = { onShuffleAll(songs) },
                    onTileClick = { tile ->
                        if (tile.expandQueue) onSectionSongClick(tile.songs, 0, songs) else onSongClick(tile.songs, 0)
                    }
                )
            }
        }

        if (showsHomeOverview(filter) && songs.isNotEmpty()) {
            item(key = "home_tools", contentType = "tools") {
                HomeToolRow(onOpenStats = onOpenStats, onOpenEqualizer = onOpenEqualizer)
            }
        }

        if (showsHomeOverview(filter) && continueSong != null && shouldShowResumeCard(continueSong.id, currentSongId)) {
            item(key = "home_continue", contentType = "continue") {
                ContinueListeningCard(
                    song = continueSong,
                    onClick = { onResumeClick(songs) }
                )
            }
        }

        if (loading && showsHomeOverview(filter)) {
            // Batch 747 — keadaan memuat diumumkan SEKALI (bagian pertama); bagian kedua disembunyikan dari pembaca layar.
            item(key = "home_shimmer_1", contentType = "shimmer") { HomeShimmerSection(announce = true) }
            item(key = "home_shimmer_2", contentType = "shimmer") { HomeShimmerSection(announce = false) }
        }

        if (flashback != null && showsHomeOverview(filter)) {
            val (label, flashbackSongs) = flashback
            item(key = "home_section_flashback", contentType = "section") {
                HomeSectionRow(
                    title = "Kilas Balik: $label",
                    songs = flashbackSongs,
                    onSongClick = { song -> onSectionSongClick(flashbackSongs, flashbackSongs.indexOf(song), songs) }
                )
            }
        }

        if (artistMix != null && showsHomeOverview(filter)) {
            val (artistName, artistSongs) = artistMix
            item(key = "home_section_artist_mix", contentType = "section") {
                HomeSectionRow(
                    title = "Mix: $artistName",
                    songs = artistSongs,
                    onSongClick = { song -> onSectionSongClick(artistSongs, artistSongs.indexOf(song), songs) }
                )
            }
        }

        if (favoriteSongs.isNotEmpty() && showsHomeSection(filter, HomeFilter.FAVORITES)) {
            item(key = "home_section_favorites", contentType = "section") {
                HomeSectionRow(
                    title = "Favorit",
                    songs = favoriteSongs,
                    onSongClick = { song -> onSongClick(favoriteSongs, favoriteSongs.indexOf(song)) }
                )
            }
        }

        if (recentlyPlayed.isNotEmpty() && showsHomeSection(filter, HomeFilter.RECENT)) {
            item(key = "home_section_recent", contentType = "section") {
                HomeSectionRow(
                    title = "Baru Diputar",
                    songs = recentlyPlayed,
                    onSongClick = { song -> onSectionSongClick(recentlyPlayed, recentlyPlayed.indexOf(song), songs) }
                )
            }
        }

        if (mostPlayed.isNotEmpty() && showsHomeSection(filter, HomeFilter.MOST_PLAYED)) {
            item(key = "home_section_most_played", contentType = "section") {
                HomeEditorialRow(
                    title = "Paling Sering Diputar",
                    songs = mostPlayed,
                    onSongClick = { song -> onSectionSongClick(mostPlayed, mostPlayed.indexOf(song), songs) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty() && showsHomeSection(filter, HomeFilter.ADDED)) {
            item(key = "home_section_added", contentType = "section") {
                Column(modifier = Modifier.padding(top = SECTION_SPACING)) {
                    HomeSectionTitle("Baru Ditambahkan")
                    Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
                }
            }
            itemsIndexed(
                items = recentlyAdded.take(homeStreamRows(recentlyAdded.size, filter)),
                key = { _, song -> "home_added_${song.id}" },
                contentType = { _, _ -> "stream_row" }
            ) { index, song ->
                HomeStreamRow(
                    position = index,
                    song = song,
                    onClick = { onSectionSongClick(recentlyAdded, recentlyAdded.indexOf(song), songs) }
                )
            }
        }

        if (!loading && ready && songs.isEmpty()) {
            item(key = "home_empty", contentType = "empty") {
                EmptyState(
                    title = "Belum ada musik",
                    subtitle = "Buka tab Perpustakaan untuk memindai musik di perangkat kamu.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 32.dp)
                )
            }
        }

        item(key = "home_end_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(40.dp)) } // Batch 772: 16 -> 40dp, seksi terakhir tak mepet mini player/bilah bawah
    }
}

/** Baris pil filter (padanan `TopFilterHeader` panduan Spotify tanpa avatar: SONIX tak punya akun). */
@Composable
private fun HomeFilterRow(filters: List<HomeFilter>, selected: HomeFilter, onSelect: (HomeFilter) -> Unit) {
    val style = filterPillStyle()
    LazyRow(
        modifier = Modifier.padding(top = HomeLayout.FILTER_ROW_TOP_DP.dp),
        contentPadding = PaddingValues(horizontal = EDGE),
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.PILL_GAP_DP.dp),
        flingBehavior = rememberIosFlingBehavior()
    ) {
        items(filters, key = { it.key }) { entry ->
            HomeFilterPill(label = entry.label, selected = entry == selected, style = style, onClick = { onSelect(entry) })
        }
    }
}

/** Satu pil: pembungkus sentuh >= 48dp berperan RadioButton (pola `ChoiceChip`), isi pil 13sp; terpilih = primer, lain = tinta 8%. */
@Composable
private fun HomeFilterPill(label: String, selected: Boolean, style: TextStyle, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = HomeLayout.MIN_TOUCH_DP.dp)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.08f))
                .padding(horizontal = HomeLayout.PILL_PADDING_H_DP.dp, vertical = HomeLayout.PILL_PADDING_V_DP.dp)
        ) {
            Text(
                label,
                style = style,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) scheme.onPrimary else scheme.onSurface
            )
        }
    }
}

/** Grid pintasan 2 kolom (padanan `ShortcutGridSection`): jumlah ubin sudah genap (lihat [shortcutTileCount]) sehingga baris selalu penuh. */
@Composable
private fun HomeShortcutGrid(tiles: List<HomeShortcut>, onShuffle: () -> Unit, onTileClick: (HomeShortcut) -> Unit) {
    val titleStyle = shortcutTitleStyle()
    val gap = HomeLayout.SHORTCUT_GAP_DP.dp
    Column(
        modifier = Modifier.padding(horizontal = EDGE, vertical = HomeLayout.SHORTCUT_GRID_VERTICAL_DP.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // Batch 821 — bento asimetris: ubin Acak tinggi di kiri, dua pintasan pertama bertumpuk di kanan.
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Surface(
                onClick = onShuffle,
                modifier = Modifier.weight(HomeLayout.BENTO_SHUFFLE_FRACTION).fillMaxHeight(),
                shape = RoundedCornerShape(Radius.xl),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(modifier = Modifier.fillMaxHeight().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(32.dp))
                    Text("Acak Semua", style = MaterialTheme.typography.titleMedium)
                }
            }
            Column(modifier = Modifier.weight(1f - HomeLayout.BENTO_SHUFFLE_FRACTION), verticalArrangement = Arrangement.spacedBy(gap)) {
                tiles.take(2).forEach { tile ->
                    HomeShortcutTile(tile = tile, titleStyle = titleStyle, modifier = Modifier.fillMaxWidth(), onClick = { onTileClick(tile) })
                }
            }
        }
        tiles.drop(2).chunked(HomeLayout.SHORTCUT_COLUMNS).forEach { rowTiles ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                rowTiles.forEach { tile ->
                    HomeShortcutTile(tile = tile, titleStyle = titleStyle, modifier = Modifier.weight(1f), onClick = { onTileClick(tile) })
                }
            }
        }
    }
}

/** Ubin pintasan: sampul lagu pertama seksi 56dp + judul maks 2 baris; satu simpul aksi berlabel "Putar <seksi>". */
@Composable
private fun HomeShortcutTile(tile: HomeShortcut, titleStyle: TextStyle, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(HomeLayout.SHORTCUT_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(HomeLayout.SHORTCUT_RADIUS_DP.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .clickable(onClickLabel = "Putar ${tile.title}", role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            artworkUri = tile.songs.first().uri,
            modifier = Modifier.size(HomeLayout.SHORTCUT_HEIGHT_DP.dp)
        )
        Text(
            tile.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = titleStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = HomeLayout.SHORTCUT_TEXT_PADDING_DP.dp)
        )
    }
}

/** Batch 823 — dua ubin alat bento (Statistik, Equalizer); tinggi minimum saja agar label membungkus di font besar. */
@Composable
private fun HomeToolRow(onOpenStats: () -> Unit, onOpenEqualizer: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = EDGE).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.SHORTCUT_GAP_DP.dp)
    ) {
        HomeToolTile("Statistik", Icons.Default.BarChart, Modifier.weight(1f).fillMaxHeight(), onOpenStats)
        HomeToolTile("Equalizer", Icons.Default.Tune, Modifier.weight(1f).fillMaxHeight(), onOpenEqualizer)
    }
}

@Composable
private fun HomeToolTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .heightIn(min = HomeLayout.SHORTCUT_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(Radius.xl))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .clickable(onClickLabel = "Buka $label", role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Batch 823 — baris daftar berindeks monospasi; judul/artis membungkus, tanpa elipsis. */
@Composable
private fun HomeStreamRow(position: Int, song: Song, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Putar lagu", role = Role.Button, onClick = onClick)
            .padding(horizontal = EDGE, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            homeStreamIndex(position),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.secondary
        )
        AlbumArt(artworkUri = song.uri, modifier = Modifier.size(48.dp).clip(ART_SHAPE))
        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, style = cardTitleStyle())
            Text(song.artist, style = cardArtistStyle(), color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun HomeShimmerSection(announce: Boolean) {
    val shimmer = rememberShimmerFill()
    val cardSize = rememberHomeCardSize()
    Column(
        modifier = Modifier.padding(top = SECTION_SPACING).then(
            if (announce) {
                Modifier.semantics {
                    contentDescription = "Memuat lagu"
                    liveRegion = LiveRegionMode.Polite
                }
            } else {
                Modifier.clearAndSetSemantics { }
            }
        )
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = EDGE)
                .width(120.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(Radius.xs))
                .then(shimmer)
        )
        Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
        Row(
            modifier = Modifier.padding(horizontal = EDGE),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP)
        ) {
            repeat(3) {
                Column(modifier = Modifier.width(cardSize)) {
                    Box(
                        modifier = Modifier
                            .size(cardSize)
                            .clip(ART_SHAPE)
                            .then(shimmer)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(Radius.xs))
                            .then(shimmer)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(Radius.xs))
                            .then(shimmer)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeGreeting(showShuffleAll: Boolean, onShuffleAll: () -> Unit) {
    val greeting = remember { greetingFor(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = EDGE, end = 8.dp, top = 28.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("BERANDA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(2.dp))
            // Batch 746 — judul layar = heading (navigasi judul TalkBack).
            Text(greeting, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
        if (showShuffleAll) {
            IconButton(onClick = onShuffleAll) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = "Acak semua musik",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(song: Song, onClick: () -> Unit) {
    val isTactile = isTactileTheme()
    // Batch 59 — was Tactile-only since Batch 49; Skeu fell into the Apple-else branch (flat
    // clipped Surface, opaque but no bevel of its own) despite this being the first card the eye
    // hits on Home, same priority spot Tactile got here. Same pattern as Batch 58's
    // NowPlayingScreen/MiniPlayerBar rollout.
    val isSkeu = isSkeuTheme()
    // Batch 300 — user melaporkan langsung dari device: efek Liquid Glass cuma kena sebagian
    // card, sisanya flat total. Root cause: card ini punya cabang isTactile/isSkeu sendiri tapi
    // Liquid Glass jatuh ke `else` generik (clip + Surface warna solid) alih-alih `.frostedGlass()`
    // — satu-satunya titik panggil di seluruh app yang TIDAK routing lewat situ (grep ulang: semua
    // 8 sheet + MiniPlayerBar + NowPlayingScreen sudah, cuma card Home/Stats yang lolos). Ditambah
    // cabang isLiquidGlass sendiri, pola identik isTactile/isSkeu (opaque Surface color diganti
    // Transparent, .frostedGlass() yang menggambar tint+blur+edge-nya sendiri).
    val isLiquidGlass = isLiquidGlassTheme()
    // Batch 551 — cabang `else` (Apple/Calm Retro/Aurora) dulu = clip + Surface warna solid
    // datar; sekarang `neuSurface()` (kedalaman Neumorphism Boomly, TactileDepth.kt) dgn bentuk
    // SAMA (`RoundedCornerShape(Radius.xl)`). Karena fill digambar mesin itu, Surface JADI
    // transparan untuk SEMUA identitas (`isPanelTheme` lama dihapus: selalu true sekarang).
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = EDGE, vertical = 12.dp)
            .then(
                when {
                    isTactile -> Modifier.tactileEmboss(shape = MaterialTheme.shapes.medium, elevation = 8.dp)
                    isSkeu -> Modifier.skeuEmboss(shape = MaterialTheme.shapes.medium, elevation = 8.dp)
                    isLiquidGlass -> Modifier.frostedGlass()
                    else -> Modifier.neuSurface(shape = RoundedCornerShape(Radius.xl), elevation = 8.dp)
                }
            )
            // Batch 746 — satu simpul aksi untuk seluruh kartu: label + peran tombol (tombol putar di dalamnya
            // dikeluarkan dari pohon aksesibilitas karena aksinya sama persis).
            .clickable(onClickLabel = "Lanjutkan mendengarkan", role = Role.Button, onClick = onClick),
        color = Color.Transparent,
        // Batch 48/49 lesson: explicit contentColor, never rely on the Transparent fallback.
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        // Batch 820 — Hero Stage 58:42. Tinggi mengikuti sampul persegi dan tumbuh bila teks membungkus (tanpa tinggi tetap).
        Row(
            modifier = Modifier.padding(HomeLayout.HERO_PADDING_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(HomeLayout.HERO_PADDING_DP.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                artworkUri = song.uri,
                modifier = Modifier
                    .weight(HomeLayout.HERO_ART_FRACTION)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(Radius.xxl))
                    .neuArtFillet(RoundedCornerShape(Radius.xxl))
            )
            Column(
                modifier = Modifier.weight(1f - HomeLayout.HERO_ART_FRACTION),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "LANJUTKAN MENDENGARKAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(song.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                // Aksinya sama dengan kartu, jadi dikeluarkan dari pohon aksesibilitas.
                FilledIconButton(
                    onClick = onClick,
                    modifier = Modifier.size(48.dp).clearAndSetSemantics { }
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                }
            }
        }
    }
}

/** Judul seksi (satu sumber untuk semua rak): maks 1 baris, ditandai heading untuk TalkBack. */
@Composable
private fun HomeSectionTitle(title: String) {
    Text(
        title,
        style = sectionTitleStyle(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = EDGE).semantics { heading() }
    )
}

/** Pelat gelap rata di bawah judul agar teks putih terbaca di sampul apa pun. */
private val EDITORIAL_PLATE = Color.Black.copy(alpha = 0.62f)

/** Batch 821 — rak editorial: kartu potret 4:5, judul menumpang di atas sampul. */
@Composable
private fun HomeEditorialRow(title: String, songs: List<Song>, onSongClick: (Song) -> Unit) {
    Column(modifier = Modifier.padding(top = SECTION_SPACING)) {
        HomeSectionTitle(title)
        Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
        LazyRow(
            contentPadding = PaddingValues(horizontal = EDGE),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
            flingBehavior = rememberIosFlingBehavior()
        ) {
            items(songs, key = { it.id }, contentType = { "editorial" }) { song ->
                val shape = RoundedCornerShape(Radius.xl)
                Box(
                    modifier = Modifier
                        .size(HomeLayout.EDITORIAL_WIDTH_DP.dp, HomeLayout.EDITORIAL_HEIGHT_DP.dp)
                        .clip(shape)
                        .clickable(onClickLabel = "Putar lagu", role = Role.Button) { onSongClick(song) }
                ) {
                    AlbumArt(artworkUri = song.uri, modifier = Modifier.fillMaxSize())
                    Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(EDITORIAL_PLATE).padding(12.dp)) {
                        Text(song.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = cardTitleStyle(), color = Color.White)
                        Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = cardArtistStyle(), color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionRow(
    title: String,
    songs: List<Song>,
    onSongClick: (Song) -> Unit
) {
    val cardTitle = cardTitleStyle()
    val cardArtist = cardArtistStyle()
    val cardSize = rememberHomeCardSize()
    Column(modifier = Modifier.padding(top = SECTION_SPACING)) {
        HomeSectionTitle(title)
        Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
        LazyRow(
            contentPadding = PaddingValues(horizontal = EDGE),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
            // Batch 367 — PENDING_IosFlingBehavior.md item 2/14 (row horizontal "Baru Ditambahkan"
            // dst. di Home).
            flingBehavior = rememberIosFlingBehavior()
        ) {
            items(songs, key = { it.id }) { song ->
                HomeSongCard(song = song, cardSize = cardSize, titleStyle = cardTitle, artistStyle = cardArtist, onClick = { onSongClick(song) })
            }
        }
    }
}

@Composable
private fun HomeSongCard(song: Song, cardSize: Dp, titleStyle: TextStyle, artistStyle: TextStyle, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(cardSize)
            // Batch 746 — label aksi + peran tombol (sebelumnya hanya "ketuk dua kali untuk mengaktifkan").
            .clickable(onClickLabel = "Putar lagu", role = Role.Button, onClick = onClick)
    ) {
        AlbumArt(
            artworkUri = song.uri,
            modifier = Modifier
                .size(cardSize)
                // Batch 559 — art OPAK: bayangan jatuh saja (`neuCastOnly`, pola AlbumArtHero
                // Batch 552), SEBELUM `.clip`; ukuran/geometri kartu tak berubah.
                .neuCastOnly(ART_SHAPE, elevation = 6.dp)
                .clip(ART_SHAPE)
                // Batch 569 — fillet gilt Neumorphism (tema lain: no-op); setelah clip, bentuk SAMA.
                .neuArtFillet(ART_SHAPE)
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Batch 755 — SATU baris + elipsis (pola Apple Music/Spotify), bukan marquee: sebelumnya SEMUA judul kartu yang
        // terlihat (5 seksi x ~3 kartu) bergulir bersamaan dan berhenti di posisi acak sehingga setiap kartu tampak
        // terpotong di awal ("ities - Safe A", "(Slowed Reve"). Teks lengkap tetap dibacakan TalkBack (semantik tak terpotong).
        Text(
            song.title,
            modifier = Modifier.padding(horizontal = CARD_CONTOUR_INSET),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = titleStyle
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            song.artist,
            modifier = Modifier.padding(horizontal = CARD_CONTOUR_INSET),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = artistStyle,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
