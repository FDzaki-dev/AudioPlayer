package com.rudi.audioplayer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.AppLockStore
import com.rudi.audioplayer.ui.theme.LocalIsDarkTheme
import com.rudi.audioplayer.ui.theme.SkeuGilt
import com.rudi.audioplayer.ui.theme.SkeuGiltDeep
import com.rudi.audioplayer.ui.theme.SkeuRubyHi
import com.rudi.audioplayer.ui.theme.SkeuRubyLo
import com.rudi.audioplayer.ui.theme.SkeuWineDeep
import com.rudi.audioplayer.ui.theme.SkeuWineLit
import com.rudi.audioplayer.ui.theme.drawSkeuGem
import com.rudi.audioplayer.ui.theme.drawSkeuSocket
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isTactileTheme
import com.rudi.audioplayer.ui.theme.skeuEmboss
import com.rudi.audioplayer.ui.theme.tactileEmboss
import kotlinx.coroutines.delay

/** Panjang PIN App Lock (sama dengan validasi di Pengaturan/Vault: "PIN harus 6 digit"). */
private const val PIN_LENGTH = 6

/**
 * Batch 744 — status isian PIN untuk pembaca layar (WCAG 4.1.2 Name/Role/Value). Titik-titik PIN hanya gambar, jadi
 * tanpa ini TalkBack tak menyebut apa pun. SENGAJA hanya jumlah digit, tidak pernah isi PIN.
 */
internal fun pinProgressDescription(entered: Int, total: Int): String =
    if (entered <= 0) "Belum ada digit dimasukkan" else "${entered.coerceAtMost(total)} dari $total digit"

/**
 * Batch 744 — kalimat kunci-sementara untuk pembaca layar (WCAG 4.1.3 Status Messages). Hitung mundur tampil per detik,
 * tetapi region-hidup yang berubah tiap detik akan membanjiri TalkBack: kalimat ini hanya berubah di batas menit
 * (dibulatkan ke atas) dan sekali saat tersisa < 1 menit.
 */
internal fun lockoutAnnouncement(remainingSeconds: Int): String {
    val s = remainingSeconds.coerceAtLeast(0)
    return when {
        s <= 0 -> "Terlalu banyak percobaan salah."
        s < 60 -> "Terlalu banyak percobaan salah. Coba lagi dalam kurang dari satu menit."
        else -> "Terlalu banyak percobaan salah. Coba lagi dalam ${(s + 59) / 60} menit."
    }
}

