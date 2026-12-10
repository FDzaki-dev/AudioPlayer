package com.rudi.audioplayer.util

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Batch 603 — bagian MURNI (tanpa Android) dari ekspor log debug [AppLogger.exportDebugLogToDocuments], supaya
 * bisa dites di JVM. Diadaptasi dari `DebugLogExporter`/`DebugLogFormat` proyek Boomly: penyaring derau logcat,
 * pembangun laporan, nama berkas, dan daftar efek audio perangkat.
 *
 * Batch 733 — laporan v2: urutan baku = header identitas, DAFTAR ISI bernomor-baris, TRIASE (status, cakupan, sesi proses,
 * temuan + petunjuk + cuplikan konteks dari [LogTriage]), snapshot perangkat, efek audio, log diagnostik, dumpsys, W/E/F
 * yang terdorong keluar dari ekor, lalu logcat. Banner dalam (`---- efek audio tersedia`, `---- log diagnostik aplikasi`,
 * `---- logcat SONIX`) TETAP agar pencarian lama berlaku.
 *
 * `internal` + tanpa dependensi lapisan app lain (aturan ArchUnit "util mandiri").
 */
internal object DebugLogFormat {

    /** Jumlah baris logcat BERMAKNA terakhir yang disimpan (derau dibuang SAMBIL membaca, jadi batas ini tidak
     *  dihabiskan banjir `AudioEffect command()`). Batas atas dijaga tes supaya berkas tetap mudah dikirim. */
    const val MAX_LINES = 10_000

    /** Batas baris log diagnostik aplikasi ([AppLogger.readLog], terbaru di atas) yang ikut dilampirkan. */
    const val DIAGNOSTIC_MAX_LINES = 1_500

    /** Awalan nama berkas; folder `debug/` sengaja dipisah dari `logs/` (log crash) agar pembaca crash tak keliru. */
    const val FILE_PREFIX = "sonix_debug_"

    /** Awalan berkas logcat mentah (tanpa pembungkus laporan); retensinya terpisah dari [FILE_PREFIX]. */
    const val RAW_FILE_PREFIX = "sonix_logcat_"

