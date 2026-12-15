package com.rudi.audioplayer.util

import android.app.ActivityManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Batch 623 — "exclude from recent apps" DINAMIS supaya sesi pemutaran tak ikut terbunuh saat user tak sengaja
 * men-swipe kartu aplikasi.
 *
 * DASAR (fakta log perangkat, Infinix X6850 / Android 16, 9 Nov 17:57:31): `ApplicationExitInfo` alasan=OTHER
 * importance=FOREGROUND_SERVICE deskripsi=`[Swipe-up clean] manual_swipUpClean` = proses (yang sedang memutar, foreground
 * service) dibunuh OEM SEKETIKA saat kartu di-swipe. `onTaskRemoved` TIDAK sempat terpanggil dan tak ada kode aplikasi yang
 * bisa mencegat pembunuhan itu (batas arsitektur, lihat KDoc `FloatingBubbleService.onTaskRemoved`). Satu-satunya tuas dari
 * kode = tidak menyediakan kartu untuk di-swipe: task ditandai `excludeFromRecents` lewat `AppTask.setExcludeFromRecents`.
 *
 * Aturan: task dikecualikan dari Recents SELAMA sesi pemutaran aktif ([onPlaybackActive] true dari `onIsPlayingChanged`
 * PlaybackService) dan tetap dikecualikan [GRACE_MS] setelah jeda (jeda singkat/telepon tak membuka celah swipe). Setelah
 * itu — atau saat sesi berakhir ([onSessionEnded]) — kartu kembali normal, jadi aplikasi tak hilang dari Recents selamanya.
 * [reapply] dipanggil `MainActivity.onResume` supaya task BARU (dibuka dari launcher saat musik main) ikut status terkini.
 *
 * BATAS JUJUR: ini hanya menyembunyikan kartu. Tombol "hapus semua"/pembersih OEM, force-stop, atau daftar autostart/baterai
 * OEM di luar jangkauan kode. Selama tersembunyi, aplikasi dibuka lewat launcher/notifikasi/widget/bubble, bukan Recents.
 * Murni tuas sistem + pencatatan: tidak pernah melempar, tak mengubah pemutaran.
 *
 * Batch 770 — SAKLAR on/off (Pengaturan > Pemutaran, default AKTIF = perilaku di atas): nilai dibaca lewat [configure] (sumber dipasang
 * `AudioPlayerApplication`; util dilarang bergantung ke data). Mati = kartu Recents tak pernah disembunyikan dan yang sedang
 * disembunyikan dikembalikan SEKETIKA; nyala saat musik sedang main = disembunyikan SEKETIKA ([onEnabledChanged]).
 */
object RecentsGuard {
    private const val TAG = "RecentsGuard"
    private const val GRACE_MS = 10 * 60 * 1000L

    private val excluded = AtomicBoolean(false)
    private val playing = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val token = Any()

    // Batch 770 — sumber nilai saklar. Default `true` (perilaku Batch 623) sampai `AudioPlayerApplication` memasangnya.
    // Batch 778 — `AtomicReference` (bukan `var`): di `object`, `var` jadi field static yang ditulis metode instance (SpotBugs ST_WRITE).
    private val enabledSource = AtomicReference<(Context) -> Boolean>({ true })

    /** Dipasang SEKALI di `Application.onCreate` (sebelum Activity/Service mana pun): [source] membaca saklar Pengaturan. */
    fun configure(source: (Context) -> Boolean) {
        enabledSource.set(source)
    }

    // Galat membaca saklar tak boleh mengubah perilaku lama: anggap NYALA.
    private fun isEnabled(context: Context): Boolean = try {
        enabledSource.get().invoke(context)
    } catch (e: Exception) {
        AppLogger.e(TAG, "Gagal membaca saklar exclude-from-recents, dianggap nyala", e)
        true
    }

    /** Dipanggil dari `onIsPlayingChanged` (thread utama). `true` = mulai/lanjut memutar; `false` = jeda/berhenti. */
    fun onPlaybackActive(context: Context, active: Boolean) {
        val app = context.applicationContext
        playing.set(active)
        mainHandler.removeCallbacksAndMessages(token)
        when (RecentsPolicy.decide(isEnabled(app), active, excluded.get())) {
            RecentsAction.EXCLUDE -> update(app, true, "memutar", false)
            RecentsAction.RESTORE -> update(app, false, "saklar dimatikan", false)
            RecentsAction.GRACE ->
                mainHandler.postDelayed({ update(app, false, "jeda melewati batas tenggang", false) }, token, GRACE_MS)
            RecentsAction.NONE -> Unit
        }
    }

    /** Sesi pemutaran benar-benar berakhir (Service dihancurkan): kembalikan kartu Recents sekarang juga. */
    fun onSessionEnded(context: Context) {
        playing.set(false)
        mainHandler.removeCallbacksAndMessages(token)
        update(context.applicationContext, false, "sesi berakhir", true)
    }

    /** Task baru/dibuka ulang harus mengikuti status terkini (juga membersihkan tanda basi dari proses yang sudah mati). */
    fun reapply(context: Context) {
        val app = context.applicationContext
        applyToTasks(app, RecentsPolicy.effective(isEnabled(app), excluded.get()), "activity tampil")
    }

    /**
     * Batch 770 — saklar Pengaturan berubah (thread utama; nilai SUDAH tersimpan di store): berlaku LANGSUNG. Mati -> kartu kembali
     * sekarang juga dan tenggang dibatalkan; nyala saat musik sedang main -> kartu disembunyikan sekarang juga.
     */
    fun onEnabledChanged(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        mainHandler.removeCallbacksAndMessages(token)
        if (enabled) {
            if (playing.get()) update(app, true, "saklar dinyalakan saat memutar", true)
        } else {
            update(app, false, "saklar dimatikan", true)
        }
    }

    private fun update(context: Context, value: Boolean, reason: String, force: Boolean) {
        val changed = excluded.getAndSet(value) != value
        if (changed || force) applyToTasks(context, value, reason)
    }

    private fun applyToTasks(context: Context, value: Boolean, reason: String) {
        try {
            val manager = context.getSystemService(ActivityManager::class.java)
            val tasks = manager?.appTasks.orEmpty()
            for (task in tasks) task.setExcludeFromRecents(value)
            AppLogger.w(TAG, "Recents: excludeFromRecents=$value task=${tasks.size} alasan=$reason")
        } catch (e: Exception) {
            AppLogger.e(TAG, "Gagal set excludeFromRecents=$value alasan=$reason", e)
        }
    }
}

/** Aksi [RecentsGuard] pada perubahan status pemutaran. */
internal enum class RecentsAction { EXCLUDE, RESTORE, GRACE, NONE }

/** Keputusan murni [RecentsGuard] (diuji JVM tanpa Android): saklar mati selalu menang atas status pemutaran. */
internal object RecentsPolicy {
    fun decide(enabled: Boolean, playbackActive: Boolean, excluded: Boolean): RecentsAction = when {
        !enabled -> RecentsAction.RESTORE
        playbackActive -> RecentsAction.EXCLUDE
        excluded -> RecentsAction.GRACE
        else -> RecentsAction.NONE
    }

    /** Status yang diterapkan ke task saat Activity tampil: hanya bila saklar nyala. */
    fun effective(enabled: Boolean, excluded: Boolean): Boolean = enabled && excluded
}
