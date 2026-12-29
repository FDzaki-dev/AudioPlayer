package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedControlShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow

// Batch 744 — Sleep Timer + Pengaturan Putar: dari AlertDialog bergulir yang sesak (5 TextButton menit; 6 radio kecepatan +
// saklar + 2 radio berteks panjang + 4 saklar eksperimen dalam SATU kolom) jadi bottom sheet berjarak lega (PlaybackSheets.kt):
// angka besar, chip grid (kecepatan 2x3, menit 2x3), kontrol segmen Gapless/Fade Halus dengan SATU keterangan aktif, dan
// kartu berkelompok yang sama dengan Pengaturan (SettingsGroup/SettingsSwitchRow). Saklar eksperimen (Scheduling Dinamis,
// Audio Offload, Ducking Fokus Audio, Refresh Rate Tinggi) dipindah ke Pengaturan > Developer (SettingsPages.kt) — bukan
// kontrol harian pendengar. Nama + tanda tangan `SleepTimerDialog`/`SpeedDialog` TIDAK berubah (NowPlayingScreen tak disentuh);
// `RatingDialog` di bawah tak berubah (Batch 508/360: dipindah dari NowPlayingScreen.kt).

/**
 * Sleep Timer: hitung mundur besar bila aktif, 5 preset menit sebagai chip grid 3 kolom, "Matikan Timer" hanya saat aktif.
 * Memilih preset menerapkan timer lalu menutup sheet dengan animasi.
 */
