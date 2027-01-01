package com.rudi.audioplayer.widget

import com.rudi.audioplayer.skin.BarMetrics
import com.rudi.audioplayer.skin.BarSkin
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import android.graphics.RectF
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import com.rudi.audioplayer.data.SkinPalette
import com.rudi.audioplayer.data.SkinSurface
import com.rudi.audioplayer.data.SurfaceSkinStore
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Typeface
import android.net.Uri
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.TextView
import com.rudi.audioplayer.MainActivity
import com.rudi.audioplayer.R
import com.rudi.audioplayer.playback.PlaybackService
import com.rudi.audioplayer.util.AppLogger
import com.rudi.audioplayer.util.ArtFailureLog
import com.rudi.audioplayer.util.ChangeGate
import com.rudi.audioplayer.util.ThumbnailMemo
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pushes the current playback state into any home-screen widgets. The service calls
 * [updateAll] whenever the track or play state changes; [PlayerWidgetProvider.onUpdate]
 * calls it too (reading the last cached state) whenever the system asks a widget to redraw,
 * e.g. after being placed or on reboot.
 *
 * Batch 206 — REVERT PENUH Batch 201-204 ("widget tahan banting" — height-check compact,
 * responsive SizeF map API 31+, marquee judul via setSelected). User laporan: widget render
 * benar sesaat, lalu ~15 detik kemudian jatuh ke placeholder "Ketuk untuk memulihkan" khas
 * Android saat sebuah widget provider melempar exception/gagal update — bukan cuma soal
 * layout/distorsi visual lagi, sudah 4 iterasi coba (201/202/203/204) dan situasinya makin
 * parah, bukan membaik. User minta eksplisit: fallback total ke kondisi SEBELUM Batch 201,
 * tanpa kosmetik tambahan apapun. File ini persis logic pra-Batch-201 (width-only threshold,
 * 1 RemoteViews per update, ellipsize statis — lihat widget_player.xml, direvert sepasang).
 */
object WidgetUpdater {
    private const val PREFS_NAME = "widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK_URI = "artwork_uri"
    private const val KEY_IS_PLAYING = "is_playing"
    // Batch 614 — penanda INSTANSI PROSES yang menulis `is_playing` (lihat [processStamp] + performUpdate).
    private const val KEY_STATE_PROCESS = "state_process"
    // Batch 606: ambang lebar 180 -> 230 dan kini memilih layout SLIM (isi lebih sempit: 149dp vs 174dp compact).
    private const val SLIM_WIDTH_THRESHOLD_DP = 230
    // Batch 208 — dikembalikan (bukan Batch 203's SizeF/setSelected marquee — itu yang
    // dicurigai jadi penyebab crash "Ketuk untuk memulihkan", TETAP di-revert). Height-check
    // sendiri (Batch 201/202, sebelum SizeF masuk di Batch 203) TIDAK PERNAH bikin crash —
    // cuma nilainya yang salah kalibrasi awalnya (90dp > minHeight 80dp declared, sudah
    // dikoreksi 70dp di Batch 202). User laporan screenshot: widget full layout 1-baris
    // (dipaksa pendek) bikin judul+artis kepotong vertikal — persis kasus yang height-check
    // ini tangani. Batch 605: 70 -> 124 (layout penuh = 2 baris, isi 126dp; di bawah itu compact 1 baris).
    private val SCULPTED_THEMES =
        setOf(ThemeIdentity.LIQUID_GLASS, ThemeIdentity.AURORA, ThemeIdentity.SPACE, ThemeIdentity.ULTRAMARINE)
    private const val COMPACT_HEIGHT_THRESHOLD_DP = 124
    // Batch 606: tinggi < 54dp -> layout slim (log: user menarik widget ke 46dp; compact butuh 58dp -> terpotong).
    private const val SLIM_HEIGHT_THRESHOLD_DP = 54
    // Batch 639: lebar < 150dp (di bawah lebar tetap layout slim 149dp = kenop/judul slim sudah tak muat) DAN tinggi >= 160dp
    // -> layout STRIP vertikal (`widget_player_strip.xml`; tinggi minimum isinya 153dp, lihat komentar layout). Screenshot user:
    // widget sempit-tinggi (estimasi ±48x297dp) memakai layout slim horizontal -> hanya sampul yang terlihat. Lebar < 150 dgn tinggi < 160 TIDAK berubah.
    private const val STRIP_WIDTH_THRESHOLD_DP = 150
    private const val STRIP_MIN_HEIGHT_DP = 160
    // Batch 607: tinggi >= 210dp (lebar >= SLIM_WIDTH) -> layout tinggi (sampul besar). Default tinggi bila opsi kosong 250 -> 129dp
    // (4x2 umum) supaya widget tanpa data ukuran tidak salah memakai layout tinggi yang butuh ~210dp.
    private const val TALL_HEIGHT_THRESHOLD_DP = 210
    private const val DEFAULT_MIN_HEIGHT_DP = 129
    private const val ART_THUMB_PX = 200
    private const val TALL_ART_THUMB_PX = 480

    // Batch 589 — inset sudut widget. Padding root di bawah HARUS sama dengan `android:padding` root
    // `widget_player.xml` (10dp) dan `widget_player_compact.xml` (8dp, Batch 606; dulu 9dp; slim 8/7dp) (Batch 604: dulu 14dp/8dp; cangkang "bilah"
    // memakai margin halo 3dp + rim 2dp di dalam batas widget, jadi isi sudah menjorok ke dalam). `CORNER_INSET_FRACTION` = 1 - 1/sqrt(2):
    // jarak minimum dari tepi agar sudut siku isi tidak keluar dari busur sudut berradius R (launcher meng-clip
    // widget ke radius sistem). `MAX_CORNER_INSET_DP` mencegah layout compact terdesak pada radius ekstrem.
    private const val MIN_FRAME_DP = 40
    private const val MAX_FRAME_DP = 720
    private const val CORNER_INSET_FRACTION = 0.2929f
    private const val MAX_CORNER_INSET_DP = 16f

    // Batch 591 — marquee judul. Marquee `TextView` hanya jalan bila view selected/fokus, dan XML saja ternyata tak
    // cukup di launcher user. `RemoteViews` hanya boleh memanggil method ber-anotasi `@RemotableViewMethod`
    // (kalau tidak, `apply` di launcher melempar ActionException -> widget error). Maka remotable-nya
    // `TextView.setSelected` DIPERIKSA di perangkat (nama anotasi dibandingkan sebagai string: kelas
    // anotasinya @hide) — dipanggil lewat RemoteViews hanya bila terbukti remotable, selain itu dilewati.
    private const val REMOTABLE_ANNOTATION = "android.view.RemotableViewMethod"

