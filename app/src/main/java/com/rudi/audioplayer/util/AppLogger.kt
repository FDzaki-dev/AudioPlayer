package com.rudi.audioplayer.util

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local-only diagnostic log. Every entry is written to a single file in this app's private
 * storage (never anywhere else) so a crash or a caught-but-swallowed error leaves a trace the
 * user can view and copy (Settings > Lanjutan > Log Diagnostik) instead of vanishing with
 * nothing to go on. Deliberately not a third-party crash SDK: this app has no INTERNET
 * permission and nothing it collects should ever need one — a remote crash reporter would
 * require adding that permission and would undercut the "everything stays on this device"
 * guarantee the app otherwise makes.
 *
 * Batch 22: a crash that happens before the app can ever reach Settings (e.g. on launch)
 * makes the private log above unreachable without root/ADB. On a fatal uncaught exception,
 * this also writes a standalone .txt into the public Documents/AudioPlayer/logs folder via
 * MediaStore (API 29+ only — no storage permission needed, scoped-storage apps can always
 * contribute new files to public collections) so it can be grabbed with any ordinary file
 * manager. Non-fatal errors (`AppLogger.e`) still only go to the private log — this is
 * specifically for the "app won't even open" case.
 */
object AppLogger {
    private const val LOG_FILE_NAME = "diagnostic_log.txt"

    // Once the file crosses this size, the oldest half of its lines is dropped — keeps the
    // log useful (recent-first context for whatever just went wrong) without growing forever.
    private const val MAX_LOG_BYTES = 200_000L

    // FIFO cap for the public Documents/AudioPlayer/logs folder — a crash loop must not fill
    // the user's Documents with an unbounded number of files.
    private const val MAX_CRASH_LOGS = 50
    private val CRASH_LOG_RELATIVE_PATH = "${Environment.DIRECTORY_DOCUMENTS}/AudioPlayer/logs"

    // Batch 586 — ApplicationExitInfo (API 30+; minSdk 31). Handler FATAL di atas HANYA melihat exception
    // Java; ANR, native crash, dan proses dimatikan sistem (memori/OEM) tidak melewatinya sehingga tak
    // meninggalkan jejak apa pun. Sistem sendiri mencatat alasan tiap proses mati — dibaca saat proses
    // berikutnya mulai. Riwayat bertahan antar proses; cap waktu terakhir yang sudah ditulis disimpan agar
    // tiap kematian dicatat sekali saja.
    private const val EXIT_PREFS_NAME = "exit_info_state"
    private const val KEY_LAST_EXIT_TS = "last_exit_ts"
    // Batch 603 — stempel (ms) crash terbaru yang SUDAH dilihat user di layar Log Diagnostik.
    private const val KEY_LAST_SEEN_CRASH_TS = "last_seen_crash_ts"
    private const val EXIT_HISTORY_MAX = 10
    private const val EXIT_REASON_FREEZER = 14 // Batch 680 — ApplicationExitInfo API 34
    private const val EXIT_REASON_PACKAGE_STATE_CHANGE = 15
    private const val EXIT_REASON_PACKAGE_UPDATED = 16
    private const val EXIT_TRACE_MAX_CHARS = 8000
    private val ABNORMAL_EXIT_REASONS = setOf(
        ApplicationExitInfo.REASON_UNKNOWN,
        ApplicationExitInfo.REASON_SIGNALED,
        ApplicationExitInfo.REASON_LOW_MEMORY,
        ApplicationExitInfo.REASON_CRASH,
        ApplicationExitInfo.REASON_CRASH_NATIVE,
        ApplicationExitInfo.REASON_ANR,
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
        ApplicationExitInfo.REASON_DEPENDENCY_DIED,
        ApplicationExitInfo.REASON_OTHER
    )

