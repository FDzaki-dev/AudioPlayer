package com.rudi.audioplayer.bubble

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import com.rudi.audioplayer.util.SafeGuard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Batch 660 — SKIN SPACE untuk bubble mini player melayang. Bubble = overlay View (bukan Compose), jadi kosmos
// tema Space (SpaceCosmos.kt) DIGAMBAR ULANG pakai android.graphics di 3 Drawable: [SpaceSkinDrawable] (panel
// kapsul + lencana minimized: void gradien, 3 awan nebula hanyut, bintang berkelip + kilau silang, meteor, kilatan
// kaca, rim sweep cyan-violet-rose berputar, halo + cincin planet + bulan mengorbit), [SpaceOrbDrawable] (orb
// Play berpendar), [SpaceKeyDrawable] (kenop kristal Prev/Next). Aturan performa (pelajaran Batch 328/440):
// Statis: warna rata, 0 gradien, 0 animasi. Lencana dan panel digambar sekali per perubahan.
// otomatis saat view tak terlihat (setVisible -> layar mati / bubble diminimize = 0 biaya) dan statis bila animator
// Warna = cermin token Color.kt (Space*), sengaja literal agar Service overlay tak menarik Compose.

internal object SpaceBubblePalette {
    val ACCENT: Int = 0xFF5CD6FF.toInt()
    val NEBULA_INDIGO: Int = 0xFF4B3FD8.toInt()
    val NEBULA_VIOLET: Int = 0xFF8E5CF7.toInt()
    val NEBULA_ROSE: Int = 0xFFE0589F.toInt()
    val STAR_WHITE: Int = 0xFFF2F5FF.toInt()
    val STAR_GOLD: Int = 0xFFFFD58A.toInt()
    val VOID_TOP: Int = 0xFF0C1030.toInt()
    val VOID_MID: Int = 0xFF150F40.toInt()
    val VOID_BOTTOM: Int = 0xFF080520.toInt()
    val ORB_HIGHLIGHT: Int = 0xFFE8FBFF.toInt()
    val ORB_DEEP: Int = 0xFF3B7DF0.toInt()
    val KEY_TOP: Int = 0xFF262E66.toInt()
    val KEY_MID: Int = 0xFF121738.toInt()
    val KEY_BOTTOM: Int = 0xFF0A0D22.toInt()

    const val TINT_WHITE = 0
    const val TINT_CYAN = 1
    const val TINT_GOLD = 2

    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    fun starColor(tint: Int): Int = when (tint) {
        TINT_CYAN -> ACCENT
        TINT_GOLD -> STAR_GOLD
        else -> STAR_WHITE
    }
}

/** Matematika murni (tanpa Android) — diuji di SpaceBubbleMathTest. */
internal object SpaceBubbleMath {
    const val TWO_PI = 6.2831855f

    fun wrapUnit(v: Float): Float = v - floor(v)

    /** Kedipan bintang 0,22..1,0 — kuadrat supaya sebagian besar waktu redup, sesekali berkilau. */
    fun twinkle(phase: Float, periodS: Float, t: Float): Float {
        if (periodS <= 0f) return 1f
        val k = 0.5f + 0.5f * sin(TWO_PI * (t / periodS + phase))
        return 0.22f + 0.78f * k * k
    }

    /** Kemajuan 0..1 selama jendela aktif tiap [periodS] detik; -1 bila sedang tidak aktif (meteor/kilatan). */
    fun burstProgress(t: Float, periodS: Float, activeFraction: Float, offsetS: Float): Float {
        if (periodS <= 0f || activeFraction <= 0f) return -1f
        val cycle = wrapUnit((t + offsetS) / periodS)
        return if (cycle < activeFraction) cycle / activeFraction else -1f
    }

    fun orbitAngle(t: Float, periodS: Float, startRad: Float): Float {
        if (periodS <= 0f) return startRad
        return startRad + TWO_PI * wrapUnit(t / periodS)
    }

    /** Denyut halus 0..1 (mulai 0,5). */
    fun pulse(t: Float, periodS: Float): Float {
        if (periodS <= 0f) return 1f
        return 0.5f + 0.5f * sin(TWO_PI * t / periodS)
    }
}

