package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.SkinSurface
import com.rudi.audioplayer.data.SurfaceSkinStore
import com.rudi.audioplayer.ui.theme.ThemeIdentity

/** Hub tukar skin: pilih sasaran (widget/bubble), lalu satu kisi dua kolom sama lebar. */
@Composable
internal fun SurfaceSkinHub() {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { SurfaceSkinStore(context) }
    var target by rememberSaveable { mutableStateOf(SkinSurface.entries.first()) }
    var selected by remember(target) { mutableStateOf(store.get(target)) }
    val options = listOf<ThemeIdentity?>(null) + ThemeIdentity.entries
    SettingsGroup(
        title = "Skin Widget & Bubble",
        footer = "Berlaku terpisah dari tema app. Skin tema selalu memakai versi gelap."
    ) {
        PairRow(SkinSurface.entries) { surface, cell ->
            SkinOption(surface.title, surface == target, cell) { target = surface }
        }
        SettingsDivider()
        options.chunked(2).forEach { pair ->
            PairRow(pair) { option, cell ->
                SkinOption(option?.displayName ?: "Bawaan", option == selected, cell) {
                    selected = option
                    // Widget (lewat Application) dan bubble mendengar prefs ini sendiri.
                    store.set(target, option)
                }
            }
        }
    }
}

/** Satu baris dua sel sama lebar dan sama tinggi. */
@Composable
private fun <T> PairRow(items: List<T>, cell: @Composable (T, Modifier) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
        if (items.size == 1) Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun SkinOption(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = active,
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        label = { Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        leadingIcon = if (active) {
            { Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else null,
        // Penyeimbang ikon centang agar teks tetap di tengah.
        trailingIcon = if (active) {
            { Spacer(Modifier.size(18.dp)) }
        } else null
    )
}
