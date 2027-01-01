package com.rudi.audioplayer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.ui.graphics.lerp
import com.rudi.audioplayer.ui.theme.navDeckColors
import com.rudi.audioplayer.ui.theme.navRaisedDeck
import com.rudi.audioplayer.ui.theme.navRailWell
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.roundToInt

// Batch 522 — Wave 2 T10 (MOVE-ONLY, R3; eksekusi ulang — percobaan pertama Batch 520 ditarik Batch 521 karena laporan performa
// turun, lalu user menduga penyebabnya HP overheat): MagnifyingTabLabel/GlassTabIcon/NoRippleIndication/CustomNavBarTabItem dipindah
// dari MainActivity.kt (paket sama `com.rudi.audioplayer`, jadi 0 import baru di MainActivity). Badan + komentar identik
// karakter-per-karakter; satu-satunya beda = `private` -> `internal` pada 2 fungsi yang dipanggil dari AppNavHost
// (GlassTabIcon, CustomNavBarTabItem). MagnifyingTabLabel (dipakai GlassTabIcon di file ini) dan NoRippleIndication
// (0 pemakai di seluruh source sejak Batch 449) SENGAJA tetap private. AppNavHost TIDAK dipecah. Lihat CHANGELOG Batch 522.

// Batch 437 — request eksplisit user: label NavigationBarItem bawah (Beranda/Perpustakaan/
// Pengaturan) diganti dari `Text("Beranda")` polos jadi composable ini — efek "kaca pembesar"
// ala iOS, ukuran/blur/opacity Text bereaksi KONTINU terhadap `focus` (0f..1f, lihat
// `tabMagnifyFocus` di AppNavHost) alih-alih cuma snap ON/OFF ikut boolean `selected`. `style`
// diturunkan dari `LocalTextStyle.current` (bukan style baru) — hanya `fontSize` yang
// di-override eksplisit, warna (selected/unselected, dianimasikan sendiri oleh M3 lewat
// LocalContentColor) & sisanya (letterSpacing/lineHeight/fontWeight) TETAP ikut identitas tema
// aktif apa pun (Apple/Tactile/SkeuDarkLite/LiquidGlass/dst) — 0 hardcode warna baru. `blur()`
// dipakai tanpa percabangan Build.VERSION: minSdk project ini sudah 31, RenderEffect (dasar
// Modifier.blur di Compose) tersedia sejak API 31.
// Batch 442 — fix bug (user screenshot: "Perpustakaan"/"Pengaturan" terpotong jadi
// "Perpusta"/"Pengatur", pill "Beranda" tampak anomali besar). Root cause: Batch 439 memindah
// composable ini dari slot `label` NavigationBarItem (M3 otomatis bungkus slot itu dgn
// ProvideTextStyle(labelMedium)) ke dalam slot `icon` (lihat `GlassTabIcon`) — di slot `icon`,
// `LocalTextStyle.current` TIDAK di-provide M3 sbg style label kecil, jatuh balik ke ambient
// default di root MaterialTheme (bodyLarge, jauh lebih besar dari label nav semestinya) —
// persis item "belum-terverifikasi" yang sudah diperingatkan PROJECT_STATE.md sejak Batch 439
// ("pill gabungan ikon+label ... x font-scale besar") sebelum device asli tersedia utk
// mengonfirmasi. Fix: baca style resmi label nav LANGSUNG dari token M3
// (`MaterialTheme.typography.labelMedium`, IDENTIK dgn yang M3 pakai di slot `label` default)
// alih-alih ambient yang salah — 0 hardcode sp baru, tetap ikut identitas tema aktif apa pun.
// `overflow = TextOverflow.Ellipsis` ditambah sbg jaring pengaman (mis. font-scale aksesibilitas
// besar) — dulu 0 di-set (default Clip), itu sebabnya kliping lama menghasilkan huruf terpotong
// mentah alih-alih "..." yang jelas.
// Batch 438 — request eksplisit user: lampiran `drag_drop_glass_ios_kotlin.md` + screenshot
// bottom nav, "hasil sebelumnya (Batch 437, efek kaca PEMBESAR di LABEL) mengecewakan ...
// adaptasi 100% berdasarkan panduan". Panduan asli = demo generik (bukan app ini): 3 tab
// custom draggable-reorder + `Modifier.blur(20.dp)` di container. 2 bagian TIDAK dipakai
// literal — bukan penolakan, adaptasi ke arsitektur riil (SOP §HIGH-RISK ADAPTABILITY):
//   1. Reorder drag-to-swap: 3 tab ini route top-level Nav Compose permanen
//      (home/library/settings — dipakai state-restoration Batch 301, gesture-swipe Batch 435,
//      NavigationRailItem tablet). Reorder mengubah pasangan ikon<->rute jadi tidak tetap,
//      breaking change jauh di luar scope "efek visual kaca" yang diminta (pola penolakan sama
//      persis swap-ke-HorizontalPager Batch 435). Interaksi drag guide diadaptasi jadi tap
//      press-scale saja (lihat `bouncyPress` di bawah) — gesture tap tetap 100% dipegang
//      `NavigationBarItem` sendiri, 0 `pointerInput` kustom baru (kalau dipasang akan bersaing
//      gesture dgn klik pindah tab = risiko regresi persis yg diperingatkan SOP §HIGH-RISK).
//   2. `Modifier.blur(20.dp)` di container: PERSIS anti-pattern yang didokumentasikan sendiri
//      oleh proyek ini di `BlurUtils.kt` (blur() mengaburkan KONTEN sendiri, ikon/teks di
//      dalamnya ikut buram — bukan "kaca" yg dimaksud), DAN blur asli (Haze/`hazeEffect`) sudah
//      DIMATIKAN PERMANEN app-wide (Batch 329, root cause: stutter musik device asli — keputusan
//      eksplisit user, tidak diaktifkan ulang batch ini). Diadaptasi jadi translucent-tint +
//      border tipis (teknik sama `frostedGlass()`), TIDAK memanggil `frostedGlass()` langsung
//      karena shape-nya (`MaterialTheme.shapes.large`) + alpha-nya (0.92/0.96, disetel utk panel
//      besar/card/sheet supaya tetap kebaca TANPA blur asli di belakangnya) didesain utk panel
//      besar, bukan pill nav sekecil ini — dipakai versi lokal skala-pill di sini (0 perubahan
//      ke `BlurUtils.kt`/12+ call site lain, sesuai batas 3 file/tugas).
// Elemen guide yang DIPAKAI: translucent overlay tipis + border rim tipis (glass rim) + scale
// saat berinteraksi (guide: 1.08 saat drag-hold; di sini: `bouncyPress` 0.9 saat tap-press,
// konvensi tekan-tactile yg SUDAH dipakai LockScreen/MiniPlayerBar/dst — bukan sistem baru).
// `isSkeuTheme()` DIKECUALIKAN dari efek glass ini — identitas ini punya aturan tegas sejak
// Batch 58/61/79 "panel solid, bukan lapisan kaca, 0 garis tepi apa pun", berlaku app-wide (0
// spesifik ke nav) — pill Skeu tetap solid (indicator M3 default look, direplikasi manual krn
// `indicatorColor` M3 dimatikan/transparent di titik pemakaian, lihat `AppNavHost`).
// Utk 5 identitas lain: catatan lama Batch 53 "§15 jangan jadikan nav item glowing glass
// capsule" DISUPERSEDE eksplisit oleh instruksi user batch ini (kaskade DESCENDING TRUTH SOP:
// instruksi eksplisit baru > catatan/spec lama) — didokumentasikan di PROJECT_STATE.md/README.md,
// bukan dihapus diam-diam.
// Batch 439 — permintaan eksplisit user: 2 screenshot referensi (nav app ini vs tab bar iOS
// Jam/Clock) + instruksi "perbaiki bottom nav bar agar lebih mirip gaya visual iOS app jam
// tersebut, matikan ripple khas Android saat klik". Dibanding referensi iOS Jam, gap utama pill
// Batch 438 (di atas) cuma membungkus IKON — di iOS Jam, highlight tab aktif membungkus IKON+
// LABEL sekaligus jadi satu blok. `GlassTabIcon` diperluas ambil alih slot label juga (param
// `label`/`focus` baru, dipanggil balik ke `MagnifyingTabLabel` yang SAMA PERSIS, 0 logic
// pembesar Batch 437 diubah) lalu 3 titik pemakaian di bawah (`icon = { GlassTabIcon(...) }`)
// melepas parameter `label = { MagnifyingTabLabel(...) }` milik `NavigationBarItem` (M3 selalu
// naruh label itu di SLOT terpisah di bawah ikon, tidak bisa disatukan ke 1 pill dari luar
// composable-nya) — 0 breaking ke `NavigationBarItem` sendiri, cuma pindah tempat rendernya.
// Bentuk pill juga diganti dari stadium penuh (`percent = 50`, cocok utk lingkaran-ikon-saja)
// jadi `RoundedCornerShape(16.dp)` — kotak rounded, sama seperti referensi iOS Jam yang
// membungkus blok ikon+teks (stadium penuh di blok setinggi itu akan terlihat seperti kapsul
// obat, bukan seperti referensi). `NavigationRailItem` (tablet) TIDAK disentuh — tidak dipakai
// `GlassTabIcon` sama sekali (lihat definisinya di `AppNavHost`, pakai `Icon`/`Text` polos), di
// luar scope 2 screenshot yang keduanya nav ponsel.
// Batch 657 — GlassTabIcon DIROMBAK sesuai video acuan (ANTI-STALE: komentar Batch 437-556 di atas = riwayat; mekanisme lerp warna
// `focus`, `MagnifyingTabLabel` (skala 1,23x + alpha 0,68) dan `bouncyPress` (0,9x) sudah TIDAK ada). Video acuan: ikon/label tidak
// membesar per-tab (yang membesar = BILAH, di `AppNavHost`) dan warna aksen TIDAK memudar linear, melainkan ter-klip tepat di bentuk
// pil (ikon separuh berwarna saat pil melintas). Fungsi ini kini murni "wajah" statis: `highlighted=false` = warna tak-terpilih,
// `highlighted=true` = warna terpilih (token M3 utk Skeu, `primary` utk tema lain — identik dgn titik akhir lerp lama).
// `CustomNavBarTabItem` memanggilnya 2x (dasar + salinan aksen yang di-klip ke pil), jadi WAJIB murni.
@Composable
internal fun GlassTabIcon(
    icon: ImageVector,
    label: String,
    highlighted: Boolean
) {
    val itemColors = NavigationBarItemDefaults.colors()
    val tint = MaterialTheme.colorScheme.primary
    // Batch 930 — isi tab terpilih berada di sumur cekung: ikon aksen diterangkan, label kontras penuh.
    val iconColor = when {
        !highlighted -> itemColors.unselectedIconColor
        else -> lerp(tint, MaterialTheme.colorScheme.onSurface, 0.30f)
    }
    val labelColor = when {
        !highlighted -> itemColors.unselectedTextColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        // Batch 725 — ukuran wajah = konstanta `NAV_*` (satu sumber, diuji `navFaceHeightDp`): padding 6.dp kiri-kanan (dulu 4.dp)
        // memberi jarak label ke tepi pil; padding vertikal 4.dp (dulu 6.dp). Area sentuh = slot `CustomNavBarTabItem`, bukan padding ini.
        modifier = Modifier
            .widthIn(min = 64.dp)
            .padding(horizontal = NAV_FACE_PADDING_H_DP.dp, vertical = NAV_FACE_PADDING_V_DP.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NAV_FACE_GAP_DP.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(NAV_ICON_DP.dp))
        FittedNavLabel(text = label, color = labelColor)
    }
}