/** Posisi bintang dibangkitkan SEKALI & deterministik (seed tetap) — tak ada alokasi per frame. */
internal class SpaceBubbleStars(val count: Int, seed: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val weight = FloatArray(count) // 0..1, 1 = paling terang/besar
    val phase = FloatArray(count)
    val period = FloatArray(count) // detik per satu kedipan penuh
    val tint = IntArray(count)

    init {
        val rnd = Random(seed)
        for (i in 0 until count) {
            x[i] = rnd.nextFloat()
            y[i] = rnd.nextFloat()
            val roll = rnd.nextFloat()
            weight[i] = roll * roll
            phase[i] = rnd.nextFloat()
            period[i] = 3f + rnd.nextFloat() * 6f
            val tintRoll = rnd.nextFloat()
            tint[i] = when {
                tintRoll < 0.58f -> SpaceBubblePalette.TINT_WHITE
                tintRoll < 0.84f -> SpaceBubblePalette.TINT_CYAN
                else -> SpaceBubblePalette.TINT_GOLD
            }
        }
    }
}

/** Skin statis: satu bingkai pada t = 0, tak pernah menjadwalkan gambar ulang. */
private class SpaceClock {
    val seconds = 0f
    val running = false

    fun start() = Unit

    fun stop() = Unit
}

private const val PANEL_STAR_COUNT = 28
private const val BADGE_STAR_COUNT = 9
private const val RIM_PERIOD_S = 10f
private const val MOON_PERIOD_S = 7f
private const val BADGE_PLANET_DP = 17f
private const val MOON_TAIL = 6

/**
 * Latar kapsul/lencana Space. [badge] = false: panel mini player (kapsul penuh); true: lencana 48dp saat diminimize
 * (lingkaran, planet di tengah otomatis). Pada panel, pusat+jari-jari planet diberikan Service lewat [setPlanet]
 * (diambil dari posisi nyata ImageView sampul, jadi selalu konsentris dgn sampul walau ukuran layout berubah).
 */
internal class SpaceSkinDrawable(private val density: Float, private val badge: Boolean) : Drawable(), Animatable {

    private val stars = SpaceBubbleStars(if (badge) BADGE_STAR_COUNT else PANEL_STAR_COUNT, if (badge) 6601 else 6602)
    private val clock = SpaceClock()

    private val clipPath = Path()
    private val rimPath = Path()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val orbitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val cloudColors = IntArray(CLOUD_COUNT)
    private val cloudCx = FloatArray(CLOUD_COUNT)
    private val cloudCy = FloatArray(CLOUD_COUNT)
    private val cloudR = FloatArray(CLOUD_COUNT)

    private var cornerPx = 0f
    private var planetX = 0f
    private var planetY = 0f
    private var planetR = 0f
    private var failureReported = false

    fun setPlanet(cx: Float, cy: Float, r: Float) {
        if (planetX == cx && planetY == cy && planetR == r) return
        applyPlanet(cx, cy, r)
        invalidateSelf()
    }

    private fun applyPlanet(cx: Float, cy: Float, r: Float) {
        planetX = cx
        planetY = cy
        planetR = r
    }