@Composable
internal fun SleepTimerDialog(
    sleepTimerRemaining: StateFlow<Long?>,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    // Batch 354 — collect lokal di sini (sheet ini menampilkan countdown-nya sendiri; tick tidak bocor ke NowPlayingScreen).
    // Disalin ke `val` biasa karena delegated property `by` tak bisa di-smart-cast Long? -> Long.
    val remainingState by sleepTimerRemaining.collectAsStateWithLifecycle()
    val currentRemainingMs: Long? = remainingState
    PlaybackSheetFrame(title = "Sleep Timer", onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentRemainingMs != null) {
                Text(
                    formatDuration(currentRemainingMs),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Sisa waktu sebelum musik berhenti",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Text(
                    "Pilih durasi, musik berhenti otomatis",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        ChoiceGrid(
            options = SLEEP_TIMER_PRESETS_MIN,
            columns = SLEEP_COLUMNS,
            isSelected = { false },
            label = { sleepPresetLabel(it) },
            onSelect = { minutes ->
                onSelect(minutes)
                close()
            },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        if (currentRemainingMs != null) {
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                shape = themedControlShape(),
                onClick = {
                    onCancelTimer()
                    close()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Matikan Timer")
            }
        }
    }
}

/**
 * Pengaturan Putar: kecepatan (angka besar + chip grid), Mode Audiobook/Podcast (per-lagu, Batch 93), dan Transisi Antar Lagu
 * (Gapless = perilaku mesin sejak awal; Fade Halus = overlap dua pemutar, Batch 102 / CrossfadeEngine.kt). Pilihan berlaku
 * LANGSUNG saat disentuh (sheet tetap terbuka supaya hasilnya terlihat).
 */
@Composable
internal fun SpeedDialog(
    currentSpeed: Float,
    crossfadeEnabled: Boolean,
    audiobookModeEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Float) -> Unit,
    onToggleCrossfade: (Boolean) -> Unit,
    onToggleAudiobookMode: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    PlaybackSheetFrame(title = "Pengaturan Putar", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                formatSpeed(currentSpeed),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                speedCaption(currentSpeed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        ChoiceGrid(
            options = SPEED_PRESETS,
            columns = SPEED_COLUMNS,
            isSelected = { isSameSpeed(it, currentSpeed) },
            label = { formatSpeed(it) },
            onSelect = onSelect,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(28.dp))
        // Roadmap #12 (Mode Audiobook/Podcast, Batch 93) — per-lagu: PlayerViewModel menyimpan kecepatan/posisi per currentSong.id.
        SettingsGroup(title = "Audiobook & Podcast") {
            SettingsSwitchRow(
                icon = Icons.Default.Headphones,
                title = "Mode Audiobook/Podcast",
                subtitle = "Ingat kecepatan & posisi khusus lagu ini, terpisah dari lagu lain",
                checked = audiobookModeEnabled,
                onCheckedChange = onToggleAudiobookMode
            )
        }
        SettingsGroup(title = "Transisi Antar Lagu", footer = transitionHint(crossfadeEnabled)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChoiceChip(
                    label = "Gapless (Murni)",
                    selected = !crossfadeEnabled,
                    onClick = {
                        if (crossfadeEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCrossfade(false)
                    },
                    modifier = Modifier.weight(1f)
                )
                ChoiceChip(
                    label = "Fade Halus",
                    selected = crossfadeEnabled,
                    onClick = {
                        if (!crossfadeEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCrossfade(true)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Batch 360 — pengganti StarRatingRow lama (5 IconButton permanen di layar, dihapus Batch 357).
// Isi 5-bintang & konvensi "tap bintang yang sama = hapus rating" DIPERTAHANKAN 1:1 (persis
// yang direferensikan komentar SmartPlaylistScreen.kt sendiri: "same tap-to-clear convention
// as NowPlayingScreen's rating row") — cuma WADAHnya yang berubah dari row permanen jadi dialog
// on-demand (Opsi 4 PENDING_RatingEntryPoint.md). Warna Star terisi/kosong REUSE pola
// primary/secondary SmartPlaylistScreen.kt (bukan animatedAccent) — dialog ini konteksnya beda
// (per-lagu absolute rating, bukan filter Smart Playlist), tapi sama-sama "pilihan di dalam
// AlertDialog" jadi token warna standar M3 lebih pas daripada warna aksen dinamis per-lagu yang
// dipakai Row entry-point di luar dialog.
@Composable
internal fun RatingDialog(
    currentRating: Int,
    onDismiss: () -> Unit,
    onSetRating: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Beri Rating") },
        text = {
            // Batch 362 — FIX BUG NYATA (laporan user + screenshot): star Row & Text hint
            // "Belum ada rating..." SALING TUMPANG TINDIH (overlap) — kefoto jelas: teks 2 baris
            // & 5 bintang render di posisi (x,y) yang sama, numpuk. ROOT CAUSE: slot `text` di
            // Material3 `AlertDialog` MEWADAHI kontennya pakai `Box` (bukan `Column`) — jadi 2
            // composable sibling langsung (Row lalu Text, TANPA pembungkus) yang dipasang di sini
            // sebelumnya otomatis numpuk di titik origin yang sama alih-alih tersusun ke bawah
            // (gotcha Compose yang cukup umum: slot lambda manapun yang dalamnya nampung LEBIH
            // DARI 1 composable top-level WAJIB dibungkus Column/Row eksplisit sendiri — TIDAK
            // ada Column implisit dari sisi pemanggil). FIX: bungkus semua isi slot `text` dalam
            // 1 `Column` eksplisit — urutan dipertahankan sama seperti niat semula (hint dulu,
            // baru Row bintang di bawahnya, dikasih `Spacer(8.dp)` supaya ada jarak, bukan cuma
            // "kebetulan tidak numpuk lagi" krn Column otomatis susun vertikal).
            Column(modifier = Modifier.fillMaxWidth()) {
                if (currentRating == 0) {
                    Text(
                        "Belum ada rating — ketuk bintang untuk memberi rating",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (star in 1..5) {
                        val starInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetRating(if (currentRating == star) 0 else star)
                            },
                            interactionSource = starInteraction,
                            modifier = Modifier.bouncyPress(starInteraction, pressedScale = 0.75f)
                        ) {
                            Icon(
                                if (star <= currentRating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "$star bintang",
                                tint = if (star <= currentRating) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
