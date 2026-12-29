package com.rudi.audioplayer.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.ui.theme.isUltramarineTheme
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior

/**
 * Batch 774 [user: `DiscoverWeeklyScreen.kt` + "Adaptasi kedalam proyek"] — header detail playlist bersama (playlist manual + otomatis)
 * mengikuti struktur panduan: banner judul besar -> deskripsi + lencana -> baris kontrol (sampul, acak, putar) -> chip aksi.
 * Semua warna dari `colorScheme` (panduan memakai hijau/abu Spotify hard-coded — TIDAK dipakai). Klein Brutalist = blok datar
 * `primaryContainer` (tanpa gradien lembut); tema lain = gradien primer -> transparan (menyatu dengan latar apa pun, tanpa blur/shader).
 * Header ikut menggulir bersama daftar (item `LazyColumn`); tombol "< Kembali" tetap di baris tetap milik layar pemanggil.
 */
private val EDGE = PlaylistHeroLayout.EDGE_DP.dp

/** Menambahkan 4 item header (banner, info, kontrol, chip) ke `LazyColumn` pemanggil; kontrol putar/acak hanya bila [canPlay]. */
internal fun LazyListScope.playlistHeaderItems(
    title: String,
    description: String,
    descriptionA11y: String,
    badge: String,
    coverUri: Uri?,
    canPlay: Boolean,
    actions: List<PlaylistAction>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onAction: (PlaylistAction) -> Unit
) {
    item(key = "playlist_hero", contentType = "playlist_hero") { PlaylistHero(title = title) }
    item(key = "playlist_info", contentType = "playlist_info") {
        PlaylistInfoBlock(description = description, descriptionA11y = descriptionA11y, badge = badge)
    }
    if (canPlay) {
        item(key = "playlist_controls", contentType = "playlist_controls") {
            PlaylistControlRow(coverUri = coverUri, onShuffle = onShuffle, onPlay = onPlay)
        }
    }
    item(key = "playlist_chips", contentType = "playlist_chips") {
        PlaylistActionChips(actions = actions, onAction = onAction)
    }
}