// Batch 658 — user: "judul tab kebesaran sehingga berubah menjadi ....." (v657). AKAR: label nav memakai `labelMedium` apa adanya
// (12-13sp x skala font sistem) di slot yang hanya ±96-113dp (lebar layar 360-411dp: (bilah - 16dp jarak) / 3 - 8dp padding); "Perpustakaan"
// pada 13sp + font 1,15x = ±98dp > 96dp di layar 360dp -> ellipsis (Batch 442/452 hanya melonggarkan padding, tak menjamin muat).
// FIX: ukuran huruf label MENYUSUT bertahap (langkah 0,5sp, lantai 9sp) sampai muat satu baris di lebar yang tersedia; muat di ukuran
// aslinya = 0 perubahan (tak menyusut). Diukur SINKRON saat komposisi (`rememberTextMeasurer` + kunci `remember`), jadi lapisan dasar dan
// salinan aksen `CustomNavBarTabItem` (2 pemanggil `GlassTabIcon`) mendapat ukuran IDENTIK tanpa berkedip. `lineHeight`/`letterSpacing`
// tetap (hanya `fontSize` yang berubah) -> tinggi label/bilah/pil TIDAK berubah. Ellipsis tetap jaring pengaman bila 9sp pun tak muat.
internal const val NAV_LABEL_MIN_SP = 9f

