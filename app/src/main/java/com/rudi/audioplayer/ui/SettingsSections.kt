package com.rudi.audioplayer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.data.AppLockStore
import com.rudi.audioplayer.data.LockRetention
import com.rudi.audioplayer.ui.theme.Radius
import com.rudi.audioplayer.ui.theme.ThemeIdentity
import com.rudi.audioplayer.ui.theme.ThemeMode
import com.rudi.audioplayer.ui.theme.calmAberration
import com.rudi.audioplayer.ui.theme.colorsFor
import com.rudi.audioplayer.ui.theme.drawSolarDisc
import com.rudi.audioplayer.ui.theme.neuDepth
import com.rudi.audioplayer.ui.theme.skeuEmboss
import com.rudi.audioplayer.ui.theme.tactileEmboss

// Batch 515 — Wave 2 T7 (docs/PENDING_CodeTidyPlan.md): composable seksi dipindah MOVE-ONLY dari SettingsScreen.kt.
// Batch 742 — isi seksi ditata ulang untuk hub + sub-halaman (SettingsPages.kt): `ThemeModeToggleSection` (2 saklar
// dengan satu disabled) -> `ThemeModeSelector` (3 segmen Sistem/Terang/Gelap, memetakan LANGSUNG ke `ThemeMode`);
// `ThemeOptionCard` (7 kartu penuh bertumpuk) -> `ThemeIdentitySection` (grid 2 kolom + deskripsi tema terpilih; pratinjau
// hidup per identitas dipertahankan); `AppLockSection` = baris-baris di dalam grup (bukan kartu sendiri). `SetPinDialog`
// tidak berubah.

private fun modeSegmentLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Sistem"
    ThemeMode.LIGHT -> "Terang"
    ThemeMode.DARK -> "Gelap"
}

private fun modeSegmentIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.SYSTEM -> Icons.Default.BrightnessMedium
    ThemeMode.LIGHT -> Icons.Default.BrightnessHigh
    ThemeMode.DARK -> Icons.Default.BrightnessLow
}

// Batch 61 — mode terang/gelap dipisah TOTAL dari identitas tema; berlaku sama untuk semua identitas yang mengikuti mode.
// Batch 742 — kontrol segmen tunggal: tidak ada lagi keadaan "saklar Mode Gelap mati karena Ikuti Sistem menyala".
@Composable
internal fun ThemeModeSelector(currentThemeMode: ThemeMode, onSelectThemeMode: (ThemeMode) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            ModeSegment(
                label = modeSegmentLabel(mode),
                icon = modeSegmentIcon(mode),
                selected = mode == currentThemeMode,
                onClick = {
                    if (mode != currentThemeMode) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectThemeMode(mode)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "modeSegmentFill"
    )
    val content by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 180),
        label = "modeSegmentContent"
    )
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(fill)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = content, maxLines = 1)
    }
}

/**
 * Pemilih identitas tema: grid 2 kolom (tile ganjil terakhir selebar penuh) + nama/deskripsi tema terpilih di bawahnya.
 * [isDark] = mode yang SEDANG berlaku, supaya tiap pratinjau menunjukkan identitasnya di mode itu (Batch 61).
 */
