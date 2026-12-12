package com.rudi.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.data.LibraryFilterStore
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.data.VaultStore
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

// Batch 755 — ritme tata letak Beranda. Dulu judul seksi menempel pada baris artis seksi di atasnya (12dp) dan judul seksi
// memakai gaya SAMA dengan judul kartu (titleMedium) sehingga hierarki rata; kini judul seksi 20sp > judul kartu 14sp >
// artis 12sp, dan jarak antar-seksi dilonggarkan.
private val SECTION_SPACING = 22.dp
private val SECTION_HEADER_GAP = 10.dp
private val CARD_SIZE = 120.dp
private val CARD_GAP = 14.dp

/** Judul seksi: bobot/tracking milik identitas tema (titleLarge), hanya ukurannya dikecilkan ke 20sp. */
@Composable
private fun sectionTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleLarge
    return remember(base) { base.copy(fontSize = 20.sp, lineHeight = 26.sp) }
}

/** Judul kartu lagu: bobot identitas tema (titleMedium), ukuran 14sp agar judul seksi jelas lebih besar. */
@Composable
private fun cardTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.titleMedium
    return remember(base) { base.copy(fontSize = 14.sp, lineHeight = 19.sp) }
}

/** Artis kartu lagu: 12sp, warna sekunder diberikan pemanggil. */
@Composable
private fun cardArtistStyle(): TextStyle {
    val base = MaterialTheme.typography.bodySmall
    return remember(base) { base.copy(fontSize = 12.sp, lineHeight = 16.sp) }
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
    // Batch 755 — id lagu yang sedang termuat di pemutar (mini player); kartu "Lanjutkan" disembunyikan bila lagu yang sama.
    currentSongId: Long? = null
) {
    val context = LocalContext.current
    // Roadmap #14 — vaulted songs are excluded here the same one-line way hidden songs already
    // are; VaultStore.apply is a no-op pass-through whenever the vault is empty/unused.
    val songs = remember(rawSongs) {
        VaultStore(context).apply(LibraryFilterStore(context).apply(rawSongs))
    }

    val continueSong = remember(songs) { if (songs.isEmpty()) null else resumePreview(songs) }
    val favoriteSongs = remember(songs, favoriteIds) { songs.filter { favoriteIds.contains(it.id) } }
    val recentlyAdded = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(15) }
    val recentlyPlayed = remember(songs, statsVersion) { recentSongsProvider(songs) }
    val mostPlayed = remember(songs, statsVersion) { mostPlayedProvider(songs) }
    val artistMix = remember(songs, statsVersion) { topArtistMixProvider(songs) }
    val flashback = remember(songs, statsVersion) { flashbackProvider(songs) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Batch 367 — PENDING_IosFlingBehavior.md item 1/14: kurva fling ala iOS (rubber-band
        // overscroll-nya sendiri sudah app-wide lewat LocalOverscrollFactory, Theme.kt, tidak
        // perlu disentuh di sini). Lihat IosScrollPhysics.kt.
        flingBehavior = rememberIosFlingBehavior()
    ) {
        item(key = "home_greeting", contentType = "greeting") {
            HomeGreeting(
                showShuffleAll = songs.isNotEmpty(),
                onShuffleAll = { onShuffleAll(songs) }
            )
        }

        if (continueSong != null && shouldShowResumeCard(continueSong.id, currentSongId)) {
            item(key = "home_continue", contentType = "continue") {
                ContinueListeningCard(
                    song = continueSong,
                    onClick = { onResumeClick(songs) }
                )
            }
        }

        if (loading) {
            // Batch 747 — keadaan memuat diumumkan SEKALI (bagian pertama); bagian kedua disembunyikan dari pembaca layar.
            item(key = "home_shimmer_1", contentType = "shimmer") { HomeShimmerSection(announce = true) }
            item(key = "home_shimmer_2", contentType = "shimmer") { HomeShimmerSection(announce = false) }
        }

        if (flashback != null) {
            val (label, flashbackSongs) = flashback
            item(key = "home_section_flashback", contentType = "section") {
                HomeSectionRow(
                    title = "Kilas Balik: $label",
                    songs = flashbackSongs,
                    onSongClick = { song -> onSectionSongClick(flashbackSongs, flashbackSongs.indexOf(song), songs) }
                )
            }
        }

        if (artistMix != null) {
            val (artistName, artistSongs) = artistMix
            item(key = "home_section_artist_mix", contentType = "section") {
                HomeSectionRow(
                    title = "Mix: $artistName",
                    songs = artistSongs,
                    onSongClick = { song -> onSectionSongClick(artistSongs, artistSongs.indexOf(song), songs) }
                )
            }
        }

        if (favoriteSongs.isNotEmpty()) {
            item(key = "home_section_favorites", contentType = "section") {
                HomeSectionRow(
                    title = "Favorit",
                    songs = favoriteSongs,
                    onSongClick = { song -> onSongClick(favoriteSongs, favoriteSongs.indexOf(song)) }
                )
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item(key = "home_section_recent", contentType = "section") {
                HomeSectionRow(
                    title = "Baru Diputar",
                    songs = recentlyPlayed,
                    onSongClick = { song -> onSectionSongClick(recentlyPlayed, recentlyPlayed.indexOf(song), songs) }
                )
            }
        }

        if (mostPlayed.isNotEmpty()) {
            item(key = "home_section_most_played", contentType = "section") {
                HomeSectionRow(
                    title = "Paling Sering Diputar",
                    songs = mostPlayed,
                    onSongClick = { song -> onSectionSongClick(mostPlayed, mostPlayed.indexOf(song), songs) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item(key = "home_section_added", contentType = "section") {
                HomeSectionRow(
                    title = "Baru Ditambahkan",
                    songs = recentlyAdded,
                    onSongClick = { song -> onSectionSongClick(recentlyAdded, recentlyAdded.indexOf(song), songs) }
                )
            }
        }

        if (!loading && songs.isEmpty()) {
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

        item(key = "home_end_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HomeShimmerSection(announce: Boolean) {
    val brush = ShimmerBrush()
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
                .padding(horizontal = 20.dp)
                .width(120.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(Radius.xs))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP)
        ) {
            repeat(3) {
                Column(modifier = Modifier.width(CARD_SIZE)) {
                    Box(
                        modifier = Modifier
                            .size(CARD_SIZE)
                            .clip(RoundedCornerShape(Radius.xxl))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(Radius.xs))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(Radius.xs))
                            .background(brush)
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
            .padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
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
            .padding(horizontal = 20.dp, vertical = 8.dp)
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
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                artworkUri = song.uri,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(Radius.xxl))
                    // Batch 569 — fillet gilt Neumorphism (tema lain: no-op); setelah clip, bentuk SAMA.
                    .neuArtFillet(RoundedCornerShape(Radius.xxl))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "LANJUTKAN MENDENGARKAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                // Batch 755 — elipsis, bukan marquee: teks yang bergulir tanpa henti tertangkap setengah jalan ("mmer vibes ~nostalgia
                // play") di rekaman layar dan menjadi satu-satunya elemen Beranda yang terus beranimasi saat diam.
                Text(
                    song.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    song.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Batch 141 — audit hit-target formal kategori #4: 44dp di bawah minimum sentuh
            // Material 48dp. Icon PlayArrow (default 24dp) tidak disentuh.
            FilledIconButton(onClick = onClick, modifier = Modifier.size(48.dp).clearAndSetSemantics { }) {
                // Batch 227 — Iconography 2/7 (audit optical alignment), penutup Pending Queue
                // Batch 226. Tombol ini selalu PlayArrow (bukan toggle Play/Pause), jadi offset
                // +1dp diterapkan tetap/tidak kondisional — konsisten dgn 3 titik lain.
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.offset(x = 1.dp)
                )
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
    Column(modifier = Modifier.padding(top = SECTION_SPACING)) {
        Text(
            title,
            style = sectionTitleStyle(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Batch 746 — judul seksi = heading (lompat antar seksi dengan navigasi judul TalkBack).
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() }
        )
        Spacer(modifier = Modifier.height(SECTION_HEADER_GAP))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
            // Batch 367 — PENDING_IosFlingBehavior.md item 2/14 (row horizontal "Baru Ditambahkan"
            // dst. di Home).
            flingBehavior = rememberIosFlingBehavior()
        ) {
            items(songs, key = { it.id }) { song ->
                HomeSongCard(song = song, titleStyle = cardTitle, artistStyle = cardArtist, onClick = { onSongClick(song) })
            }
        }
    }
}

@Composable
private fun HomeSongCard(song: Song, titleStyle: TextStyle, artistStyle: TextStyle, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(CARD_SIZE)
            // Batch 746 — label aksi + peran tombol (sebelumnya hanya "ketuk dua kali untuk mengaktifkan").
            .clickable(onClickLabel = "Putar lagu", role = Role.Button, onClick = onClick)
    ) {
        AlbumArt(
            artworkUri = song.uri,
            modifier = Modifier
                .size(CARD_SIZE)
                // Batch 559 — art OPAK: bayangan jatuh saja (`neuCastOnly`, pola AlbumArtHero
                // Batch 552), SEBELUM `.clip`; ukuran/geometri kartu tak berubah.
                .neuCastOnly(RoundedCornerShape(Radius.xxl), elevation = 6.dp)
                .clip(RoundedCornerShape(Radius.xxl))
                // Batch 569 — fillet gilt Neumorphism (tema lain: no-op); setelah clip, bentuk SAMA.
                .neuArtFillet(RoundedCornerShape(Radius.xxl))
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Batch 755 — SATU baris + elipsis (pola Apple Music/Spotify), bukan marquee: sebelumnya SEMUA judul kartu yang
        // terlihat (5 seksi x ~3 kartu) bergulir bersamaan dan berhenti di posisi acak sehingga setiap kartu tampak
        // terpotong di awal ("ities - Safe A", "(Slowed Reve"). Teks lengkap tetap dibacakan TalkBack (semantik tak terpotong).
        Text(
            song.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = titleStyle
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            song.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = artistStyle,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