// Batch 700 — log v698: pesan thread utama 204 ms (t=+9280..+9484) + frame pertama `layout`=160 ms memuat `TextLine.measure`/`Layout.measurePara`
// dan `BottomNavBarKt` (v695: `FittedNavLabel`). AKAR (kode): tiap label dipasang di `BoxWithConstraints` (SubcomposeLayout) + `TextMeasurer`
// mengukur ulang hingga ~8 ukuran huruf di fase KOMPOSISI; 3 tab x 2 salinan (dasar + aksen) = 6 subkomposisi + sampai ~48 pengukuran teks per
// komposisi bilah (kode dingin pasca-instal = ditafsirkan). FIX: SATU pass `Modifier.layout` — lebar alami dari `maxIntrinsicWidth` (Paragraph yang
// sudah dibuat `Text` itu sendiri, 0 pengukuran tambahan), lalu skala (`placeWithLayer`) bila melebihi lebar tersedia. Muat = jalur lama persis (tanpa
// layer, tanpa skala). Lantai skala = `NAV_LABEL_MIN_SP` / ukuran dasar (9sp/12sp = 0,75: sama dgn lantai lama); di lantai & masih tak muat ->
// `Text` diberi lebar `tersedia / skala` sehingga ellipsis tetap jaring pengaman. Tinggi label TIDAK berubah (tinggi bilah/pil tetap); skala berporos
// kiri-tengah, lebar tata letak = lebar teks tersusut, jadi `Column` tetap memusatkannya. Dasar + salinan aksen mendapat constraint IDENTIK -> skala IDENTIK.