    // Batch 593 — INSTRUMENTASI marquee judul (BUKAN perbaikan; hipotesis Batch 592 terbukti salah: gejala sama).
    // Lebar TETAP non-judul tiap layout (dp), dari XML, hanya untuk ESTIMASI lebar kolom judul di log:
    // Batch 605: penuh (2 baris; judul/artis di palung baris 1) = padding 10x2 + sampul 62 + margin palung 6 + padding 14+12 = 114;
    // compact (Batch 605: 7->9 / 44->40 / 38->36; total tetap) = padding 9x2 + sampul 40 +
    // margin palung 6 + padding palung 12+4 + (26+2) + (36+2) + (26+2) = 174.
    // Harus sama dgn `widget_player.xml` / `widget_player_compact.xml` (hanya memengaruhi baris log).
    private const val FULL_FIXED_WIDTH_DP = 114f
    private const val WELL_START_DP = 14
    private const val WELL_END_DP = 12
    private const val WELL_BOTTOM_DP = 4
    private const val SIDE_KEY_DP = 34
    private const val PLAY_KEY_DP = 40
    private const val SIDE_PAD_DP = 7
    private const val PLAY_PAD_DP = 10
    private const val COMPACT_FIXED_WIDTH_DP = 174f
    private const val SLIM_FIXED_WIDTH_DP = 149f // Batch 606: widget_player_slim.xml (lihat komentar di layout)
    private const val TALL_FIXED_WIDTH_DP = 46f // Batch 607: widget_player_tall.xml
    // Batch 607: FULL_TITLE_SP & COMPACT_TITLE_SP sama-sama 13f sejak Batch 605 -> cabang `if` identik (SpotBugs DB_DUPLICATE_BRANCHES run #35).
    private const val TITLE_SP = 13f

    // Batch 641 — marquee judul digerakkan app (WidgetMarquee.kt). TALL_TITLE_SP/STRIP_TITLE_SP = ukuran judul di XML tall/strip.
    // Strip: baris judul (palung kecil: padding 6x2 horizontal, 28dp tinggi dicadangkan) muncul bila lebar >= 100dp & tinggi >= 190dp;
    // lebar tetap non-judul strip = padding 8x2 + padding palung judul 6x2 = 28dp.
    private const val TALL_TITLE_SP = 14f
    private const val TEXT_SAFETY_FACTOR = 1.03f
    private const val STRIP_TITLE_SP = 12f
    private const val STRIP_TITLE_MIN_WIDTH_DP = 100
    private const val STRIP_TITLE_MIN_HEIGHT_DP = 190
    private const val STRIP_TITLE_ROW_DP = 28
    private const val STRIP_TITLE_FIXED_WIDTH_DP = 28f

    // Batch 786 — widget = tema Phosphor CRT (selalu gelap, tak mengikuti Mode terang/gelap); warna di [CrtWidgetPainter].
    private const val LARGE_SCREEN_DP = 600

    const val ACTION_TOGGLE_PLAY = "com.rudi.audioplayer.widget.TOGGLE_PLAY"
    private const val PILL_NUDGE_REQUEST = 5
    const val ACTION_NEXT = "com.rudi.audioplayer.widget.NEXT"
    const val ACTION_PREVIOUS = "com.rudi.audioplayer.widget.PREVIOUS"

    /**
     * Batch 614 — penanda unik INSTANSI proses ini: waktu mulai proses (basis `elapsedRealtime`, tetap
     * selama proses hidup, berbeda untuk tiap proses baru walau PID dipakai ulang).
     */
    private fun processStamp(): Long = android.os.Process.getStartElapsedRealtime()

    fun saveState(context: Context, title: String?, artist: String?, artworkUri: Uri?, isPlaying: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putString(KEY_ARTWORK_URI, artworkUri?.toString())
            .putBoolean(KEY_IS_PLAYING, isPlaying)
            .putLong(KEY_STATE_PROCESS, processStamp())
            .apply()
    }

    // Batch 587 — `updateAll` dipanggil dari 4 tempat (PlaybackService.pushWidgetUpdate, PlayerViewModel x2,
    // PlayerWidgetProvider) dan kodenya non-suspend: `widgetUpdateJob?.cancel()` tak menghentikan yang sedang
    // jalan, jadi saat lagu diganti cepat lewat widget (next/prev berulang) belasan update memuat thumbnail +
    // membuat bitmap + memanggil updateAppWidget SERENTAK di thread IO. Dan exception apa pun di sini
    // (RuntimeException dari updateAppWidget, OutOfMemoryError) lolos ke `launch` tanpa handler -> seluruh
    // proses (termasuk pemutaran) mati hanya gara-gara menyegarkan widget. Sekarang: (1) satu update dalam
    // satu waktu; (2) permintaan yang basi dilewati karena yang terbaru membaca state terbaru saat berjalan;
    // (3) kegagalan dicatat mentah ke log diagnostik dan tidak pernah menjatuhkan proses.
    private val updateLock = Any()
    private val updateTicket = AtomicInteger()

    // Batch 593 — penghitung diagnostik marquee (semua akses di dalam `synchronized(updateLock)`; atomik
    // supaya aman tanpa @Volatile): nomor update, waktu update sebelumnya, judul terakhir, jumlah permintaan
    // basi yang dilewati sejak baris log terakhir.
    private val diagSeq = AtomicInteger()
    private val diagLastAtMs = AtomicLong()
    private val diagLastTitle = AtomicReference<String?>(null)
    private val diagSkipped = AtomicInteger()

    // Batch 703 — `diagSinceMs` bernilai -1 untuk update PERTAMA proses ini (belum ada update sebelumnya); dulu tercetak "+-1ms"
    // (22 baris di log v701, 2 di log v702). Selang nyata tetap "+Nms".
    private fun diagSinceLabel(sinceMs: Long): String = if (sinceMs < 0L) "pertama" else "+${sinceMs}ms"

    // Batch 681 — pintu log per id widget: baris `Marquee diag` hanya ditulis bila tanda (mode/ukuran/skala font/teks>kolom)
    // berubah atau widget baru terlihat di proses ini. Dulu ditulis tiap pembaruan = 30,8% byte log v680 (lihat KDoc ChangeGate).
    private val diagGate = ChangeGate()

    // Batch 719/722 — sampul terakhir + himpunan "tanpa sampul" (tak tertimpa lagu lain: pola A -> B -> A) diingat per (URI, ukuran): update penuh datang beruntun saat service/proses baru mulai
    // (onUpdate + metadata + status putar, ±3 dalam ±1 dtk) dan tiap kali memuat + mendecode ulang / gagal ulang di MediaProvider. Hanya dibaca/ditulis dari
    // [performUpdate] di bawah `updateLock`. Bitmap tersimpan TIDAK pernah di-recycle di jalur widget
    // ([CrtWidgetPainter.art] hanya membaca sumber).
    private val artMemo = ThumbnailMemo<Bitmap>()