    private val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.ROOT)

    /** Banjir capture Visualizer (`command() ... cmdCode = 65536` ~10x/dtk) dan balasannya `commandExecuted()`,
     *  plus gema baca-ulang `getParameter: param: X, param2: Y` (hanya nomor parameter, tanpa nilai = nol
     *  informasi). `setParameter():` SENGAJA tetap disimpan (bukti penulisan parameter efek). */
    private val AUDIO_EFFECT_FLOOD = Regex("""^(command\(\)|commandExecuted\(\)|getParameter:)""")

    /** Derau jendela/UI sistem yang tak berguna untuk analisis audio (dan memuat koordinat sentuhan). */
    private val UI_NOISE_TAG = Regex(
        """^(VRI\[[^\]]*\]|DecorView|InsetsController|ImeTracker|BLASTBufferQueue|""" +
            """os\.SingleLiceFactory|os\.LiceInfo|TranClassInfo|GraphicsEnvironment|WindowOnBackDispatcher)$"""
    )

    /** True untuk entri derau yang dibuang dari laporan; entri lain (efek, serah-terima, crash) selalu dipertahankan. */
    fun isNoiseEntry(entry: LogTriage.Entry): Boolean =
        (entry.tag == "AudioEffect" && AUDIO_EFFECT_FLOOD.containsMatchIn(entry.message)) || UI_NOISE_TAG.matches(entry.tag)

    /** Versi baris mentah `threadtime`; baris yang tak terurai dianggap bukan derau. */
    fun isNoise(line: String): Boolean = LogTriage.parse(line)?.let(::isNoiseEntry) ?: false

    /** `sonix_debug_yyyyMMdd_HHmmss.txt` — mudah diurutkan dan dikenali di File Manager. */
    fun fileName(time: LocalDateTime): String = "$FILE_PREFIX${time.format(FILE_STAMP)}.txt"

    /** `sonix_logcat_yyyyMMdd_HHmmss.txt`. */
    fun rawFileName(time: LocalDateTime): String = "$RAW_FILE_PREFIX${time.format(FILE_STAMP)}.txt"

    /** Alasan ekspor mentah dianggap gagal; null = berkas layak disimpan. */
    fun rawProblem(source: LogTriage.Source, lines: Int): String? = when {
        source.error != null -> "logcat gagal dibaca: ${source.error}"
        lines > 0 -> null
        source.timedOut -> "logcat melewati batas waktu tanpa keluaran"
        else -> "logcat tidak menghasilkan baris (exit=${source.exitCode ?: "?"})"
    }

    /** Ringkasan satu baris berkas mentah untuk banner UI. */
    fun rawSummary(source: LogTriage.Source, lines: Int, bytes: Long): String {
        val exit = source.exitCode
        val note = when {
            source.timedOut -> " · SEBAGIAN (batas waktu)"
            exit != null && exit != 0 -> " · exit=$exit"
            else -> ""
        }
        return "${grouped(lines)} baris · ${formatBytes(bytes)}$note"
    }

    // ---------------------------------------------------------------------------------------------
    // Pemformat kecil (deterministik, tanpa Locale: 1.234 = pemisah ribuan titik, desimal koma).
    // ---------------------------------------------------------------------------------------------

    fun grouped(n: Int): String {
        val digits = Math.abs(n.toLong()).toString()
        val out = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i > 0 && (digits.length - i) % 3 == 0) out.append('.')
            out.append(c)
        }
        return (if (n < 0) "-" else "") + out
    }

    fun formatDuration(millis: Long): String {
        if (millis < 1_000) return "$millis ms"
        val totalSeconds = millis / 1_000
        val days = totalSeconds / 86_400
        val hours = (totalSeconds % 86_400) / 3_600
        val minutes = (totalSeconds % 3_600) / 60
        val seconds = totalSeconds % 60
        return when {
            days > 0 -> "$days h $hours j"
            hours > 0 -> "$hours j $minutes m"
            minutes > 0 -> "$minutes m $seconds d"
            else -> "$seconds d"
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1_024) return "$bytes B"
        val units = listOf("KB", "MB", "GB", "TB")
        var value = bytes / 1_024.0
        var unit = 0
        while (value >= 1_024 && unit < units.lastIndex) {
            value /= 1_024
            unit++
        }
        val tenths = Math.round(value * 10)
        return if (tenths % 10 == 0L || value >= 100) "${Math.round(value)} ${units[unit]}" else "${tenths / 10},${tenths % 10} ${units[unit]}"
    }

    /** Nama status termal `PowerManager.THERMAL_STATUS_*` (0..6); nilai lain dicetak apa adanya. */
    fun thermalName(status: Int): String = when (status) {
        0 -> "NONE"
        1 -> "LIGHT"
        2 -> "MODERATE"
        3 -> "SEVERE"
        4 -> "CRITICAL"
        5 -> "EMERGENCY"
        6 -> "SHUTDOWN"
        else -> "?$status"
    }

    fun snapshotLine(label: String, value: String): String = "${label.padEnd(SNAPSHOT_LABEL_WIDTH)}: $value"

    private const val SNAPSHOT_LABEL_WIDTH = 16

    fun buildSnapshotSection(lines: List<String>): String = buildString {
        appendLine("---- snapshot perangkat saat ekspor ----")
        if (lines.isEmpty()) appendLine("(kosong)") else lines.forEach { appendLine(it) }
    }

    // ---------------------------------------------------------------------------------------------
    // Rangka laporan: header + DAFTAR ISI (nomor baris = baris banner) + bagian bernomor.
    // ---------------------------------------------------------------------------------------------

    data class Section(val title: String, val body: String)

    /** Nomor baris (1-based) tempat tiap banner `==== [n] JUDUL ====` berada, dihitung dari struktur laporan. */
    fun buildReport(header: List<String>, sections: List<Section>): String {
        val bodies = sections.map { if (it.body.endsWith("\n")) it.body else it.body + "\n" }
        // Baris pembuka: header + kosong + judul DAFTAR ISI + 1 baris per bagian + kosong.
        var line = header.size + 1 + 1 + sections.size + 1
        val starts = ArrayList<Int>(sections.size)
        bodies.forEach { body ->
            starts.add(line + 1)
            line += 1 + body.count { it == '\n' } + 1
        }
        return buildString {
            header.forEach { appendLine(it) }
            appendLine()
            appendLine("DAFTAR ISI (angka = nomor baris banner di berkas ini)")
            sections.forEachIndexed { i, s ->
                appendLine("  [${i + 1}] ${s.title.padEnd(TOC_TITLE_WIDTH)} baris ${starts[i].toString().padStart(TOC_NUMBER_WIDTH)}")
            }
            appendLine()
            sections.forEachIndexed { i, s ->
                appendLine("==== [${i + 1}] ${s.title} ====")
                append(bodies[i])
                appendLine()
            }
        }
    }

    private const val TOC_TITLE_WIDTH = 34
    private const val TOC_NUMBER_WIDTH = 6

    // ---------------------------------------------------------------------------------------------
    // TRIASE
    // ---------------------------------------------------------------------------------------------

    private const val MAX_SHOWN_SERIOUS = 25
    private const val MAX_SHOWN_WARN = 10
    private const val MAX_SHOWN_EXCERPTS = 5

    /** Ringkasan satu baris untuk banner UI ekspor. */
    fun headline(result: LogTriage.Result): String {
        val occ = result.stats.occurrences
        return when (result.status) {
            LogTriage.Status.UNREADABLE -> "${result.status.label}: ${result.source.error.orEmpty()}"
            LogTriage.Status.EMPTY -> result.status.label
            else -> {
                val span = result.stats.elapsedMillis?.let { " · cakupan ${formatDuration(it)}" }.orEmpty()
                "${result.status.label} · ${occ[LogTriage.Severity.CRITICAL] ?: 0} kritis · " +
                    "${occ[LogTriage.Severity.ERROR] ?: 0} error · ${occ[LogTriage.Severity.WARN] ?: 0} warn$span"
            }
        }
    }

    fun buildTriageSection(result: LogTriage.Result): String = buildString {
        val s = result.stats
        val occ = s.occurrences
        val detail = when (result.status) {
            LogTriage.Status.UNREADABLE -> "logcat gagal dibaca: ${result.source.error.orEmpty()}"
            LogTriage.Status.EMPTY -> "tidak ada baris logcat (buffer kosong atau sudah tertimpa; ulangi skenario lalu ekspor segera)"
            else -> "${occ[LogTriage.Severity.CRITICAL] ?: 0} kritis, ${occ[LogTriage.Severity.ERROR] ?: 0} error, " +
                "${occ[LogTriage.Severity.WARN] ?: 0} peringatan (kemunculan, stack trace dihitung satu)"
        }
        appendLine("STATUS : ${result.status.label} - $detail")
        if (s.firstTime != null && s.lastTime != null) {
            val span = s.elapsedMillis?.let { " (${formatDuration(it)})" }.orEmpty()
            appendLine("cakupan: ${s.firstTime} s/d ${s.lastTime}$span")
        }
        val exit = "exit=${result.source.exitCode ?: "?"}" + if (result.source.timedOut) " (DIHENTIKAN BATAS WAKTU, data sebagian)" else ""
        appendLine(
            "logcat : $exit | dibaca ${grouped(s.read)} baris | derau dibuang ${grouped(s.noise)} | " +
                "duplikat dilipat ${grouped(s.folded)} | tak terurai ${grouped(s.unparsed)}"
        )
        appendLine(
            "level  : " + listOf(
                LogTriage.Level.FATAL, LogTriage.Level.ERROR, LogTriage.Level.WARN,
                LogTriage.Level.INFO, LogTriage.Level.DEBUG, LogTriage.Level.VERBOSE
            ).joinToString(" | ") { "${it.code} ${grouped(s.levelLines[it] ?: 0)}" } + "  (baris, setelah derau dibuang)"
        )
        val tailNote = if (s.tailDropped > 0) {
            "ekor ${grouped(result.tail.size)} baris; ${grouped(s.tailDropped)} baris lebih tua terbuang " +
                "(W/E/F-nya: ${grouped(result.older.size)} disimpan di bagian tersendiri" +
                (if (s.olderLost > 0) ", ${grouped(s.olderLost)} lebih tua lagi terbuang" else "") + ")"
        } else {
            "seluruh ${grouped(result.tail.size)} baris bermakna tersimpan di ekor"
        }
        appendLine("simpan : $tailNote")
        if (s.droppedFindingKeys > 0) appendLine("catatan: ${grouped(s.droppedFindingKeys)} jenis temuan melebihi batas dan hanya dihitung")

        appendLine()
        appendLine("PROSES (satu pid = satu sesi hidup aplikasi di buffer)")
        if (s.sessions.isEmpty()) {
            appendLine("  (tidak ada)")
        } else {
            s.sessions.forEach {
                appendLine(
                    "  pid ${it.pid.toString().padEnd(6)} ${it.first} s/d ${it.last}  ${grouped(it.lines).padStart(8)} baris  " +
                        "E/F ${it.error} W ${it.warn}" + if (it.current) "  <- proses ini (saat ekspor)" else ""
                )
            }
        }

        appendLine()
        val ordered = result.findings
        val serious = ordered.filter { it.severity != LogTriage.Severity.WARN }
        val warns = ordered.filter { it.severity == LogTriage.Severity.WARN }
        if (ordered.isEmpty()) {
            appendLine("TEMUAN: tidak ada W/E/F di logcat ini.")
        } else {
            appendLine("TEMUAN (terberat dulu; 'cari' = kunci pencarian di bagian LOGCAT / W/E/F LEBIH LAMA)")
            val shown = serious.take(MAX_SHOWN_SERIOUS) + warns.take(MAX_SHOWN_WARN)
            shown.forEach { appendFinding(ordered.indexOf(it) + 1, it) }
            val hidden = ordered.size - shown.size
            if (hidden > 0) appendLine("  (+$hidden temuan lain tidak ditampilkan; semuanya tetap ada di logcat)")
        }

        val withContext = ordered.filter { it.excerpt.isNotEmpty() }.take(MAX_SHOWN_EXCERPTS)
        if (withContext.isNotEmpty()) {
            appendLine()
            appendLine("KONTEKS KEJADIAN (cuplikan di sekitar kemunculan PERTAMA; tetap ada walau sudah keluar dari ekor logcat)")
            withContext.forEach {
                appendLine("  #${ordered.indexOf(it) + 1} [${it.severity.badge}] ${it.title}")
                it.excerpt.forEach { line -> appendLine("    | $line") }
            }
        }
    }

    private fun StringBuilder.appendFinding(number: Int, f: LogTriage.Finding) {
        val window = if (f.firstTime == f.lastTime) f.firstTime else "${f.firstTime} s/d ${f.lastTime}"
        val metric = f.metricMax?.let { " | maks $it ${f.metricUnit}" }.orEmpty()
        if (f.severity == LogTriage.Severity.WARN) {
            appendLine("  #$number [${f.severity.badge}] x${grouped(f.count)} ${f.title} | $window | pid ${f.pid} tid ${f.tid}$metric")
            if (f.id == "generic") appendLine("        pesan   : ${f.sample.take(SAMPLE_MAX)}") else appendLine("        petunjuk: ${f.hint}")
            return
        }
        appendLine("  #$number [${f.severity.badge}] ${f.title}  x${grouped(f.count)}")
        appendLine("        waktu   : $window (pid ${f.pid}, tid ${f.tid})")
        appendLine("        tag     : ${f.tag}")
        appendLine("        pesan   : ${f.sample.take(SAMPLE_MAX)}")
        if (f.metricMax != null) appendLine("        metrik  : maks ${f.metricMax} ${f.metricUnit}")
        if (f.hint != null) appendLine("        petunjuk: ${f.hint}")
        appendLine("        cari    : ${f.firstTime}")
    }

    private const val SAMPLE_MAX = 220

    /** Bagian logcat: ekor + keterangan. Banner dalam `---- logcat SONIX (N baris terakhir) ----` dipertahankan. */
    fun buildLogcatSection(result: LogTriage.Result): String = buildString {
        appendLine("---- logcat SONIX (${result.tail.size} baris terakhir) ----")
        appendLine("format: MM-dd HH:mm:ss.SSS  pid  tid  level tag: pesan | derau AudioEffect/UI disaring | baris identik beruntun dilipat")
        if (result.tail.isEmpty()) {
            appendLine("(kosong: belum ada log, atau buffer logcat sudah tertimpa. Ulangi skenario lalu ekspor segera.)")
        } else {
            result.tail.forEach { appendLine(it) }
        }
    }

    /** W/E/F yang sudah terdorong keluar dari ekor; null bila tak ada. */
    fun buildOlderSection(result: LogTriage.Result): String? {
        if (result.older.isEmpty()) return null
        return buildString {
            appendLine("---- W/E/F lebih lama dari ekor logcat (${result.older.size} baris, terlama di atas) ----")
            result.older.forEach { appendLine(it) }
        }
    }

    /** Log diagnostik aplikasi ([AppLogger.readLog] sudah terbaru-di-atas): ambil [maxLines] baris PERTAMA = entri
     *  terbaru. Teks apa adanya (tanpa tafsir). */
    fun buildDiagnosticSection(diagnosticLog: String, maxLines: Int): String = buildString {
        val all = if (diagnosticLog.isBlank()) emptyList() else diagnosticLog.trimEnd('\n').split('\n')
        val kept = all.take(maxLines)
        appendLine("---- log diagnostik aplikasi (AppLogger, terbaru di atas, ${kept.size} dari ${all.size} baris) ----")
        if (kept.isEmpty()) appendLine("(kosong)") else kept.forEach { appendLine(it) }
    }

    /** Satu efek dari `AudioEffect.queryEffects()` (nilai sudah jadi teks supaya bisa dites di JVM). */
    data class EffectInfo(val typeUuid: String, val uuid: String, val connectMode: String, val name: String, val implementor: String)

    const val ENVIRONMENTAL_REVERB = "Environmental Reverb"
    const val UNKNOWN_EFFECT_TYPE = "tipe tak dikenal"
    private const val MAX_EFFECT_LINES = 300

    /** UUID tipe efek publik AOSP (`AudioEffect.EFFECT_TYPE_*`) -> nama. Tipe lain (vendor, Spatializer, Haptic, dst.)
     *  TIDAK ditebak: dicetak sebagai [UNKNOWN_EFFECT_TYPE] bersama UUID mentahnya. */
    private val KNOWN_EFFECT_TYPES: Map<String, String> = mapOf(
        "0bed4300-ddd6-11db-8f34-0002a5d5c51b" to "Equalizer",
        "0634f220-ddd4-11db-a0fc-0002a5d5c51b" to "Bass Boost",
        "37cc2c00-dddd-11db-8577-0002a5d5c51b" to "Virtualizer",
        "47382d60-ddd8-11db-bf3a-0002a5d5c51b" to "Preset Reverb",
        "c2e5d5f0-94bd-4763-9cac-4e234d06839e" to ENVIRONMENTAL_REVERB,
        "fe3199be-aed0-413f-87bb-11260eb63cf1" to "Loudness Enhancer",
        "7261676f-6d75-7369-6364-28e2fd3ac39e" to "Dynamics Processing",
        "e46b26a0-dddd-11db-8afd-0002a5d5c51b" to "Visualizer",
        "7b491460-8d4d-11e0-bd61-0002a5d5c51b" to "Acoustic Echo Canceler",
        "0a8abfe0-654c-11e0-ba26-0002a5d5c51b" to "Automatic Gain Control",
        "58b4b260-8e06-11e0-aa8e-0002a5d5c51b" to "Noise Suppressor"
    )

    fun effectTypeLabel(typeUuid: String): String = KNOWN_EFFECT_TYPES[typeUuid.trim().lowercase(Locale.ROOT)] ?: UNKNOWN_EFFECT_TYPE

    /** Bagian laporan "efek audio tersedia". [effects] `null` = `queryEffects()` mengembalikan null atau gagal
     *  ([error] berisi alasan). */
    fun buildEffectsSection(effects: List<EffectInfo>?, error: String?): String = buildString {
        if (effects == null) {
            appendLine("---- efek audio tersedia (AudioEffect.queryEffects) ----")
            appendLine(if (error != null) "(gagal dibaca: $error)" else "(queryEffects mengembalikan null: device tak melaporkan daftar efek)")
            return@buildString
        }
        val rows = effects.map { it to effectTypeLabel(it.typeUuid) }.sortedWith(compareBy({ it.second }, { it.first.name }))
        appendLine("---- efek audio tersedia (AudioEffect.queryEffects, ${effects.size} efek) ----")
        val counts = rows.groupingBy { it.second }.eachCount()
        appendLine("ringkasan: " + if (counts.isEmpty()) "(kosong)" else counts.entries.joinToString(", ") { "${it.key} x${it.value}" })
        val envCount = counts[ENVIRONMENTAL_REVERB] ?: 0
        appendLine("$ENVIRONMENTAL_REVERB tersedia: " + if (envCount > 0) "ya ($envCount entri)" else "TIDAK (device tak melaporkan tipe ini)")
        rows.take(MAX_EFFECT_LINES).forEach { (e, label) ->
            appendLine("$label | ${e.name} | mode=${e.connectMode} | implementor=${e.implementor} | type=${e.typeUuid} | uuid=${e.uuid}")
        }
        if (rows.size > MAX_EFFECT_LINES) appendLine("(${rows.size - MAX_EFFECT_LINES} efek lain tak ditampilkan)")
    }
}
