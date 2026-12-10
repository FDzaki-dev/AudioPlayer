package com.rudi.audioplayer.util

import java.time.Duration
import java.time.LocalDateTime

/**
 * Batch 733 — triase logcat MURNI (tanpa Android) untuk "Ekspor Logcat Debug". Dulu ekspor hanya menyaring derau lalu
 * menyimpan 10.000 baris TERAKHIR: kejadian yang sudah terdorong keluar dari ekor itu hilang, dan pembaca harus
 * menghitung sendiri FATAL/ERROR/jank dari ribuan baris. Sekarang SATU aliran baris (`logcat -d -v threadtime`)
 * dibaca sekali oleh [Collector], yang sambil jalan:
 *  - menguraikan baris (waktu, pid, tid, level, tag, pesan) dan membuang derau (lambda dari pemanggil);
 *  - melipat baris IDENTIK beruntun menjadi satu + penanda "diulang N× lagi";
 *  - menghitung statistik atas SELURUH buffer (bukan hanya ekor): level, sesi per pid, cakupan waktu;
 *  - mengelompokkan temuan ([Finding]): aturan bertanda tangan ([RULES]: crash, ANR, OOM, FGS, Binder, jank, underrun, ...)
 *    + semua W/E/F lain per (level, tag, pesan ternormalisasi); tiap temuan menyimpan waktu pertama/terakhir, jumlah,
 *    pid/tid, dan cuplikan baris di sekitar kemunculan PERTAMA (temuan terberat) sehingga bukti tak hilang meski
 *    sudah keluar dari ekor;
 *  - menyimpan ekor [tailLimit] baris + W/E/F yang terdorong keluar dari ekor (batas [OLDER_LIMIT]).
 *
 * Tanpa dependensi lapisan app lain (aturan ArchUnit "util mandiri"). Satu thread; tak pernah melempar untuk masukan apa pun.
 */
internal object LogTriage {

    enum class Level(val code: Char) {
        VERBOSE('V'), DEBUG('D'), INFO('I'), WARN('W'), ERROR('E'), FATAL('F');

        companion object {
            fun fromCode(code: Char): Level? = when (code) {
                'V' -> VERBOSE
                'D' -> DEBUG
                'I' -> INFO
                'W' -> WARN
                'E' -> ERROR
                'F', 'A' -> FATAL
                else -> null
            }
        }
    }

    /** Urutan = prioritas tampil (terberat dulu). */
    enum class Severity(val badge: String) { CRITICAL("KRITIS"), ERROR("ERROR"), WARN("WARN") }

    enum class Status(val label: String) {
        CRITICAL("KRITIS"), ATTENTION("PERHATIAN"), OK("OK"), EMPTY("LOGCAT KOSONG"), UNREADABLE("LOGCAT GAGAL DIBACA")
    }

    /** Satu baris logcat terurai (format `threadtime`). [raw] = baris asli tanpa perubahan. */
    data class Entry(
        val time: String,
        val pid: Int,
        val tid: Int,
        val level: Level,
        val tag: String,
        val message: String,
        val raw: String
    )

    /** Hasil menjalankan proses `logcat`: [exitCode] null = tak diketahui, [timedOut] = dihentikan batas waktu. */
    data class Source(val exitCode: Int? = null, val timedOut: Boolean = false, val error: String? = null)

    data class Session(
        val pid: Int,
        val first: String,
        val last: String,
        val lines: Int,
        val warn: Int,
        val error: Int,
        val current: Boolean
    )

    data class Finding(
        val id: String,
        val severity: Severity,
        val category: String,
        val title: String,
        val hint: String?,
        val tag: String,
        val count: Int,
        val firstTime: String,
        val lastTime: String,
        val pid: Int,
        val tid: Int,
        val sample: String,
        val metricMax: Long?,
        val metricUnit: String,
        val excerpt: List<String>
    )

    data class Stats(
        val read: Int,
        val parsed: Int,
        val noise: Int,
        val folded: Int,
        val unparsed: Int,
        val levelLines: Map<Level, Int>,
        val occurrences: Map<Severity, Int>,
        val firstTime: String?,
        val lastTime: String?,
        val elapsedMillis: Long?,
        val sessions: List<Session>,
        val tailDropped: Int,
        val olderLost: Int,
        val droppedFindingKeys: Int
    )

