package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Batch 740 — (1) logika [DecorBudget.Governor] (murni) dan (2) PENJAGA ANGGARAN RENDER: pemindai sumber yang menggagalkan tes bila
 * pola yang terbukti membuat jank GPU (log v739: `terikat=GPU`, gpu p90 18-31 ms) muncul lagi di kode UI. Komentar dibuang dulu
 * sebelum dipindai. Menambah ornamen baru yang memang disengaja = perbarui daftar izin di bawah + catat alasan di PROJECT_STATE.md.
 */
class DecorBudgetTest {

    private fun heavy(g: DecorBudget.Governor, nowMs: Long, frames: Int = 240): Int? =
        g.onBurst(frames = frames, gpuBound = true, gpuP90Ms = 18f, miss60 = 1f, quiet = false, nowMs = nowMs)

    private fun calm(g: DecorBudget.Governor, nowMs: Long): Int? =
        g.onBurst(frames = 240, gpuBound = true, gpuP90Ms = 5f, miss60 = 0f, quiet = false, nowMs = nowMs)

    @Test
    fun `dua rentetan berat berturut turut menurunkan satu level`() {
        val g = DecorBudget.Governor()
        assertNull(heavy(g, 1_000_000L))
        assertEquals(DecorBudget.LITE, heavy(g, 1_006_000L))
        assertNull(heavy(g, 1_012_000L))
        assertEquals(DecorBudget.MINIMAL, heavy(g, 1_018_000L))
        assertNull(heavy(g, 1_024_000L)) // sudah di dasar
        assertNull(heavy(g, 1_030_000L))
    }

    @Test
    fun `pola log v739 gpu 18-31 ms miss 100 persen menurunkan dekorasi`() {
        val g = DecorBudget.Governor()
        val windows = listOf(18.0f to 1f, 18.4f to 1f, 19.0f to 1f, 20.6f to 1f)
        var changed = 0
        windows.forEachIndexed { i, (gpu, miss) ->
            if (g.onBurst(240, true, gpu, miss, false, 2_000_000L + i * 6_000L) != null) changed++
        }
        assertEquals(2, changed)
        assertEquals(DecorBudget.MINIMAL, g.level)
    }

    @Test
    fun `masa tenang dan rentetan pendek tidak dihitung`() {
        val g = DecorBudget.Governor()
        repeat(6) {
            assertNull(g.onBurst(240, true, 30f, 1f, true, 1_000_000L + it))
            assertNull(g.onBurst(DecorBudget.MIN_FRAMES - 1, true, 30f, 1f, false, 1_000_000L + it))
        }
        assertEquals(DecorBudget.FULL, g.level)
    }

    @Test
    fun `terikat UI atau RENDER tidak menurunkan dekorasi`() {
        val g = DecorBudget.Governor()
        repeat(6) { assertNull(g.onBurst(240, false, 18f, 1f, false, 1_000_000L + it * 6_000L)) }
        assertEquals(DecorBudget.FULL, g.level)
    }

    @Test
    fun `rentetan campuran memutus rangkaian berat`() {
        val g = DecorBudget.Governor()
        assertNull(heavy(g, 1_000_000L))
        assertNull(g.onBurst(240, true, 10f, 0.10f, false, 1_006_000L)) // sedang: ulang hitung
        assertNull(heavy(g, 1_012_000L))
        assertEquals(DecorBudget.FULL, g.level)
    }

    @Test
    fun `pulih lambat butuh delapan rentetan tenang dan jeda dua menit`() {
        val g = DecorBudget.Governor()
        heavy(g, 1_000_000L)
        assertEquals(DecorBudget.LITE, heavy(g, 1_006_000L))
        // 8 tenang tetapi baru 48 dtk sejak turun: belum pulih.
        repeat(8) { assertNull(calm(g, 1_010_000L + it * 6_000L)) }
        assertEquals(DecorBudget.LITE, g.level)
        // Rangkaian tenang berlanjut melewati 120 dtk sejak perubahan terakhir: naik SATU langkah.
        val up = (0 until 20).firstNotNullOfOrNull { calm(g, 1_060_000L + it * 6_000L) }
        assertEquals(DecorBudget.FULL, up)
    }

    @Test
    fun `apply menjepit level dan label sesuai`() {
        DecorBudget.apply(99)
        assertEquals(DecorBudget.MINIMAL, DecorBudget.level)
        DecorBudget.apply(-3)
        assertEquals(DecorBudget.FULL, DecorBudget.level)
        assertEquals("penuh", DecorBudget.label(DecorBudget.FULL))
        assertEquals("ringan", DecorBudget.label(DecorBudget.LITE))
        assertEquals("minimal", DecorBudget.label(DecorBudget.MINIMAL))
        DecorBudget.apply(DecorBudget.FULL)
    }

