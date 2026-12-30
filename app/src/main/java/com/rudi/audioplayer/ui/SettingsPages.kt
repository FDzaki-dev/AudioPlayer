package com.rudi.audioplayer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.BuildConfig
import com.rudi.audioplayer.data.PowerSavingStore
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.ui.theme.neuRowTile
import com.rudi.audioplayer.ui.theme.resolveIsDark
import com.rudi.audioplayer.util.RecentsGuard

// Batch 742 — Pengaturan = HUB (daftar kategori) + 6 sub-halaman. Dulu satu LazyColumn ~20 layar-tinggi yang mencampur
// tema, saklar pemutaran, alat, keamanan, developer, dan info versi. Kini tiap kategori punya halaman sendiri; hub hanya
// memuat 6 baris berringkasan (nilai tema, jumlah fitur aktif, status kunci) sehingga muat satu layar tanpa gulir.
// Logika/aksi/state TIDAK berubah: semua callback + sheet tetap dimiliki `SettingsScreen` (SettingsScreen.kt).

internal enum class SettingsPage(val title: String) {
    HUB("Pengaturan"),
    PERSONAL("Personalisasi"),
    PRIVACY("Privasi & Data"),
    MORE("Bantuan & Info"),
    APPEARANCE("Tampilan & Tema"),
    PLAYBACK("Pemutaran"),
    SECURITY("Keamanan & Privasi"),
    LIBRARY_DATA("Perpustakaan & Data"),
    ABOUT("Tentang & Update"),
    GUIDE("Panduan SONIX"),
    DEVELOPER("Developer"),
    PERMISSIONS("Dashboard Perizinan"),
    ENGINE("Instrumentasi Engine")
}

/** Tujuan tombol kembali: halaman detail -> hub kategorinya -> hub utama. */
internal val SettingsPage.parent: SettingsPage
    get() = when (this) {
        SettingsPage.APPEARANCE, SettingsPage.PLAYBACK -> SettingsPage.PERSONAL
        SettingsPage.SECURITY, SettingsPage.PERMISSIONS, SettingsPage.LIBRARY_DATA -> SettingsPage.PRIVACY
        SettingsPage.ABOUT, SettingsPage.GUIDE, SettingsPage.DEVELOPER -> SettingsPage.MORE
        SettingsPage.ENGINE -> SettingsPage.PERMISSIONS
        SettingsPage.HUB, SettingsPage.PERSONAL, SettingsPage.PRIVACY, SettingsPage.MORE -> SettingsPage.HUB
    }

private const val PLAYBACK_TOGGLE_COUNT = 4
private const val EYEBROW = "PENGATURAN"

/**
 * Tema yang selalu gelap dan mengabaikan pilihan mode (lihat `colorsFor()` di Theme.kt: `CALM_RETRO`, `AURORA`, `SPACE`
 * memakai satu palet gelap untuk kedua mode, dan deskripsinya menyebut "selalu gelap").
 */
internal val ThemeIdentity.alwaysDark: Boolean
    get() = this == ThemeIdentity.CALM_RETRO || this == ThemeIdentity.AURORA || this == ThemeIdentity.SPACE ||
        this == ThemeIdentity.SYNTHWAVE

// Batch 760 — `alwaysLight` (Batch 759, Klein Brutalist terkunci terang) DIHAPUS: Klein kini otonom di kedua mode, jadi satu-satunya
// tema terkunci tinggal yang `alwaysDark`.
private fun lockedTone(identity: ThemeIdentity): String? = if (identity.alwaysDark) "gelap" else null

internal fun themeTagline(identity: ThemeIdentity): String =
    lockedTone(identity)?.let { "Selalu $it" } ?: "Terang & gelap"

internal fun themeSummary(identity: ThemeIdentity, mode: ThemeMode): String {
    val tone = lockedTone(identity)
    return "${identity.displayName} · ${if (tone != null) "Selalu $tone" else mode.displayName}"
}

internal fun themeModeFootnote(identity: ThemeIdentity): String {
    val tone = lockedTone(identity) ?: return "Berlaku untuk tema yang sedang dipilih."
    return "${identity.displayName} selalu tampil $tone — pilihan mode berlaku saat memakai tema lain."
}

internal fun playbackSummary(enabledCount: Int, total: Int = PLAYBACK_TOGGLE_COUNT): String = when {
    enabledCount <= 0 -> "Semua nonaktif"
    enabledCount >= total -> "Semua aktif"
    else -> "$enabledCount dari $total aktif"
}