    fun updateAll(context: Context) {
        val ticket = updateTicket.incrementAndGet()
        synchronized(updateLock) {
            if (ticket != updateTicket.get()) {
                diagSkipped.incrementAndGet()
                return
            }
            try {
                performUpdate(context)
            } catch (e: Exception) {
                WidgetMarqueeDriver.stop() // layout/konfigurasi lama bisa basi bila update penuh gagal di tengah jalan
                AppLogger.e("WidgetUpdater", "Gagal memperbarui widget", e)
            } catch (e: OutOfMemoryError) {
                WidgetMarqueeDriver.stop()
                AppLogger.e("WidgetUpdater", "Memori habis saat memperbarui widget", e)
            }
        }
    }

    // Batch 643 — rencana marquee judul: teks yang DITAMPILKAN di tampilan geser + jumlah segmen (0 = statis, muat / tak layak digeser). Paint bold, sp
    // ikut font scale (sama dgn TextView `textStyle=bold`). Deteksi overflow memakai lebar x TEXT_SAFETY_FACTOR (font perangkat/launcher bisa sedikit
    // lebih lebar). PERIODE loop (= lebar `judul + spasi`) dibulatkan ke kelipatan SEGMENT_DP (90dp sejak Batch 644; kelipatan terdekat, jarak antar salinan
    // >= MIN_GAP_DP) dgn jumlah spasi biasa terdekat (galat <= ~1/2 lebar spasi, ±1,8dp) karena animasi segmen di XML berjarak tetap; salinan ke-2 mendarat
    // (hampir) tepat di posisi salinan ke-1 -> loop mulus.
    private class TitlePlan(val display: String, val segments: Int)