@Composable
internal fun ThemeIdentitySection(
    currentIdentity: ThemeIdentity,
    isDark: Boolean,
    onSelect: (ThemeIdentity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SettingsEdge)
    ) {
        SettingsGroupLabel("Identitas Tema")
        ThemeIdentity.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                pair.forEach { identity ->
                    ThemePreviewTile(
                        identity = identity,
                        isDark = isDark,
                        selected = identity == currentIdentity,
                        onClick = { onSelect(identity) },
                        modifier = if (pair.size == 1) Modifier.fillMaxWidth() else Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(currentIdentity.displayName, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                currentIdentity.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun ThemePreviewTile(
    identity: ThemeIdentity,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Batch 61 — preview memakai mode aktif (param), bukan hardcode gelap: identitas tampil otonom di kedua mode.
    val previewColors = colorsFor(identity, isDark)
    // Batch 49/57 — baris Tactile & Neumorphism di picker ini = etalase kedalaman aplikasi sendiri (emboss hidup);
    // Batch 131 — Calm Retro: aberrasi hanya di lingkaran aksen 30dp (seperti CTA play/pause asli), bukan seluruh kartu.
    val isTactilePreview = identity == ThemeIdentity.TACTILE
    val isSkeuPreview = identity == ThemeIdentity.SKEU_DARK_LITE
    val isCalmRetroPreview = identity == ThemeIdentity.CALM_RETRO
    val isSynthPreview = identity == ThemeIdentity.SYNTHWAVE
    val shape = RoundedCornerShape(Radius.xl)

    Surface(
        modifier = modifier
            .then(
                when {
                    isTactilePreview -> Modifier.tactileEmboss(shape = shape, elevation = 8.dp, pressed = selected)
                    isSkeuPreview -> Modifier.skeuEmboss(shape = shape, elevation = 8.dp, pressed = selected, active = selected)
                    // Batch 551 — Apple/Calm Retro/Liquid Glass/Aurora/Space ikut kedalaman Neumorphism: warna permukaan
                    // & mode = milik IDENTITAS yang dipratinjau (`previewColors`/`isDark`), bukan tema aktif.
                    else -> Modifier.neuDepth(
                        shape = shape,
                        elevation = 8.dp,
                        pressed = selected, // Batch 845: tema terpilih = cekung, lainnya timbul
                        faceTop = previewColors.surface,
                        faceBottom = previewColors.surface,
                        isDark = isDark
                    )
                }
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        color = Color.Transparent,
        // Batch 48/49 — contentColor eksplisit, jangan andalkan fallback Transparent (akar bug teks tak terlihat LockScreen).
        contentColor = previewColors.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = if (selected) BorderStroke(2.dp, previewColors.primary) else null,
        shape = shape
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Swatch hidup: warna latar + aksen identitas itu sendiri, bukan deskripsi warna.
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(previewColors.background),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .then(if (isCalmRetroPreview) Modifier.calmAberration(bias = 2.dp) else Modifier)
                            .clip(CircleShape)
                            // Synthwave: swatch = cakram matahari terbelah, tanpa ikon di atasnya.
                            .then(
                                if (isSynthPreview) {
                                    Modifier.drawBehind { drawSolarDisc(center, size.minDimension / 2f) }
                                } else {
                                    Modifier.background(previewColors.primary)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isSynthPreview) Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = previewColors.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (selected) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Tema aktif",
                        tint = previewColors.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                identity.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = previewColors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                themeTagline(identity),
                style = MaterialTheme.typography.bodySmall,
                color = previewColors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Batch 742 — grup Keamanan = baris di dalam kartu grup halaman "Keamanan & Privasi" (kartu dipasang pemanggil lewat
// `SettingsGroup`). Dialog (`SetPinDialog` + konfirmasi nonaktif) identik Batch 544: `showSetPinDialog` + field PIN
// SENGAJA `remember` (PIN tak boleh masuk Bundle state instance), hanya konfirmasi nonaktif yang `rememberSaveable`.
@Composable
internal fun AppLockSection(
    lockEnabled: Boolean,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onSetPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit
) {
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisableLockConfirm by rememberSaveable { mutableStateOf(false) }
    // Batch 771 — retensi kunci: baca/tulis langsung ke AppLockStore (ui boleh ke data); MainActivity membacanya saat app ditinggalkan.
    val context = LocalContext.current
    val appLockStore = remember(context) { AppLockStore(context) }
    var retention by remember { mutableStateOf(appLockStore.lockRetention()) }
    var showRetentionDialog by rememberSaveable { mutableStateOf(false) }

    SettingsSwitchRow(
        icon = Icons.Default.Lock,
        title = "Kunci Aplikasi (PIN)",
        subtitle = if (lockEnabled) lockActiveSummary(retention) else "Nonaktif",
        checked = lockEnabled,
        onCheckedChange = { enabled ->
            if (enabled) showSetPinDialog = true else showDisableLockConfirm = true
        }
    )

    if (lockEnabled) {
        SettingsDivider()
        SettingsNavRow(
            icon = Icons.Default.Edit,
            title = "Ubah PIN",
            onClick = { showSetPinDialog = true }
        )

        if (biometricAvailable) {
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Default.Fingerprint,
                title = "Buka dengan Sidik Jari",
                checked = biometricEnabled,
                onCheckedChange = onToggleBiometric
            )
        }

        SettingsDivider()
        SettingsNavRow(
            icon = Icons.Default.Schedule,
            title = "Kunci Otomatis",
            subtitle = retentionSummary(retention),
            onClick = { showRetentionDialog = true }
        )
    }

    if (showRetentionDialog && lockEnabled) {
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
            title = { Text("Kunci Otomatis") },
            text = {
                Column {
                    Text(
                        "Berapa lama SONIX boleh ditinggalkan sebelum PIN/sidik jari diminta lagi. " +
                            "\"Langsung\" paling aman; waktu lebih lama = tak perlu membuka kunci tiap kali berpindah sebentar.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LockRetention.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .selectable(
                                    selected = option == retention,
                                    onClick = {
                                        retention = option
                                        appLockStore.setLockRetention(option)
                                        showRetentionDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = option == retention, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(option.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRetentionDialog = false }) { Text("Tutup") } }
        )
    }

    if (showSetPinDialog) {
        SetPinDialog(
            onConfirm = { pin -> onSetPin(pin); showSetPinDialog = false },
            onDismiss = { showSetPinDialog = false }
        )
    }

    if (showDisableLockConfirm) {
        AlertDialog(
            onDismissRequest = { showDisableLockConfirm = false },
            icon = { Icon(Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Nonaktifkan Kunci Aplikasi?") },
            text = {
                Text(
                    "PIN yang tersimpan akan dihapus permanen. Kalau diaktifkan lagi nanti, PIN " +
                        "baru harus dibuat dari awal.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDisableLock()
                    showDisableLockConfirm = false
                }) { Text("Nonaktifkan", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDisableLockConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
internal fun SetPinDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur PIN") },
        text = {
            Column {
                Text("Masukkan 6 digit PIN baru", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    // Batch 36: sebelumnya field ini polos — PIN kelihatan jelas di layar
                    // sambil diketik, dan keyboard yang muncul QWERTY penuh (bukan numerik),
                    // padahal LockScreen (layar buka app) sudah lama pakai PIN pad custom
                    // dengan dot mask. NumberPassword sekaligus kasih keyboard angka DAN
                    // masking bawaan platform (titik/dot), tanpa perlu VisualTransformation
                    // manual terpisah.
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Konfirmasi PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                error?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length != 6 -> error = "PIN harus 6 digit"
                    pin != confirmPin -> error = "PIN tidak cocok"
                    else -> onConfirm(pin)
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

// Batch 771 — teks ringkasan retensi kunci (baris "Kunci Aplikasi" + baris "Kunci Otomatis").
private fun lockActiveSummary(retention: LockRetention): String =
    if (retention == LockRetention.INSTANT) "Aktif — diminta tiap kali app ditinggalkan" else "Aktif — diminta setelah ${retention.label} di luar app"

private fun retentionSummary(retention: LockRetention): String =
    if (retention == LockRetention.INSTANT) "Langsung — kunci begitu app ditinggalkan" else "Diminta lagi setelah ${retention.label} di luar app"
