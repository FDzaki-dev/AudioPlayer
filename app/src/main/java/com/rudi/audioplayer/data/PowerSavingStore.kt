package com.rudi.audioplayer.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Batch 673 — saklar uji dua penghemat daya pemutaran (Pengaturan Putar > Hemat Daya), default ON, agar tiap perbaikan bisa
 * dimatikan tanpa kompilasi ulang saat debugging regresi:
 *  - Scheduling Dinamis (Batch 671/672): flag `ExoPlayer.Builder`, dibaca saat player dibangun -> berlaku setelah app dimulai ulang.
 *  - Audio Offload (Batch 672): berlaku LIVE; PlaybackService memantau [registerOnChange] lalu memanggil ulang applyAudioOffload.
 *  - Refresh Rate Tinggi (Batch 735, default ON): berlaku LIVE; MainActivity memantau [registerOnChange] lalu memanggil ulang
 *    util/HighRefreshMode (minta mode layar tertinggi selama Activity tampil).
 */
class PowerSavingStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDynamicScheduling(): Boolean = prefs.getBoolean(KEY_DYNAMIC_SCHEDULING, true)

    fun setDynamicScheduling(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_SCHEDULING, enabled).apply()
    }

    /**
     * Batch 713 — saklar Ducking Fokus Audio (Batch 715: default AKTIF; log v713/v714 = pengguna tak pernah menyalakannya sehingga 4 jeda
     * Shopee lagi tetap lewat ExoPlayer; matikan di Pengaturan Putar bila bermasalah; sejak Batch 714 berlaku LIVE lewat [registerOnChange]): fokus audio sementara yang
     * direbut aplikasi lain -> volume diturunkan alih-alih dijeda (lihat playback/AudioFocusDucking.kt). Bukan penghemat daya; ditaruh
     * di sini karena store saklar uji pemutaran ini sudah dipakai PlaybackService dan dialog Pengaturan Putar.
     */
    fun isDuckOnTransientFocus(): Boolean = prefs.getBoolean(KEY_DUCK_ON_TRANSIENT_FOCUS, true)

    fun setDuckOnTransientFocus(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DUCK_ON_TRANSIENT_FOCUS, enabled).apply()
    }

    /**
     * Batch 735 — transisi/gulir terasa terkunci 60 Hz karena ROM hanya menaikkan layar ke 120 Hz saat disentuh: selama Activity
     * tampil, jendela meminta mode layar refresh rate tertinggi (lihat util/HighRefreshMode.kt). Matikan bila baterai terasa boros.
     */
    fun isHighRefresh(): Boolean = prefs.getBoolean(KEY_HIGH_REFRESH, true)

    fun setHighRefresh(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_REFRESH, enabled).apply()
    }

    /**
     * Batch 770 — saklar "Sembunyikan dari Recents saat memutar" (default AKTIF = perilaku Batch 623, tak ada regresi): task
     * dikecualikan dari daftar aplikasi terbaru selama memutar + 10 menit setelah jeda (lihat util/RecentsGuard.kt). Berlaku LIVE:
     * layar Pengaturan memanggil `RecentsGuard.onEnabledChanged`; `RecentsGuard` membaca nilainya lewat sumber yang dipasang
     * `AudioPlayerApplication` (util dilarang bergantung ke data, ArchUnit).
     */
    fun isExcludeFromRecents(): Boolean = prefs.getBoolean(KEY_EXCLUDE_FROM_RECENTS, true)

    fun setExcludeFromRecents(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EXCLUDE_FROM_RECENTS, enabled).apply()
    }

    fun isAudioOffload(): Boolean = prefs.getBoolean(KEY_AUDIO_OFFLOAD, true)

    fun setAudioOffload(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUDIO_OFFLOAD, enabled).apply()
    }

    /** SharedPreferences hanya menyimpan pendengar secara LEMAH: penelepon wajib memegang referensi kuat [listener]. */
    fun registerOnChange(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterOnChange(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "power_saving"
        private const val KEY_DYNAMIC_SCHEDULING = "dynamic_scheduling"
        const val KEY_AUDIO_OFFLOAD = "audio_offload"
        const val KEY_DUCK_ON_TRANSIENT_FOCUS = "duck_on_transient_focus"
        const val KEY_HIGH_REFRESH = "high_refresh"
        private const val KEY_EXCLUDE_FROM_RECENTS = "exclude_from_recents"
    }
}