    data class Result(
        val tail: List<String>,
        val older: List<String>,
        val stats: Stats,
        val findings: List<Finding>,
        val source: Source
    ) {
        val status: Status
            get() = when {
                source.error != null -> Status.UNREADABLE
                stats.parsed == 0 -> Status.EMPTY
                (stats.occurrences[Severity.CRITICAL] ?: 0) > 0 -> Status.CRITICAL
                (stats.occurrences[Severity.ERROR] ?: 0) > 0 -> Status.ATTENTION
                else -> Status.OK
            }
    }

    // `threadtime`: "MM-dd HH:mm:ss.SSS  pid  tid L Tag     : pesan". Tag dipadatkan spasi sampai >= 8 kolom lalu ": ".
    private val HEADER = Regex(
        """^(\d\d-\d\d \d\d:\d\d:\d\d\.\d{3}) +(\d+) +(\d+) ([VDIWEFA]) (.*)$""",
        RegexOption.DOT_MATCHES_ALL
    )
    private val HEX = Regex("""0x[0-9a-fA-F]+""")
    private val NUM = Regex("""\d+""")

    const val OLDER_LIMIT = 400
    private const val MAX_FINDINGS = 200
    private const val MAX_GENERIC_PER_SEVERITY = 60
    private const val MAX_EXCERPTS = 24
    private const val MAX_PENDING = 12
    private const val MAX_SESSIONS = 64
    private const val MAX_UNPARSED_EMITTED = 50
    private const val BEFORE_LINES = 3
    private const val AFTER_DEFAULT = 5
    private const val EXCERPT_LINE_MAX = 400
    private const val KEY_MESSAGE_MAX = 160

    /** Penanda lipatan baris identik beruntun. */
    const val FOLD_MARK = "    ↳ diulang"

    private class Rule(
        val id: String,
        val severity: Severity,
        val category: String,
        val title: String,
        val hint: String,
        val tag: String?,
        val message: Regex,
        /** true = grup tangkap 1 dari [message] adalah angka metrik (diambil nilai MAKSIMUM). */
        val metric: Boolean = false,
        val metricUnit: String = "",
        /** true = tiap kemunculan = temuan sendiri (crash/ANR), bukan digabung. */
        val perOccurrence: Boolean = false,
        val contextAfter: Int = AFTER_DEFAULT
    ) {
        fun matches(e: Entry): Boolean = (tag == null || tag == e.tag) && message.containsMatchIn(e.message)
    }

    /** Katalog tanda tangan. Hanya pola yang berarti untuk pemutar audio; sisanya ditangkap generik per level. Urutan = prioritas. */
    private val RULES: List<Rule> = listOf(
        Rule(
            "crash", Severity.CRITICAL, "CRASH", "Crash proses (FATAL EXCEPTION)",
            "Stack trace ada tepat di bawahnya; baca 'Caused by' paling bawah. Salinan terpisah: Documents/AudioPlayer/logs/crash_*.txt.",
            "AndroidRuntime", Regex("""^FATAL EXCEPTION"""), perOccurrence = true, contextAfter = 24
        ),
        Rule(
            "anr", Severity.CRITICAL, "ANR", "ANR (aplikasi tidak merespons)",
            "Thread utama tersumbat. Cari 'Reason:' dan trace thread main; alasan kematian proses juga ada di log diagnostik (ApplicationExitInfo).",
            null, Regex("""^ANR in """), perOccurrence = true, contextAfter = 12
        ),
        Rule(
            "native", Severity.CRITICAL, "CRASH", "Crash native (sinyal fatal)",
            "Backtrace native ada di baris bertag DEBUG di bawahnya (umumnya codec/library); catat perangkat dan lagu yang diputar.",
            null, Regex("""Fatal signal \d+ \(SIG\w+\)"""), perOccurrence = true, contextAfter = 16
        ),
        Rule(
            "oom", Severity.ERROR, "MEMORI", "OutOfMemoryError",
            "Heap habis. Cari alokasi besar (bitmap sampul, cache widget) sebelum baris ini; bandingkan dengan 'heap app' di Snapshot Perangkat.",
            null, Regex("""OutOfMemoryError""")
        ),
        Rule(
            "fgs", Severity.ERROR, "SERVICE", "Foreground service ditolak / terlambat",
            "Android 12+ membatasi start foreground service dari latar belakang dan menuntut startForeground() tepat waktu; periksa pemicunya (widget, bubble, boot, notifikasi).",
            null,
            Regex("""ForegroundServiceStartNotAllowedException|ForegroundServiceDidNotStartInTimeException|did not then call Service\.startForeground""")
        ),
        Rule(
            "binder", Severity.ERROR, "BINDER", "Komunikasi antar-proses (Binder) gagal",
            "Proses tujuan mati atau data lintas-proses terlalu besar (batas ±1 MB per transaksi). Lihat baris tepat sebelumnya untuk pemanggilnya.",
            null, Regex("""DeadObjectException|DeadSystemException|TransactionTooLargeException""")
        ),
        Rule(
            "playback", Severity.ERROR, "AUDIO", "Galat pemutaran ExoPlayer",
            "Penyebab ada di 'Caused by' baris berikutnya (codec / format / berkas tak terbaca).",
            "ExoPlayerImplInternal", Regex("""Playback error""")
        ),
        Rule(
            "underrun", Severity.WARN, "AUDIO", "Audio underrun (suara berpotensi putus-putus)",
            "Buffer audio sempat kosong. Cocokkan jam kejadian dengan kerja berat lain di baris sekitarnya.",
            null, Regex("""(?i)underrun""")
        ),
        Rule(
            "frames", Severity.WARN, "JANK", "Frame terlewat (Choreographer)",
            "Thread utama terlambat menggambar. Nilai besar tepat setelah start proses biasanya JIT dingin; di luar itu cari kerja berat di thread utama pada jam yang sama.",
            "Choreographer", Regex("""Skipped (\d+) frames"""), metric = true, metricUnit = "frame"
        ),
        Rule(
            "davey", Severity.WARN, "JANK", "Frame sangat lambat (Davey!)",
            "Satu frame memakan waktu sangat lama (durasi di pesan). Cocokkan jam dengan baris sekitarnya: animasi/layar berat atau thread utama diblokir.",
            null, Regex("""Davey! duration=(\d+)ms"""), metric = true, metricUnit = "ms"
        ),
        Rule(
            "strictmode", Severity.WARN, "STRICTMODE", "Pelanggaran StrictMode",
            "Operasi terlarang di thread utama (disk/jaringan); stack trace di bawahnya menunjuk lokasinya.",
            "StrictMode", Regex("""StrictMode policy violation""")
        )
    )