    private var logFile: File? = null
    private var appContext: Context? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    // Batch 601 — FIX balapan data: dulu `SimpleDateFormat` (TIDAK thread-safe) dipakai bersama oleh appendEntry()
    // (di bawah kunci) DAN writePublicCrashLog()/exportLogToDocuments() (tanpa kunci, dari thread yang sedang crash).
    // Log bersamaan dengan crash bisa merusak teks tanggal atau melempar exception di dalam crash handler itu
    // sendiri. `DateTimeFormatter` immutable + thread-safe; pola dan hasil teks identik (Locale.ROOT = digit ASCII);
    // zona waktu dibaca saat dipanggil via LocalDateTime.now().
    private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
    private val fileStampFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.ROOT)

    /** Call once from Application.onCreate(). Safe to call more than once (no-ops after the first). */
    @Synchronized
    fun init(context: Context) {
        if (logFile != null) return
        appContext = context.applicationContext
        logFile = File(context.applicationContext.filesDir, LOG_FILE_NAME)

        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                appendEntry("FATAL", "Uncaught di thread '${thread.name}': ${Log.getStackTraceString(throwable)}")
            }
            runCatching { writePublicCrashLog(thread, throwable) }
            // Always defer to whatever handler existed before (or terminate normally if there
            // was none) — this logger only ever observes a crash, never changes how it's handled.
            previousHandler?.uncaughtException(thread, throwable) ?: Runtime.getRuntime().exit(2)
        }

        logPreviousExits(context.applicationContext)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        val detail = if (throwable != null) "$message: ${Log.getStackTraceString(throwable)}" else message
        appendEntry("ERROR", "[$tag] $detail")
    }

    fun w(tag: String, message: String) {
        Log.w(tag, message)
        appendEntry("WARN", "[$tag] $message")
    }

    /** Full current log contents, or an empty string if nothing has been recorded yet.
     *
     * Batch 595 — urutan TERBARU DI ATAS (descending, per ENTRI; lihat [LogOrder]). Berkas di disk tetap
     * append-only; satu-satunya pembaca (layar Log Diagnostik, salin, ekspor "Repack ke Dokumen") otomatis
     * ikut karena semuanya lewat fungsi ini. */
    fun readLog(): String {
        val raw = logFile?.takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrDefault("") } ?: ""
        return LogOrder.newestFirst(raw)
    }

    fun clearLog() {
        runCatching { logFile?.writeText("") }
    }

    // FIFO cap for exported log_*.txt files in the same public folder — mirrors the crash-log
    // retention policy so manual exports can't grow the Documents folder unbounded either.
    private const val MAX_EXPORT_LOGS = 20

    /** Repacks the current in-app diagnostic log into a standalone log_<timestamp>.txt file inside
     * the public Documents/AudioPlayer/logs folder (same folder crash reports use via MediaStore,
     * API 29+, no storage permission needed) so it can be pulled off with any file manager instead
     * of only living in the clipboard. Returns true on success, false if there's nothing to export
     * or the write failed. */
    fun exportLogToDocuments(context: Context): Boolean {
        val text = readLog()
        if (text.isBlank()) return false
        return runCatching {
            val fileName = "log_${LocalDateTime.now().format(fileStampFormat)}_${UUID.randomUUID()}.txt"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, CRASH_LOG_RELATIVE_PATH)
            }
            val resolver = context.applicationContext.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return false
            resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
            enforceExportLogRetention(context)
            true
        }.getOrDefault(false)
    }

    /** Keeps only the newest [MAX_EXPORT_LOGS] exported log_*.txt files — same FIFO idea as
     * [enforceCrashLogRetention], scoped to the "log_" prefix so it never touches crash_*.txt. */
    private fun enforceExportLogRetention(context: Context) {
        val resolver = context.applicationContext.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("$CRASH_LOG_RELATIVE_PATH/", "log_%.txt")
        val ids = mutableListOf<Long>()
        resolver.query(collection, projection, selection, selectionArgs, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            while (cursor.moveToNext()) ids.add(cursor.getLong(idCol))
        }
        if (ids.size <= MAX_EXPORT_LOGS) return
        for (id in ids.drop(MAX_EXPORT_LOGS)) {
            runCatching { resolver.delete(ContentUris.withAppendedId(collection, id), null, null) }
        }
    }

    @Synchronized
    private fun appendEntry(level: String, message: String) {
        val file = logFile ?: return
        runCatching {
            file.appendText("${LocalDateTime.now().format(dateFormat)} $level $message\n")
            if (file.length() > MAX_LOG_BYTES) trim(file)
        }
    }

    // Batch 679 — pangkas per ENTRI berbasis ukuran (lihat LogOrder.keepNewestHalf): tak lagi memotong entri multi-baris di tengah
    // (kepala exception hilang) dan tak lagi menyisakan >200 KB hanya karena baris-baris panjang.
    private fun trim(file: File) {
        runCatching {
            file.writeText(LogOrder.keepNewestHalf(file.readText()))
        }
    }

    /** Batch 586 — menulis ke log diagnostik alasan kematian proses SEBELUMNYA yang belum pernah dicatat,
     * persis seperti yang dilaporkan sistem (`ApplicationExitInfo`): alasan, status, importance, pss/rss,
     * deskripsi mentah; untuk ANR ditambah awal berkas trace-nya (teks). Tanpa tafsir buatan. Dijalankan di
     * Dispatchers.IO (panggilan ke ActivityManager + baca trace), dibungkus `runCatching` supaya kegagalan
     * pencatat tak pernah menjatuhkan aplikasi. */
    private fun logPreviousExits(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    ?: return@runCatching
                val prefs = context.getSharedPreferences(EXIT_PREFS_NAME, Context.MODE_PRIVATE)
                val lastTs = prefs.getLong(KEY_LAST_EXIT_TS, 0L)
                val fresh = manager.getHistoricalProcessExitReasons(context.packageName, 0, EXIT_HISTORY_MAX)
                    .filter { it.timestamp > lastTs }
                    .sortedBy { it.timestamp }
                for (info in fresh) appendExitInfo(info)
                fresh.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong(KEY_LAST_EXIT_TS, it).apply() }
            }
        }
    }

    private fun appendExitInfo(info: ApplicationExitInfo) {
        val exitTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date(info.timestamp))
        val trace = if (info.reason == ApplicationExitInfo.REASON_ANR) readExitTrace(info) else null
        val message = buildString {
            append("[ApplicationExitInfo] waktu_mati=").append(exitTime)
            append(" alasan=").append(exitReasonName(info.reason))
            append(" status=").append(info.status)
            append(" importance=").append(exitImportanceName(info.importance))
            append(" pid=").append(info.pid)
            append(" proses=").append(info.processName)
            append(" pss_kb=").append(info.pss)
            append(" rss_kb=").append(info.rss)
            append(" deskripsi=").append(info.description ?: "-")
            if (trace != null) append("\n--- trace ANR (awal, maks ").append(EXIT_TRACE_MAX_CHARS).append(" karakter) ---\n").append(trace)
        }
        appendEntry(if (info.reason in ABNORMAL_EXIT_REASONS) "ERROR" else "WARN", message)
    }

    private fun readExitTrace(info: ApplicationExitInfo): String? = runCatching {
        info.traceInputStream?.bufferedReader()?.use { reader ->
            val buffer = CharArray(EXIT_TRACE_MAX_CHARS)
            var total = 0
            while (total < EXIT_TRACE_MAX_CHARS) {
                val n = reader.read(buffer, total, EXIT_TRACE_MAX_CHARS - total)
                if (n < 0) break
                total += n
            }
            if (total > 0) String(buffer, 0, total) else null
        }
    }.getOrNull()

    private fun exitReasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_UNKNOWN -> "UNKNOWN"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        // Batch 680 — konstanta API 34 (log v679: `alasan=KODE_16` = "stop ... due to installPackageLI"). minSdk 31 + nama konstanta
        // tak bisa diverifikasi offline -> angka literal (nilai AOSP: FREEZER=14, PACKAGE_STATE_CHANGE=15, PACKAGE_UPDATED=16).
        EXIT_REASON_FREEZER -> "FREEZER"
        EXIT_REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
        EXIT_REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
        else -> "KODE_$reason"
    }

    private fun exitImportanceName(importance: Int): String = when (importance) {
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "FOREGROUND"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "FOREGROUND_SERVICE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "VISIBLE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE -> "PERCEPTIBLE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE -> "SERVICE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "CACHED"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_GONE -> "GONE"
        else -> "KODE_$importance"
    }

    /** Writes a standalone crash report to the public Documents/AudioPlayer/logs folder so it's
     * reachable with a normal file manager even if the app can no longer be opened at all.
     *
     * Batch 34: brought in line with the original crash-logger spec, which this had drifted from —
     * filename now carries a UUID (two crashes in the same second no longer overwrite each other),
     * content now includes app version + OS + device model (not just thread/stacktrace, which alone
     * isn't enough to tell which build or which device a report came from), and a FIFO sweep now
     * caps this folder at 50 files instead of growing forever. */
    private fun writePublicCrashLog(thread: Thread, throwable: Throwable) {
        val context = appContext ?: return
        val fileName = "crash_${LocalDateTime.now().format(fileStampFormat)}_${UUID.randomUUID()}.txt"
        val versionInfo = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrDefault("unknown")
        val content = "Waktu: ${LocalDateTime.now().format(dateFormat)}\n" +
            "Versi Aplikasi: $versionInfo\n" +
            "OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
            "Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Thread: ${thread.name}\n\n" +
            Log.getStackTraceString(throwable)

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, CRASH_LOG_RELATIVE_PATH)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
        runCatching { enforceCrashLogRetention(context) }
    }

    /** Keeps only the newest [MAX_CRASH_LOGS] files in the public crash-log folder, oldest first
     * out — a crash loop (the exact scenario this logger exists for) must not fill the user's
     * Documents folder with an unbounded number of files. */
    private fun enforceCrashLogRetention(context: Context) {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("$CRASH_LOG_RELATIVE_PATH/", "crash_%.txt")
        val ids = mutableListOf<Long>()
        resolver.query(collection, projection, selection, selectionArgs, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            while (cursor.moveToNext()) ids.add(cursor.getLong(idCol))
        }
        if (ids.size <= MAX_CRASH_LOGS) return
        for (id in ids.drop(MAX_CRASH_LOGS)) {
            runCatching {
                resolver.delete(ContentUris.withAppendedId(collection, id), null, null)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Batch 603 — adaptasi `CrashLogger` (sisi BACA crash) + `DebugLogExporter` (ekspor logcat) Boomly.
    // Sisi TULIS crash (UUID, FIFO 50, versi/OS/perangkat) SUDAH ada di writePublicCrashLog() di atas.
    // ---------------------------------------------------------------------------------------------

    private const val MAX_DEBUG_EXPORTS = 10
    private const val LOGCAT_TIMEOUT_MS = 20_000L
    private const val LOGCAT_EXIT_WAIT_MS = 2_000L
    // Folder SENGAJA dipisah dari `.../logs` (crash_*/log_*): pembaca crash di bawah memfilter folder itu.
    private val DEBUG_LOG_RELATIVE_PATH = "${Environment.DIRECTORY_DOCUMENTS}/AudioPlayer/debug"
    private val DEBUG_HEADER_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT)

    /** Referensi satu berkas crash di `Documents/AudioPlayer/logs` (lewat MediaStore), supaya pemanggil (layar Log
     *  Diagnostik) tak perlu tahu cara membacanya. */
    data class CrashLogEntry(
        val displayName: String,
        val lastModifiedMillis: Long,
        private val uri: Uri
    ) {
        /** Isi berkas; string kosong bila gagal dibaca (tak pernah melempar). */
        fun readText(context: Context): String = runCatching {
            context.applicationContext.contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() } ?: ""
        }.getOrDefault("")
    }

    /** Berkas crash PALING BARU, atau null bila belum pernah ada crash / pembacaan gagal.
     *
     *  Seluruh isi dibungkus `runCatching` (pelajaran insiden nyata Boomly Batch 29: ContentProvider OEM menolak
     *  query dengan cara tak terduga dan, dipanggil sinkron dari UI, membuat app crash-loop saat startup) dan
     *  `sortOrder` TANPA klausa `LIMIT` (tidak valid di semua ContentProvider: Infinix/SDK 36 menolak dengan
     *  `Invalid token LIMIT`) — cukup `moveToFirst()` dari hasil DESC, datanya maksimal 50 baris (retensi FIFO).
     *  Blocking (query MediaStore): panggil dari `Dispatchers.IO`. */
    fun latestCrashLog(context: Context): CrashLogEntry? = runCatching {
        val resolver = context.applicationContext.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("$CRASH_LOG_RELATIVE_PATH/", "crash_%.txt")
        resolver.query(collection, projection, selection, selectionArgs, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")
            ?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME))
                // DATE_MODIFIED MediaStore dalam DETIK (epoch), BUKAN milis — dikali 1000 agar sebanding dengan
                // System.currentTimeMillis()/File.lastModified().
                val seconds = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED))
                CrashLogEntry(name, seconds * 1000L, ContentUris.withAppendedId(collection, id))
            }
    }.getOrNull()

    /** True bila [entry] lebih baru dari crash terakhir yang sudah dilihat user. */
    fun isCrashUnseen(context: Context, entry: CrashLogEntry): Boolean = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(EXIT_PREFS_NAME, Context.MODE_PRIVATE)
        entry.lastModifiedMillis > prefs.getLong(KEY_LAST_SEEN_CRASH_TS, 0L)
    }.getOrDefault(false)

    /** True bila ada crash log yang lebih baru dari terakhir kali user melihatnya. Blocking: panggil dari IO. */
    fun hasUnseenCrash(context: Context): Boolean {
        val latest = latestCrashLog(context) ?: return false
        return isCrashUnseen(context, latest)
    }

    /** Tandai crash terbaru sebagai sudah dilihat. Blocking: panggil dari IO. */
    fun markCrashSeen(context: Context) {
        val latest = latestCrashLog(context) ?: return
        runCatching {
            context.applicationContext.getSharedPreferences(EXIT_PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_SEEN_CRASH_TS, latest.lastModifiedMillis).apply()
        }
    }

    /** Hapus semua crash_*.txt milik app di folder log publik. Gagal -> diam (tak pernah melempar). */
    fun deleteAllCrashLogs(context: Context) {
        runCatching {
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            context.applicationContext.contentResolver.delete(
                MediaStore.Files.getContentUri("external"),
                selection,
                arrayOf("$CRASH_LOG_RELATIVE_PATH/", "crash_%.txt")
            )
        }
    }

    /** Hasil ekspor debug: [path] tampilan berkas, [headline] ringkasan triase satu baris untuk banner UI. */
    data class DebugExport(val path: String, val headline: String)

    /** Ekspor satu berkas "debug" lengkap ke `Documents/AudioPlayer/debug/` (MediaStore, tanpa izin storage). Batch 733 = laporan v2
     *  ([DebugLogFormat.buildReport]): header, daftar isi bernomor-baris, TRIASE logcat ([LogTriage]: status, sesi proses, temuan
     *  + petunjuk + cuplikan konteks), snapshot perangkat, efek audio, log diagnostik aplikasi, dumpsys (bila izin DUMP/Shizuku ada,
     *  [DumpsysCollector]), W/E/F yang terdorong keluar dari ekor, lalu logcat MILIK APLIKASI SENDIRI (tanpa izin `READ_LOGS`,
     *  derau disaring, baris identik beruntun dilipat). Logcat dibaca PALING AKHIR agar memuat log dumpsys/ekspor itu sendiri; gagal
     *  baca logcat tidak lagi menggagalkan ekspor (status TRIASE memuat alasannya). Blocking: panggil dari `Dispatchers.IO`.
     *  Return null bila gagal menulis berkas (tak pernah melempar). */
    fun exportDebugLogToDocuments(context: Context): DebugExport? {
        val appContext = context.applicationContext
        return runCatching {
            val header = buildDebugHeader(appContext)
            val snapshot = readDeviceSnapshot(appContext)
            val effects = readAvailableEffects()
            val diagnostic = DebugLogFormat.buildDiagnosticSection(readLog(), DebugLogFormat.DIAGNOSTIC_MAX_LINES)
            val dumpsys = runCatching { DumpsysCollector.collectSections(appContext) }.getOrDefault(emptyList())
            val logcat = collectOwnLogcat()
            val sections = buildList {
                add(DebugLogFormat.Section("TRIASE", DebugLogFormat.buildTriageSection(logcat)))
                add(DebugLogFormat.Section("SNAPSHOT PERANGKAT", DebugLogFormat.buildSnapshotSection(snapshot)))
                add(DebugLogFormat.Section("EFEK AUDIO", effects))
                add(DebugLogFormat.Section("LOG DIAGNOSTIK APLIKASI", diagnostic))
                if (dumpsys.isNotEmpty()) add(DebugLogFormat.Section("DUMPSYS", dumpsys.joinToString("")))
                DebugLogFormat.buildOlderSection(logcat)?.let { add(DebugLogFormat.Section("W/E/F LEBIH LAMA DARI EKOR", it)) }
                add(DebugLogFormat.Section("LOGCAT", DebugLogFormat.buildLogcatSection(logcat)))
            }
            val report = DebugLogFormat.buildReport(header, sections)
            val fileName = DebugLogFormat.fileName(LocalDateTime.now())
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, DEBUG_LOG_RELATIVE_PATH)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return@runCatching null
            val written = resolver.openOutputStream(uri)?.use { it.write(report.toByteArray(Charsets.UTF_8)) }
            if (written == null) {
                // Baris sudah terdaftar tapi isi gagal ditulis: buang agar tak tertinggal berkas kosong.
                runCatching { resolver.delete(uri, null, null) }
                return@runCatching null
            }
            runCatching { enforceDebugLogRetention(appContext) }
            DebugExport("$DEBUG_LOG_RELATIVE_PATH/$fileName", DebugLogFormat.headline(logcat))
        }.getOrElse { error ->
            e("AppLogger", "Ekspor log debug gagal", error)
            null
        }
    }

    /** Hasil ekspor logcat mentah: berkas tersimpan, atau alasan gagal apa adanya. */
    sealed interface RawLogcatExport {
        data class Saved(val path: String, val summary: String) : RawLogcatExport
        data class Failed(val reason: String) : RawLogcatExport
    }

    /** Batch 734 — ekspor logcat BERDIRI SENDIRI ke `Documents/AudioPlayer/debug/`: isi berkas = keluaran
     *  `logcat -d -v threadtime` apa adanya, tanpa header, triase, dumpsys, penyaringan, atau pelipatan. Dialirkan
     *  baris per baris (buffered), tidak dimuat utuh ke memori. Berkas tanpa isi / gagal baca dihapus lagi.
     *  Blocking: panggil dari `Dispatchers.IO`. Tak pernah melempar. */
    fun exportRawLogcatToDocuments(context: Context): RawLogcatExport {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        var created: Uri? = null
        return try {
            val fileName = DebugLogFormat.rawFileName(LocalDateTime.now())
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, DEBUG_LOG_RELATIVE_PATH)
            }
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
                ?: return RawLogcatExport.Failed("MediaStore menolak membuat berkas")
            created = uri
            val stream = resolver.openOutputStream(uri)
            if (stream == null) {
                runCatching { resolver.delete(uri, null, null) }
                return RawLogcatExport.Failed("berkas tujuan tidak bisa dibuka")
            }
            var lines = 0
            var bytes = 0L
            val source = stream.buffered().use { out ->
                streamLogcat { line ->
                    val data = line.toByteArray(Charsets.UTF_8)
                    out.write(data)
                    out.write('\n'.code)
                    lines++
                    bytes += data.size + 1
                }
            }
            val problem = DebugLogFormat.rawProblem(source, lines)
            if (problem != null) {
                runCatching { resolver.delete(uri, null, null) }
                RawLogcatExport.Failed(problem)
            } else {
                runCatching { enforceDebugLogRetention(appContext, DebugLogFormat.RAW_FILE_PREFIX) }
                RawLogcatExport.Saved("$DEBUG_LOG_RELATIVE_PATH/$fileName", DebugLogFormat.rawSummary(source, lines, bytes))
            }
        } catch (ex: Exception) {
            created?.let { uri -> runCatching { resolver.delete(uri, null, null) } }
            e("AppLogger", "Ekspor logcat mentah gagal", ex)
            RawLogcatExport.Failed("${ex.javaClass.simpleName}: ${ex.message.orEmpty()}")
        }
    }

    private fun buildDebugHeader(context: Context): List<String> {
        val versionInfo = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrDefault("unknown")
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return listOf(
            "SONIX debug log (laporan v2)",
            "waktu: ${ZonedDateTime.now().format(DEBUG_HEADER_TIME)}",
            "versi aplikasi: $versionInfo (${if (debuggable) "debuggable" else "release"})",
            "perangkat: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}, " +
                "patch keamanan ${Build.VERSION.SECURITY_PATCH})",
            "build: ${Build.FINGERPRINT}",
            "catatan: baris banjir AudioEffect command()/commandExecuted()/getParameter dan derau UI (VRI, DecorView, dst.) disaring; " +
                "baris identik beruntun dilipat; mulai dari bagian [1] TRIASE"
        )
    }

    /** Keadaan perangkat/proses SAAT ekspor (bukti memori, termal, hemat daya, penyimpanan, layar). Tiap baris gagal-aman. */
    private fun readDeviceSnapshot(context: Context): List<String> {
        val rows = ArrayList<String>()
        fun row(label: String, value: () -> String) {
            rows.add(DebugLogFormat.snapshotLine(label, runCatching(value).getOrElse { "(gagal: ${it.javaClass.simpleName})" }))
        }
        row("proses") {
            val uptime = SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime()
            "pid=${android.os.Process.myPid()} | hidup ${DebugLogFormat.formatDuration(uptime)} sejak proses dimulai"
        }
        row("memori sistem") {
            val manager = context.getSystemService(ActivityManager::class.java)
            val info = ActivityManager.MemoryInfo()
            manager?.getMemoryInfo(info)
            "bebas ${DebugLogFormat.formatBytes(info.availMem)} dari ${DebugLogFormat.formatBytes(info.totalMem)} | " +
                "ambang rendah ${DebugLogFormat.formatBytes(info.threshold)} | memori rendah=${if (info.lowMemory) "YA" else "tidak"}"
        }
        row("heap app") {
            val rt = Runtime.getRuntime()
            "java ${DebugLogFormat.formatBytes(rt.totalMemory() - rt.freeMemory())} dari maks ${DebugLogFormat.formatBytes(rt.maxMemory())} | " +
                "native ${DebugLogFormat.formatBytes(Debug.getNativeHeapAllocatedSize())}"
        }
        row("penyimpanan data") {
            val stat = StatFs(Environment.getDataDirectory().path)
            "bebas ${DebugLogFormat.formatBytes(stat.availableBytes)} dari ${DebugLogFormat.formatBytes(stat.totalBytes)}"
        }
        row("daya") {
            val power = context.getSystemService(PowerManager::class.java)
            "hemat daya=${if (power?.isPowerSaveMode == true) "YA" else "tidak"} | " +
                "termal=${DebugLogFormat.thermalName(power?.currentThermalStatus ?: -1)} | " +
                "bebas optimasi baterai=${if (power?.isIgnoringBatteryOptimizations(context.packageName) == true) "ya" else "tidak"}"
        }
        row("layar & tampilan") {
            val metrics = context.resources.displayMetrics
            "${metrics.widthPixels}x${metrics.heightPixels} px @ ${metrics.densityDpi} dpi | skala font ${context.resources.configuration.fontScale}"
        }
        row("lokal & zona") { "${Locale.getDefault().toLanguageTag()} | ${TimeZone.getDefault().id}" }
        row("ABI") { Build.SUPPORTED_ABIS.joinToString(", ") }
        return rows
    }

    /** `AudioEffect.queryEffects()` (API publik, tanpa izin): SEMUA efek yang dilaporkan perangkat. Gagal aman:
     *  galat -> bagian berisi alasan, laporan tetap terbit. */
    private fun readAvailableEffects(): String = try {
        val infos = AudioEffect.queryEffects()?.map { d ->
            DebugLogFormat.EffectInfo(
                typeUuid = d.type?.toString().orEmpty(),
                uuid = d.uuid?.toString().orEmpty(),
                connectMode = d.connectMode.orEmpty(),
                name = d.name.orEmpty(),
                implementor = d.implementor.orEmpty()
            )
        }
        DebugLogFormat.buildEffectsSection(infos, null)
    } catch (ex: Exception) {
        w("AppLogger", "queryEffects gagal: ${ex.javaClass.simpleName}: ${ex.message.orEmpty()}")
        DebugLogFormat.buildEffectsSection(null, "${ex.javaClass.simpleName}: ${ex.message.orEmpty()}")
    }

    /** Satu aliran logcat dibaca [LogTriage.Collector] (derau dibuang, duplikat dilipat, temuan dihitung atas SELURUH
     *  buffer, ekor [DebugLogFormat.MAX_LINES] baris) untuk laporan lengkap. */
    private fun collectOwnLogcat(): LogTriage.Result {
        val collector = LogTriage.Collector(DebugLogFormat.MAX_LINES, DebugLogFormat::isNoiseEntry, android.os.Process.myPid())
        val source = streamLogcat(collector::accept)
        return collector.finish(source)
    }

    /** `logcat -d -v threadtime` (pid + tid per baris) berhenti sendiri setelah mencetak buffer; batas waktu [LOGCAT_TIMEOUT_MS]
     *  menjaga ekspor tak menggantung. Tiap baris diteruskan ke [onLine]. Tak pernah melempar: galat (termasuk dari
     *  [onLine]) dicatat di [LogTriage.Source]. */
    private fun streamLogcat(onLine: (String) -> Unit): LogTriage.Source {
        val timedOut = AtomicBoolean(false)
        return try {
            val process = ProcessBuilder("logcat", "-d", "-v", "threadtime").redirectErrorStream(true).start()
            val watchdog = Thread({
                try {
                    Thread.sleep(LOGCAT_TIMEOUT_MS)
                    timedOut.set(true)
                    process.destroy()
                } catch (ignored: InterruptedException) {
                    // Selesai tepat waktu: pengawas dibatalkan.
                }
            }, "logcat-timeout").apply { isDaemon = true }
            watchdog.start()
            try {
                process.inputStream.bufferedReader().use { reader -> reader.forEachLine(onLine) }
                val exited = runCatching { process.waitFor(LOGCAT_EXIT_WAIT_MS, TimeUnit.MILLISECONDS) }.getOrDefault(false)
                LogTriage.Source(
                    exitCode = if (exited) runCatching { process.exitValue() }.getOrNull() else null,
                    timedOut = timedOut.get()
                )
            } finally {
                watchdog.interrupt()
                process.destroy()
            }
        } catch (ex: Exception) {
            LogTriage.Source(
                timedOut = timedOut.get(),
                error = if (timedOut.get()) null else "${ex.javaClass.simpleName}: ${ex.message.orEmpty()}"
            )
        }
    }

    /** Simpan [MAX_DEBUG_EXPORTS] berkas terbaru per [prefix] saja (pola sama retensi log/crash di atas). */
    private fun enforceDebugLogRetention(context: Context, prefix: String = DebugLogFormat.FILE_PREFIX) {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("$DEBUG_LOG_RELATIVE_PATH/", "$prefix%.txt")
        val ids = mutableListOf<Long>()
        resolver.query(collection, projection, selection, selectionArgs, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            while (cursor.moveToNext()) ids.add(cursor.getLong(idCol))
        }
        if (ids.size <= MAX_DEBUG_EXPORTS) return
        for (id in ids.drop(MAX_DEBUG_EXPORTS)) {
            runCatching { resolver.delete(ContentUris.withAppendedId(collection, id), null, null) }
        }
    }
}
