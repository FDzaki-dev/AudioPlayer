package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogTriageTest {

    private fun line(
        time: String = "12-10 06:00:00.000",
        pid: Int = 100,
        tid: Int = 100,
        level: Char = 'I',
        tag: String = "Tag",
        msg: String = "pesan"
    ) = "$time  ${pid.toString().padStart(5)}  ${tid.toString().padStart(5)} $level ${tag.padEnd(8)}: $msg"

    private fun collect(lines: List<String>, tailLimit: Int = 1_000, source: LogTriage.Source = LogTriage.Source(0)): LogTriage.Result {
        val c = LogTriage.Collector(tailLimit, DebugLogFormat::isNoiseEntry, currentPid = 200)
        lines.forEach(c::accept)
        return c.finish(source)
    }

    // --- parse ---------------------------------------------------------------------------------

    @Test
    fun `parse threadtime memisahkan tag berpadding dan pesan`() {
        val e = LogTriage.parse("12-10 06:04:11.123  1234  1250 W chatty  : uid=10234 identical 5 lines")
        assertNotNull(e)
        assertEquals("12-10 06:04:11.123", e!!.time)
        assertEquals(1234, e.pid)
        assertEquals(1250, e.tid)
        assertEquals(LogTriage.Level.WARN, e.level)
        assertEquals("chatty", e.tag)
        assertEquals("uid=10234 identical 5 lines", e.message)
    }

    @Test
    fun `parse mempertahankan tab stack trace dan pesan kosong`() {
        val trace = LogTriage.parse("12-10 06:04:11.123  1234  1234 E AndroidRuntime: \tat a.b.C.d(C.java:1)")
        assertEquals("\tat a.b.C.d(C.java:1)", trace!!.message)
        val empty = LogTriage.parse("12-10 06:04:11.123  1234  1234 D Tag     :")
        assertEquals("Tag", empty!!.tag)
        assertEquals("", empty.message)
    }

    @Test
    fun `parse menolak baris bukan threadtime`() {
        assertNull(LogTriage.parse("--------- beginning of main"))
        assertNull(LogTriage.parse("logcat: Unable to open log device"))
        assertNull(LogTriage.parse("11-06 14:22:02.123 D/AudioEffect( 1234): format lama"))
    }

    @Test
    fun `selisih waktu dan lintas pergantian tahun`() {
        assertEquals(8L * 3_600_000 + 34L * 60_000, LogTriage.elapsedMillis("12-09 21:30:00.000", "12-10 06:04:00.000"))
        assertEquals(1_000L, LogTriage.elapsedMillis("12-31 23:59:59.500", "01-01 00:00:00.500"))
        assertNull(LogTriage.elapsedMillis("xx", "yy"))
    }

    // --- derau, lipat, ekor -----------------------------------------------------------------------

    @Test
    fun `derau dibuang tetapi tetap dihitung dan cakupan waktu memakai semua baris`() {
        val r = collect(
            listOf(
                line(time = "12-10 06:00:00.000", tag = "AudioEffect", msg = "command() cmdCode = 65536"),
                line(time = "12-10 06:00:01.000", tag = "DecorView", msg = "onWindowFocusChanged"),
                line(time = "12-10 06:00:02.000", tag = "Player", msg = "putar")
            )
        )
        assertEquals(3, r.stats.parsed)
        assertEquals(2, r.stats.noise)
        assertEquals(listOf(line(time = "12-10 06:00:02.000", tag = "Player", msg = "putar")), r.tail)
        assertEquals("12-10 06:00:00.000", r.stats.firstTime)
        assertEquals("12-10 06:00:02.000", r.stats.lastTime)
    }

    @Test
    fun `setParameter AudioEffect bukan derau`() {
        val e = LogTriage.parse(line(tag = "AudioEffect", level = 'W', msg = "setParameter(): param 3"))!!
        assertFalse(DebugLogFormat.isNoiseEntry(e))
        assertTrue(DebugLogFormat.isNoise(line(tag = "AudioEffect", msg = "getParameter: param: 1, param2: 2")))
        assertFalse(DebugLogFormat.isNoise("baris tanpa timestamp logcat"))
    }

    @Test
    fun `baris identik beruntun dilipat dengan penanda jumlah dan waktu terakhir`() {
        val r = collect(
            listOf(
                line(time = "12-10 06:00:00.100", msg = "sama"),
                line(time = "12-10 06:00:00.200", msg = "sama"),
                line(time = "12-10 06:00:00.300", msg = "sama"),
                line(time = "12-10 06:00:00.400", msg = "beda")
            )
        )
        assertEquals(3, r.tail.size)
        assertTrue(r.tail[1].startsWith(LogTriage.FOLD_MARK))
        assertTrue(r.tail[1].contains("2× lagi"))
        assertTrue(r.tail[1].contains("12-10 06:00:00.300"))
        assertEquals(2, r.stats.folded)
    }

    @Test
    fun `lipatan tidak mengurangi hitungan temuan`() {
        val r = collect(List(5) { line(time = "12-10 06:00:0$it.000", level = 'E', tag = "Eq", msg = "gagal") })
        assertEquals(5, r.findings.single().count)
        assertEquals(4, r.stats.folded)
    }

    @Test
    fun `ekor dibatasi dan W E F yang terbuang disimpan terpisah`() {
        val lines = listOf(
            line(msg = "a", level = 'I'),
            line(msg = "b", level = 'E'),
            line(msg = "c", level = 'I'),
            line(msg = "d", level = 'I'),
            line(msg = "e", level = 'I')
        )
        val r = collect(lines, tailLimit = 3)
        assertEquals(lines.takeLast(3), r.tail)
        assertEquals(2, r.stats.tailDropped)
        assertEquals(listOf(lines[1]), r.older)
    }

    @Test
    fun `pemisah buffer dan galat logcat tidak merusak penghitungan`() {
        val r = collect(listOf("--------- beginning of main", line(msg = "x"), "logcat: error aneh", ""))
        assertEquals(1, r.stats.unparsed)
        assertEquals(1, r.stats.parsed)
        assertEquals(3, r.tail.size)
    }

    // --- sesi & status -----------------------------------------------------------------------------

    @Test
    fun `sesi per pid menandai proses saat ekspor`() {
        val r = collect(
            listOf(
                line(time = "12-09 21:00:00.000", pid = 100),
                line(time = "12-09 21:10:00.000", pid = 100, level = 'E', tag = "X", msg = "boom"),
                line(time = "12-10 06:00:00.000", pid = 200)
            )
        )
        assertEquals(listOf(100, 200), r.stats.sessions.map { it.pid })
        assertEquals(1, r.stats.sessions[0].error)
        assertFalse(r.stats.sessions[0].current)
        assertTrue(r.stats.sessions[1].current)
    }

    @Test
    fun `status mengikuti temuan terberat`() {
        assertEquals(LogTriage.Status.OK, collect(listOf(line(level = 'W', tag = "A", msg = "x"))).status)
        assertEquals(LogTriage.Status.ATTENTION, collect(listOf(line(level = 'E', tag = "A", msg = "x"))).status)
        assertEquals(LogTriage.Status.CRITICAL, collect(listOf(line(level = 'F', tag = "A", msg = "x"))).status)
        assertEquals(LogTriage.Status.EMPTY, collect(emptyList()).status)
        assertEquals(LogTriage.Status.UNREADABLE, collect(emptyList(), source = LogTriage.Source(error = "IOException")).status)
    }

    // --- temuan -------------------------------------------------------------------------------------

    @Test
    fun `crash FATAL EXCEPTION menjadi temuan kritis dan stack trace tidak menjadi temuan generik`() {
        val t = "12-10 05:12:44.331"
        val r = collect(
            listOf(
                line(time = "12-10 05:12:44.000", msg = "sebelum"),
                line(time = t, tid = 7, level = 'E', tag = "AndroidRuntime", msg = "FATAL EXCEPTION: main"),
                line(time = t, tid = 7, level = 'E', tag = "AndroidRuntime", msg = "Process: com.rudi.audioplayer, PID: 100"),
                line(time = t, tid = 7, level = 'E', tag = "AndroidRuntime", msg = "java.lang.IllegalStateException: boom"),
                line(time = t, tid = 7, level = 'E', tag = "AndroidRuntime", msg = "\tat a.b.C.d(C.java:1)"),
                line(time = "12-10 05:12:45.000", msg = "sesudah")
            )
        )
        val crash = r.findings.single()
        assertEquals("crash", crash.id)
        assertEquals(LogTriage.Severity.CRITICAL, crash.severity)
        assertEquals(1, crash.count)
        assertEquals(t, crash.firstTime)
        assertEquals(7, crash.tid)
        assertEquals(1, r.stats.occurrences[LogTriage.Severity.CRITICAL])
        assertEquals(0, r.stats.occurrences[LogTriage.Severity.ERROR])
        assertEquals(LogTriage.Status.CRITICAL, r.status)
        assertTrue(crash.excerpt.first().contains("sebelum"))
        assertTrue(crash.excerpt.any { it.contains("IllegalStateException") })
        assertTrue(crash.excerpt.last().contains("sesudah"))
    }

    @Test
    fun `dua crash berbeda menjadi dua temuan`() {
        val r = collect(
            listOf(
                line(time = "12-10 05:00:00.000", level = 'E', tag = "AndroidRuntime", msg = "FATAL EXCEPTION: main"),
                line(time = "12-10 05:30:00.000", level = 'E', tag = "AndroidRuntime", msg = "FATAL EXCEPTION: main")
            )
        )
        assertEquals(2, r.findings.count { it.id == "crash" })
    }

    @Test
    fun `jank Choreographer mengambil nilai maksimum`() {
        val r = collect(
            listOf(
                line(tag = "Choreographer", msg = "Skipped 33 frames!  The application may be doing too much work on its main thread."),
                line(time = "12-10 06:01:00.000", tag = "Choreographer", msg = "Skipped 44 frames!  The application may be doing too much work on its main thread."),
                line(time = "12-10 06:02:00.000", tag = "Choreographer", msg = "Skipped 31 frames!  The application may be doing too much work on its main thread.")
            )
        )
        val f = r.findings.single()
        assertEquals("frames", f.id)
        assertEquals(3, f.count)
        assertEquals(44L, f.metricMax)
        assertEquals("frame", f.metricUnit)
        assertEquals(LogTriage.Status.OK, r.status)
    }

    @Test
    fun `temuan generik digabung walau angka berbeda`() {
        val r = collect(
            listOf(
                line(time = "12-10 06:00:01.000", level = 'E', tag = "Widget", msg = "Gagal muat artwork id 282279 ukuran 0x1f"),
                line(time = "12-10 06:00:02.000", level = 'E', tag = "Widget", msg = "Gagal muat artwork id 99 ukuran 0x2a")
            )
        )
        val f = r.findings.single()
        assertEquals(2, f.count)
        assertEquals("12-10 06:00:01.000", f.firstTime)
        assertEquals("12-10 06:00:02.000", f.lastTime)
        assertEquals("generic", f.id)
    }

    @Test
    fun `info dan debug tidak pernah menjadi temuan`() {
        assertTrue(collect(listOf(line(level = 'I', msg = "ok"), line(level = 'D', msg = "ok2"))).findings.isEmpty())
    }

    @Test
    fun `OutOfMemoryError di baris lanjutan tetap tercatat sekali`() {
        val t = "12-10 06:00:00.500"
        val r = collect(
            listOf(
                line(time = t, level = 'E', tag = "Art", msg = "Gagal decode"),
                line(time = t, level = 'E', tag = "Art", msg = "java.lang.OutOfMemoryError: Failed to allocate"),
                line(time = t, level = 'E', tag = "Art", msg = "Caused by: java.lang.OutOfMemoryError: Failed to allocate")
            )
        )
        assertEquals(1, r.findings.single { it.id == "oom" }.count)
        assertEquals(1, r.findings.count { it.id == "generic" })
    }

    @Test
    fun `temuan terurut dari terberat lalu jumlah terbanyak`() {
        val r = collect(
            listOf(
                line(time = "12-10 06:00:01.000", level = 'W', tag = "A", msg = "w"),
                line(time = "12-10 06:00:02.000", level = 'E', tag = "B", msg = "e"),
                line(time = "12-10 06:00:03.000", level = 'F', tag = "C", msg = "f")
            )
        )
        assertEquals(
            listOf(LogTriage.Severity.CRITICAL, LogTriage.Severity.ERROR, LogTriage.Severity.WARN),
            r.findings.map { it.severity }
        )
    }

    @Test
    fun `cuplikan konteks memuat baris sebelum dan sesudah`() {
        val lines = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j").mapIndexed { i, m ->
            line(time = "12-10 06:00:0$i.000", level = if (m == "e") 'E' else 'I', tag = "T", msg = m)
        }
        val excerpt = collect(lines).findings.single().excerpt
        assertEquals(listOf("b", "c", "d", "e", "f", "g", "h", "i", "j").takeLast(9), excerpt.map { it.substringAfter(": ") })
    }

    // --- pemformat & laporan ---------------------------------------------------------------------------

    @Test
    fun `pemformat angka durasi dan ukuran`() {
        assertEquals("24.511", DebugLogFormat.grouped(24_511))
        assertEquals("999", DebugLogFormat.grouped(999))
        assertEquals("1.000.000", DebugLogFormat.grouped(1_000_000))
        assertEquals("850 ms", DebugLogFormat.formatDuration(850))
        assertEquals("12 d", DebugLogFormat.formatDuration(12_000))
        assertEquals("34 m 12 d", DebugLogFormat.formatDuration((34 * 60 + 12) * 1_000L))
        assertEquals("8 j 34 m", DebugLogFormat.formatDuration((8 * 3_600 + 34 * 60) * 1_000L))
        assertEquals("2 h 3 j", DebugLogFormat.formatDuration((2 * 86_400 + 3 * 3_600) * 1_000L))
        assertEquals("512 B", DebugLogFormat.formatBytes(512))
        assertEquals("1,5 MB", DebugLogFormat.formatBytes(1_572_864))
        assertEquals("2 GB", DebugLogFormat.formatBytes(2L * 1_024 * 1_024 * 1_024))
        assertEquals("NONE", DebugLogFormat.thermalName(0))
        assertEquals("?9", DebugLogFormat.thermalName(9))
    }

    @Test
    fun `daftar isi menunjuk tepat ke baris banner`() {
        val report = DebugLogFormat.buildReport(
            header = listOf("H1", "H2", "H3"),
            sections = listOf(
                DebugLogFormat.Section("SATU", "a\nb\n"),
                DebugLogFormat.Section("DUA", "tanpa newline akhir"),
                DebugLogFormat.Section("TIGA", "x\n\ny\n")
            )
        )
        val lines = report.split('\n')
        val toc = Regex("""\[(\d)] .* baris +(\d+)$""")
        val entries = lines.mapNotNull { toc.find(it) }
        assertEquals(3, entries.size)
        entries.forEach { m ->
            val index = m.groupValues[1]
            val at = m.groupValues[2].toInt()
            assertTrue("banner [$index] di baris $at: '${lines[at - 1]}'", lines[at - 1].startsWith("==== [$index] "))
        }
    }

    @Test
    fun `laporan memuat triase lebih dulu dan logcat tetap ada`() {
        val r = collect(
            listOf(
                line(time = "12-10 05:12:44.331", level = 'E', tag = "AndroidRuntime", msg = "FATAL EXCEPTION: main"),
                line(time = "12-10 05:13:00.000", tag = "Choreographer", msg = "Skipped 44 frames!")
            )
        )
        val triage = DebugLogFormat.buildTriageSection(r)
        assertTrue(triage.startsWith("STATUS : KRITIS"))
        assertTrue(triage.contains("pid 100"))
        assertTrue(triage.contains("<- proses ini").not())
        assertTrue(triage.contains("Crash proses (FATAL EXCEPTION)"))
        assertTrue(triage.contains("cari    : 12-10 05:12:44.331"))
        assertTrue(triage.contains("maks 44 frame"))
        assertTrue(triage.contains("KONTEKS KEJADIAN"))
        val logcat = DebugLogFormat.buildLogcatSection(r)
        assertTrue(logcat.contains("---- logcat SONIX (2 baris terakhir) ----"))
        assertTrue(DebugLogFormat.headline(r).startsWith("KRITIS · 1 kritis · 0 error · 1 warn"))
    }

    @Test
    fun `logcat kosong dan gagal memberi petunjuk`() {
        assertTrue(DebugLogFormat.buildLogcatSection(collect(emptyList())).contains("(kosong:"))
        val failed = collect(emptyList(), source = LogTriage.Source(error = "IOException: x"))
        assertTrue(DebugLogFormat.buildTriageSection(failed).contains("logcat gagal dibaca: IOException: x"))
        assertTrue(DebugLogFormat.headline(failed).contains("IOException: x"))
    }

    @Test
    fun `bagian W E F lama hanya ada bila ada yang terbuang`() {
        assertNull(DebugLogFormat.buildOlderSection(collect(listOf(line(level = 'E')))))
        val r = collect(listOf(line(level = 'E', msg = "lama"), line(msg = "x"), line(msg = "y")), tailLimit = 2)
        assertTrue(DebugLogFormat.buildOlderSection(r)!!.contains("lama"))
    }

    @Test
    fun `batas temuan tidak membuat memori tumbuh tanpa batas`() {
        val lines = List(500) { line(time = "12-10 06:00:00.000", level = 'W', tag = "T$it", msg = "w$it") }
        val r = collect(lines)
        assertTrue(r.findings.size <= 60)
        assertTrue(r.stats.droppedFindingKeys > 0)
        assertEquals(500, r.stats.occurrences[LogTriage.Severity.WARN])
    }
}