/** Banner judul besar (38sp ExtraBold, maks 2 baris) rata kiri-bawah; judul = heading untuk pembaca layar. */
@Composable
private fun PlaylistHero(title: String) {
    val scheme = MaterialTheme.colorScheme
    val flat = isUltramarineTheme()
    val base = MaterialTheme.typography.headlineLarge
    val titleStyle = remember(base) {
        base.copy(
            fontSize = PlaylistHeroLayout.TITLE_SP.sp,
            lineHeight = PlaylistHeroLayout.TITLE_LINE_SP.sp,
            letterSpacing = PlaylistHeroLayout.TITLE_TRACKING_SP.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PlaylistHeroLayout.HERO_HEIGHT_DP.dp)
            .then(
                if (flat) {
                    Modifier.background(scheme.primaryContainer)
                } else {
                    // Dua bidang rata bertumpuk = ilusi pudar ke bawah tanpa gradien.
                    Modifier.drawBehind {
                        drawRect(scheme.primary.copy(alpha = PlaylistHeroLayout.HERO_MID_ALPHA), size = Size(size.width, size.height * 0.72f))
                        drawRect(
                            scheme.primary.copy(alpha = PlaylistHeroLayout.HERO_TOP_ALPHA - PlaylistHeroLayout.HERO_MID_ALPHA),
                            size = Size(size.width, size.height * 0.36f)
                        )
                    }
                }
            )
            .padding(horizontal = EDGE, vertical = PlaylistHeroLayout.HERO_PADDING_V_DP.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Text(
            text = title,
            style = titleStyle,
            color = if (flat) scheme.onPrimaryContainer else scheme.onSurface,
            maxLines = PlaylistHeroLayout.TITLE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** Deskripsi 13sp + baris lencana (lingkaran primer 20dp berikon GraphicEq + teks tebal). */
@Composable
private fun PlaylistInfoBlock(description: String, descriptionA11y: String, badge: String) {
    val scheme = MaterialTheme.colorScheme
    val base = MaterialTheme.typography.bodySmall
    val textStyle = remember(base) {
        base.copy(fontSize = PlaylistHeroLayout.DESC_SP.sp, lineHeight = PlaylistHeroLayout.DESC_LINE_SP.sp)
    }
    Column(modifier = Modifier.padding(horizontal = EDGE, vertical = PlaylistHeroLayout.INFO_PADDING_V_DP.dp)) {
        Text(
            text = description,
            style = textStyle,
            color = scheme.secondary,
            modifier = Modifier.semantics { contentDescription = descriptionA11y }
        )
        Spacer(modifier = Modifier.height(PlaylistHeroLayout.INFO_GAP_DP.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(PlaylistHeroLayout.BADGE_SIZE_DP.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(PlaylistHeroLayout.BADGE_ICON_DP.dp)
                )
            }
            Spacer(modifier = Modifier.width(PlaylistHeroLayout.BADGE_GAP_DP.dp))
            Text(text = badge, style = textStyle, color = scheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

/** Sampul lagu pertama (persegi panjang vertikal berbingkai) di kiri; Acak + tombol Putar bulat 52dp di kanan. */
@Composable
private fun PlaylistControlRow(coverUri: Uri?, onShuffle: () -> Unit, onPlay: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val thumbShape = RoundedCornerShape(PlaylistHeroLayout.THUMB_RADIUS_DP.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = EDGE, vertical = PlaylistHeroLayout.CONTROL_PADDING_V_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AlbumArt(
            artworkUri = coverUri,
            modifier = Modifier
                .size(width = PlaylistHeroLayout.THUMB_WIDTH_DP.dp, height = PlaylistHeroLayout.THUMB_HEIGHT_DP.dp)
                .clip(thumbShape)
                .border(
                    PlaylistHeroLayout.THUMB_BORDER_DP.dp,
                    scheme.onSurface.copy(alpha = PlaylistHeroLayout.THUMB_BORDER_ALPHA),
                    thumbShape
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlaylistHeroLayout.CONTROL_GAP_DP.dp)
        ) {
            IconButton(onClick = onShuffle, modifier = Modifier.size(PlaylistHeroLayout.MIN_TOUCH_DP.dp)) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Putar acak",
                    tint = scheme.secondary,
                    modifier = Modifier.size(PlaylistHeroLayout.SHUFFLE_ICON_DP.dp)
                )
            }
            FloatingActionButton(
                onClick = onPlay,
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.size(PlaylistHeroLayout.PLAY_BUTTON_DP.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Putar playlist",
                    modifier = Modifier.size(PlaylistHeroLayout.PLAY_ICON_DP.dp)
                )
            }
        }
    }
}

/** Baris chip aksi (padanan "Ubah/Video/Duplikasi/Pilih" panduan): gulir horizontal, pola pil Beranda. */
@Composable
private fun PlaylistActionChips(actions: List<PlaylistAction>, onAction: (PlaylistAction) -> Unit) {
    val base = MaterialTheme.typography.bodySmall
    val style = remember(base) {
        base.copy(fontSize = PlaylistHeroLayout.CHIP_TEXT_SP.sp, lineHeight = PlaylistHeroLayout.CHIP_LINE_SP.sp)
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = EDGE, vertical = PlaylistHeroLayout.CHIP_ROW_PADDING_V_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(PlaylistHeroLayout.CHIP_GAP_DP.dp),
        flingBehavior = rememberIosFlingBehavior()
    ) {
        items(actions, key = { it.name }) { action ->
            PlaylistActionChip(action = action, style = style, onClick = { onAction(action) })
        }
    }
}

/** Satu chip: pembungkus sentuh >= 48dp berperan Button + label aksi; isi pil CircleShape tinta 8%; Hapus = warna error. */
@Composable
private fun PlaylistActionChip(action: PlaylistAction, style: TextStyle, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (action.destructive) scheme.error else scheme.onSurface
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = PlaylistHeroLayout.MIN_TOUCH_DP.dp)
            .clickable(onClickLabel = action.clickLabel, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(scheme.onSurface.copy(alpha = PlaylistHeroLayout.CHIP_FILL_ALPHA))
                .padding(
                    horizontal = PlaylistHeroLayout.CHIP_PADDING_H_DP.dp,
                    vertical = PlaylistHeroLayout.CHIP_PADDING_V_DP.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlaylistHeroLayout.CHIP_ICON_GAP_DP.dp)
        ) {
            Icon(
                imageVector = action.icon(),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(PlaylistHeroLayout.CHIP_ICON_DP.dp)
            )
            Text(text = action.label, style = style, color = tint, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun PlaylistAction.icon(): ImageVector = when (this) {
    PlaylistAction.RENAME -> Icons.Default.Edit
    PlaylistAction.ADD -> Icons.Default.Add
    PlaylistAction.EDIT_RULES -> Icons.Outlined.Tune
    PlaylistAction.DELETE -> Icons.Default.DeleteOutline
}