/**
 * Skala (0..1) agar label selebar [naturalPx] muat di [availablePx]; tak pernah di bawah [minScale]. Sudah muat atau ukuran tak valid -> 1.
 * Fungsi murni (diuji `TabPillMathTest`).
 */
internal fun navLabelFitScale(naturalPx: Int, availablePx: Int, minScale: Float): Float {
    if (naturalPx <= 0 || availablePx <= 0 || naturalPx <= availablePx) return 1f
    return maxOf(availablePx.toFloat() / naturalPx, minScale.coerceIn(0f, 1f))
}

private fun Modifier.shrinkToFitWidth(minScale: Float): Modifier = layout { measurable, constraints ->
    val available = constraints.maxWidth
    val natural = if (available == Constraints.Infinity || minScale >= 1f) 0 else measurable.maxIntrinsicWidth(constraints.maxHeight)
    val scale = navLabelFitScale(natural, available, minScale)
    if (scale >= 1f) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val childMaxWidth = ceil(available / scale).toInt()
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = childMaxWidth))
        val width = (placeable.width * scale).roundToInt().coerceIn(constraints.minWidth, available)
        layout(width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
        }
    }
}

@Composable
private fun FittedNavLabel(text: String, color: Color) {
    val base = MaterialTheme.typography.labelMedium.copy(fontSize = NAV_LABEL_SP.sp, lineHeight = NAV_LABEL_LINE_HEIGHT_SP.sp)
    val baseSp = base.fontSize.value
    val minScale = if (base.fontSize == TextUnit.Unspecified || baseSp <= 0f) 1f else (NAV_LABEL_MIN_SP / baseSp).coerceIn(0.5f, 1f)
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = base,
        color = color,
        modifier = Modifier.shrinkToFitWidth(minScale)
    )
}

// Batch 439 — 0 dampak ke `selected`/klik: `Indication` kosong (cuma `drawContent()`, 0 layer
// visual digambar) dipasang lewat `CompositionLocalProvider(LocalIndication provides ...)` di
// `bottomBar`, BUKAN `Modifier.clickable` baru. `NavigationBarItem` (M3) membaca ripple-nya dari
// `LocalIndication.current` secara internal persis seperti komponen selectable/clickable
// Compose Foundation lain — override di titik pemakaian ini cukup, 0 perlu sentuh
// `NavigationBarItem`/`selected`/route logic sama sekali. Efek gelombang ripple bawaan Android
// hilang, tapi warna & scale-down `bouncyPress` (Batch 438) di `GlassTabIcon` tetap jalan penuh
// (2 mekanisme feedback tekan yang independen) — cocok dengan referensi iOS Jam yang 0 ripple
// tapi tetap ada feedback visual saat tab ditekan.
// Batch 440 — implementasi kontrak `Indication`/`IndicationInstance` (`rememberUpdatedInstance`
// + objek `drawIndication()`) di atas kini HARD ERROR compiler (bukan lagi cuma deprecated
// warning) di compose-bom 2026.04.01 — `compileDebugKotlin`/`compileReleaseKotlin` FAILED,
// lihat `log_fail_424.zip`. Migrasi ke kontrak resmi pengganti (`IndicationNodeFactory` +
// `Modifier.Node`/`DrawModifierNode`) — 0 behavior berubah, MASIH murni `drawContent()` kosong,
// 0 layer visual digambar, titik pemakaian `CompositionLocalProvider(LocalIndication provides
// NoRippleIndication)` di `bottomBar` TIDAK disentuh (tetap kompatibel — `IndicationNodeFactory`
// adalah subtipe `Indication`).
private object NoRippleIndication : IndicationNodeFactory {
    private class NoRippleIndicationNode : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() {
            drawContent()
        }
    }

    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return NoRippleIndicationNode()
    }

    // Batch 441 — trigger `log_fail_425.zip`: kontrak `IndicationNodeFactory` (Batch 440)
    // me-re-abstract `equals`/`hashCode` (bukan cuma warisan default `Any`, interface-nya sendiri
    // deklarasi ulang keduanya sbg abstract) — WAJIB diimplementasi eksplisit di titik
    // implementasi, `object` Kotlin TIDAK otomatis dianggap cukup oleh compiler walau secara
    // semantik singleton sudah unik. Identity check sederhana cukup: 1 instance tunggal
    // sepanjang hidup app, 0 state yang membedakan.
    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -1
}

