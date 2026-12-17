package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Batch 740 — (1) logika [DecorBudget.Governor] (murni) dan (2) PENJAGA ANGGARAN RENDER: pemindai sumber yang menggagalkan tes bila
 * pola yang terbukti membuat jank GPU (log v739: `terikat=GPU`, gpu p90 18-31 ms) muncul lagi di kode UI. Komentar dibuang dulu
 * sebelum dipindai. Menambah ornamen baru yang memang disengaja = perbarui daftar izin di bawah + catat alasan di PROJECT_STATE.md.
 */
class DecorBudgetTest {

    @Before
    @After
    fun resetBlokirDekorasi() = DecorBudget.resetBlock()

    /** Rentetan GPU-terikat sesudah penurunan yang gpu p90-nya TURUN jauh (penurunan efektif). */
    private fun effective(g: DecorBudget.Governor, nowMs: Long): Int? =
        g.onBurst(frames = 240, gpuBound = true, gpuP90Ms = 9f, miss60 = 1f, quiet = false, nowMs = nowMs)

    private fun heavy(g: DecorBudget.Governor, nowMs: Long, frames: Int = 240): Int? =
        g.onBurst(frames = frames, gpuBound = true, gpuP90Ms = 18f, miss60 = 1f, quiet = false, nowMs = nowMs)

    private fun calm(g: DecorBudget.Governor, nowMs: Long): Int? =
        g.onBurst(frames = 240, gpuBound = true, gpuP90Ms = 5f, miss60 = 0f, quiet = false, nowMs = nowMs)

    @Test
    fun `dua rentetan berat berturut turut menurunkan satu level`() {
        val g = DecorBudget.Governor()
        assertNull(heavy(g, 1_000_000L))
        assertEquals(DecorBudget.LITE, heavy(g, 1_006_000L))
        // Penurunan efektif (gpu p90 turun 18 -> 9 ms): level rendah dipertahankan.
        assertNull(effective(g, 1_012_000L))
        assertNull(effective(g, 1_018_000L))
        assertNull(heavy(g, 1_024_000L))
        assertEquals(DecorBudget.MINIMAL, heavy(g, 1_030_000L))
        assertNull(effective(g, 1_036_000L))
        assertNull(effective(g, 1_042_000L))
        assertNull(heavy(g, 1_048_000L)) // sudah di dasar
        assertNull(heavy(g, 1_054_000L))
        assertEquals(DecorBudget.MINIMAL, g.level)
    }

    @Test
    fun `pola log v739 gpu 18-31 ms miss 100 persen menurunkan dekorasi bila penurunan efektif`() {
        val g = DecorBudget.Governor()
        assertNull(g.onBurst(240, true, 18.0f, 1f, false, 2_000_000L))
        assertEquals(DecorBudget.LITE, g.onBurst(240, true, 18.4f, 1f, false, 2_006_000L))
        assertNull(g.onBurst(240, true, 11.0f, 1f, false, 2_012_000L)) // turun 18,2 -> 11,0/10,5 ms: efektif
        assertNull(g.onBurst(240, true, 10.5f, 1f, false, 2_018_000L))
        assertNull(g.onBurst(240, true, 19.0f, 1f, false, 2_024_000L))
        assertEquals(DecorBudget.MINIMAL, g.onBurst(240, true, 20.6f, 1f, false, 2_030_000L))
        assertEquals(DecorBudget.MINIMAL, g.level)
    }