    private fun cloud(i: Int, cx: Float, cy: Float, r: Float, color: Int, alpha: Float) {
        cloudCx[i] = cx
        cloudCy[i] = cy
        cloudR[i] = r * 0.55f
        cloudColors[i] = SpaceBubblePalette.withAlpha(color, alpha * 0.45f)
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val p = SpaceBubblePalette
        cornerPx = min(w, h) / 2f
        clipPath.reset()
        clipPath.addRoundRect(0f, 0f, w, h, cornerPx, cornerPx, Path.Direction.CW)
        val strokeW = RIM_DP * density
        val inset = strokeW / 2f
        rimPath.reset()
        rimPath.addRoundRect(inset, inset, w - inset, h - inset, cornerPx - inset, cornerPx - inset, Path.Direction.CW)
        rimPaint.strokeWidth = strokeW

        val reach = max(w, h)
        cloud(0, w * 0.10f, h * 0.15f, reach * 0.62f, p.NEBULA_INDIGO, 0.60f)
        cloud(1, w * 0.62f, h * 1.00f, reach * 0.55f, p.NEBULA_VIOLET, 0.42f)
        cloud(2, w * 0.97f, h * 0.05f, reach * 0.40f, p.NEBULA_ROSE, 0.38f)
        if (badge) applyPlanet(w / 2f, h / 2f, BADGE_PLANET_DP * density)
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val saved = canvas.save()
        try {
            canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
            val t = clock.seconds
            val sky = canvas.save()
            canvas.clipPath(clipPath)
            drawSky(canvas, w, h, t)
            canvas.restoreToCount(sky)
            drawRim(canvas, w, h, t)
            drawPlanetDecor(canvas, t)
        } catch (e: Exception) {
            if (!failureReported) {
                failureReported = true
                SafeGuard.report("SpaceSkinDrawable", "draw", e)
            }
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float, t: Float) {
        fillPaint.color = SpaceBubblePalette.VOID_MID
        canvas.drawRect(0f, 0f, w, h, fillPaint)

        for (i in 0 until CLOUD_COUNT) {
            cloudPaint.color = cloudColors[i]
            canvas.drawCircle(cloudCx[i], cloudCy[i], cloudR[i], cloudPaint)
        }

        if (planetR > 0f) {
            haloPaint.color = SpaceBubblePalette.withAlpha(SpaceBubblePalette.ACCENT, 0.20f)
            canvas.drawCircle(planetX, planetY, planetR * 1.5f, haloPaint)
        }

        drawStars(canvas, w, h, t)
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, t: Float) {
        val p = SpaceBubblePalette
        for (i in 0 until stars.count) {
            val px = stars.x[i] * w
            val py = stars.y[i] * h
            val tw = SpaceBubbleMath.twinkle(stars.phase[i], stars.period[i], t)
            val weight = stars.weight[i]
            val color = p.starColor(stars.tint[i])
            val a = tw * (0.35f + 0.65f * weight)
            starPaint.color = p.withAlpha(color, a)
            canvas.drawCircle(px, py, (0.45f + 0.95f * weight) * density, starPaint)
            if (weight > 0.55f) {
                val len = (1.8f + 2.6f * weight) * density * (0.6f + 0.4f * tw)
                linePaint.color = p.withAlpha(color, a * 0.8f)
                linePaint.strokeWidth = 0.6f * density
                canvas.drawLine(px - len, py, px + len, py, linePaint)
                canvas.drawLine(px, py - len, px, py + len, linePaint)
            }
        }
    }

    private fun drawRim(canvas: Canvas, w: Float, h: Float, t: Float) {
        val p = SpaceBubblePalette
        glowPaint.color = p.withAlpha(p.ACCENT, 0.07f)
        glowPaint.strokeWidth = 5f * density
        canvas.drawPath(rimPath, glowPaint)
        glowPaint.color = p.withAlpha(p.NEBULA_VIOLET, 0.12f)
        glowPaint.strokeWidth = 3f * density
        canvas.drawPath(rimPath, glowPaint)
        rimPaint.color = p.withAlpha(p.ACCENT, 0.95f)
        canvas.drawPath(rimPath, rimPaint)
    }

    private fun drawPlanetDecor(canvas: Canvas, t: Float) {
        if (planetR <= 0f) return
        val p = SpaceBubblePalette
        ringPaint.color = p.withAlpha(p.ACCENT, 0.95f)
        ringPaint.strokeWidth = 2f * density
        canvas.drawCircle(planetX, planetY, planetR + 1.2f * density, ringPaint)
        val orbitR = planetR + 5.5f * density
        orbitPaint.color = p.withAlpha(p.STAR_WHITE, 0.16f)
        orbitPaint.strokeWidth = 0.7f * density
        canvas.drawCircle(planetX, planetY, orbitR, orbitPaint)

        val theta = SpaceBubbleMath.orbitAngle(t, MOON_PERIOD_S, 0.9f)
        for (k in MOON_TAIL downTo 1) {
            val a = theta - k * 0.16f
            moonPaint.color = p.withAlpha(p.STAR_GOLD, (1f - k / (MOON_TAIL + 1f)) * 0.5f)
            canvas.drawCircle(
                planetX + orbitR * cos(a), planetY + orbitR * sin(a),
                (1.7f - 0.2f * k) * density, moonPaint
            )
        }
        val mx = planetX + orbitR * cos(theta)
        val my = planetY + orbitR * sin(theta)
        moonPaint.color = p.withAlpha(p.STAR_GOLD, 0.28f)
        canvas.drawCircle(mx, my, 3.6f * density, moonPaint)
        moonPaint.color = p.STAR_WHITE
        canvas.drawCircle(mx, my, 1.7f * density, moonPaint)

        // Satelit kecil berlawanan arah, berkelip.
        val phi = SpaceBubbleMath.orbitAngle(t, MOON_PERIOD_S * 1.7f, 0.9f + PI.toFloat())
        moonPaint.color = p.withAlpha(p.ACCENT, SpaceBubbleMath.twinkle(0.3f, 2.6f, t))
        canvas.drawCircle(planetX + orbitR * cos(-phi), planetY + orbitR * sin(-phi), 1f * density, moonPaint)
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(bounds.left, bounds.top, bounds.right, bounds.bottom, cornerPx)
        outline.alpha = 1f
    }

    override fun start() = clock.start()
    override fun stop() = clock.stop()
    override fun isRunning(): Boolean = clock.running

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (visible) clock.start() else clock.stop()
        return changed
    }