// Batch 449 — user device-test Batch 448 (video asli, tab bar unified-pill): seam/kotak-ganda
// pill 0 masalah (fix Batch 448 terkonfirmasi device fisik). 1 temuan baru: kilatan kotak abu-abu
// ~0.25 detik di tab yang BARU DITINGGALKAN, tiap pindah tab. Root cause BUKAN `GlassTabIcon`/
// pill unified Batch 448 (0 disentuh batch ini) — `NavigationBarItem` M3 itu sendiri.
// `indicatorColor = Color.Transparent` (titik pemakaian lama) + `NoRippleIndication` (Batch 439,
// override `LocalIndication`) TERBUKTI 0 cukup: `NavigationBarItem` versi M3 dipakai project ini
// construct ripple/state-layer LANGSUNG di titik panggil internalnya sendiri (hardcoded),
// BUKAN baca `LocalIndication.current` — override composition-local Batch 439 TIDAK PERNAH
// menyentuh mekanisme itu. Kotak abu-abu = fade-out state-layer bawaan tsb (durasi default match
// ~0.25s persis laporan user). Instruksi eksplisit user: rombak total (bukan tempel workaround
// ke-2 di atas yang sudah gagal) — `NavigationBarItem` DIHAPUS TOTAL dari 3 titik pemakaian
// `bottomBar` (`NavigationRailItem` tablet TIDAK disentuh — 0 laporan bug di situ, di luar scope
// temuan ini, 0 sektor baru dibuka).
// Pengganti: composable ini (Row+Box manual) — `NavigationBar` (composable pembungkus M3, TETAP
// dipakai, TIDAK dihapus — insets/elevation/clip-kapsul/pill drawWithContent Batch 448 di
// `AppNavHost` 0 disentuh) sudah menyediakan `RowScope` di content lambda-nya (itu sebabnya
// `NavigationBarItem` versi lama bisa pakai `Modifier.weight(1f, true)` internal utk bagi rata 3
// kolom) — direplikasi manual di bawah, `Modifier.weight(1f, fill = true)` PERSIS sama, 0 kolom
// jadi tidak-rata. Isi tiap `Box`: cuma `content()` (GlassTabIcon, icon+label sudah 1 slot sejak
// Batch 439, 0 disentuh) dibungkus `Modifier.selectable(indication = null, ...)` — kontrak RESMI
// Compose Foundation, param `indication` eksplisit SELALU menang di titik panggil (0 celah spt
// `NavigationBarItem` internal di atas, 0 override composition-local diperlukan lagi).
// `role = Role.Tab` + `selected` otomatis jadi semantics oleh `.selectable()` sendiri — kontrak
// aksesibilitas TalkBack/screen-reader IDENTIK milik `NavigationBarItem` lama, 0 regresi.
// `bouncyPress` (Batch 438, di `GlassTabIcon`) baca interactionSource yang SAMA yang dipasang di
// `.selectable()` ini — press-feedback 0 berubah, cuma pindah sumber pengumpul event dari
// `NavigationBarItem` internal ke `.selectable()` manual ini.
// `NoRippleIndication` (definisi di atas) TIDAK dihapus — riwayat arsitektur (log_fail_424/425),
// 0 dipakai lagi di titik ini SAJA, tetap tersedia kalau ada kebutuhan lain nanti.
// Efek samping WAJIB ikut diperbaiki (lihat `GlassTabIcon`, blok Skeu icon+label): warna Skeu
// dulu implisit lewat `LocalContentColor` yang disuplai `NavigationBarItem` — tanpa itu, ikon/
// label Skeu akan STATIS 1 warna (regresi fungsional, bukan cuma soal gray-flash) — diganti snap
// biner eksplisit ke token `NavigationBarItemDefaults` yang sama, 0 lerp (aturan solid Batch
// 58/61/79 tidak disentuh).
// Batch 450 — REGRESI FATAL: user lampirkan video, pill (`drawWithContent` Batch 448 di
// `NavigationBar`) melar jadi kapsul raksasa (dari pertengahan layar sampai hampir dasar layar),
// bukan lagi pas di belakang ikon+label. Root cause: `Modifier.fillMaxHeight()` DITAMBAHKAN di
// `Box` bawah ini (Batch 449) — asumsi keliru bahwa `NavigationBarItem` internal juga
// `fillMaxHeight()` (TIDAK PERNAH diverifikasi ke source asli M3 sebelum ditulis, cuma tebakan).
// Faktanya `NavigationBarItem` cuma bungkus konten ke ukuran NATURAL (icon+label, wrap-content),
// TIDAK PERNAH fillMaxHeight. `Box(fillMaxHeight())` di sini bikin `Row` konten `NavigationBar`
// (non-weighted child di Column luar, diukur dgn constraint maxHeight LONGGAR/belum dipotong)
// ikut melar minta tinggi maksimal yg tersedia — `NavigationBar` (composable pembungkus) jadi
// jauh lebih tinggi dari seharusnya, dan pill `drawWithContent` yg skalanya ikut `size.height`
// composable itu ikut melar sama persis. FIX: `.fillMaxHeight()` DIHAPUS TOTAL, `Box` kembali
// wrap-content PERSIS kontrak asli `NavigationBarItem` (0 pengganti lain dibutuhkan — konten
// `GlassTabIcon` sendiri sudah py padding/minWidth cukup utk touch target, terbukti device Batch
// 448 sebelum Batch 449 mengacaukannya). PELAJARAN: modifier layout (`fillMaxHeight`/`weight`/dst)
// yg meniru API resmi WAJIB diverifikasi ke source/dokumentasi asli dulu, bukan diasumsikan dari
// pola modifier lain di codebase yg mirip tapi beda konteks — kesalahan 1 modifier bisa merusak
// SELURUH bottom nav (bukan cuma 1 tab), lebih parah dari bug yg sedang diperbaiki.
// Batch 657 — geometri pil + pemetaan jari (fungsi MURNI, diuji `TabPillMathTest`). Rumus `tabPillLeft` = rumus `neuKeyDraw`
// (TactileDepth.kt: `(position * slotW - kw / 2).coerceIn(0, width - kw)`), karena lapisan warna ter-klip di bawah WAJIB sama persis
// dgn kunci timbul yang digambar `neuSlidingKey` (`TAB_PILL_*_FRACTION` di bawah — konstanta yang sama dipakai MainActivity; Batch 725: 84% x 84%, dulu 74%/62%).
internal const val TAB_PILL_WIDTH_FRACTION = 0.84f
internal const val TAB_PILL_HEIGHT_FRACTION = 0.84f
private const val NAV_SUNK_SHIFT_DP = 2f

