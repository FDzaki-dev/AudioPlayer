package com.rudi.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.rudi.audioplayer.ui.theme.frostedGlass
import com.rudi.audioplayer.ui.theme.isCalmRetroTheme
import com.rudi.audioplayer.ui.theme.calmScanlines

/** Roadmap #9 (Visualizer Audio, ROADMAP_15_FITUR_OFFLINE.md), Batch 92. Same shell pattern as
 * EqualizerSheet.kt (header row + Switch, frostedGlass sheet), plus explicit permission education
 * — RECORD_AUDIO is a scary-sounding permission for what is, in practice, a purely local visual
 * effect on this app's own already-playing audio, so the "why" needs to be right there instead of
 * left to the system dialog's generic wording alone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualizerSheet(
    enabled: Boolean,
    supported: Boolean,
    permissionGranted: Boolean,
    // Batch 354 — StateFlow mentah, TIDAK dikoleksi di sini (sheet ini juga masih ikut menampilkan
    // Switch + teks status yang tidak butuh update ~15fps). Diteruskan apa adanya ke SpectrumBars
    // di bawah, yang genuinely satu-satunya composable perlu re-render tiap frame.
    visualizerBars: StateFlow<FloatArray>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onRequestPermission: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // v3 upgrade lanjutan (Batch 134 -> 135) — panel kontrol kedua yang dapat Pilar A, pola
    // identik EqualizerSheet.kt (shell sama sejak Batch 92): clip(shapes.large) dulu SEBELUM
    // calmScanlines() supaya overlay terkurung di dalam sudut membulat panel, bukan bocor ke
    // luar (frostedGlass()'s background() tidak meng-clip children/draw sesudahnya).
    val isCalmRetro = isCalmRetroTheme()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent) {
        // Batch 315 — audit "pola tab serupa" dari Batch 314 (fix sheet "Kontrol Lanjutan"
        // terpotong), prioritas 3 dari 5 sheet yang kena pola sama: Column fixed tanpa
        // verticalScroll/LazyColumn jaring pengaman. Teks edukasi izin Mikrofon di sheet ini
        // cukup panjang (4 baris) + SpectrumBars 120dp saat aktif, berisiko ke-clip di layar
        // pendek/font besar sama seperti kasus Batch 314. Pola fix sama: kalau muat, scroll
        // offset 0 (nol perubahan visual); kalau tidak, sekarang bisa digeser.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass()
                .then(
                    if (isCalmRetro) Modifier.clip(MaterialTheme.shapes.large).calmScanlines() else Modifier
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Visualizer Audio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    // Batch 748 — judul sheet = heading; saklar di bawah diberi nama (sebelumnya terbaca "Saklar" saja).
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Switch(
                    checked = enabled && permissionGranted,
                    onCheckedChange = { checked ->
                        // Requesting permission is async (system dialog) — don't flip the switch
                        // here. MainActivity's launcher calls back into setVisualizerEnabled(true)
                        // itself once the user actually grants it (see visualizerPermissionLauncher).
                        if (checked && !permissionGranted) onRequestPermission() else onToggleEnabled(checked)
                    },
                    modifier = Modifier.semantics { contentDescription = "Nyalakan visualizer" }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            when {
                !permissionGranted -> Text(
                    "Butuh izin Mikrofon untuk aktif — ini BUKAN untuk merekam suara. Sistem " +
                        "Android mewajibkan izin ini untuk fitur Visualizer apa pun, termasuk yang " +
                        "cuma membaca sinyal lagu yang diputar aplikasi ini sendiri. Tidak ada " +
                        "suara yang direkam, disimpan, atau dikirim ke mana pun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                !supported -> Text(
                    "Visualizer tidak didukung di perangkat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                !enabled -> Text(
                    "Nonaktif — nyalakan untuk melihat animasi spektrum mengikuti lagu yang diputar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                else -> Text(
                    "Aktif — spektrum di bawah bergerak mengikuti lagu yang sedang diputar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (enabled && permissionGranted && supported) {
                SpectrumBars(
                    visualizerBars = visualizerBars,
                    color = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
        }
    }
}

/** Minimal Canvas bar chart — no gridline/axis/text, same restrained-scope precedent as
 * WeeklyTrendChart (StatsDashboardScreen.kt, Batch 90's first Canvas chart in this codebase):
 * fewer moving parts to get visually wrong without a compiler/emulator available to verify.
 * Redraws every time [bars] changes (AudioVisualizerController pushes a new FloatArray per
 * captured frame, ~15fps — see its TARGET_CAPTURE_RATE_MILLIHZ).
 *
 * Batch 354 — [visualizerBars] dikoleksi LOKAL di sini (bukan lagi di AppNavHost/MainActivity.kt,
 * pola identik `PlaybackProgressRow` Batch 353). Ini composable terdalam yang genuinely
 * menggambar tiap frame, jadi tick ~15fps sekarang HANYA invalidate Canvas kecil ini sendiri —
 * tidak lagi bocor ke VisualizerSheet/NowPlayingScreen/AppNavHost di atasnya. */
@Composable
private fun SpectrumBars(visualizerBars: StateFlow<FloatArray>, color: Color, modifier: Modifier = Modifier) {
    val bars by visualizerBars.collectAsStateWithLifecycle()
    val trackColor = color.copy(alpha = 0.15f)
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val gapFraction = 0.25f
        val barWidth = size.width / (bars.size + (bars.size - 1) * gapFraction)
        val gap = barWidth * gapFraction
        val cornerRadius = CornerRadius(barWidth / 3f)
        bars.forEachIndexed { index, magnitude ->
            val left = index * (barWidth + gap)
            val barHeight = (size.height * magnitude.coerceIn(0f, 1f)).coerceAtLeast(4f)
            // Faint full-height track first, so silent bars are still visible as a slot instead
            // of empty space — same touch WeeklyTrendChart already uses for zero-play days.
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = cornerRadius
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}
