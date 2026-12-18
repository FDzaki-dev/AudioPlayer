package com.rudi.audioplayer.playback

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 796 — sesi media harus terdaftar di service sejak dibuat, supaya musik yang dimulai dari widget (tanpa controller yang
 * bind) tetap memunculkan notifikasi media, yaitu pemicu pil Dynamic Bar.
 */
class MediaSessionRegistrationTest {

    private fun source(): String? =
        listOf("src/main/java/com/rudi/audioplayer/playback", "app/src/main/java/com/rudi/audioplayer/playback")
            .map { File(it) }.firstOrNull { it.isDirectory }
            ?.let { File(it, "PlaybackService.kt").readText() }

    private fun requireSource(): String {
        val src = source()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        return src!!
    }

    @Test
    fun `sesi didaftarkan sesudah penyedia notifikasi dipasang`() {
        val code = requireSource()
        val provider = code.indexOf("setMediaNotificationProvider(")
        val register = code.indexOf("mediaSession?.let { addSession(it) }")
        assertTrue("addSession harus ada dan sesudah setMediaNotificationProvider", provider in 0 until register)
    }

    @Test
    fun `permintaan non-foreground ditahan selama placeholder aktif`() {
        val body = requireSource().substringAfter("override fun onUpdateNotification(").substringBefore("override fun onStartCommand(")
        assertTrue(body.contains("coldStartNotificationActive || widgetPausedHandoffActive"))
        assertTrue(body.contains("if (placeholderActive && !startInForegroundRequired) return"))
        assertTrue(body.contains("super.onUpdateNotification(session, startInForegroundRequired)"))
    }

    /**
     * Batch 804 — lagu tanpa sampul tertanam: pemuat artwork notifikasi tak boleh lagi menggagalkan future (notifikasi/sesi media
     * tanpa gambar bertepatan dengan kapsul Dynamic Bar kosong di X6850), melainkan memberi gambar pengganti.
     */
    @Test
    fun `pemuat artwork memberi gambar pengganti saat sampul gagal dimuat`() {
        val body = requireSource().substringAfter("override fun loadBitmap(").substringBefore("override fun supportsMimeType(")
        assertTrue(body.contains("runCatching { fallbackArt }.getOrNull()"))
        assertTrue(body.contains("if (art != null) completer.set(art) else completer.setException(e)"))
        assertTrue("kegagalan tetap dicatat", body.contains("ArtFailureLog.logFailure("))
        val cls = requireSource().substringAfter("private class SongArtBitmapLoader(")
        assertTrue(cls.contains("val fallbackArt: android.graphics.Bitmap by lazy"))
        assertTrue(cls.contains("R.drawable.ic_music_note"))
    }
}