    @Test
    fun `pola log v801 gpu tak turun walau dekorasi diturunkan - level dikembalikan dan penurunan diblokir`() {
        val g = DecorBudget.Governor()
        // 18/12 05:20 (X6850): gpu p90 12,2 -> 12,8 (turun ke ringan), lalu 12,6 / 12,9 sesudahnya (tak turun).
        assertNull(g.onBurst(240, true, 12.2f, 0.66f, false, 3_000_000L))
        assertEquals(DecorBudget.LITE, g.onBurst(137, true, 12.8f, 0.75f, false, 3_004_000L))
        assertFalse(g.lastChangeWasRevert)
        assertNull(g.onBurst(240, true, 12.6f, 0.99f, false, 3_010_000L))
        assertEquals(DecorBudget.FULL, g.onBurst(240, true, 12.9f, 1f, false, 3_027_000L))
        assertTrue(g.lastChangeWasRevert)
        assertTrue(DecorBudget.dropsBlocked(3_028_000L))
        // Rentetan berat berikutnya tak lagi menurunkan selama blokir.
        repeat(6) { assertNull(g.onBurst(240, true, 12.9f, 1f, false, 3_030_000L + it * 6_000L)) }
        assertEquals(DecorBudget.FULL, g.level)
        // Blokir tahan lintas Governor baru (FrameMonitor.start membuatnya tiap onResume).
        val g2 = DecorBudget.Governor()
        repeat(4) { assertNull(g2.onBurst(240, true, 14f, 1f, false, 3_100_000L + it * 6_000L)) }
        assertEquals(DecorBudget.FULL, g2.level)
        // Setelah blokir berakhir, percobaan baru diizinkan.
        val after = 3_027_000L + DecorBudget.INEFFECTIVE_BLOCK_MS + 1L
        assertFalse(DecorBudget.dropsBlocked(after))
        assertNull(g2.onBurst(240, true, 14f, 1f, false, after))
        assertEquals(DecorBudget.LITE, g2.onBurst(240, true, 14f, 1f, false, after + 6_000L))
    }

    @Test
    fun `penurunan efektif tidak dikembalikan dan tidak memblokir`() {
        val g = DecorBudget.Governor()
        heavy(g, 1_000_000L)
        assertEquals(DecorBudget.LITE, heavy(g, 1_006_000L))
        assertNull(effective(g, 1_012_000L))
        assertNull(effective(g, 1_018_000L))
        assertEquals(DecorBudget.LITE, g.level)
        assertFalse(g.lastChangeWasRevert)
        assertFalse(DecorBudget.dropsBlocked(1_019_000L))
    }