internal fun securitySummary(lockEnabled: Boolean, biometricEnabled: Boolean, biometricAvailable: Boolean): String = when {
    !lockEnabled -> "Kunci PIN nonaktif"
    biometricEnabled && biometricAvailable -> "Kunci PIN + sidik jari aktif"
    else -> "Kunci PIN aktif"
}

/** Hub utama: tiga kategori, masing-masing berjudul fungsi dan berwarna sendiri; Dukungan paling ringan. */
@Composable
internal fun SettingsHub(listState: LazyListState, onOpen: (SettingsPage) -> Unit) {
    SettingsPageScaffold(eyebrow = "SONIX", title = SettingsPage.HUB.title, onBack = null, state = listState) {
        item(key = "personal") {
            SettingsGroup(title = "Tampilan & suara") {
                SettingsNavRow(
                    icon = Icons.Default.Palette,
                    title = SettingsPage.PERSONAL.title,
                    subtitle = "Tema, skin widget & bubble, pemutaran",
                    onClick = { onOpen(SettingsPage.PERSONAL) },
                    emphasis = true,
                    accent = MaterialTheme.colorScheme.primary
                )
            }
        }
        item(key = "privacy") {
            SettingsGroup(title = "Keamanan & data") {
                SettingsNavRow(
                    icon = Icons.Default.Lock,
                    title = SettingsPage.PRIVACY.title,
                    subtitle = "Kunci aplikasi, izin, dan pustaka lagu",
                    onClick = { onOpen(SettingsPage.PRIVACY) },
                    emphasis = true,
                    accent = MaterialTheme.colorScheme.tertiary
                )
            }
        }
        item(key = "more") {
            SettingsGroup(title = "Dukungan") {
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = SettingsPage.MORE.title,
                    subtitle = "Pembaruan aplikasi dan panduan",
                    onClick = { onOpen(SettingsPage.MORE) },
                    emphasis = false,
                    accent = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
internal fun PersonalCategoryPage(
    appearanceStatus: String,
    playbackStatus: String,
    onOpen: (SettingsPage) -> Unit,
    onBack: () -> Unit
) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.PERSONAL.title, onBack = onBack) {
        item(key = "personal") {
            SettingsGroup(title = "Aplikasi") {
                SettingsNavRow(
                    icon = Icons.Default.Palette,
                    title = SettingsPage.APPEARANCE.title,
                    subtitle = appearanceStatus,
                    onClick = { onOpen(SettingsPage.APPEARANCE) },
                    emphasis = true
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.Headphones,
                    title = SettingsPage.PLAYBACK.title,
                    subtitle = playbackStatus,
                    onClick = { onOpen(SettingsPage.PLAYBACK) },
                    emphasis = true
                )
            }
        }
        item(key = "surface_skin") { SurfaceSkinHub() }
    }
}

@Composable
internal fun PrivacyCategoryPage(securityStatus: String, onOpen: (SettingsPage) -> Unit, onBack: () -> Unit) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.PRIVACY.title, onBack = onBack) {
        item(key = "privacy") {
            SettingsGroup {
                SettingsNavRow(
                    icon = Icons.Default.Lock,
                    title = SettingsPage.SECURITY.title,
                    subtitle = securityStatus,
                    onClick = { onOpen(SettingsPage.SECURITY) },
                    emphasis = true
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.VerifiedUser,
                    title = SettingsPage.PERMISSIONS.title,
                    subtitle = "Status izin dan instrumentasi engine",
                    onClick = { onOpen(SettingsPage.PERMISSIONS) },
                    emphasis = true
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.LibraryMusic,
                    title = SettingsPage.LIBRARY_DATA.title,
                    subtitle = "Statistik, duplikat, cadangan, cache lirik",
                    onClick = { onOpen(SettingsPage.LIBRARY_DATA) },
                    emphasis = true
                )
            }
        }
    }
}

@Composable
internal fun MoreCategoryPage(onOpen: (SettingsPage) -> Unit, onBack: () -> Unit) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.MORE.title, onBack = onBack) {
        item(key = "more") {
            SettingsGroup {
                SettingsNavRow(
                    icon = Icons.Default.SystemUpdate,
                    title = SettingsPage.ABOUT.title,
                    subtitle = "SONIX v${BuildConfig.VERSION_NAME}",
                    onClick = { onOpen(SettingsPage.ABOUT) },
                    emphasis = true
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = SettingsPage.GUIDE.title,
                    subtitle = "Cara pakai semua fitur, tampilkan lagi tips",
                    onClick = { onOpen(SettingsPage.GUIDE) },
                    emphasis = true
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.BugReport,
                    title = SettingsPage.DEVELOPER.title,
                    subtitle = "Signature APK, log diagnostik, eksperimen daya",
                    onClick = { onOpen(SettingsPage.DEVELOPER) },
                    emphasis = true
                )
            }
        }
    }
}

