package com.rudi.audioplayer.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size as PixelSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.ui.theme.isTactileTheme
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isCalmRetroTheme
import com.rudi.audioplayer.ui.theme.calmScanlines
import com.rudi.audioplayer.ui.theme.BrutalTileShape
import com.rudi.audioplayer.ui.theme.LocalIsDarkTheme
import com.rudi.audioplayer.ui.theme.brutalSunkenFrame
import com.rudi.audioplayer.ui.theme.isSynthwaveTheme
import com.rudi.audioplayer.ui.theme.isUltramarineTheme
import com.rudi.audioplayer.ui.theme.SkeuGilt
import com.rudi.audioplayer.ui.theme.SkeuGiltDeep
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rudi.audioplayer.ui.theme.Radius
import com.rudi.audioplayer.util.DecorBudget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.withTransform
import com.rudi.audioplayer.ui.theme.neuRowTile
import kotlin.math.max

// Batch 510 — Wave 2 T6 (docs/PENDING_CodeTidyPlan.md): AlbumArtHero dipindah MOVE-ONLY dari
// NowPlayingScreen.kt (baris 1715-2029 termasuk KDoc, snapshot v509). Badan fungsi & KDoc identik
// karakter-per-karakter; yang berubah hanya visibilitas `private` -> `internal` (dipanggil
// NowPlayingScreen()). Kelas risiko R3 (berisi gesture swipe horizontal next/previous + springback,
// Batch 178/256/434) — gesture brightness/volume BUKAN di sini (ada di Box induk NowPlayingScreen).
// Paket sama.

/** Apple Music-style hero art: a large rounded-square image with a soft ambient glow
 * (tinted by the same accent color already extracted from this song's artwork) instead of
 * the old spinning vinyl. Horizontal swipe-to-skip gesture logic is unchanged from before.
 * Batch 346 — `artSize` baru (dulu literal 280.dp hardcode di sini): caller (NowPlayingScreen)
 * sekarang menghitung ukuran dinamis ("art scale dinamis") dan meneruskannya ke sini. Glow
 * Box tetap `artSize + 20.dp` (rasio 300/280 lama dipertahankan persis). */
