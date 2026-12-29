package com.rudi.audioplayer

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.fadeIn
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import com.rudi.audioplayer.ui.adaptive.AppWidthClass
import com.rudi.audioplayer.ui.adaptive.rememberAppWidthClass
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
// Batch 449 — `selectable` (kontrak resmi Compose Foundation, param `indication` eksplisit) +
// `Role` (semantics aksesibilitas Tab) — pengganti langsung `NavigationBarItem` M3 yang dihapus
// dari 3 titik pemakaian `bottomBar` (root cause kilatan kotak abu-abu, lihat komentar panjang
// di `CustomNavBarTabItem`, dekat `GlassTabIcon`).
import androidx.compose.foundation.selection.selectable
// Batch 439 — 4 import baru, semua utk 1 tujuan: matikan ripple Android bawaan di 3
// NavigationBarItem tab bawah tanpa mengganti mekanisme klik (lihat `NoRippleIndication` +
// pemakaiannya di `bottomBar`). `LocalIndication` (dipakai internal semua komponen
// selectable/clickable Compose Foundation, termasuk `NavigationBarItem`), `InteractionSource`
// = tipe parameter kontrak itu (beda dari `MutableInteractionSource` di atas yang sudah lama
// dipakai — itu implementasi konkretnya), `ContentDrawScope` = receiver wajib method `draw()`.
// Batch 440 — trigger `log_fail_424.zip`: `Indication`/`IndicationInstance` (kontrak lama)
// DIHAPUS dari sini, `compileDebugKotlin`/`compileReleaseKotlin` FAILED (bukan cuma warning —
// versi Compose Foundation di compose-bom 2026.04.01 sudah menaikkan level deprecation
// interface itu jadi ERROR, bukan lagi WARNING). Diganti `IndicationNodeFactory`
// (`NoRippleIndication` di bawah) — kontrak pengganti resmi berbasis `Modifier.Node`, 0 API
// publik lain disentuh, 0 perubahan behavior (masih murni `drawContent()` kosong).
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
// Batch 555 — impor `drawWithContent`/`drawBehind` DIHAPUS: pill tab-bar (Batch 446/448) dan garis catch-light
// (Batch 40) tak lagi digambar di sini; depth bilah tab = `neuTrough()` + `neuSlidingKey()` (ui/theme/TactileDepth.kt).
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.view.WindowCompat
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rudi.audioplayer.bubble.FloatingBubbleService
import com.rudi.audioplayer.playback.PlayerViewModel
import com.rudi.audioplayer.data.AppLockStore
import com.rudi.audioplayer.data.LastTabStore
import com.rudi.audioplayer.data.LockRetention
import com.rudi.audioplayer.data.LockRetentionPolicy
import com.rudi.audioplayer.data.PowerSavingStore
import com.rudi.audioplayer.util.AmbientMotion
import com.rudi.audioplayer.util.FrameMonitor
import com.rudi.audioplayer.util.FrameScreenLabel
import com.rudi.audioplayer.util.HighRefreshMode
import com.rudi.audioplayer.util.RecentsGuard
import com.rudi.audioplayer.util.StartupTrace
import com.rudi.audioplayer.ui.HomeScreen
import com.rudi.audioplayer.ui.LockScreen
import com.rudi.audioplayer.ui.LibraryScreen
import com.rudi.audioplayer.ui.LocalSongTagSaver
import com.rudi.audioplayer.ui.SettingsScreen
import com.rudi.audioplayer.ui.StatsDashboardScreen
import com.rudi.audioplayer.ui.FloatingMiniPlayer
import com.rudi.audioplayer.ui.MiniPlayerBar
import com.rudi.audioplayer.ui.NowPlayingScreen
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.bouncyPress
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.ui.theme.AudioPlayerTheme
import com.rudi.audioplayer.ui.theme.resolveIsDark
import com.rudi.audioplayer.ui.theme.MidnightBlue
import com.rudi.audioplayer.ui.theme.MidnightBlueAmbientAlpha
import com.rudi.audioplayer.ui.theme.MidnightBlueLightAmbientAlpha
import com.rudi.audioplayer.ui.theme.TactileLightSurfaceVariant
import com.rudi.audioplayer.ui.theme.SkeuAccent
import com.rudi.audioplayer.ui.theme.TitaniumDark
import com.rudi.audioplayer.ui.theme.SilverHighlight
import com.rudi.audioplayer.ui.theme.SkeuDarkSurfaceVariant
import com.rudi.audioplayer.ui.theme.SkeuLightSurfaceVariant
import com.rudi.audioplayer.ui.theme.SkeuAmbientAlphaDark
import com.rudi.audioplayer.ui.theme.SkeuAmbientAlphaLight
import com.rudi.audioplayer.ui.theme.SkeuEmerald
import com.rudi.audioplayer.ui.theme.SkeuLightEmerald
import com.rudi.audioplayer.ui.theme.calmGrain
import com.rudi.audioplayer.ui.theme.neuSlidingKey
import com.rudi.audioplayer.ui.theme.neuTrough
import com.rudi.audioplayer.ui.theme.auroraGlow
import com.rudi.audioplayer.ui.theme.SpaceCosmosBackdrop
import com.rudi.audioplayer.ui.theme.UltramarineWellBackdrop
import com.rudi.audioplayer.ui.theme.ThemeOrnamentBackdrop
import com.rudi.audioplayer.ui.theme.hasOrnamentBackdrop
import com.rudi.audioplayer.ui.theme.isSpaceTheme
import com.rudi.audioplayer.ui.theme.isUltramarineTheme
import com.rudi.audioplayer.ui.theme.LocalHazeState
import com.rudi.audioplayer.ui.theme.Motion
import dev.chrisbanes.haze.rememberHazeState
// Batch 435 — swipe-lintas-3-tab (Beranda/Perpustakaan/Pengaturan). Semua import di bawah
// disalin persis dari path yang SUDAH terbukti compile di ui/NowPlayingScreen.kt
// (AlbumArtHero, Batch 434) — bukan tebakan path baru.
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
// Batch 442 — fix label nav bawah terpotong/oversized (regresi Batch 439, lihat komentar
// MagnifyingTabLabel) + drag langsung di tab bar (bukan cuma tap). LocalTextStyle/blur (Batch
// 437) DILEPAS — diganti MaterialTheme.typography.labelMedium (style resmi label nav M3) +
// TextOverflow.Ellipsis (jaring pengaman); 0 blur lagi (root cause efek blur "useless" di
// screenshot user). awaitEachGesture/PointerEventPass/awaitFirstDown = drag-to-switch pada tab
// bar itu sendiri (PointerEventPass.Initial, 0 consume, 0 rebutan dgn tap/ripple NavigationBarItem).
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown

// Batch 435 — urutan resmi 3 tab bawah (sama persis urutan NavigationBarItem/NavigationRailItem
// di AppNavHost bawah: Beranda, Perpustakaan, Pengaturan). Dipakai gesture swipe untuk hitung
// tab tujuan (index±1) — SATU sumber kebenaran urutan, bukan didup di 2 tempat.
private val TAB_ROUTES = listOf("home", "library", "settings")

/** Batch 851 — arah geser antar tab menurut urutan bilah; null = bukan pindah tab (transisi lain tetap pudar). */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabSlideDirection(): AnimatedContentTransitionScope.SlideDirection? {
    val from = TAB_ROUTES.indexOf(initialState.destination.route)
    val to = TAB_ROUTES.indexOf(targetState.destination.route)
    if (from < 0 || to < 0 || from == to) return null
    return if (to > from) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
}

private fun tabSlideSpec() = tween<androidx.compose.ui.unit.IntOffset>(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing)

// Batch 657 — gerak bilah tab diukur dari video acuan (frame-by-frame 60 fps, 3 rekaman geser/tap/lepas):
// (1) KUNCI/pil = PEGAS (bukan tween): menempuh 1 tab ~220 ms dgn overshoot ~1,3% -> ζ ≈ 0,8, ω ≈ 21 rad/dtk
//     (stiffness = ω² ≈ 440). Dipakai SAMA utk tap, mengikuti jari (jeda pegas ±0,1 tab), dan menetap saat lepas.
// (2) BILAH membesar 1,05x (lebar 633->665 px, tinggi 130->136 px) selagi jari menekan, kembali saat lepas dgn
//     pegas kurang teredam (menyusut ±1,3% di bawah ukuran diam lalu pulih, overshoot ±25% -> ζ ≈ 0,42, ω ≈ 18).
// Pengganti `NavKeyEasing`/tween 300-540 ms (Batch 556: ease-out CubicBezier, durasi sebanding jarak).
private const val NAV_PILL_DAMPING = 0.8f
private const val NAV_PILL_STIFFNESS = 440f
private const val NAV_BAR_PRESS_SCALE = 1.05f
private const val NAV_BAR_PRESS_DAMPING = 0.42f
private const val NAV_BAR_PRESS_STIFFNESS = 340f

/** Batch 631 — kunci Bundle status kunci aplikasi yang dibawa lewat rotasi (lihat `MainActivity.onSaveInstanceState`). */
private const val STATE_UNLOCKED = "sonix_state_unlocked"
private const val STATE_BIOMETRIC_PROMPTED = "sonix_state_biometric_prompted"
private const val STATE_BACKGROUNDED_AT = "sonix_state_backgrounded_at" // Batch 771

/**
 * Batch 647 — kunci `SaveableStateProvider` yang membungkus `AppNavHost` di `setContent`: menyimpan back stack
 * `NavController` (tab aktif Beranda/Perpustakaan/Pengaturan) + semua `rememberSaveable` di bawahnya (mis. chip
 * tab Perpustakaan) selagi layar kunci menggantikannya.
 */
private const val APP_SAVEABLE_STATE_KEY = "sonix_app_saveable_state"

/** Batch 651 — batas aman topeng "pemulihan tab": konten NavHost TIDAK PERNAH tersembunyi lebih lama dari ini. */
private const val TAB_RESTORE_MASK_TIMEOUT_MS = 800L

// Batch 658 — jumlah frame menunggu setelah navigate() pemulihan sebelum konten ditampakkan (konten Beranda lama dilepas AnimatedContent).
private const val TAB_RESTORE_REVEAL_FRAMES = 3

private fun navKeyGlideSpec() = spring<Float>(
    dampingRatio = NAV_PILL_DAMPING,
    stiffness = NAV_PILL_STIFFNESS
)

private fun navBarPressSpec() = spring<Float>(
    dampingRatio = NAV_BAR_PRESS_DAMPING,
    stiffness = NAV_BAR_PRESS_STIFFNESS
)

