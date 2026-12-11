package com.rudi.audioplayer.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.Size
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import coil3.size.pxOrElse
import coil3.toAndroidUri
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import coil3.Uri as CoilUri

/**
 * Batch 68: root cause of the "album art hilang semua" regression shipped in Batch 67.
 *
 * Batch 67 pointed [com.rudi.audioplayer.ui.Utils.AlbumArt] at `song.uri` (the song's OWN
 * audio content URI, e.g. content://media/external/audio/media/$id) instead of the old
 * per-album cache URI. That part was correct — but `AlbumArt` hands that URI to Coil's
 * default pipeline as an image `model`. Coil's built-in `ContentUriFetcher` opens the URI
 * and decodes the raw bytes with `BitmapFactory`/`ImageDecoder`, which only works for URIs
 * that ARE images. `song.uri` is an audio file; decoding its bytes as a bitmap fails for
 * every single song, so Coil's `error{}` callback fired everywhere (Library/Home/
 * MiniPlayerBar/NowPlaying) and the "no cover" music-note icon replaced all artwork —
 * matching exactly what shipped. This was silent because `AlbumArt`'s `error{}` fallback
 * was designed to also cover songs that genuinely have no embedded art, so a 100% failure
 * rate looked the same as "working as intended" without a device check (which Batch 67's
 * own notes flagged as not yet done).
 *
 * The 3 non-Coil call sites Batch 67 also touched (widget/[com.rudi.audioplayer.playback.PlaybackService],
 * [com.rudi.audioplayer.playback.AccentColorExtractor]) never had this bug — they call
 * `contentResolver.loadThumbnail()` directly instead of going through Coil, which is exactly
 * why widget/notification/accent-color art kept working while on-screen UI art broke.
 *
 * Fix: intercept audio content URIs before Coil's default fetcher and extract the embedded
 * artwork the same way those 3 call sites already do, so Coil gets an actual [Bitmap] instead
 * of raw audio bytes.
 *
 * Batch 425 (Coil 2.6.0 -> 3.6.2 migration): `AlbumArt` still passes a plain `android.net.Uri`
 * as `model` (untouched, ZERO-REFACTOR) — Coil 3's built-in `AndroidUriMapper` runs first and
 * maps that to a `coil3.Uri` before any Fetcher.Factory is consulted, so this Factory must now
 * match on `coil3.Uri`, NOT `android.net.Uri`, or it silently never claims the data and every
 * song falls through to Coil's default fetcher again — same failure shape as the Batch 68
 * regression this class exists to fix, just with a different trigger. `data.toAndroidUri()`
 * converts back so `loadThumbnail()`'s `ContentResolver` call is untouched below.
 */