@Composable
internal fun AppearancePage(
    currentThemeIdentity: ThemeIdentity,
    currentThemeMode: ThemeMode,
    onSelectThemeIdentity: (ThemeIdentity) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onBack: () -> Unit
) {
    var showBackdrops by rememberSaveable { mutableStateOf(false) }
    if (showBackdrops) {
        ThemeBackgroundPreview(
            initial = currentThemeIdentity,
            initialDark = resolveIsDark(currentThemeMode),
            onDismiss = { showBackdrops = false }
        )
    }
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.APPEARANCE.title, onBack = onBack) {
        item(key = "backdrops") {
            SettingsGroup(title = "Latar Tema") {
                SettingsNavRow(
                    icon = Icons.Default.Palette,
                    title = "Pratinjau Latar Penuh",
                    subtitle = "Lihat latar tiap tema selayar penuh",
                    onClick = { showBackdrops = true }
                )
            }
        }
        item(key = "mode") {
            SettingsGroup(title = "Mode", footer = themeModeFootnote(currentThemeIdentity)) {
                ThemeModeSelector(currentThemeMode = currentThemeMode, onSelectThemeMode = onSelectThemeMode)
            }
        }
        item(key = "identity") {
            ThemeIdentitySection(
                currentIdentity = currentThemeIdentity,
                isDark = resolveIsDark(currentThemeMode),
                onSelect = onSelectThemeIdentity
            )
        }
    }
}

@Composable
internal fun PlaybackPage(
    shakeToSkipEnabled: Boolean,
    onToggleShakeToSkip: (Boolean) -> Unit,
    floatingBubbleEnabled: Boolean,
    onToggleFloatingBubble: (Boolean) -> Unit,
    radioAutoContinueEnabled: Boolean,
    onToggleRadioAutoContinue: (Boolean) -> Unit,
    silenceSkipEnabled: Boolean,
    onToggleSilenceSkip: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.PLAYBACK.title, onBack = onBack) {
        item(key = "control") {
            SettingsGroup(
                title = "Gestur & Kontrol",
                footer = "Mini Player Mengambang butuh izin \"tampil di atas app lain\" — diminta lewat pengaturan " +
                    "sistem saat dinyalakan."
            ) {
                SettingsSwitchRow(
                    icon = Icons.Default.Vibration,
                    title = "Goyang untuk Lagu Berikutnya",
                    subtitle = "Aktif hanya saat sedang memutar musik",
                    checked = shakeToSkipEnabled,
                    onCheckedChange = onToggleShakeToSkip
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.PictureInPictureAlt,
                    title = "Mini Player Mengambang (Bubble)",
                    subtitle = "Kontrol play/pause/next di atas app lain mana pun",
                    checked = floatingBubbleEnabled,
                    onCheckedChange = onToggleFloatingBubble
                )
            }
        }
        item(key = "flow") {
            SettingsGroup(
                title = "Alur Pemutaran",
                footer = "Lewati Keheningan memakai deteksi bawaan Media3 (belum ada slider sensitivitas) dan bisa " +
                    "memotong intro/outro yang memang senyap secara musikal — coba dulu, matikan lagi kalau terasa " +
                    "mengganggu."
            ) {
                SettingsSwitchRow(
                    icon = Icons.Default.Radio,
                    title = "Lanjutkan Otomatis (Radio)",
                    subtitle = "Saat antrean habis, putar lagu lain dari library alih-alih berhenti",
                    checked = radioAutoContinueEnabled,
                    onCheckedChange = onToggleRadioAutoContinue
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Default.FastForward,
                    title = "Lewati Keheningan Otomatis",
                    subtitle = "Percepat bagian hening saat lagu diputar",
                    checked = silenceSkipEnabled,
                    onCheckedChange = onToggleSilenceSkip
                )
            }
        }
        item(key = "recents") { RecentsFlagGroup() }
    }
}

@Composable
internal fun SecurityPage(
    lockEnabled: Boolean,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onSetPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenVault: () -> Unit,
    onBack: () -> Unit
) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.SECURITY.title, onBack = onBack) {
        item(key = "lock") {
            SettingsGroup(title = "Kunci Aplikasi") {
                AppLockSection(
                    lockEnabled = lockEnabled,
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    onSetPin = onSetPin,
                    onDisableLock = onDisableLock,
                    onToggleBiometric = onToggleBiometric
                )
            }
        }
        item(key = "vault") {
            SettingsGroup(title = "Privasi") {
                SettingsNavRow(
                    icon = Icons.Default.VisibilityOff,
                    title = "Vault Lagu Privat",
                    subtitle = "Sembunyikan lagu tertentu total dari Beranda/Library, dilindungi PIN sendiri",
                    onClick = onOpenVault
                )
            }
        }
    }
}