// Batch 725 — user (tangkapan layar v724): "bilah tab masih kebesaran. tidak fit dengan pil geser nya!!". AKAR (angka diukur dari
// tangkapan layar 1080 px): tinggi bilah = minimum M3 `NavigationBar` 80.dp, pil 62% = 49,6.dp -> ±15.dp ruang kosong di atas/bawah pil,
// sedangkan wajah ikon+label (6+24+2+16+6 = 54.dp) justru LEBIH TINGGI dari pil dan label "Perpustakaan" (±86.dp) hampir selebar pil
// (74% slot = ±90.dp). Bilah terlalu besar, pil terlalu kecil. FIX = SATU kontrak ukuran (konstanta di bawah, dipakai bersama oleh
// `MainActivity` [tinggi bilah + pecahan kunci timbul] dan wajah tab di file ini): bilah tetap `NAV_BAR_HEIGHT_DP`, pil 84% x 84% (50,4.dp
// penuh membungkus wajah 46.dp), wajah (ikon 22.dp, label 11sp/14sp) DIBATASI selebar pil (`limitToPillWidth`) sehingga label tak pernah
// keluar dari pil — label yang lebih lebar menyusut lewat `shrinkToFitWidth`. Semua dalam satuan desain (dp/sp) yang diskalakan global
// oleh `UiScale` (Batch 724), jadi perbandingan tetap berlaku di semua perangkat.
internal const val NAV_BAR_HEIGHT_DP = 60f
internal const val NAV_ICON_DP = 22f
internal const val NAV_LABEL_SP = 11f
internal const val NAV_LABEL_LINE_HEIGHT_SP = 14f
internal const val NAV_FACE_PADDING_H_DP = 6f
internal const val NAV_FACE_PADDING_V_DP = 4f
internal const val NAV_FACE_GAP_DP = 2f

/** Tinggi sentuh minimum slot tab (dp desain); slot dipusatkan vertikal di bilah `NAV_BAR_HEIGHT_DP`. */
internal const val NAV_TAB_MIN_TOUCH_DP = 52f

/** Tinggi wajah tab (padding atas+bawah + ikon + jarak + satu baris label), satuan dp/sp desain (skala font <= 1,0 di app). */
internal fun navFaceHeightDp(): Float =
    2f * NAV_FACE_PADDING_V_DP + NAV_ICON_DP + NAV_FACE_GAP_DP + NAV_LABEL_LINE_HEIGHT_SP

