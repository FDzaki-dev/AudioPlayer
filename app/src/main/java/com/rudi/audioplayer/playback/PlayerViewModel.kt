package com.rudi.audioplayer.playback

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.rudi.audioplayer.util.AppLogger
import com.rudi.audioplayer.util.SafeGuard
import com.rudi.audioplayer.data.AudiobookModeStore
import com.rudi.audioplayer.data.Bookmark
import com.rudi.audioplayer.data.BookmarkStore
import com.rudi.audioplayer.data.CrossfadeStore
import com.rudi.audioplayer.data.CustomFolderInfo
import com.rudi.audioplayer.data.CustomFolderScanner
import com.rudi.audioplayer.data.CustomFolderStore
import com.rudi.audioplayer.data.LibraryCacheStore
import com.rudi.audioplayer.data.LibraryFilterStore
import com.rudi.audioplayer.data.FavoritesStore
import com.rudi.audioplayer.data.LyricsStore
import com.rudi.audioplayer.data.MusicRepository
import com.rudi.audioplayer.data.PlaybackStateStore
import com.rudi.audioplayer.data.AppLockStore
import com.rudi.audioplayer.data.HourlyListenStore
import com.rudi.audioplayer.data.ListeningHistoryStore
import com.rudi.audioplayer.data.ListeningStatsEngine
import com.rudi.audioplayer.data.PlayStatsStore
import com.rudi.audioplayer.data.RatingStore
import com.rudi.audioplayer.data.RadioSettingsStore
import com.rudi.audioplayer.data.ShakeSettingsStore
import com.rudi.audioplayer.data.SilenceSkipStore
import com.rudi.audioplayer.data.Playlist
import com.rudi.audioplayer.data.PlaylistStore
import com.rudi.audioplayer.data.SmartPlaylist
import com.rudi.audioplayer.data.SmartPlaylistStore
import com.rudi.audioplayer.data.ThemeStore
import com.rudi.audioplayer.data.VaultStore
import com.rudi.audioplayer.data.VisualizerSettingsStore
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.data.Song
import com.rudi.audioplayer.widget.WidgetUpdater
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class PlaybackUiState(
    val currentSong: Song? = null,
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1f,
    val volume: Float = 1f,
    val queue: List<Song> = emptyList(),
    // Mirrors `queue` 1:1. A slot's id follows its song when the queue is reordered, instead
    // of being tied to position — so the Queue sheet can key list items on something that
    // stays stable across a move, which is what actually lets item-move animate smoothly
    // instead of every row appearing to be swapped out for a new one.
    val queueSlotIds: List<Long> = emptyList()
)

// Batch 353 (Opsi A — fix struktural, lihat PENDING_FixGlobalLagRecomposition.md) —
// position/duration SENGAJA dikeluarkan dari PlaybackUiState di atas. Sebelumnya keduanya
// tick tiap detik LEWAT _uiState yang sama, padahal _uiState itu dikoleksi UTUH di scope atas
// AppNavHost (MainActivity.kt) buat baca field lain (currentSong, isPlaying, dst) — akibatnya
// tiap tick posisi memaksa AppNavHost & seluruh sub-tree Compose di bawahnya recompose, bukan
// cuma bagian yang benar-benar menampilkan posisi. PlaybackProgress ini hidup di StateFlow
// sendiri (`playbackProgress` di bawah) yang HANYA dikoleksi lokal oleh composable kecil yang
// betul-betul butuh (MiniPlayerBar.kt, PlaybackProgressRow & WithLivePlaybackProgress di
// NowPlayingScreen.kt) — bukan lagi di-hoist ke AppNavHost.
data class PlaybackProgress(
    val position: Long = 0L,
    val duration: Long = 0L
)

class PlayerViewModel(private val appContext: Context) : ViewModel() {

    // Batch 618 — jaring pengaman coroutine ViewModel: galat di `launch` dicatat mentah, tak lagi mematikan app.
    // Batch 619 — HARUS properti PERTAMA kelas: Kotlin menjalankan initializer properti & blok `init {}` sesuai urutan
    // teks. Di v618 deklarasi ini ada di baris ~577 padahal `init {}` (baris ~347) sudah memanggil
    // `launch(Dispatchers.IO + safeHandler)` -> `safeHandler` masih null -> NullPointerException saat ViewModel
    // dibuat -> aplikasi mati tiap dibuka (crash 9 Nov 16:46, 1.9.30 build 480). JANGAN dipindah ke bawah `init`.
    private val safeHandler = SafeGuard.handler("PlayerViewModel")

    companion object {
        private const val POSITION_TICK_ACTIVE_MS = 250L // Batch 837: bilah posisi real-time
        private const val SAVE_EVERY_ACTIVE_TICKS = 20 // 20 x 250 ms = simpan state tiap ~5 dtk
        private const val POSITION_TICK_RELAXED_MS = 5000L // Batch 537
        private const val SLEEP_COUNTDOWN_HIDDEN_MS = 30_000L // Batch 668
        // Gap List #8 — batas berapa kali auto-skip boleh mental beruntun dari error ke error
        // sebelum berhenti total, bukan angka sembarang: cukup toleran untuk beberapa file
        // rusak/hilang tersebar di tengah queue (kasus normal), tapi tetap memutus loop kalau
        // sisa queue ternyata bermasalah semua.
        private const val MAX_CONSECUTIVE_PLAYBACK_ERRORS = 5
    }

    private var controller: MediaController? = null
    // Batch 78 — fix: onCleared() called `controller?.release()`, which is a no-op if
    // controllerFuture hasn't resolved yet (controller still null at that point — e.g. the
    // ViewModel is cleared almost immediately after connect(), a fast rotation/nav-away before
    // the Media3 session handshake finishes). Nothing then ever cancels/releases the in-flight
    // future, so its listener stays registered and the async connection to PlaybackService keeps
    // resolving after the ViewModel is already gone — a real (if narrow-window) connection leak.
    // Kept as a field so onCleared() can always reach it, resolved or not.
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var currentQueue: List<Song> = emptyList()
    private var currentQueueSlotIds: List<Long> = emptyList()
    // Batch 613 — AtomicLong (SpotBugs AT_NONATOMIC_64BIT_PRIMITIVE x3): penghitung Long ini dinaikkan dari
    // beberapa fungsi antrean; atomik = tak bisa robek/ganda walau suatu saat dipanggil dari thread lain.
    private val nextQueueSlotId = AtomicLong(0L)
    // Gap List #8 (Playback error recovery) — jaga-jaga terhadap error beruntun (mis. seluruh
    // sisa queue nunjuk file yang sudah dihapus semua): tanpa batas ini, auto-skip di
    // onPlayerError bisa mental dari 1 lagu rusak ke lagu rusak berikutnya tanpa henti (silent
    // infinite loop, tiap iterasi nembak Snackbar error baru). Direset ke 0 begitu playback
    // beneran jalan lagi (onIsPlayingChanged(true)) — bukan cuma pindah track, harus BENAR
    // ISPLAYING true.
    private val consecutiveErrorCount = AtomicInteger(0)

    private fun newSlotIds(count: Int): List<Long> = List(count) { nextQueueSlotId.getAndIncrement() }

    private val favoritesStore = FavoritesStore(appContext)
    private val playbackStateStore = PlaybackStateStore(appContext)
    private val playStatsStore = PlayStatsStore(appContext)
    private val ratingStore = RatingStore(appContext)
    private val appLockStore = AppLockStore(appContext)
    private val vaultStore = VaultStore(appContext)
    private val listeningHistoryStore = ListeningHistoryStore(appContext)
    private val hourlyListenStore = HourlyListenStore(appContext)
    private val shakeSettingsStore = ShakeSettingsStore(appContext)
    private val radioSettingsStore = RadioSettingsStore(appContext)
    private val floatingBubbleStore = com.rudi.audioplayer.data.FloatingBubbleStore(appContext)

    private val _shakeToSkipEnabled = MutableStateFlow(shakeSettingsStore.isEnabled())
    val shakeToSkipEnabled: StateFlow<Boolean> = _shakeToSkipEnabled.asStateFlow()

    fun setShakeToSkipEnabled(enabled: Boolean) {
        shakeSettingsStore.setEnabled(enabled)
        _shakeToSkipEnabled.value = enabled
    }

    // Roadmap #11, Floating Mini Player — nilai ini murni CATATAN preferensi user (dicek lagi
    // via Settings.canDrawOverlays() di MainActivity sebelum benar-benar start/stop service);
    // ViewModel sengaja tidak start/stop Service Android di sini (butuh Context Activity utk
    // permission launcher-nya), murni simpan preferensi seperti store lain di file ini.
    private val _floatingBubbleEnabled = MutableStateFlow(floatingBubbleStore.isEnabled())
    val floatingBubbleEnabled: StateFlow<Boolean> = _floatingBubbleEnabled.asStateFlow()

    fun setFloatingBubbleEnabled(enabled: Boolean) {
        floatingBubbleStore.setEnabled(enabled)
        _floatingBubbleEnabled.value = enabled
    }

    /** Batch 100 — bubble sekarang bisa ditoggle dari LUAR ViewModel ini sama sekali (Quick
     * Settings Tile, lihat BubbleTileService.kt, baca/tulis langsung ke [floatingBubbleStore]
     * tanpa lewat StateFlow di sini). Dipanggil dari MainActivity's resume-effect supaya switch
     * di SettingsScreen tidak nyangkut nunjukin state basi kalau user toggle dari tile lalu
     * balik ke app. */
    fun refreshFloatingBubbleEnabled() {
        _floatingBubbleEnabled.value = floatingBubbleStore.isEnabled()
    }

    // Roadmap #8, Trim Keheningan Otomatis — beda pola dari toggle lain di atas: nilainya
    // TIDAK cukup disimpan ke store doang, harus juga di-relay LIVE ke ExoPlayer di
    // PlaybackService lewat custom SessionCommand (ACTION_SET_SKIP_SILENCE), karena
    // setSkipSilenceEnabled() adalah method ExoPlayer, bukan bagian interface Player umum yang
    // diekspos MediaController — lihat PlaybackService.onCustomCommand().
    private val silenceSkipStore = SilenceSkipStore(appContext)
    private val _silenceSkipEnabled = MutableStateFlow(silenceSkipStore.isEnabled())
    val silenceSkipEnabled: StateFlow<Boolean> = _silenceSkipEnabled.asStateFlow()

