package com.rudi.audioplayer.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.rudi.audioplayer.ui.theme.frostedGlass
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// Batch 509 — Wave 2 T5 (docs/PENDING_CodeTidyPlan.md): AdvancedControlsSheet,
// AdvancedControlsSectionHeader, AdvancedControlRow dipindah MOVE-ONLY dari NowPlayingScreen.kt
// (baris 1634-1841, snapshot v508). Badan fungsi identik karakter-per-karakter; yang berubah
// hanya visibilitas `private` -> `internal` pada AdvancedControlsSheet (dipanggil
// NowPlayingScreen()). AdvancedControlsSectionHeader & AdvancedControlRow tetap `private` —
// hanya dipakai sheet ini. Paket sama.
// Batch 744: AdvancedControlsSectionHeader/AdvancedControlRow dihapus — baris + label grup kini komponen bersama Pengaturan
// (SettingsGroup/SettingsNavRow, SettingsComponents.kt); tanda tangan AdvancedControlsSheet TIDAK berubah.

/** Houses the controls a casual listener rarely touches mid-song — antrean, lirik, sleep timer,
 * playback speed, equalizer, and the in-app volume attenuation — behind one "Lanjutan" entry
 * point instead of crowding the main Now Playing top bar with equal-weight icons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdvancedControlsSheet(
    sleepTimerRemaining: StateFlow<Long?>,
    playbackSpeed: Float,
    volume: Float,
    onSetVolume: (Float) -> Unit,
    onDismiss: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAbRepeatBookmark: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenSongInfoEdit: () -> Unit,
    onOpenRingtoneCutter: () -> Unit,
    // Batch 489 — lihat komentar parameter `onStopPlayback` di NowPlayingScreen (pemanggil).
    onStopPlayback: () -> Unit
) {
    // Batch 354 — collect lokal di sini (sheet ini sendiri sudah jadi batas scope yang pas,
    // sama pola MiniPlayerBar.kt Batch 353 — tidak perlu extract composable baru lagi). Tick
    // sekarang cuma invalidate sheet ini SAAT terbuka (showAdvancedSheet), tidak lagi bocor ke
    // NowPlayingScreen/AppNavHost. Value ini cuma dipakai null-check (Aktif/Nonaktif) di bawah,
    // jadi delegated property `by` langsung aman dipakai (0 kebutuhan smart-cast ke Long).
    val sleepTimerRemainingMs by sleepTimerRemaining.collectAsStateWithLifecycle()
    // Batch 757 — pola sheet yang sama dgn `PlaybackSheetFrame` (Batch 731-744): `sheetGesturesEnabled = false` +
    // `SheetDragHandle` DI DALAM panel kaca. Laporan user (video layar): panel "gak full" (handle bawaan duduk di
    // area transparan di atas panel -> bilah atas Now Playing tampak menembus ±48dp), "gampang ke swipe" (nested
    // scroll M3: tarik isi di batas atas daftar = tarik SELURUH sheet -> mudah tertutup tak sengaja) dan "bounce
    // gak jelas" (efek regang overscroll di ujung daftar + sheet ikut bergerak mengikuti jari; probe Batch 554
    // sudah mencatat osilasi tetapi akarnya tak pernah terbukti -> probe dicabut, gerak sheet dimatikan).
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val closeSheet: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
        }
    }
    val haptic = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        // Batch 314 — layar pendek/font besar: isi HARUS bisa digulir (baris terakhir tak boleh terpotong). Batch 757 —
        // panel mengisi tinggi sheet (`fillMaxHeight`, tinggi tetap = anchor Expanded tak bergantung konten, Batch 554);
        // handle + judul TETAP di atas, hanya daftar kontrol yang bergulir (tanpa efek regang di ujung).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                // Batch 553 — di dalam ModalBottomSheet bayangan luar tak terlihat (di-clip Surface sheet): dilewati.
                .frostedGlass(outerShadow = false)
        ) {
            SheetDragHandle(onDismiss = closeSheet)
            Text(
                "Kontrol Lanjutan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {

                    // Batch 744 — dari ~12 baris rapat bergaris pemisah jadi 4 kartu berkelompok (gaya Pengaturan: SettingsGroup +
                    // SettingsNavRow, peran tombol + lencana ikon sudah ada di komponen itu) dengan jarak 22dp antar grup. Batch 312:
                    // "Pemutaran" (jalannya lagu), "Audio" (sinyal audio), "Lagu" (metadata per-lagu). Batch 489 — Stop Pemutaran
                    // (murni jeda + kembali ke awal lagu yang sama, antrean utuh, reversibel -> tanpa dialog konfirmasi) kini kartu
                    // sendiri di bawah: ia AKSI, bukan pintu ke layar lain (tanpa chevron).
                    SettingsGroup(title = "Pemutaran") {
                        SettingsNavRow(
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            title = "Antrean Putar",
                            onClick = onOpenQueue
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.Timer,
                            title = "Sleep Timer",
                            subtitle = if (sleepTimerRemainingMs != null) "Aktif" else "Nonaktif",
                            onClick = onOpenSleepTimer
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.Speed,
                            title = "Kecepatan Putar",
                            subtitle = formatSpeed(playbackSpeed),
                            onClick = onOpenSpeed
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.Repeat,
                            title = "Repeat A-B & Bookmark",
                            onClick = onOpenAbRepeatBookmark
                        )
                    }

                    SettingsGroup(title = "Audio") {
                        SettingsNavRow(
                            icon = Icons.Default.Equalizer,
                            title = "Equalizer",
                            onClick = onOpenEqualizer
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.GraphicEq,
                            title = "Visualizer Audio",
                            onClick = onOpenVisualizer
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
                            Text("Peredam Dalam Aplikasi", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Bukan volume HP",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val volumeIcon = when {
                                    volume <= 0f -> Icons.AutoMirrored.Filled.VolumeOff
                                    volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                                    else -> Icons.AutoMirrored.Filled.VolumeUp
                                }
                                Icon(volumeIcon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(12.dp))
                                NeuSlider(
                                    // Batch 748 — slider volume bernama + nilai dalam persen (sebelumnya tanpa nama, nilai mentah 0..1).
                                    modifier = Modifier.semantics {
                                        contentDescription = "Volume"
                                        stateDescription = "${(volume * 100f).roundToInt()} persen"
                                    },
                                    value = volume,
                                    onValueChange = onSetVolume,
                                    onValueChangeFinished = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.secondary,
                                        activeTrackColor = MaterialTheme.colorScheme.secondary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    SettingsGroup(title = "Lagu") {
                        SettingsNavRow(
                            icon = Icons.AutoMirrored.Filled.Article,
                            title = "Lirik",
                            onClick = onOpenLyrics
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.Edit,
                            title = "Edit Info Lagu",
                            onClick = onOpenSongInfoEdit
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.ContentCut,
                            title = "Potong Nada Dering",
                            onClick = onOpenRingtoneCutter
                        )
                    }

                    SettingsGroup {
                        SettingsNavRow(
                            icon = Icons.Default.Stop,
                            title = "Stop Pemutaran",
                            subtitle = "Jeda dan kembali ke awal lagu, antrean tetap",
                            onClick = onStopPlayback,
                            showChevron = false
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