    /** Uraikan satu baris `threadtime`; null bila bukan baris log berformat itu. */
    fun parse(line: String): Entry? {
        val m = HEADER.matchEntire(line) ?: return null
        val level = Level.fromCode(m.groupValues[4][0]) ?: return null
        val pid = m.groupValues[2].toIntOrNull() ?: return null
        val tid = m.groupValues[3].toIntOrNull() ?: return null
        val rest = m.groupValues[5]
        val sep = rest.indexOf(": ")
        val tag: String
        val message: String
        when {
            sep >= 0 -> {
                tag = rest.substring(0, sep).trimEnd()
                message = rest.substring(sep + 2)
            }
            rest.endsWith(":") -> {
                tag = rest.dropLast(1).trimEnd()
                message = ""
            }
            else -> return null
        }
        return Entry(m.groupValues[1], pid, tid, level, tag, message, line)
    }

    /** Selisih waktu dua stempel `MM-dd HH:mm:ss.SSS` (tahun kabisat acuan; lintas tahun dianggap +366 hari). Null bila tak terbaca. */
    fun elapsedMillis(first: String, last: String): Long? = runCatching {
        val a = toDateTime(first)
        val b = toDateTime(last)
        val d = Duration.between(a, b)
        (if (d.isNegative) d.plusDays(366) else d).toMillis()
    }.getOrNull()

    private fun toDateTime(stamp: String): LocalDateTime = LocalDateTime.of(
        2000,
        stamp.substring(0, 2).toInt(),
        stamp.substring(3, 5).toInt(),
        stamp.substring(6, 8).toInt(),
        stamp.substring(9, 11).toInt(),
        stamp.substring(12, 14).toInt(),
        stamp.substring(15, 18).toInt() * 1_000_000
    )

    /** Kunci pengelompokan temuan generik: angka/heksa diganti `#` supaya pesan yang hanya beda nilai tergabung. */
    fun normalize(message: String): String =
        message.take(KEY_MESSAGE_MAX).replace(HEX, "0x#").replace(NUM, "#")

    private fun truncate(text: String): String =
        if (text.length > EXCERPT_LINE_MAX) text.take(EXCERPT_LINE_MAX) + "…" else text

    private fun sameContent(a: Entry, b: Entry): Boolean =
        a.pid == b.pid && a.tid == b.tid && a.level == b.level && a.tag == b.tag && a.message == b.message

    /** Baris lanjutan = potongan lain dari SATU pemanggilan Log (stack trace): pid/tid/tag/level dan stempel waktu sama. */
    private fun isContinuation(prev: Entry?, e: Entry): Boolean =
        prev != null && prev.time == e.time && prev.pid == e.pid && prev.tid == e.tid && prev.tag == e.tag && prev.level == e.level

