package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 792 — Now Playing digambar sebagai dua tekstur statis (latar + konten) supaya frame animasi ambient (Batch 785) tak menggambar ulang seluruh layar.
 */
class NowPlayingLayerTest {

    private fun source(): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }.firstOrNull { it.isDirectory }
            ?.let { File(it, "NowPlayingScreen.kt").readText() }

    @Test
    fun `lapisan layar penuh tanpa translasi, skala, atau alpha`() {
        val src = source()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val helper = src!!.substringAfter("private val ScreenLayerBlock")
        assertTrue(helper.contains("CompositingStrategy.Offscreen"))
        for (banned in listOf("translationX", "translationY", "scaleX", "scaleY", "alpha", "blur", "RenderEffect", "clip")) {
            assertFalse("lapisan layar tak boleh memakai $banned", helper.contains(banned))
        }
    }

    @Test
    fun `latar dipanggang satu lapisan, konten offscreen hanya untuk Phosphor`() {
        val src = source()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = src!!
        assertEquals("hanya konten", 1, Regex("""\.cachedScreenLayer\(\)(?!:)""").findAll(code).count())
        val backdrop = code.indexOf("BakedArtBackdrop(")
        val motion = code.indexOf("PhosphorCrtMotion(modifier = Modifier.fillMaxSize())")
        val contentLayer = code.indexOf("if (isCalmRetro) Modifier.cachedScreenLayer() else Modifier", motion)
        assertTrue("latar < gerak Phosphor < konten", backdrop in 0 until motion && motion < contentLayer)
    }
}