    @Test
    fun `rentetan bukan GPU-terikat tidak dihitung sebagai bukti verifikasi`() {
        val g = DecorBudget.Governor()
        heavy(g, 1_000_000L)
        assertEquals(DecorBudget.LITE, heavy(g, 1_006_000L))
        // Rentetan terikat UI/RENDER atau animasi ambient (gpuBound=false) tak boleh membatalkan penurunan.
        repeat(5) { assertNull(g.onBurst(240, false, 18f, 1f, false, 1_010_000L + it * 6_000L)) }
        assertEquals(DecorBudget.LITE, g.level)
        // Rentetan pendek / masa tenang pun tak dihitung.
        assertNull(g.onBurst(DecorBudget.MIN_FRAMES - 1, true, 18f, 1f, false, 1_050_000L))
        assertNull(g.onBurst(240, true, 18f, 1f, true, 1_056_000L))
        assertEquals(DecorBudget.LITE, g.level)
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
        // Batch 784 — auroraGlow tak lagi memakai transisi tak berhingga (Animatable + loop yang bisa dijeda lewat gerbang AmbientMotion),
        // jadi TactileDepth.kt dicabut dari daftar izin: pemakaian baru di sana = gagal.
        val allowed = mapOf(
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
    fun `penjaga - loop withFrameNanos hanya di latar kosmos dan animasi Phosphor dengan jeda minimal 33 ms`() {
        val loops = kotlinSources().filter { (_, t) -> Regex("while\\s*\\([^)]*\\)\\s*\\{[^}]*withFrameNanos").containsMatchIn(t) }
        // Batch 785 — + animasi Phosphor CRT (hanya Now Playing, lewat gerbang AmbientMotion).
        assertEquals(listOf("ui/theme/PhosphorCrtMotion.kt", "ui/theme/SpaceCosmos.kt"), loops.map { it.first }.sorted())
        val crt = loops.first { it.first == "ui/theme/PhosphorCrtMotion.kt" }.second
        val crtGaps = Regex("FRAME_GAP_MS\\s*=\\s*(\\d+)L").findAll(crt).map { it.groupValues[1].toLong() }.toList()
        assertTrue("Jeda antarframe Phosphor harus >= 33 ms, ditemukan $crtGaps", crtGaps.isNotEmpty() && crtGaps.all { it >= 33L })
        val cosmos = loops.first { it.first == "ui/theme/SpaceCosmos.kt" }.second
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

    // ---------------------------------------------------------------------------------------------------------------------------
    // Batch 784 — GERBANG ANIMASI AMBIENT: hidup hanya di Now Playing saat lagu diputar
    // ---------------------------------------------------------------------------------------------------------------------------

    @Test
    fun `gerbang animasi terbuka hanya saat Now Playing tampil dan lagu diputar`() {
        assertTrue(AmbientMotion.gateOpen(onNowPlaying = true, playing = true))
        assertFalse(AmbientMotion.gateOpen(onNowPlaying = true, playing = false))
        assertFalse(AmbientMotion.gateOpen(onNowPlaying = false, playing = true))
        assertFalse(AmbientMotion.gateOpen(onNowPlaying = false, playing = false))
    }

    @Test
    fun `level dekorasi hanya memperjarang frame, tidak membekukan`() {
        assertEquals(33L, AmbientMotion.frameGapMs(33L, DecorBudget.FULL))
        assertEquals(49L, AmbientMotion.frameGapMs(33L, DecorBudget.LITE))
        assertEquals(66L, AmbientMotion.frameGapMs(33L, DecorBudget.MINIMAL))
    }

    @Test
    fun `status gerbang mengikuti update reset dan level dekorasi`() {
        DecorBudget.apply(DecorBudget.FULL)
        AmbientMotion.reset()
        assertFalse(AmbientMotion.active)
        assertFalse(AmbientMotion.animating)
        AmbientMotion.update(onNowPlaying = true, playing = true)
        assertTrue(AmbientMotion.active)
        assertTrue(AmbientMotion.animating)
        DecorBudget.apply(DecorBudget.LITE)
        assertTrue("level LITE tak boleh membekukan animasi (Batch 786)", AmbientMotion.animating)
        DecorBudget.apply(DecorBudget.FULL)
        AmbientMotion.update(onNowPlaying = true, playing = false) // jeda
        assertFalse(AmbientMotion.animating)
        AmbientMotion.update(onNowPlaying = false, playing = true) // keluar dari Now Playing
        assertFalse(AmbientMotion.animating)
        AmbientMotion.update(onNowPlaying = true, playing = true)
        AmbientMotion.reset() // AppNavHost keluar dari komposisi (kunci layar)
        assertFalse(AmbientMotion.active)
    }

    @Test
    fun `penjaga - animasi ambient hanya lewat gerbang AmbientMotion`() {
        val sources = kotlinSources().toMap()
        val cosmos = sources.getValue("ui/theme/SpaceCosmos.kt")
        assertTrue("Latar kosmos harus menanyakan gerbang", cosmos.contains("AmbientMotion.animating"))
        assertFalse("Jam kosmos tak boleh hidup hanya karena level FULL", cosmos.contains("val animated = level == DecorBudget.FULL"))
        val depth = sources.getValue("ui/theme/TactileDepth.kt")
        assertTrue("auroraGlow harus menerima gerbang", depth.contains("fun Modifier.auroraGlow(animated: () -> Boolean"))
        assertTrue("Gerbang Aurora dibaca lewat snapshotFlow (tanpa rekomposisi)", depth.contains("snapshotFlow { gate() }"))
        assertFalse("Aurora tak boleh kembali ke transisi tak berhingga", depth.contains("rememberInfiniteTransition("))
        assertTrue("Animasi Phosphor CRT harus menanyakan gerbang", sources.getValue("ui/theme/PhosphorCrtMotion.kt").contains("AmbientMotion.animating"))
        val main = sources.getValue("MainActivity.kt")
        assertTrue("Root harus memasang gerbang ke Aurora", main.contains("auroraGlow(animated = { AmbientMotion.animating })"))
        assertTrue("AppNavHost harus menulis gerbang", main.contains("AmbientMotion.update(nowPlayingVisible, songPlaying)"))
        assertTrue("AppNavHost harus menutup gerbang saat keluar komposisi", main.contains("AmbientMotion.reset()"))
        assertTrue("Now Playing = route now_playing atau panel dua-panel", main.contains("currentRoute == \"now_playing\" || showTwoPane"))
    }

    @Test
    fun `penjaga - frame animasi ambient tak menurunkan level dekorasi`() {
        val monitor = kotlinSources().first { it.first == "util/FrameMonitor.kt" }.second
        assertTrue(monitor.contains("gpuBound = bound == \"GPU\" && !AmbientMotion.active"))
    }

    @Test
    fun `penjaga - hanya AppNavHost yang menulis gerbang animasi`() {
        val writers = kotlinSources().filter { (_, t) -> t.contains("AmbientMotion.update(") || t.contains("AmbientMotion.reset(") }.map { it.first }
        assertEquals(listOf("MainActivity.kt"), writers)
    }
}
