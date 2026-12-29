package com.rudi.audioplayer.ui

import com.rudi.audioplayer.ui.theme.themedControlShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudi.audioplayer.ui.theme.EngravedGrooveDivider
import com.rudi.audioplayer.ui.theme.drawBrutalPressed
import com.rudi.audioplayer.ui.theme.LocalIsDarkTheme
import com.rudi.audioplayer.ui.theme.Radius
import com.rudi.audioplayer.ui.theme.SkeuAccentLight
import com.rudi.audioplayer.ui.theme.SkeuGilt
import com.rudi.audioplayer.ui.theme.SkeuGiltDeep
import com.rudi.audioplayer.ui.theme.SkeuRubyHi
import com.rudi.audioplayer.ui.theme.SkeuWine
import com.rudi.audioplayer.ui.theme.SkeuWineDeep
import com.rudi.audioplayer.ui.theme.SkeuWineLit
import com.rudi.audioplayer.ui.theme.isSkeuTheme
import com.rudi.audioplayer.ui.theme.isUltramarineTheme
import com.rudi.audioplayer.ui.theme.neuInstantPress
import com.rudi.audioplayer.ui.theme.neuPressTile
import com.rudi.audioplayer.ui.theme.neuRowTile
import com.rudi.audioplayer.ui.theme.reliefRowWell
import com.rudi.audioplayer.ui.theme.reliefTokens
import com.rudi.audioplayer.ui.theme.reliefWellLip
import com.rudi.audioplayer.ui.theme.rememberHeldPress
import com.rudi.audioplayer.ui.theme.rememberIosFlingBehavior

// Batch 742 — kit komponen layar Pengaturan (hub + sub-halaman). Menggantikan satu LazyColumn panjang yang menumpuk
// ke bawah: tiap KATEGORI = satu halaman, tiap halaman = beberapa GRUP; satu grup = SATU kartu berkedalaman
// (`neuRowTile`) berisi baris-baris yang dipisah garis rambut (gaya inset-grouped). Satu bayangan per grup, bukan satu
// per baris (anggaran GPU lebih ringan dari 14+ tile terpisah). Teks memakai `MaterialTheme.typography` apa adanya
// (skala `UiScale` tidak disentuh).

/** Margin kiri/kanan grup + header halaman; teks label grup menjorok 8dp lagi dari tepi kartu. */
internal val SettingsEdge = 16.dp

private val BadgeSize = 36.dp
private val RowHPad = 14.dp
private val RowIconGap = 14.dp

/** Jorokan garis pemisah antar baris: sejajar dengan awal teks (sesudah lencana ikon). */
private val DividerInset = RowHPad + BadgeSize + RowIconGap

/**
 * Kerangka satu halaman Pengaturan: header (eyebrow + judul, tombol kembali bila [onBack] != null) lalu isi.
 * [state] opsional supaya hub bisa mempertahankan posisi gulir saat pindah halaman.
 */
@Composable
internal fun SettingsPageScaffold(
    eyebrow: String,
    title: String,
    onBack: (() -> Unit)?,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state,
        // Batch 377 — PENDING_IosFlingBehavior.md item 5/14: pola fling iOS tetap dipakai di layar Pengaturan.
        flingBehavior = rememberIosFlingBehavior(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "header") { SettingsPageHeader(eyebrow = eyebrow, title = title, onBack = onBack) }
        content()
    }
}

@Composable
internal fun SettingsPageHeader(eyebrow: String, title: String, onBack: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (onBack == null) SettingsEdge + 8.dp else SettingsEdge,
                end = SettingsEdge,
                top = 16.dp,
                bottom = 20.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .neuPressTile(shape = CircleShape, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column {
            Text(
                eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/**
 * Satu grup: label kecil di atas, kartu berkedalaman berisi baris, catatan kaki opsional di bawah.
 * [active] diteruskan ke `neuRowTile` (hanya Neumorphism yang menggambarnya).
 */
@Composable
internal fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    active: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SettingsEdge, end = SettingsEdge, bottom = 22.dp)
    ) {
        if (title != null) SettingsGroupLabel(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neuRowTile(active = active),
            content = content
        )
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
            )
        }
    }
}

/**
 * Label grup. Tema lain: huruf kapital kecil bertinta secondary. Neumorphism: judul + permata belah ketupat burgundy +
 * hairline gilt yang memudar ke kanan (kop bab buku bersampul kulit, dipindah dari `NeuSectionHeader` Batch 564).
 */