    // ---------------------------------------------------------------------------------------------------------------------------
    // PENJAGA ANGGARAN RENDER (pemindai sumber)
    // ---------------------------------------------------------------------------------------------------------------------------

    private fun sourceRoot(): File? =
        listOf("src/main/java/com/rudi/audioplayer", "app/src/main/java/com/rudi/audioplayer").map { File(it) }.firstOrNull { it.isDirectory }

    private fun stripComments(text: String): String =
        text.replace(Regex("/\\*[\\s\\S]*?\\*/"), "").lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }

    private fun kotlinSources(): List<Pair<String, String>> {
        val root = sourceRoot()
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", root != null)
        return root!!.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).path.replace('\\', '/') to stripComments(it.readText()) }
            .toList()
    }

    private fun countIn(text: String, needle: String): Int = text.windowed(needle.length).count { it == needle }

    @Test
    fun `penjaga - tanpa blur RenderEffect di kode UI`() {
        val offenders = kotlinSources().filter { (_, t) ->
            Regex("\\.blur\\(").containsMatchIn(t) || t.contains("RenderEffect") ||
                t.contains("import androidx.compose.ui.draw.blur") || t.contains("BlurEffect(")
        }.map { it.first }
        assertTrue(
            "Blur RenderEffect (dirender ulang tiap frame, terikat-GPU di Mali) terdeteksi di: $offenders. " +
                "Pakai bitmap kecil ber-cache / gradien radial (lihat SoftArtBackdrop, AlbumArtHero glow).",
            offenders.isEmpty()
        )
    }

    @Test
    fun `penjaga - animasi tak berhingga hanya di berkas yang diizinkan`() {
        // berkas -> jumlah pemakaian yang diizinkan (rememberInfiniteTransition( + infiniteRepeatable().
        val allowed = mapOf(
            "ui/theme/TactileDepth.kt" to 2, // auroraGlow (tema Aurora, 20 dtk/siklus)
            "ui/SharedComponents.kt" to 2 // shimmer placeholder
        )
        val offenders = kotlinSources().mapNotNull { (path, t) ->
            val n = countIn(t, "rememberInfiniteTransition(") + countIn(t, "infiniteRepeatable(")
            if (n > (allowed[path] ?: 0)) "$path ($n > ${allowed[path] ?: 0})" else null
        }
        assertTrue(
            "Animasi tak berhingga baru membangunkan frame tiap vsync = jendela digambar ulang terus (GPU). " +
                "Bila memang perlu, batasi jam (<=10 fps), taruh di lapisan sendiri, dan tambahkan ke daftar izin: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun `penjaga - loop withFrameNanos hanya di latar kosmos dengan jeda minimal 33 ms`() {
        val loops = kotlinSources().filter { (_, t) -> Regex("while\\s*\\([^)]*\\)\\s*\\{[^}]*withFrameNanos").containsMatchIn(t) }
        assertEquals(listOf("ui/theme/SpaceCosmos.kt"), loops.map { it.first })
        val cosmos = loops.single().second
        val gaps = Regex("(?:IDLE|METEOR)_GAP_MS\\s*=\\s*(\\d+)L").findAll(
            // konstanta ada di berkas asli; stripComments tak menyentuhnya.
            cosmos
        ).map { it.groupValues[1].toLong() }.toList()
        assertTrue("Jeda antarframe kosmos harus >= 33 ms (maks 30 fps), ditemukan $gaps", gaps.isNotEmpty() && gaps.all { it >= 33L })
    }

    @Test
    fun `penjaga - latar kosmos statis di lapisan perangkat keras dan tanpa waktu`() {
        val cosmos = kotlinSources().first { it.first == "ui/theme/SpaceCosmos.kt" }.second
        assertTrue("Lapisan statis kosmos harus CompositingStrategy.Offscreen", cosmos.contains("CompositingStrategy.Offscreen"))
        assertTrue("drawNebula/drawPlanet tak boleh menerima waktu (menggambar ulang gradien layar penuh tiap frame)",
            cosmos.contains("fun DrawScope.drawNebula()") && cosmos.contains("fun DrawScope.drawPlanet()"))
    }

    @Test
    fun `penjaga - anggaran dekorasi terhubung ke pengukur frame`() {
        val sources = kotlinSources().toMap()
        assertTrue("FrameMonitor harus mengumpan DecorBudget.Governor", sources.getValue("util/FrameMonitor.kt").contains("DecorBudget.Governor"))
        assertTrue("SpaceCosmos harus membaca DecorBudget.level", sources.getValue("ui/theme/SpaceCosmos.kt").contains("DecorBudget.level"))
    }
}