    // Alpha/fade idle ditangani View.alpha di FloatingBubbleService, bukan di sini.
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val CLOUD_COUNT = 3
        const val RIM_DP = 1.5f
    }
}

/** Orb Play berpendar: aura berdenyut + riak melebar saat memutar, inti gradien cyan->indigo, kilau bintang. */
internal class SpaceOrbDrawable(private val density: Float) : Drawable(), Animatable {

    private val clock = SpaceClock()
    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private var playing = false
    private var failureReported = false

    fun setPlaying(value: Boolean) {
        if (playing == value) return
        playing = value
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val saved = canvas.save()
        try {
            canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
            drawOrb(canvas, w / 2f, h / 2f, min(w, h) / 2f, clock.seconds)
        } catch (e: Exception) {
            if (!failureReported) {
                failureReported = true
                SafeGuard.report("SpaceOrbDrawable", "draw", e)
            }
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    private fun drawOrb(canvas: Canvas, cx: Float, cy: Float, r: Float, t: Float) {
        val p = SpaceBubblePalette
        val coreR = r * CORE_FRACTION
        val scale = if (playing) 0.84f + 0.16f * SpaceBubbleMath.pulse(t, 1.8f) else 0.82f
        canvas.save()
        canvas.scale(scale, scale, cx, cy)
        auraPaint.color = p.withAlpha(p.ACCENT, if (playing) 0.36f else 0.22f)
        canvas.drawCircle(cx, cy, r * 0.82f, auraPaint)
        canvas.restore()

        if (playing) {
            val rp = SpaceBubbleMath.wrapUnit(t / 2.4f)
            ripplePaint.strokeWidth = 1.2f * density
            ripplePaint.color = p.withAlpha(p.ACCENT, (1f - rp) * 0.55f)
            canvas.drawCircle(cx, cy, coreR + (r - coreR) * rp, ripplePaint)
        }

        corePaint.color = p.ACCENT
        canvas.drawCircle(cx, cy, coreR, corePaint)
        rimPaint.strokeWidth = 1f * density
        rimPaint.color = p.withAlpha(p.STAR_WHITE, 0.55f)
        canvas.drawCircle(cx, cy, coreR - 0.5f * density, rimPaint)

        val gx = cx + 0.46f * coreR
        val gy = cy - 0.50f * coreR
        val tw = SpaceBubbleMath.twinkle(0.15f, 3.1f, t)
        val len = 3f * density * tw
        glintPaint.strokeWidth = 0.7f * density
        glintPaint.color = p.withAlpha(p.STAR_WHITE, 0.4f + 0.6f * tw)
        canvas.drawLine(gx - len, gy, gx + len, gy, glintPaint)
        canvas.drawLine(gx, gy - len, gx, gy + len, glintPaint)
    }

    override fun getOutline(outline: Outline) {
        outline.setOval(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    override fun start() = clock.start()
    override fun stop() = clock.stop()
    override fun isRunning(): Boolean = clock.running

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (visible) clock.start() else clock.stop()
        return changed
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val CORE_FRACTION = 0.70f
    }
}

/** Kenop kristal Prev/Next: cakram malam gradien, rim cyan tipis, busur kilau di atas. Statis (0 animasi). */
internal class SpaceKeyDrawable(private val density: Float) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcRect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val p = SpaceBubblePalette
        val r = min(w, h) / 2f
        val saved = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        fillPaint.color = p.KEY_MID
        canvas.drawCircle(w / 2f, h / 2f, r, fillPaint)
        rimPaint.strokeWidth = 1f * density
        rimPaint.color = p.withAlpha(p.ACCENT, 0.38f)
        canvas.drawCircle(w / 2f, h / 2f, r - 0.6f * density, rimPaint)
        val inset = 2.4f * density
        arcRect.set(inset, inset, w - inset, h - inset)
        arcPaint.strokeWidth = 1f * density
        arcPaint.color = p.withAlpha(p.STAR_WHITE, 0.16f)
        canvas.drawArc(arcRect, 200f, 140f, false, arcPaint)
        canvas.restoreToCount(saved)
    }

    override fun getOutline(outline: Outline) {
        outline.setOval(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