class AudioArtFetcher(
    private val uri: android.net.Uri,
    private val context: Context,
    private val targetEdgePx: Int = ArtThumbSize.MAX_EDGE_PX
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val key = uri.toString()
        if (MISSING_ART.isMissing(key)) throw FileNotFoundException("Tidak ada artwork tertanam di $uri")
        // Batch 741 — pintu masuk: paling banyak [LOAD_PARALLELISM] `loadThumbnail` berjalan bersamaan. Permintaan yang
        // MENUNGGU di sini ikut dibatalkan Coil begitu barisnya keluar layar (gulir cepat), jadi tak pernah dikerjakan.
        val bitmap = LOAD_GATE.withPermit {
            // Dicek ulang: permintaan lain untuk lagu yang sama bisa saja sudah gagal selama kita menunggu giliran.
            if (MISSING_ART.isMissing(key)) null else loadEmbeddedArt(key)
        } ?: throw FileNotFoundException("Tidak ada artwork tertanam di $uri")
        return ImageFetchResult(
            image = BitmapDrawable(context.resources, bitmap).asImage(),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    // Batch 402: pre-Q MediaMetadataRetriever fallback removed — minSdk 31 (Batch 290)
    // guarantees API>=29 on every installable device, so that branch was unreachable dead code
    // (loadThumbnail() is the only path that has ever actually run).
    //
    // Batch 741 — tiga perubahan, semuanya untuk gulir cepat di tab Library (log v740, Infinix X6855 / Android 16):
    // (1) ukuran minta = ukuran tampilan ([ArtThumbSize.edgeFor]) bukan selalu 512 px: baris 48dp (~119 px) dulu menerima
    //     bitmap 512x512 (1 MB, diunggah ke GPU saat pertama digambar) dan cache memori Coil cepat habis;
    // (2) [CancellationSignal] disambung ke coroutine: baris yang sudah keluar layar membatalkan `loadThumbnail` yang sedang
    //     jalan (dulu blocking tanpa pembatalan -> semua permintaan basi tetap dikerjakan sampai selesai);
    // (3) lagu TANPA sampul (14 dari 14 baris pertama di log, `embeddedPicture: null`) dulu mengulang IPC + decoder +
    //     exception tiap baris masuk komposisi lagi, ditambah probe diagnostik `ArtFailureLog.report` (MediaMetadataRetriever
    //     pada berkas hingga 36 MB, 1x per URI sampai 24 URI) tepat di detik-detik pertama gulir. Probe sudah menjawab
    //     pertanyaannya (lihat catatan Batch 622 + PROJECT_STATE Batch 741) dan dicabut dari jalur ini; hasil gagal kini
    //     diingat di [MISSING_ART] (TTL [MISSING_ART_TTL_MS]) sehingga gagal berikutnya instan.
    private suspend fun loadEmbeddedArt(key: String): Bitmap? {
        val signal = CancellationSignal()
        val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause != null) signal.cancel()
        }
        return try {
            context.contentResolver.loadThumbnail(uri, Size(targetEdgePx, targetEdgePx), signal)
        } catch (e: Exception) {
            // Dibatalkan (baris keluar layar) BUKAN berarti lagu tanpa sampul: lempar CancellationException, jangan di-cache.
            currentCoroutineContext().ensureActive()
            // Lagu TANPA sampul memang melempar di sini (normal, tak dicatat).
            MISSING_ART.markMissing(key)
            null
        } finally {
            handle?.dispose()
        }
    }

    /** Only claims audio URIs, so this never intercepts a real image model if one is ever added. */
    class Factory(private val context: Context) : Fetcher.Factory<CoilUri> {
        override fun create(data: CoilUri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val androidUri = data.toAndroidUri()
            if (androidUri.scheme != "content") return null
            if (!isAudioUri(androidUri)) return null
            val requestedPx = maxOf(options.size.width.pxOrElse { 0 }, options.size.height.pxOrElse { 0 })
            return AudioArtFetcher(androidUri, context, ArtThumbSize.edgeFor(requestedPx))
        }

        private fun isAudioUri(uri: android.net.Uri): Boolean {
            // Batch 741 — jalur cepat: URI audio MediaStore (`content://media/<volume>/audio/media/<id>`) PASTI audio,
            // jadi IPC `getType` per baris dilewati. Sumber lain (mis. folder kustom lewat DocumentsProvider) tetap dicek.
            val segments = uri.pathSegments
            if (uri.authority == MediaStore.AUTHORITY && segments.size >= 3 && segments[1] == "audio" && segments[2] == "media") {
                return true
            }
            val mimeType = try {
                context.contentResolver.getType(uri)
            } catch (e: Exception) {
                null
            }
            return mimeType != null && mimeType.startsWith("audio/")
        }
    }

    private companion object {
        /** Jumlah `loadThumbnail` yang boleh berjalan bersamaan (sisanya antre dan bisa dibatalkan). */
        const val LOAD_PARALLELISM = 3

        /** Lama lagu tanpa sampul diingat; berkas yang diubah di luar app muncul lagi sampulnya setelah ini. */
        const val MISSING_ART_TTL_MS = 10 * 60 * 1000L

        const val MISSING_ART_MAX_ENTRIES = 4096

        val LOAD_GATE = Semaphore(LOAD_PARALLELISM)
        val MISSING_ART = MissingArtCache(MISSING_ART_TTL_MS, MISSING_ART_MAX_ENTRIES)
    }
}