class MainActivity : FragmentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlayerViewModel(applicationContext) as T
            }
        }
    }

    // Backed by Compose state so a shortcut tap (handled in onNewIntent, a plain Activity
    // callback outside the composition) can still signal the composable tree to react.
    private var pendingShortcutAction by mutableStateOf<String?>(null)

    // Re-locks whenever the app is genuinely backgrounded (NOT on config changes: onStop skips
    // the reset when isChangingConfigurations, and the value is carried across the recreated
    // Activity via onSaveInstanceState — Batch 631; the earlier claim that onStop "does not fire
    // on rotation" was wrong) — mutableState so Compose reacts immediately without needing a
    // process restart.
    private var isUnlocked by mutableStateOf(false)

    // BiometricPrompt.authenticate() called before the window actually has input focus
    // (e.g. straight from onCreate/first composition, especially with installSplashScreen()
    // still holding the splash content) can fail to show at all, silently — showBiometricPrompt()
    // below only overrides onAuthenticationSucceeded, so that failure has no visible effect.
    // Gating the auto-trigger on real window focus is what makes it reliably pop up on its own.
    private var hasWindowFocus by mutableStateOf(false)

    // Batch 516 [laporan user v515: "tab biometric fingerprint yang maksa nampilin dialog berkali-kali,
    // bagaimana dengan user yang mau buka via PIN"] — root cause (pembacaan kode): LaunchedEffect
    // auto-prompt di bawah di-key ke `hasWindowFocus`. BiometricPrompt sendiri MENGAMBIL fokus jendela
    // saat tampil dan MENGEMBALIKANNYA saat ditutup (tombol "Pakai PIN", tap luar, back) -> hasWindowFocus
    // false->true -> effect jalan ULANG -> dialog muncul lagi, tiap kali ditutup. User yang memilih PIN
    // tidak pernah bisa menyentuh keypad dengan tenang. Penanda ini membuat auto-prompt HANYA 1x per sesi
    // kunci; di-reset di onStop() (saat app benar-benar ditinggalkan = sesi kunci baru). Tombol "Sidik
    // Jari" manual di LockScreen tetap bisa dipakai kapan saja untuk memanggil prompt lagi.
    private var biometricAutoPrompted = false

    // Batch 771 — RETENSI kunci: `SystemClock.elapsedRealtime()` saat app ditinggalkan DALAM keadaan terbuka dengan retensi > Langsung;
    // -1 = tak ada catatan (di latar depan / sudah terkunci / retensi Langsung). Dievaluasi di onStart ([LockRetentionPolicy]).
    private var backgroundedAtMs = -1L

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocus = hasFocus
        // Batch 736 — fokus kembali (mis. prompt biometrik tertutup): pasang ulang petunjuk refresh rate (no-op bila sudah sama).
        if (hasFocus) applyHighRefresh("fokus")
    }

    // Batch 735 — transisi + gulir terasa terkunci 60 Hz: ROM hanya menaikkan layar ke 120 Hz selama jari menyentuh, fling dan
    // transisi tanpa sentuhan jatuh ke 60 Hz. Selama Activity tampil, jendela meminta mode layar refresh rate tertinggi (lihat
    // util/HighRefreshMode.kt). Saklar (Pengaturan Putar > Refresh Rate Tinggi) berlaku LIVE lewat pendengar ini; referensi kuat
    // karena SharedPreferences hanya menyimpan pendengar secara lemah; hidup hanya selama onResume..onPause.
    private val powerSavingStore by lazy(LazyThreadSafetyMode.NONE) { PowerSavingStore(this) }
    private val highRefreshListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PowerSavingStore.KEY_HIGH_REFRESH) applyHighRefresh("saklar")
    }

    // Batch 736 — status saklar sebagai state Compose: root Surface memasang `Modifier.preferredFrameRate(High)` (suara HIGH pada
    // setiap layer yang tergambar, termasuk transisi alpha/scale yang tak memberi suara sendiri); berlaku LIVE saat saklar diubah.
    private var highRefreshOn by mutableStateOf(true)
    private val modeWatcher by lazy(LazyThreadSafetyMode.NONE) { HighRefreshMode.ModeWatcher(this) }

    // Batch 738 — batas rate dari pengukur frame (0 = tanpa batas). Dibaca/ditulis di thread utama saja.
    private var pacingCapHz = 0f
    private val frameMonitor by lazy(LazyThreadSafetyMode.NONE) {
        FrameMonitor(
            activity = this,
            governorEnabled = { powerSavingStore.isHighRefresh() },
            ratesProvider = { HighRefreshMode.rates(this) }
        ) { cap ->
            val top = HighRefreshMode.rates(this).firstOrNull() ?: 0f
            pacingCapHz = if (cap >= top - 0.5f) 0f else cap
            applyHighRefresh("pacing")
        }
    }

    private fun applyHighRefresh(reason: String = "onResume") {
        val enabled = powerSavingStore.isHighRefresh()
        // Suara HIGH Compose hanya bila saklar ON DAN tak ada batas pacing (UI sanggup menjaga rate puncak).
        highRefreshOn = enabled && pacingCapHz <= 0f
        HighRefreshMode.apply(this, enabled, reason, pacingCapHz)
    }

    override fun onStart() {
        super.onStart()
        // Batch 771 — kembali dari latar: retensi habis (atau tak ada catatan waktu yang sah) = kunci lagi SEBELUM layar tampil; masih dalam
        // retensi = tetap terbuka. Hanya bila ada catatan (`backgroundedAtMs >= 0`): rotasi/start biasa di latar depan tak pernah mengunci.
        if (isUnlocked && backgroundedAtMs >= 0L) {
            val relock = LockRetentionPolicy.shouldRelock(
                AppLockStore(applicationContext).lockRetention(), backgroundedAtMs, SystemClock.elapsedRealtime()
            )
            backgroundedAtMs = -1L
            if (relock) {
                isUnlocked = false
                biometricAutoPrompted = false
            }
        }
    }

    override fun onPause() {
        super.onPause()
        powerSavingStore.unregisterOnChange(highRefreshListener)
        modeWatcher.stop()
        frameMonitor.stop()
    }

    override fun onResume() {
        super.onResume()
        // Batch 623 — task baru/dibuka ulang (mis. dari launcher saat musik main) ikut status "exclude from recents"
        // terkini; juga membersihkan tanda basi dari proses yang sudah mati. Lihat util/RecentsGuard.kt.
        RecentsGuard.reapply(this)
        powerSavingStore.registerOnChange(highRefreshListener)
        modeWatcher.start()
        frameMonitor.start() // Batch 738
        applyHighRefresh("onResume") // Batch 735
    }

    override fun onStop() {
        super.onStop()
        // Batch 631 — BUG (screen recording user): memutar layar memunculkan kunci PIN/sidik jari LAGI dan menutup layar
        // yang sedang dibuka (mis. sheet Log Diagnostik). Akar: manifest tanpa `configChanges` -> rotasi MEMBUAT ULANG
        // Activity; `isUnlocked` adalah field instance (komentar lama "onStop hanya saat benar-benar meninggalkan" keliru:
        // onStop JUGA dipanggil pada instance lama saat rotasi, dan instance baru selalu mulai dari `false`).
        // Sekarang: kunci ulang HANYA bila bukan perubahan konfigurasi, dan status dibawa ke instance baru lewat
        // onSaveInstanceState/onCreate. Latar belakang sungguhan (Home/ganti aplikasi) tetap mengunci: onStop menyimpan false.
        // Batch 771 — retensi: Langsung (default) / sudah terkunci = perilaku di atas; retensi > Langsung dan sedang terbuka = tetap terbuka,
        // catat waktu tinggal, dan onStart berikutnya yang memutuskan (kunci bila retensi habis).
        if (!isChangingConfigurations) {
            if (!isUnlocked || AppLockStore(applicationContext).lockRetention() == LockRetention.INSTANT) {
                isUnlocked = false
                biometricAutoPrompted = false
                backgroundedAtMs = -1L
            } else {
                backgroundedAtMs = SystemClock.elapsedRealtime()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Batch 631 — dipanggil SETELAH onStop (API 28+; minSdk proyek 31): saat rotasi bernilai `true` (dibawa ke instance
        // baru), saat ditinggalkan sungguhan bernilai `false` (kunci ulang, juga setelah proses dimatikan sistem) — KECUALI retensi > Langsung
        // (Batch 771): `true` + `backgroundedAtMs`, dan onStart instance baru mengunci bila retensi habis / jam mundur.
        outState.putBoolean(STATE_UNLOCKED, isUnlocked)
        outState.putBoolean(STATE_BIOMETRIC_PROMPTED, biometricAutoPrompted)
        outState.putLong(STATE_BACKGROUNDED_AT, backgroundedAtMs)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // MainActivity is launchMode="singleTop", so tapping a shortcut while the app is
        // already running redelivers here instead of recreating the Activity — without this
        // override the shortcut would silently do nothing unless the app was cold-started.
        setIntent(intent)
        pendingShortcutAction = intent.data?.toString()
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit) {
        val executor = androidx.core.content.ContextCompat.getMainExecutor(this)
        val prompt = androidx.biometric.BiometricPrompt(
            this, executor,
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka SONIX")
            .setNegativeButtonText("Pakai PIN")
            .build()
        prompt.authenticate(info)
    }

    private fun isBiometricAvailable(): Boolean {
        val manager = androidx.biometric.BiometricManager.from(this)
        return manager.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        StartupTrace.mark("act_mulai") // Batch 677 — jejak cold start (lihat StartupTrace)
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        StartupTrace.mark("act_super_selesai")

        // Batch 631 — pulihkan status kunci hasil rotasi (lihat onStop/onSaveInstanceState); `null` (start dingin) = terkunci.
        isUnlocked = savedInstanceState?.getBoolean(STATE_UNLOCKED, false) == true
        biometricAutoPrompted = savedInstanceState?.getBoolean(STATE_BIOMETRIC_PROMPTED, false) == true
        backgroundedAtMs = savedInstanceState?.getLong(STATE_BACKGROUNDED_AT, -1L) ?: -1L // Batch 771

        pendingShortcutAction = intent?.data?.toString()
        val vm = playerViewModel // Batch 677 — memaksa pembuatan ViewModel di titik yang SAMA seperti sebelumnya (hanya dipisah utk diukur)
        StartupTrace.mark("act_vm_dibuat")
        vm.connect()
        StartupTrace.mark("act_connect_selesai")
        StartupTrace.traceFirstFrame(this)

        setContent {
            // Batch 24: bridge the two separate LocalLifecycleOwner CompositionLocals.
            // androidx.compose.ui.platform.LocalLifecycleOwner (Compose UI 1.6.x, what this
            // project's compose-bom resolves to) IS correctly populated by setContent() here.
            // androidx.lifecycle.compose.LocalLifecycleOwner (a separate, newer CompositionLocal
            // used internally by collectAsStateWithLifecycle()) is NOT automatically bridged from
            // the old one on Compose UI 1.6.x — bumping lifecycle to 2.8.2 alone (Batch 23) did
            // not fix this crash in practice, despite upstream release notes claiming it should.
            // Explicitly providing it here removes the dependency on that fix entirely.
            // Batch 580: sisi kanan diganti ke lokal baru (yang lama deprecated: "Moved to
            // lifecycle-runtime-compose"). Di Compose UI baru blok ini kemungkinan identitas —
            // kandidat dihapus, tapi HANYA atas instruksi user (bug asli Batch 24 = crash nyata).
            CompositionLocalProvider(
                androidx.lifecycle.compose.LocalLifecycleOwner provides androidx.lifecycle.compose.LocalLifecycleOwner.current
            ) {
            val appThemeIdentity by playerViewModel.themeIdentity.collectAsStateWithLifecycle()
            val appThemeMode by playerViewModel.themeMode.collectAsStateWithLifecycle()
            AudioPlayerTheme(identity = appThemeIdentity, mode = appThemeMode) {
                // enableEdgeToEdge() above only sets the *initial* system bar icon style once,
                // at process start — it never reacts to the in-app theme picker. Without this,
                // switching to "Terang" leaves status/nav bar icons stuck light-on-light
                // (styled for the dark theme they started in) and effectively invisible.
                val isDarkTheme = resolveIsDark(appThemeMode)
                // Batch 656 — Space terkunci gelap: ikon status/navigasi harus tetap terang walau sistem mode terang
                // (identitas lain TIDAK diubah).
                // Batch 760 — Klein Brutalist kini mengikuti mode (Batch 759 sempat memaksa ikon bilah sistem gelap): tanpa
                // pengecualian identitas di sini selain Space.
                val lightBars = !isDarkTheme && appThemeIdentity != ThemeIdentity.SPACE
                val decorView = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }

                val context = LocalContext.current

                // Both shortcuts mirror an action already reachable from the Home screen
                // (the shuffle icon next to the greeting, and the "Lanjutkan" card) — same
                // effect, just launchable straight from the launcher icon without opening
                // the app first. Neither navigates anywhere; playback simply starts and the
                // mini player appears, exactly like tapping those same buttons would.
                val librarySongsForShortcut by playerViewModel.librarySongs.collectAsStateWithLifecycle()
                LaunchedEffect(pendingShortcutAction, librarySongsForShortcut.isEmpty()) {
                    val action = pendingShortcutAction ?: return@LaunchedEffect
                    if (librarySongsForShortcut.isEmpty()) return@LaunchedEffect
                    when (action) {
                        "audioplayer://shuffle_all" -> playerViewModel.shuffleAll(librarySongsForShortcut)
                        "audioplayer://continue_listening" -> playerViewModel.resumeFromSaved(librarySongsForShortcut)
                    }
                    pendingShortcutAction = null
                }

                val neededPermissions = remember {
                    buildList {
                        add(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                                Manifest.permission.READ_MEDIA_AUDIO
                            else
                                Manifest.permission.READ_EXTERNAL_STORAGE
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }.toTypedArray()
                }

                fun isAudioPermissionGranted(): Boolean =
                    ContextCompat.checkSelfPermission(context, neededPermissions[0]) ==
                        PackageManager.PERMISSION_GRANTED

                // Reflects Android's actual current grant state instead of always assuming
                // "not granted" — otherwise every fresh process start (very common: the app
                // gets backgrounded, killed for memory, reopened later) would show the
                // welcome/permission screens again even though the permission was already
                // given previously.
                var hasPermission by remember { mutableStateOf(isAudioPermissionGranted()) }
                var permissionRequested by remember { mutableStateOf(false) }

                val launcher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { result ->
                    hasPermission = result[neededPermissions[0]] == true
                }

                val lockEnabled by playerViewModel.lockEnabled.collectAsStateWithLifecycle()
                val biometricEnabled by playerViewModel.biometricEnabled.collectAsStateWithLifecycle()
                val needsUnlock = lockEnabled && !isUnlocked
                // Batch 698 — log v697 (pid 463, pesan thread utama 212 ms t=+4897..+5109): sampel `IAuthService.canAuthenticate` (binder
                // sinkron ke system_server) dari `MainActivityKt$$ExternalSyntheticLambda99`. AKAR: `isBiometricAvailable()` dipanggil LANGSUNG di
                // badan komposisi (argumen `AppNavHost` + `LockScreen`) -> satu binder di thread utama pada SETIAP rekomposisi lambda akar.
                // Kini dihitung sekali per perubahan fokus jendela (kembali dari Pengaturan sidik jari = fokus berganti = nilai diperbarui).
                val biometricAvailable = remember(hasWindowFocus) { isBiometricAvailable() }
                // Batch 647 — [laporan user v646: "sehabis selesai biometric, tidak bisa mengingat tab terakhir"]. AKAR:
                // onStop -> isUnlocked=false -> `when` di bawah pindah ke LockScreen, sehingga AppNavHost KELUAR dari
                // komposisi; tanpa SaveableStateProvider, back stack NavController + seluruh rememberSaveable di bawahnya
                // (tab bawah, chip tab Perpustakaan) ikut dibuang, dan setelah unlock AppNavHost mulai dari
                // startDestination "home". Holder ini (hidup selama komposisi Activity) menyimpan state itu selagi terkunci
                // lalu memulihkannya saat AppNavHost masuk lagi. Isi layar tetap TIDAK dikomposisi saat terkunci.
                val appStateHolder = rememberSaveableStateHolder()

                LaunchedEffect(needsUnlock, biometricEnabled, hasWindowFocus) {
                    if (needsUnlock && biometricEnabled && hasWindowFocus && !biometricAutoPrompted && isBiometricAvailable()) {
                        biometricAutoPrompted = true
                        showBiometricPrompt { isUnlocked = true }
                    }
                }

                // Batch 49: dropped the Matte-only "transparent Surface + ambient glow Box"
                // trick entirely (matteDepthBrush() removed from Theme.kt) along with the rest
                // of the Matte identity — this also permanently forecloses the whole Batch 48
                // bug class (invisible text from a Transparent-color Surface silently losing
                // contentColor), because contentColor is always passed explicitly below
                // regardless of the color param, so contentColorFor()'s auto-derivation is never
                // consulted for either branch.
                //
                // Batch 52: reverted the Batch 51 transparent-Surface + gradient-Box trick — the
                // new spec (compose-skeuomorphism-lite-midnight-blue.md) §2 gives `Background`
                // as a single flat literal token (0xFF191970), not a two-stop gradient pair, and
                // §1.1 describes it as "near-black / AMOLED-safe dark", a flat description. A
                // plain `color = colorScheme.background` now expresses the spec correctly again,
                // same shape as the non-Tactile branch (contentColor stays explicit either way,
                // so this was never dependent on the Batch 48 Unspecified-content-color bug
                // class regardless of which branch runs).
                // Batch 53 — compose-amoled-hybrid-glass-final.md §6 "Correct use": Midnight Blue
                // is only ever an atmospheric gradient ingredient, applied at the root ambient
                // layer (spec §7's conceptual stack starts with "Ambient background -> subtle
                // Midnight Blue gradient"), never as a flat surface color (§6 "Incorrect use").
                // `color = colorScheme.background` alone (the pre-Batch-53 approach) is flat and
                // AMOLED-only; layering a very-low-alpha diagonal Midnight Blue wash on top via a
                // background Brush (Tactile only — every other theme keeps its plain flat color)
                // is the minimum change needed to express this one spec rule without touching any
                // other screen file, since this Surface is the single shared root every screen
                // renders inside.
                // Batch 62 — DIBATALKAN atas instruksi eksplisit user: "perkuat vibes tiap tema
                // custom secara radikal, tanpa mengikuti batasan light/dark system". Ambient wash
                // sekarang trait IDENTITAS (selalu tampil, di kedua mode, dgn alpha & stop warna
                // masing-masing dituning per mode — lihat Color.kt) — bukan lagi trait mode.
                // Batch 63 — Skeu tidak lagi berbagi resep 3-stop yang identik dgn Tactile (user:
                // "wajib menampilkan visual secara otonom tanpa baseline yang identik"). Tactile
                // tetap 3-stop even wash (kaca atmosferik, structure lama tidak berubah). Skeu naik
                // jadi 4-stop dgn colorStops custom — TitaniumDark & SilverHighlight ditumpuk jadi
                // 1 "kilau" sempit (bukan blend rata sepanjang gradient) meniru pantulan cahaya di
                // logam disikat ("brushed metal streak"), lalu turun lagi ke SkeuSurfaceVariant.
                // Warnanya pun sudah bukan lagi turunan SkeuAccent tembaga (dihapus total) — murni
                // TitaniumDark/SilverHighlight, keluarga token baru khusus utk efek metalik ini.
                // Batch 393 — HOTFIX Batch 392, laporan build gagal user (log_fail_378.zip,
                // Gradle 8.14.3 / CI build #378): `compileDebugKotlin`/`compileReleaseKotlin`
                // GAGAL, 3 error identik "@Composable invocations can only happen from the
                // context of a @Composable function" persis di 3 baris `MaterialTheme
                // .colorScheme.background` yang Batch 392 pindahkan ke dalam `remember { }` di
                // bawah tanpa disadari. Root cause: parameter `calculation` milik `remember()`
                // ditandai `@DisallowComposableCalls` oleh Compose runtime sendiri — memanggil
                // property `@Composable` apa pun (termasuk `MaterialTheme.colorScheme`, getter-
                // nya sendiri `@Composable @ReadOnlyComposable`) di dalam lambda itu ilegal,
                // bukan sekadar gaya penulisan. Ini TIDAK kelihatan dari pembacaan kode statis
                // biasa (compiler Kotlin+Compose plugin sungguhan yang menegakkannya) — persis
                // kelas kesalahan yang PROJECT_STATE.md sendiri sudah wanti-wanti berulang kali:
                // "belum ditest di device asli ATAU build/lint sungguhan" utk tiap batch sejak
                // 385, sekarang benar-benar kejadian. Fix: `MaterialTheme.colorScheme.background`
                // dibaca SEKALI di sini, di context composable biasa (bukan di dalam remember) —
                // lalu `remember(...)` menutup atas NILAI plain `Color` ini (`rootBackgroundColor`,
                // ditambahkan sbg key ke-3 supaya tetap benar kalau suatu saat nilainya berubah
                // lepas dari appThemeIdentity/isDarkTheme), bukan memanggil ulang property
                // composable-nya. **Zero behavior change** dari niat asli Batch 392 — nilai brush
                // yang dihasilkan identik, cuma titik pembacaan warnanya yang dipindah ke luar
                // lambda `remember`. Detail lengkap CHANGELOG.md Batch 393.
                val rootBackgroundColor = MaterialTheme.colorScheme.background
                val identityRootBrush = remember(appThemeIdentity, isDarkTheme, rootBackgroundColor) {
                    when (appThemeIdentity) {
                        ThemeIdentity.TACTILE -> Brush.linearGradient(
                            colors = if (isDarkTheme)
                                listOf(
                                    rootBackgroundColor,
                                    MidnightBlue.copy(alpha = MidnightBlueAmbientAlpha),
                                    // Batch 767 — kanvas tak boleh jatuh di bawah tangga luminansi (bayangan lebur).
                                    rootBackgroundColor
                                )
                            else
                                listOf(
                                    rootBackgroundColor,
                                    MidnightBlue.copy(alpha = MidnightBlueLightAmbientAlpha),
                                    TactileLightSurfaceVariant
                                )
                        )
                        ThemeIdentity.SKEU_DARK_LITE -> {
                            val streakAlpha = if (isDarkTheme) SkeuAmbientAlphaDark else SkeuAmbientAlphaLight
                            val streakEnd = if (isDarkTheme) SkeuDarkSurfaceVariant else SkeuLightSurfaceVariant
                            // Batch 80 — fix: Batch 79's emerald stop used `streakAlpha * 0.9f`, tapi
                            // streakAlpha itself sudah sangat kecil (0.05f gelap / 0.12f terang) —
                            // hasil akhirnya cuma alpha ~0.045/0.108, praktis tak kelihatan (user:
                            // "yang kelihatan cuman Titanium dominan, mana zamrudnya??"). Beda dgn
                            // SilverHighlight yg walau alpha kecil tetap kebaca krn warnanya nyaris
                            // putih (kontras tinggi thd background gelap/terang), warna emerald yg
                            // medium-saturation butuh alpha jauh lebih tinggi buat kebaca sama sekali.
                            // Sekarang pakai alpha TETAP (tidak lagi diturunkan dari streakAlpha),
                            // sengaja masih di bawah level accent-glow biasa (~0.42-0.45f di tempat
                            // lain di app ini) supaya tetap terbaca "sentuhan", bukan aksen utama —
                            // tapi genuinely visible, bukan cuma teknis-ada-di-kode.
                            val emerald = if (isDarkTheme) SkeuEmerald else SkeuLightEmerald
                            val emeraldStreakAlpha = if (isDarkTheme) 0.30f else 0.36f
                            Brush.linearGradient(
                                *arrayOf(
                                    0.00f to rootBackgroundColor,
                                    // Titik kilau sempit (0.60-0.68) ditumpuk tepat setelah TitaniumDark
                                    // — rentang fraction yang sengaja disempitkan (bukan disebar rata
                                    // seperti resep 3-stop Tactile) supaya terbaca sebagai satu garis
                                    // pantulan cahaya di logam, bukan gradasi warna yang mulus.
                                    0.55f to TitaniumDark.copy(alpha = streakAlpha),
                                    0.62f to SilverHighlight.copy(alpha = streakAlpha * 1.8f),
                                    0.68f to TitaniumDark.copy(alpha = streakAlpha),
                                    0.76f to emerald.copy(alpha = emeraldStreakAlpha),
                                    1.00f to streakEnd
                                )
                            )                        }
                        else -> null
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            // Batch 781 — kanvas opak dulu: Scaffold kini transparan di 5 tema ornamen, sedangkan gradien wash punya stop tembus pandang.
                            if (identityRootBrush != null) Modifier.background(rootBackgroundColor).background(identityRootBrush) else Modifier
                        )
                        // v3 upgrade (palet_warna_calm_retro_v3.md, Pilar D — Organic Grain
                        // Overlay) — "lapisi seluruh kanvas aplikasi" secara literal berarti
                        // titik root ini (satu-satunya Surface yang dibungkus semua layar),
                        // sama slot arsitektur dengan identityRootBrush di atas untuk identitas
                        // lain, HANYA aktif untuk Calm Retro.
                        .then(
                            if (appThemeIdentity == ThemeIdentity.CALM_RETRO) Modifier.calmGrain() else Modifier
                        )
                        // Batch 308 — Aurora fase 3/N: wiring `auroraGlow()` (TactileDepth.kt,
                        // Batch 306 — sudah ada dari fase 1, 0 call site sampai baris ini) ke root
                        // Surface, pola arsitektur sama persis `calmGrain()` di atas (1 titik
                        // cakupan seluruh app, aktif hanya saat identitas ini yang dipilih). Mulai
                        // batch ini animasi gradien mengalirnya baru benar-benar terlihat di layar
                        // — sebelumnya (Batch 306-307) fungsinya ada tapi tampilan tetap flat.
                        .then(
                            // Batch 781 — Surface root kini transparan utk Aurora (di bawah): tanpa ini warna opak Surface menutup pendar ini.
                            // Batch 784 — aliran warna hanya berjalan saat Now Playing tampil + lagu diputar (`AmbientMotion`); selain itu beku.
                            if (appThemeIdentity == ThemeIdentity.AURORA) {
                                Modifier.background(rootBackgroundColor).auroraGlow(animated = { AmbientMotion.animating })
                            } else Modifier
                        )
                        // Batch 736 — refresh rate tinggi untuk SEMUA layer root (gulir + transisi), bukan hanya saat jari menyentuh.
                        .then(
                            if (highRefreshOn) Modifier.preferredFrameRate(FrameRateCategory.High) else Modifier
                        ),
                    color = if (identityRootBrush != null || appThemeIdentity == ThemeIdentity.AURORA) Color.Transparent else MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Batch 736 — setelah buka kunci komposisi berganti total (LockScreen -> AppNavHost): pasang ulang petunjuk.
                        LaunchedEffect(needsUnlock) { applyHighRefresh("komposisi/buka-kunci") }
                        // Batch 656 — latar kosmos tema Space: anak PERTAMA Box = tergambar di belakang semua layar
                        // (Scaffold dibuat transparan khusus Space di AppNavHost). Tema lain: 0 perubahan.
                        if (appThemeIdentity == ThemeIdentity.SPACE) SpaceCosmosBackdrop()
                        // Batch 759 — latar Neo-Brutalist Klein (statis, anak pertama Box = di belakang semua layar);
                        // Batch 760 — gambar terang/gelap dipilih di dalam `UltramarineWellBackdrop()` lewat `LocalIsDarkTheme`.
                        if (appThemeIdentity == ThemeIdentity.ULTRAMARINE) UltramarineWellBackdrop()
                        // Batch 781 — ornamen statis Apple/Tactile/Calm Retro/Liquid Glass/Aurora (ThemeOrnaments.kt); identitas lain: tak menggambar apa pun.
                        ThemeOrnamentBackdrop(appThemeIdentity)
                        when {
                            needsUnlock -> LockScreen(
                                biometricEnabled = biometricEnabled && biometricAvailable,
                                onVerifyPin = { pin -> playerViewModel.verifyPin(pin) },
                                onUnlocked = { isUnlocked = true },
                                onRequestBiometric = { showBiometricPrompt { isUnlocked = true } },
                                initialLockedOutUntil = remember(needsUnlock) { playerViewModel.currentPinLockout() }
                            )
                            hasPermission -> appStateHolder.SaveableStateProvider(APP_SAVEABLE_STATE_KEY) {
                                AppNavHost(playerViewModel, biometricAvailable)
                            }
                            !permissionRequested -> WelcomeScreen(
                                onContinue = {
                                    permissionRequested = true
                                    launcher.launch(neededPermissions)
                                }
                            )
                            else -> PermissionRationale(
                                onRequest = { launcher.launch(neededPermissions) }
                            )
                        }
                    }
                }
            }
            } // tutup CompositionLocalProvider (Batch 24)
            SideEffect { StartupTrace.markOnce("compose_apply") } // Batch 677 — komposisi pertama selesai diterapkan
        }
    }
}

@Composable
private fun AppNavHost(playerViewModel: PlayerViewModel, biometricAvailable: Boolean) {
    val navController = rememberNavController()
    // Batch 295 — fase 5 langkah 1 ("fondasi plumbing"), lihat LIQUID_GLASS_BLUR_ENGINE_DESIGN.md
    // §3a. 1 HazeState dipegang di sini (bukan per-layar), diteruskan ke seluruh NavHost/
    // MiniPlayerBar via LocalHazeState (Theme.kt) supaya tidak perlu parameter baru di 20+
    // file. 0 consumer sama sekali batch ini (belum ada .hazeSource()/.hazeEffect() dipasang
    // di manapun) — murni plumbing, 0 perubahan visual.
    val hazeState = rememberHazeState()
    // Batch 326 sempat menambah `auroraPhaseTransition`/`auroraPhase` di sini (1
    // `rememberInfiniteTransition` dibagi ke semua `frostedGlass()` rim-glow lewat
    // `LocalAuroraPhase`). Batch 328 MENGHAPUS BALIK — user (device sungguhan): musik
    // stuttering/mandek + lag/glitch saat swipe sheet "Kontrol Lanjutan". Asumsi Batch 326
    // ("1 instance dibagi = aman") terbukti keliru: phase berubah tiap frame tetap memicu
    // recomposition brush di semua consumer sekaligus, termasuk `MiniPlayerBar` yang selalu
    // tervisible selama musik main — bersaing langsung dgn thread audio/UI. Rasionalisasi penuh:
    // `PROJECT_STATE.md`/`CHANGELOG.md` Batch 328, komentar Aurora branch `frostedGlass()`
    // (BlurUtils.kt).
    val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()
    val favoriteIds by playerViewModel.favoriteIds.collectAsStateWithLifecycle()
    // Batch 354 — sleepTimerRemaining SENGAJA TIDAK dikoleksi di sini lagi (dulu `by ...
    // collectAsStateWithLifecycle()` persis di scope teratas ini, pola identik bug
    // position/duration Batch 353). StateFlow-nya sendiri dioper mentah ke NowPlayingScreen di
    // bawah, dikoleksi lokal di SleepTimerDialog/AdvancedControlsSheet.
    val abRepeatPointA by playerViewModel.abRepeatPointA.collectAsStateWithLifecycle()
    val abRepeatPointB by playerViewModel.abRepeatPointB.collectAsStateWithLifecycle()
    val statsVersion by playerViewModel.statsVersion.collectAsStateWithLifecycle()
    val playlists by playerViewModel.playlists.collectAsStateWithLifecycle()
    val smartPlaylists by playerViewModel.smartPlaylists.collectAsStateWithLifecycle()
    val accentColor by playerViewModel.accentColor.collectAsStateWithLifecycle()
    val equalizerState by playerViewModel.equalizerState.collectAsStateWithLifecycle()
    val crossfadeEnabled by playerViewModel.crossfadeEnabled.collectAsStateWithLifecycle()
    val customFolders by playerViewModel.customFolders.collectAsStateWithLifecycle()
    val librarySongs by playerViewModel.librarySongs.collectAsStateWithLifecycle()
    val libraryLoading by playerViewModel.libraryLoading.collectAsStateWithLifecycle()
    val celebrationMessage by playerViewModel.celebrationMessage.collectAsStateWithLifecycle()
    val playbackErrorMessage by playerViewModel.playbackErrorMessage.collectAsStateWithLifecycle()
    val actionErrorMessage by playerViewModel.actionErrorMessage.collectAsStateWithLifecycle()
    val undoableAction by playerViewModel.undoableAction.collectAsStateWithLifecycle()
    val infoMessage by playerViewModel.infoMessage.collectAsStateWithLifecycle()
    val currentRating by playerViewModel.currentRating.collectAsStateWithLifecycle()
    val lockEnabled by playerViewModel.lockEnabled.collectAsStateWithLifecycle()
    val biometricEnabled by playerViewModel.biometricEnabled.collectAsStateWithLifecycle()
    val shakeToSkipEnabled by playerViewModel.shakeToSkipEnabled.collectAsStateWithLifecycle()
    val radioAutoContinueEnabled by playerViewModel.radioAutoContinueEnabled.collectAsStateWithLifecycle()
    val appThemeIdentity by playerViewModel.themeIdentity.collectAsStateWithLifecycle()
    val visualizerEnabled by playerViewModel.visualizerEnabled.collectAsStateWithLifecycle()
    val visualizerSupported by playerViewModel.visualizerSupported.collectAsStateWithLifecycle()
    // Batch 354 — visualizerBars sama, dihapus dari sini (dulu `by ...
    // collectAsStateWithLifecycle()` di scope ini, ~15fps + tembus 4 layer composable turunan —
    // kandidat kuat kenapa lag masih terasa meski Batch 353 sudah jalan). StateFlow mentah dioper
    // ke NowPlayingScreen, dikoleksi lokal di SpectrumBars (VisualizerSheet.kt).
    val audiobookModeEnabled by playerViewModel.audiobookModeEnabled.collectAsStateWithLifecycle()
    val floatingBubbleEnabled by playerViewModel.floatingBubbleEnabled.collectAsStateWithLifecycle()
    val silenceSkipEnabled by playerViewModel.silenceSkipEnabled.collectAsStateWithLifecycle()

    val deleteContext = LocalContext.current

    // Batch 92 (Roadmap #9, Visualizer Audio) — RECORD_AUDIO is a dangerous permission (API 23+),
    // deliberately requested here on-demand (only when the user turns the Visualizer on inside
    // its own sheet) rather than folded into the mandatory onboarding flow above — an optional
    // visual effect asking for a microphone-sounding permission at first launch would be a real
    // privacy/UX overreach for a feature most people will never open.
    val visualizerPermissionContext = LocalContext.current
    var visualizerPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(visualizerPermissionContext, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val visualizerPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        visualizerPermissionGranted = granted
        // Granting here means the user just tapped "on" wanting the visualizer active right now
        // — flip it on immediately instead of making them go tap the switch a second time.
        if (granted) playerViewModel.setVisualizerEnabled(true)
    }
    // Roadmap #11, Floating Mini Player — SYSTEM_ALERT_WINDOW BUKAN runtime permission dialog
    // biasa (tidak ada callback granted/denied yang bisa diandalkan lintas OEM dari hasil
    // Activity-nya sendiri) — pola yang benar adalah buka layar sistem lalu cek ulang langsung
    // ke Settings.canDrawOverlays() begitu user kembali, bukan percaya result code seperti
    // visualizerPermissionLauncher di atas.
    val overlayPermissionContext = LocalContext.current

    // Batch 98 — FloatingBubbleService sekarang foreground service beneran (lihat KDoc kelasnya)
    // dan MEMANGGIL startForeground() SENDIRI di onCreate(), jadi caller wajib pakai
    // startForegroundService() (bukan startService() biasa) di Android O+ — pola yang sama
    // persis sudah dipakai di PlaybackService/FloatingBubbleService's sendPlaybackAction
    // fallback, sekarang disatukan di 1 helper biar tidak diketik ulang 3x di bawah.
    fun startBubbleService(context: android.content.Context) {
        val intent = Intent(context, FloatingBubbleService::class.java)
        context.startForegroundService(intent)
    }

    // Batch 471 — lihat KDoc permission REQUEST_IGNORE_BATTERY_OPTIMIZATIONS di AndroidManifest.xml
    // utk root cause (OEM App Standby/battery restriction, bukti Batch 466/467). Dipanggil HANYA
    // dari 2 titik user AKTIF menyalakan toggle (bawah) — SENGAJA TIDAK dipanggil dari
    // LaunchedEffect(Unit) auto-restart di bawah (itu jalan tiap app dibuka tanpa aksi user
    // langsung; minta dialog sistem di situ = nge-nag tiap buka app kalau user pernah menolak,
    // pola anti-pattern). isIgnoringBatteryOptimizations() dicek dulu supaya dialog sistem 0
    // pernah muncul kalau sudah dikecualikan — bukan diminta ulang tiap toggle ON.
    fun requestIgnoreBatteryOptimizationsIfNeeded(context: android.content.Context) {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isIgnoringBatteryOptimizations(context.packageName)) return
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
        // Gagal (mis. OEM blokir action ini) = diam-diam skip, bubble TETAP nyala lewat
        // startBubbleService() yang sudah dipanggil di pemanggil — dialog ini murni penambah
        // keandalan, bukan syarat bubble bisa jalan sama sekali.
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(overlayPermissionContext)) {
            playerViewModel.setFloatingBubbleEnabled(true)
            startBubbleService(overlayPermissionContext)
            requestIgnoreBatteryOptimizationsIfNeeded(overlayPermissionContext)
        }
        // Ditolak/dibatalkan: toggle di SettingsScreen tetap OFF (floatingBubbleEnabled tidak
        // pernah diset true di sini), tidak perlu penanganan tambahan.
    }

    fun toggleFloatingBubble(enabled: Boolean) {
        if (!enabled) {
            playerViewModel.setFloatingBubbleEnabled(false)
            overlayPermissionContext.stopService(Intent(overlayPermissionContext, FloatingBubbleService::class.java))
            return
        }
        if (Settings.canDrawOverlays(overlayPermissionContext)) {
            playerViewModel.setFloatingBubbleEnabled(true)
            startBubbleService(overlayPermissionContext)
            requestIgnoreBatteryOptimizationsIfNeeded(overlayPermissionContext)
        } else {
            overlayPermissionLauncher.launch(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${overlayPermissionContext.packageName}")
                )
            )
        }
    }

    // Restart bubble sekali per proses kalau sesi SEBELUMNYA menyalakannya dan izin masih ada
    // (proses baru = Service lama ikut mati, START_STICKY tidak menolong lintas proses baru).
    // Batch 98: ini kini cuma jaring pengaman tambahan — BubbleBootReceiver sudah menutup celah
    // "HP restart, app belum dibuka" lebih dulu; effect ini tetap perlu untuk kasus proses mati
    // TANPA reboot (mis. app di-force-stop manual, atau OOM kill lalu user buka app lagi).
    LaunchedEffect(Unit) {
        if (floatingBubbleEnabled && Settings.canDrawOverlays(overlayPermissionContext)) {
            startBubbleService(overlayPermissionContext)
        }
    }

    // Batch 100 — bubble sekarang bisa ditoggle dari LUAR app sepenuhnya (Quick Settings Tile,
    // lihat BubbleTileService.kt — baca/tulis langsung ke FloatingBubbleStore, tidak lewat
    // ViewModel StateFlow di atas sama sekali). Tanpa ini, switch bubble di SettingsScreen bisa
    // nunjukin state BASI kalau user toggle dari tile lalu balik ke app yang masih hidup di
    // background (StateFlow tidak auto-observe SharedPreferences dari komponen lain). Re-sync
    // tiap ON_RESUME — observer manual (bukan LifecycleEventEffect) sengaja dipilih: proyek ini
    // pernah kena masalah nyata soal LocalLifecycleOwner CompositionLocal (lihat CHANGELOG Batch
    // 23-24), addObserver() manual adalah API lifecycle polos yang tidak lewat titik gagal itu.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> playerViewModel.refreshFloatingBubbleEnabled()
                // Batch 537 (baterai) — loop posisi di ViewModel melambat saat UI tak terlihat.
                Lifecycle.Event.ON_START -> playerViewModel.setUiVisible(true)
                Lifecycle.Event.ON_STOP -> playerViewModel.setUiVisible(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        // On success the system has already deleted the files; just refresh our own scan
        // so they disappear from the library too. On cancel, nothing was deleted — no-op.
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            playerViewModel.refreshLibrary()
        }
    }

    // Gap List "Wajib" #1 (Tag Editor) — pola identik deleteRequestLauncher di atas, untuk
    // dialog izin tulis MediaStore.createWriteRequest (Android 11+). ViewModel yang simpan
    // lagu/tag yang tertunda; launcher ini cuma jembatan Activity-result → hasil boolean.
    val tagWriteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        playerViewModel.onTagWriteConsentResult(result.resultCode == android.app.Activity.RESULT_OK)
    }
    val pendingTagWriteConsent by playerViewModel.pendingTagWriteConsent.collectAsStateWithLifecycle()
    LaunchedEffect(pendingTagWriteConsent) {
        pendingTagWriteConsent?.let { sender ->
            tagWriteConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    fun deleteSongsFromDevice(songs: List<com.rudi.audioplayer.data.Song>) {
        if (songs.isEmpty()) return
        val resolver = deleteContext.contentResolver
        val uris = songs.map { it.uri }
        // minSdk 31 (Android 12) guarantees SDK_INT >= R (30) unconditionally — this used to be
        // the first branch of a `when` whose Q/else branches were shadowed dead code (R always
        // matched first, not because Q/pre-Q were individually below minSdk). The only path any
        // device on this app can actually take: the system shows its own confirmation and
        // handles the actual deletion; we never touch the files directly.
        val pendingIntent = android.provider.MediaStore.createDeleteRequest(resolver, uris)
        deleteRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    // Batch 651 — keluhan user (v647): "mekanisme pulihkan tab terakhir belum optimal, lebih sering balik ke home".
    // AKAR: Batch 647 (SaveableStateProvider) hanya menyelamatkan state selama PROSES hidup. Log device: OEM sering mematikan
    // proses saat di latar belakang (ApplicationExitInfo `reclaim_process_start`, importance CACHED) lalu memulai ulang saat user
    // kembali -> NavController mulai dari startDestination "home". SOLUSI: simpan tab terakhir ke disk (LastTabStore) dan,
    // bila app baru mulai di "home" padahal tab tersimpan lain, pindah ke tab itu dgn navigate() yang IDENTIK dgn tap tab bawah.
    // Supaya Beranda tidak sempat berkedip: konten NavHost disembunyikan (alpha 0) + transisi dimatikan HANYA selama pemulihan
    // (`tabRestoreSettled` false); jalur normal (tak ada tab tersimpan / sudah home) mulai `true` = perilaku lama, 0 perubahan.
    val tabStoreContext = LocalContext.current.applicationContext
    val lastTabStore = remember { LastTabStore(tabStoreContext) }
    val savedTab = remember { lastTabStore.getLastTab() }
    var tabRestoreChecked by remember { mutableStateOf(false) }
    var tabRestoreSettled by remember { mutableStateOf(savedTab == null || savedTab == LastTabStore.START_TAB) }
    var tabRestoreNavigated by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(TAB_RESTORE_MASK_TIMEOUT_MS)
        tabRestoreSettled = true
    }
    // Batch 658 — user (v657): "masih ada kilatan tab home pada mekanisme tab pemulihan". Dua AKAR (dibaca dari kode, bukan log: log tak
    // merekam frame): (1) BILAH: `selected`/pil/`navPillIndexAnim` dibaca dari `currentRoute` yang SELALU `home` di 1-3 frame pertama
    // (NavHost baru memasang graf, lalu `navigate()` pemulihan jalan di efek) -> item Beranda menyala + pil di Beranda lalu melompat
    // (`LaunchedEffect(currentRoute)` Batch 656 baru snap SETELAH 1 frame). Hanya NavHost yang ditutup alpha 0, bilah tidak. FIX: `barRoute` =
    // tab tersimpan selama pemulihan berlangsung (aturan murni `LastTabStore.barRoute`), dipakai bilah/rail/pil -> sorotan + pil sudah di tab
    // tujuan sejak frame pertama, tanpa lompatan. (2) KONTEN: `tabRestoreSettled = true` (alpha 1 + transisi hidup) dipasang di frame yang
    // sama saat rute baru teramati, padahal konten Beranda lama baru dilepas `AnimatedContent` 1-2 frame setelah `navigate()` (transisi `None`
    // pun butuh frame) -> Beranda tampak 1 frame. FIX: SETELAH `navigate()` pemulihan, tunggu 3 frame sebelum menampakkan konten. Menunggu
    // HANYA bila pemulihan benar-benar menavigasi (`tabRestoreNavigated`); jalur lain (mis. buka kunci dgn rute sudah benar) tetap 0 tunggu.
    // Pengaman 800 ms (`TAB_RESTORE_MASK_TIMEOUT_MS`) tak berubah.
    val barRoute = LastTabStore.barRoute(tabRestoreSettled, savedTab, currentRoute)
    LaunchedEffect(currentRoute) {
        val route = currentRoute ?: return@LaunchedEffect
        if (!tabRestoreChecked) {
            tabRestoreChecked = true
            val target = LastTabStore.restoreTarget(savedTab, route)
            if (target != null) {
                tabRestoreNavigated = true
                navController.navigate(target) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                return@LaunchedEffect
            }
        }
        if (route in TAB_ROUTES) lastTabStore.setLastTab(route)
        if (!tabRestoreSettled && tabRestoreNavigated) {
            repeat(TAB_RESTORE_REVEAL_FRAMES) { androidx.compose.runtime.withFrameNanos { } }
        }
        tabRestoreSettled = true
    }

    // Batch 435 — request eksplisit user: "tambahkan gesture swipe able lintas 3 tab, alih-alih
    // user hanya bisa tap-tab manual berulang". App ini pakai Jetpack Navigation Compose dengan
    // 3 route top-level TERPISAH (home/library/settings, bukan HorizontalPager 1-route) — swipe
    // di sini DIDETEKSI lalu memicu navController.navigate() yang SAMA PERSIS dgn onClick
    // NavigationBarItem/NavigationRailItem di bawah (popUpTo("home"){saveState=true} +
    // launchSingleTop + restoreState), jadi 0 perubahan ke state-preservation tab yang sudah ada.
    // enter/exitTransition NavHost (Batch 330, fade 200/150ms) SENGAJA tidak disentuh — tetap
    // dipakai apa adanya baik utk tap maupun swipe. Pola threshold 120px + haptic +
    // dragOffsetPx(sinkron)/Animatable(springback-only) di bawah REUSE 1:1 dari AlbumArtHero
    // (NowPlayingScreen.kt, Batch 434) — sumbu bug sinkron-vs-asinkron yang sama sengaja tidak
    // diulang di sini. Modifier gesture-nya sendiri HANYA dipasang saat currentRoute ada di
    // TAB_ROUTES (lihat Box pembungkus NavHost di bawah) supaya 0 rebutan dgn gesture horizontal
    // lain yang sudah ada di layar non-tab (mis. swipe next/prev AlbumArtHero di "now_playing").
    val tabSwipeHaptic = LocalHapticFeedback.current
    val tabSwipeScope = rememberCoroutineScope()
    val tabDragOffsetPx = remember { mutableFloatStateOf(0f) }
    val tabDragOffset = remember { Animatable(0f) }
    // Batch 479 — HOISTED dari dalam lambda `bottomBar =` (posisi lama, lihat komentar penuh di
    // titik pemakaian `NavigationBar` di bawah) ke scope `AppNavHost` di sini — pola sinkronisasi
    // yang SAMA PERSIS dgn `tabSwipeScope`/`tabDragOffsetPx`/`tabDragOffset` di atas (semua di
    // scope ini justru SUPAYA bisa dibaca lintas lambda `content =` & `bottomBar =` milik
    // `Scaffold`, 2 lambda terpisah yg 0 saling lihat state satu sama lain). Root cause bug "drag
    // lintas tab, bottom nav diam" (lihat RESUME POINT Batch 478 di PROJECT_STATE.md): sebelum
    // hoist ini, `navPillIndexAnim` cuma bisa disentuh dari DALAM `bottomBar =` (tab-bar-drag-end
    // & 3 onClick `NavigationBarItem`) — swipe KONTEN (`content =`, blok pointerInput di bawah
    // NavHost) 0 pernah bisa menyentuhnya sama sekali walau navigate()-nya sendiri berhasil.
    val navPillIndexAnim = remember {
        Animatable(
            (TAB_ROUTES.indexOfFirst { it == barRoute }.coerceAtLeast(0) + 0.5f)
        )
    }

    // Batch 437 — request eksplisit user: efek "kaca pembesar" ala iOS di label bawah, bereaksi
    // kontinu mengikuti gesture drag yang SAMA PERSIS dgn Batch 435 (0 gesture/state baru) —
    // `tabDragOffsetPx` di atas SUDAH live ter-update tiap frame selama `onHorizontalDrag`
    // (±40px, lihat Box pembungkus NavHost di bawah) dan sudah spring-back ke 0 di `onDragEnd`/
    // `onDragCancel`; fungsi ini murni MEMBACA ulang sinyal itu sebagai bobot fokus per-tab, 0
    // pointerInput/Animatable kedua. Dipanggil di titik pemakaian (dalam tiap `label = { ... }`
    // NavigationBarItem, bukan di-hoist ke NavigationBar) SENGAJA — scope recomposition tetap
    // sekecil mungkin (hanya Text label yang berubah tiap frame drag, bukan seluruh NavigationBar).
    // Batch 556 — `tabMagnifyFocus` (berbasis `currentRoute`, biner 1f/0f saat diam) DIGANTI `navPillFocus`: fokus = fungsi
    // tenda jarak PUSAT KUNCI yang meluncur (`navPillIndexAnim` + geseran nudge swipe-konten) ke pusat kolom tab. Warna/
    // skala ikon+label kini berganti TEPAT di tepi kunci (termasuk tab yang cuma dilewati saat lompat 2 tab), persis
    // `SkeuTabBar` Boomly B191, dan tetap serasi dgn durasi gerak kunci berapa pun. Diam = 1f/0f (identik lama); nudge =
    // identik `tabMagnifyFocus` lama (geser penuh = 1f -> 0f).
    // Batch 657 — `navPillFocus(tabIndex)` (fokus tenda per tab -> lerp warna/skala) DIGANTI `navPillPosition()`: SATU posisi
    // PUSAT pil (satuan tab; pegas `navPillIndexAnim` + nudge swipe-konten ±0,5 tab) yang dibaca SERENTAK oleh kunci timbul
    // (`neuSlidingKey`) dan oleh lapisan warna ter-klip tiap tab (`CustomNavBarTabItem`) -> warna oranye/aksen tepat di
    // dalam bentuk pil seperti video acuan (ikon/label separuh berwarna saat pil melintas), bukan memudar linear.
    // Dibaca di fase GAMBAR (0 rekomposisi per frame).
    fun navPillPosition(): Float {
        val offset = tabDragOffsetPx.floatValue // -40f..40f; negatif = geser ke arah tab BERIKUTNYA
        val towardNext = (-offset / 40f).coerceIn(0f, 1f)
        val towardPrev = (offset / 40f).coerceIn(0f, 1f)
        return navPillIndexAnim.value + (towardNext - towardPrev) * 0.5f
    }

    // Batch 101 — Adaptive (multi-device). widthClass dihitung dari LocalConfiguration, jadi
    // otomatis berubah live saat rotasi/lipat-buka foldable/resize split-screen — TIDAK perlu
    // di-remember manual. showTwoPane sengaja exclude currentRoute == "now_playing" supaya
    // panel kanan tidak dobel dengan layar penuh Now Playing kalau user tetap memaksa navigasi
    // ke sana (mis. lewat deep link) selagi di lebar Expanded.
    val widthClass = rememberAppWidthClass()
    val showTwoPane = widthClass == AppWidthClass.EXPANDED &&
        uiState.currentSong != null &&
        currentRoute != "now_playing"

    // Batch 784 — gerbang animasi dekoratif (AmbientMotion): terbuka HANYA saat Now Playing tampil (layar penuh atau panel tablet) DAN
    // lagu diputar; Space/Aurora membaca gerbang ini (latar statis di layar lain). `reset` saat AppNavHost keluar komposisi (kunci layar).
    val nowPlayingVisible = currentRoute == "now_playing" || showTwoPane
    val songPlaying = uiState.isPlaying
    SideEffect { AmbientMotion.update(nowPlayingVisible, songPlaying) }
    SideEffect { FrameScreenLabel.set((currentRoute ?: "?") + if (showTwoPane) "+panel" else "") } // Batch 806
    DisposableEffect(Unit) { onDispose { AmbientMotion.reset() } }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(celebrationMessage) {
        val message = celebrationMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            playerViewModel.consumeCelebrationMessage()
        }
    }

    val updateNotice by com.rudi.audioplayer.update.UpdateManager.notice.collectAsStateWithLifecycle()
    LaunchedEffect(updateNotice) {
        val message = updateNotice ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            com.rudi.audioplayer.update.UpdateManager.consumeNotice()
        }
    }

    LaunchedEffect(playbackErrorMessage) {
        val message = playbackErrorMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            playerViewModel.consumePlaybackErrorMessage()
        }
    }

    LaunchedEffect(actionErrorMessage) {
        val message = actionErrorMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            playerViewModel.consumeActionErrorMessage()
        }
    }

    LaunchedEffect(infoMessage) {
        val message = infoMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        } finally {
            playerViewModel.consumeInfoMessage()
        }
    }

    LaunchedEffect(undoableAction) {
        val action = undoableAction ?: return@LaunchedEffect
        try {
            val result = snackbarHostState.showSnackbar(
                message = action.message,
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                action.undo()
            }
        } finally {
            playerViewModel.consumeUndoableAction()
        }
    }

    // Batch 101 — Adaptive (multi-device). Body NowPlayingScreen() yg sebelumnya inline persis
    // sekali di composable("now_playing") sekarang dibungkus 1 lambda dgn parameter `onBack`,
    // dipakai DUA tempat: (1) composable("now_playing") seperti biasa di Compact/Medium dgn
    // onBack = popBackStack(), (2) panel persisten kanan di Expanded (lihat showTwoPane) dgn
    // onBack = no-op — panel BUKAN entry back-stack, popBackStack() di situ justru akan keluar
    // dari layar kiri (Home/Library) yg sedang tampil, bukan menutup panel. 0 parameter lain yg
    // berubah, isi NowPlayingScreen(...) copy persis dari sebelumnya.
    val nowPlayingContent: @Composable (onBack: () -> Unit) -> Unit = { onBackAction ->
        NowPlayingScreen(
            uiState = uiState,
            playbackProgress = playerViewModel.playbackProgress,
            isFavorite = uiState.currentSong?.let { favoriteIds.contains(it.id) } ?: false,
            currentRating = currentRating,
            onSetRating = { stars -> playerViewModel.setCurrentSongRating(stars) },
            sleepTimerRemaining = playerViewModel.sleepTimerRemaining,
            accentColor = accentColor,
            onPlayPause = { playerViewModel.togglePlayPause() },
            onNext = { playerViewModel.next() },
            onPrevious = { playerViewModel.previous() },
            // Batch 489 — QA checklist gap #1 (kontrol Stop eksplisit), lihat komentar
            // PlayerViewModel.stopPlayback().
            onStopPlayback = { playerViewModel.stopPlayback() },
            onSeek = { playerViewModel.seekTo(it) },
            onShuffle = { playerViewModel.toggleShuffle() },
            onRepeat = { playerViewModel.cycleRepeatMode() },
            onToggleFavorite = { uiState.currentSong?.let { playerViewModel.toggleFavorite(it.id) } },
            onSetSleepTimer = { playerViewModel.setSleepTimer(it) },
            onCancelSleepTimer = { playerViewModel.cancelSleepTimer() },
            onSetSpeed = { playerViewModel.setPlaybackSpeed(it) },
            crossfadeEnabled = crossfadeEnabled,
            onSetCrossfadeEnabled = { playerViewModel.setCrossfadeEnabled(it) },
            onSetVolume = { playerViewModel.setVolume(it) },
            onPlayQueueIndex = { playerViewModel.playFromQueueIndex(it) },
            onMoveQueueItem = { from, to -> playerViewModel.moveQueueItem(from, to) },
            onRemoveFromQueue = { playerViewModel.removeFromQueue(it) },
            onGetLyrics = { id -> playerViewModel.getLyrics(id) },
            onSaveLyrics = { id, text -> playerViewModel.saveLyrics(id, text) },
            onDeleteLyrics = { id -> playerViewModel.deleteLyrics(id) },
            abRepeatPointA = abRepeatPointA,
            abRepeatPointB = abRepeatPointB,
            onSetAbRepeatPointA = { playerViewModel.setAbRepeatPointA(it) },
            onSetAbRepeatPointB = { playerViewModel.setAbRepeatPointB(it) },
            onClearAbRepeat = { playerViewModel.clearAbRepeat() },
            onGetBookmarks = { id -> playerViewModel.getBookmarks(id) },
            onAddBookmark = { id, label, positionMs -> playerViewModel.addBookmark(id, label, positionMs) },
            onDeleteBookmark = { id, bookmarkId -> playerViewModel.deleteBookmark(id, bookmarkId) },
            equalizerState = equalizerState,
            onOpenEqualizer = { playerViewModel.ensureEqualizerAttached() },
            onToggleEqualizerEnabled = { playerViewModel.setEqualizerEnabled(it) },
            onEqualizerBandChange = { band, level -> playerViewModel.setEqualizerBand(band, level) },
            onEqualizerPresetSelect = { index -> playerViewModel.useEqualizerPreset(index) },
            onEqualizerBoldPresetSelect = { preset -> playerViewModel.useBoldEqualizerPreset(preset) },
            audiobookModeEnabled = audiobookModeEnabled,
            onToggleAudiobookMode = { playerViewModel.setAudiobookModeEnabled(it) },
            visualizerEnabled = visualizerEnabled,
            visualizerSupported = visualizerSupported,
            visualizerPermissionGranted = visualizerPermissionGranted,
            visualizerBars = playerViewModel.visualizerBars,
            onOpenVisualizer = { playerViewModel.ensureVisualizerAttached() },
            onCloseVisualizer = { playerViewModel.stopVisualizerCapture() },
            onToggleVisualizerEnabled = { playerViewModel.setVisualizerEnabled(it) },
            onRequestVisualizerPermission = { visualizerPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onSaveSongTags = { song, tags -> playerViewModel.requestSaveTags(song, tags) },
            onCutRingtone = { song, range, destination, label ->
                playerViewModel.requestCutRingtone(song, range, destination, label)
            },
            // Batch 358 — ikon "Plus" baru di Now Playing (samping judul). Sama persis 3 baris
            // yang sudah dipakai LibraryScreen (di atas, ~line 1153-1157), playlists StateFlow-nya
            // pun sudah dikoleksi dari playerViewModel lebih awal di fungsi ini (val playlists),
            // 0 sumber data baru.
            playlists = playlists,
            onAddSongToPlaylist = { id, songId -> playerViewModel.addSongToPlaylist(id, songId) },
            onCreatePlaylist = { name -> playerViewModel.createPlaylist(name) },
            onBack = onBackAction
        )
    }

    // Batch 295 — bungkus Scaffold (bukan cuma pasang provider di root Compose tree lebih
    // atas) supaya scope-nya jelas 1 titik, sama gaya CompositionLocalProvider yang SUDAH ADA
    // di file ini (Batch 24, baris ~210) — badan blok TIDAK di-reindent (pola sama persis
    // Batch 24: minim-diff, bukan reformat besar-besaran demi estetika indentasi).
    CompositionLocalProvider(LocalHazeState provides hazeState) {
    Scaffold(
        // Batch 656 — nilai default M3 = `background`; HANYA Space transparan supaya latar kosmos di belakang terlihat.
        // Batch 759 — Klein Brutalist juga transparan supaya latar gambarnya terlihat.
        // Batch 781 — lima tema ornamen (Apple/Tactile/Calm Retro/Liquid Glass/Aurora) juga transparan agar `ThemeOrnamentBackdrop` terlihat.
        containerColor = if (isSpaceTheme() || isUltramarineTheme() || hasOrnamentBackdrop()) Color.Transparent else MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    action = data.visuals.actionLabel?.let { label ->
                        {
                            TextButton(onClick = { data.performAction() }) {
                                Text(label, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                ) {
                    Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        bottomBar = {
            Column {
                if (widthClass == AppWidthClass.COMPACT &&
                    (barRoute == "home" || barRoute == "library" || barRoute == "settings")
                ) {
                    // Batch 438 — 1 interactionSource per tab, dibagi ke NavigationBarItem (klik)
                    // dan GlassTabIcon (bouncyPress) supaya keduanya sepakat kapan "pressed" true,
                    // pola identik `PinKey`/`RoundGlyphButton` (LockScreen.kt).
                    // Batch 442 — dibaca oleh pointerInput drag-on-tab-bar di bawah (key `Unit`,
                    // coroutine gesture HIDUP TERUS lintas 3 tab supaya 1 drag jari bisa lewati
                    // lebih dari 1 batas tab tanpa putus — lihat rasionalisasi penuh di situ).
                    // `rememberUpdatedState` WAJIB di sini (bukan baca `currentRoute` langsung di
                    // closure `pointerInput(Unit)`) — closure key-`Unit` cuma dibuat SEKALI, baca
                    // `currentRoute` polos di dalamnya akan BEKU ke nilai komposisi pertama
                    // (stale), tidak ikut update tiap kali tab berpindah selama drag berlangsung.
                    // Batch 658 — `barRoute` (bukan `currentRoute`): sorotan/pil bilah ikut tab tersimpan selama pemulihan; di luar itu identik `currentRoute`.
                    val currentRouteState = rememberUpdatedState(barRoute)
                    // Batch 556 — label/ikon kini mengikuti posisi KUNCI (`navPillFocus`), jadi kunci WAJIB sama dgn route aktif
                    // begitu bilah muncul (mis. setelah navigasi lewat NavigationRail di layar lebar lalu kembali compact, atau
                    // balik dari Now Playing). Hanya saat masuk komposisi (bukan tiap pindah tab) -> 0 tabrakan dgn glide tap/drag.
                    LaunchedEffect(Unit) {
                        val idx = TAB_ROUTES.indexOfFirst { it == currentRouteState.value }
                        if (idx >= 0) navPillIndexAnim.snapTo(idx + 0.5f)
                    }
                    val homeTabInteraction = remember { MutableInteractionSource() }
                    val libraryTabInteraction = remember { MutableInteractionSource() }
                    val settingsTabInteraction = remember { MutableInteractionSource() }
                    // Batch 444 — user eksplisit: pill/capsule drag tab-bar (Batch 442) 0 ikut
                    // posisi jari real-time (baru "lompat" pas commit index-crossing). Posisi
                    // kontinu (satuan "index", 0f..TAB_ROUTES.size) selama drag tab-bar aktif,
                    // NaN = tidak sedang drag di SINI (state TERPISAH dari tabDragOffsetPx milik
                    // swipe KONTEN Batch 435/437 — beda area sentuh, 0 saling pakai). Ditulis
                    // SINKRON langsung di loop awaitEachGesture yang sudah ada (bukan lewat
                    // coroutine/snapTo per-delta) — sumbu sinkron-vs-asinkron yang sama yang
                    // sudah dijaga Batch 433/434.
                    val tabBarDragIndexPx = remember { mutableFloatStateOf(Float.NaN) }
                    // Batch 656 — BUG user (screenshot): tab Perpustakaan dipulihkan tapi bilah menyorot Beranda. AKAR: `navPillIndexAnim`
                    // hanya digeser oleh tap/swipe/drag; snap di `LaunchedEffect(Unit)` di atas terjadi SEKALI saat bilah pertama
                    // tampil (rute masih `home`), sedangkan pemulihan Batch 651 memanggil `navigate()` langsung -> kunci tertinggal.
                    // FIX: tiap rute berganti, tunggu 1 frame (jalur tap/swipe/drag meluncurkan animateTo-nya sendiri dulu), lalu
                    // BILA kunci diam (bukan sedang animasi/drag) dan beda dari rute -> snap ke tab rute itu. Jalur normal = 0 perubahan.
                    LaunchedEffect(barRoute) {
                        val idx = TAB_ROUTES.indexOfFirst { it == barRoute }
                        if (idx < 0) return@LaunchedEffect
                        androidx.compose.runtime.withFrameNanos { }
                        val target = idx + 0.5f
                        if (!navPillIndexAnim.isRunning &&
                            tabBarDragIndexPx.floatValue.isNaN() &&
                            kotlin.math.abs(navPillIndexAnim.value - target) > 0.01f
                        ) {
                            navPillIndexAnim.snapTo(target)
                        }
                    }
                    // Tahanan visual (rubber-band) saat jari didorong lewat ujung kolom
                    // pertama/terakhir (Beranda/Pengaturan) — sebelumnya 0 sinyal apa pun, index
                    // cuma coerceIn diam-diam. Pola SAMA PERSIS dgn tabDragOffsetPx/tabDragOffset
                    // (swipe konten Batch 435, di bawah) & AlbumArtHero (NowPlayingScreen.kt,
                    // Batch 434): *Px = sumber kebenaran sinkron dibaca graphicsLayer, Animatable
                    // HANYA dipakai fase springback (reuse tabSwipeScope yang sudah ada) supaya
                    // 0 nge-block awaitEachGesture menunggu gesture berikutnya selama springback
                    // masih jalan.
                    val tabBarOverscrollPx = remember { mutableFloatStateOf(0f) }
                    val tabBarOverscrollAnim = remember { Animatable(0f) }
                    // Batch 657 — mekanisme bilah = video acuan. `tabBarDragFocus` (fungsi tenda dari jari mentah -> lerp warna) DIHAPUS.
                    // `tabBarPressed` = jari sedang menekan bilah: (a) tab rute yang SUDAH aktif tetap berwarna penuh selama jari
                    // menekan (video: Alarm tetap oranye walau pil sudah di Stopwatch, baru putih saat jari diangkat), (b) pemicu
                    // pembesaran bilah. `tabBarPressScale` = skala bilah 1,0 <-> 1,05 (pegas kurang teredam, lihat konstanta di atas).
                    // Keduanya dibaca di fase gambar/graphicsLayer (0 rekomposisi per tekan).
                    val tabBarPressed = remember { mutableStateOf(false) }
                    val tabBarPressScale = remember { Animatable(1f) }
                    val pillPosition: () -> Float = { navPillPosition() }
                    // Batch 556 — `isTabBarDragging` DIHAPUS: `GlassTabIcon` tak lagi punya animasi sendiri (fokus = posisi kunci).
                    // Batch 448 — ROMBAK TOTAL (gantikan pendekatan "bridge" Batch 446). Root
                    // cause seam/double-pill yang dilaporkan user (dikonfirmasi frame-by-frame
                    // dari video referensi): Batch 446 menambah 1 pill BARU via `drawWithContent`
                    // tapi 3 pill LAMA per-tab (`GlassTabIcon`) TETAP jalan bersamaan — 2 sistem
                    // gambar pill aktif serentak selama drag = tumpang-tindih kotak dgn seam
                    // kelihatan (persis yg direkam user). Fix root-cause (bukan tempel lapisan
                    // ke-3): 3 pill lama DIHAPUS TOTAL (lihat `GlassTabIcon`) — SEKARANG HANYA 1
                    // pill yang pernah digambar, di SINI, aktif di SEMUA state (idle/tap/drag/
                    // nudge), bukan cuma saat drag spt bridge lama.
                    // `navPillIndexAnim`: satu-satunya sumber posisi "rest" pill (satuan index
                    // kontinu, mis. 1.5 = tengah kolom ke-2 dari 3), dipakai saat TIDAK sedang
                    // drag langsung di tab-bar (idle/nudge-konten/baru selesai drag). Selama drag
                    // LANGSUNG di tab-bar, posisi dibaca live dari `tabBarDragIndexPx` (mentah,
                    // 1:1 jari, pola sinkron yang sama persis dipertahankan dari Batch 444/445) —
                    // disinkronkan via snapTo+animateTo eksplisit di 3 jalur: selesai drag LANGSUNG
                    // di tab-bar (di bawah, dekat `tabBarDragIndexPx.floatValue = Float.NaN`), 3
                    // onClick tap biasa (dekat tiap `NavigationBarItem`), DAN (Batch 479) selesai
                    // drag swipe KONTEN (`content =`, blok pointerInput di luar `Scaffold` ini) —
                    // 0 LaunchedEffect(currentRoute) generik dipasang di titik mana pun supaya 0
                    // race kondisi start-animasi ganda antar 3 jalur di atas. Batch 479 — deklarasi
                    // DIPINDAH (hoisted) ke scope `AppNavHost` atas (dekat `tabDragOffsetPx`) supaya
                    // jalur ke-3 di atas (`content =`, scope terpisah dari `bottomBar =` ini) bisa
                    // ikut menyentuhnya — lihat komentar lengkap di titik deklarasi barunya untuk
                    // root cause penuh. Nilai awal (di titik deklarasi) = index tab aktif SAAT
                    // AppNavHost pertama komposisi (bukan hardcode 0/tengah), 0 lompatan visual
                    // pas start app di tab mana pun.
                    // Batch 555 — depth bilah tab (referensi `SkeuTabBar` Boomly B191: palung CEKUNG + SATU kunci TIMBUL
                    // yang meluncur), SEMUA 6 tema. `navBarBase` = warna permukaan bar yang SUDAH tampil sebelumnya
                    // (default `NavigationBar`) -> lantai palung diturunkan darinya, palet tema tidak diganti. Warna
                    // kunci: Skeu = `secondaryContainer` (identik latar tab terpilih lama, `selectedIconColor` M3 tetap
                    // terbaca); tema lain = primary 16% di atas bar (identik pill alpha-0.16 lama).
                    val navBarBase = NavigationBarDefaults.containerColor
                    val navBarKeyBase = if (isSkeuTheme()) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        androidx.compose.ui.graphics.lerp(navBarBase, MaterialTheme.colorScheme.primary, 0.16f)
                    }
                    val navBarContentColor = MaterialTheme.colorScheme.onSurface
                    // Batch 565 — kunci geser Neumorphism ikut sistem anggur/ruby/gilt (`neuSlidingKey(wine = true)`): wash anggur +
                    // pendar ruby di belakang ikon + hairline gilt atas. Warna dasar kunci TETAP `secondaryContainer` (pasangan
                    // kontras `selectedIconColor`/`selectedTextColor` tak berubah); tema lain 0 perubahan.
                    val navBarKeyWine = isSkeuTheme()
                    NavigationBar(
                        // Batch 439 — referensi iOS Jam: bar bawah bukan persegi nempel penuh
                        // ke tepi layar, tapi kapsul rounded yang "mengambang" dengan jarak dari
                        // 3 tepi (kiri/kanan/bawah). `NavigationBar` M3 sendiri 0 parameter
                        // `shape` publik (Surface internalnya default persegi) — `.clip(...)`
                        // dipasang LANGSUNG di modifier terluar composable ini, cukup untuk
                        // membulatkan render akhirnya tanpa bongkar internal M3. `.padding(...)`
                        // WAJIB di LUAR `.clip(...)` (urutan modifier menentukan) supaya jaraknya
                        // benar-benar "di luar" kapsul (margin), bukan padding konten di DALAM
                        // kapsul yang sudah dibulatkan. `windowInsets` bawaan NavigationBar (utk
                        // gesture-nav Android) TIDAK disentuh — margin 12.dp di bawah ini
                        // tambahan DI ATAS inset itu, bukan pengganti, jadi 0 risiko kapsul
                        // ketutup gesture bar.
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            // Batch 725 — tinggi bilah DIKUNCI `NAV_BAR_HEIGHT_DP` (BottomNavBar.kt; dulu minimum M3 80.dp = ±15.dp kosong di
                            // atas/bawah pil, user: "bilah tab masih kebesaran. tidak fit dengan pil geser nya"). `height` tetap = batas
                            // keras sehingga `defaultMinSize(80.dp)` internal M3 ikut terpotong; pil = `TAB_PILL_*_FRACTION` dari tinggi ini.
                            .height(NAV_BAR_HEIGHT_DP.dp)
                            // Batch 555 — `.clip(RoundedCornerShape(28.dp))` + garis catch-light atas (Tactile/Skeu) DIGANTI palung
                            // cekung `neuTrough()` (sudah mengandung clip yang sama persis; garis sorot di tepi ATAS bertentangan dgn
                            // cahaya kiri-atas pada permukaan cekung). TETAP SETELAH `.padding(...)` (margin di luar palung).
                            // Batch 657 — bilah MEMBESAR 1,05x selagi ditekan (video acuan): `graphicsLayer` skala DI LUAR `neuTrough()` supaya
                            // palung + kunci + ikon + lapisan warna ter-klip membesar SEREMPAK (satu transform = 0 selisih geometri
                            // antar-lapisan); `pointerInput` di bawah berada di DALAM layer ini sehingga koordinat jari dipetakan balik
                            // ke ruang lokal tak-berskala -> pil tetap tepat di bawah jari pada layar. Pivot default = tengah bilah.
                            .graphicsLayer {
                                val pressScale = tabBarPressScale.value
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .neuTrough(RoundedCornerShape(28.dp), navBarBase)
                            // Batch 657 — GESTUR BILAH = video acuan (diukur frame-by-frame, lihat konstanta NAV_* di atas file):
                            // (1) tekan -> bilah membesar 1,05x (pegas) + pil MELUNCUR (pegas) ke jari; geser -> pil mengikuti jari dgn
                            //     jeda pegas, dijepit ke pusat tab pertama/terakhir; (2) KONTEN/RUTE TIDAK berpindah di tengah geseran
                            //     (Batch 442-444 memanggil `navigate()` tiap lintas batas tab + haptik): rute baru dikomit SEKALI saat
                            //     jari diangkat, ke tab di bawah titik lepas (`hoveredIndex`, posisi event UP ikut diproses — Batch 452);
                            //     (3) saat diangkat bilah kembali ke 1,0x dan pil menetap di pusat tab tujuan; (4) haptik tiap jari
                            //     melewati batas tab (tanpa navigasi). Tap polos = kasus khusus gestur yang sama (tekan + lepas di tab
                            //     yang sama), jadi `onClick` `selectable` tidak lagi dipicu sentuhan: event UP dikonsumsi di sini
                            //     (pass Initial = sebelum anak). `onClick` tetap ada untuk TalkBack/keyboard (aksi semantik).
                            // `PointerEventPass.Initial` + key `Unit` = alasan Batch 442 tetap berlaku (coroutine hidup lintas tab;
                            // `currentRouteState` agar tak beku). `finally` WAJIB: bila komposisi bilah lepas di tengah gestur (mis.
                            // pindah ke Now Playing) status tekan/skala tidak boleh tertinggal.
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                    val barWidthPx = size.width.toFloat()
                                    if (barWidthPx <= 0f) return@awaitEachGesture
                                    val tabCount = TAB_ROUTES.size
                                    tabSwipeScope.launch { tabBarOverscrollAnim.stop() }
                                    tabBarPressed.value = true
                                    tabSwipeScope.launch { tabBarPressScale.animateTo(NAV_BAR_PRESS_SCALE, navBarPressSpec()) }
                                    var hoveredIndex = tabIndexAt(down.position.x, barWidthPx, tabCount)
                                    // Tap (jari belum melewati touch slop) = pil meluncur ke PUSAT tab yang ditekan; baru setelah jari
                                    // bergeser melewati slop (`dragging`, sticky) pil mengikuti jari. Mencegah pil berhenti "di antara"
                                    // tab saat menekan dekat tepi kolom.
                                    val touchSlop = viewConfiguration.touchSlop
                                    var dragging = false
                                    // Target DITANGKAP ke val lokal sebelum `launch` (coroutine jalan belakangan; membaca state-nya
                                    // langsung bisa menemukan NaN yg diset `finally` saat jari sudah lepas -> `animateTo(NaN)`).
                                    val downTarget = hoveredIndex + 0.5f
                                    tabBarDragIndexPx.floatValue = downTarget
                                    tabSwipeScope.launch { navPillIndexAnim.animateTo(downTarget, navKeyGlideSpec()) }
                                    var released = false
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: break
                                            val rawX = change.position.x
                                            val x = rawX.coerceIn(0f, barWidthPx)
                                            val newIndex = tabIndexAt(x, barWidthPx, tabCount)
                                            if (newIndex != hoveredIndex) {
                                                hoveredIndex = newIndex
                                                tabSwipeHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            if (!dragging && kotlin.math.abs(x - down.position.x) > touchSlop) dragging = true
                                            val pillTarget = if (dragging) {
                                                tabPillTarget(x, barWidthPx, tabCount)
                                            } else {
                                                hoveredIndex + 0.5f
                                            }
                                            tabBarDragIndexPx.floatValue = pillTarget
                                            tabSwipeScope.launch { navPillIndexAnim.animateTo(pillTarget, navKeyGlideSpec()) }
                                            // Tahanan visual (Batch 444): overscroll dari rawX (BUKAN x yg di-coerce), redaman 0.3f, ±24px.
                                            val overscroll = when {
                                                rawX < 0f -> rawX
                                                rawX > barWidthPx -> rawX - barWidthPx
                                                else -> 0f
                                            }
                                            tabBarOverscrollPx.floatValue = (overscroll * 0.3f).coerceIn(-24f, 24f)
                                            // `pressed` dicek TERAKHIR (Batch 452): posisi event UP sudah diproses di atas.
                                            if (!change.pressed) {
                                                change.consume()
                                                released = true
                                                break
                                            }
                                        }
                                    } finally {
                                        tabBarPressed.value = false
                                        tabBarDragIndexPx.floatValue = Float.NaN
                                        tabSwipeScope.launch { tabBarPressScale.animateTo(1f, navBarPressSpec()) }
                                        tabSwipeScope.launch {
                                            tabBarOverscrollAnim.snapTo(tabBarOverscrollPx.floatValue)
                                            tabBarOverscrollAnim.animateTo(
                                                0f,
                                                spring(
                                                    // Batch 581 — default Compose, tanpa pantulan.
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            ) {
                                                tabBarOverscrollPx.floatValue = value
                                            }
                                        }
                                    }
                                    // Dicapai HANYA bila loop selesai tanpa pengecualian (pembatalan komposisi melompati ini).
                                    val fromRoute = currentRouteState.value
                                    val commitIndex = if (released) {
                                        hoveredIndex
                                    } else {
                                        TAB_ROUTES.indexOfFirst { it == fromRoute }.coerceAtLeast(0)
                                    }
                                    val target = TAB_ROUTES.getOrNull(commitIndex)
                                    if (target != null && target != fromRoute) {
                                        navController.navigate(target) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    tabSwipeScope.launch { navPillIndexAnim.animateTo(commitIndex + 0.5f, navKeyGlideSpec()) }
                                }
                            }
                            .graphicsLayer { translationX = tabBarOverscrollPx.floatValue }
                            // Batch 555 — KUNCI TIMBUL (depth) di dalam palung `neuTrough()`; menggantikan pill alpha-0.16/stroke putih
                            // lama (Batch 448, digambar DI ATAS ikon lewat `drawWithContent`) dan latar `secondaryContainer` statis Skeu di
                            // `GlassTabIcon` -> SATU kunci untuk 6 tema, digambar DI BELAKANG ikon/label (Surface NavigationBar transparan,
                            // lihat `containerColor` di bawah). Geometri = `TAB_PILL_*_FRACTION` (Batch 725: 84% lebar kolom x 84% tinggi bar; dulu 74%/62%), sudut 16.dp,
                            // pusat = `idxPos` (satuan tab) di-clamp ke tepi bar. Sumber posisi 3 tingkat TIDAK berubah (Batch 448): (1) drag
                            // LANGSUNG di bar (`tabBarDragIndexPx`), (2) nudge swipe-konten (`tabDragOffsetPx`), (3) rest `navPillIndexAnim`.
                            // Lambda dibaca di fase GAMBAR (0 rekomposisi per frame); hanya menutup 3 state stabil hasil `remember`.
                            .neuSlidingKey(
                                shape = RoundedCornerShape(16.dp),
                                base = navBarKeyBase,
                                count = TAB_ROUTES.size,
                                widthFraction = TAB_PILL_WIDTH_FRACTION,
                                heightFraction = TAB_PILL_HEIGHT_FRACTION,
                                wine = navBarKeyWine
                            ) {
                                // Batch 657 — posisi kunci = SATU sumber `navPillPosition()` (pegas + nudge swipe-konten); jari mentah
                                // TIDAK lagi dibaca langsung (pil mengikuti jari lewat pegas, jeda ±0,1 tab seperti video acuan).
                                pillPosition()
                            },
                        // Batch 555 — Surface NavigationBar TRANSPARAN + tonalElevation 0: lantai palung (`neuTrough()`) dan kunci
                        // timbul digambar di modifier di atas, di BELAKANG ikon/label; container opak default akan menutupinya.
                        // `contentColor` dikunci = `onSurface` (nilai default sebelumnya utk container `surfaceContainer`) karena
                        // `contentColorFor(Transparent)` = Unspecified. Catatan lama Batch 53/57 (tonalElevation 6.dp utk Tactile/Skeu
                        // agar accent surfaceTint tak mendominasi) tidak berlaku lagi: tanpa overlay tonal sama sekali.
                        containerColor = Color.Transparent,
                        contentColor = navBarContentColor,
                        tonalElevation = 0.dp,
                        // Batch 444 — user: "border tab nav terluar kebesaran". Root cause:
                        // `windowInsets` DEFAULT NavigationBar (`NavigationBarDefaults.windowInsets`)
                        // masih mereservasi tinggi system-nav-bar DI DALAM capsule (Batch 439 0
                        // pernah sentuh param ini — lihat komentar lama di `.padding(...)` atas:
                        // "margin 12.dp TAMBAHAN di atas inset itu, BUKAN pengganti"), padahal
                        // capsule ini sudah "mengambang" lewat margin luar sejak Batch 439 — jadi
                        // inset system-bar itu kini DOBEL terhitung (sekali di dalam tinggi
                        // capsule, sekali lagi di margin luar), bikin capsule terlihat lebih
                        // tebal/besar dari semestinya. Fix: nolkan `windowInsets` di titik ini
                        // SAJA (bukan ganti default NavigationBarDefaults.windowInsets app-wide) —
                        // margin luar 12.dp bawah (Batch 439) TETAP jalan sendiri, tetap 0 risiko
                        // capsule ketutup gesture-nav (device minSdk 31 = gesture-nav umum, margin
                        // 12.dp historisnya sudah cukup sebelum inset dobel ini ditambah).
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        // Batch 449 — `NavigationBarItem` M3 DIHAPUS TOTAL dari 3 titik pemakaian
                        // ini (root cause kilatan kotak abu-abu di tab yang baru ditinggalkan,
                        // lihat komentar panjang di definisi `CustomNavBarTabItem`, dekat
                        // `GlassTabIcon`/`NoRippleIndication`) — diganti `CustomNavBarTabItem` x3.
                        // `selected`/`onClick`/route-navigate/`navPillIndexAnim.animateTo(...)` di
                        // masing-masing 0 diubah SAMA SEKALI (logic isinya identik persis, cuma
                        // pindah wadah pemanggilan dari slot `onClick=`/`icon=` NavigationBarItem
                        // ke param `onClick=`/trailing-lambda `CustomNavBarTabItem`).
                        // `CompositionLocalProvider(LocalIndication provides NoRippleIndication)`
                        // (Batch 439) yang dulu membungkus blok ini juga DIHAPUS — sudah tidak
                        // relevan (0 lagi ada NavigationBarItem yang baca `LocalIndication` di
                        // sini), `.selectable(indication = null, ...)` di `CustomNavBarTabItem`
                        // sudah cukup, 0 override composition-local diperlukan lagi.
                        CustomNavBarTabItem(
                            selected = barRoute == "home",
                            onClick = {
                                // Batch 301 — user melaporkan stuttering pas transisi antar tab
                                // (beda dari stutter SCROLL Batch 300 yang sudah dijawab lewat
                                // blurRadius). Root cause: `popUpTo`/`navigate` di 6 titik ini
                                // (3 tab bawah + 3 NavigationRailItem, pola identik) 0
                                // pernah pakai `saveState`/`restoreState` — tiap tap tab
                                // MENGHANCURKAN TOTAL layar tujuan (LazyColumn state, scroll
                                // position, ViewModel scope) lalu membangunnya dari nol, bukan
                                // cuma pindah tampilan. Ini pola resmi Google utk bottom nav.
                                // `inclusive = true` di sini (khusus Home) juga dilepas — grep
                                // CHANGELOG/komentar lama 0 nemuin alasan terdokumentasi kenapa
                                // Home beda sendiri dari Library/Settings di bawah, jadi ini
                                // disamakan jadi 1 pola konsisten bertiga, bukan kasus khusus.
                                navController.navigate("home") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                // Batch 448 — tap biasa (0 drag): pill unified ikut pindah ke
                                // kolom ini, tween 220ms SAMA PERSIS `glassAlphaAnim` (icon/label)
                                // supaya tiba bersamaan. Animatable.animateTo mulai otomatis dari
                                // posisi TERKINI (kalau lagi mid-animasi tap sebelumnya, pola sama
                                // `glassAlphaAnim`) — 0 penanganan spesial dibutuhkan.
                                tabSwipeScope.launch { navPillIndexAnim.animateTo(0.5f, navKeyGlideSpec()) }
                            },
                            interactionSource = homeTabInteraction,
                            tabCount = TAB_ROUTES.size,
                            pillPosition = pillPosition,
                            revealAll = { tabBarPressed.value && currentRouteState.value == "home" }
                        ) { highlighted ->
                            // Batch 657 — trailing-lambda dipanggil DUA kali oleh `CustomNavBarTabItem` (lapisan dasar `highlighted =
                            // false` + salinan warna aksen yang di-klip ke bentuk pil, `highlighted = true`); wajib murni/tanpa efek samping.
                            GlassTabIcon(
                                icon = Icons.Default.Home,
                                label = "Beranda",
                                highlighted = highlighted
                            )
                        }
                        CustomNavBarTabItem(
                            selected = barRoute == "library",
                            onClick = {
                                // Batch 301 — sama seperti onClick "home" di atas.
                                navController.navigate("library") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                // Batch 448 — sama seperti onClick "home" di atas.
                                tabSwipeScope.launch { navPillIndexAnim.animateTo(1.5f, navKeyGlideSpec()) }
                            },
                            interactionSource = libraryTabInteraction,
                            tabCount = TAB_ROUTES.size,
                            pillPosition = pillPosition,
                            revealAll = { tabBarPressed.value && currentRouteState.value == "library" }
                        ) { highlighted ->
                            // Batch 657 — sama seperti "home" di atas.
                            GlassTabIcon(
                                icon = Icons.Default.LibraryMusic,
                                label = "Perpustakaan",
                                highlighted = highlighted
                            )
                        }
                        CustomNavBarTabItem(
                            selected = barRoute == "settings",
                            onClick = {
                                // Batch 301 — sama seperti onClick "home" di atas.
                                navController.navigate("settings") {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                // Batch 448 — sama seperti onClick "home" di atas.
                                tabSwipeScope.launch { navPillIndexAnim.animateTo(2.5f, navKeyGlideSpec()) }
                            },
                            interactionSource = settingsTabInteraction,
                            tabCount = TAB_ROUTES.size,
                            pillPosition = pillPosition,
                            revealAll = { tabBarPressed.value && currentRouteState.value == "settings" }
                        ) { highlighted ->
                            // Batch 657 — sama seperti "home" di atas.
                            GlassTabIcon(
                                icon = Icons.Default.Settings,
                                label = "Pengaturan",
                                highlighted = highlighted
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Batch 101 — Adaptive: NavigationRail permanen di Medium/Expanded (tablet, foldable
            // terbuka, Chromebook, split-screen lebar) menggantikan NavigationBar bawah — hemat
            // tinggi layar & memanfaatkan ruang horizontal yang nganggur di layar lebar. Compact
            // (HP potret biasa) TIDAK tersentuh sama sekali, NavigationBar bawah tetap seperti
            // semula persis (lihat guard widthClass == COMPACT di atas).
            if (widthClass != AppWidthClass.COMPACT) {
                // Batch 639 — screenshot user (Now Playing landscape): panel rail ±400px dgn ±98px ruang kosong di kiri (≈ offset panel dari
                // tepi kiri layar, 100px) + ±73px di atas isinya (≈ tinggi bilah status), dan label "Perpustakaan" menempel tepi kanan panel. AKAR: `Scaffold` sudah memberi
                // `padding` inset sistem ke Row ini (panel mulai di x = inset kiri; bilah status di atas), lalu `NavigationRail`
                // menambahkan `windowInsets` DEFAULT-nya (systemBars: start + vertikal) sekali lagi DI DALAM panel -> inset DOBEL
                // (pola sama Batch 444 pada NavigationBar bawah). Fix: nolkan `windowInsets` rail di titik ini SAJA + label
                // diberi napas 4dp kiri/kanan (nilai sama Batch 452) supaya label terpanjang tak rata tepi panel.
                NavigationRail(windowInsets = WindowInsets(0, 0, 0, 0)) {
                    NavigationRailItem(
                        selected = barRoute == "home",
                        onClick = {
                            // Batch 301 — mirror NavigationBarItem "home" fix di atas (layar
                            // Medium/Expanded pakai Rail ini, bukan NavigationBar bawah).
                            navController.navigate("home") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Beranda", modifier = Modifier.padding(horizontal = 4.dp)) }
                    )
                    NavigationRailItem(
                        selected = barRoute == "library",
                        onClick = {
                            // Batch 301 — sama seperti onClick "home" Rail di atas.
                            navController.navigate("library") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = null) },
                        label = { Text("Perpustakaan", modifier = Modifier.padding(horizontal = 4.dp)) }
                    )
                    NavigationRailItem(
                        selected = barRoute == "settings",
                        onClick = {
                            // Batch 301 — sama seperti onClick "home" Rail di atas.
                            navController.navigate("settings") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Pengaturan", modifier = Modifier.padding(horizontal = 4.dp)) }
                    )
                }
            }
        // Batch 477 — FIX BUG (laporan user: "video drag langsung lintas tab ternyata tidak
        // berefek pada pergerakan bilah bottom nav sama sekali"): root cause — pointerInput di
        // bawah (Batch 435, content-area swipe) di-key `currentRoute`. Persis pola bahaya yang
        // SUDAH didokumentasikan di `currentRouteState`/Batch 442 (dekat NavigationBar di atas):
        // begitu `navigate()` di `onDragEnd` mengubah `currentRoute`, key berubah → Compose
        // cancel+restart coroutine gesture ini di komposisi berikutnya. Untuk drag SATU tab tetap
        // 0 kelihatan (restart terjadi SETELAH gesture selesai), tapi utk swipe LANGSUNG LINTAS
        // >1 tab dalam 1 gesture kontinu (jari belum terangkat): begitu batas tab pertama
        // terlewati, instance lama mati, instance baru cuma `awaitFirstDown()` — down utk jari
        // yg SUDAH menekan sejak awal TIDAK PERNAH datang lagi, sisa drag itu 0 diproses sama
        // sekali (tabDragOffsetPx/tabMagnifyFocus/nudge konten beku, pill/label bottom nav 0
        // bergerak lagi). `currentRouteState` yang sudah ada (Batch 442, dekat deklarasi
        // `homeTabInteraction`) TIDAK bisa dipakai ulang di sini — scope-nya di dalam lambda
        // `bottomBar =` milik `Scaffold`, sudah di luar jangkauan di lambda `content =` ini. Fix:
        // instance BARU (scope lokal di sini saja, 0 mengubah yang lama sama sekali) + key
        // `pointerInput` diganti `Unit` di bawah — 0 formula/threshold 120px/damping 0.3f/clamp
        // ±40px Batch 435/437 disentuh, murni pindah pola sinkronisasi state yg SUDAH terbukti.
        val contentSwipeRouteState = rememberUpdatedState(currentRoute)
        val isOnTabRoute = TAB_ROUTES.any { it == currentRoute }
        Box(
            modifier = Modifier
                .weight(1f)
                // Batch 329 — `.hazeSource(state = hazeState)` (Batch 296) DILEPAS. Root cause:
                // user matikan `hazeEffect` permanen app-wide (BlurUtils.kt) krn ini + MiniPlayerBar
                // yang terus resample tiap frame selama musik main adalah biaya GPU yang sudah
                // diperingatkan sejak awal. Kalau capture ini dibiarkan terpasang tanpa 1 consumer
                // pun, tetap bayar sebagian besar biaya capture tsb demi 0 manfaat visual — jadi
                // dilepas juga, bukan cuma dinonaktifkan di sisi consumer. `hazeState`/
                // `CompositionLocalProvider(LocalHazeState)` di bawah SENGAJA TIDAK dibongkar —
                // reuse persis state Batch 295 (murni plumbing, 0 consumer), lihat rasionalisasi
                // penuh di BlurUtils.kt.
                // Batch 435 — nudge visual damped searah jari selama swipe (feedback "tergenggam",
                // bukan page-turn 1:1 — page-swap SEBENARNYA tetap lewat fade NavHost Batch 330
                // begitu navigate() terpicu, translationX ini cuma sinyal tangkapan gesture).
                .graphicsLayer { translationX = tabDragOffsetPx.floatValue }
                .then(
                    if (isOnTabRoute) {
                        Modifier.pointerInput(Unit) {
                            var totalTabDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    totalTabDrag = 0f
                                    // jaring pengaman sama seperti AlbumArtHero: hentikan
                                    // springback lama supaya tidak menimpa drag baru.
                                    tabSwipeScope.launch { tabDragOffset.stop() }
                                },
                                onDragEnd = {
                                    val fromIdx = TAB_ROUTES.indexOfFirst { it == contentSwipeRouteState.value }
                                    val targetRoute = when {
                                        totalTabDrag < -120f -> TAB_ROUTES.getOrNull(fromIdx + 1)
                                        totalTabDrag > 120f -> TAB_ROUTES.getOrNull(fromIdx - 1)
                                        else -> null
                                    }
                                    if (targetRoute != null) {
                                        tabSwipeHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        // Pola navigate IDENTIK dgn onClick NavigationBarItem/
                                        // NavigationRailItem (Batch 301) — 0 state baru, reuse
                                        // saveState/restoreState yang sudah ada.
                                        navController.navigate(targetRoute) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        // Batch 479 — FIX root cause (data log instrumentasi Batch
                                        // 478 dikonfirmasi user: drag/navigate di atas TERBUKTI
                                        // jalan normal, currentRoute berubah sesuai target — tapi
                                        // pill bottom nav tetap diam). Penyebab sebenarnya:
                                        // `navPillIndexAnim` (deklarasi di-hoist ke scope
                                        // AppNavHost atas, lihat komentar di titik deklarasinya)
                                        // SEBELUMNYA cuma disinkronkan dari 2 jalur — selesai drag
                                        // LANGSUNG di tab-bar (Batch 444/448) & onClick 3
                                        // `NavigationBarItem` (Batch 448) — blok swipe KONTEN ini
                                        // manggil navController.navigate() langsung TANPA PERNAH
                                        // menyentuh navPillIndexAnim, jadi pill kehilangan sinyal
                                        // pindah tab walau navigasi & konten sudah benar
                                        // berpindah. Fix: 1 panggilan eksplisit tambahan HANYA di
                                        // jalur ini (bukan LaunchedEffect(currentRoute) generik —
                                        // sengaja dihindari, lihat rasionalisasi asli di titik
                                        // deklarasi navPillIndexAnim, supaya 0 race start-animasi
                                        // ganda dgn 2 jalur lain) — pola tween(220) IDENTIK dgn 3
                                        // onClick NavigationBarItem, 0 angka/formula baru.
                                        tabSwipeScope.launch {
                                            val keyTo = TAB_ROUTES.indexOfFirst { it == targetRoute } + 0.5f
                                            navPillIndexAnim.animateTo(keyTo, navKeyGlideSpec())
                                        }
                                    }
                                    tabSwipeScope.launch {
                                        tabDragOffset.snapTo(tabDragOffsetPx.floatValue)
                                        tabDragOffset.animateTo(
                                            0f,
                                            spring(
                                                // Batch 581 — default Compose, tanpa pantulan.
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        ) {
                                            tabDragOffsetPx.floatValue = value
                                        }
                                    }
                                },
                                onDragCancel = {
                                    tabSwipeScope.launch {
                                        tabDragOffset.snapTo(tabDragOffsetPx.floatValue)
                                        tabDragOffset.animateTo(
                                            0f,
                                            spring(
                                                // Batch 581 — default Compose, tanpa pantulan.
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        ) {
                                            tabDragOffsetPx.floatValue = value
                                        }
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalTabDrag += dragAmount
                                    change.consume()
                                    tabDragOffsetPx.floatValue = (totalTabDrag * 0.3f).coerceIn(-40f, 40f)
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.clipToBounds().graphicsLayer { this.alpha = if (tabRestoreSettled) 1f else 0f },
            // Batch 330 — default crossfade app-wide (tab bawah home/library/settings +
            // push stats_dashboard). Sebelum ini 0 enter/exitTransition di level NavHost =
            // cut instan bawaan Compose Navigation, kontras dgn "now_playing" yang sudah
            // punya slide+fade sendiri sejak lama. Angka 200/150 REUSE persis dari yang
            // sudah ada (tween(200) exitTransition "now_playing" bawah, tween(150) fadeIn
            // NowPlayingScreen.kt) — bukan angka baru. Simetris maju/mundur (pop = sama
            // dgn forward) karena tab switch bukan hierarki push/pop searah.
            // Batch 481 — durasi 200/150 di bawah 0 diubah (masih Motion.DURATION_STANDARD/
            // DURATION_QUICK, alias angka yang sama persis), yang diubah HANYA easing:
            // default `tween()` bawaan (FastOutSlowInEasing, kurva Material) diganti
            // `Motion.IosEasing` (S-curve iOS) sesuai instruksi eksplisit user batch ini
            // ("polish animasi/transisi biar mulus like iOS"). Non-breaking murni di
            // lapisan kurva, 0 formula/threshold gesture lain disentuh.
            // Batch 851 — antar tab: dua halaman bergeser bersama (tanpa tumpang tindih pudar). Selain itu tetap pudar.
            enterTransition = {
                val direction = tabSlideDirection()
                when {
                    !tabRestoreSettled -> EnterTransition.None
                    direction != null -> slideIntoContainer(direction, tabSlideSpec())
                    else -> fadeIn(animationSpec = tween(Motion.DURATION_STANDARD, easing = Motion.IosEasing))
                }
            },
            exitTransition = {
                val direction = tabSlideDirection()
                when {
                    !tabRestoreSettled -> ExitTransition.None
                    direction != null -> slideOutOfContainer(direction, tabSlideSpec())
                    else -> fadeOut(animationSpec = tween(Motion.DURATION_QUICK, easing = Motion.IosEasing))
                }
            },
            popEnterTransition = {
                tabSlideDirection()?.let { slideIntoContainer(it, tabSlideSpec()) }
                    ?: fadeIn(animationSpec = tween(Motion.DURATION_STANDARD, easing = Motion.IosEasing))
            },
            popExitTransition = {
                tabSlideDirection()?.let { slideOutOfContainer(it, tabSlideSpec()) }
                    ?: fadeOut(animationSpec = tween(Motion.DURATION_QUICK, easing = Motion.IosEasing))
            }
        ) {
            composable("home") {
                var showHomeEqualizer by androidx.compose.runtime.saveable.rememberSaveable {
                    androidx.compose.runtime.mutableStateOf(false)
                }
                HomeScreen(
                    rawSongs = librarySongs,
                    loading = libraryLoading,
                    favoriteIds = favoriteIds,
                    onSongClick = { songs, index -> playerViewModel.playQueue(songs, index) },
                    // Batch 743 — seksi otomatis Beranda: antrean diperluas dgn lagu lain dari pustaka (anti kurungan 13-15 lagu).
                    onSectionSongClick = { section, index, library -> playerViewModel.playFromSection(section, index, library) },
                    resumePreview = { songs -> playerViewModel.peekSavedSong(songs) },
                    onResumeClick = { songs -> playerViewModel.resumeFromSaved(songs) },
                    recentSongsProvider = { songs -> playerViewModel.getRecentSongs(songs) },
                    mostPlayedProvider = { songs -> playerViewModel.getMostPlayedSongs(songs) },
                    topArtistMixProvider = { songs -> playerViewModel.getTopArtistMix(songs) },
                    flashbackProvider = { songs -> playerViewModel.getFlashback(songs) },
                    statsVersion = statsVersion,
                    onShuffleAll = { songs -> playerViewModel.shuffleAll(songs) },
                    // Batch 755 — kartu "Lanjutkan" disembunyikan bila lagu itu sudah termuat di mini player.
                    currentSongId = uiState.currentSong?.id,
                    onOpenStats = { navController.navigate("stats_dashboard") },
                    onOpenEqualizer = { showHomeEqualizer = true }
                )
                if (showHomeEqualizer) {
                    // Pasang efek juga saat sheet dipulihkan setelah rotasi.
                    LaunchedEffect(Unit) { playerViewModel.ensureEqualizerAttached() }
                    com.rudi.audioplayer.ui.EqualizerSheet(
                        state = equalizerState,
                        onDismiss = { showHomeEqualizer = false },
                        onToggleEnabled = { playerViewModel.setEqualizerEnabled(it) },
                        onBandChange = { band, level -> playerViewModel.setEqualizerBand(band, level) },
                        onPresetSelect = { index -> playerViewModel.useEqualizerPreset(index) },
                        onBoldPresetSelect = { preset -> playerViewModel.useBoldEqualizerPreset(preset) }
                    )
                }
            }
            composable("library") {
                // Batch 726 — menu ⋮ lagu di Library kini punya "Edit Info Lagu": penyimpan tag sama
                // dengan yang dipakai Now Playing (`requestSaveTags`, alur izin tulis sudah global di sini).
                CompositionLocalProvider(
                    LocalSongTagSaver provides { song, tags -> playerViewModel.requestSaveTags(song, tags) }
                ) {
                LibraryScreen(
                    rawSongs = librarySongs,
                    loading = libraryLoading,
                    onRescan = { playerViewModel.refreshLibrary() },
                    favoriteIds = favoriteIds,
                    onToggleFavorite = { playerViewModel.toggleFavorite(it) },
                    onSongClick = { songs, index -> playerViewModel.playQueue(songs, index) },
                    onPlayNext = { song ->
                        if (uiState.currentSong == null) {
                            playerViewModel.playQueue(listOf(song), 0)
                        } else {
                            playerViewModel.playNext(song)
                        }
                    },
                    onAddToQueue = { song ->
                        if (uiState.currentSong == null) {
                            playerViewModel.playQueue(listOf(song), 0)
                        } else {
                            playerViewModel.addToQueue(song)
                        }
                    },
                    playlists = playlists,
                    onCreatePlaylist = { name -> playerViewModel.createPlaylist(name) },
                    onDeletePlaylist = { id -> playerViewModel.deletePlaylist(id) },
                    onRenamePlaylist = { id, name -> playerViewModel.renamePlaylist(id, name) },
                    onAddSongToPlaylist = { id, songId -> playerViewModel.addSongToPlaylist(id, songId) },
                    onRemoveSongFromPlaylist = { id, songId -> playerViewModel.removeSongFromPlaylist(id, songId) },
                    onMoveSongInPlaylist = { id, from, to -> playerViewModel.moveSongInPlaylist(id, from, to) },
                    smartPlaylists = smartPlaylists,
                    onCreateSmartPlaylist = { playlist -> playerViewModel.createSmartPlaylist(playlist) },
                    onUpdateSmartPlaylist = { playlist -> playerViewModel.updateSmartPlaylist(playlist) },
                    onDeleteSmartPlaylist = { id -> playerViewModel.deleteSmartPlaylist(id) },
                    customFolders = customFolders,
                    onAddCustomFolder = { uri -> playerViewModel.addCustomFolder(uri) },
                    onRemoveCustomFolder = { uri -> playerViewModel.removeCustomFolder(uri) },
                    onDeleteSongs = { songs -> deleteSongsFromDevice(songs) },
                    onInfoMessage = { message -> playerViewModel.showInfoMessage(message) },
                    // Pending item Batch 163: SongRow tidak pernah tahu lagu mana yang sedang
                    // diputar — `uiState.currentSong` sudah lama ada di scope composable ini
                    // (dipakai `onPlayNext`/`onAddToQueue` di atas), cuma belum pernah
                    // diteruskan ke LibraryScreen. `?.id` — null wajar saat belum ada lagu
                    // diputar sama sekali (cold start), LibraryScreen sudah handle null lewat
                    // default parameter yang sama.
                    currentSongId = uiState.currentSong?.id
                )
                }
            }
            composable("settings") {
                val settingsThemeIdentity by playerViewModel.themeIdentity.collectAsStateWithLifecycle()
                val settingsThemeMode by playerViewModel.themeMode.collectAsStateWithLifecycle()
                SettingsScreen(
                    currentThemeIdentity = settingsThemeIdentity,
                    currentThemeMode = settingsThemeMode,
                    onSelectThemeIdentity = { identity -> playerViewModel.setThemeIdentity(identity) },
                    onSelectThemeMode = { mode -> playerViewModel.setThemeMode(mode) },
                    lockEnabled = lockEnabled,
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    onSetPin = { pin -> playerViewModel.setPin(pin) },
                    onDisableLock = { playerViewModel.disableLock() },
                    onToggleBiometric = { enabled -> playerViewModel.setBiometricEnabled(enabled) },
                    shakeToSkipEnabled = shakeToSkipEnabled,
                    onToggleShakeToSkip = { enabled -> playerViewModel.setShakeToSkipEnabled(enabled) },
                    radioAutoContinueEnabled = radioAutoContinueEnabled,
                    onToggleRadioAutoContinue = { enabled -> playerViewModel.setRadioAutoContinueEnabled(enabled) },
                    floatingBubbleEnabled = floatingBubbleEnabled,
                    onToggleFloatingBubble = { enabled -> toggleFloatingBubble(enabled) },
                    silenceSkipEnabled = silenceSkipEnabled,
                    onToggleSilenceSkip = { enabled -> playerViewModel.setSilenceSkipEnabled(enabled) },
                    onInfoMessage = { message -> playerViewModel.showInfoMessage(message) },
                    onOpenStats = { navController.navigate("stats_dashboard") },
                    songs = librarySongs,
                    onDeleteSongs = { songs -> deleteSongsFromDevice(songs) }
                )
            }
            composable(
                route = "stats_dashboard",
                // Batch 331 — override default fade NavHost (Batch 330) khusus rute ini:
                // "stats_dashboard" adalah push hierarkis (drill-down dari Pengaturan), beda
                // sifat dari tab lateral home/library/settings yang cukup crossfade generik.
                // Pola gerak iOS-push: layar ini slide dari kanan + fade saat masuk, slide balik
                // ke kanan + fade saat di-pop (tombol back). Angka tween(300) REUSE persis dari
                // popExitTransition rute "now_playing" di file yang sama (bukan angka baru).
                // HANYA 2 field (bukan 4): per dokumentasi resmi Navigation-Compose,
                // enterTransition/popExitTransition dievaluasi dari destination ini SENDIRI saat
                // dia jadi targetState(forward)/initialState(pop) — tapi exitTransition/
                // popEnterTransition destination ini hanya berlaku kalau dia jadi
                // initialState(forward)/targetState(pop), yang TIDAK PERNAH terjadi untuk rute
                // leaf ini (0 rute lain navigate() forward dari sini, 0 rute pop kembali ke
                // sini — diverifikasi grep app-wide). "settings" (initial saat forward-nav,
                // target saat pop) pakai default NavHost Batch 330 (fadeOut 150 / fadeIn 200)
                // buat sisi dia, tidak perlu override tambahan.
                enterTransition = {
                    // Batch 481 — angka 300 0 diubah (Motion.DURATION_EMPHASIZED, alias
                    // persis), easing diganti Motion.IosEasing (lihat catatan Batch 481 di
                    // NavHost atas untuk rasional lengkap).
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing)
                    ) + fadeIn(tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing)
                    ) + fadeOut(tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing))
                }
            ) {
                val statsSnapshot = remember(librarySongs, statsVersion) {
                    playerViewModel.getListeningStats(librarySongs)
                }
                StatsDashboardScreen(
                    snapshot = statsSnapshot,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "now_playing",
                // Batch 481 — angka 350/200/300 0 diubah (Motion.DURATION_SCREEN/QUICK/
                // EMPHASIZED, alias persis), easing diganti Motion.IosEasing (rasional
                // lengkap di catatan Batch 481, NavHost atas).
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { fullHeight -> fullHeight },
                        animationSpec = tween(Motion.DURATION_SCREEN, easing = Motion.IosEasing)
                    ) + fadeIn(tween(Motion.DURATION_SCREEN, easing = Motion.IosEasing))
                },
                exitTransition = {
                    fadeOut(tween(Motion.DURATION_QUICK, easing = Motion.IosEasing))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { fullHeight -> fullHeight },
                        animationSpec = tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing)
                    ) + fadeOut(tween(Motion.DURATION_EMPHASIZED, easing = Motion.IosEasing))
                }
            ) {
                nowPlayingContent { navController.popBackStack() }
            }
        }
            // Batch 838 — mini player mengambang (tak lagi memakan tinggi bottomBar); disembunyikan di Now Playing / dua panel.
            FloatingMiniPlayer(visible = uiState.currentSong != null && currentRoute != "now_playing" && !showTwoPane) {
                MiniPlayerBar(
                    uiState = uiState,
                    playbackProgress = playerViewModel.playbackProgress,
                    accentColor = accentColor,
                    onPlayPause = { playerViewModel.togglePlayPause() },
                    onExpand = { navController.navigate("now_playing") { launchSingleTop = true } },
                    onDismiss = { playerViewModel.dismissMiniPlayer() }
                )
            }
        } // tutup Box(weight) pembungkus NavHost (Batch 101)

            // Batch 101 — Panel Now Playing persisten sisi kanan, HANYA di lebar Expanded
            // (>=840dp) selama ada lagu aktif & user tidak sedang di route "now_playing"
            // (showTwoPane, dihitung di atas). Garis pemisah 1dp tipis pakai outlineVariant
            // (token M3 khusus utk garis pemisah low-emphasis, bukan warna aksen) supaya
            // terbaca sebagai batas panel, bukan elemen dekoratif baru.
            if (showTwoPane) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Box(modifier = Modifier.width(420.dp).fillMaxHeight()) {
                    nowPlayingContent { }
                }
            }
        } // tutup Row adaptif (Batch 101)
    } // tutup Scaffold
    } // tutup CompositionLocalProvider(LocalHazeState) (Batch 295)
}
