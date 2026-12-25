package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 808 — penjaga sumber hasil audit recomposition (tahap 1): nilai animasi tak boleh dibaca di FASE KOMPOSISI pada komponen
 * yang dipakai luas; harus lewat blok fase layer/gambar (`graphicsLayer { }`, `drawBehind { }`).
 */
class RecompositionGuardTest {

    private fun read(name: String): String? =
        listOf("src/main/java/com/rudi/audioplayer/ui", "app/src/main/java/com/rudi/audioplayer/ui")
            .map { File(it) }.firstOrNull { it.isDirectory }?.let { File(it, name).readText() }

    private fun codeOnly(src: String): String =
        src.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { it.substringBefore("//") }

    @Test
    fun `bouncyPress membaca skala animasi di blok graphicsLayer, bukan di komposisi`() {
        val src = read("Utils.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = codeOnly(src!!)
        val body = code.substring(code.indexOf("fun Modifier.bouncyPress("), code.indexOf("enum class", code.indexOf("fun Modifier.bouncyPress(")).let { if (it == -1) code.length else it })
        assertTrue(body.contains("this.graphicsLayer {"))
        assertTrue(body.contains("scaleX = scale") && body.contains("scaleY = scale"))
        assertFalse("`Modifier.scale(nilai)` membaca animasi di komposisi", Regex("""this\.scale\(""").containsMatchIn(body))
        assertFalse(code.contains("import androidx.compose.ui.draw.scale"))
    }

    @Test
    fun `kerangka shimmer membaca translasi di drawBehind dan satu transisi per baris`() {
        val src = read("SharedComponents.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = codeOnly(src!!)
        val modifier = code.substring(code.indexOf("private fun Modifier.shimmerBackground("), code.indexOf("private fun ShimmerRow()"))
        assertTrue(modifier.contains("drawBehind {"))
        assertTrue("nilai dibaca DI DALAM blok gambar", modifier.indexOf("drawBehind {") < modifier.indexOf("translate.value"))
        val row = code.substring(code.indexOf("private fun ShimmerRow()"), code.indexOf("internal fun ShimmerList()"))
        assertFalse("ShimmerRow tak boleh lagi memakai ShimmerBrush() (baca di komposisi)", row.contains("ShimmerBrush()"))
        assertEquals("satu transisi per baris", 1, Regex("""rememberShimmerTranslate\(\)""").findAll(row).count())
        assertEquals(3, Regex("""\.shimmerBackground\(translate, colors\)""").findAll(row).count())
        assertFalse(row.contains(".background(brush)"))
    }

    @Test
    fun `kerangka Beranda memakai isian shimmer fase gambar`() {
        val src = read("HomeScreen.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = codeOnly(src!!)
        assertTrue(code.contains("rememberShimmerFill()"))
        assertFalse("ShimmerBrush() membaca animasi di komposisi", code.contains("ShimmerBrush("))
    }

    @Test
    fun `setiap daftar Pustaka memberi contentType`() {
        val src = read("LibraryLists.kt")
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", src != null)
        val code = codeOnly(src!!)
        assertTrue(Regex("contentType = ").findAll(code).count() >= 4)
    }
}