/**
 * Batch 741 — sisi bitmap sampul yang diminta ke `loadThumbnail` (fungsi murni, diuji di JVM). Ukuran tampilan dibulatkan
 * KE ATAS ke kelipatan 64 px (min 128, maks 512): baris daftar (48dp) dan mini player (44dp) jatuh ke ember yang sama
 * sehingga satu bitmap di cache memori Coil melayani keduanya, sedangkan tampilan besar (hero Now Playing) tetap 512 seperti
 * sebelumnya. Ukuran tak diketahui (<= 0) = 512 (perilaku lama).
 */
internal object ArtThumbSize {
    const val MIN_EDGE_PX = 128
    const val MAX_EDGE_PX = 512
    private const val STEP_PX = 64

    fun edgeFor(requestedPx: Int): Int = when {
        requestedPx <= 0 -> MAX_EDGE_PX
        requestedPx >= MAX_EDGE_PX -> MAX_EDGE_PX
        else -> (((requestedPx + STEP_PX - 1) / STEP_PX) * STEP_PX).coerceAtLeast(MIN_EDGE_PX)
    }
}

/**
 * Batch 741 — ingatan sementara "URI ini tidak punya sampul yang bisa dimuat" (murni, diuji di JVM dengan jam palsu).
 * Coil tidak menyimpan kegagalan di cache memorinya, jadi tanpa ini tiap baris lagu tanpa sampul yang masuk komposisi lagi
 * mengulang IPC ke MediaProvider + decoder + exception. Entri kedaluwarsa setelah [ttlMs] dan seluruh tabel dikosongkan bila
 * melewati [maxEntries] (batas memori; kehilangan isi hanya berarti satu percobaan ulang).
 */
internal class MissingArtCache(
    private val ttlMs: Long,
    private val maxEntries: Int,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val missingSince = ConcurrentHashMap<String, Long>()

    fun isMissing(key: String): Boolean {
        val since = missingSince[key] ?: return false
        if (clock() - since < ttlMs) return true
        missingSince.remove(key, since)
        return false
    }

    fun markMissing(key: String) {
        if (missingSince.size >= maxEntries) missingSince.clear()
        missingSince[key] = clock()
    }
}

/**
 * Batch 621 — instrumentasi FAKTA MENTAH untuk `ImageDecoder$DecodeException: Failed to create image decoder with
 * message 'unimplemented'` dari `ContentResolver.loadThumbnail` (log 8-9 Nov: WidgetUpdater x23, SongArtBitmapLoader x6,
 * AccentColorExtractor x2). Pesan aslinya TIDAK memuat URI/format sehingga akarnya tak bisa ditentukan dari log.
 * Kini, tiap kegagalan decoder diprobe SEKALI per URI (maks [MAX_PROBES] URI per proses, supaya log/CPU tak membengkak):
 * nama+ukuran+mime berkas audio, ukuran + magic byte sampul tertanam (`MediaMetadataRetriever.embeddedPicture`), hasil
 * `BitmapFactory` (bounds) dan `ImageDecoder` pada byte yang sama. Murni pencatatan: TIDAK mengubah hasil pemanggil,
 * TIDAK melempar. Blocking I/O — semua pemanggil sudah berjalan di thread latar (tempat `loadThumbnail` dipanggil).
 */
object ArtFailureLog {
    private const val TAG = "ArtFailure"
    private const val MAX_PROBES = 24
    private const val MAGIC_BYTES = 16
    private const val SAMPLE_SIZE = 8
    private const val BYTE_MASK = 0xFF

    private val lock = Any()
    private val probed = LinkedHashSet<String>()

