package com.rudi.audioplayer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.SkinSurface
import com.rudi.audioplayer.data.SurfaceSkinStore
import com.rudi.audioplayer.data.skinPaletteOf
import com.rudi.audioplayer.ui.theme.ThemeIdentity

private const val DEFAULT_SKIN = "Bawaan"

/** Satu baris per permukaan (tujuan + skin aktif); pilihan skin dibuka di lembar tersendiri. */
@Composable
internal fun SurfaceSkinHub() {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { SurfaceSkinStore(context) }
    var editing by rememberSaveable { mutableStateOf<SkinSurface?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    SettingsGroup(title = "Skin di luar aplikasi", footer = "Tidak mengubah tema aplikasi. Skin selalu versi gelap.") {
        SkinSurface.entries.forEachIndexed { index, surface ->
            if (index > 0) SettingsDivider()
            val current = remember(revision) { store.get(surface) }
            SettingsNavRow(
                icon = if (index == 0) Icons.Default.Widgets else Icons.Default.PictureInPictureAlt,
                title = surface.title,
                subtitle = "Skin: ${current?.displayName ?: DEFAULT_SKIN}",
                onClick = { editing = surface }
            )
        }
    }
    editing?.let { surface ->
        SkinSheet(
            surface = surface,
            selected = remember(surface, revision) { store.get(surface) },
            onSelect = {
                // Widget (lewat Application) dan bubble mendengar prefs ini sendiri.
                store.set(surface, it)
                revision++
            },
            onDismiss = { editing = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SkinSheet(
    surface: SkinSurface,
    selected: ThemeIdentity?,
    onSelect: (ThemeIdentity?) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf<ThemeIdentity?>(null) + ThemeIdentity.entries
    StaticBottomSheet(onDismiss, rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Pilih skin untuk ${surface.title}", style = MaterialTheme.typography.titleMedium)
                options.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
                        pair.forEach { option ->
                            SkinTile(option, option == selected, Modifier.weight(1f).fillMaxHeight()) { onSelect(option) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Ubin skin: contoh warna asli skin, nama, dan tanda centang + bingkai tebal bila dipakai. */
@Composable
private fun SkinTile(option: ThemeIdentity?, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = option?.let(::skinPaletteOf)
    Surface(
        modifier = modifier.heightIn(min = 64.dp).selectable(selected = active, role = Role.RadioButton, onClick = onClick),
        color = if (active) scheme.primaryContainer else scheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) scheme.primary else scheme.outline)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).background(palette?.let { Color(it.casing) } ?: scheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(16.dp).background(palette?.let { Color(it.accent) } ?: scheme.outline, CircleShape))
            }
            Spacer(Modifier.width(8.dp))
            Text(option?.displayName ?: DEFAULT_SKIN, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            if (active) Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}
