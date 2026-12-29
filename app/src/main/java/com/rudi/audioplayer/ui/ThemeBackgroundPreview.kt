package com.rudi.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rudi.audioplayer.ui.theme.AudioPlayerTheme
import com.rudi.audioplayer.ui.theme.SpaceCosmosBackdrop
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.ui.theme.ThemeOrnamentBackdrop
import com.rudi.audioplayer.ui.theme.UltramarineWellBackdrop
import com.rudi.audioplayer.ui.theme.auroraGlow
import com.rudi.audioplayer.ui.theme.calmGrain
import kotlinx.coroutines.launch

/** Latar penuh tiap tema, tanpa UI aplikasi di atasnya. Geser atau pakai tombol untuk pindah tema. */
@Composable
internal fun ThemeBackgroundPreview(initial: ThemeIdentity, initialDark: Boolean, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val themes = ThemeIdentity.entries
        val pager = rememberPagerState(initialPage = themes.indexOf(initial)) { themes.size }
        var dark by rememberSaveable { mutableStateOf(initialDark) }
        val scope = rememberCoroutineScope()
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val identity = themes[page]
            AudioPlayerTheme(identity = identity, mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                val canvas = MaterialTheme.colorScheme.background
                Surface(modifier = Modifier.fillMaxSize(), color = canvas) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (identity == ThemeIdentity.CALM_RETRO) Modifier.calmGrain() else Modifier)
                            .then(
                                if (identity == ThemeIdentity.AURORA) {
                                    Modifier.background(canvas).auroraGlow(animated = { false })
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (identity == ThemeIdentity.SPACE) SpaceCosmosBackdrop()
                        if (identity == ThemeIdentity.ULTRAMARINE) UltramarineWellBackdrop()
                        ThemeOrnamentBackdrop(identity)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .safeDrawingPadding()
                                .padding(16.dp)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(identity.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("${page + 1} dari ${themes.size}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                TextButton(enabled = page > 0, onClick = { scope.launch { pager.animateScrollToPage(page - 1) } }) {
                                    Text("Sebelumnya")
                                }
                                TextButton(
                                    enabled = page < themes.lastIndex,
                                    onClick = { scope.launch { pager.animateScrollToPage(page + 1) } }
                                ) { Text("Berikutnya") }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                TextButton(enabled = !identity.alwaysDark, onClick = { dark = !dark }) {
                                    Text(if (identity.alwaysDark) "Selalu gelap" else if (dark) "Lihat terang" else "Lihat gelap")
                                }
                                TextButton(onClick = onDismiss) { Text("Tutup") }
                            }
                        }
                    }
                }
            }
        }
    }
}
