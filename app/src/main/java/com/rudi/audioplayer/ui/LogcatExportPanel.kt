package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedControlShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.neuRowTile

/** Jenis ekspor di tab Logcat: [RAW] = logcat apa adanya, [REPORT] = laporan lengkap bertriase. */
internal enum class LogcatExportKind { RAW, REPORT }

/**
 * Batch 734 — isi tab "Logcat": ekspor logcat berdiri sendiri, tanpa kotak pembungkus dan tidak lagi berupa tombol
 * footer yang menempel di semua tab. Aksi utama = logcat mentah; laporan lengkap (Batch 733) jadi aksi terpisah.
 *
 * Tanpa state sendiri: [running]/[message] dipegang sheet agar tak hilang saat pindah tab di tengah ekspor.
 * [running] non-null mematikan kedua tombol (satu ekspor pada satu waktu).
 */
@Composable
internal fun LogcatExportPanel(
    modifier: Modifier,
    running: LogcatExportKind?,
    succeeded: Boolean,
    message: String?,
    onExport: (LogcatExportKind) -> Unit
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ExportTile(
            title = "Logcat mentah",
            detail = "Keluaran logcat aplikasi apa adanya: tanpa triase, tanpa dumpsys, tanpa penyaringan."
        ) {
            Button(
                shape = themedControlShape(),
                onClick = { onExport(LogcatExportKind.RAW) },
                enabled = running == null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(Icons.Default.BugReport, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (running == LogcatExportKind.RAW) "Membaca logcat…" else "Ekspor Logcat",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (message != null) {
            ResultBanner(
                style = ResultBannerStyle.Solid,
                icon = if (succeeded) Icons.Default.CheckCircle else Icons.Default.Error,
                text = message,
                containerColor = if (succeeded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (succeeded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
            )
        }

        ExportTile(
            title = "Laporan lengkap",
            detail = "Satu berkas: triase, snapshot perangkat, log diagnostik, dumpsys (bila diizinkan), dan logcat."
        ) {
            OutlinedButton(
                shape = themedControlShape(),
                onClick = { onExport(LogcatExportKind.REPORT) },
                enabled = running == null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Archive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (running == LogcatExportKind.REPORT) "Menyusun laporan…" else "Ekspor Laporan Lengkap",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Satu pelat timbul (kedalaman mengikuti tema aktif) berisi judul, penjelasan, dan satu aksi. */
@Composable
private fun ExportTile(title: String, detail: String, action: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neuRowTile()
            .padding(16.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(modifier = Modifier.height(12.dp))
        action()
    }
}
