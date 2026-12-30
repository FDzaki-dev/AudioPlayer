package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.SkinSurface
import com.rudi.audioplayer.data.SurfaceSkinStore
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Hub tukar skin: widget dan bubble masing-masing bebas memakai skin tema mana pun. */
@Composable
internal fun SurfaceSkinHub() {
    SettingsGroup(
        title = "Skin Widget & Bubble",
        footer = "Berlaku terpisah dari tema app. Skin tema selalu memakai versi gelap."
    ) {
        SkinSurface.entries.forEach { SkinPicker(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SkinPicker(surface: SkinSurface) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { SurfaceSkinStore(context) }
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(store.get(surface)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(surface.title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf<ThemeIdentity?>(null) + ThemeIdentity.entries).forEach { option ->
                val active = option == selected
                FilterChip(
                    selected = active,
                    onClick = {
                        selected = option
                        store.set(surface, option)
                        // Bubble mendengar prefs sendiri; widget perlu digambar ulang.
                        if (surface == SkinSurface.WIDGET) scope.launch(Dispatchers.IO) { WidgetUpdater.updateAll(context) }
                    },
                    label = { Text(option?.displayName ?: "Bawaan") },
                    leadingIcon = if (active) {
                        { Icon(Icons.Default.Done, contentDescription = null) }
                    } else null
                )
            }
        }
    }
}