    private fun planTitle(context: Context, shown: String, sp: Float, columnDp: Float): TitlePlan {
        val metrics = context.resources.displayMetrics
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, metrics)
        val textDp = paint.measureText(shown) / metrics.density
        if (!WidgetMarqueeMath.shouldScroll(textDp * TEXT_SAFETY_FACTOR, columnDp)) return TitlePlan(shown, 0)
        val spaceDp = (paint.measureText(" ") / metrics.density).coerceAtLeast(1f)
        val segments = WidgetMarqueeMath.segmentsForText(textDp, columnDp)
        if (segments > WidgetMarqueeMath.MAX_SEGMENTS) return TitlePlan(shown, 0)
        val target = WidgetMarqueeMath.targetPeriodDp(segments)
        val guess = ((target - textDp - paint.measureText("|") / metrics.density) / spaceDp).roundToInt()
        var bestCount = guess.coerceAtLeast(1)
        var bestErr = Float.MAX_VALUE
        for (count in (guess - 1).coerceAtLeast(1)..(guess + 1).coerceAtLeast(1)) {
            val err = abs(paint.measureText(shown + loopGap(count)) / metrics.density - target)
            if (err < bestErr) {
                bestErr = err
                bestCount = count
            }
        }
        return TitlePlan(shown + loopGap(bestCount) + shown, segments)
    }

    /** Jarak antar salinan judul dengan garis pemisah di tengahnya; [spaces] = jumlah spasi total. */
    private fun loopGap(spaces: Int) = " ".repeat(spaces / 2) + "|" + " ".repeat(spaces - spaces / 2)

    // Batch 640 — ukuran sampul + kenop layout strip mengikuti ukuran widget (lihat WidgetStripSizing). Layout XML memberi
    // ukuran dasar (sampul 32dp; kenop 24/28/24dp; jarak 10dp); di sini ditimpa lewat API RemoteViews 31+ (= minSdk).
    // Padding kenop ikut skala (px) agar proporsi glif tetap. Gagal = ukuran dasar XML tetap (try/catch: widget tak boleh crash).
    private fun applyStripSizes(context: Context, views: RemoteViews, widthDp: Int, heightDp: Int) {
        try {
            val s = WidgetStripSizing.compute(widthDp, heightDp)
            val dip = TypedValue.COMPLEX_UNIT_DIP
            val density = context.resources.displayMetrics.density
            views.setViewLayoutHeight(R.id.widget_album_art, s.artDp, dip)
            val keys = listOf(
                Triple(R.id.widget_prev, WidgetStripSizing.KEY_DP, WidgetStripSizing.KEY_PAD_DP),
                Triple(R.id.widget_play_pause, WidgetStripSizing.PLAY_DP, WidgetStripSizing.PLAY_PAD_DP),
                Triple(R.id.widget_next, WidgetStripSizing.KEY_DP, WidgetStripSizing.KEY_PAD_DP)
            )
            for ((id, baseDp, padDp) in keys) {
                val sizeDp = baseDp * s.scale
                val padPx = (padDp * s.scale * density).toInt()
                views.setViewLayoutWidth(id, sizeDp, dip)
                views.setViewLayoutHeight(id, sizeDp, dip)
                views.setViewPadding(id, padPx, padPx, padPx, padPx)
            }
            val gapDp = WidgetStripSizing.GAP_DP * s.scale
            views.setViewLayoutMargin(R.id.widget_play_pause, RemoteViews.MARGIN_TOP, gapDp, dip)
            views.setViewLayoutMargin(R.id.widget_next, RemoteViews.MARGIN_TOP, gapDp, dip)
        } catch (e: Exception) {
            AppLogger.w("WidgetUpdater", "applyStripSizes gagal (ukuran dasar XML dipakai): ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    // Batch 589 — jarak aman (dp) terhadap radius sudut widget sistem; dipakai [CrtFrameGeometry] sebagai padding minimum.
    private fun cornerInsetDp(context: Context): Float {
        return try {
            val resources = context.resources
            val radius = resources.getDimension(android.R.dimen.system_app_widget_background_radius)
            min(radius * CORNER_INSET_FRACTION / resources.displayMetrics.density, MAX_CORNER_INSET_DP)
        } catch (e: Exception) {
            AppLogger.e("WidgetUpdater", "Gagal membaca radius sudut widget", e)
            0f
        }
    }

    /**
     * Batch 786 — ukuran nyata widget (dp) untuk bitmap bingkai: potret = lebar minimum x tinggi MAKSIMUM (konvensi opsi AppWidget);
     * layar besar dalam lanskap = lebar maksimum x tinggi minimum. Opsi kosong = nilai minimum.
     */
    private fun frameSizeDp(context: Context, options: android.os.Bundle, minW: Int, minH: Int): Pair<Int, Int> {
        val config = context.resources.configuration
        val landscape = config.smallestScreenWidthDp >= LARGE_SCREEN_DP && config.orientation == Configuration.ORIENTATION_LANDSCAPE
        val w = if (landscape) options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) else minW
        val h = if (landscape) minH else options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return (if (w > 0) w else minW).coerceIn(MIN_FRAME_DP, MAX_FRAME_DP) to
            (if (h > 0) h else minH).coerceIn(MIN_FRAME_DP, MAX_FRAME_DP)
    }

    /** Pasang bingkai CRT seukuran widget. Gagal = cangkang XML cadangan tetap dipakai. */
    private fun playGlyphColor(skin: SkinPalette?): Int = when {
        skin == null -> CrtWidgetPainter.BRIGHT
        skin.identity == ThemeIdentity.SKEU_DARK_LITE -> skin.text
        else -> skin.onAccent
    }

    private fun applyFrame(
        context: Context,
        views: RemoteViews,
        size: Pair<Int, Int>,
        spec: CrtFrameGeometry.Spec,
        skin: SkinPalette?,
        fullLayout: Boolean
    ) {
        val density = context.resources.displayMetrics.density
        val px = ceil(spec.padX * density).toInt()
        views.setViewPadding(R.id.widget_root, px, ceil(spec.padTop * density).toInt(), px, ceil(spec.padBottom * density).toInt())
        val frame = try {
            // Hanya layout penuh yang posisi sampul/tombolnya tetap: ornamen posisional dipasang di sana.
            val stage =
                if (fullLayout) RectF(spec.padX, spec.padTop, size.first - spec.padX, size.second - spec.padBottom) else null
            if (skin == null) KotaNadaSkin.frame(size.first, size.second, density, stage)
            else CrtWidgetPainter.flatFrame(size.first, size.second, skin, density, context.resources, stage)
        } catch (e: Exception) {
            AppLogger.e("WidgetUpdater", "Gagal menggambar bingkai widget", e)
            null
        } catch (e: OutOfMemoryError) {
            AppLogger.e("WidgetUpdater", "Memori habis saat menggambar bingkai widget", e)
            null
        }
        if (frame != null) {
            views.setImageViewBitmap(R.id.widget_frame, frame)
            views.setInt(R.id.widget_root, "setBackgroundResource", android.R.color.transparent)
        } else {
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_dark)
        }
    }

    /** Bingkai, tombol, dan sampul bar satu baris. Gagal menggambar bingkai = latar cadangan, tombol tetap terpasang. */
    private fun applyBar(
        context: Context,
        views: RemoteViews,
        bar: BarSkin,
        size: Pair<Int, Int>,
        playRes: Int,
        art: Bitmap?
    ) {
        val density = context.resources.displayMetrics.density
        val m = BarMetrics(size.first, size.second)
        try {
            views.setImageViewBitmap(R.id.widget_frame, bar.frame(m, density))
        } catch (e: Exception) {
            AppLogger.e("WidgetUpdater", "Gagal menggambar bingkai bar", e)
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_dark)
        } catch (e: OutOfMemoryError) {
            AppLogger.e("WidgetUpdater", "Memori habis saat menggambar bingkai bar", e)
            views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_background_dark)
        }
        applyBarSizes(views, m, density)
        val prev = bar.keyFace(context, m.sideKey, false, R.drawable.ic_widget_previous)
        val next = bar.keyFace(context, m.sideKey, false, R.drawable.ic_widget_next)
        views.setImageViewBitmap(R.id.widget_prev, prev)
        views.setImageViewBitmap(R.id.widget_play_pause, bar.keyFace(context, m.playKey, true, playRes))
        views.setImageViewBitmap(R.id.widget_next, next)
        views.setImageViewBitmap(R.id.widget_album_art, bar.art(art))
        views.setContentDescription(R.id.widget_play_pause, if (playRes == R.drawable.ic_widget_pause) "Jeda" else "Putar")
    }

    /** View bar mengikuti [BarMetrics] yang sama dengan bingkainya. */
    private fun applyBarSizes(views: RemoteViews, m: BarMetrics, density: Float) {
        val dip = TypedValue.COMPLEX_UNIT_DIP
        fun px(dp: Float) = (dp * density).toInt()
        views.setViewPadding(R.id.widget_root, px(m.pad), 0, px(m.pad), 0)
        views.setViewLayoutWidth(R.id.widget_album_art, m.art, dip)
        views.setViewLayoutHeight(R.id.widget_album_art, m.art, dip)
        views.setViewLayoutMargin(R.id.widget_album_art, RemoteViews.MARGIN_START, 3f * m.s, dip)
        views.setViewLayoutMargin(R.id.widget_album_art, RemoteViews.MARGIN_END, 3f * m.s, dip)
        views.setViewLayoutHeight(R.id.widget_well, m.slot, dip)
        views.setViewPadding(R.id.widget_well, px(m.textStart), 0, px(m.textEnd), 0)
        views.setViewLayoutWidth(R.id.widget_keys, m.pill, dip)
        views.setViewLayoutHeight(R.id.widget_keys, m.slot, dip)
        for ((id, width) in listOf(R.id.widget_prev to m.sideKey, R.id.widget_play_pause to m.playKey, R.id.widget_next to m.sideKey)) {
            views.setViewLayoutWidth(id, width.toFloat(), dip)
            views.setViewLayoutHeight(id, m.slot, dip)
        }
    }

    private val titleMarqueeSelectable: Boolean by lazy {
        val remotable = try {
            TextView::class.java.getMethod("setSelected", Boolean::class.javaPrimitiveType)
                .annotations.any { it.annotationClass.java.name == REMOTABLE_ANNOTATION }
        } catch (e: Exception) {
            false
        }
        AppLogger.w("WidgetUpdater", "Marquee judul: TextView.setSelected remotable=$remotable (true = dipanggil lewat RemoteViews)")
        remotable
    }

    // Batch 641 — setTitleSelected() DIHAPUS: marquee tak lagi memakai TextView.setSelected/fokus (tak remotable di perangkat uji; tak andal di
    // launcher). Judul digeser app lewat WidgetMarqueeDriver. `titleMarqueeSelectable` hanya tinggal untuk baris log diagnostik.

    // Batch 593 — SATU baris log per widget (level WARN, tag WidgetUpdater, awalan "Marquee diag"; sejak Batch 681 hanya saat tanda
    // widget berubah / pertama di proses ini, bukan tiap update),
    // supaya penyebab marquee mati saat lagu nyata bisa diputuskan dari DATA, bukan tebakan. Isi: nomor update +
    // selang dari update sebelumnya (update beruntun <~1,2 dtk = marquee diulang sebelum sempat bergerak, jeda mulai
    // marquee Android 1200 ms) + jumlah permintaan basi yang digabung; id widget, mode, ukuran min/maks yang
    // dilaporkan launcher; panjang judul + apakah berubah + sedang main; ESTIMASI lebar teks (Paint bold, sp ikut
    // font scale) vs lebar kolom MINIMUM (min width - lebar tetap layout; kolom asli >= angka ini) -> apakah teks
    // memang lebih lebar dari kolom (kalau tidak, marquee wajar tidak jalan); status remotable. Gagal = dicatat,
    // tak mengganggu update.
    private fun logMarqueeDiag(
        context: Context,
        seq: Int,
        sinceLastMs: Long,
        skipped: Int,
        title: String?,
        titleChanged: Boolean,
        isPlaying: Boolean,
        widgetId: Int,
        isCompact: Boolean,
        isSlim: Boolean,
        isTall: Boolean,
        isStrip: Boolean,
        options: android.os.Bundle
    ) {
        try {
            val metrics = context.resources.displayMetrics
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, -1)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, -1)
            val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, -1)
            val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, -1)
            if (isStrip) {
                // Batch 639 — strip vertikal tak menampilkan judul (tak ada kolom judul/marquee): cukup satu baris mode + ukuran.
                // Batch 681 — hanya bila mode/ukuran berubah (play/jeda & ganti lagu tak mengubah apa pun di strip).
                if (!diagGate.changed(widgetId, "strip|${minW}x$minH|${maxW}x$maxH")) return
                AppLogger.w(
                    "WidgetUpdater",
                    "Marquee diag #$seq ${diagSinceLabel(sinceLastMs)} digabung=$skipped | id=$widgetId mode=strip " +
                        "min=${minW}x${minH}dp maks=${maxW}x${maxH}dp | tanpa judul di layout ini playing=$isPlaying"
                )
                return
            }
            val shown = title ?: "Tidak ada lagu"
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            paint.textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                TITLE_SP,
                metrics
            )
            val textDp = paint.measureText(shown) / metrics.density
            val fixedDp = when {
                isSlim -> SLIM_FIXED_WIDTH_DP
                isCompact -> COMPACT_FIXED_WIDTH_DP
                isTall -> TALL_FIXED_WIDTH_DP
                else -> FULL_FIXED_WIDTH_DP
            }
            val columnMinDp = minW - fixedDp
            val modeLabel = if (isSlim) "slim" else if (isCompact) "compact" else if (isTall) "tinggi" else "penuh"
            val fontScale = context.resources.configuration.fontScale
            // Batch 681 — tulis hanya bila tanda berubah (mode, ukuran min/maks, skala font, teks lebih lebar dari kolom atau tidak);
            // play/jeda dan ganti lagu dengan hasil yang sama tak lagi menulis ulang (30,8% byte log v680). Lihat KDoc ChangeGate.
            if (!diagGate.changed(widgetId, "$modeLabel|${minW}x$minH|${maxW}x$maxH|$fontScale|${textDp > columnMinDp}")) return
            AppLogger.w(
                "WidgetUpdater",
                "Marquee diag #$seq ${diagSinceLabel(sinceLastMs)} digabung=$skipped | id=$widgetId mode=$modeLabel " +
                    "min=${minW}x${minH}dp maks=${maxW}x${maxH}dp fontScale=$fontScale | " +
                    "judul=${shown.length}huruf berubah=$titleChanged playing=$isPlaying | " +
                    "ESTIMASI teks=${textDp.toInt()}dp kolomMin=${columnMinDp.toInt()}dp teks>kolomMin=${textDp > columnMinDp} | " +
                    "remotable=$titleMarqueeSelectable"
            )
        } catch (e: Exception) {
            AppLogger.e("WidgetUpdater", "Gagal mencatat diagnostik marquee", e)
        }
    }

    private fun performUpdate(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, PlayerWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) {
            WidgetMarqueeDriver.stop()
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null)
        val artist = prefs.getString(KEY_ARTIST, null)
        val artworkUriRaw = prefs.getString(KEY_ARTWORK_URI, null)
        // Batch 614 — LOG USER 8 Nov: dari 7 proses baru, 4 (PID 23905/30712/696/14770) melaporkan `playing=true`
        // pada update widget PERTAMA padahal ExoPlayer belum ada (Init baru +6 dtk / +9,7 mnt / tak pernah /
        // +4 dtk) -> ikon JEDA tampil untuk pemutar yang tak memutar (PID 30712: ~10 menit; PID 696: sepanjang
        // hidupnya), lalu berkedip true -> false -> true saat service hidup. AKAR: `is_playing` di prefs ditulis
        // proses sebelumnya; saat proses dibunuh (instal/pembunuhan sistem) tak ada callback yang menurunkannya.
        // Kini `is_playing` hanya dipercaya bila ditulis OLEH PROSES INI (penanda KEY_STATE_PROCESS sama);
        // dari proses lain / belum pernah ditulis = dianggap tidak memutar. Judul/artis/sampul tetap dipakai.
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false) &&
            prefs.getLong(KEY_STATE_PROCESS, -1L) == processStamp()
        // Batch 607 — sampul besar (layout tinggi) butuh thumbnail lebih tajam; widget lain tetap 200px.
        val wantHeroArt = ids.any { wid ->
            val o = manager.getAppWidgetOptions(wid)
            o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) >= SLIM_WIDTH_THRESHOLD_DP &&
                o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, DEFAULT_MIN_HEIGHT_DP) >= TALL_HEIGHT_THRESHOLD_DP
        }
        val albumArt = artworkUriRaw?.let {
            loadAlbumArtBitmap(context, Uri.parse(it), if (wantHeroArt) TALL_ART_THUMB_PX else ART_THUMB_PX)
        }
        // Batch 593 — diagnostik marquee: nomor + selang dari update sebelumnya + judul berubah atau tidak.
        val diagNow = SystemClock.elapsedRealtime()
        val diagPrevAt = diagLastAtMs.getAndSet(diagNow)
        val diagSinceMs = if (diagPrevAt == 0L) -1L else diagNow - diagPrevAt
        val diagSeqNo = diagSeq.incrementAndGet()
        val diagSkippedNow = diagSkipped.getAndSet(0)
        val diagTitleChanged = diagLastTitle.getAndSet(title) != title

        // Batch 583/786 — bahan visual bersama dibuat SEKALI di luar loop: sampul duotone CRT + glif tombol fosfor.
        // null = skin bawaan.
        val skin = SurfaceSkinStore(context).palette(SkinSurface.WIDGET)
        val skinTint = skin?.let { ColorStateList.valueOf(it.accent) }
        val playTint = if (skin?.identity == ThemeIdentity.SKEU_DARK_LITE) ColorStateList.valueOf(QUIET_PLAY_FACE) else skinTint
        val artPlate = albumArt?.let { CrtWidgetPainter.art(it, skin?.accent ?: CrtWidgetPainter.CORE) }
            ?: skin?.let { CrtWidgetPainter.flatNoArt(ART_THUMB_PX, it) }
            ?: CrtWidgetPainter.noSignalArt(ART_THUMB_PX)
        val prevGlyph = tintedGlyph(context, R.drawable.ic_widget_previous, skin?.accent ?: CrtWidgetPainter.CORE)
        val nextGlyph = tintedGlyph(context, R.drawable.ic_widget_next, skin?.accent ?: CrtWidgetPainter.CORE)
        val playRes = if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        val playGlyph = tintedGlyph(context, playRes, playGlyphColor(skin))
        // Liquid Glass/Aurora/Space/Klein layout penuh: tombol sudah ada di bingkai, jadi latar tombol bening; glif putih (Klein: tinta).
        // Bawaan, Apple, Tactile: muka tombol + glif dipanggang per tombol, pelat judul dan emblem ada di bingkai.
        val baked = BakedSkin.of(skin?.identity)
        val ownFace = baked != null
        val sculpted = ownFace || skin?.identity in SCULPTED_THEMES
        val klein = skin?.identity == ThemeIdentity.ULTRAMARINE
        val sculptedInk = if (klein) KLEIN_INK else CrtWidgetPainter.BRIGHT
        val sculptedPrev = when {
            baked != null -> KotaNadaSkin.keyFace(context, SIDE_KEY_DP, false, R.drawable.ic_widget_previous, baked)
            sculpted -> tintedGlyph(context, R.drawable.ic_widget_previous, sculptedInk)
            else -> null
        }
        val sculptedNext = when {
            baked != null -> KotaNadaSkin.keyFace(context, SIDE_KEY_DP, false, R.drawable.ic_widget_next, baked)
            sculpted -> tintedGlyph(context, R.drawable.ic_widget_next, sculptedInk)
            else -> null
        }
        val sculptedPlay = when {
            baked != null -> KotaNadaSkin.keyFace(context, PLAY_KEY_DP, true, playRes, baked)
            sculpted -> tintedGlyph(context, playRes, sculptedInk)
            else -> null
        }

        val marqueeLanes = ArrayList<WidgetMarqueeDriver.Lane>()
        // Batch 646 — RemoteViews tiap widget ditahan sampai SEMUA lajur diketahui: keputusan "lanjutkan geseran tanpa reset" bersifat satu untuk semua
        // (jam siklus driver dipakai bersama). Update penuh yang hanya mengganti ikon play/jeda tak lagi melompatkan judul ke awal.
        val pendingViews = ArrayList<Pair<Int, RemoteViews>>()
        val scrollViews = ArrayList<RemoteViews>()
        for (id in ids) {
            // Widgets can be resized independently by the user, so each one gets its own
            // layout choice — a widget shrunk down to just an icon shouldn't try to cram in
            // a title, artist, and three buttons that no longer fit.
            val options = manager.getAppWidgetOptions(id)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, DEFAULT_MIN_HEIGHT_DP)
            // Batch 639 — strip (sempit-tinggi) dipilih SEBELUM slim; di luar kondisi strip, isSlim/isCompact/isTall persis seperti dulu.
            // Strip memakai cangkang compact (isCompact = true) agar padding/inset sudut & latar sama dgn slim.
            val isStrip = minWidthDp < STRIP_WIDTH_THRESHOLD_DP && minHeightDp >= STRIP_MIN_HEIGHT_DP
            val isSlim = !isStrip && (minWidthDp < SLIM_WIDTH_THRESHOLD_DP || minHeightDp < SLIM_HEIGHT_THRESHOLD_DP)
            val isCompact = isStrip || isSlim || minHeightDp < COMPACT_HEIGHT_THRESHOLD_DP
            val isTall = !isCompact && minHeightDp >= TALL_HEIGHT_THRESHOLD_DP
            logMarqueeDiag(context, diagSeqNo, diagSinceMs, diagSkippedNow, title, diagTitleChanged, isPlaying, id, isCompact, isSlim, isTall, isStrip, options)

            // Satu baris yang cukup lebar memakai bar 10 tema ([BarSkin]); di bawah ambang tetap tata letak compact lama.
            val isBar = !isSlim && !isStrip && isCompact && minWidthDp >= BarSkin.MIN_WIDTH_DP
            val bar = BarSkin.of(skin?.identity)
            val layoutRes = when {
                isBar -> R.layout.widget_player_bar
                isStrip -> R.layout.widget_player_strip
                isSlim -> R.layout.widget_player_slim
                isCompact -> R.layout.widget_player_compact
                isTall -> R.layout.widget_player_tall
                else -> R.layout.widget_player
            }
            val views = RemoteViews(context.packageName, layoutRes)
            val mode = when {
                isStrip -> CrtFrameGeometry.Mode.STRIP
                isSlim -> CrtFrameGeometry.Mode.SLIM
                isCompact -> CrtFrameGeometry.Mode.COMPACT
                isTall -> CrtFrameGeometry.Mode.TALL
                else -> CrtFrameGeometry.Mode.FULL
            }
            val stripTitleDp =
                if (isStrip && minWidthDp >= STRIP_TITLE_MIN_WIDTH_DP && minHeightDp >= STRIP_TITLE_MIN_HEIGHT_DP) STRIP_TITLE_ROW_DP else 0
            val frameSize = frameSizeDp(context, options, minWidthDp, minHeightDp)
            // Strip menghitung sisa dari tinggi MINIMUM (ukuran sampul/kenopnya juga memakai itu) supaya isi tak pernah terdesak.
            val spec = CrtFrameGeometry.compute(
                mode,
                (if (isStrip) minHeightDp else frameSize.second).toFloat(),
                cornerInsetDp(context),
                stripTitleDp.toFloat()
            )
            val extraPadDp = spec.padX - mode.basePadX
            // Skin tema: pelat judul pekat berwarna casing (keterbacaan); bawaan tetap seperti semula.
            val wellRes = if (skin == null) R.drawable.widget_well else R.drawable.widget_well_skin
            val wellTint = skin?.let {
                ColorStateList.valueOf(
                    when (it.identity) {
                        ThemeIdentity.AURORA -> AURORA_PLATE
                        ThemeIdentity.SPACE -> SPACE_PLATE
                        ThemeIdentity.ULTRAMARINE -> KLEIN_PLATE
                        else -> it.casing
                    }
                )
            }
            if (isBar) {
                applyBar(context, views, bar, frameSize, playRes, albumArt)
            } else {
                applyFrame(context, views, frameSize, spec, skin, mode == CrtFrameGeometry.Mode.FULL)

                views.setInt(R.id.widget_well, "setBackgroundResource", wellRes)
                views.setInt(R.id.widget_prev, "setBackgroundResource", R.drawable.widget_key_bg)
                views.setInt(R.id.widget_next, "setBackgroundResource", R.drawable.widget_key_bg)
                val onSculpted = sculpted && mode == CrtFrameGeometry.Mode.FULL
                val clear = ColorStateList.valueOf(0)
                // Tint null mengembalikan drawable bawaan saat skin ditukar balik.
                for (viewId in intArrayOf(R.id.widget_prev, R.id.widget_next, R.id.widget_play_pause)) {
                    views.setColorStateList(viewId, "setBackgroundTintList", when {
                        onSculpted -> clear
                        viewId == R.id.widget_play_pause -> playTint
                        else -> skinTint
                    })
                }
                // Klein penuh: pelat bergaris oranye sudah digambar bingkai, pelat layout dibuat bening agar tak menutupinya.
                views.setColorStateList(R.id.widget_well, "setBackgroundTintList", if (onSculpted && (klein || ownFace)) clear else wellTint)
                if (mode == CrtFrameGeometry.Mode.FULL) {
                    // Muka Kota Nada sudah berukuran penuh tombol; skin lain memakai padding layout.
                    val dp = context.resources.displayMetrics.density
                    fun pad(id: Int, padDp: Int) {
                        val px = if (ownFace) 0 else (padDp * dp).toInt()
                        views.setViewPadding(id, px, px, px, px)
                    }
                    pad(R.id.widget_prev, SIDE_PAD_DP)
                    pad(R.id.widget_next, SIDE_PAD_DP)
                    pad(R.id.widget_play_pause, PLAY_PAD_DP)
                }
                (if (onSculpted) sculptedPrev else prevGlyph)?.let { views.setImageViewBitmap(R.id.widget_prev, it) }
                (if (onSculpted) sculptedNext else nextGlyph)?.let { views.setImageViewBitmap(R.id.widget_next, it) }
            }

            // Batch 641 — strip kini punya baris judul bila cukup lebar & tinggi; layout lain selalu punya judul.
            val showStripTitle = isStrip && minWidthDp >= STRIP_TITLE_MIN_WIDTH_DP && minHeightDp >= STRIP_TITLE_MIN_HEIGHT_DP
            val hasTitle = !isStrip || showStripTitle
            if (isStrip) {
                // Batch 639 — judul lagu juga jadi contentDescription sampul (aksesibilitas).
                views.setContentDescription(R.id.widget_album_art, title ?: "Buka SONIX")
                val stripHeight = minHeightDp - stripTitleDp
                applyStripSizes(
                    context, views, minWidthDp,
                    (stripHeight - (spec.header + spec.footer).toInt()).coerceAtLeast(min(STRIP_MIN_HEIGHT_DP, stripHeight))
                )
                if (showStripTitle) {
                    views.setViewVisibility(R.id.widget_title_viewport, View.VISIBLE)
                    views.setInt(R.id.widget_title_viewport, "setBackgroundResource", wellRes)
                    views.setColorStateList(R.id.widget_title_viewport, "setBackgroundTintList", wellTint)
                }
            }
            if (hasTitle) {
                val shownTitle = title ?: "Tidak ada lagu"
                val titleSp = if (isStrip) STRIP_TITLE_SP else if (isTall) TALL_TITLE_SP else TITLE_SP
                val fixedDp = when {
                    isStrip -> STRIP_TITLE_FIXED_WIDTH_DP
                    isSlim -> SLIM_FIXED_WIDTH_DP
                    isCompact -> COMPACT_FIXED_WIDTH_DP
                    isTall -> TALL_FIXED_WIDTH_DP
                    else -> FULL_FIXED_WIDTH_DP
                }
                // Skin panggang penuh: sisi kanan pelat dipakai emblem, judul dan artis berhenti sebelum itu.
                val emblemRoom = ownFace && mode == CrtFrameGeometry.Mode.FULL
                val emblemEnd = BakedSkin.of(skin?.identity)?.emblemEndDp ?: WELL_END_DP
                if (mode == CrtFrameGeometry.Mode.FULL) {
                    val dp = context.resources.displayMetrics.density
                    val end = if (emblemRoom) emblemEnd else WELL_END_DP
                    views.setViewPadding(R.id.widget_well, (WELL_START_DP * dp).toInt(), 0, (end * dp).toInt(), (WELL_BOTTOM_DP * dp).toInt())
                }
                val columnDp = if (isBar) BarMetrics(minWidthDp, frameSize.second).column
                    else minWidthDp - fixedDp - 2f * extraPadDp - if (emblemRoom) emblemEnd - WELL_END_DP else 0
                val titlePlan = planTitle(context, shownTitle, titleSp, columnDp)
                val scrolling = titlePlan.segments > 0
                // Dua tampilan di viewport: statis (muat; ellipsize end) ATAU ViewFlipper (geser). Warna/teks diisi keduanya (yang tersembunyi tak basi).
                val titleColor = if (isBar) bar.title else skin?.text ?: CrtWidgetPainter.BRIGHT
                views.setTextViewText(R.id.widget_title_static, shownTitle)
                views.setTextColor(R.id.widget_title_static, titleColor)
                views.setTextViewText(R.id.widget_title, titlePlan.display)
                views.setTextColor(R.id.widget_title, titleColor)
                // Mode geser menggandakan teks: pembaca layar tetap membaca judul SEKALI (selalu diatur agar tak basi pada view yang didaur ulang).
                views.setContentDescription(R.id.widget_title, shownTitle)
                views.setViewVisibility(R.id.widget_title_static, if (scrolling) View.GONE else View.VISIBLE)
                views.setViewVisibility(R.id.widget_title_flipper, if (scrolling) View.VISIBLE else View.GONE)
                if (scrolling) {
                    // Batch 646 — margin 0 + `setDisplayedChild(0)` (kembali ke awal) ditambahkan SETELAH loop, hanya bila geseran tak bisa dilanjutkan.
                    scrollViews.add(views)
                    marqueeLanes.add(WidgetMarqueeDriver.Lane(id, layoutRes, titlePlan.segments, titlePlan.display))
                }
            }
            views.setOnClickPendingIntent(R.id.widget_next, servicePendingIntent(context, ACTION_NEXT, 2))
            views.setOnClickPendingIntent(R.id.widget_prev, servicePendingIntent(context, ACTION_PREVIOUS, 3))
            if (!isCompact || isBar) {
                views.setTextViewText(R.id.widget_artist, artist ?: "Buka SONIX")
                views.setTextColor(R.id.widget_artist, if (isBar) bar.artist else skin?.textDim ?: CrtWidgetPainter.SECONDARY)
            }

            if (!isBar) {
                val face = if (sculpted && mode == CrtFrameGeometry.Mode.FULL) sculptedPlay else playGlyph
                if (face != null) {
                    views.setImageViewBitmap(R.id.widget_play_pause, face)
                } else {
                    views.setImageViewResource(R.id.widget_play_pause, playRes)
                }
                views.setImageViewBitmap(R.id.widget_album_art, artPlate)
            }

            // Batch 798 — saat jeda, Putar lewat PillNudgeActivity agar pil Dynamic Bar bertahan; saat memutar tetap langsung ke service.
            val playPausePending = if (isPlaying) {
                servicePendingIntent(context, ACTION_TOGGLE_PLAY, 1)
            } else {
                PendingIntent.getActivity(
                    context, PILL_NUDGE_REQUEST,
                    Intent(context, PillNudgeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            views.setOnClickPendingIntent(R.id.widget_play_pause, playPausePending)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPending = PendingIntent.getActivity(
                context, 0, openAppIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_album_art, openAppPending)
            if (hasTitle) views.setOnClickPendingIntent(R.id.widget_title_viewport, openAppPending)

            pendingViews.add(id to views)
        }
        // Batch 646 — lanjutkan geseran bila konfigurasi lajur sama & masih berjalan; selain itu update penuh mengembalikan geseran ke awal: margin 0 +
        // `setDisplayedChild(0)` memulai segmen ke-0 (menghapus sisa transformasi animasi lama yang ditahan fillAfter; host mendaur ulang view, jadi tanpa
        // ini margin/transformasi lama bertahan). Dulu SELALU di-reset: tiap tekan play/jeda widget melompatkan judul ke awal.
        val continueMarquee = WidgetMarqueeDriver.canContinue(marqueeLanes)
        if (!continueMarquee) {
            for (v in scrollViews) {
                v.setViewLayoutMargin(R.id.widget_title, RemoteViews.MARGIN_LEFT, 0f, TypedValue.COMPLEX_UNIT_DIP)
                v.setDisplayedChild(R.id.widget_title_flipper, 0)
            }
        }
        for ((wid, v) in pendingViews) manager.updateAppWidget(wid, v)
        // Batch 641 — SETELAH semua update penuh terkirim (partial berikutnya tak mendahului layout baru di host).
        WidgetMarqueeDriver.configure(context, marqueeLanes, isPlaying, continueMarquee)
    }

    private fun servicePendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        // Widget taps happen with no guarantee the app process is alive — e.g. right after
        // the user swipes AudioPlayer away from recent apps and the system reclaims the
        // process. PendingIntent.getService() sends the intent as a plain Context.startService(),
        // which Android 8+ (API 26) actively REFUSES to start from that background state
        // (IllegalStateException), so the service — and everything in it, including the
        // cold-start restore logic in PlaybackService — never even runs. getForegroundService()
        // instead calls startForegroundService(), which IS allowed from the background, on the
        // condition the service promotes itself with startForeground() within 5 seconds —
        // PlaybackService's cold-start path already does exactly that as its very first step.
        // Batch 402: pre-O getService() fallback removed — minSdk 31 (Batch 290) guarantees
        // API>=26 on every installable device, so that branch was unreachable dead code.
        return PendingIntent.getForegroundService(context, requestCode, intent, flags)
    }

    private fun loadAlbumArtBitmap(context: Context, uri: Uri, sizePx: Int): Bitmap? {
        // Batch 719 — pakai hasil terakhir untuk (URI, ukuran) yang sama; lagu tanpa sampul tak lagi memanggil loadThumbnail berulang.
        val memoKey = "$uri#$sizePx"
        when (val recalled = artMemo.recall(memoKey, SystemClock.elapsedRealtime())) {
            is ThumbnailMemo.Recall.Hit -> return recalled.value
            ThumbnailMemo.Recall.Miss -> return null
            ThumbnailMemo.Recall.Unknown -> Unit
        }
        return try {
            // Batch 402: pre-Q decodeStream() fallback removed — minSdk 31 guarantees API>=29
            // on every installable device, so that branch was unreachable dead code.
            val bitmap = context.contentResolver.loadThumbnail(uri, android.util.Size(sizePx, sizePx), null)
            artMemo.rememberHit(memoKey, bitmap, SystemClock.elapsedRealtime())
            bitmap
        } catch (e: java.io.IOException) {
            // Batch 719/721 — "tanpa sampul": ImageDecoder.DecodeException (perangkat ini) adalah turunan IOException, begitu pula
            // FileNotFoundException; keduanya diingat 10 mnt supaya pembaruan berikutnya tak memanggil loadThumbnail lagi. Batch 721:
            // dipisah lewat urutan `catch` (bukan `e is ...` di dalam catch) — detekt `InstanceOfCheckForException` (run #147, 2 temuan).
            ArtFailureLog.logFailure(context, "WidgetUpdater", "Gagal muat artwork widget", uri, sizePx, e)
            artMemo.rememberMiss(memoKey, SystemClock.elapsedRealtime())
            null
        } catch (e: Exception) {
            // Widget jatuh balik ke ikon aplikasi kalau ini gagal (masih terlihat wajar di layar
            // beranda), tapi dicatat supaya kegagalan muat artwork tidak sepenuhnya tak terlihat.
            // Batch 622 — DecodeException (lagu tanpa sampul) = 1 baris WARN; galat lain tetap ERROR + stacktrace; + probe 1x per URI.
            // Batch 719 — SecurityException dll. (izin/transien) TIDAK diingat supaya pembaruan berikutnya mencoba lagi.
            ArtFailureLog.logFailure(context, "WidgetUpdater", "Gagal muat artwork widget", uri, sizePx, e)
            null
        }
    }

    /**
     * Salinan ikon [resId] (PNG ivory) yang diwarnai [color] (SRC_IN: alfa asli dipertahankan, RGB diganti).
     * Dipakai glif tombol CRT. Gagal = null -> layout tetap memakai PNG asli. Bitmap kecil (72px basis, di-skala densitas), jauh di bawah batas RemoteViews.
     */
    private fun tintedGlyph(context: Context, resId: Int, color: Int): Bitmap? = try {
        val source = BitmapFactory.decodeResource(context.resources, resId)
        if (source == null) {
            null
        } else {
            val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
            }
            Canvas(output).drawBitmap(source, 0f, 0f, paint)
            output
        }
    } catch (e: Exception) {
        AppLogger.e("WidgetUpdater", "Gagal mewarnai ikon widget", e)
        null
    }
}