@Composable
fun LockScreen(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> AppLockStore.PinResult,
    onUnlocked: () -> Unit,
    onRequestBiometric: () -> Unit,
    // Restores an in-progress lockout countdown after the activity/process is recreated,
    // so leaving the app and coming back doesn't reset the clock on a brute-force attempt.
    initialLockedOutUntil: Long? = null
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var lockedOutUntil by remember { mutableStateOf(initialLockedOutUntil) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    // Sebelumnya layar paling "tactile" di app ini (dipencet berkali-kali tiap buka app)
    // justru satu-satunya yang nol haptic — termasuk saat PIN salah, yang cuma keliatan dari
    // teks merah tanpa getaran atau gerakan sama sekali.
    val shakeOffset = remember { Animatable(0f) }
    // Polish — this is the single most-tapped screen in the app (every cold open when App Lock
    // is on) but its number pad was still the plain flat CircleShape from before Tactile/Skeu
    // existed (Batch 79+) — every other frequently-tapped control (mini player, Now Playing
    // transport, Settings) already got the tactile/skeu identity. Apple theme is untouched below
    // (falls through to the original flat circle), so this only changes something for the two
    // themes that are supposed to look "pressable" everywhere.
    val isTactile = isTactileTheme()
    val isSkeu = isSkeuTheme()

    LaunchedEffect(error) {
        if (error) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 300
                    0f at 0
                    -10f at 50
                    10f at 100
                    -8f at 150
                    8f at 200
                    -4f at 250
                    0f at 300
                }
            )
        }
    }

    LaunchedEffect(lockedOutUntil) {
        val until = lockedOutUntil ?: return@LaunchedEffect
        while (true) {
            val remainingMs = until - System.currentTimeMillis()
            if (remainingMs <= 0) {
                remainingSeconds = 0
                lockedOutUntil = null
                break
            }
            remainingSeconds = ((remainingMs + 999) / 1000).toInt()
            delay(1000)
        }
    }

    val locked = lockedOutUntil != null

    fun handleDigit(digit: String) {
        if (locked) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        error = false
        if (entered.length < PIN_LENGTH) entered += digit
        if (entered.length == PIN_LENGTH) {
            when (val result = onVerifyPin(entered)) {
                is AppLockStore.PinResult.Success -> onUnlocked()
                is AppLockStore.PinResult.Wrong -> {
                    error = true
                    entered = ""
                }
                is AppLockStore.PinResult.LockedOut -> {
                    error = true
                    entered = ""
                    lockedOutUntil = result.untilMillis
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // Batch 111 — LockScreen render di luar Scaffold (MainActivity.kt), tidak dapat
            // contentWindowInsets. Sama root cause dengan WelcomeScreen/PermissionRationale.
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isSkeu) {
            // Batch 566 — Neumorphism: gembok = MEDALI enamel burgundy (cakram anggur diagonal + sorot kaca + cincin gilt
            // + fillet dalam tipis + bayangan jatuh), glyph ivory champagne. Tema lain: ikon `primary` polos seperti dulu.
            val medalDark = LocalIsDarkTheme.current
            val medalRim = if (medalDark) SkeuGilt else SkeuGiltDeep
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .drawBehind {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 3.dp.toPx()
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.40f),
                            radius = r + 1.dp.toPx(),
                            center = Offset(c.x, c.y + 2.dp.toPx())
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                listOf(SkeuWineLit, SkeuWineDeep),
                                start = Offset(c.x - r, c.y - r),
                                end = Offset(c.x + r, c.y + r)
                            ),
                            radius = r,
                            center = c
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0f)),
                                center = Offset(c.x - 0.30f * r, c.y - 0.38f * r),
                                radius = r * 0.9f
                            ),
                            radius = r,
                            center = c
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                listOf(medalRim.copy(alpha = 0.95f), medalRim.copy(alpha = 0.25f)),
                                start = Offset(c.x - r, c.y - r),
                                end = Offset(c.x + r, c.y + r)
                            ),
                            radius = r - 0.75.dp.toPx(),
                            center = c,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = medalRim.copy(alpha = 0.35f),
                            radius = r - 5.dp.toPx(),
                            center = c,
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    }
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = Color(0xFFF6E9CF)
                )
            }
        } else {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Masukkan PIN",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            // Batch 533 — overload lambda: `shakeOffset.value` dibaca di fase layout, bukan komposisi
            // (animasi getar tidak me-recompose Row tiap frame). Hasil visual sama.
            modifier = Modifier
                .offset { IntOffset(shakeOffset.value.dp.roundToPx(), 0) }
                // Batch 744 — titik PIN = gambar murni; satu simpul "PIN" + status jumlah digit (bukan isi PIN).
                .semantics(mergeDescendants = true) {
                    contentDescription = "PIN"
                    stateDescription = pinProgressDescription(entered.length, PIN_LENGTH)
                }
        ) {
            repeat(PIN_LENGTH) { index ->
                val filled = index < entered.length
                if (isSkeu) {
                    // Batch 566 — Neumorphism: titik PIN = SUMUR kecil (kosong) yang terisi PERMATA ruby bergilt (muncul
                    // membesar 140ms); salah = permata merah `error`. Digambar di fase gambar (0 rekomposisi per frame).
                    val gemT by animateFloatAsState(
                        targetValue = if (filled) 1f else 0f,
                        animationSpec = tween(durationMillis = 140),
                        label = "pinGem"
                    )
                    val socketDark = LocalIsDarkTheme.current
                    val errorTone = MaterialTheme.colorScheme.error
                    val gemRim = if (socketDark) SkeuGilt else SkeuGiltDeep
                    val gemHi = if (error) lerp(errorTone, Color.White, 0.35f) else SkeuRubyHi
                    val gemLo = if (error) lerp(errorTone, Color.Black, 0.35f) else SkeuRubyLo
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .drawBehind {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = 6.dp.toPx()
                                drawSkeuSocket(c, r, socketDark)
                                if (gemT > 0.02f) {
                                    drawSkeuGem(c, r * (0.45f + 0.55f * gemT), gemRim, gemHi, gemLo, gemT)
                                }
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) {
                                    if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (locked) {
            Text(
                "Terlalu banyak percobaan salah. Coba lagi dalam ${formatLockoutTime(remainingSeconds)}.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                // Batch 744 — diumumkan sopan (tanpa memotong ucapan) dan hanya berubah di batas menit.
                modifier = Modifier.semantics {
                    contentDescription = lockoutAnnouncement(remainingSeconds)
                    liveRegion = LiveRegionMode.Polite
                }
            )
        } else if (error) {
            Text(
                "PIN salah",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                // Batch 744 — galat harus langsung terdengar; sebelumnya hanya teks merah + getar (tak terbaca TalkBack).
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                row.forEach { digit ->
                    PinKey(label = digit, enabled = !locked, isTactile = isTactile, isSkeu = isSkeu) { handleDigit(digit) }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            if (biometricEnabled) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RoundGlyphButton(
                        enabled = !locked,
                        isTactile = isTactile,
                        isSkeu = isSkeu,
                        onClick = onRequestBiometric
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = "Buka dengan sidik jari", modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Sidik Jari",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        // Batch 744 — nama tombol sudah dibacakan lewat ikon ("Buka dengan sidik jari"); label visual ini
                        // dihilangkan dari pohon aksesibilitas supaya tak dibaca dua kali.
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(64.dp))
            }
            PinKey(label = "0", enabled = !locked, isTactile = isTactile, isSkeu = isSkeu) { handleDigit("0") }
            RoundGlyphButton(
                enabled = !locked,
                isTactile = isTactile,
                isSkeu = isSkeu,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    error = false
                    if (entered.isNotEmpty()) entered = entered.dropLast(1)
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Hapus", modifier = Modifier.size(24.dp))
            }
        }
    }
}

private fun formatLockoutTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes > 0) "${minutes}m ${seconds}d" else "${seconds}d"
}

@Composable
private fun PinKey(
    label: String,
    enabled: Boolean = true,
    isTactile: Boolean = false,
    isSkeu: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(64.dp)
            .then(
                when {
                    isTactile -> Modifier.tactileEmboss(shape = CircleShape, elevation = 6.dp, pressed = isPressed)
                    isSkeu -> Modifier.skeuEmboss(shape = CircleShape, elevation = 6.dp, pressed = isPressed)
                    else -> Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                }
            )
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .bouncyPress(interactionSource, pressedScale = 0.9f),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    }
}

/** Fingerprint/backspace: same round tactile/skeu treatment as [PinKey], smaller glyph instead of a digit. */
@Composable
private fun RoundGlyphButton(
    enabled: Boolean,
    isTactile: Boolean,
    isSkeu: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(64.dp)
            .then(
                when {
                    isTactile -> Modifier.tactileEmboss(shape = CircleShape, elevation = 6.dp, pressed = isPressed)
                    isSkeu -> Modifier.skeuEmboss(shape = CircleShape, elevation = 6.dp, pressed = isPressed)
                    else -> Modifier.clip(CircleShape)
                }
            )
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .bouncyPress(interactionSource, pressedScale = 0.9f),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