    /**
     * Batch 622 — pencatatan seragam kegagalan muat sampul (widget/notifikasi/aksen/bubble). DASAR (data probe Batch 621,
     * log 9 Nov 17:28): 5/5 URI yang gagal dengan `ImageDecoder$DecodeException 'unimplemented'` punya `embeddedPicture=null`,
     * dan judul pada galat widget lama (26/62/64 huruf) = lagu yang sama dengan probe -> perangkat ini (MediaProvider vendor)
     * melempar `DecodeException` untuk lagu TANPA sampul tertanam; pemanggil sudah jatuh ke ikon bawaan (hasil null, tak berubah).
     * Maka `DecodeException` dicatat 1 baris WARN mentah (kelas + pesan asli + URI, tanpa stacktrace yang tadinya
     * memenuhi 584 dari 978 baris log); galat lain TETAP ERROR + stacktrace. Probe fakta ([report]) tetap jalan, jadi bila ada lagu dengan
     * sampul tertanam yang benar-benar tak terdecode, `embeddedPicture` + `magic` + hasil `ImageDecoder` tercatat.
     */
    fun logFailure(context: Context, tag: String, message: String, uri: android.net.Uri, requestedPx: Int, error: Throwable) {
        if (error is ImageDecoder.DecodeException) {
            AppLogger.w(tag, "$message: uri=$uri ${error.javaClass.name}: ${error.message}")
        } else {
            AppLogger.e(tag, message, error)
        }
        report(context, tag, uri, requestedPx, error)
    }

    /** Dipanggil dari blok catch pemanggil; hanya [ImageDecoder.DecodeException] yang diprobe (kegagalan lain, mis. lagu tanpa sampul, normal). */
    fun report(context: Context, source: String, uri: android.net.Uri, requestedPx: Int, error: Throwable) {
        if (error !is ImageDecoder.DecodeException) return
        try {
            val order = markFirst(uri.toString())
            if (order == 0) return
            val note = if (order == MAX_PROBES) " | (batas $MAX_PROBES probe tercapai; probe berikutnya dilewati)" else ""
            AppLogger.w(
                TAG,
                "Probe artwork #$order (1x per URI): sumber=$source uri=$uri ukuranMinta=${requestedPx}px | " +
                    "${describeFile(context, uri)} | ${describePicture(context, uri)}$note"
            )
        } catch (e: Exception) {
            AppLogger.w(TAG, "Probe artwork sendiri gagal: sumber=$source uri=$uri ${e.javaClass.name}: ${e.message}")
        }
    }

    /** Nomor urut probe untuk URI ini (1..[MAX_PROBES]), atau 0 bila sudah pernah diprobe / batas tercapai. */
    private fun markFirst(key: String): Int = synchronized(lock) {
        if (probed.size >= MAX_PROBES || key in probed) 0 else {
            probed.add(key)
            probed.size
        }
    }

    private fun describeFile(context: Context, uri: android.net.Uri): String = try {
        val projection = arrayOf(
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                "berkas: nama=${cursor.getString(0)} size=${cursor.getLong(1)} mime=${cursor.getString(2)}"
            } else {
                "berkas: baris tak ditemukan"
            }
        } ?: "berkas: query null"
    } catch (e: Exception) {
        "berkas: GAGAL ${e.javaClass.name}: ${e.message}"
    }

    private fun describePicture(context: Context, uri: android.net.Uri): String {
        val retriever = MediaMetadataRetriever()
        val bytes: ByteArray? = try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture
        } catch (e: Exception) {
            return "embeddedPicture: GAGAL ${e.javaClass.name}: ${e.message}"
        } finally {
            retriever.release()
        }
        if (bytes == null) return "embeddedPicture: null (MediaMetadataRetriever tak menemukan sampul tertanam)"
        val magic = bytes.take(MAGIC_BYTES).joinToString("") { "%02X".format(it.toInt() and BYTE_MASK) }
        return "embeddedPicture: bytes=${bytes.size} magic=$magic | BitmapFactory: ${boundsOf(bytes)} | ImageDecoder: ${decodeHeader(bytes)}"
    }

    private fun boundsOf(bytes: ByteArray): String {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return "mime=${options.outMimeType} ${options.outWidth}x${options.outHeight}"
    }

    private fun decodeHeader(bytes: ByteArray): String {
        var mime = "?"
        var dimensions = "?"
        return try {
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                mime = info.mimeType
                dimensions = "${info.size.width}x${info.size.height}"
                decoder.setTargetSampleSize(SAMPLE_SIZE)
            }
            bitmap.recycle()
            "OK mime=$mime $dimensions"
        } catch (e: Exception) {
            "GAGAL ${e.javaClass.name}: ${e.message} (mime=$mime ukuran=$dimensions)"
        }
    }
}