@Composable
internal fun AlbumArtHero(
    artworkUri: Uri?,
    accentColor: Color,
    artSize: Dp,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var totalDrag by remember { mutableFloatStateOf(0f) }
    // Batch 178 — Now Playing item 10/11 fix: swipe-to-skip di sini sebelumnya 0 feedback
    // visual selama drag berlangsung (cuma haptic SEKALI di dragEnd kalau lolos threshold
    // 120px) — beda dari gesture brightness/volume di Box induk (GestureIndicatorBadge
    // muncul LIVE mengikuti drag). User tidak tahu sudah "cukup jauh" menggeser sampai
    // jarinya dilepas. `dragOffset` bikin art ikut bergeser mengikuti jari (clamp ±48dp,
    // damped 0.5x — bukan 1:1, supaya tidak terkesan bisa diseret jauh tak terbatas) lalu
    // spring balik ke tengah begitu jari dilepas/gesture dibatalkan. Threshold/logic
    // swipe-next/prev itu sendiri (totalDrag, 120px) SAMA SEKALI TIDAK DIUBAH — murni layer
    // visual tambahan di atasnya, bukan perubahan playback/navigation logic.
    // Batch 434 — User laporan: "effect bounce juga masih stuttering, belum smooth like
    // butter!!". SAMA KELAS BUG dgn Batch 433 (`ui/theme/IosScrollPhysics.kt`), file BEDA:
    // `onHorizontalDrag` di bawah sebelumnya menulis posisi lewat `dragScope.launch {
    // dragOffset.snapTo(...) }` di SETIAP delta drag. `Animatable.snapTo` cuma suspend (dijaga
    // `MutatorMutex` internal) — tiap delta bikin coroutine baru lewat `launch` alih-alih
    // menulis nilai langsung, dan coroutine-coroutine ini bisa menumpuk/tidak berurutan saat
    // drag cepat (persis root cause Batch 433). Efeknya RANGKAP di sini dibanding kasus
    // scroll: springback `onDragEnd`/`onDragCancel` (`animateTo`) masuk `MutatorMutex` queue
    // YANG SAMA dgn `snapTo` — kalau masih ada `snapTo` lama menumpuk pas jari lepas, pegas
    // balik ("bounce") baru mulai SETELAH semuanya itu beres (bukan seketika jari lepas),
    // persis gejala "belum smooth like butter" yang dilaporkan.
    //
    // Fix: pola identik Batch 433 — `dragOffsetPx` (`MutableFloatState` polos) jadi sumber
    // kebenaran SINKRON yang dibaca `graphicsLayer` (ditulis LANGSUNG, 0 coroutine, dari
    // `onHorizontalDrag`). `dragOffset` (`Animatable`) TETAP ADA, sekarang HANYA dipakai di
    // fase springback (`onDragEnd`/`onDragCancel`, sudah suspend by design) — `snapTo` posisi
    // drag TERAKHIR dulu (titik AWAL pegas balik = posisi jari terakhir yang benar), lalu tiap
    // frame animasinya disinkronkan balik ke `dragOffsetPx` lewat parameter `block` resmi
    // `Animatable.animateTo`. `onDragStart` baru panggil `dragOffset.stop()` — jaring pengaman
    // supaya kalau user mulai drag BARU sementara springback drag SEBELUMNYA masih jalan,
    // `block` lama itu berhenti menimpa `dragOffsetPx` (perilaku ini otomatis didapat GRATIS
    // sebelum fix ini krn semua tulisan lewat 1 `Animatable`/`MutatorMutex` yang sama —
    // konsekuensi wajib dipulihkan manual sekarang krn jalur drag aktif sudah lepas dari
    // Animatable itu). `totalDrag`/threshold 120px/haptic/`dampingRatio`/`stiffness` (Batch 256)
    // TIDAK disentuh — sumbu bug ini murni SINKRON vs ASINKRON penulisan offset, bukan
    // parameter gesture/pegasnya.
    //
    // **Belum ditest di device asli** (tidak ada env Android nyata/device fisik di sesi ini) —
    // perlu konfirmasi: drag horizontal cepat berulang (swipe next/prev), springback di
    // dragEnd/dragCancel, dan drag baru yang menyusul cepat sebelum springback lama selesai —
    // semuanya diharapkan 0 regresi ke threshold/haptic/karakter pegas Batch 178/256 yang sudah
    // disetujui user.
    val dragOffsetPx = remember { mutableFloatStateOf(0f) }
    val dragOffset = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer { translationX = dragOffsetPx.floatValue }
            .pointerInput(Unit) {
            val maxOffsetPx = 48.dp.toPx()
            // Batch 256 — POLISH_AUDIT §Motion: stiffness = Spring.StiffnessLow ditambah ke 2
            // spring snap-back di bawah (onDragEnd + onDragCancel), dulu default (Medium),
            // beda dari bouncyPress (Utils.kt) & entrance spring (baris ~410) yg sama-sama pakai
            // StiffnessLow eksplisit — biar swipe-snap terasa 1 sistem sama animasi bouncy lain
            // di screen ini, bukan 2 "rasa" beda. dampingRatio (MediumBouncy) tidak diubah.
            // Batch 581 — User: efek bounce stuttering/buggy -> 2 spring snap-back di bawah kembali
            // ke nilai default Compose (DampingRatioNoBouncy + StiffnessMedium = `spring()` polos):
            // tanpa overshoot/pantulan. Threshold 120px/haptic/logika swipe TIDAK disentuh.
            detectHorizontalDragGestures(
                onDragStart = {
                    totalDrag = 0f
                    // Batch 434 — hentikan springback lama (kalau masih jalan) supaya block-nya
                    // stop menimpa dragOffsetPx; lihat catatan Batch 434 di atas fungsi ini.
                    dragScope.launch { dragOffset.stop() }
                },
                onDragEnd = {
                    if (totalDrag < -120f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeNext()
                    } else if (totalDrag > 120f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipePrevious()
                    }
                    dragScope.launch {
                        dragOffset.snapTo(dragOffsetPx.floatValue)
                        dragOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) {
                            dragOffsetPx.floatValue = value
                        }
                    }
                },
                onDragCancel = {
                    dragScope.launch {
                        dragOffset.snapTo(dragOffsetPx.floatValue)
                        dragOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) {
                            dragOffsetPx.floatValue = value
                        }
                    }
                },
                onHorizontalDrag = { change, dragAmount ->
                    totalDrag += dragAmount
                    change.consume()
                    dragOffsetPx.floatValue = (totalDrag * 0.5f).coerceIn(-maxOffsetPx, maxOffsetPx)
                }
            )
        }
    ) {
        val isTactile = isTactileTheme()
        val isSkeu = isSkeuTheme()
        val isPanelTheme = isTactile || isSkeu
        // CRT scanlines Calm Retro tetap dipasang SETELAH clip (terkurung di dalam bentuk art).
        val isCalmRetroHero = isCalmRetroTheme()
        val isDark = LocalIsDarkTheme.current
        // Batch 347 — sudut piringan proporsional thd ukuran art (baseline 280dp; `Radius.hero`
        // global TIDAK diubah). Cabang Tactile/Skeu tetap `MaterialTheme.shapes.large`.
        val heroCornerRadius = Radius.hero * (artSize / 280.dp)
        val isKlein = isUltramarineTheme()
        val isSynthwave = isSynthwaveTheme()
        val heroShape = if (isKlein) BrutalTileShape else if (isPanelTheme || isSynthwave) MaterialTheme.shapes.large else RoundedCornerShape(heroCornerRadius)
        // Batch 560 — user (screenshot): "album tidak menampilkan effect depth sama sekali saat
        // tidak ada kontak". Dulu hero hanya bayangan jatuh tipis (neuCastOnly + .shadow) -> datar
        // saat diam. Kini SEMUA tema: PELAT TIMBUL (`neuRowTile`: Tactile -> tactileEmboss,
        // Neumorphism -> skeuEmboss, lainnya -> neuSurface; permukaan + bevel + bayangan Gaussian
        // 3 lapis) berisi ART CEKUNG (bingkai `frameInset`, bayangan dalam kiri-atas gelap /
        // kanan-bawah terang). Ukuran luar pelat = `artSize` (layout NowPlaying tak berubah); art
        // di dalam mengecil sebesar 2x bingkai.
        val frameInset = (artSize * 0.045f).coerceIn(8.dp, 14.dp)
        val innerShape = if (isKlein) BrutalTileShape
        else if (isPanelTheme || isSynthwave) MaterialTheme.shapes.medium
        else RoundedCornerShape((heroCornerRadius - frameInset).coerceAtLeast(8.dp))
        // Glow aksen di belakang. Batch 560 — fix kotak terang (blur default `Rectangle` memotong glow di tepi Box) -> glow
        // harus meluruh halus keluar tepi Box.
        // Batch 740 — log v739 `terikat=GPU`: `blur(90.dp, Unbounded)` = RenderEffect Gaussian sigma ~250 px yang dirender ulang
        // SETIAP frame Now Playing (offscreen + beberapa pass di Mali). Diganti SATU gradien radial (peluruhan Gaussian ditiru
        // 4 stop alpha; gambar di luar batas Box diizinkan Compose, sama seperti `Unbounded`) = 1 pass tanpa lapisan offscreen.
        // Level MINIMAL ([DecorBudget]) mematikannya sama sekali.
        val glowOn = DecorBudget.level < DecorBudget.MINIMAL && !isKlein
        Box(
            modifier = Modifier
                .size(artSize + 20.dp)
                .drawBehind {
                    if (!glowOn) return@drawBehind
                    // Halo bertingkat: tiga cakram rata sepusat. Tepi yang berundak dibaca mata sebagai cahaya.
                    val base = size.minDimension / 2f
                    drawCircle(accentColor, radius = base + 66.dp.toPx(), center = center, alpha = 0.04f)
                    drawCircle(accentColor, radius = base + 40.dp.toPx(), center = center, alpha = 0.06f)
                    drawCircle(accentColor, radius = base + 18.dp.toPx(), center = center, alpha = 0.09f)
                }
        )
        // Batch 562 — user: "Album hero masih kurang berasa realistic depth nya saat idle". Statis (0
        // animasi/sensor/loop: aman baterai), 4 petunjuk kedalaman TAMBAHAN di atas Batch 560:
        // (1) bayangan LANTAI = elips gelap tepat di bawah pelat (benda tampak melayang, bukan menempel);
        // (2) pelat naik 14 -> 16dp (skala bayangan mesin maks 2x) + cahaya pantul warna aksen di bingkai;
        // (3) art ditutup "kaca": kilau diagonal + catchlight tepi atas + vignette sudut (lengkung cembung);
        // (4) bayangan bibir bingkai pada art dipertebal (band 10 -> 14dp). Revert = `SONIX_v561.zip`.
        Box(
            modifier = Modifier
                .size(artSize)
                .drawBehind {
                    // Klein: bayangan keras milik tile, tanpa elips lembut.
                    if (isKlein) return@drawBehind
                    val cx = size.width / 2f
                    val cy = size.height + 10.dp.toPx()
                    val r = size.width * 0.50f
                    withTransform({ scale(1f, 0.13f, pivot = Offset(cx, cy)) }) {
                        val shade = if (isDark) 0.30f else 0.14f
                        drawCircle(Color.Black, radius = r, center = Offset(cx, cy), alpha = shade * 0.6f)
                        drawCircle(Color.Black, radius = r * 0.68f, center = Offset(cx, cy), alpha = shade)
                    }
                }
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(artSize)
                // Batch 764 — Klein ikut tile brutalis (pelat timbul potong, art cekung); tema lain kedalaman lama.
                .neuRowTile(shape = heroShape, elevation = 16.dp)
                // Cahaya pantul aksen pada bingkai (ter-clip ke bentuk pelat; art menutupi tengah).
                .clip(heroShape)
                .drawWithCache {
                    val rim = heroShape.createOutline(size, layoutDirection, this)
                    val band = Stroke(width = frameInset.toPx())
                    onDrawBehind {
                        if (!isKlein) drawOutline(rim, accentColor, alpha = if (isDark) 0.20f else 0.14f, style = band)
                    }
                }
        ) {
            AlbumArt(
                artworkUri = artworkUri,
                modifier = Modifier
                    .size(artSize - frameInset * 2)
                    .clip(innerShape)
                    .then(if (isCalmRetroHero) Modifier.calmScanlines() else Modifier)
                    .then(if (isKlein) Modifier.brutalSunkenFrame(isDark) else Modifier)
                    .drawWithCache {
                        // Kaca dan bibir bingkai dipanggang sekali per ukuran: warna rata bertepi keras, tanpa gradien.
                        val w = size.width
                        val h = size.height
                        val glare = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w * 0.62f, 0f)
                            lineTo(0f, h * 0.62f)
                            close()
                        }
                        val outline = innerShape.createOutline(size, layoutDirection, this)
                        val step = 6.dp.toPx()
                        val lip = 3.dp.toPx()
                        val line = 1.5.dp.toPx()
                        val fillet = Stroke(width = 2.5.dp.toPx())
                        val dark = Color.Black.copy(alpha = if (isDark) 0.24f else 0.15f)
                        val light = Color.White.copy(alpha = if (isDark) 0.14f else 0.30f)
                        onDrawWithContent {
                            drawContent()
                            if (isKlein) return@onDrawWithContent
                            drawPath(glare, Color.White, alpha = if (isDark) 0.07f else 0.12f)
                            // Sumur cekung: dua undakan bayangan kiri-atas, satu bibir terang kanan-bawah.
                            drawRect(dark, size = Size(w, step))
                            drawRect(dark, size = Size(w, step * 2f))
                            drawRect(dark, topLeft = Offset(0f, step * 2f), size = Size(step, h - step * 2f))
                            drawRect(dark, topLeft = Offset(step, step * 2f), size = Size(step, h - step * 2f))
                            drawRect(light, topLeft = Offset(0f, h - lip), size = Size(w, lip))
                            drawRect(light, topLeft = Offset(w - lip, 0f), size = Size(lip, h - lip))
                            drawRect(Color.White.copy(alpha = 0.40f), topLeft = Offset(w * 0.16f, 0f), size = Size(w * 0.68f, line))
                            if (isSkeu) {
                                val gilt = if (isDark) SkeuGilt else SkeuGiltDeep
                                drawOutline(outline, gilt, alpha = 0.70f, style = fillet)
                            }
                        }
                    }
            )
        }
    }
}

