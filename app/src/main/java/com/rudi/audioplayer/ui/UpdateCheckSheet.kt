package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedControlShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudi.audioplayer.BuildConfig
import com.rudi.audioplayer.playback.PlaybackService
import com.rudi.audioplayer.update.UpdateManager

/**
 * Release Downloader Spec — manual-only entry point, never runs on app start. Purely additive:
 * reachable only from the new "Cek Update" row in Settings, doesn't alter any existing screen.
 */
@Composable
fun UpdateCheckSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state by UpdateManager.state.collectAsStateWithLifecycle()

    // Batch 339 — BUG FIX (laporan user: "sudah selesai install update package tapi gak sengaja
    // salah mencet, malah ke cancel dari awal lagi unduhannya"). Root cause: `onDispose` di bawah
    // SEBELUMNYA panggil `UpdateManager.reset()` TANPA SYARAT tiap sheet ini keluar dari komposisi
    // (sengaja ditutup ATAU salah ke-tap/ke-dismiss) — termasuk saat state sedang `Downloading`
    // (thread unduhan TETAP jalan di background, tidak ikut ke-cancel betulan) atau sudah
    // `ReadyToInstall` (APK SUDAH lengkap di cache). Reset ke Idle di momen itu SIA-SIA membuang
    // progres asli, dan `checkForUpdate()` di baris atas bakal jalan LAGI dari nol tiap sheet
    // dibuka ulang — user kelihatannya "harus unduh ulang dari awal" walau APK sebenarnya sudah
    // ada/lengkap di cache. FIX: skip checkForUpdate() (on-enter) & reset() (on-dispose) SAMA
    // SEKALI kalau state saat ini `Downloading` atau `ReadyToInstall` — 2 state itu representasi
    // kerja nyata (unduhan jalan/APK jadi) yang TIDAK BOLEH hilang cuma krn sheet ke-tutup. State
    // lain (Idle/Checking/UpToDate/Available/Error) — 0 perubahan perilaku, tetap cek ulang tiap
    // buka & reset tiap tutup seperti sebelumnya (tidak ada progres berarti yang bisa hilang).
    DisposableEffect(Unit) {
        val stateOnEnter = UpdateManager.state.value
        if (stateOnEnter !is UpdateManager.UpdateState.Downloading &&
            stateOnEnter !is UpdateManager.UpdateState.ReadyToInstall &&
            stateOnEnter !is UpdateManager.UpdateState.Installing
        ) {
            UpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
        }
        onDispose {
            val stateOnExit = UpdateManager.state.value
            if (stateOnExit !is UpdateManager.UpdateState.Downloading &&
                stateOnExit !is UpdateManager.UpdateState.ReadyToInstall &&
                stateOnExit !is UpdateManager.UpdateState.Installing
            ) {
                UpdateManager.reset()
            }
        }
    }

    // Panel di tengah layar dengan fade masuk/keluar; [onDismiss] dipanggil setelah fade keluar selesai.
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val close = { visible.targetState = false }
    if (visible.isIdle && !visible.currentState && !visible.targetState) {
        LaunchedEffect(Unit) { currentOnDismiss() }
    }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // Animasi & peredupan bawaan jendela dimatikan: scrim dan panel memudar bersama.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }
        AnimatedVisibility(visibleState = visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .pointerInput(Unit) { detectTapGestures { close() } }
                )
                Surface(
                    modifier = Modifier
                        .safeDrawingPadding()
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .pointerInput(Unit) { detectTapGestures { } },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Text("Cek Update", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Versi terpasang: ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        AnimatedContent(
                            targetState = state,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                            contentKey = { it::class },
                            label = "update_state"
                        ) { s ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                when (s) {
                                    is UpdateManager.UpdateState.Idle,
                                    is UpdateManager.UpdateState.Checking -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("Mengecek rilis terbaru di GitHub…")
                                        }
                                    }
                                    is UpdateManager.UpdateState.UpToDate -> {
                                        StatusBanner(
                                            color = MaterialTheme.colorScheme.tertiary,
                                            icon = Icons.Default.CheckCircle,
                                            text = "Sudah versi terbaru (${s.currentVersion})"
                                        )
                                    }
                                    is UpdateManager.UpdateState.Available -> {
                                        Text("Update tersedia: ${s.release.tagName}", style = MaterialTheme.typography.bodyMedium)
                                        // Batch 156 — catatan rilis (pesan commit git HEAD, lihat GitHubReleaseChecker.kt
                                        // & build.yml "Create GitHub Release"). Blank check WAJIB: rilis lama pra-Batch
                                        // 156 tidak punya body sama sekali, section ini harus hilang total (bukan
                                        // nampilin kotak kosong) daripada terlihat rusak/setengah-jadi.
                                        if (s.release.releaseNotes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            // Batch 277 — release_notes.txt (build.yml) sekarang diawali baris
                                            // "v1.3.14-run276 (e4ea7ca)" + baris kosong SEBELUM pesan commit
                                            // (biar halaman web GitHub Release lebih informatif, bukan cuma pesan
                                            // commit polos). Prefix itu REDUNDAN di sini — "Update tersedia:
                                            // ${tagName}" di atas SUDAH menampilkan info versi yang sama persis.
                                            // `substringAfter("\n\n", releaseNotes)` buang prefix itu SEBELUM
                                            // baris kosong pertama; fallback ke `releaseNotes` utuh kalau tidak
                                            // ketemu separator (rilis lama pra-Batch-277 belum punya format ini).
                                            Text(
                                                s.release.releaseNotes.substringAfter("\n\n", s.release.releaseNotes),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(shape = themedControlShape(), onClick = { UpdateManager.downloadAndPrepareInstall(context, s.release) }) {
                                            Icon(Icons.Default.SystemUpdate, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Unduh & Instal")
                                        }
                                    }
                                    is UpdateManager.UpdateState.Downloading -> {
                                        Text("Mengunduh… ${s.progressPercent}%", style = MaterialTheme.typography.bodyMedium)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { s.progressPercent / 100f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    is UpdateManager.UpdateState.ReadyToInstall -> {
                                        StatusBanner(
                                            color = MaterialTheme.colorScheme.tertiary,
                                            icon = Icons.Default.CheckCircle,
                                            text = "Unduhan selesai — siap instal"
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        // Posisi putar disimpan tepat sebelum pasang; panel ditutup agar snackbar terlihat.
                                        Button(shape = themedControlShape(), onClick = {
                                                PlaybackService.requestPositionFlush(context)
                                                UpdateManager.install(context, s.apkFile)
                                                close()
                                        }) {
                                            Text("Pasang Sekarang")
                                        }
                                    }
                                    is UpdateManager.UpdateState.Installing -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("Memasang…")
                                        }
                                    }
                                    is UpdateManager.UpdateState.Error -> {
                                        StatusBanner(
                                            color = MaterialTheme.colorScheme.error,
                                            icon = Icons.Default.Error,
                                            text = s.message
                                        )
                                        // Batch 708 — log v707: DNS gagal 18:03:10 lalu pengguna menutup+membuka ulang sheet (4 dtk) agar bisa mencoba lagi;
                                        // status Error sebelumnya tanpa aksi. Cek ulang -> Available -> "Unduh & Instal".
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedButton(shape = themedControlShape(), onClick = { UpdateManager.checkForUpdate(BuildConfig.VERSION_NAME) }) {
                                            Text("Coba lagi")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    // Batch 165 — delegates to the shared ResultBanner (Bare style) so this and the 2 other
    // hand-duplicated result-banner implementations (BackupRestoreSheet/DiagnosticLogSheet,
    // SignatureMatcherSheet) can't silently drift apart again. Same look as before: no
    // background, just icon+gap+text, kept minimal on purpose since this sits inside a
    // multi-step stepper (Checking→Available→Downloading→ReadyToInstall→Error) next to a
    // progress bar/button — a full banner would compete with those visually.
    ResultBanner(
        style = ResultBannerStyle.Bare,
        icon = icon,
        text = text,
        containerColor = color,
        contentColor = color
    )
}
