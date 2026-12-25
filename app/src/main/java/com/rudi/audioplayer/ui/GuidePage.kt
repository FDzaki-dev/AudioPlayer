package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.OnboardingHintStore

/** Batch 838 — panduan lengkap aplikasi + pemulihan tips yang sudah ditutup. */
@Composable
internal fun GuidePage(onBack: () -> Unit) {
    val context = LocalContext.current
    var restored by remember { mutableStateOf(false) }
    SettingsPageScaffold(eyebrow = "PENGATURAN", title = SettingsPage.GUIDE.title, onBack = onBack) {
        item(key = "tips") {
            SettingsGroup(title = "Tips") {
                SettingsNavRow(
                    icon = Icons.Default.Refresh,
                    title = "Tampilkan Lagi Semua Tips",
                    subtitle = if (restored) "Tips tampil lagi saat Perpustakaan dibuka" else "Pulihkan tips yang sudah ditutup",
                    onClick = {
                        OnboardingHintStore(context).reset()
                        restored = true
                    },
                    showChevron = false
                )
            }
        }
        item(key = "Mini Player") {
            GuideSection(
                "Mini Player",
                "Ketuk untuk membuka layar pemutar.",
                "Geser ke atas atau bawah; bar menempel di posisi bawah, tengah, atau atas.",
                "Geser mendatar hampir setengah lebar bar untuk menutupnya; geser pendek akan kembali."
            )
        }
        item(key = "Perpustakaan") {
            GuideSection(
                "Perpustakaan",
                "Dock bawah: Lagu, Album, Artis. Folder, Favorit, Playlist, dan Otomatis ada di Lainnya.",
                "Ikon di kepala layar: cari, urutkan (Lagu dan Album), dan menu lainnya.",
                "Tekan lama sebuah lagu untuk memilih banyak lagu sekaligus.",
                "Rel A-Z muncul di daftar panjang untuk lompat cepat."
            )
        }
        item(key = "Layar Pemutar") {
            GuideSection(
                "Layar Pemutar",
                "Geser piringan: sisi kiri mengatur kecerahan, sisi kanan mengatur volume.",
                "Tombol Antrean, Lirik, Tambah, Bagikan, dan Rating ada di bawah judul.",
                "Menu titik tiga: Sleep Timer, Kecepatan, dan Equalizer.",
                "Geser bilah gelombang untuk pindah posisi lagu."
            )
        }
        item(key = "Pengaturan") {
            GuideSection(
                "Pengaturan",
                "Tampilan & Tema: ganti tema dan mode terang/gelap.",
                "Pemutaran: goyang untuk ganti lagu, bubble mengambang, radio otomatis, lewati keheningan.",
                "Keamanan & Privasi: kunci PIN, sidik jari, dan vault lagu privat.",
                "Perpustakaan & Data: statistik, file duplikat, cadangan, cache lirik."
            )
        }
    }
}

@Composable
private fun GuideSection(title: String, vararg lines: String) {
    SettingsGroup(title = title) {
        lines.forEach { line ->
            Text(
                line,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}