// Batch 740 — LATAR NOW PLAYING tanpa blur. Dulu `AlbumArt(...).blur(60.dp).alpha(0.5f)` layar penuh: RenderEffect Gaussian sigma
// ~165 px atas bitmap 512 px yang dimuat ulang tiap frame Now Playing (log v739: `terikat=GPU`, gpu p90 18-31 ms). Kini sampul
// diperkecil SEKALI (thread IO) ke ~24 px lewat halving bertahap (filter bilinear tiap langkah = rata-rata area, tanpa aliasing),
// lalu ditampilkan membesar dengan filter bilinear = bidang warna lembut setara blur; digambar di lapisan perangkat keras
// (`Offscreen`, alpha di lapisan) sehingga tiap frame hanya 1x blit. Gagal muat = hanya tint `surfaceVariant` (sama seperti
// `AlbumArt` tanpa sampul dulu). Memo 6 entri supaya buka-tutup Now Playing tak mendekode ulang.
private const val SOFT_SOURCE_PX = 128
private const val SOFT_TARGET_PX = 24
private val softBackdropMemo = LruCache<String, ImageBitmap>(6)

/**
 * Latar Now Playing DIPANGGANG x1: dasar + sampul lembut ber-[alpha] + [wash] dilebur di bitmap kecil (24 px),
 * lalu digambar sebagai SATU lapisan opak (dulu dasar + gambar + selubung + layer offscreen).
 */