    /**
     * Pengumpul aliran: panggil [accept] untuk tiap baris lalu [finish] sekali. [isNoise] membuang baris derau (tak dihitung
     * di level/temuan, hanya di [Stats.noise]); [currentPid] menandai sesi proses yang sedang mengekspor.
     */
    class Collector(
        private val tailLimit: Int,
        private val isNoise: (Entry) -> Boolean,
        private val currentPid: Int = -1
    ) {
        private class TailLine(val level: Level, val text: String)

        private class SessionAcc(var first: String, var last: String) {
            var lines = 0
            var warn = 0
            var error = 0
        }

        private class FindingAcc(
            val id: String,
            val severity: Severity,
            val category: String,
            val title: String,
            val hint: String?,
            val tag: String,
            val metricUnit: String,
            val contextAfter: Int,
            var first: String,
            var pid: Int,
            var tid: Int,
            var sample: String
        ) {
            var count = 0
            var last = first
            var metricMax: Long? = null
            val excerpt = ArrayList<String>()
        }

        private class Pending(val acc: FindingAcc, var remaining: Int)

        private var read = 0
        private var parsed = 0
        private var noise = 0
        private var folded = 0
        private var unparsed = 0
        private var tailDropped = 0
        private var olderLost = 0
        private var droppedKeys = 0
        private var excerptBudget = MAX_EXCERPTS
        private var firstTime: String? = null
        private var lastTime: String? = null
        private var prevParsed: Entry? = null
        private var runEntry: Entry? = null
        private var runExtra = 0
        private var runLastTime = ""
        private val levelLines = IntArray(Level.entries.size)
        private val occurrences = IntArray(Severity.entries.size)
        private val genericKeys = IntArray(Severity.entries.size)
        private val sessions = LinkedHashMap<Int, SessionAcc>()
        private val findings = LinkedHashMap<String, FindingAcc>()
        private val blockRules = HashSet<String>()
        private val tail = ArrayDeque<TailLine>()
        private val older = ArrayDeque<String>()
        private val before = ArrayDeque<String>()
        private val pendings = ArrayList<Pending>()

        fun accept(line: String) {
            read++
            if (line.isBlank()) return
            val entry = parse(line)
            if (entry == null) {
                acceptUnparsed(line)
                return
            }
            parsed++
            if (firstTime == null) firstTime = entry.time
            lastTime = entry.time
            if (isNoise(entry)) {
                noise++
                return
            }
            levelLines[entry.level.ordinal]++
            val continuation = isContinuation(prevParsed, entry)
            prevParsed = entry
            if (!continuation) blockRules.clear()
            touchSession(entry, continuation)
            val target = detect(entry, continuation)
            val run = runEntry
            if (run != null && sameContent(run, entry)) {
                runExtra++
                runLastTime = entry.time
                folded++
                return
            }
            flushRun()
            emit(entry.level, entry.raw)
            runEntry = entry
            if (target != null) beginExcerpt(target)
        }

        private fun acceptUnparsed(line: String) {
            // Pemisah buffer ("--------- beginning of main") informatif dan bukan galat; sisanya (mis. pesan galat logcat) dihitung.
            if (!line.startsWith("---------")) unparsed++
            if (unparsed <= MAX_UNPARSED_EMITTED) {
                flushRun()
                emit(Level.INFO, line)
            }
        }

        private fun touchSession(e: Entry, continuation: Boolean) {
            var acc = sessions[e.pid]
            if (acc == null) {
                if (sessions.size >= MAX_SESSIONS) return
                acc = SessionAcc(e.time, e.time)
                sessions[e.pid] = acc
            }
            acc.last = e.time
            acc.lines++
            if (!continuation) {
                if (e.level == Level.WARN) acc.warn++
                if (e.level.ordinal >= Level.ERROR.ordinal) acc.error++
            }
        }

        /** Catat temuan untuk [e]; kembalikan temuan BARU yang perlu cuplikan konteks (atau null). */
        private fun detect(e: Entry, continuation: Boolean): FindingAcc? {
            val rule = RULES.firstOrNull { it.matches(e) }
            if (rule != null) {
                if (!blockRules.add(rule.id)) return null
                return record(rule, e)
            }
            if (continuation || e.level.ordinal < Level.WARN.ordinal) return null
            return recordGeneric(e)
        }

        private fun record(rule: Rule, e: Entry): FindingAcc? {
            val key = if (rule.perOccurrence) "${rule.id}@${e.time}/${e.pid}" else rule.id
            occurrences[rule.severity.ordinal]++
            var created = false
            var acc = findings[key]
            if (acc == null) {
                if (findings.size >= MAX_FINDINGS) {
                    droppedKeys++
                    return null
                }
                acc = FindingAcc(
                    rule.id, rule.severity, rule.category, rule.title, rule.hint, e.tag, rule.metricUnit,
                    rule.contextAfter, e.time, e.pid, e.tid, e.message
                )
                findings[key] = acc
                created = true
            }
            acc.count++
            acc.last = e.time
            if (rule.metric) {
                val value = rule.message.find(e.message)?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (value != null && (acc.metricMax ?: Long.MIN_VALUE) < value) acc.metricMax = value
            }
            return if (created) claimExcerpt(acc) else null
        }

        private fun recordGeneric(e: Entry): FindingAcc? {
            val severity = when (e.level) {
                Level.FATAL -> Severity.CRITICAL
                Level.ERROR -> Severity.ERROR
                else -> Severity.WARN
            }
            occurrences[severity.ordinal]++
            val key = "${e.level.code}|${e.tag}|${normalize(e.message)}"
            var created = false
            var acc = findings[key]
            if (acc == null) {
                if (findings.size >= MAX_FINDINGS || genericKeys[severity.ordinal] >= MAX_GENERIC_PER_SEVERITY) {
                    droppedKeys++
                    return null
                }
                genericKeys[severity.ordinal]++
                acc = FindingAcc("generic", severity, e.level.name, e.tag, null, e.tag, "", AFTER_DEFAULT, e.time, e.pid, e.tid, e.message)
                findings[key] = acc
                created = true
            }
            acc.count++
            acc.last = e.time
            return if (created) claimExcerpt(acc) else null
        }

        private fun claimExcerpt(acc: FindingAcc): FindingAcc? {
            if (acc.severity == Severity.WARN || excerptBudget <= 0) return null
            excerptBudget--
            return acc
        }

        private fun beginExcerpt(acc: FindingAcc) {
            before.forEach { acc.excerpt.add(truncate(it)) }
            if (pendings.size < MAX_PENDING) pendings.add(Pending(acc, acc.contextAfter))
        }

        private fun flushRun() {
            val run = runEntry ?: return
            if (runExtra > 0) emit(run.level, "$FOLD_MARK $runExtra× lagi (terakhir $runLastTime)")
            runExtra = 0
            runEntry = null
        }

        private fun emit(level: Level, text: String) {
            tail.addLast(TailLine(level, text))
            if (tail.size > tailLimit) {
                val gone = tail.removeFirst()
                tailDropped++
                if (gone.level.ordinal >= Level.WARN.ordinal) {
                    older.addLast(gone.text)
                    if (older.size > OLDER_LIMIT) {
                        older.removeFirst()
                        olderLost++
                    }
                }
            }
            val iterator = pendings.iterator()
            while (iterator.hasNext()) {
                val pending = iterator.next()
                pending.acc.excerpt.add(truncate(text))
                pending.remaining--
                if (pending.remaining <= 0) iterator.remove()
            }
            before.addLast(text)
            if (before.size > BEFORE_LINES + 1) before.removeFirst()
        }

        fun finish(source: Source): Result {
            flushRun()
            val first = firstTime
            val last = lastTime
            val result = findings.values.map { acc ->
                Finding(
                    acc.id, acc.severity, acc.category, acc.title, acc.hint, acc.tag, acc.count, acc.first, acc.last,
                    acc.pid, acc.tid, acc.sample, acc.metricMax, acc.metricUnit, acc.excerpt.toList()
                )
            }.sortedWith(compareBy<Finding>({ it.severity.ordinal }, { -it.count }, { it.firstTime }))
            val stats = Stats(
                read = read,
                parsed = parsed,
                noise = noise,
                folded = folded,
                unparsed = unparsed,
                levelLines = Level.entries.associateWith { levelLines[it.ordinal] },
                occurrences = Severity.entries.associateWith { occurrences[it.ordinal] },
                firstTime = first,
                lastTime = last,
                elapsedMillis = if (first != null && last != null) elapsedMillis(first, last) else null,
                sessions = sessions.map { (pid, s) ->
                    Session(pid, s.first, s.last, s.lines, s.warn, s.error, pid == currentPid)
                }.sortedBy { it.first },
                tailDropped = tailDropped,
                olderLost = olderLost,
                droppedFindingKeys = droppedKeys
            )
            return Result(tail.map { it.text }, older.toList(), stats, result, source)
        }
    }
}