@Composable
internal fun LibraryDataPage(
    onOpenStats: () -> Unit,
    onOpenDuplicateFinder: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onClearLyricsCache: () -> Unit,
    onBack: () -> Unit
) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.LIBRARY_DATA.title, onBack = onBack) {
        item(key = "library") {
            SettingsGroup(title = "Perpustakaan") {
                SettingsNavRow(
                    icon = Icons.Default.QueryStats,
                    title = "Statistik Dengar",
                    subtitle = "Total putar, tren mingguan, artis favorit, jam favorit",
                    onClick = onOpenStats
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.ContentCopy,
                    title = "Deteksi File Duplikat",
                    subtitle = "Cari lagu/file kembar di library — hapus manual, tidak ada yang otomatis",
                    onClick = onOpenDuplicateFinder
                )
            }
        }
        item(key = "data") {
            SettingsGroup(title = "Data & Penyimpanan") {
                SettingsNavRow(
                    icon = Icons.Default.SettingsBackupRestore,
                    title = "Cadangkan & Pulihkan",
                    subtitle = "Simpan playlist, favorit, rating & pengaturan ke 1 file lokal",
                    onClick = onOpenBackupRestore
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "Hapus Cache Lirik",
                    subtitle = "Bersihkan semua lirik tersimpan offline — akan diunduh ulang saat lagu diputar lagi",
                    onClick = onClearLyricsCache,
                    destructive = true,
                    showChevron = false
                )
            }
        }
    }
}

@Composable
internal fun AboutPage(onCheckUpdate: () -> Unit, onBack: () -> Unit) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.ABOUT.title, onBack = onBack) {
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SettingsEdge, end = SettingsEdge, bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .neuRowTile(shape = CircleShape, elevation = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("SONIX", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(2.dp))
                // Batch 36 — hanya versionName (unik + naik terus, basis jumlah commit git); "(build N)" dibuang.
                Text("Versi ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Dibuat untuk didengarkan sepenuhnya offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        item(key = "update") {
            // Release Downloader Spec — satu-satunya tempat app ini menyentuh jaringan, hanya saat baris ini ditekan
            // manual (tidak pernah otomatis di background).
            SettingsGroup(
                title = "Pembaruan",
                footer = "Cek versi APK terbaru dari GitHub Release — satu-satunya koneksi internet di app ini, dan " +
                    "hanya berjalan saat ditekan."
            ) {
                SettingsNavRow(
                    icon = Icons.Default.SystemUpdate,
                    title = "Cek Update",
                    onClick = onCheckUpdate
                )
            }
        }
    }
}

@Composable
internal fun DeveloperPage(
    onOpenSignatureMatcher: () -> Unit,
    onOpenDiagnosticLog: () -> Unit,
    onBack: () -> Unit
) {
    SettingsPageScaffold(eyebrow = EYEBROW, title = SettingsPage.DEVELOPER.title, onBack = onBack) {
        item(key = "tools") {
            SettingsGroup(
                title = "Alat Developer",
                footer = "Bukan untuk penggunaan sehari-hari — Cek Signature APK dipakai untuk mengecek APK sebelum " +
                    "instal update manual; Log Diagnostik menampilkan catatan error & crash yang tersimpan di HP."
            ) {
                SettingsNavRow(
                    icon = Icons.Default.Fingerprint,
                    title = "Cek Signature APK",
                    onClick = onOpenSignatureMatcher
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Default.BugReport,
                    title = "Log Diagnostik",
                    onClick = onOpenDiagnosticLog
                )
            }
        }
        // Batch 744 — dipindah dari dialog Pengaturan Putar (Now Playing): saklar uji bukan kontrol harian pendengar.
        item(key = "exp_power") { PowerFlagsGroup() }
        item(key = "exp_focus_display") { FocusDisplayFlagsGroup() }
    }
}