@Composable
internal fun SettingsGroupLabel(text: String, modifier: Modifier = Modifier) {
    if (!isSkeuTheme()) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = MaterialTheme.colorScheme.secondary,
            modifier = modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        return
    }
    val isDark = LocalIsDarkTheme.current
    val gilt = if (isDark) SkeuGilt else SkeuGiltDeep
    val gemHi = if (isDark) SkeuRubyHi else SkeuWineLit
    val gemLo = if (isDark) SkeuWine else SkeuAccentLight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(8.dp)
                .drawWithCache {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width / 2f, size.height)
                        lineTo(0f, size.height / 2f)
                        close()
                    }
                    // Faset terang di paruh kiri-atas = ilusi permata tanpa gradien.
                    val facet = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width / 2f, size.height / 2f)
                        lineTo(0f, size.height / 2f)
                        close()
                    }
                    val edge = Stroke(width = 0.8.dp.toPx())
                    onDrawBehind {
                        drawPath(path, gemLo)
                        drawPath(facet, gemHi)
                        drawPath(path, gilt.copy(alpha = 0.75f), style = edge)
                    }
                }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .drawBehind {
                    // Garis meruncing: tiga pita bertumpuk yang makin pendek.
                    drawRect(gilt.copy(alpha = 0.18f))
                    drawRect(gilt.copy(alpha = 0.18f), size = Size(size.width * 0.66f, size.height))
                    drawRect(gilt.copy(alpha = 0.22f), size = Size(size.width * 0.33f, size.height))
                }
        )
    }
}

/**
 * Garis rambut antar baris dalam satu grup; [inset] default = sejajar awal teks (sesudah ikon).
 * Batch 761 — Klein Brutalist MODE GELAP: alur ukiran 3dp (2dp Deep Cavity + 1dp Rim, paket v4 `.nb-engraved-divider`).
 */
@Composable
internal fun SettingsDivider(inset: Dp = DividerInset) {
    if (isUltramarineTheme() && LocalIsDarkTheme.current) {
        EngravedGrooveDivider(modifier = Modifier.padding(start = inset))
    } else {
        HorizontalDivider(
            modifier = Modifier.padding(start = inset),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
        )
    }
}

/**
 * Baris navigasi/aksi: lencana ikon + judul + ringkasan, chevron di kanan. [emphasis] = judul lebih tegas (baris hub).
 * [destructive] = judul + ikon merah (aksi menghapus), [showChevron] = false untuk aksi yang tidak membuka halaman.
 */
@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    emphasis: Boolean = false,
    destructive: Boolean = false,
    showChevron: Boolean = true
) {
    val error = MaterialTheme.colorScheme.error
    val chevronTint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
    SettingsRowFrame(
        modifier = Modifier.settingsPressable(onClick),
        icon = icon,
        title = title,
        subtitle = subtitle,
        titleColor = if (destructive) error else Color.Unspecified,
        iconTint = if (destructive) error else null,
        emphasis = emphasis
    ) {
        if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = chevronTint)
        }
    }
}

/** Baris saklar: seluruh baris bisa disentuh (bukan hanya saklar kecilnya); saklar = `Switch` neumorphic app. */
@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val haptic = LocalHapticFeedback.current
    SettingsRowFrame(
        modifier = Modifier.settingsToggleable(checked) { value ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(value)
        },
        icon = icon,
        title = title,
        subtitle = subtitle,
        titleColor = Color.Unspecified,
        iconTint = null,
        emphasis = false
    ) {
        Spacer(modifier = Modifier.width(12.dp))
        // `onCheckedChange = null` = saklar murni visual; sentuhan ditangani `toggleable` di baris.
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsRowFrame(
    modifier: Modifier,
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    titleColor: Color,
    iconTint: Color?,
    emphasis: Boolean,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (emphasis) 64.dp else 56.dp)
            .padding(horizontal = RowHPad, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            SettingsIconBadge(icon = icon, tint = iconTint)
            Spacer(modifier = Modifier.width(RowIconGap))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = if (emphasis) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = titleColor
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        trailing()
    }
}

// Umpan balik sentuh baris dalam grup: saat jari MENYENTUH (tanpa jeda `tapIndicationDelay`, lewat `neuInstantPress` yang sama dengan
// `neuPressTile`) baris menjadi SUMUR CEKUNG (`settingsRowDepth`), digambar di fase GAMBAR (0 rekomposisi). Tanpa ripple.
@Composable
private fun Modifier.settingsPressable(onClick: () -> Unit): Modifier {
    val touching = remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    return this
        .settingsRowDepth(touching)
        .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
        .neuInstantPress(touching)
}