/** Lebar maksimum wajah tab (px) = [widthFraction] dari lebar slot [slotPx]; slot tak valid -> 0. */
internal fun tabFaceMaxWidth(slotPx: Int, widthFraction: Float): Int {
    if (slotPx <= 0 || widthFraction <= 0f) return 0
    return (slotPx * widthFraction.coerceAtMost(1f)).toInt()
}

// Batas lebar wajah = lebar pil. Dipasang pada KEDUA salinan (dasar + aksen) -> constraint identik -> skala label identik.
private fun Modifier.limitToPillWidth(widthFraction: Float): Modifier = layout { measurable, constraints ->
    val limit = if (constraints.maxWidth == Constraints.Infinity) {
        Constraints.Infinity
    } else {
        tabFaceMaxWidth(constraints.maxWidth, widthFraction).coerceAtLeast(constraints.minWidth)
    }
    val placeable = measurable.measure(constraints.copy(maxWidth = limit))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Indeks tab di bawah koordinat-x jari (0 until [count]); lebar/jumlah tidak valid -> 0. */
internal fun tabIndexAt(x: Float, width: Float, count: Int): Int {
    if (width <= 0f || count <= 0) return 0
    return (x / width * count).toInt().coerceIn(0, count - 1)
}

/** Pusat pil (satuan tab) yang diikuti jari: dijepit ke pusat tab pertama (0,5) dan terakhir ([count] - 0,5). */
internal fun tabPillTarget(x: Float, width: Float, count: Int): Float {
    if (width <= 0f || count <= 0) return 0.5f
    return (x / width * count).coerceIn(0.5f, count.toFloat() - 0.5f)
}

/** Tepi kiri kunci/pil (px, koordinat bilah) utk pusat [position] (satuan tab) — identik rumus `neuKeyDraw`. */
internal fun tabPillLeft(position: Float, barWidth: Float, count: Int, widthFraction: Float): Float {
    val slotW = barWidth / count.coerceAtLeast(1)
    val keyW = slotW * widthFraction
    return (position * slotW - keyW / 2f).coerceIn(0f, maxOf(0f, barWidth - keyW))
}

private fun Modifier.sunk(amount: () -> Float): Modifier =
    graphicsLayer { translationY = NAV_SUNK_SHIFT_DP.dp.toPx() * amount() }

// Geometri slot hasil `onPlaced`/`onSizeChanged` (bidang polos, BUKAN state: hanya dibaca di fase gambar, dan perubahan ukuran selalu
// disertai relayout+redraw; menghindari rekomposisi per perubahan ukuran).
private class TabSlotGeometry {
    var left = 0f
    var top = 0f
    var barWidth = 0f
    var barHeight = 0f
    var faceWidth = 0f
    var faceHeight = 0f
}

// Batch 657 — slot tab dgn DUA lapisan (video acuan: warna aksen hanya di dalam bentuk pil): lapisan dasar `content(false)` + di atasnya
// salinan `content(true)` yang digambar ter-klip ke persegi-membulat pil (pusat `pillPosition()`, ukuran = kunci timbul, minimal seukuran
// wajah ikon+label agar label panjang/font besar tak setengah-abu saat diam). `revealAll()` = true -> salinan aksen digambar PENUH tanpa
// klip (tab rute yang sudah aktif tetap berwarna selama jari menekan bilah, seperti video). Semua dibaca di fase GAMBAR.
// Salinan aksen: `clearAndSetSemantics` agar TalkBack tak membaca label dua kali. Wrap-content & tanpa `fillMaxHeight` (pelajaran
// Batch 450 di atas dipertahankan): koordinat slot dibaca dari `onPlaced`, bukan diasumsikan.
@Composable
internal fun RowScope.CustomNavBarTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    tabCount: Int,
    pillPosition: () -> Float,
    revealAll: () -> Boolean,
    content: @Composable (highlighted: Boolean) -> Unit
) {
    val geometry = remember { TabSlotGeometry() }
    val pillClipPath = remember { Path() }
    val sink = animateFloatAsState(if (selected) 1f else 0f, label = "navSink")
    Box(
        modifier = Modifier
            .weight(1f, fill = true)
            // Batch 725 — slot sentuh >= 52.dp (wajah kini 46.dp); sebelum `onPlaced`/`selectable` supaya keduanya ikut tinggi ini.
            // Bukan `fillMaxHeight` (pelajaran Batch 450): tinggi bilah tetap dikunci di `MainActivity`, ini hanya batas bawah.
            .heightIn(min = NAV_TAB_MIN_TOUCH_DP.dp)
            .onPlaced { coordinates ->
                val position = coordinates.positionInParent()
                geometry.left = position.x
                geometry.top = position.y
                val parent = coordinates.parentLayoutCoordinates
                geometry.barWidth = (parent?.size?.width ?: 0).toFloat()
                geometry.barHeight = (parent?.size?.height ?: 0).toFloat()
            }
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.sunk { sink.value }.limitToPillWidth(TAB_PILL_WIDTH_FRACTION)) { content(false) }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clearAndSetSemantics { }
                .drawWithContent {
                    if (revealAll()) {
                        drawContent()
                    } else if (geometry.barWidth > 0f && geometry.barHeight > 0f) {
                        val barWidth = geometry.barWidth
                        val keyW = barWidth / tabCount.coerceAtLeast(1) * TAB_PILL_WIDTH_FRACTION
                        val keyH = geometry.barHeight * TAB_PILL_HEIGHT_FRACTION
                        val keyLeft = tabPillLeft(pillPosition(), barWidth, tabCount, TAB_PILL_WIDTH_FRACTION)
                        val coverW = maxOf(keyW, geometry.faceWidth)
                        val coverH = maxOf(keyH, geometry.faceHeight)
                        val centerX = keyLeft + keyW / 2f - geometry.left
                        val centerY = geometry.barHeight / 2f - geometry.top
                        val clipLeft = centerX - coverW / 2f
                        val clipRight = centerX + coverW / 2f
                        if (clipRight > 0f && clipLeft < size.width) {
                            val clipTop = centerY - coverH / 2f
                            val radius = minOf(coverW, coverH) / 2f
                            pillClipPath.rewind()
                            pillClipPath.addRoundRect(
                                RoundRect(clipLeft, clipTop, clipRight, clipTop + coverH, radius, radius)
                            )
                            clipPath(pillClipPath) { this@drawWithContent.drawContent() }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.sunk { sink.value }.limitToPillWidth(TAB_PILL_WIDTH_FRACTION).onSizeChanged { size ->
                    geometry.faceWidth = size.width.toFloat()
                    geometry.faceHeight = size.height.toFloat()
                }
            ) {
                content(true)
            }
        }
    }
}

