package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.Song

private val STAGE_ART_SHAPE = RoundedCornerShape(24.dp)

/**
 * Batch 835 — panggung Library mengikuti urutan panel pemutar: sampul besar, judul, artis, lalu kontrol.
 * [isCurrent] = [song] adalah lagu yang sedang dimuat pemutar.
 */
@Composable
internal fun LibraryStage(
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AlbumArt(
            artworkUri = song.uri,
            modifier = Modifier.size(128.dp).shadow(10.dp, STAGE_ART_SHAPE).clip(STAGE_ART_SHAPE)
        )
        Text(
            if (isCurrent) "Sedang diputar" else "Siap diputar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(song.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 2)
        Text(
            song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onShuffle) { Icon(Icons.Default.Shuffle, contentDescription = "Acak") }
            FilledIconButton(onClick = onPlayAll, modifier = Modifier.size(56.dp), shape = CircleShape) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Putar Semua", modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit"
                )
            }
        }
    }
}