@Composable
internal fun BakedArtBackdrop(artworkUri: Uri?, alpha: Float, base: Color, fallback: Color, wash: Color, modifier: Modifier = Modifier) {
    val appContext = LocalContext.current.applicationContext
    val soft by produceState<ImageBitmap?>(null, artworkUri) {
        value = if (artworkUri == null) {
            null
        } else {
            withContext(Dispatchers.IO) { loadSoftBackdrop(appContext, artworkUri) }
        }
    }
    val source = if (DecorBudget.level < DecorBudget.MINIMAL) soft else null
    val baked = remember(source, alpha, base, wash) {
        source?.let { bakeBackdrop(it, alpha, base, wash) }
    }
    if (baked != null) {
        Image(
            bitmap = baked,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.Medium,
            modifier = modifier
        )
    } else {
        Box(modifier.background(wash.compositeOver(fallback.copy(alpha = alpha).compositeOver(base))))
    }
}

private fun bakeBackdrop(source: ImageBitmap, alpha: Float, base: Color, wash: Color): ImageBitmap {
    val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    canvas.drawColor(base.toArgb())
    val paint = android.graphics.Paint().apply { this.alpha = (alpha * 255f).toInt() }
    canvas.drawBitmap(source.asAndroidBitmap(), 0f, 0f, paint)
    canvas.drawColor(wash.toArgb())
    return out.asImageBitmap()
}

private fun loadSoftBackdrop(context: Context, uri: Uri): ImageBitmap? {
    val key = uri.toString()
    softBackdropMemo.get(key)?.let { return it }
    val result = runCatching {
        val thumb = context.contentResolver.loadThumbnail(uri, PixelSize(SOFT_SOURCE_PX, SOFT_SOURCE_PX), null)
        val base = if (thumb.config == Bitmap.Config.HARDWARE) thumb.copy(Bitmap.Config.ARGB_8888, false) else thumb
        var current: Bitmap = base ?: return@runCatching null
        while (current.width > SOFT_TARGET_PX && current.height > SOFT_TARGET_PX) {
            current = Bitmap.createScaledBitmap(
                current,
                max(SOFT_TARGET_PX, current.width / 2),
                max(SOFT_TARGET_PX, current.height / 2),
                true
            )
        }
        current.asImageBitmap()
    }.getOrNull()
    if (result != null) softBackdropMemo.put(key, result)
    return result
}
