package com.rudi.audioplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.data.lyrics.LyricsRepository
import com.rudi.audioplayer.ui.theme.Motion
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import kotlinx.coroutines.launch

/** false = halaman tab tersusun tetapi tak tampil (pager): handler kembali miliknya harus diam. */
internal val LocalTabPageActive = compositionLocalOf { true }

// Batch 742 — SettingsScreen = CANGKANG: pemilik state/sheet/dialog + perute HUB <-> sub-halaman. Tampilan tiap halaman
// ada di SettingsPages.kt, komponennya di SettingsComponents.kt. Tanda tangan fungsi ini TIDAK berubah (MainActivity
// tak disentuh); semua callback tetap dipanggil persis seperti sebelumnya.
@Composable
fun SettingsScreen(
    currentThemeIdentity: ThemeIdentity,
    currentThemeMode: ThemeMode,
    onSelectThemeIdentity: (ThemeIdentity) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    lockEnabled: Boolean,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onSetPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    shakeToSkipEnabled: Boolean,
    onToggleShakeToSkip: (Boolean) -> Unit,
    radioAutoContinueEnabled: Boolean,
    onToggleRadioAutoContinue: (Boolean) -> Unit,
    floatingBubbleEnabled: Boolean,
    onToggleFloatingBubble: (Boolean) -> Unit,
    silenceSkipEnabled: Boolean,
    onToggleSilenceSkip: (Boolean) -> Unit,
    onInfoMessage: (String) -> Unit,
    onOpenStats: () -> Unit,
    // Gap List #2 (Duplicate Detection). songs = current in-memory library snapshot (same
    // source LibraryScreen/StatsDashboard use), onDeleteSongs reuses MainActivity's existing
    // deleteSongsFromDevice — no new deletion path, just a new manual entry point into it.
    songs: List<Song> = emptyList(),
    onDeleteSongs: (List<Song>) -> Unit = {}
) {
    // Batch 544 — T11 (layar ke-3): HANYA flag ringan yang tahan rotasi (`rememberSaveable`): log
    // diagnostik (read-only), konfirmasi hapus cache lirik. SENGAJA tetap `remember`: Vault (konten aman),
    // DuplicateFinder (scan berat), UpdateCheck (cek jaringan saat masuk), BackupRestore + SignatureMatcher
    // (state hasil SAF/payload ikut hilang bila sheet dibuka ulang).
    // Batch 742 — flag sheet tetap di sini (bukan di tiap halaman) supaya sheet yang terbuka tidak hilang saat
    // transisi halaman; halaman aktif juga `rememberSaveable` (tahan rotasi/proses dibuat ulang).
    var showSignatureMatcher by remember { mutableStateOf(false) }
    var showDiagnosticLog by rememberSaveable { mutableStateOf(false) }
    var showBackupRestore by remember { mutableStateOf(false) }
    var showDuplicateFinder by remember { mutableStateOf(false) }
    var showVault by remember { mutableStateOf(false) }
    var showUpdateCheck by remember { mutableStateOf(false) }
    var showClearLyricsCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.HUB) }
    val hubListState = rememberLazyListState()

    // Batch 247 — Lyrics offline-first 4/4b. Pola sama Vault/Duplicate/Backup di file ini:
    // cache lirik dibersihkan LANGSUNG dari sini pakai LocalContext, bukan di-hoist ke MainActivity.
    // Batch 659 — saklar "Prefetch Lirik Saat WiFi" + state-nya dicabut (permintaan user).
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Tombol/gestur kembali sistem menutup sub-halaman dulu (kembali ke hub); di hub dibiarkan ke perilaku bawaan app.
    BackHandler(enabled = page != SettingsPage.HUB && LocalTabPageActive.current) { page = page.parent }

    AnimatedContent(
        targetState = page,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            // Gerak push/pop hierarkis ala iOS (durasi + kurva sama dengan drill-down Statistik di MainActivity):
            // hub -> halaman = masuk dari kanan, halaman bergeser sedikit ke kiri; kebalikannya saat kembali.
            val duration = Motion.DURATION_EMPHASIZED
            val easing = Motion.IosEasing
            val forward = targetState.parent == initialState
            val enter = slideInHorizontally(
                animationSpec = tween(duration, easing = easing),
                initialOffsetX = { width -> if (forward) width / 4 else -width / 6 }
            ) + fadeIn(animationSpec = tween(duration, easing = easing))
            val exit = slideOutHorizontally(
                animationSpec = tween(duration, easing = easing),
                targetOffsetX = { width -> if (forward) -width / 6 else width / 4 }
            ) + fadeOut(animationSpec = tween(duration, easing = easing))
            enter togetherWith exit
        },
        label = "settingsPage"
    ) { target ->
        val goBack = { page = target.parent }
        when (target) {
            SettingsPage.HUB -> SettingsHub(
                listState = hubListState,
                appearanceStatus = themeSummary(currentThemeIdentity, currentThemeMode),
                securityStatus = securitySummary(lockEnabled, biometricEnabled, biometricAvailable),
                onOpen = { page = it }
            )

            SettingsPage.PERSONAL -> PersonalCategoryPage(
                appearanceStatus = themeSummary(currentThemeIdentity, currentThemeMode),
                playbackStatus = playbackSummary(
                    listOf(
                        shakeToSkipEnabled,
                        floatingBubbleEnabled,
                        radioAutoContinueEnabled,
                        silenceSkipEnabled
                    ).count { it }
                ),
                onOpen = { page = it },
                onBack = goBack
            )

            SettingsPage.PRIVACY -> PrivacyCategoryPage(
                securityStatus = securitySummary(lockEnabled, biometricEnabled, biometricAvailable),
                onOpen = { page = it },
                onBack = goBack
            )

            SettingsPage.MORE -> MoreCategoryPage(onOpen = { page = it }, onBack = goBack)

            SettingsPage.APPEARANCE -> AppearancePage(
                currentThemeIdentity = currentThemeIdentity,
                currentThemeMode = currentThemeMode,
                onSelectThemeIdentity = onSelectThemeIdentity,
                onSelectThemeMode = onSelectThemeMode,
                onBack = goBack
            )

            SettingsPage.PLAYBACK -> PlaybackPage(
                shakeToSkipEnabled = shakeToSkipEnabled,
                onToggleShakeToSkip = onToggleShakeToSkip,
                floatingBubbleEnabled = floatingBubbleEnabled,
                onToggleFloatingBubble = onToggleFloatingBubble,
                radioAutoContinueEnabled = radioAutoContinueEnabled,
                onToggleRadioAutoContinue = onToggleRadioAutoContinue,
                silenceSkipEnabled = silenceSkipEnabled,
                onToggleSilenceSkip = onToggleSilenceSkip,
                onBack = goBack
            )

            SettingsPage.SECURITY -> SecurityPage(
                lockEnabled = lockEnabled,
                biometricEnabled = biometricEnabled,
                biometricAvailable = biometricAvailable,
                onSetPin = onSetPin,
                onDisableLock = onDisableLock,
                onToggleBiometric = onToggleBiometric,
                onOpenVault = { showVault = true },
                onBack = goBack
            )

            SettingsPage.LIBRARY_DATA -> LibraryDataPage(
                onOpenStats = onOpenStats,
                onOpenDuplicateFinder = { showDuplicateFinder = true },
                onOpenBackupRestore = { showBackupRestore = true },
                onClearLyricsCache = { showClearLyricsCacheConfirm = true },
                onBack = goBack
            )

            SettingsPage.GUIDE -> GuidePage(onBack = goBack)
            SettingsPage.ABOUT -> AboutPage(
                onCheckUpdate = { showUpdateCheck = true },
                onBack = goBack
            )

            SettingsPage.PERMISSIONS -> PermissionDashboardPage(
                onOpenEngine = { page = SettingsPage.ENGINE },
                onBack = goBack
            )

            SettingsPage.ENGINE -> EnginePanelPage(onBack = goBack)

            SettingsPage.DEVELOPER -> DeveloperPage(
                onOpenSignatureMatcher = { showSignatureMatcher = true },
                onOpenDiagnosticLog = { showDiagnosticLog = true },
                onBack = goBack
            )
        }
    }

    if (showSignatureMatcher) {
        SignatureMatcherSheet(onDismiss = { showSignatureMatcher = false }, onInfoMessage = onInfoMessage)
    }
    if (showDiagnosticLog) {
        DiagnosticLogSheet(onDismiss = { showDiagnosticLog = false }, onInfoMessage = onInfoMessage)
    }
    if (showBackupRestore) {
        BackupRestoreSheet(onDismiss = { showBackupRestore = false }, onInfoMessage = onInfoMessage)
    }
    if (showUpdateCheck) {
        UpdateCheckSheet(onDismiss = { showUpdateCheck = false })
    }

    if (showDuplicateFinder) {
        DuplicateFinderSheet(
            songs = songs,
            onDismiss = { showDuplicateFinder = false },
            onDeleteSongs = onDeleteSongs
        )
    }

    if (showVault) {
        VaultSheet(
            songs = songs,
            onDismiss = { showVault = false }
        )
    }

    if (showClearLyricsCacheConfirm) {
        // Batch 247 — pola identik showDisableLockConfirm (AppLockSection): AlertDialog
        // konfirmasi buat aksi destruktif, TextButton warna error di confirmButton.
        AlertDialog(
            onDismissRequest = { showClearLyricsCacheConfirm = false },
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Hapus Cache Lirik?") },
            text = {
                Text(
                    "Semua lirik tersimpan offline akan dihapus. Lirik akan diunduh ulang " +
                        "otomatis saat lagu terkait diputar lagi (butuh koneksi internet).",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        LyricsRepository(context).clearCache()
                        onInfoMessage("Cache lirik dihapus")
                    }
                    showClearLyricsCacheConfirm = false
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearLyricsCacheConfirm = false }) { Text("Batal") }
            }
        )
    }
}