// Batch 673 — saklar uji dua penghemat daya pemutaran (default ON) agar tiap perbaikan bisa dimatikan saat debugging regresi.
// Dibaca/ditulis langsung ke PowerSavingStore (ui boleh ke data, ArchUnit). Audio Offload berlaku LIVE (PlaybackService memantau
// store); Scheduling Dinamis adalah flag ExoPlayer.Builder -> berlaku setelah aplikasi dimulai ulang.
@Composable
private fun PowerFlagsGroup() {
    val context = LocalContext.current
    val store = remember(context) { PowerSavingStore(context) }
    var dynamicScheduling by remember { mutableStateOf(store.isDynamicScheduling()) }
    var audioOffload by remember { mutableStateOf(store.isAudioOffload()) }
    SettingsGroup(
        title = "Hemat Daya (Eksperimen)",
        footer = "Saklar uji agar tiap penghemat daya bisa dimatikan saat melacak regresi. Scheduling Dinamis berlaku " +
            "setelah aplikasi dimulai ulang; Audio Offload berlaku langsung."
    ) {
        SettingsSwitchRow(
            icon = Icons.Default.Schedule,
            title = "Scheduling Dinamis",
            subtitle = "Mesin pemutar tidak bangun tiap 10 md",
            checked = dynamicScheduling,
            onCheckedChange = {
                dynamicScheduling = it
                store.setDynamicScheduling(it)
            }
        )
        SettingsDivider()
        SettingsSwitchRow(
            icon = Icons.Default.Memory,
            title = "Audio Offload",
            subtitle = "Dekode lewat DSP agar CPU tidur saat layar mati. Aktif hanya bila Lewati Keheningan dan Fade Halus mati",
            checked = audioOffload,
            onCheckedChange = {
                audioOffload = it
                store.setAudioOffload(it)
            }
        )
    }
}

// Batch 713/715 — Ducking Fokus Audio (default AKTIF): lihat playback/AudioFocusDucking.kt. Batch 735 — Refresh Rate Tinggi:
// lihat util/HighRefreshMode.kt (MainActivity memantau store). Keduanya berlaku langsung.
@Composable
private fun FocusDisplayFlagsGroup() {
    val context = LocalContext.current
    val store = remember(context) { PowerSavingStore(context) }
    var duckFocus by remember { mutableStateOf(store.isDuckOnTransientFocus()) }
    var highRefresh by remember { mutableStateOf(store.isHighRefresh()) }
    SettingsGroup(
        title = "Fokus Audio & Tampilan (Eksperimen)",
        footer = "Keduanya berlaku langsung. Matikan Refresh Rate Tinggi bila baterai terasa boros."
    ) {
        SettingsSwitchRow(
            icon = Icons.AutoMirrored.Filled.VolumeDown,
            title = "Ducking Fokus Audio",
            subtitle = "Saat aplikasi lain meminta fokus sementara (mis. video), volume musik diturunkan, tidak dijeda. Panggilan tetap menjeda",
            checked = duckFocus,
            onCheckedChange = {
                duckFocus = it
                store.setDuckOnTransientFocus(it)
            }
        )
        SettingsDivider()
        SettingsSwitchRow(
            icon = Icons.Default.Speed,
            title = "Refresh Rate Tinggi",
            subtitle = "Minta layar memakai refresh rate tertinggi (mis. 120 Hz) selama aplikasi dibuka, agar gulir dan transisi tidak turun ke 60 Hz",
            checked = highRefresh,
            onCheckedChange = {
                highRefresh = it
                store.setHighRefresh(it)
            }
        )
    }
}

// Batch 770 — saklar on/off khusus "exclude from recent apps" (default AKTIF = perilaku Batch 623): lihat util/RecentsGuard.kt.
// Dibaca/ditulis langsung ke PowerSavingStore (ui boleh ke data, ArchUnit) + `RecentsGuard.onEnabledChanged` supaya berlaku LANGSUNG.
@Composable
private fun RecentsFlagGroup() {
    val context = LocalContext.current
    val store = remember(context) { PowerSavingStore(context) }
    var excludeFromRecents by remember { mutableStateOf(store.isExcludeFromRecents()) }
    SettingsGroup(
        title = "Daftar Aplikasi Terbaru (Recents)",
        footer = "Saat nyala, kartu SONIX disembunyikan dari Recents selama musik diputar (dan 10 menit setelah dijeda) agar tidak " +
            "ter-swipe tanpa sengaja — di beberapa HP swipe itu langsung mematikan musik. Buka lewat ikon launcher, notifikasi, " +
            "widget, atau bubble. Tombol \"hapus semua\" bawaan HP tetap bisa menutup aplikasi. Berlaku langsung."
    ) {
        SettingsSwitchRow(
            icon = Icons.Default.VisibilityOff,
            title = "Sembunyikan dari Recents Saat Memutar",
            subtitle = "Kartu aplikasi tak muncul di daftar aplikasi terbaru selama musik main",
            checked = excludeFromRecents,
            onCheckedChange = {
                excludeFromRecents = it
                store.setExcludeFromRecents(it)
                RecentsGuard.onEnabledChanged(context, it)
            }
        )
    }
}