    fun setSilenceSkipEnabled(enabled: Boolean) {
        silenceSkipStore.setEnabled(enabled)
        _silenceSkipEnabled.value = enabled
        val args = Bundle().apply { putBoolean(PlaybackService.EXTRA_SKIP_SILENCE_ENABLED, enabled) }
        controller?.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_SKIP_SILENCE, Bundle.EMPTY), args)
        // controller == null (belum sempat konek): tidak fatal — PlaybackService baca nilai
        // yang baru saja disimpan store di atas sendiri saat ExoPlayer-nya pertama kali dibuat
        // (lihat onCreate di PlaybackService.kt), jadi tetap sinkron begitu Service benar-benar
        // start.
    }

    private val _radioAutoContinueEnabled = MutableStateFlow(radioSettingsStore.isEnabled())
    val radioAutoContinueEnabled: StateFlow<Boolean> = _radioAutoContinueEnabled.asStateFlow()

    fun setRadioAutoContinueEnabled(enabled: Boolean) {
        radioSettingsStore.setEnabled(enabled)
        _radioAutoContinueEnabled.value = enabled
    }

    private val _lockEnabled = MutableStateFlow(appLockStore.isLockEnabled())
    val lockEnabled: StateFlow<Boolean> = _lockEnabled.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(appLockStore.isBiometricEnabled())
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    fun setPin(pin: String) {
        appLockStore.setPin(pin)
        _lockEnabled.value = true
    }

    fun disableLock() {
        appLockStore.disableLock()
        _lockEnabled.value = false
        _biometricEnabled.value = false
    }

    fun setBiometricEnabled(enabled: Boolean) {
        appLockStore.setBiometricEnabled(enabled)
        _biometricEnabled.value = enabled
    }

    fun verifyPin(pin: String): AppLockStore.PinResult = appLockStore.verifyPin(pin)

    /** Lets the lock screen restore an in-progress lockout countdown after a process restart. */
    fun currentPinLockout(): Long? = appLockStore.lockedOutUntil()
    private val playlistStore = PlaylistStore(appContext)
    private val lyricsStore = LyricsStore(appContext)
    private val bookmarkStore = BookmarkStore(appContext)
    private val audiobookModeStore = AudiobookModeStore(appContext)
    private val _audiobookModeEnabled = MutableStateFlow(false)
    /** Whether the CURRENT song (whatever's playing/loaded right now) has Roadmap #12 opted in —
     * recomputed on every song transition, not a per-song lookup table exposed to the UI. */
    val audiobookModeEnabled: StateFlow<Boolean> = _audiobookModeEnabled.asStateFlow()
    // Batch 490 — EqualizerController.getInstance() (shared per-process instance, see its own
    // Batch 490 doc) instead of a private `EqualizerController(appContext)`. AudioPlayerApplication
    // now ALSO re-attaches the equalizer this early (fixes EQ resetting to flat when playback
    // resumes headlessly post app-kill), so this ViewModel must share that SAME instance rather
    // than construct a second one, or the platform effect would end up double-applied.
    private val equalizerController = EqualizerController.getInstance(appContext)
    val equalizerState: StateFlow<EqualizerUiState> = equalizerController.state

    // --- Visualizer Audio (Roadmap #9, Batch 92) ---
    private val visualizerSettingsStore = VisualizerSettingsStore(appContext)
    private val audioVisualizerController = AudioVisualizerController()
    val visualizerBars: StateFlow<FloatArray> = audioVisualizerController.bars
    val visualizerSupported: StateFlow<Boolean> = audioVisualizerController.supported

    private val _visualizerEnabled = MutableStateFlow(visualizerSettingsStore.isEnabled())
    val visualizerEnabled: StateFlow<Boolean> = _visualizerEnabled.asStateFlow()

    private val crossfadeStore = CrossfadeStore(appContext)
    private val customFolderStore = CustomFolderStore(appContext)
    private val themeStore = ThemeStore(appContext)
    // Batch 61 — dulu 1 StateFlow<AppTheme> gabungan; sekarang 2 StateFlow independen supaya
    // identitas tema & mode terang/gelap bisa diubah terpisah dari mana pun (SettingsScreen).
    private val _themeIdentity = MutableStateFlow(themeStore.getIdentity())
    val themeIdentity: StateFlow<ThemeIdentity> = _themeIdentity.asStateFlow()
    private val _themeMode = MutableStateFlow(themeStore.getMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()
    private val customFolderScanner = CustomFolderScanner(appContext)

    // Batch 386 (cold-start optimization, lanjutan Batch 385) — dulu diinisialisasi
    // `MutableStateFlow(loadCustomFolderInfos())` di sini. `loadCustomFolderInfos()` bukan
    // pembacaan SharedPreferences murah: tiap folder custom yang tersimpan memanggil
    // `DocumentFile.fromTreeUri(...).name` (round-trip Binder ke proses DocumentsProvider) DAN
    // `contentResolver.persistedUriPermissions` (query list izin lewat IPC) — keduanya nyata,
    // bukan sekadar map lookup, dan berjalan di main thread karena ini property initializer
    // (dieksekusi saat `PlayerViewModel` dibuat, sinkron, sebelum `MainActivity.onCreate()`
    // sempat memanggil `setContent {}`).
    //
    // Root cause: nilai hasil panggilan ini di constructor TIDAK PERNAH benar-benar terlihat.
    // `connect()` (dipanggil MainActivity SEGERA setelah delegate `by viewModels` selesai
    // membuat ViewModel ini, baris yang sama sebelum `setContent {}`) selalu memanggil
    // `ensureLibraryLoaded()` -> `refreshLibrary()` pada cold start (`libraryLoadedOnce` masih
    // false), dan `refreshLibrary()` sendiri langsung memanggil ulang
    // `_customFolders.value = loadCustomFolderInfos()` (lihat di bawah) SEBELUM baris itu
    // menyentuh `withContext(Dispatchers.IO)` — yaitu masih di stack sinkron yang sama
    // (`viewModelScope` pakai `Dispatchers.Main.immediate`), sebelum composable mana pun sempat
    // collect `customFolders` (belum ada composition sama sekali, `setContent {}` belum
    // dipanggil). Praktiknya: constructor menghitung nilai ini, lalu SEKETIKA dibuang & dihitung
    // ulang dari nol dengan input yang sama persis — kerja Binder/IPC dobel per folder custom,
    // 100% percuma, di jalur paling panas cold-start.
    //
    // Fix: default `emptyList()` di sini (sama pola dengan `_librarySongs`/`_libraryLoading` —
    // mulai kosong, diisi `refreshLibrary()`). Nilai akhir yang benar-benar diamati composable
    // mana pun tetap identik: satu-satunya assignment yang bisa mereka lihat tetap baris
    // `refreshLibrary()` di bawah, TIDAK diubah batch ini. Zero behavior change untuk semua
    // user; user TANPA folder custom (`getFolderUris()` kosong) sudah 0 biaya dari awal (map
    // atas list kosong) — win batch ini murni utk user yang punya >=1 folder custom aktif.
    private val _customFolders = MutableStateFlow(emptyList<CustomFolderInfo>())
    val customFolders: StateFlow<List<CustomFolderInfo>> = _customFolders.asStateFlow()
    private var userTargetVolume = 1f
    private val positionTick = AtomicInteger(0)
    // Batch 537 (baterai) — kadensi loop posisi ADAPTIF. `uiVisible` default true = perilaku lama
    // persis bila hook ON_START/ON_STOP (MainActivity) tak pernah dipanggil. `positionWake`
    // (CONFLATED) membangunkan loop seketika saat play/pause/seek/ganti lagu/UI tampil lagi, jadi
    // tick lambat (5 dtk) tak pernah terlihat sebagai progress bar beku.
    @Volatile private var uiVisible = true
    private val positionWake = Channel<Unit>(Channel.CONFLATED)
    private val sleepCountdownWake = Channel<Unit>(Channel.CONFLATED) // Batch 668 — bangunkan hitung mundur timer tidur

    // Batch 597 — definisi "putaran" = waktu dengar nyata >= min(30 dtk, setengah durasi) (lihat
    // `PlayCountTracker`); dulu dihitung di tiap pergantian lagu (skip 2 dtk = 1 putaran penuh).
    private val playCountTracker = PlayCountTracker()
    private val playCountWake = Channel<Unit>(Channel.CONFLATED)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    // Batch 353 (Opsi A) — lihat komentar di deklarasi data class PlaybackProgress di atas.
    private val _playbackProgress = MutableStateFlow(PlaybackProgress())
    val playbackProgress: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()

    private val _statsVersion = MutableStateFlow(0)
    val statsVersion: StateFlow<Int> = _statsVersion.asStateFlow()

    private val _crossfadeEnabled = MutableStateFlow(crossfadeStore.isEnabled())
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private val _playlists = MutableStateFlow(playlistStore.getPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val smartPlaylistStore = SmartPlaylistStore(appContext)
    private val _smartPlaylists = MutableStateFlow(smartPlaylistStore.getSmartPlaylists())
    val smartPlaylists: StateFlow<List<SmartPlaylist>> = _smartPlaylists.asStateFlow()

    private val _favoriteIds = MutableStateFlow(loadFavoriteIds())
    val favoriteIds: StateFlow<ImmutableSet<Long>> = _favoriteIds.asStateFlow()

    // Batch 795 — tombol Like di notifikasi/Dynamic Bar menulis FavoritesStore lewat PlaybackService (proses yang sama);
    // pendengar ini menyegarkan `favoriteIds` agar tab Favorit/ikon hati ikut berubah. Properti = referensi kuat (SharedPreferences
    // memegang pendengar secara lemah); dilepas di onCleared().
    private val favoritesChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _favoriteIds.value = loadFavoriteIds()
    }

    private val _sleepTimerRemaining = MutableStateFlow<Long?>(null)
    val sleepTimerRemaining: StateFlow<Long?> = _sleepTimerRemaining.asStateFlow()
    private var sleepTimerJob: Job? = null
    private val sleepTimerStore = com.rudi.audioplayer.data.SleepTimerStore(appContext)

    init {
        favoritesStore.registerOnChange(favoritesChangeListener)
        startPlayCountWatcher()
        // Gap List #7 (Batch 109) — restore TAMPILAN countdown setelah ViewModel dibuat ulang
        // (mis. proses sempat mati, user buka app lagi selagi Service masih menghitung mundur
        // di background). Eksekusi nyata (pause tepat waktu) tidak bergantung pada blok ini
        // sama sekali — itu urusan `PlaybackService.resumeSleepTimerFromStore()`, sudah jalan
        // sendiri begitu Service dibuat, terlepas dari ViewModel ini pernah query store atau
        // tidak. Blok ini murni supaya UI tidak "lupa" ada timer aktif kalau layar dibuka ulang.
        val endAt = sleepTimerStore.getEndAt()
        if (endAt != null && endAt > System.currentTimeMillis()) {
            _sleepTimerRemaining.value = endAt - System.currentTimeMillis()
            startSleepTimerCountdown(endAt)
        }

        // Batch 314 — EqualizerController already persists bands/preset/enabled to
        // SharedPreferences and re-applies them in attach(), but attach() itself was only ever
        // called from ensureEqualizerAttached() (wired to MainActivity's onOpenEqualizer) — i.e.
        // only when the user manually opened the Equalizer sheet. Any NEW audio session that
        // started first — cold app start, Service restart, ExoPlayer recreating its AudioTrack
        // mid-playback — left the saved settings sitting in prefs without ever touching the real
        // android.media.audiofx.Equalizer, so playback stayed flat until the sheet was reopened.
        // ensureEqualizerAttached()'s own doc-comment already says the equalizer "must keep
        // affecting real audio in the background regardless of whether its sheet is open" — the
        // wiring just never matched that intent. Fix: hook PlaybackAudioSession (see its Batch 314
        // doc-comment) so every future session ID re-attaches automatically, plus attach once now
        // in case a session already exists (e.g. Service kept playing in the background while this
        // ViewModel was recreated).
        // Batch 598 — FIX kebocoran memori: lambda lama `{ id -> equalizerController.attach(id) }` membaca
        // FIELD ViewModel, jadi menangkap `this` (seluruh PlayerViewModel: daftar library, MediaController,
        // StateFlow) lalu disimpan di `PlaybackAudioSession` (object = referensi statis seumur proses).
        // `onCleared()` tak pernah mengosongkannya, sedangkan PlaybackService sengaja tetap hidup setelah
        // Activity ditutup -> ViewModel yang sudah dibuang tetap tertahan di heap (tekanan GC = lag).
        // Kini lambda hanya menangkap singleton per-proses (lokal `sharedEqualizer`), bukan ViewModel;
        // perilaku re-attach identik karena `equalizerController` memang `getInstance()` yang sama.
        val sharedEqualizer = equalizerController
        PlaybackAudioSession.onSessionIdChanged = { id -> sharedEqualizer.attach(id) }
        if (PlaybackAudioSession.sessionId != 0) {
            equalizerController.attach(PlaybackAudioSession.sessionId)
        }
    }


    // A-B Repeat (Roadmap #4, Batch 91) — points live here rather than in PlaybackUiState
    // because they're checked every tick in startPositionLoop() (1000ms since Batch 352,
    // was 500ms) and don't need to trigger a full uiState recomposition on their own; the
    // sheet observes them directly. Batch 352 note: loop-back overshoot past point B can now
    // be up to ~1s (was ~0.5s) — accepted trade-off of the mitigation, see PENDING_FixGlobalLagRecomposition.md.
    private val _abRepeatPointA = MutableStateFlow<Long?>(null)
    val abRepeatPointA: StateFlow<Long?> = _abRepeatPointA.asStateFlow()
    private val _abRepeatPointB = MutableStateFlow<Long?>(null)
    val abRepeatPointB: StateFlow<Long?> = _abRepeatPointB.asStateFlow()

    private val _accentColor = MutableStateFlow<Color?>(null)
    val accentColor: StateFlow<Color?> = _accentColor.asStateFlow()
    private var accentColorJob: Job? = null

    private val _currentRating = MutableStateFlow(0)
    val currentRating: StateFlow<Int> = _currentRating.asStateFlow()

    fun setCurrentSongRating(stars: Int) {
        val songId = _uiState.value.currentSong?.id ?: return
        ratingStore.setRating(songId, stars)
        _currentRating.value = ratingStore.getRating(songId)
    }

    // A small, one-shot delight when a real listening milestone is crossed — never a nag to
    // open the app more, just an occasional "nice, look how much you've listened" moment that
    // only ever fires as a side effect of listening the user was already doing.
    private val _celebrationMessage = MutableStateFlow<String?>(null)
    val celebrationMessage: StateFlow<String?> = _celebrationMessage.asStateFlow()

    fun consumeCelebrationMessage() {
        _celebrationMessage.value = null
    }

    // Same one-shot pattern as celebrationMessage, so a playback failure (deleted/corrupt
    // file, unreadable SAF folder, etc.) surfaces as a Snackbar instead of the player just
    // going silent with no explanation.
    private val _playbackErrorMessage = MutableStateFlow<String?>(null)
    val playbackErrorMessage: StateFlow<String?> = _playbackErrorMessage.asStateFlow()

    fun consumePlaybackErrorMessage() {
        _playbackErrorMessage.value = null
    }

    // Same one-shot pattern again, tapi untuk kegagalan aksi di luar playback (mis. gagal
    // menambahkan folder tambahan) — dipisah dari playbackErrorMessage supaya namanya tetap
    // jujur soal konteksnya, bukan dipakai ulang untuk hal yang tidak berhubungan.
    private val _actionErrorMessage = MutableStateFlow<String?>(null)
    val actionErrorMessage: StateFlow<String?> = _actionErrorMessage.asStateFlow()

    fun consumeActionErrorMessage() {
        _actionErrorMessage.value = null
    }

    // Same one-shot pattern again, untuk konfirmasi ringan non-error dan non-undoable
    // (mis. "disalin ke papan klip", "ditambahkan ke antrean") — sebelumnya beberapa layar
    // pakai Toast mentah untuk ini, yang mengabaikan tema gelap/terang app dan posisinya beda
    // dari SnackbarHost yang sudah ada. Disatukan lewat kanal ini supaya semua konfirmasi
    // ringan tampil konsisten.
    private val _infoMessage = MutableStateFlow<String?>(null)
    val infoMessage: StateFlow<String?> = _infoMessage.asStateFlow()

    fun showInfoMessage(message: String) {
        _infoMessage.value = message
    }

    fun consumeInfoMessage() {
        _infoMessage.value = null
    }

    // --- Gap List "Wajib" #1 — Tag/Metadata Editor ---
    private val tagEditor by lazy { com.rudi.audioplayer.data.TagEditor(appContext) }

    // Android 11+ butuh persetujuan lewat dialog sistem sebelum menulis tag ke file yang app
    // ini tidak "miliki" (MediaStore.createWriteRequest) — MainActivity observe StateFlow ini,
    // launch dialognya, lalu panggil balik onTagWriteConsentResult(). Song/tags yang tertunda
    // disimpan di sini (bukan dikirim lewat Intent) supaya tidak perlu di-serialize.
    private val _pendingTagWriteConsent = MutableStateFlow<android.content.IntentSender?>(null)
    val pendingTagWriteConsent: StateFlow<android.content.IntentSender?> = _pendingTagWriteConsent.asStateFlow()
    private var pendingTagWriteSong: Song? = null
    private var pendingTagWriteTags: com.rudi.audioplayer.data.Id3TagWriter.EditableTags? = null

    fun requestSaveTags(song: Song, tags: com.rudi.audioplayer.data.Id3TagWriter.EditableTags) {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            when (val result = tagEditor.writeTags(song, tags)) {
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.Success -> {
                    showInfoMessage("Metadata disimpan")
                    refreshLibrary()
                }
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.NeedsConsent -> {
                    pendingTagWriteSong = song
                    pendingTagWriteTags = tags
                    _pendingTagWriteConsent.value = result.intentSender
                }
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.Unsupported ->
                    _actionErrorMessage.value = result.reason
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.Failure ->
                    _actionErrorMessage.value = "Gagal menyimpan metadata: ${result.reason}"
            }
        }
    }

    /** Dipanggil MainActivity setelah dialog izin tulis (dari [pendingTagWriteConsent]) selesai. */
    fun onTagWriteConsentResult(granted: Boolean) {
        _pendingTagWriteConsent.value = null
        val song = pendingTagWriteSong
        val tags = pendingTagWriteTags
        pendingTagWriteSong = null
        pendingTagWriteTags = null
        if (!granted) {
            _actionErrorMessage.value = "Izin ditolak — metadata tidak disimpan."
            return
        }
        if (song == null || tags == null) return
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            when (val result = tagEditor.writeTagsWithConsent(song, tags)) {
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.Success -> {
                    showInfoMessage("Metadata disimpan")
                    refreshLibrary()
                }
                is com.rudi.audioplayer.data.TagEditor.TagWriteResult.Failure ->
                    _actionErrorMessage.value = "Gagal menyimpan metadata: ${result.reason}"
                else -> {}
            }
        }
    }

    // --- Roadmap #5 — Ringtone Cutter ---
    private val ringtoneEncoder by lazy { com.rudi.audioplayer.data.RingtoneEncoder(appContext) }

    /** Fire-and-forget, sama pola [requestSaveTags]: hasil muncul lewat [infoMessage]/
     *  [actionErrorMessage], bukan callback result langsung. Selalu bikin file BARU (tidak
     *  pernah menulis balik ke [song]) jadi tidak butuh alur consent apa pun, beda dari
     *  [requestSaveTags]. */
    fun requestCutRingtone(
        song: Song,
        range: com.rudi.audioplayer.data.RingtoneCutter.TrimRange,
        destination: com.rudi.audioplayer.data.RingtoneEncoder.Destination,
        label: String
    ) {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            when (val result = ringtoneEncoder.cut(song, range, destination, label)) {
                is com.rudi.audioplayer.data.RingtoneEncoder.CutResult.Success ->
                    showInfoMessage("Tersimpan sebagai ${result.destination.label}: ${result.displayName}")
                is com.rudi.audioplayer.data.RingtoneEncoder.CutResult.Unsupported ->
                    _actionErrorMessage.value = result.reason
                is com.rudi.audioplayer.data.RingtoneEncoder.CutResult.Failure ->
                    _actionErrorMessage.value = "Gagal memotong: ${result.reason}"
            }
        }
    }

    /** Carries both the Snackbar message and the exact action that reverses it — the Snackbar
     * itself doesn't need to know *what* was removed, only how to undo it. */
    data class UndoableAction(val message: String, val undo: () -> Unit)

    private val _undoableAction = MutableStateFlow<UndoableAction?>(null)
    val undoableAction: StateFlow<UndoableAction?> = _undoableAction.asStateFlow()

    fun consumeUndoableAction() {
        _undoableAction.value = null
    }

    private val _librarySongs = MutableStateFlow<List<Song>>(emptyList())
    val librarySongs: StateFlow<List<Song>> = _librarySongs.asStateFlow()

    private val _libraryLoading = MutableStateFlow(true)
    val libraryLoading: StateFlow<Boolean> = _libraryLoading.asStateFlow()

    // Batch 613 — SpotBugs AT_STALE_THREAD_WRITE/AT_NONATOMIC: flag ditulis dari coroutine dan fungsi biasa ->
    // @Volatile; penghitung generasi = AtomicLong (increment atomik, perbandingan `generation == ...get()`).
    @Volatile private var libraryLoadedOnce = false
    private var libraryRefreshJob: Job? = null
    private val libraryRefreshGeneration = AtomicLong(0L)
    private val musicRepository = MusicRepository(appContext)
    // Batch 488 — lihat KDoc `LibraryCacheStore` & `ensureLibraryLoaded()`/`refreshLibrary()`
    // di bawah untuk root cause + rasional penuh ("app reload setiap dibuka lagi pasca kill").
    private val libraryCacheStore = LibraryCacheStore(appContext)

    // Batch 476 — beda dari `libraryLoadedOnce` di atas (itu diset TRUE sinkron begitu sebuah
    // scan DIMULAI, bukan selesai — sinyal "jangan scan dobel", bukan "data sudah ada"). Flag
    // ini murni penanda "_librarySongs sudah pernah diisi hasil scan asli minimal 1x", satu-
    // satunya prasyarat data yang valid untuk `maybeSyncMiniPlayerOnColdStart()` memetakan
    // mediaId → Song. `coldStartSyncDone` mengunci fungsi itu supaya jalan PERSIS 1x per proses
    // (refresh library berikutnya dari ContentObserver tidak mengulang sync ini).
    @Volatile private var librarySnapshotLoadedOnce = false
    @Volatile private var coldStartSyncDone = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            SafeGuard.guard("PlayerViewModel", "listener.onIsPlayingChanged") {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
                // Batch 597 — waktu dengar nyata: hanya jam dinding saat memutar. Bila belum ada sesi (mis. lagu
                // yang dilanjutkan setelah app dibuka ulang, tanpa pergantian lagu), mulai sesi dari lagu aktif.
                playCountTracker.setPlaying(isPlaying, SystemClock.elapsedRealtime())
                if (isPlaying && !playCountTracker.hasItem()) {
                    _uiState.value.currentSong?.let {
                        playCountTracker.startItem(it.id, it.duration, SystemClock.elapsedRealtime(), true)
                    }
                }
                playCountWake.trySend(Unit)
                if (!isPlaying) persistPlaybackState()
                positionWake.trySend(Unit) // Batch 537: loop posisi cek ulang kadensi + publish segera
                // Gap List #8 — sinyal paling jujur bahwa playback beneran pulih (bukan cuma
                // pindah index): reset counter error beruntun di sini, bukan di
                // onMediaItemTransition (yang juga terpanggil untuk track yang UJUNG-UJUNGNYA error
                // lagi sebelum sempat isPlaying=true).
                if (isPlaying) consecutiveErrorCount.set(0)
            }
        }

        // Batch 537 (baterai) — seek/skip saat JEDA tak lagi menunggu tick: loop dibangunkan.
        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            SafeGuard.guard("PlayerViewModel", "listener.onPositionDiscontinuity") {
                positionWake.trySend(Unit)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            SafeGuard.guard("PlayerViewModel", "listener.onMediaItemTransition") {
                positionWake.trySend(Unit) // Batch 537
                val index = controller?.currentMediaItemIndex ?: 0
                val song = currentQueue.getOrNull(index)
                _uiState.value = _uiState.value.copy(
                    currentSong = song,
                    currentIndex = index
                )
                // Batch 353 (Opsi A) — duration pindah rumah ke _playbackProgress. Diupdate
                // langsung di sini (bukan nunggu tick berikutnya) persis alasan sebelumnya: biar
                // durasi lagu baru tidak sempat kebaca durasi lagu lama sebelum tick pertama jalan.
                _playbackProgress.value = _playbackProgress.value.copy(
                    duration = controller?.duration?.coerceAtLeast(0) ?: 0L
                )
                // Batch 597 — TIDAK lagi langsung `recordPlay` di sini: sesi baru dimulai, dihitung nanti oleh
                // `startPlayCountWatcher()` bila waktu dengar nyata mencapai ambang.
                if (song != null) {
                    playCountTracker.startItem(
                        song.id,
                        song.duration,
                        SystemClock.elapsedRealtime(),
                        controller?.isPlaying == true
                    )
                } else {
                    playCountTracker.clearItem()
                }
                playCountWake.trySend(Unit)
                updateAccentColor(song)
                _currentRating.value = song?.let { ratingStore.getRating(it.id) } ?: 0
                persistPlaybackState()

                // Roadmap #12 (Mode Audiobook/Podcast, Batch 93) — resume THIS song's own remembered
                // speed + position, independent of whatever speed the previous track left behind
                // (that "carries over to every song" behavior is exactly what the roadmap flags as
                // the thing this feature replaces, per-song, for opted-in files). Skipped on
                // MEDIA_ITEM_TRANSITION_REASON_REPEAT (REPEAT_MODE_ONE looping the same item) — re-
                // seeking to a stale saved position on every loop would fight repeat-one's own
                // restart-from-zero behavior instead of just looping cleanly.
                val audiobookState = song?.let { audiobookModeStore.get(it.id) }
                _audiobookModeEnabled.value = audiobookState?.enabled == true
                if (audiobookState?.enabled == true && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    controller?.setPlaybackSpeed(audiobookState.speed)
                    if (audiobookState.lastPositionMs > 0) controller?.seekTo(audiobookState.lastPositionMs)
                }

                // Batch 102 — dulu di sini ada startFadeIn() (fade volume single-player). True
                // crossfade sekarang seluruhnya dikelola CrossfadeEngine di PlaybackService (dua
                // ExoPlayer overlap sungguhan) — ViewModel ini cuma pegang MediaController, tidak
                // punya akses ke ExoPlayer mentah, jadi tidak ada lagi kerja fade di sisi sini sama
                // sekali. Lihat CrossfadeEngine.kt.

                // A-B Repeat is scoped to one song, never carried to the next — a stale point B
                // from the previous track would either never trigger (positions rarely line up) or
                // worse, silently clip the start of a new song if it happened to be short enough.
                _abRepeatPointA.value = null
                _abRepeatPointB.value = null
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            SafeGuard.guard("PlayerViewModel", "listener.onShuffleModeEnabledChanged") {
                _uiState.value = _uiState.value.copy(shuffleEnabled = shuffleModeEnabled)
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            SafeGuard.guard("PlayerViewModel", "listener.onRepeatModeChanged") {
                _uiState.value = _uiState.value.copy(repeatMode = repeatMode)
            }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            SafeGuard.guard("PlayerViewModel", "listener.onPlaybackParametersChanged") {
                _uiState.value = _uiState.value.copy(playbackSpeed = playbackParameters.speed)
            }
        }

        override fun onVolumeChanged(volume: Float) {
            SafeGuard.guard("PlayerViewModel", "listener.onVolumeChanged") {
                _uiState.value = _uiState.value.copy(volume = volume)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            SafeGuard.guard("PlayerViewModel", "listener.onPlaybackStateChanged") {
                if (playbackState == Player.STATE_ENDED) {
                    continuePlaybackIfQueueEnded()
                }
            }
        }

        // Without this, a deleted/moved/corrupt file just silently stops the player with
        // nothing shown to the user. Logs locally (never transmitted) and tries to keep
        // the music going by skipping to the next queued track when one exists.
        override fun onPlayerError(error: PlaybackException) {
            SafeGuard.guard("PlayerViewModel", "listener.onPlayerError") {
                val index = controller?.currentMediaItemIndex ?: -1
                val song = currentQueue.getOrNull(index)
                val label = song?.let { "${it.title} — ${it.artist}" } ?: "Lagu ini"
                // Gap List #8 — bedakan alasan gagal (file hilang/izin ditolak/format tidak
                // didukung/rusak/lainnya) alih-alih 1 pesan generik untuk semua kasus; reason
                // pendek ini juga yang disimpan ke AppLogger untuk diagnostics, bukan cuma stack
                // trace mentah.
                val reason = describePlaybackErrorReason(error)
                AppLogger.e("PlayerViewModel", "Playback error pada index=$index ($label) — $reason", error)

                val errorStreak = consecutiveErrorCount.incrementAndGet()
                val c = controller
                if (errorStreak >= MAX_CONSECUTIVE_PLAYBACK_ERRORS) {
                    // Skip otomatis TIDAK lagi aman diteruskan — kemungkinan besar sisa queue
                    // bermasalah semua (mis. folder sumbernya baru dicabut/dihapus total). Hentikan
                    // di sini alih-alih terus mental dari 1 track rusak ke track rusak berikutnya
                    // tanpa henti; user dapat 1 pesan jelas, bukan Snackbar error beruntun.
                    c?.pause()
                    _playbackErrorMessage.value =
                        "Beberapa lagu berturut-turut gagal diputar ($reason). Playback dihentikan — " +
                            "periksa apakah file/folder musik kamu masih ada."
                    consecutiveErrorCount.set(0)
                    return
                }

                _playbackErrorMessage.value = "$label tidak bisa diputar ($reason)."
                if (c != null && c.hasNextMediaItem()) {
                    c.seekToNextMediaItem()
                    // Batch 717 — pasca-galat pemain IDLE; seek + play saja tidak keluar dari IDLE (tanpa suara). prepare() wajib
                    // (no-op bila pemain sudah tidak IDLE).
                    c.prepare()
                    c.play()
                }
            }
        }
    }

    private fun describePlaybackErrorReason(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
            "file tidak ditemukan, mungkin sudah dihapus atau dipindah"
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
            "izin akses file ditolak"
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
            "file rusak/format tidak valid"
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
            "format/codec tidak didukung perangkat ini"
        else -> "kesalahan pemutaran tidak diketahui"
    }

    /** Batch 743 — pustaka tanpa lagu tersembunyi + Vault (rantai saring yang sama dengan HomeScreen/LibraryScreen). */
    private fun visibleLibrary(): List<Song> =
        vaultStore.apply(LibraryFilterStore(appContext).apply(_librarySongs.value))

    /**
     * When the queue plays through to the end with repeat off, keep the music going with
     * more songs from the library instead of falling silent — the "radio continues" feel
     * of Spotify/YouTube Music, built from purely local data (no streaming catalog needed).
     */
    private fun continuePlaybackIfQueueEnded() {
        if (!_radioAutoContinueEnabled.value) return
        val c = controller ?: return
        if (c.repeatMode != Player.REPEAT_MODE_OFF) return
        // Batch 743 — sama seperti Beranda/Library: lagu yang disembunyikan (LibraryFilterStore) dan lagu Vault TIDAK
        // boleh ikut terputar otomatis; `_librarySongs` adalah hasil pindai mentah (belum disaring).
        val library = visibleLibrary()
        if (library.isEmpty()) return

        val queuedIds = currentQueue.map { it.id }.toSet()
        val candidates = library.filter { it.id !in queuedIds }
        val pool = if (candidates.isEmpty()) library else candidates
        val toAdd = pool.shuffled().take(20)
        if (toAdd.isEmpty()) return

        // Batch 411 (bugfix laporan user — "shuffle cuma repeat lagu terakhir pas antrean
        // habis"). Root cause: `seekToNextMediaItem()` lama bergantung `hasNextMediaItem()`/
        // `getNextMediaItemIndex()` MediaController, yang dibaca dari timeline HASIL MASKING
        // lokal sisi controller (media3 1.3.1, lihat CrossfadeEngine.kt § kenapa project ini
        // terkunci versi itu) — masking timeline+shuffle-order abis `addMediaItems()` yang
        // dipanggil SAMA PERSIS di baris di atas belum tentu langsung tercermin sinkron di
        // titik ini (round-trip session masih di-flight). Efek nyata: `hasNextMediaItem()`
        // sempat masih baca state LAMA (sebelum 20 lagu baru ditambah) → false →
        // seekToNextMediaItem() jadi no-op → c.play() dipanggil selagi player masih
        // STATE_ENDED di lagu TERAKHIR → ExoPlayer restart lagu itu dari posisi 0 (perilaku
        // baku play() saat STATE_ENDED) — persis gejala shuffle "repeat lagu terakhir".
        // Fix: JANGAN andalkan hasNextMediaItem()/shuffle-order controller di titik ini sama
        // sekali — index lagu baru sudah pasti diketahui (append ke akhir timeline = posisi
        // `insertIndex`, dibaca SEBELUM addMediaItems dipanggil), dan urutan acaknya sendiri
        // sudah dibikin lewat `.shuffled()` di atas (pola sama dgn shuffleAll()) — jadi
        // seekTo(index) langsung ke situ, tidak perlu nunggu/percaya ExoPlayer hitung ulang
        // next/shuffle order controller-side.
        val insertIndex = c.mediaItemCount
        c.addMediaItems(toAdd.map { mediaItemFor(it) })
        currentQueue = currentQueue + toAdd
        currentQueueSlotIds = currentQueueSlotIds + newSlotIds(toAdd.size)
        _uiState.value = _uiState.value.copy(queue = currentQueue, queueSlotIds = currentQueueSlotIds)
        c.seekTo(insertIndex, 0L)
        c.play()
    }

    fun connect() {
        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            controller = future.get()
            controller?.addListener(playerListener)
            // Batch 615 — ViewModel kini yang mencatat putaran (service diam; lihat PlayCountOwner).
            PlayCountOwner.viewModelListening = true
            restoreSavedSpeed()
            startPositionLoop()
            // Batch 476 — dipanggil di SINI JUGA (bukan cuma di refreshLibrary()): kedua titik
            // sama-sama no-op aman lewat guard di dalam fungsi kalau prasyarat lain (library
            // snapshot) belum siap — menutup race urutan connect() vs scan library, mana pun
            // yang selesai lebih dulu.
            maybeSyncMiniPlayerOnColdStart()
        }, Executor { it.run() }) // same-thread executor — Guava's directExecutor() had no special behavior beyond this
        ensureLibraryLoaded()
        registerLibraryContentObserver()
    }

    /** Batch 317 (laporan user) — Kecepatan Putar sebelumnya cuma hidup di ExoPlayer in-memory,
     * hilang tiap proses di-kill karena tidak pernah ditulis/dibaca dari [PlaybackStateStore].
     * Dipulihkan di sini (controller-connect), BUKAN di [resumeFromSaved], supaya berlaku ke
     * lagu APA PUN yang diputar duluan — bukan cuma saat user melanjutkan queue lama. Mode
     * Audiobook per-lagu (jika opt-in) tetap menang lewat override-nya sendiri di
     * `onMediaItemTransition` begitu lagu itu mulai diputar. `load()` balik null kalau belum
     * pernah ada queue tersimpan sama sekali (install baru) — default 1.0x sudah benar, no-op. */
    private fun restoreSavedSpeed() {
        val savedSpeed = playbackStateStore.load()?.speed ?: return
        controller?.setPlaybackSpeed(savedSpeed)
    }

    private var libraryContentObserver: ContentObserver? = null
    private var libraryAutoRefreshJob: Job? = null

    /**
     * Watches MediaStore so a file added/removed by another app (a file manager, a sync tool)
     * while this app is already open in the foreground shows up without the user having to
     * background-and-resume or hit "Pindai Ulang" manually. MediaStore can fire a burst of
     * change notifications for one bulk operation, so each one just restarts a short debounce
     * instead of triggering a rescan per notification.
     */
    private fun registerLibraryContentObserver() {
        if (libraryContentObserver != null) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                libraryAutoRefreshJob?.cancel()
                libraryAutoRefreshJob = viewModelScope.launch(safeHandler) {
                    delay(1500)
                    // Batch 516 [laporan user v515: gesture pilih-lagu "gak ikut jari" + "muncul effect
                    // Shimmer"] — refresh OTOMATIS ini dulu selalu `refreshLibrary()` non-silent, jadi tiap
                    // perubahan MediaStore audio (yang tidak dipicu user) menyalakan `_libraryLoading` dan
                    // `LibraryScreen` mengganti SELURUH daftar lagu dgn ShimmerList — daftar yang sedang
                    // disentuh/di-sweep hilang dari composition dan gesture-nya putus. Persis alasan Batch 488
                    // membuat parameter `silent` utk revalidasi background; jalur ini luput. Kalau list SUDAH
                    // berisi -> silent (data lama tetap tampil, diganti diam-diam saat scan selesai); kalau
                    // masih kosong -> perilaku lama (shimmer sah, belum ada yang bisa ditampilkan).
                    refreshLibrary(silent = _librarySongs.value.isNotEmpty())
                }
            }
        }
        runCatching {
            appContext.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
        }.onFailure { AppLogger.e("PlayerViewModel", "Gagal mendaftarkan pengamat library", it) }
        libraryContentObserver = observer
    }

    /** Scans MediaStore once and caches the result so Home/Library/Playlist don't each scan
     *  independently.
     *
     *  Batch 488 [laporan urgent user: "app tidak load berulang kali setiap dibuka kembali
     *  pasca app di kill!!"] — root cause CONFIRMED via pembacaan kode (bukan tebakan):
     *  `libraryLoadedOnce` di bawah murni in-memory `var`, jadi SETIAP proses baru (app-kill
     *  lalu dibuka lagi) selalu `false` di sini lagi → full scan MediaStore+SAF dipicu ulang
     *  dari nol, `_libraryLoading=true` (shimmer skeleton, `HomeScreen`/`LibraryScreen`)
     *  menutupi list SETIAP app dibuka lagi walau library 0 berubah sejak sesi lalu — sudah
     *  didokumentasikan sendiri Batch 386/436 sbg "jalur paling panas cold-start"; Batch 436
     *  waktu itu menyimpulkan ini "expected behavior" & TIDAK di-fix. Batch ini merevisi
     *  kesimpulan itu.
     *
     *  Fix: `LibraryCacheStore` (file baru, lihat KDoc kelasnya) memuat snapshot hasil scan
     *  TERAKHIR dari disk duluan — kalau ada & tidak kosong, `_librarySongs`/`_libraryLoading`
     *  diisi LANGSUNG dari situ (list asli tampil seketika, 0 shimmer), lalu
     *  `refreshLibrary(silent = true)` TETAP jalan seperti biasa di background (menangkap lagu
     *  baru/dihapus sejak sesi lalu) TANPA memicu shimmer lagi (lihat parameter `silent` &
     *  KDoc `refreshLibrary()` di bawah). Kalau cache tidak ada/korup/kosong (mis. install
     *  baru) — turun apa adanya ke `refreshLibrary()` (silent=false, default lama): shimmer
     *  tetap tampil PERSIS seperti sebelum batch ini, 0 regresi ke satu-satunya kondisi lama
     *  yang masih berlaku sama persis. */
    fun ensureLibraryLoaded() {
        if (libraryLoadedOnce) return
        libraryLoadedOnce = true
        viewModelScope.launch(safeHandler) {
            val cached = withContext(Dispatchers.IO) { libraryCacheStore.load() }
            if (cached != null && cached.isNotEmpty()) {
                _librarySongs.value = cached
                _libraryLoading.value = false
                librarySnapshotLoadedOnce = true
                maybeSyncMiniPlayerOnColdStart()
                refreshLibrary(silent = true)
            } else {
                refreshLibrary()
            }
        }
    }

    /** Forces a fresh MediaStore scan (used by the Library screen's "Pindai Ulang" button).
     *  @param silent Batch 488 — true HANYA untuk revalidasi background otomatis yang dipicu
     *  `ensureLibraryLoaded()` persis setelah cache-hit (lihat di atas): UI SUDAH menampilkan
     *  list dari cache, jadi menyalakan `_libraryLoading` lagi di sini cuma mengedipkan shimmer
     *  di atas data yang sudah kelihatan, tanpa guna. Setiap titik panggil LAMA (pull-to-refresh,
     *  tombol "Pindai Ulang") TETAP memanggil ini TANPA argumen (default `false`) — 0 perubahan
     *  perilaku ke keduanya, shimmer/loading feedback saat rescan manual tetap tampil PERSIS
     *  seperti sebelum batch ini. */
    fun refreshLibrary(silent: Boolean = false) {
        libraryLoadedOnce = true
        libraryRefreshJob?.cancel()
        val generation = libraryRefreshGeneration.incrementAndGet()
        libraryRefreshJob = viewModelScope.launch(safeHandler) {
            if (!silent) {
                _libraryLoading.value = true
            }
            // Gap List #5: refresh the permission-status badge every scan, not just right
            // after add/remove — a grant can be revoked from outside the app at any time
            // with no callback, so "was true last time we checked" can go stale silently.
            //
            // Batch 419 — sama kelas bug & sumber persis yang diperbaiki Batch 418
            // (`addCustomFolder`/`removeCustomFolder`): `loadCustomFolderInfos()` melakukan
            // Binder/IPC nyata per folder custom (`DocumentFile.fromTreeUri(...).name` +
            // `persistedUriPermissions` query — didokumentasikan Batch 386 di komentar
            // `_customFolders` di atas), tapi baris ini SEBELUMNYA berjalan di Main
            // (dispatcher default `viewModelScope.launch`, SEBELUM `withContext(Dispatchers
            // .IO)` di bawah) — dan fungsi ini dipanggil dari `ensureLibraryLoaded()` pada
            // SETIAP cold start (Batch 386 sendiri menyebutnya "jalur paling panas
            // cold-start") plus tombol "Pindai Ulang". Ini panggilan ke-3 dari 3 — 2 lainnya
            // (`addCustomFolder`/`removeCustomFolder`) sudah dibenerin Batch 418, baris ini
            // kelewat karena bukan di dalam fungsi yang sama. Fix: bungkus
            // `withContext(Dispatchers.IO)`, 0 perubahan urutan terhadap baris2 di sekitarnya
            // (tetap sebelum blok scan MediaStore, tetap di luar try/catch persis seperti
            // semula — exception-safety TIDAK diubah batch ini, di luar scope fix ini).
            _customFolders.value = withContext(Dispatchers.IO) { loadCustomFolderInfos() }
            try {
                val songs = withContext(Dispatchers.IO) {
                    val mediaStoreSongs = musicRepository.getAllSongs()
                    // Batch 850 — muat pertama (daftar masih kosong): tampilkan hasil MediaStore dulu, folder tambahan (SAF,
                    // dibaca per berkas) menyusul. Cache + pembersihan yatim tetap hanya memakai daftar lengkap di bawah.
                    if (generation == libraryRefreshGeneration.get() && _librarySongs.value.isEmpty() && mediaStoreSongs.isNotEmpty()) {
                        _librarySongs.value = mediaStoreSongs
                        _libraryLoading.value = false
                    }
                    val mediaStoreSignatures = mediaStoreSongs.asSequence()
                        .map(::dedupeSignature)
                        .toHashSet()
                    val customSongs = customFolderStore.getFolderUris().asSequence().flatMap { uriString ->
                        val uri = Uri.parse(uriString)
                        // Gap List #5: check the OS grant BEFORE attempting to scan, not just
                        // catch the SecurityException after the fact. A revoked grant would
                        // otherwise throw + log identically on every single refresh forever
                        // (content observer fires often) — this makes the "already known gone"
                        // case a cheap no-op instead of a repeated failed IO attempt + log spam,
                        // while still logging once here for the case a permission check itself
                        // errors out (different from "permission confirmed absent").
                        if (!hasPersistedReadPermission(uri)) return@flatMap emptySequence()
                        try {
                            customFolderScanner.scan(uri, folderLabelFor(uri)).asSequence()
                        } catch (e: Exception) {
                            // Lagu-lagu folder ini hilang diam-diam dari library sampai kejadian
                            // ini dicatat — folder lain tetap discan normal (satu folder gagal
                            // tidak menggagalkan seluruh refresh).
                            AppLogger.e("PlayerViewModel", "Gagal scan folder tambahan '$uriString'", e)
                            emptySequence()
                        }
                    }.toList()

                    // Prefer the MediaStore copy when a SAF folder is also indexed by MediaStore.
                    val dedupedCustomSongs = customSongs.filterNot {
                        dedupeSignature(it) in mediaStoreSignatures
                    }
                    mediaStoreSongs + dedupedCustomSongs
                }
                // A newer refresh may have started while this scan was running. Never let an
                // older, slower scan overwrite the newer result.
                if (generation == libraryRefreshGeneration.get()) {
                    _librarySongs.value = songs
                    librarySnapshotLoadedOnce = true
                    maybeSyncMiniPlayerOnColdStart()
                    // Batch 488 — simpan snapshot ini utk cold-start BERIKUTNYA (lihat KDoc
                    // `ensureLibraryLoaded()`/`LibraryCacheStore`). Dispatch ke IO terpisah,
                    // fire-and-forget: gagal/lambatnya penulisan cache TIDAK BOLEH menunda
                    // assignment `_librarySongs` di atas (UI thread SUDAH update duluan).
                    viewModelScope.launch(Dispatchers.IO + safeHandler) { libraryCacheStore.save(songs) }
                    // Gap List #9 — orphan cleanup: favorites/ratings/playlist entries pointing
                    // at a song no longer in the freshly-scanned library are dead weight (file
                    // deleted/moved/permission revoked). Deliberately NOT applied to
                    // listeningHistoryStore/playStatsStore — those are historical records ("you
                    // played this on this date"), not current-state pointers, so a dangling ID
                    // there is expected and fine (replaying it just surfaces Batch 113's error
                    // message, not a crash). Each prune is a no-op write if nothing was stale.
                    val validIds = songs.mapTo(mutableSetOf()) { it.id }
                    favoritesStore.pruneOrphans(validIds)
                    ratingStore.pruneOrphans(validIds)
                    playlistStore.pruneOrphans(validIds)
                    // Roadmap #14 — same orphan-cleanup precedent (Gap List #9): a vaulted ID
                    // pointing at a song no longer in the freshly-scanned library is dead
                    // weight, not a record worth keeping.
                    vaultStore.pruneOrphans(validIds)
                    _playlists.value = playlistStore.getPlaylists()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A transient MediaStore/SAF failure must not permanently mark the library as
                // loaded. The next ensureLibraryLoaded() call can retry safely — but the
                // failure itself is still worth a local record, since it used to vanish here.
                AppLogger.e("PlayerViewModel", "Gagal memindai library", e)
                if (generation == libraryRefreshGeneration.get()) {
                    libraryLoadedOnce = false
                }
            } finally {
                if (generation == libraryRefreshGeneration.get()) {
                    _libraryLoading.value = false
                }
            }
        }
    }

    /** A cross-source identity key: title+artist+duration survives a song being seen once via
     * MediaStore and once via a raw SAF folder scan, even though those paths assign unrelated
     * IDs. Duration is bucketed to the nearest second since MediaStore and
     * MediaMetadataRetriever can report durations a handful of milliseconds apart for the
     * exact same file. */
    private fun dedupeSignature(song: Song): Triple<String, String, Long> = Triple(
        song.title.trim().lowercase(),
        song.artist.trim().lowercase(),
        song.duration / 1000
    )

    /** Grants persistent access to a folder the user picked via the system folder picker,
     * remembers it, and rescans so its audio shows up immediately.
     *
     * Batch 418 — seluruh body dulu berjalan SINKRON di caller thread (Main — dipanggil
     * langsung dari `addFolderLauncher` result callback di `LibraryScreen.kt` via
     * `MainActivity.kt`'s `onAddCustomFolder`, keduanya Main thread biasa, 0 coroutine
     * wrapper di sisi caller). Isinya BUKAN kerja murah: `takePersistableUriPermission` itu
     * Binder IPC ke system, dan [loadCustomFolderInfos] sendiri sudah didokumentasikan Batch
     * 386 (lihat komentar `_customFolders` di atas) melakukan `DocumentFile.fromTreeUri(...)
     * .name` (round-trip Binder ke proses DocumentsProvider) + `persistedUriPermissions`
     * (query IPC) PER folder custom — "nyata, bukan sekadar map lookup". Batch 386 sendiri
     * cuma membereskan constructor (panggilan ganda yang terbuang), TIDAK memindahkan
     * panggilan yang tersisa ini dari Main — persis kelas bug yang sama dengan
     * `setThemeIdentity`/`setThemeMode` (Batch 72, lihat komentarnya: "leaving Main-thread I/O
     * in a newly-added call path is a real bug on its own regardless"). Fix: seluruh body
     * dipindah ke `viewModelScope.launch(Dispatchers.IO)`, 0 perubahan urutan/logic — murni
     * dispatcher. `_customFolders`/`_actionErrorMessage` StateFlow aman di-set dari thread
     * mana pun (atomic), `refreshLibrary()` sendiri sudah aman dipanggil dari coroutine lain
     * (cuma `launch{}` job baru). */
    fun addCustomFolder(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                // Sebelumnya gagal 100% diam-diam — user memilih folder, tidak terjadi apa-apa, dan
                // tidak ada cara untuk tahu kenapa. Sekarang dicatat dan dikabari lewat Snackbar.
                AppLogger.e("PlayerViewModel", "Gagal ambil izin folder tambahan", e)
                _actionErrorMessage.value = "Gagal menambahkan folder — izin ditolak sistem."
                return@launch
            }
            customFolderStore.addFolder(treeUri.toString())
            _customFolders.value = loadCustomFolderInfos()
            refreshLibrary()
        }
    }

    /** Batch 418 — sama kelas bug & fix persis [addCustomFolder] di atas (lihat KDoc-nya):
     * dulu sinkron di Main (dipanggil dari tombol hapus `FolderManagerSheet.kt` via
     * `MainActivity.kt`'s `onRemoveCustomFolder`), sekarang dipindah IO. */
    fun removeCustomFolder(uriString: String) {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            try {
                appContext.contentResolver.releasePersistableUriPermission(
                    Uri.parse(uriString),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Permission may already be gone (e.g. folder moved/deleted) — still forget it locally.
            }
            customFolderStore.removeFolder(uriString)
            _customFolders.value = loadCustomFolderInfos()
            refreshLibrary()
        }
    }

    fun setThemeIdentity(identity: ThemeIdentity) {
        themeStore.setIdentity(identity)
        _themeIdentity.value = identity
        // Batch 68: widget never redrew on theme switch — nothing called updateAll() from
        // here before. Identity itself doesn't change widget colors (Tactile/Skeu stay
        // dark-only), but keeping both setters symmetrical avoids the same bug resurfacing
        // if a future batch gives the widget an identity-aware look too.
        // Batch 72: moved off the caller's thread (this fires directly from a Compose click
        // handler on Main) — WidgetUpdater.updateAll() decodes/crops/rounds a bitmap
        // (loadThumbnail + Canvas work), the exact class of blocking disk+CPU work
        // PlaybackService.pushWidgetUpdate already avoids doing on Main (see its own Batch 34
        // note). Not the root cause of the widget staying visually frozen across theme
        // switches — see PROJECT_STATE.md for what's still unconfirmed there — but leaving
        // Main-thread I/O in a newly-added call path is a real bug on its own regardless.
        viewModelScope.launch(Dispatchers.IO + safeHandler) { WidgetUpdater.updateAll(appContext) }
    }

    fun setThemeMode(mode: ThemeMode) {
        themeStore.setMode(mode)
        _themeMode.value = mode
        // Batch 68: this is the call that actually flips the widget's light/dark background.
        // Batch 72: see setThemeIdentity() above — same Main-thread-I/O fix applied here.
        viewModelScope.launch(Dispatchers.IO + safeHandler) { WidgetUpdater.updateAll(appContext) }
    }

    private fun loadCustomFolderInfos(): List<CustomFolderInfo> =
        customFolderStore.getFolderUris().map { uriString ->
            val uri = Uri.parse(uriString)
            CustomFolderInfo(
                uri = uriString,
                displayName = folderLabelFor(uri),
                permissionGranted = hasPersistedReadPermission(uri)
            )
        }

    /** Gap List #5 — the only reliable way to know a SAF grant is still alive: the system
     * never tells the app when a grant is revoked from outside (no broadcast/callback), so
     * this has to be checked freshly against the live list rather than cached anywhere. */
    private fun hasPersistedReadPermission(uri: Uri): Boolean =
        appContext.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }

    private fun folderLabelFor(treeUri: Uri): String =
        DocumentFile.fromTreeUri(appContext, treeUri)?.name ?: "Folder Tambahan"

    /** Batch 537 (baterai) — dipanggil MainActivity (ON_START/ON_STOP). Saat UI tak terlihat dan
     * tak ada A-B repeat aktif, loop posisi turun ke tick 5 dtk (dulu 1 dtk TANPA HENTI, termasuk
     * saat layar mati/dijeda -> CPU dibangunkan 1x/dtk tanpa ada yang melihat). */
    fun setUiVisible(visible: Boolean) {
        uiVisible = visible
        if (visible) {
            positionWake.trySend(Unit)
            sleepCountdownWake.trySend(Unit) // Batch 668
        }
    }

    private fun startPositionLoop() {
        viewModelScope.launch(safeHandler) {
            while (true) {
                val c = controller
                var tickMs = POSITION_TICK_ACTIVE_MS
                // Batch 625 — satu tick yang melempar Exception (mis. controller sudah dilepas) dulu MEMATIKAN loop
                // posisi ini: progress beku + simpan state berkala berhenti diam-diam. Kini tick gagal dicatat mentah
                // (throttle SafeGuard) dan loop tetap hidup; `tickMs` tetap default aktif bila gagal sebelum dihitung.
                SafeGuard.guard("PlayerViewModel", "positionLoop.tick") {
                    if (c != null) {
                        val position = c.currentPosition.coerceAtLeast(0)
                        val duration = c.duration.coerceAtLeast(0)
                        val currentProgress = _playbackProgress.value

                        // Batch 353 (Opsi A) — ditulis ke _playbackProgress, BUKAN _uiState lagi
                        // (lihat komentar di data class PlaybackProgress). Guard "skip kalau sama"
                        // ini dipertahankan persis seperti sebelumnya, cuma pindah target flow.
                        if (currentProgress.position != position || currentProgress.duration != duration) {
                            _playbackProgress.value = PlaybackProgress(position = position, duration = duration)
                        }

                        if (AbRepeatLogic.shouldLoopBack(position, _abRepeatPointA.value, _abRepeatPointB.value)) {
                            c.seekTo(_abRepeatPointA.value ?: 0L)
                        }

                        val tick = positionTick.incrementAndGet()
                        // Batch 537: tick 1 dtk HANYA saat musik main + (UI terlihat ATAU A-B repeat aktif),
                        // atau A-B aktif (loop-back butuh presisi). Selain itu tick 5 dtk. Kadensi simpan
                        // state ~5 dtk dipertahankan: tick 5 dtk -> simpan tiap tick; tick 1 dtk -> tiap 5 tick
                        // (Batch 352: modulo 5). Dijeda -> tak ada simpan periodik (sudah disimpan di
                        // onIsPlayingChanged(false)), sama seperti sebelumnya.
                        val playing = c.isPlaying
                        val abActive = AbRepeatLogic.isActive(_abRepeatPointA.value, _abRepeatPointB.value)
                        val relaxed = !abActive && (!playing || !uiVisible)
                        if (relaxed) tickMs = POSITION_TICK_RELAXED_MS
                        if (playing && (relaxed || tick % SAVE_EVERY_ACTIVE_TICKS == 0)) persistPlaybackState()
                    }
                }
                // Tidur sampai timeout ATAU dibangunkan event (play/pause/seek/transisi/UI tampil).
                withTimeoutOrNull(tickMs) { positionWake.receive() }
            }
        }
    }

    /** [speedOverride] lets [setPlaybackSpeed] pass the just-set value directly instead of
     * reading `_uiState.value.playbackSpeed` — that field only updates once the player's
     * `onPlaybackParametersChanged` listener callback fires, which is not guaranteed to have
     * landed yet in the same call stack as `controller.setPlaybackSpeed()` (Batch 317). */
    private fun persistPlaybackState(speedOverride: Float? = null) {
        val c = controller ?: return
        val index = c.currentMediaItemIndex
        if (currentQueue.isEmpty() || index !in currentQueue.indices) return

        // Playback state persistence is infrequent disk I/O. Keep it off the main
        // thread so periodic saves cannot cause UI jank while the user scrolls or
        // interacts with the player.
        val songIds = currentQueue.map { it.id }
        val positionMs = c.currentPosition.coerceAtLeast(0)
        val currentSongId = currentQueue.getOrNull(index)?.id
        val speed = speedOverride ?: _uiState.value.playbackSpeed
        // Batch 108 fix2 (crash log 20260817_111602) — `c.repeatMode`/`c.shuffleModeEnabled`
        // WAJIB dibaca di sini, di main thread, sebelum masuk `launch(Dispatchers.IO)`.
        // MediaController melempar IllegalStateException ("called from a wrong thread") kalau
        // method-nya diakses dari thread mana pun selain thread yang membuatnya (main) — sama
        // seperti `currentPosition`/`currentMediaItemIndex` di atas yang sudah lama benar
        // dibaca di luar coroutine. Repeat/shuffle (ditambah Batch 108) sempat salah taruh di
        // DALAM lambda IO, jadi ikut girang dieksekusi di background thread pool tiap checkpoint
        // ~5 detik — crash nyata pertama app ini yang ketahuan lewat crash logger sejak Batch 22.
        val repeatMode = c.repeatMode
        val shuffleEnabled = c.shuffleModeEnabled
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            playbackStateStore.save(
                songIds = songIds,
                index = index,
                positionMs = positionMs,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                speed = speed
            )
            // Roadmap #12 (Batch 93) — no-ops internally if this song was never opted into
            // audiobook mode, so it's safe to call unconditionally at the same cadence as the
            // save above (~5s while playing, immediately on pause via onIsPlayingChanged).
            if (currentSongId != null) audiobookModeStore.updateProgress(currentSongId, speed, positionMs)
        }
    }

    /** Fires a one-time celebration the exact play that crosses a milestone total —
     * checking equality (not >=) means it can only ever trigger once per threshold,
     * even though this runs on every single track transition. */
    /** Batch 597 — pengawas putaran: tidur sampai ada perubahan (lagu/jeda) atau ambang waktu dengar tercapai,
     * lalu mencatat SEKALI per sesi. Tanpa polling saat jeda. Berjalan di `viewModelScope` (Main). */
    private fun startPlayCountWatcher() {
        viewModelScope.launch(safeHandler) {
            while (isActive) {
                val wait = playCountTracker.msUntilQualified(SystemClock.elapsedRealtime())
                if (wait == null) {
                    playCountWake.receive()
                } else if (wait > 0L) {
                    withTimeoutOrNull(wait) { playCountWake.receive() }
                }
                val songId = playCountTracker.takeIfQualified(SystemClock.elapsedRealtime()) ?: continue
                // Batch 625 — galat penyimpanan (prefs/JSON) dulu mematikan watcher: putaran tak tercatat lagi sampai
                // ViewModel dibuat ulang. Kini dicatat mentah dan loop lanjut.
                SafeGuard.guard("PlayerViewModel", "playCountWatcher.record") { recordQualifiedPlay(songId) }
            }
        }
    }

    private fun recordQualifiedPlay(songId: Long) {
        playStatsStore.recordPlay(songId)
        listeningHistoryStore.recordPlay(songId)
        hourlyListenStore.recordPlay()
        _statsVersion.value += 1
        checkListeningMilestone()
    }

    private fun checkListeningMilestone() {
        val total = playStatsStore.totalPlayCount()
        val message = when (total) {
            10 -> "10 lagu sudah kamu putar 🎧"
            50 -> "50 lagu! Selera musik kamu mulai kebaca nih 🎶"
            100 -> "100 lagu diputar — telinga kamu sudah kerja keras hari ini 🔥"
            250 -> "250 lagu total. Ini udah kebiasaan, bukan cuma iseng 😌"
            500 -> "500 lagu sepanjang masa. Serius, respect. 🏆"
            1000 -> "1000 lagu! Kamu ini pendengar sejati 👑"
            else -> null
        }
        if (message != null) _celebrationMessage.value = message
    }

    private fun updateAccentColor(song: Song?) {
        // Tanpa ini, skip cepat (next beruntun, shake-to-skip berkali-kali) bisa memicu
        // beberapa ekstraksi tumpang tindih — kalau yang lebih lama selesai belakangan, warna
        // aksen lagu yang sudah dilewati bisa menimpa warna lagu yang sedang main sekarang.
        accentColorJob?.cancel()
        accentColorJob = viewModelScope.launch(safeHandler) {
            val color = withContext(Dispatchers.IO) {
                AccentColorExtractor.extract(appContext, song?.uri)
            }
            _accentColor.value = color
        }
    }

    /** Looks up the last-played song for display, without starting playback. */
    fun peekSavedSong(allSongs: List<Song>): Song? {
        val saved = playbackStateStore.load() ?: return null
        val songMap = allSongs.associateBy { it.id }
        return saved.songIds.getOrNull(saved.index)?.let { songMap[it] }
    }

    /** Rebuilds the last queue from the freshly scanned library and resumes at the saved position. */
    fun resumeFromSaved(allSongs: List<Song>, autoPlay: Boolean = true) {
        val saved = playbackStateStore.load() ?: return
        val songMap = allSongs.associateBy { it.id }
        val resolvedSongs = saved.songIds.mapNotNull { songMap[it] }
        if (resolvedSongs.isEmpty()) return
        val newIndex = saved.index.coerceIn(0, resolvedSongs.size - 1)
        // Gap List #6 (Batch 108) — repeat/shuffle sebelumnya tidak pernah dipulihkan, selalu
        // reset ke off tiap resume walau user terakhir kali mengaktifkannya. Diset SEBELUM
        // playQueue() supaya shuffle order (kalau ada) berlaku sejak media item pertama kali
        // di-set, bukan re-shuffle setelah queue sudah jalan.
        controller?.repeatMode = saved.repeatMode
        controller?.shuffleModeEnabled = saved.shuffleEnabled
        playQueue(resolvedSongs, newIndex, saved.positionMs, autoPlay)
    }

    /** Batch 476 — reopen sync fix ("mini player reset saat app dibuka kembali"). Sebelum ini,
     * `_uiState.currentSong` HANYA pernah diisi lewat `onMediaItemTransition` (Player.Listener,
     * cuma terpanggil saat item BERGANTI) atau aksi eksplisit (`playQueue` dkk) — tidak pernah
     * dari status controller yang SUDAH berjalan di titik connect(). 2 skenario nyata:
     * (a) PlaybackService TETAP hidup (Activity/proses UI yang mati, kasus umum app-kill/
     *     backgrounding, ATAU playback dimulai dari luar UI app — bubble/widget/headset/lock
     *     screen) — controller baru connect() sudah punya media item aktif. State disinkronkan
     *     LANGSUNG dari controller (posisi/isPlaying/queue sebenarnya), 0 interupsi ke audio
     *     yang sedang berjalan (tidak ada play()/pause()/seekTo() dipanggil sama sekali).
     * (b) PlaybackService ikut mati total (proses baru, fresh cold start) — controller kosong
     *     (`mediaItemCount == 0`). Reuse `resumeFromSaved(autoPlay = false)` yang SUDAH dipakai
     *     jalur shortcut "Continue Listening"/tombol Resume HomeScreen — queue terakhir termuat
     *     & mini player muncul (paused, siap dilanjutkan) TANPA auto-play mengejutkan.
     * Dijaga `coldStartSyncDone` (dikunci begitu prasyarat controller+library snapshot lengkap,
     * apa pun hasilnya) supaya PERSIS jalan 1x per proses — refresh library berikutnya dari
     * ContentObserver (perubahan file di background) tidak boleh mengulang/menimpa state yang
     * sudah berjalan wajar sejak itu. Skip total kalau `currentSong` sudah terisi lebih dulu
     * (event transisi/aksi user/shortcut sudah menang duluan) — TIDAK PERNAH menimpa state yang
     * sudah benar. */
    private fun maybeSyncMiniPlayerOnColdStart() {
        if (coldStartSyncDone) return
        val c = controller ?: return
        if (!librarySnapshotLoadedOnce) return
        coldStartSyncDone = true
        if (_uiState.value.currentSong != null) return

        val allSongs = _librarySongs.value
        if (c.mediaItemCount > 0) {
            val songMap = allSongs.associateBy { it.id }
            val rawIndex = c.currentMediaItemIndex.coerceIn(0, c.mediaItemCount - 1)
            val currentSongResolved = c.getMediaItemAt(rawIndex).mediaId.toLongOrNull()?.let { songMap[it] }
                ?: return
            // mapNotNull, bukan map: sebuah lagu di queue eksternal bisa saja sudah dihapus dari
            // disk sejak terakhir dimuat — slot itu di-drop, indexOf di bawah cari ulang posisi
            // currentSongResolved di list yang SUDAH terfilter (bukan percaya index mentah
            // controller yang mungkin sudah geser akibat drop itu).
            val items = (0 until c.mediaItemCount).mapNotNull { i ->
                c.getMediaItemAt(i).mediaId.toLongOrNull()?.let { songMap[it] }
            }
            val newIndex = items.indexOf(currentSongResolved).takeIf { it >= 0 } ?: 0
            currentQueue = items
            currentQueueSlotIds = newSlotIds(items.size)
            _uiState.value = _uiState.value.copy(
                currentSong = currentSongResolved,
                currentIndex = newIndex,
                isPlaying = c.isPlaying,
                shuffleEnabled = c.shuffleModeEnabled,
                repeatMode = c.repeatMode,
                playbackSpeed = c.playbackParameters.speed,
                volume = c.volume,
                queue = items,
                queueSlotIds = currentQueueSlotIds
            )
            _playbackProgress.value = PlaybackProgress(
                position = c.currentPosition.coerceAtLeast(0L),
                duration = c.duration.coerceAtLeast(0L)
            )
            updateAccentColor(currentSongResolved)
            _currentRating.value = ratingStore.getRating(currentSongResolved.id)
        } else {
            resumeFromSaved(allSongs, autoPlay = false)
        }
    }

    /** Batch 476 — "mini player bisa dicancel". Swipe-dismiss di [MiniPlayerBar] memanggil ini:
     * hentikan playback SEPENUHNYA (bukan cuma sembunyikan bar) dan kosongkan antrean session —
     * mempertahankan playback di belakang layar padahal bar-nya sendiri sudah "dibuang" pengguna
     * akan terasa seperti bug (kontrol hilang, notifikasi/bubble masih ada tanpa cara balik yang
     * jelas selain buka Now Playing lewat jalur lain). Turut menyimpan state kosong lewat
     * `playbackStateStore.save()` yang SUDAH ADA (bukan API baru) dengan `songIds` kosong — dibaca
     * `PlaybackStateStore.load()`: string kosong di-split lalu `ids.isEmpty()` balik null, PERSIS
     * kondisi "0 saved state" yang sudah ditangani `resumeFromSaved()`/`peekSavedSong()`. Ini
     * WAJIB supaya dismiss eksplisit user tidak dibangkitkan lagi oleh sync cold-start (b) di atas
     * pada proses berikutnya. */
    fun dismissMiniPlayer() {
        // Batch 480 — "konfirmasi user" utk dismiss (sebelumnya destruktif, 0 jalan balik sama
        // sekali). Snapshot dibaca DULU dari controller/uiState di main thread (pola SAMA PERSIS
        // persistPlaybackState(): repeat/shuffle langsung dari controller SEBELUM apa pun
        // diubah) — dipakai UndoableAction di bawah SAJA, BUKAN playbackStateStore (baris di
        // bawah ini sendiri akan menulisnya kosong). Blok clear asli (9 baris) di bawah 0
        // disentuh sama sekali.
        val c = controller
        val dismissedQueue = currentQueue
        val dismissedIndex = c?.currentMediaItemIndex ?: _uiState.value.currentIndex
        val dismissedPositionMs = c?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val dismissedRepeatMode = c?.repeatMode ?: Player.REPEAT_MODE_OFF
        val dismissedShuffle = c?.shuffleModeEnabled ?: false
        val dismissedSpeed = _uiState.value.playbackSpeed
        val dismissedWasPlaying = c?.isPlaying ?: false
        val dismissedTitle = _uiState.value.currentSong?.title

        controller?.stop()
        controller?.clearMediaItems()
        currentQueue = emptyList()
        currentQueueSlotIds = emptyList()
        _uiState.value = PlaybackUiState()
        _playbackProgress.value = PlaybackProgress()
        _accentColor.value = null
        _currentRating.value = 0
        playbackStateStore.save(
            songIds = emptyList(),
            index = 0,
            positionMs = 0L,
            repeatMode = Player.REPEAT_MODE_OFF,
            shuffleEnabled = false,
            speed = 1f
        )

        if (dismissedQueue.isNotEmpty()) {
            val message = if (dismissedTitle != null) "\"$dismissedTitle\" dihentikan" else "Pemutaran dihentikan"
            _undoableAction.value = UndoableAction(message) {
                restoreDismissedPlayback(
                    songs = dismissedQueue,
                    index = dismissedIndex,
                    positionMs = dismissedPositionMs,
                    repeatMode = dismissedRepeatMode,
                    shuffleEnabled = dismissedShuffle,
                    speed = dismissedSpeed,
                    wasPlaying = dismissedWasPlaying
                )
            }
        }
    }

    /** Undo-half of [dismissMiniPlayer] (Batch 480) — pola SAMA PERSIS [reinsertIntoQueue]/
     * [resumeFromSaved]: pulihkan queue+index+posisi+repeat/shuffle/speed dari snapshot in-memory
     * yang diambil SEBELUM dismiss (bukan dari playbackStateStore, yang sudah ditulis kosong oleh
     * dismissMiniPlayer() itu sendiri) lewat playQueue() yang SUDAH ADA — 0 API baru. Shuffle/
     * repeat diset SEBELUM playQueue() (alasan sama persis komentar resumeFromSaved di atas).*/
    private fun restoreDismissedPlayback(
        songs: List<Song>,
        index: Int,
        positionMs: Long,
        repeatMode: Int,
        shuffleEnabled: Boolean,
        speed: Float,
        wasPlaying: Boolean
    ) {
        if (songs.isEmpty()) return
        controller?.repeatMode = repeatMode
        controller?.shuffleModeEnabled = shuffleEnabled
        playQueue(songs, index.coerceIn(0, songs.size - 1), positionMs, autoPlay = wasPlaying)
        controller?.setPlaybackSpeed(speed)
    }

    /**
     * Batch 743 — memutar dari seksi otomatis Beranda (Baru Diputar, Paling Sering, Baru Ditambahkan, Kilas Balik, Mix
     * artis): bukan playlist buatan, jadi antrean tidak dikurung di isi seksi (13-15 lagu) yang membuat Shuffle/Repeat
     * mengulang lagu yang sama. [section] tetap di depan; [SECTION_QUEUE_EXTRA] lagu acak dari [library] (HARUS sudah
     * lewat saringan tersembunyi + Vault — HomeScreen yang menyaring) ditambahkan di belakang. Mengikuti saklar "Lanjutkan
     * Otomatis (Radio)": dimatikan = perilaku lama (antrean hanya isi seksi, berhenti saat habis).
     */
    fun playFromSection(section: List<Song>, index: Int, library: List<Song>) {
        if (!_radioAutoContinueEnabled.value) {
            playQueue(section, index)
            return
        }
        val expanded = expandQueueWithLibrary(section, library, index, keyOf = { it.id })
        playQueue(expanded.songs, expanded.startIndex)
    }

    fun playQueue(songs: List<Song>, startIndex: Int, startPositionMs: Long = 0L, autoPlay: Boolean = true) {
        currentQueue = songs
        currentQueueSlotIds = newSlotIds(songs.size)
        _uiState.value = _uiState.value.copy(
            queue = songs,
            queueSlotIds = currentQueueSlotIds,
            currentSong = songs.getOrNull(startIndex),
            currentIndex = startIndex
        )

        val items = songs.map { song -> mediaItemFor(song) }

        controller?.apply {
            setMediaItems(items, startIndex, startPositionMs)
            prepare()
            if (autoPlay) play()
        }
    }

    /** Jumps straight to a specific position in the current queue and plays it. */
    fun playFromQueueIndex(index: Int) {
        val c = controller ?: return
        if (index !in currentQueue.indices) return
        c.seekTo(index, 0)
        c.play()
    }

    /** Moves an item within the queue (used for drag/up-down reordering in the Queue sheet). */
    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        if (from == to || from !in currentQueue.indices || to !in currentQueue.indices) return
        c.moveMediaItem(from, to)
        currentQueue = currentQueue.toMutableList().apply { add(to, removeAt(from)) }
        currentQueueSlotIds = currentQueueSlotIds.toMutableList().apply { add(to, removeAt(from)) }
        _uiState.value = _uiState.value.copy(
            queue = currentQueue,
            queueSlotIds = currentQueueSlotIds,
            currentIndex = c.currentMediaItemIndex
        )
        persistPlaybackState()
    }

    /** Removes a song from the queue. Keeps at least one item so playback never goes fully empty. */
    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index !in currentQueue.indices || currentQueue.size <= 1) return
        val removedSong = currentQueue[index]
        val removedSlotId = currentQueueSlotIds.getOrNull(index)
        c.removeMediaItem(index)
        currentQueue = currentQueue.toMutableList().apply { removeAt(index) }
        currentQueueSlotIds = currentQueueSlotIds.toMutableList().apply { removeAt(index) }
        val newIndex = c.currentMediaItemIndex
        _uiState.value = _uiState.value.copy(
            queue = currentQueue,
            queueSlotIds = currentQueueSlotIds,
            currentIndex = newIndex,
            currentSong = currentQueue.getOrNull(newIndex)
        )
        persistPlaybackState()
        _undoableAction.value = UndoableAction("\"${removedSong.title}\" dihapus dari antrean") {
            reinsertIntoQueue(removedSong, index, removedSlotId)
        }
    }

    /** The undo half of [removeFromQueue] — puts the song back at (as close as possible to)
     * the index it was removed from, keeping its original slot id so nothing else in the
     * queue appears to shuffle around just because one item came back. */
    private fun reinsertIntoQueue(song: Song, atIndex: Int, slotId: Long?) {
        val c = controller ?: return
        val insertAt = atIndex.coerceIn(0, currentQueue.size)
        c.addMediaItem(insertAt, mediaItemFor(song))
        currentQueue = currentQueue.toMutableList().apply { add(insertAt, song) }
        currentQueueSlotIds = currentQueueSlotIds.toMutableList().apply { add(insertAt, slotId ?: nextQueueSlotId.getAndIncrement()) }
        _uiState.value = _uiState.value.copy(
            queue = currentQueue,
            queueSlotIds = currentQueueSlotIds,
            currentIndex = c.currentMediaItemIndex
        )
        persistPlaybackState()
    }

    /** Inserts a song to play right after the current track, without disturbing the rest of the queue. */
    fun playNext(song: Song) {
        val c = controller ?: return
        val insertAt = (c.currentMediaItemIndex + 1).coerceAtMost(currentQueue.size)
        val item = mediaItemFor(song)
        c.addMediaItem(insertAt, item)
        currentQueue = currentQueue.toMutableList().apply { add(insertAt, song) }
        currentQueueSlotIds = currentQueueSlotIds.toMutableList().apply { add(insertAt, nextQueueSlotId.getAndIncrement()) }
        _uiState.value = _uiState.value.copy(queue = currentQueue, queueSlotIds = currentQueueSlotIds, currentIndex = c.currentMediaItemIndex)
        persistPlaybackState()
    }

    /** Appends a song to the end of the queue. */
    fun addToQueue(song: Song) {
        val c = controller ?: return
        c.addMediaItem(mediaItemFor(song))
        currentQueue = currentQueue + song
        currentQueueSlotIds = currentQueueSlotIds + nextQueueSlotId.getAndIncrement()
        _uiState.value = _uiState.value.copy(queue = currentQueue, queueSlotIds = currentQueueSlotIds, currentIndex = c.currentMediaItemIndex)
        persistPlaybackState()
    }

    private fun mediaItemFor(song: Song): MediaItem {
        // Batch 67: song.uri (bukan URI legacy "content://media/external/audio/albumart/$id")
        // — lihat catatan sama di PlaybackService.loadSavedQueueItems().
        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.uri)
                    .build()
            )
            .build()
    }

    /** Resolves recently-played song IDs against the freshly scanned library, most recent first. */
    /**
     * The closest honest local equivalent to a streaming service's algorithmic "Artist Mix":
     * finds the artist the user actually listens to most (from real play counts, not a guess)
     * and returns their other songs. Returns null until there's enough listening history.
     */
    /** "Kilas Balik" — looks back at exactly 1 year, 6 months, then 1 month ago (in that
     * priority) for the same calendar date, returning the first match with actual listening
     * history plus a human label. Null until there's at least a month of history behind it. */
    fun getFlashback(allSongs: List<Song>): Pair<String, List<Song>>? {
        val today = java.time.LocalDate.now()
        val candidates = listOf(
            "Setahun lalu hari ini" to today.minusYears(1),
            "6 bulan lalu hari ini" to today.minusMonths(6),
            "Sebulan lalu hari ini" to today.minusMonths(1)
        )
        val songMap = allSongs.associateBy { it.id }
        for ((label, date) in candidates) {
            val ids = listeningHistoryStore.getSongIdsForDate(date)
            val songs = ids.mapNotNull { songMap[it] }
            if (songs.isNotEmpty()) return label to songs
        }
        return null
    }

    fun getTopArtistMix(allSongs: List<Song>): Pair<String, List<Song>>? {
        val mostPlayedIds = playStatsStore.getMostPlayedIds(50)
        if (mostPlayedIds.isEmpty()) return null
        val songMap = allSongs.associateBy { it.id }
        val topArtist = mostPlayedIds.mapNotNull { songMap[it]?.artist }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: return null
        val artistSongs = allSongs.filter { it.artist == topArtist }
        if (artistSongs.size < 3) return null
        return topArtist to artistSongs
    }

    fun getRecentSongs(allSongs: List<Song>, limit: Int = 15): List<Song> {
        val songMap = allSongs.associateBy { it.id }
        return playStatsStore.getRecentIds(limit).mapNotNull { songMap[it] }
    }

    /** Resolves most-played song IDs against the freshly scanned library, highest count first. */
    fun getMostPlayedSongs(allSongs: List<Song>, limit: Int = 15): List<Song> {
        val songMap = allSongs.associateBy { it.id }
        return playStatsStore.getMostPlayedIds(limit).mapNotNull { songMap[it] }
    }

    /** Assembles the Stats Dashboard snapshot (Batch 90) — thin wrapper collecting raw data
     * from PlayStatsStore/ListeningHistoryStore/HourlyListenStore and delegating all actual
     * math to ListeningStatsEngine (Context-free, unit-tested). */
    fun getListeningStats(allSongs: List<Song>): ListeningStatsEngine.Snapshot =
        ListeningStatsEngine.buildSnapshot(
            songs = allSongs,
            counts = playStatsStore.getAllCounts(),
            totalPlays = playStatsStore.totalPlayCount(),
            rawDailyCounts = listeningHistoryStore.getCountsForLastDays(7),
            hourlyCounts = hourlyListenStore.getHourlyCounts()
        )

    fun createPlaylist(name: String): Playlist {
        val playlist = playlistStore.createPlaylist(name.trim().ifBlank { "Playlist Baru" })
        _playlists.value = playlistStore.getPlaylists()
        return playlist
    }

    /** Batch 101 — sebelumnya hapus permanen 1 tap tanpa jalan balik sama sekali (gap UX nyata:
     *   1 playlist berisi puluhan lagu bisa hilang cuma krn salah tap). Sekarang ikut pola
     *  [UndoableAction] yang sama dgn [removeFromQueue]/[removeSongFromPlaylist] — snapshot
     *  [Playlist] penuh diambil SEBELUM dihapus supaya undo mengembalikan persis (nama + urutan
     *  lagu), bukan bikin playlist kosong baru. */
    fun deletePlaylist(id: String) {
        val removed = playlistStore.getPlaylists().find { it.id == id } ?: return
        playlistStore.deletePlaylist(id)
        _playlists.value = playlistStore.getPlaylists()
        _undoableAction.value = UndoableAction("Playlist \"${removed.name}\" dihapus") {
            playlistStore.restorePlaylist(removed)
            _playlists.value = playlistStore.getPlaylists()
        }
    }

    fun renamePlaylist(id: String, newName: String) {
        if (newName.isBlank()) return
        playlistStore.renamePlaylist(id, newName.trim())
        _playlists.value = playlistStore.getPlaylists()
    }

    /** Returns true if the song was newly added (false if it was already in that playlist). */
    fun addSongToPlaylist(playlistId: String, songId: Long): Boolean {
        val added = playlistStore.addSong(playlistId, songId)
        _playlists.value = playlistStore.getPlaylists()
        return added
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val originalIndex = playlistStore.getPlaylists().find { it.id == playlistId }?.songIds?.indexOf(songId) ?: -1
        playlistStore.removeSong(playlistId, songId)
        _playlists.value = playlistStore.getPlaylists()
        if (originalIndex >= 0) {
            val title = _librarySongs.value.find { it.id == songId }?.title ?: "Lagu"
            _undoableAction.value = UndoableAction("\"$title\" dihapus dari playlist") {
                playlistStore.addSong(playlistId, songId)
                val lastIndex = playlistStore.getPlaylists().find { it.id == playlistId }?.songIds?.lastIndex ?: -1
                if (lastIndex > 0 && originalIndex < lastIndex) {
                    playlistStore.moveSong(playlistId, lastIndex, originalIndex)
                }
                _playlists.value = playlistStore.getPlaylists()
            }
        }
    }

    fun moveSongInPlaylist(playlistId: String, from: Int, to: Int) {
        playlistStore.moveSong(playlistId, from, to)
        _playlists.value = playlistStore.getPlaylists()
    }

    /** [playlist.id] from the builder UI is a throwaway draft value — [SmartPlaylistStore]
     *  replaces it with a real UUID, so the returned value (not the argument) is the one to use. */
    fun createSmartPlaylist(playlist: SmartPlaylist): SmartPlaylist {
        val created = smartPlaylistStore.createSmartPlaylist(playlist)
        _smartPlaylists.value = smartPlaylistStore.getSmartPlaylists()
        return created
    }

    fun updateSmartPlaylist(playlist: SmartPlaylist) {
        smartPlaylistStore.updateSmartPlaylist(playlist)
        _smartPlaylists.value = smartPlaylistStore.getSmartPlaylists()
    }

    /** Batch 101 — sama alasannya dgn [deletePlaylist]: hapus permanen 1 tap tanpa undo adalah
     *  gap UX, apalagi smart playlist bisa berisi kriteria yang disusun manual (folder/durasi/
     *  rating/tahun/kata kunci) yang merepotkan diketik ulang kalau ke-tap hapus tidak sengaja. */
    fun deleteSmartPlaylist(id: String) {
        val removed = smartPlaylistStore.getSmartPlaylists().find { it.id == id } ?: return
        smartPlaylistStore.deleteSmartPlaylist(id)
        _smartPlaylists.value = smartPlaylistStore.getSmartPlaylists()
        _undoableAction.value = UndoableAction("Playlist otomatis \"${removed.name}\" dihapus") {
            smartPlaylistStore.restoreSmartPlaylist(removed)
            _smartPlaylists.value = smartPlaylistStore.getSmartPlaylists()
        }
    }

    fun getLyrics(songId: Long): String? = lyricsStore.getLyrics(songId)

    fun saveLyrics(songId: Long, text: String) = lyricsStore.setLyrics(songId, text)

    fun deleteLyrics(songId: Long) = lyricsStore.deleteLyrics(songId)

    // --- A-B Repeat (Roadmap #4, Batch 91) ---

    fun setAbRepeatPointA(positionMs: Long) {
        _abRepeatPointA.value = positionMs
        // Setting a new A after B was already placed behind it would leave A-B repeat
        // silently inactive (AbRepeatLogic.isActive requires B strictly after A) with no
        // feedback why — clearing the stale B forces the user to re-mark B deliberately.
        val currentB = _abRepeatPointB.value
        if (currentB != null && currentB <= positionMs) _abRepeatPointB.value = null
    }

    fun setAbRepeatPointB(positionMs: Long) {
        _abRepeatPointB.value = positionMs
    }

    fun clearAbRepeat() {
        _abRepeatPointA.value = null
        _abRepeatPointB.value = null
    }

    // --- Mode Audiobook/Podcast (Roadmap #12, Batch 93) ---

    /** Toggled from the "Pengaturan Putar" (speed) dialog, scoped to whatever song is currently
     * loaded. Seeds the saved speed with what's already playing at the moment of opting in (see
     * [AudiobookModeStore.setEnabled]), then immediately persists the current position too —
     * without this second call, a fresh toggle-on would sit with `lastPositionMs = 0` until the
     * next periodic tick (~5s), which is a needless window to lose if the app is killed right
     * after enabling. */
    fun setAudiobookModeEnabled(enabled: Boolean) {
        val songId = _uiState.value.currentSong?.id ?: return
        val speed = _uiState.value.playbackSpeed
        audiobookModeStore.setEnabled(songId, enabled, speed)
        // Batch 353 (Opsi A) — position pindah rumah ke _playbackProgress (lihat data class
        // PlaybackProgress), _uiState tidak punya field ini lagi.
        if (enabled) audiobookModeStore.updateProgress(songId, speed, _playbackProgress.value.position)
        _audiobookModeEnabled.value = enabled
    }

    // --- Bookmark Posisi (Roadmap #4, Batch 91) ---

    fun getBookmarks(songId: Long): List<Bookmark> = bookmarkStore.getBookmarks(songId)

    fun addBookmark(songId: Long, label: String, positionMs: Long): Bookmark =
        bookmarkStore.addBookmark(songId, label, positionMs)

    fun deleteBookmark(songId: Long, bookmarkId: String) =
        bookmarkStore.deleteBookmark(songId, bookmarkId)

    /** Attaches the equalizer to the current playback session. Call when the Equalizer sheet opens.
     * Safe to call repeatedly. */
    fun ensureEqualizerAttached() {
        // Batch 613 — aksi pengguna (sheet dibuka) = boleh mengulang sesi yang tadinya gagal; sesi yang sudah terpasang = no-op.
        equalizerController.attach(PlaybackAudioSession.sessionId, retryFailed = true)
    }

    fun setEqualizerEnabled(enabled: Boolean) = equalizerController.setEnabled(enabled)

    fun setEqualizerBand(band: Int, level: Short) = equalizerController.setBandLevel(band, level)

    fun useEqualizerPreset(presetIndex: Int) = equalizerController.usePreset(presetIndex)

    fun useBoldEqualizerPreset(preset: EqualizerController.BoldPreset) = equalizerController.useBoldPreset(preset)

    // --- Visualizer Audio (Roadmap #9, Batch 92) ---

    /** Call when the Visualizer sheet opens. Unlike [ensureEqualizerAttached] (unconditional —
     * the equalizer must keep affecting real audio in the background regardless of whether its
     * sheet is open), this is gated on the user's own on/off preference: attaching starts an
     * active OS-level capture, and there's no reason to spend that battery/CPU unless the user
     * has actually opted in. Does NOT request RECORD_AUDIO itself — see AudioVisualizerController's
     * doc comment for why that's deliberately the UI layer's job (MainActivity), not this one's. */
    fun ensureVisualizerAttached() {
        if (_visualizerEnabled.value) audioVisualizerController.attach(PlaybackAudioSession.sessionId)
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        visualizerSettingsStore.setEnabled(enabled)
        _visualizerEnabled.value = enabled
        if (enabled) {
            audioVisualizerController.attach(PlaybackAudioSession.sessionId)
        } else {
            audioVisualizerController.release()
        }
    }

    /** Called when the Visualizer sheet closes. Stops the OS-level capture but deliberately
     * leaves the persisted on/off preference untouched, so it silently reattaches (via
     * [ensureVisualizerAttached]) next time the sheet opens — the user shouldn't need to flip the
     * switch again just because they navigated away and back. */
    fun stopVisualizerCapture() {
        audioVisualizerController.release()
    }

    // Batch 102 (Gap List #1, True Crossfade) — startFadeOut()/startFadeIn()/animateVolume()
    // yang dulu ada di sini (single-player volume envelope) sudah dihapus total. True crossfade
    // sekarang dikerjakan CrossfadeEngine di PlaybackService lewat overlap dua ExoPlayer
    // sungguhan — ViewModel ini cuma relay toggle on/off-nya lewat custom SessionCommand
    // (ACTION_SET_CROSSFADE_ENABLED), pola identik setSilenceSkipEnabled() di atas, karena
    // ExoPlayer mentah/CrossfadeEngine tidak diekspos lewat MediaController.
    fun setCrossfadeEnabled(enabled: Boolean) {
        crossfadeStore.setEnabled(enabled)
        _crossfadeEnabled.value = enabled
        val args = Bundle().apply { putBoolean(PlaybackService.EXTRA_CROSSFADE_ENABLED, enabled) }
        controller?.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_CROSSFADE_ENABLED, Bundle.EMPTY), args)
        // controller == null: sama seperti setSilenceSkipEnabled(), tidak fatal — PlaybackService
        // baca CrossfadeStore langsung di onCreate-nya sendiri begitu benar-benar start.
    }

    fun togglePlayPause() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    /** Batch 489 — QA checklist SONIX v488 gap #1: "tidak ditemukan kontrol Stop musik eksplisit
     * di UI; terdapat pemanggilan stop() lain yang bukan kontrol playback utama" — merujuk
     * `controller?.stop()` di dalam [dismissMiniPlayer], yang MEMANG bukan tombol Stop biasa
     * (fungsi itu juga mengosongkan queue/currentQueueSlotIds/playbackStateStore + menyalakan
     * UndoableAction — pola "cancel/dismiss", bukan "stop"). Fungsi ini BEDA total: 0 menyentuh
     * queue/state tersimpan/UndoableAction sama sekali — murni jeda + kembali ke posisi awal,
     * lagu & antrean tetap utuh, siap diputar lagi dari 0 kapan saja (perilaku "Stop" klasik
     * pemutar musik). Sengaja pause()+seekTo(0) (BUKAN controller.stop() mentah): stop() Media3
     * memindahkan player ke STATE_IDLE yang mensyaratkan prepare() ulang sebelum play()
     * berikutnya — jalur lifecycle itu tidak diaudit batch ini, risiko regresi ke resume/play
     * lain lebih besar daripada manfaatnya untuk sekadar tombol Stop. */
    fun stopPlayback() {
        controller?.let {
            it.pause()
            it.seekTo(0L)
        }
    }

    fun next() = controller?.seekToNextMediaItem() ?: Unit
    fun previous() = controller?.seekToPrevious() ?: Unit
    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs) ?: Unit

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        controller?.let { c ->
            c.repeatMode = when (c.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
        // Simpan langsung (bukan nunggu tick periodik ~5s/onIsPlayingChanged) — kalau di-pause
        // saat user ganti speed, tick periodik itu tidak jalan sampai play lagi (Batch 317).
        persistPlaybackState(speedOverride = speed)
    }

    fun setVolume(volume: Float) {
        userTargetVolume = volume.coerceIn(0f, 1f)
        controller?.setVolume(userTargetVolume)
    }

    /** Shuffles the whole library and starts playing immediately — one tap from Home. */
    fun shuffleAll(allSongs: List<Song>) {
        if (allSongs.isEmpty()) return
        val shuffled = allSongs.shuffled()
        playQueue(shuffled, 0)
        controller?.shuffleModeEnabled = true
    }

    fun toggleFavorite(songId: Long) {
        favoritesStore.toggleFavorite(songId)
        _favoriteIds.value = loadFavoriteIds()
    }

    private fun loadFavoriteIds(): ImmutableSet<Long> =
        favoritesStore.getFavorites().mapNotNull { it.toLongOrNull() }.toPersistentSet()

    // Batch 507 (T2) — loop hitung mundur kosmetik yang sebelumnya duplikat di `init` dan
    // `setSleepTimer`. Isi loop identik dengan versi lama; hanya dipindah ke satu tempat.
    private fun startSleepTimerCountdown(endAt: Long) {
        sleepTimerJob = viewModelScope.launch(safeHandler) {
            while (true) {
                // Dihitung ulang dari endAt - now() tiap tick (bukan sekadar decrement lokal)
                // supaya angka yang ditampilkan tidak drift dari deadline sungguhan yang
                // dipegang Service, walau app sempat di-throttle di background.
                val remaining = endAt - System.currentTimeMillis()
                if (remaining <= 0) break
                _sleepTimerRemaining.value = remaining
                // Batch 668 (baterai) — angka mundur ini murni kosmetik; saat UI tak terlihat (layar mati, timer tidur
                // semalaman) tak ada yang membacanya, jadi tick 1 dtk dulu = bangun 1x/dtk sia-sia. Kini tidur
                // <=30 dtk (tak melewati endAt) dan dibangunkan [sleepCountdownWake] saat UI tampil lagi.
                val waitMs = if (uiVisible) 1000L else minOf(SLEEP_COUNTDOWN_HIDDEN_MS, remaining)
                withTimeoutOrNull(waitMs) { sleepCountdownWake.receive() }
            }
            _sleepTimerRemaining.value = null
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        val endAt = System.currentTimeMillis() + minutes * 60_000L
        _sleepTimerRemaining.value = minutes * 60_000L
        // Gap List #7 (Batch 109) — eksekusi NYATA (pause sungguhan saat waktu habis) sekarang
        // dijadwalkan di PlaybackService lewat custom SessionCommand (survive kalau ViewModel
        // ini di-clear/proses mati), bukan cuma coroutine ViewModel seperti sebelumnya. Loop di
        // bawah ini SEKARANG murni kosmetik — cuma menghitung mundur angka yang ditampilkan UI;
        // kalau loop ini hilang (ViewModel di-clear), timer TETAP akan berbunyi tepat waktu dari
        // sisi Service, cuma UI tidak lagi menampilkan angka mundurnya sampai ViewModel baru
        // dibuat ulang dan query ulang ke store.
        val args = Bundle().apply { putLong(PlaybackService.EXTRA_SLEEP_TIMER_END_AT, endAt) }
        controller?.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY), args)
        // controller == null di sini BUKAN kasus aman-diabaikan seperti toggle lain
        // (setSilenceSkipEnabled dkk membaca ulang store-nya sendiri di Service.onCreate) —
        // sleep timer adalah aksi sekali-jalan, bukan setting persisten yang di-load ulang.
        // Tapi secara praktis sleep timer cuma bisa dipicu dari UI Now Playing yang mensyaratkan
        // playback sudah berjalan, jadi MediaController.connect() sudah pasti selesai di titik
        // ini.
        startSleepTimerCountdown(endAt)
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemaining.value = null
        // -1L = sentinel batal (Bundle tidak bisa bawa Long? null) — lihat
        // PlaybackService.onCustomCommand(ACTION_SET_SLEEP_TIMER).
        val args = Bundle().apply { putLong(PlaybackService.EXTRA_SLEEP_TIMER_END_AT, -1L) }
        controller?.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY), args)
    }

    override fun onCleared() {
        // Batch 615 — UI berakhir: serahkan pencatatan putaran ke PlaybackService (pemutaran tanpa UI).
        PlayCountOwner.viewModelListening = false
        favoritesStore.unregisterOnChange(favoritesChangeListener)
        sleepTimerJob?.cancel()
        accentColorJob?.cancel()
        libraryRefreshJob?.cancel()
        libraryAutoRefreshJob?.cancel()
        libraryContentObserver?.let { runCatching { appContext.contentResolver.unregisterContentObserver(it) } }
        // Batch 491 — FIX: root cause of "EQ aktif cuma pas tab dibuka, pasca app-kill balik
        // flat/default", tepat gejala yang Batch 490 masih belum tuntas. equalizerController
        // sudah jadi shared per-process singleton sejak Batch 490 (EqualizerController.
        // getInstance()) — TAPI baris ini (sudah ada sejak sebelum 490) masih me-release()
        // instance SHARED itu tiap kali ViewModel ini dibuang, bukan cuma milik ViewModel
        // sendiri lagi. onCleared() terpanggil begitu Activity di-finish (bukan cuma
        // dikonfigurasi ulang) — termasuk skenario UMUM app di-swipe dari Recents SELAGI
        // PlaybackService/sesi audio TETAP hidup di background (lihat onTaskRemoved di
        // PlaybackService.kt: sesi dgn antrean/paused TIDAK ikut mati). Efek Equalizer asli
        // pun ikut lenyap dari sesi yang MASIH main itu, walau musik terus lanjut — flat sampai
        // ada re-attach (buka tab Equalizer manual = ensureEqualizerAttached(), ATAU kebetulan
        // ada onEvents lain yg refire callback). 0 dihapus sekadar dibiarkan tanpa pasangan:
        // release() yang benar (diikat ke akhir SESI, bukan akhir UI) sekarang di
        // PlaybackService.onDestroy() — lihat komentar di sana.
        audioVisualizerController.release()
        // Batch 78 — MediaController.releaseFuture() handles BOTH cases correctly: cancels the
        // future if the async connect() handshake hasn't resolved yet, or releases the resolved
        // controller if it has. `controller?.release()` alone only covered the second case.
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

}
