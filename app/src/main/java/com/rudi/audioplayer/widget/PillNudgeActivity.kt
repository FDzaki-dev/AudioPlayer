package com.rudi.audioplayer.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.rudi.audioplayer.playback.PlaybackService
import com.rudi.audioplayer.util.AppLogger

/**
 * Batch 798 — pancingan pil Dynamic Bar (XOS). Log perangkat: pil tampil normal saat SONIX "ditinggalkan" selagi memutar, tetapi
 * dicabut ±2 dtk bila pemutaran dimulai langsung dari widget. Activity transparan ini meneruskan perintah putar ke service lalu
 * menutup diri setelah pemutaran sempat jalan, sehingga XOS melihat transisi keluar yang sama. Hanya dipakai tombol Putar widget
 * saat keadaan jeda (lihat [WidgetUpdater]); tanpa UI, task terpisah, tidak masuk Recents.
 */
class PillNudgeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val close = Runnable { finishAndRemoveTask() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            try {
                startForegroundService(
                    Intent(this, PlaybackService::class.java).setAction(WidgetUpdater.ACTION_TOGGLE_PLAY)
                )
            } catch (e: IllegalStateException) {
                AppLogger.e("PillNudge", "Gagal memulai service dari pancingan pil", e)
            }
        }
        handler.postDelayed(close, VISIBLE_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacks(close)
        super.onDestroy()
    }

    private companion object {
        /** Cukup untuk cold start service + mulai memutar (log: ±0,5 dtk); selama ini sentuhan tertahan. */
        const val VISIBLE_MS = 900L
    }
}