private const val RAIL_WIDTH_DP = 104f
private const val RAIL_ITEM_MIN_HEIGHT_DP = 76f

private val RAIL_TABS = listOf(
    Triple("home", "Beranda", Icons.Default.Home),
    Triple("library", "Perpustakaan", Icons.Default.LibraryMusic),
    Triple("settings", "Pengaturan", Icons.Default.Settings)
)

/** Batch 930 — rel landscape/tablet: pelat timbul, tab terpilih sumur cekung. [insets] dipakai di luar pelat. */
@Composable
internal fun SonixNavRail(selectedRoute: String, insets: WindowInsets, onSelect: (String) -> Unit) {
    val colors = navDeckColors(NavigationBarDefaults.containerColor)
    val position = animateFloatAsState(
        targetValue = RAIL_TABS.indexOfFirst { it.first == selectedRoute }.coerceAtLeast(0).toFloat(),
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 220f, visibilityThreshold = 0.001f),
        label = "navRail"
    )
    val slots = remember { mutableStateListOf(Rect.Zero, Rect.Zero, Rect.Zero) }
    val content = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(insets)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp)
            .width(RAIL_WIDTH_DP.dp)
            .navRaisedDeck(colors)
            .selectableGroup()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp)
            .onPlaced { content[0] = it }
            .navRailWell(colors, slots) { position.value },
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RAIL_TABS.forEachIndexed { index, (route, label, icon) ->
            val selected = route == selectedRoute
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .fillMaxWidth()
                    .heightIn(min = RAIL_ITEM_MIN_HEIGHT_DP.dp)
                    .onPlaced { item ->
                        val parent = content[0] ?: return@onPlaced
                        slots[index] = Rect(parent.localPositionOf(item, Offset.Zero), item.size.toSize())
                    }
                    .selectable(
                        selected = selected,
                        onClick = { onSelect(route) },
                        role = Role.Tab,
                        interactionSource = null,
                        indication = null
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Warna dan turunnya isi mengikuti jarak sumur, jadi larut halus saat sumur melintas.
                val near = { (1f - abs(position.value - index)).coerceIn(0f, 1f) }
                Box(Modifier.sunk(near).graphicsLayer { alpha = 1f - near() }) {
                    GlassTabIcon(icon = icon, label = label, highlighted = false)
                }
                Box(Modifier.sunk(near).graphicsLayer { alpha = near() }.clearAndSetSemantics { }) {
                    GlassTabIcon(icon = icon, label = label, highlighted = true)
                }
            }
        }
    }
}
