package com.rudi.audioplayer.ui

import androidx.compose.ui.layout.ContentScale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 790 — latar `AlbumArt` hanya untuk sampul yang belum tampil (anggaran GPU: tanpa overdraw latar opak di bawah sampul opak).
 */
class AlbumArtBackdropTest {

    @Test
    fun `hanya skala yang memenuhi kotak yang boleh melepas latar`() {
        assertTrue(AlbumArtBackdrop.coversBox(ContentScale.Crop))
        assertTrue(AlbumArtBackdrop.coversBox(ContentScale.FillBounds))
        assertFalse("Fit menyisakan ruang kosong yang butuh latar", AlbumArtBackdrop.coversBox(ContentScale.Fit))
        assertFalse(AlbumArtBackdrop.coversBox(ContentScale.Inside))
        assertFalse(AlbumArtBackdrop.coversBox(ContentScale.None))
    }

    @Test
    fun `latar digambar saat memuat, gagal, atau sampul tak memenuhi kotak`() {
        assertTrue("memuat/gagal: latar + placeholder", AlbumArtBackdrop.needsBackdrop(imageReady = false, coversBox = true))
        assertTrue("sampul Fit: latar tetap", AlbumArtBackdrop.needsBackdrop(imageReady = true, coversBox = false))
        assertTrue(AlbumArtBackdrop.needsBackdrop(imageReady = false, coversBox = false))
        assertFalse("sampul Crop sudah tampil: tanpa latar", AlbumArtBackdrop.needsBackdrop(imageReady = true, coversBox = true))
    }

    @Test
    fun `penjaga sumber - latar dibaca di fase gambar dan bukan lagi background opak permanen`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir, "Utils.kt").readText()
        val art = src.substringAfter("fun AlbumArt(").substringBefore("internal object AlbumArtBackdrop")
        assertFalse("latar permanen di bawah sampul tak boleh kembali", art.contains("modifier.background("))
        assertTrue(art.contains("drawBehind"))
        assertTrue(art.contains("AlbumArtBackdrop.needsBackdrop(imageReady.value, coversBox)"))
        assertTrue("status sampul diperbarui dari onState", art.contains("imageReady.value = state is AsyncImagePainter.State.Success"))
        assertTrue("placeholder tetap untuk gagal/tanpa sampul", art.contains("AlbumArtPlaceholder()"))
    }
}