@Composable
private fun Modifier.settingsToggleable(checked: Boolean, onValueChange: (Boolean) -> Unit): Modifier {
    val touching = remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    return this
        .settingsRowDepth(touching)
        .toggleable(
            value = checked,
            interactionSource = interaction,
            indication = null,
            role = Role.Switch,
            onValueChange = onValueChange
        )
        .neuInstantPress(touching)
}

/**
 * Batch 769 — keluhan user: "menu Pengaturan dan sheet Kontrol Lanjutan saat ditekan cuma muncul efek ripple, cekung/timbul 3D-nya
 * mana?!". Akar: baris di dalam kartu timbul (`neuRowTile`) pada semua tema selain Klein hanya menggambar wash 7% (`drawRect`) = datar,
 * seperti ripple. Kini baris yang ditekan menjadi SUMUR CEKUNG (mesin relief bersama: lantai gelap + bayangan dalam kiri-atas + bibir
 * pantul kanan-bawah + isi bergeser 1dp), tahan minimal 100 ms. Klein tetap memakai cekung brutalisnya sendiri ([drawBrutalPressed]).
 */
@Composable
private fun Modifier.settingsRowDepth(touching: State<Boolean>): Modifier {
    val dark = LocalIsDarkTheme.current
    if (isUltramarineTheme()) {
        return this.drawBehind { if (touching.value) drawBrutalPressed(dark) }
    }
    val surface = MaterialTheme.colorScheme.surface
    val tokens = remember(surface, dark) { reliefTokens(surface, dark) }
    val press = rememberHeldPress(touching)
    return this.reliefRowWell(RoundedCornerShape(Radius.md), tokens, reliefWellLip(tokens, dark), press)
}

/**
 * Lencana ikon baris. Neumorphism: medali enamel burgundy bercincin gilt (dipindah dari `NeuNavIcon` Batch 564).
 * Tema lain: kotak bersudut berisi gradasi tipis warna aksen + ikon beraksen (dulu ikon polos tint secondary).
 */
@Composable
internal fun SettingsIconBadge(icon: ImageVector, tint: Color? = null) {
    if (isSkeuTheme()) {
        SkeuMedallion(icon)
        return
    }
    val accent = tint ?: MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(Radius.md)
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .clip(shape)
            .background(accent.copy(alpha = 0.12f))
            .drawBehind { drawRect(accent.copy(alpha = 0.12f), size = Size(size.width, size.height / 2f)) }
            .border(0.5.dp, accent.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SkeuMedallion(icon: ImageVector) {
    val isDark = LocalIsDarkTheme.current
    val gilt = if (isDark) SkeuGilt else SkeuGiltDeep
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .drawBehind {
                val side = size.minDimension
                val tl = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                val sz = Size(side, side)
                val r = CornerRadius(9.dp.toPx())
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(tl.x, tl.y + 1.5.dp.toPx()),
                    size = sz,
                    cornerRadius = r
                )
                drawRoundRect(color = SkeuWineDeep, topLeft = tl, size = sz, cornerRadius = r)
                // Paruh atas lebih terang bertepi keras = enamel mengilap.
                clipRect(top = tl.y, bottom = tl.y + side * 0.5f) {
                    drawRoundRect(color = SkeuWineLit, topLeft = tl, size = sz, cornerRadius = r, alpha = 0.55f)
                }
                drawRoundRect(
                    color = gilt.copy(alpha = 0.65f),
                    topLeft = Offset(tl.x + 0.5.dp.toPx(), tl.y + 0.5.dp.toPx()),
                    size = Size(side - 1.dp.toPx(), side - 1.dp.toPx()),
                    cornerRadius = CornerRadius(8.5.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFF6E9CF), modifier = Modifier.size(20.dp))
    }
}

/** Kartu kategori di hub utama: lapang, seluruh kartu dapat disentuh, deskripsi boleh membungkus (tanpa elipsis). */
@Composable
internal fun SettingsHubCard(icon: ImageVector, title: String, description: String, status: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    SettingsGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPressable(onClick)
                .heightIn(min = 128.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(themedControlShape())
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.40f), themedControlShape()),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                Spacer(modifier = Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(status, style = MaterialTheme.typography.labelMedium, color = accent)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
