package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val DOCK_SHAPE = RoundedCornerShape(24.dp)

/** Dok utilitas Now Playing: lima pintasan berbobot sama, tanpa gulir samping dan tanpa elipsis. */
@Composable
internal fun NowPlayingDock(
    accent: Color,
    rating: Int,
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
    onAdd: () -> Unit,
    onShare: () -> Unit,
    onRating: () -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(themedShape(DOCK_SHAPE))
            .background(onSurface.copy(alpha = 0.06f))
            .border(1.dp, onSurface.copy(alpha = 0.12f), themedShape(DOCK_SHAPE))
            .padding(4.dp)
    ) {
        DockItem("Antrean", Icons.AutoMirrored.Filled.QueueMusic, accent, onQueue)
        DockItem("Lirik", Icons.AutoMirrored.Filled.Article, accent, onLyrics)
        DockItem("Tambah", Icons.Default.Add, accent, onAdd)
        DockItem("Bagikan", Icons.Default.Share, accent, onShare)
        DockItem(
            label = "Rating",
            icon = if (rating > 0) Icons.Default.Star else Icons.Default.StarBorder,
            accent = accent,
            onClick = onRating,
            iconDescription = if (rating > 0) "Rating saat ini: $rating dari 5 bintang" else "Belum ada rating"
        )
    }
}

@Composable
private fun RowScope.DockItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    iconDescription: String? = null
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(themedShape(DOCK_SHAPE))
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = iconDescription, tint = accent, modifier = Modifier.size(22.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}
