package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedControlShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.DuplicateDetector
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.ui.theme.frostedGlass
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gap List #2 — Duplicate Detection UI. Full-height ModalBottomSheet (not a small popup — group
 * lists can get long on a big library) showing two SEPARATE sections built from
 * [DuplicateDetector.findLibraryDuplicates] / [DuplicateDetector.findPhysicalDuplicates] — see
 * that file's KDoc for why the two are distinct rather than merged into one list.
 *
 * Selection + delete is entirely MANUAL and per-song: nothing here is ever auto-deleted (gap doc
 * explicit requirement). The user ticks exactly the copies they want gone, sees an in-app confirm
 * dialog naming the exact count, and only then is [onDeleteSongs] invoked — the same
 * `MainActivity.deleteSongsFromDevice` LibraryScreen already uses, which itself still goes
 * through the OS scoped-storage delete confirmation on Android 10+.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateFinderSheet(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onDeleteSongs: (List<Song>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Batch 431 — Compose perf (utang teknis tercatat PROJECT_STATE.md, dibuka eksplisit per
    // instruksi user): `groupBy`+`sortedByDescending` atas SELURUH `songs` sebelumnya jalan
    // synchronous di dalam `remember` — bagian dari fase composition itu sendiri (Main thread).
    // Library besar = freeze singkat tiap sheet ini dibuka/`songs` berubah. Fix: pindah komputasi
    // ke `LaunchedEffect` + `Dispatchers.Default` (CPU-bound, bukan I/O — lihat KDoc
    // DuplicateDetector.kt), state hasil baru di-assign balik ke Main lewat composable state.
    var libraryGroups by remember { mutableStateOf<List<DuplicateDetector.DuplicateGroup>>(emptyList()) }
    var physicalGroups by remember { mutableStateOf<List<DuplicateDetector.DuplicateGroup>>(emptyList()) }
    var isScanning by remember { mutableStateOf(true) }
    LaunchedEffect(songs) {
        isScanning = true
        val (lib, phys) = withContext(Dispatchers.Default) {
            DuplicateDetector.findLibraryDuplicates(songs) to DuplicateDetector.findPhysicalDuplicates(songs)
        }
        libraryGroups = lib
        physicalGroups = phys
        isScanning = false
    }

    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showConfirm by remember { mutableStateOf(false) }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    // Batch 321 — fix blur lintas-window, pola sama BackupRestoreSheet.kt batch ini (rasionalisasi
    // penuh + link dokumentasi resmi Haze di sana / PROJECT_STATE.md Batch 321): tambah
    // `containerColor = Color.Transparent` yang kelewat sejak sheet ini dibuat.
    StaticBottomSheet(onDismiss, sheetState) {
        // Batch 340 — BUG FIX (lanjutan antrean "🔍 Audit tambahan" Batch 339, pola identik
        // BackupRestoreSheet.kt/DiagnosticLogSheet.kt/UpdateCheckSheet.kt batch ini — lihat
        // PROJECT_STATE.md Batch 340): `.frostedGlass()` ditambah setelah `.fillMaxWidth()`.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 20.dp)
        ) {
            // Batch 750 — judul sheet + judul seksi = heading; indikator memuat diberi nama.
            Text(
                "Deteksi File Duplikat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Tidak ada yang dihapus otomatis — pilih manual lagu yang ingin dihapus, lalu konfirmasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (isScanning) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = "Memindai file duplikat" })
                }
            } else if (libraryGroups.isEmpty() && physicalGroups.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "Tidak ditemukan duplikat di library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), flingBehavior = rememberIosFlingBehavior()) {
                    if (libraryGroups.isNotEmpty()) {
                        item {
                            DuplicateSectionHeader(
                                icon = Icons.Default.LibraryMusic,
                                title = "Duplikat Entri Library (${libraryGroups.size} grup)",
                                subtitle = "Judul, artis & durasi sama — bisa jadi 2 file berbeda"
                            )
                        }
                        libraryGroups.forEach { group ->
                            items(group.songs, key = { "lib_${it.id}" }) { song ->
                                DuplicateSongRow(
                                    song = song,
                                    checked = song.id in selectedIds,
                                    onToggle = { toggle(song.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                            item { HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.padding(vertical = 8.dp)) }
                        }
                    }
                    if (physicalGroups.isNotEmpty()) {
                        item {
                            DuplicateSectionHeader(
                                icon = Icons.Default.FileCopy,
                                title = "Duplikat File Fisik (${physicalGroups.size} grup)",
                                subtitle = "Ukuran & durasi file sama persis — kemungkinan besar file yang sama"
                            )
                        }
                        physicalGroups.forEach { group ->
                            items(group.songs, key = { "phys_${it.id}" }) { song ->
                                DuplicateSongRow(
                                    song = song,
                                    checked = song.id in selectedIds,
                                    onToggle = { toggle(song.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                            item { HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.padding(vertical = 8.dp)) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                val deleteInteraction = remember { MutableInteractionSource() }
                Button(
                    shape = themedControlShape(),
                    onClick = { if (selectedIds.isNotEmpty()) showConfirm = true },
                    enabled = selectedIds.isNotEmpty(),
                    interactionSource = deleteInteraction,
                    modifier = Modifier.fillMaxWidth().bouncyPress(deleteInteraction)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hapus ${selectedIds.size} Terpilih")
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showConfirm) {
        val toDelete = songs.filter { it.id in selectedIds }
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Hapus ${toDelete.size} file?") },
            text = { Text("File yang dipilih akan dihapus permanen dari perangkat. Aksi ini tidak bisa dibatalkan.") },
            confirmButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDeleteSongs(toDelete)
                    selectedIds = emptySet()
                    showConfirm = false
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DuplicateSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        }
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun DuplicateSongRow(song: Song, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        // Batch 482 — parameter `modifier` baru (default `Modifier`, 0 breaking di 2 titik
        // panggil yang sudah ada) supaya caller bisa suntik `.animateItem()` dari dalam
        // `items {}` (LazyItemScope) — list ini sudah punya key stabil ("lib_"/"phys_" + id)
        // sejak awal, prasyarat animateItem sudah terpenuhi. Parameter `modifier` jadi AWAL
        // chain (pola sama `LibraryScreen.kt`) supaya animasi placement bekerja di root
        // layout node item, bukan di child. 0 logic checkbox/toggle disentuh.
        modifier = modifier
            .fillMaxWidth()
            // Batch 750 — baris = SATU kotak centang bernama ("<judul> <artis · folder>, kotak centang, dicentang"); sebelumnya
            // `Checkbox` + dua `Text` terbaca terpisah. `Checkbox(onCheckedChange = null)`: ketukan ditangani baris.
            .toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(
                "${song.artist} · ${song.folderName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
        }
    }
}
