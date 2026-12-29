package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalRippleConfiguration

// Batch 61 — REARSITEKTUR: identitas tema (Apple/Tactile/Skeuomorphism) dan mode
// terang/gelap dulunya digabung jadi satu enum AppTheme (SYSTEM/LIGHT/DARK/TACTILE/
// SKEU_DARK_LITE sejajar) — akibatnya Tactile & Skeu "terkunci" gelap permanen,
// tidak pernah benar-benar otonom dari satu mode. User minta identitas & mode
// dicabut & dipisah total, dikendalikan independen dari 1 toggle mode yang sama
// untuk SEMUA identitas. Sekarang 2 enum terpisah:
//  - ThemeIdentity: "wajah" tema (warna/tipografi/shape/bevel) — 3 pilihan.
//  - ThemeMode: terang/gelap/ikuti-sistem — berlaku sama utk ketiga identitas.
// Setiap identitas kustom (Tactile, Skeuomorphism) sekarang wajib py varian
// LIGHT & DARK sendiri (lihat Color.kt) supaya "keluar maksimal" di kedua mode,
// bukan cuma versi gelapnya yang dipoles.
// Batch 79 — SKEU_DARK_LITE's user-facing identity upgraded "Skeuomorphism" -> "Neumorphism"
// atas instruksi eksplisit user (aksen Titanium dominan + sedikit sentuhan Zamrud + depth ultra
// realistic — lihat TactileDepth.kt skeuEmboss() utk mekanisme baru). storageKey "skeu_dark_lite"
// SENGAJA TIDAK diganti (preferensi tema tersimpan milik user yang sudah pernah pilih identitas
// ini tetap valid/tidak ter-reset) — pola blast-radius-terkendali yang sama dgn kenapa nama
// fungsi skeuEmboss()/token Skeu* di Color.kt juga tidak diganti nama, cuma isi/mekanismenya.
enum class ThemeIdentity(val storageKey: String, val displayName: String, val description: String) {
    APPLE("apple", "Apple", "Tampilan bersih khas iOS, mengikuti mode terang/gelap yang dipilih"),
    TACTILE("tactile_lite", "Tactile", "Kaca premium dengan sentuhan Midnight Blue tipis dan kontrol taktil — kini otonom di mode terang maupun gelap"),
    SKEU_DARK_LITE("skeu_dark_lite", "Quiet Luxury", "Old money yang tenang: espresso hangat, burgundy, dan garis emas champagne"),
    CALM_RETRO("calm_retro", "Phosphor CRT", "Monitor CRT fosfor hijau sage + amber redup, low-glare — selalu gelap, tidak mengikuti toggle Mode"),
    // Batch 279/280 — ROADMAP_LIQUID_GLASS_REDESIGN.md, §3 dikonfirmasi user: TAMBAH sebagai
    // opsi ke-5 (bukan ganti/konsolidasi 4 di atas), Opsi B (shape+typography+palet statis,
    // tanpa blur asli). Otonom di kedua mode seperti Apple/Tactile/Skeu.
    LIQUID_GLASS("liquid_glass", "Liquid Glass", "Radius besar/pill minimalis ala CONVX, tipografi lebih ringan, palet violet-glass sejuk — otonom di mode terang maupun gelap"),
    // Batch 306/307 — tema ke-6, 100% ide orisinal (bukan reuse mekanisme identitas manapun di
    // atas maupun nama gerakan desain yang sudah ada), dikonfirmasi user via ask_user_input_v0
    // sebelum eksekusi: terkunci gelap permanen (pola sama CALM_RETRO), cakupan efek ambient
    // background saja utk saat ini (rim-glow per-panel ditunda). Mekanisme: `auroraGlow()`
    // (TactileDepth.kt, Batch 306) — warna gradien mengalir pelan, bukan shadow/blur/artefak
    // retro seperti 5 identitas lain.
    AURORA("aurora", "Aurora", "Cahaya aurora borealis mengalir pelan di ambient, aksen hijau-teal-ungu-magenta — selalu gelap, tidak mengikuti toggle Mode"),
    // Batch 656 — tema ke-7 (permintaan user: skin Space 🌌 dgn shape megah). Terkunci gelap permanen (pola sama
    // CALM_RETRO/AURORA). Latar kosmos animasi = `SpaceCosmosBackdrop()` (SpaceCosmos.kt), shape = `SpaceShapes`.
    SPACE("space", "Space", "🌌 Alam semesta: bintang berkelip, nebula hanyut pelan, panel berbentuk orbit, aksen cyan pulsar — selalu gelap, tidak mengikuti toggle Mode"),
    // Batch 759 — identitas ke-8 (kunci simpan `ultramarine` dipertahankan agar pilihan user tak hilang): Neo-Brutalist Klein.
    // Latar = `UltramarineWellBackdrop()`, bentuk = `UltramarineShapes` (sudut potong), panel = border + `brutalShadow()`.
    // Batch 760 — mode gelap diadopsi (paket Klein v3 edisi Dark Mode): otonom di kedua mode seperti Apple/Tactile/Skeu, jadi
    // deskripsi TIDAK BOLEH memuat "selalu terang"/"selalu gelap" (dijaga SettingsPagesTest).
    ULTRAMARINE("ultramarine", "Klein Brutalist", "Neo-Brutalist Klein: geometri kaku, blok kontras tajam, sudut potong, bayangan padat — terang atau gelap sesuai toggle Mode"),
    // Spesifikasi "04_Theme_Synthwave_Noir" (SynthwaveTheme.kt + SynthwaveScene.kt). Terkunci gelap: spesifikasi hanya gelap.
    SYNTHWAVE("synthwave", "Synthwave Noir", "Neon malam kalem: aspal tengah malam, magenta redam, horizon grid dan matahari terbelah — selalu gelap, tidak mengikuti toggle Mode");

    companion object {
        fun fromStorageKey(key: String?): ThemeIdentity = entries.find { it.storageKey == key } ?: APPLE
    }
}

enum class ThemeMode(val storageKey: String, val displayName: String) {
    SYSTEM("system", "Ikuti Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromStorageKey(key: String?): ThemeMode = entries.find { it.storageKey == key } ?: SYSTEM
    }
}

// Batch 61 — dibaca oleh tactileEmboss()/skeuEmboss() (TactileDepth.kt) dan
// frostedGlass() (BlurUtils.kt) supaya keduanya bisa memilih token light/dark
// sendiri TANPA butuh param baru di tiap call site (puluhan titik panggil di
// seluruh app) — cukup 1 CompositionLocal yang di-provide sekali di root
// AudioPlayerTheme(), persis pola LocalContentColor bawaan Compose sendiri.
val LocalIsDarkTheme = staticCompositionLocalOf { true }

// Batch 295 — LIQUID_GLASS_BLUR_ENGINE_DESIGN.md §3a, fase 5 langkah 1 ("fondasi plumbing").
// Sama pola persis LocalIsDarkTheme di atas: 1 HazeState dipegang 1 titik (AppNavHost,
// MainActivity.kt) via rememberHazeState(), diteruskan lewat CompositionLocal ini supaya
// layar/sheet di dalam NavHost (20+ file) tidak perlu terima parameter baru satu-satu.
// Default `HazeState()` di sini HANYA fallback preview/test — nilai sungguhan SELALU datang
// dari provider di AppNavHost, sama seperti LocalIsDarkTheme's default `true` bukan nilai yang
// benar2 dipakai runtime.
val LocalHazeState = staticCompositionLocalOf { HazeState() }

// Batch 326 sempat menambah `LocalAuroraPhase` di sini (CompositionLocal berbagi 1 phase
// animasi rim-glow Aurora ke semua `frostedGlass()`, TactileDepth.kt tidak disentuh). Batch 328
// MENGHAPUS BALIK — user (device sungguhan): musik stuttering + lag/glitch swipe sheet "Kontrol
// Lanjutan". Root cause: berbagi 1 `rememberInfiniteTransition` mengurangi JUMLAH transition
// (12+→1) tapi TIDAK menghilangkan bahwa phase berubah tiap frame memicu recomposition brush di
// semua consumer sekaligus (termasuk `MiniPlayerBar`, selalu tervisible selama musik main).
// Detail lengkap & rasionalisasi revert: `PROJECT_STATE.md`/`CHANGELOG.md` Batch 328,
// komentar Aurora branch `frostedGlass()` (BlurUtils.kt). Sengaja dihapus penuh (bukan
// ditinggal dead code) — risiko re-enable ceroboh tanpa re-baca rasionalisasi ini.

private val AppleDarkColors = darkColorScheme(
    primary = AppleAccent,
    onPrimary = Color.White,
    secondary = AppleDarkSecondaryText,
    onSecondary = AppleDarkBackground,
    tertiary = AppleDarkSuccess,
    onTertiary = Color.Black,
    background = AppleDarkBackground,
    onBackground = AppleDarkText,
    surface = AppleDarkSurface,
    onSurface = AppleDarkText,
    surfaceVariant = AppleDarkSurfaceVariant,
    onSurfaceVariant = AppleDarkSecondaryText,
    outline = AppleDarkSurfaceVariant,
    // Unset previously — M3's darkColorScheme() factory silently fills any omitted role with
    // its own purple baseline default, so every elevated Surface/Card/NavigationBar using
    // automatic tonal elevation was tinting toward baseline purple instead of this app's own
    // accent. Explicit surfaceTint fixes that leak for every M3 elevation overlay app-wide.
    surfaceTint = AppleAccent,
    error = Color(0xFFFF453A)
).onReliefLadder()

private val AppleLightColors = lightColorScheme(
    primary = AppleAccentLight,
    onPrimary = Color.White,
    secondary = AppleLightSecondaryText,
    onSecondary = AppleLightBackground,
    tertiary = AppleLightSuccess,
    onTertiary = Color.White,
    background = AppleLightBackground,
    onBackground = AppleLightText,
    surface = AppleLightSurface,
    onSurface = AppleLightText,
    surfaceVariant = AppleLightSurfaceVariant,
    onSurfaceVariant = AppleLightSecondaryText,
    outline = AppleLightSurfaceVariant,
    surfaceTint = AppleAccentLight,
    error = AppleLightError
)

// Batch 53: still darkColorScheme() for the dark variant — compose-amoled-hybrid-glass-final.md
// §24's palette is this identity's DARK expression. Batch 61: renamed TactileColors ->
// TactileDarkColors (was implicitly "the only Tactile colors" pre-Batch-61; now explicit since
// TactileLightColors exists as a sibling). onPrimary picked by the same luminance rule
// MiniPlayerBar.kt uses elsewhere (>0.55 luminance -> black text): TactileAccent (0xFF6670FF)
// simple luma ≈0.49, below the threshold, so onPrimary stays Color.White in BOTH variants (the
// accent color itself is shared across light/dark, only the surfaces around it flip).
private val TactileDarkColors = darkColorScheme(
    primary = TactileAccent,
    onPrimary = Color.White,
    secondary = TactileSecondaryText,
    onSecondary = TactileBackground,
    tertiary = TactileSuccess,
    onTertiary = Color.Black,
    background = TactileBackground,
    onBackground = TactileText,
    surface = TactileSurface,
    onSurface = TactileText,
    surfaceVariant = TactileSurfaceVariant,
    onSurfaceVariant = TactileSecondaryText,
    outline = TactileSurfaceVariant,
    surfaceTint = TactileAccent,
    error = TactileError
).onReliefLadder()

// Batch 61 — Tactile's own LIGHT expression (Color.kt "TACTILE — LIGHT VARIANT"). Same accent/
// success/error tokens as the dark variant (shared across both, see comment above); only the
// background/surface/text roles flip to the light token set.
private val TactileLightColors = lightColorScheme(
    primary = TactileAccentLight,
    onPrimary = Color.White,
    secondary = TactileLightSecondaryText,
    onSecondary = TactileLightBackground,
    tertiary = TactileLightSuccess,
    onTertiary = Color.White,
    background = TactileLightBackground,
    onBackground = TactileLightText,
    surface = TactileLightSurface,
    onSurface = TactileLightText,
    surfaceVariant = TactileLightSurfaceVariant,
    onSurfaceVariant = TactileLightSecondaryText,
    outline = TactileLightSurfaceVariant,
    surfaceTint = TactileAccentLight,
    error = TactileLightError
)

// Batch 57 — Skeuomorphism's own color role mapping (DARK expression). Batch 61: renamed
// SkeuDarkColors kept as-is (name already had "Dark" — now explicitly paired with SkeuLightColors
// below instead of being the only variant).
// Batch 563 — ROMBAK "OLD MONEY": primary = BURGUNDY (mode gelap = claret terang `SkeuAccent`, mode
// terang = burgundy pekat `SkeuAccentLight` — 1 nilai tak bisa lolos kontras di kedua kanvas, lihat
// Color.kt), sekunder = champagne/sand calm. `onPrimary` kini IVORY (dulu Black di atas titanium
// terang). Role container/surfaceContainer*/inverse*/outlineVariant yang dulu DIBIARKAN default M3
// (baseline ungu — mis. `secondaryContainer` = kunci tab bawah, `surfaceContainer` = lantai bilah tab)
// kini diisi eksplisit supaya tak ada warna ungu bawaan yang menyelinap ke tema ini. Semua pasangan
// teks/latar dihitung >= 4.5:1 (hitungan WCAG offline, BELUM dilihat di device).
private val SkeuOnAccent = Color(0xFFFBF3E6) // ivory di atas burgundy
private val SkeuLightSuccess = Color(0xFF4E6B47) // sage pekat utk kanvas terang (sage gelap 2:1 di sana)

// Batch 866 — Quiet Luxury (mode gelap): espresso, beludru arang, rosewood, sage, emas champagne. `primary` = rosewood
// diterangkan (asli #8E3B4C hanya ~2:1 di atas ubin); nada aslinya ada di kontainer claret.
private val SkeuDarkColors = darkColorScheme(
    primary = SkeuAccent,
    onPrimary = SkeuOnAccent,
    primaryContainer = Color(0xFF421620),
    onPrimaryContainer = SkeuDarkText,
    inversePrimary = SkeuAccentLight,
    secondary = Color(0xFF68786A),
    onSecondary = SkeuDarkBackground,
    secondaryContainer = SkeuDarkSurfaceVariant,
    onSecondaryContainer = SkeuDarkText,
    tertiary = Color(0xFFE8D3A3),
    onTertiary = SkeuDarkBackground,
    tertiaryContainer = Color(0xFF3A3122),
    onTertiaryContainer = SkeuDarkText,
    background = SkeuDarkBackground,
    onBackground = SkeuDarkText,
    surface = SkeuDarkSurface,
    onSurface = SkeuDarkText,
    surfaceVariant = SkeuDarkSurfaceVariant,
    onSurfaceVariant = SkeuDarkSecondaryText,
    surfaceDim = SkeuDarkBackground,
    surfaceBright = Color(0xFF38322C),
    surfaceContainerLowest = Color(0xFF100E0D),
    surfaceContainerLow = Color(0xFF1B1816),
    surfaceContainer = SkeuDarkSurface,
    surfaceContainerHigh = SkeuDarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF35302A),
    inverseSurface = SkeuDarkText,
    inverseOnSurface = Color(0xFF23201E),
    outline = Color(0xFF453E36),
    outlineVariant = Color(0xFF453E36),
    surfaceTint = SkeuAccent,
    error = SkeuDarkError,
    errorContainer = Color(0xFF5C2620),
    onErrorContainer = Color(0xFFFFDAD4)
).onReliefLadder()

// Batch 61 — Skeuomorphism's own LIGHT expression (Color.kt "SKEUOMORPHISM — LIGHT VARIANT").
private val SkeuLightColors = lightColorScheme(
    primary = SkeuAccentLight,
    onPrimary = SkeuOnAccent,
    primaryContainer = Color(0xFFEBCFCF),
    onPrimaryContainer = Color(0xFF4A0E1F),
    inversePrimary = SkeuAccent,
    secondary = SkeuLightSecondaryText,
    onSecondary = SkeuLightBackground,
    secondaryContainer = Color(0xFFE3CFC3),
    onSecondaryContainer = Color(0xFF5A1626),
    tertiary = SkeuLightSuccess,
    onTertiary = SkeuOnAccent,
    tertiaryContainer = Color(0xFFD7E4CB),
    onTertiaryContainer = Color(0xFF1F2E1A),
    background = SkeuLightBackground,
    onBackground = SkeuLightText,
    surface = SkeuLightSurface,
    onSurface = SkeuLightText,
    surfaceVariant = SkeuLightSurfaceVariant,
    onSurfaceVariant = SkeuLightSecondaryText,
    surfaceDim = Color(0xFFDDD5CA),
    surfaceBright = SkeuLightSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFAF6EF),
    surfaceContainerLow = Color(0xFFF4EEE5),
    surfaceContainer = Color(0xFFEFE8DE),
    surfaceContainerHigh = Color(0xFFE9E1D6),
    surfaceContainerHighest = Color(0xFFE2D9CD),
    inverseSurface = Color(0xFF2A2024),
    inverseOnSurface = Color(0xFFEFE6D8),
    outline = SkeuLightSurfaceVariant,
    outlineVariant = Color(0xFFCDBFB0),
    surfaceTint = SkeuAccentLight,
    error = SkeuLightError,
    errorContainer = Color(0xFFF5D6D1),
    onErrorContainer = Color(0xFF5C1A12)
)

// Phosphor CRT (kunci identitas masih CALM_RETRO, lihat Color.kt) — 1 colorScheme saja (bukan pasangan Dark/Light seperti Tactile/Skeu), karena
// identitas ini sengaja terkunci gelap permanen (lihat colorsFor() — param isDark diabaikan untuk identity ini). Batch 783: kaca CRT #080C0A =
// kanvas, bingkai #111514 = permukaan, bodi #181D1B = varian; teks = pendar puncak #B8DFCD; aksen = fosfor #84BCA2 (label gelap di atasnya 9,1:1);
// amber #C99A63 = peringatan/error (label gelap 7,8:1); `tertiary` = pendar puncak. `outline` = phosphor-dim (garis grid osiloskop, 2,4-2,6:1: dekorasi).
private val CalmRetroColors = darkColorScheme(
    primary = CalmRetroAccent,
    onPrimary = PhosphorGlass,
    secondary = CalmRetroSecondaryText,
    onSecondary = CalmRetroBackground,
    tertiary = PhosphorBright,
    onTertiary = PhosphorGlass,
    background = CalmRetroBackground,
    onBackground = CalmRetroText,
    surface = CalmRetroSurface,
    onSurface = CalmRetroText,
    surfaceVariant = CalmRetroBorder,
    onSurfaceVariant = CalmRetroSecondaryText,
    outline = PhosphorDim,
    surfaceTint = CalmRetroAccent,
    error = PhosphorAmber,
    onError = PhosphorGlass
).onReliefLadder()

// Batch 279/280 — Liquid Glass, otonom di kedua mode (pola sama Apple/Tactile/Skeu, bukan
// terkunci gelap spt Calm Retro). error pakai token M3 iOS-merah standar (sama seperti Apple)
// — belum ada token error khusus Liquid Glass sendiri, palet fase 2 fokus ke background/surface/
// text/accent/success dulu sesuai scope roadmap ("shape+typography+palet", bukan semantic-error
// baru yang tidak disebut riset CONVX sama sekali).
private val LiquidGlassDarkColors = darkColorScheme(
    primary = LiquidGlassAccent,
    onPrimary = Color.White,
    secondary = LiquidGlassDarkSecondaryText,
    onSecondary = LiquidGlassDarkBackground,
    tertiary = LiquidGlassDarkSuccess,
    onTertiary = Color.Black,
    background = LiquidGlassDarkBackground,
    onBackground = LiquidGlassDarkText,
    surface = LiquidGlassDarkSurface,
    onSurface = LiquidGlassDarkText,
    surfaceVariant = LiquidGlassDarkSurfaceVariant,
    onSurfaceVariant = LiquidGlassDarkSecondaryText,
    outline = LiquidGlassDarkSurfaceVariant,
    surfaceTint = LiquidGlassAccent,
    error = Color(0xFFFF453A)
).onReliefLadder()

private val LiquidGlassLightColors = lightColorScheme(
    primary = LiquidGlassAccentLight,
    onPrimary = Color.White,
    secondary = LiquidGlassLightSecondaryText,
    onSecondary = LiquidGlassLightBackground,
    tertiary = LiquidGlassLightSuccess,
    onTertiary = Color.White,
    background = LiquidGlassLightBackground,
    onBackground = LiquidGlassLightText,
    surface = LiquidGlassLightSurface,
    onSurface = LiquidGlassLightText,
    surfaceVariant = LiquidGlassLightSurfaceVariant,
    onSurfaceVariant = LiquidGlassLightSecondaryText,
    outline = LiquidGlassLightSurfaceVariant,
    surfaceTint = LiquidGlassAccentLight,
    error = LiquidGlassLightError
)

// Batch 307 — Fase 2/N tema Aurora. 1 colorScheme saja (bukan pasangan Dark/Light), sama alasan
// CalmRetroColors di atas: identitas ini terkunci gelap permanen (lihat colorsFor() — param
// isDark diabaikan utk identity ini, pola sama persis CALM_RETRO).
// onPrimary Color.Black: luma AuroraAccent (#3DE8A0) ≈0.75, jauh di atas ambang 0.55 yang
// dipakai identitas lain di file ini. tertiary/onTertiary sama: luma AuroraTeal (#2BC9C9) ≈0.66.
// error = AuroraMagenta (BUKAN token asing/generik ala LiquidGlassDarkColors di atas) — pelajaran
// Batch 130 eksplisit: "100% derivasi dari palet [identitas] sendiri" drpd reuse token identitas
// lain atau warna generik tak-berhubungan; magenta-pink sudah masuk keluarga hue aurora sendiri
// (Color.kt) dan cukup dekat semantik "perhatian/warning" spt CalmRetroAberrationLeft (Dusty
// Rose) dipakai utk peran yang sama di sana.
private val AuroraColors = darkColorScheme(
    primary = AuroraAccent,
    onPrimary = Color.Black,
    secondary = AuroraSecondaryText,
    onSecondary = AuroraBackground,
    tertiary = AuroraTeal,
    onTertiary = Color.Black,
    background = AuroraBackground,
    onBackground = AuroraText,
    surface = AuroraSurface,
    onSurface = AuroraText,
    surfaceVariant = AuroraSurfaceVariant,
    onSurfaceVariant = AuroraSecondaryText,
    outline = AuroraSurfaceVariant,
    surfaceTint = AuroraAccent,
    error = AuroraMagenta
).onReliefLadder()

// Batch 656 — SPACE: 1 colorScheme gelap saja (terkunci gelap; `colorsFor()` mengabaikan isDark). onPrimary hitam:
// luma SpaceAccent (#5CD6FF) ≈0.78 jauh di atas ambang 0.55. tertiary = nebula violet, error = nebula rose (derivasi palet
// sendiri, pelajaran Batch 130/307). Batch 765 — label putih hanya 4,18:1 (di atas violet #8E5CF7) dan 3,46:1 (di atas rose
// #E0589F), dan violet sbg teks di atas varian 4,06:1: tertiary = `SpaceTertiary` (violet terangkat), onTertiary/onError =
// `SpaceBackground` (gelap, 5,6:1 / 5,9:1). Dekorasi (glow, rim, kosmos) tetap memakai `SpaceNebulaViolet`/`SpaceNebulaRose`.
private val SpaceColors = darkColorScheme(
    primary = SpaceAccent,
    onPrimary = Color.Black,
    secondary = SpaceSecondaryText,
    onSecondary = SpaceBackground,
    tertiary = SpaceTertiary,
    onTertiary = SpaceBackground,
    background = SpaceBackground,
    onBackground = SpaceText,
    surface = SpaceSurface,
    onSurface = SpaceText,
    surfaceVariant = SpaceSurfaceVariant,
    onSurfaceVariant = SpaceSecondaryText,
    outline = SpaceSurfaceVariant,
    surfaceTint = SpaceAccent,
    error = SpaceNebulaRose,
    onError = SpaceBackground
).onReliefLadder()

// Batch 759 — NEO-BRUTALIST KLEIN TERANG (Batch 760: pasangan gelapnya = `UltramarineDarkColors` di bawah). Role
// container/surfaceContainer*/inverse*/outline* diisi EKSPLISIT (role yang dibiarkan = baseline M3 ungu menyelinap).
private val UltramarineColors = lightColorScheme(
    primary = UltramarineAccent,
    onPrimary = UltramarineOnAccent,
    primaryContainer = UltramarineCyan,
    onPrimaryContainer = UltramarineInk,
    inversePrimary = UltramarineCyan,
    secondary = UltramarineSecondaryText,
    onSecondary = UltramarineBackground,
    secondaryContainer = UltramarineSurfaceVariant,
    onSecondaryContainer = UltramarineInk,
    tertiary = Color(0xFF075985),
    onTertiary = Color.White,
    tertiaryContainer = UltramarineCyan,
    onTertiaryContainer = UltramarineInk,
    background = UltramarineBackground,
    onBackground = UltramarineText,
    surface = UltramarineSurface,
    onSurface = UltramarineText,
    surfaceVariant = UltramarineSurfaceVariant,
    onSurfaceVariant = UltramarineSecondaryText,
    surfaceDim = UltramarineSurfaceVariant,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = UltramarineSurface,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = UltramarineSurfaceVariant,
    inverseSurface = UltramarineInk,
    inverseOnSurface = UltramarineBackground,
    outline = UltramarineInk,
    outlineVariant = Color(0xFF94A3B8),
    surfaceTint = UltramarineAccent,
    error = UltramarineError,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

// Batch 760 — NEO-BRUTALIST KLEIN GELAP: Klein sebagai BLOK (`primaryContainer`), `primary` = Klein terangkat agar lolos kontras sebagai
// teks/ikon, garis tepi alabaster, Frost sebagai penanda aktif (`tertiary`). Tanpa `Color.White` (pantangan paket: putih murni merusak
// relief). Role container/inverse/outline diisi EKSPLISIT (role yang dibiarkan = baseline M3 ungu menyelinap). Batch 765 — `primary`
// #6B8BFF (>= 4,6:1 sbg teks di semua permukaan) dan `onPrimary` = Void.
// Batch 766 — paket v5 (Calm Dark): kanvas `Background` #12161F, permukaan timbul `Surface` #1B212E, dasar cekung `Recessed` #0B0E14
// (= `surfaceContainerLow`), Void #05070B = `surfaceDim`/`surfaceContainerLowest`, teks isi Alabaster #CBD5E1 (`UltramarineDarkText`),
// sekunder Muted Steel #94A3B8, garis `outlineVariant` = Bevel #3B465C. Tiga hard-code navy lama (#0B1220/#172033/#334155) diganti token
// netral-basalt agar tak ada rona biru liar di atas kanvas baru.
private val UltramarineDarkColors = darkColorScheme(
    primary = UltramarineDarkAccent,
    onPrimary = UltramarineDarkOnAccent,
    primaryContainer = UltramarineDarkKlein,
    onPrimaryContainer = UltramarineDarkIce,
    inversePrimary = UltramarineAccent,
    secondary = UltramarineDarkSilver,
    onSecondary = UltramarineDarkBackground,
    secondaryContainer = UltramarineDarkSurfaceVariant,
    onSecondaryContainer = UltramarineDarkText,
    tertiary = UltramarineDarkCyan,
    onTertiary = UltramarineDarkBackground,
    tertiaryContainer = UltramarineDarkCyan,
    onTertiaryContainer = UltramarineDarkBackground,
    background = UltramarineDarkBackground,
    onBackground = UltramarineDarkText,
    surface = UltramarineDarkSurface,
    onSurface = UltramarineDarkText,
    surfaceVariant = UltramarineDarkSurfaceVariant,
    onSurfaceVariant = UltramarineDarkSilver,
    surfaceDim = UltramarineDarkCavity,
    surfaceBright = UltramarineDarkSurfaceVariant,
    surfaceContainerLowest = UltramarineDarkCavity,
    surfaceContainerLow = UltramarineDarkRecessed,
    surfaceContainer = UltramarineDarkSurface,
    surfaceContainerHigh = Color(0xFF1F2634),
    surfaceContainerHighest = UltramarineDarkSurfaceVariant,
    inverseSurface = UltramarineDarkIce,
    inverseOnSurface = UltramarineDarkBackground,
    outline = UltramarineDarkIce,
    outlineVariant = UltramarineDarkBevel,
    surfaceTint = UltramarineDarkAccent,
    error = UltramarineDarkError,
    onError = UltramarineDarkBackground,
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// A single, consistent "continuous curve" language across the whole app — Compose's Shapes
// API only supports true rounded rectangles (Apple's real squircle/superellipse corners
// aren't natively expressible), so generous rounding is the closest honest approximation.
val AppleShapes = Shapes(
    small = RoundedCornerShape(Radius.ml),
    medium = RoundedCornerShape(Radius.xxl),
    large = RoundedCornerShape(Radius.hero)
)

// Tactile's shape language — moderate, consistent rounding (not Apple's generous curve, not
// sharp/boxy like the old Matte identity) since the tactile spec's realism comes from the
// bevel/gradient/shadow treatment (tactileEmboss(), TactileDepth.kt), not from the shape itself.
// Shared identically by both light & dark expressions — shape is an identity trait, not a mode
// trait (Batch 61 principle applies here too).
val TactileShapes = Shapes(
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg)
)

// Batch 57 — Skeuomorphism's shape language: one notch more rounded than Tactile at every step
// (md/lg/xxl vs Tactile's sm/md/lg), reading as soft physical buttons/panels. Shared by both
// light & dark expressions (same Batch 61 principle as TactileShapes above).
// Batch 563 — ROMBAK TOTAL BENTUK "old money": sudut dirapatkan jadi "tailored" (kabinet/kulit,
// bukan gelembung): extraSmall 4 / small 6 / medium 10 / large 12 / extraLarge 16 dp (dulu small 12,
// medium 16, large 20; extraSmall/extraLarge dulu default M3 4/28). Panel/tile berkedalaman yang
// radiusnya hardcode `Radius.*` dipangkas ke maksimum 12dp di `skeuEmboss()` (`SkeuCappedShape`,
// TactileDepth.kt) — bukan lewat tabel ini.
val SkeuDarkShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

// Batch 866 — Quiet Luxury (mode gelap): proporsi 4/8/12/16/24. Ubin relief tetap dibatasi 12dp (`SkeuCappedShape`).
val QuietLuxuryShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// Batch 130 — pemurnian visual: dulu Calm Retro jatuh ke branch `else` di AudioPlayerTheme()
// (warisan AppleShapes, generous superellipse-like curve). Sekarang shape sendiri, sudut PALING
// mepet dari 4 identitas (Apple generous > Skeu > Tactile > Calm Retro di sini) — selaras bacaan
// "Lo-Fi Sci-Fi teduh"/minimalis spec (garis lebih tenang/tegas, bukan bounce lembut ala Apple),
// juga jadi pembeda visual paling langsung yang mudah dikenali di picker Settings.
val CalmRetroShapes = Shapes(
    small = RoundedCornerShape(Radius.xs),
    medium = RoundedCornerShape(Radius.sm),
    large = RoundedCornerShape(Radius.md)
)

// Batch 279/280 — Liquid Glass shape language: paling generous dari SEMUA 5 identitas
// (termasuk lebih besar dari Apple, yang sebelumnya paling generous) — pakai token `Radius.
// liquidLg` fase 1 (Batch 279) di slot `large`. `Radius.liquidPill` (999dp, stadium PENUH)
// SENGAJA TIDAK dipasang di sini — `Shapes.large` M3 dipakai generik di banyak komponen
// (Card/Sheet/dialog besar berbagai tinggi/lebar), radius sebesar 999dp di situ akan clamp jadi
// bentuk lensa/blob di surface tinggi, bukan "kartu bersudut besar" yang dimaksud. `liquidPill`
// disimpan sebagai token, dipakai LANGSUNG di call site spesifik yang benar2 pill (tombol/chip)
// di fase 3 nanti — bukan lewat `Shapes` generik ini.
val LiquidGlassShapes = Shapes(
    small = RoundedCornerShape(Radius.xl),
    medium = RoundedCornerShape(Radius.xxxl),
    large = RoundedCornerShape(Radius.liquidLg)
)

// Batch 309 — Aurora fase 4/N, permintaan user eksplisit "sempurnakan shape murni-nya" (lanjutan
// langsung dari Batch 308's "belum diminta user" catatan soal shape). SATU-SATUNYA dari 6
// identitas yang TIDAK pakai `RoundedCornerShape(Radius.x)` seragam (1 argumen, 4 sudut sama) —
// mekanisme baru: `RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)` ASIMETRIS per
// sudut, ditarik LANGSUNG dari arah `Brush.linearGradient()` di `auroraGlow()` (TactileDepth.kt):
// tanpa parameter `start`/`end` eksplisit, Compose menggambar linear gradient itu diagonal dari
// pojok kiri-atas ke kanan-bawah kanvas (topStart -> bottomEnd) — jadi 2 sudut YANG SEARAH
// diagonal itu (`topStart` & `bottomEnd`) dapat radius LEBIH BESAR (menekankan arah alirnya),
// sementara 2 sudut yang TEGAK LURUS arah alir (`topEnd` & `bottomStart`) dapat radius LEBIH
// KECIL — setiap panel/card/sheet berbentuk `Shapes` di app ini ikut "condong" ke arah yang sama
// persis dengan ambient wash yang mengalir di baliknya, bukan sekadar rounded rect generik.
// SENGAJA TIDAK ikut lomba jadi radius PALING besar dari 6 identitas (LiquidGlass di atas tetap
// pemegang radius seragam terbesar, 34dp/`liquidLg`) — nilai "besar" Aurora di sudut diagonalnya
// SAMA PERSIS dgn `liquidLg`/`xxxl`/`xl` LiquidGlass di tiap tier (0 token baru ditambah ke
// `Radius` di `Spacing.kt`), keunikannya murni dari ASIMETRI-nya, bukan dari mengejar rekor angka
// baru — konsisten dgn semangat Batch 306 ("100% ide sendiri, tanpa contek gaya apapun") yang
// sama diterapkan ke `AuroraColors`/`AuroraTypography`, sekarang menuntaskan sisi shape.
// CATATAN RISIKO: ini pola shape PERTAMA di seluruh project yang non-seragam per sudut — 5
// identitas lain semuanya 4-sudut sama. Type-compatible penuh dgn M3 `Shapes`/`CornerBasedShape`
// (0 API baru, 0 call site di luar `Theme.kt` perlu berubah, sama seperti giliran Aurora
// sebelumnya), TAPI belum pernah diverifikasi visual di komponen nyata (Card/Sheet/dialog) — WAJIB
// dicek device sungguhan lebih hati-hati dari batch shape sebelumnya, krn ini genuinely mekanisme
// baru, bukan cuma tuning angka radius seragam yang sudah terbukti aman di 5 identitas lain.
val AuroraShapes = Shapes(
    small = RoundedCornerShape(
        topStart = Radius.xl,      // 18dp — searah gradient masuk (kiri-atas)
        topEnd = Radius.sm,        // 10dp — tegak lurus arah alir
        bottomEnd = Radius.xl,     // 18dp — searah gradient keluar (kanan-bawah)
        bottomStart = Radius.sm    // 10dp — tegak lurus arah alir
    ),
    medium = RoundedCornerShape(
        topStart = Radius.xxxl,    // 24dp
        topEnd = Radius.md,        // 12dp
        bottomEnd = Radius.xxxl,   // 24dp
        bottomStart = Radius.md    // 12dp
    ),
    large = RoundedCornerShape(
        topStart = Radius.liquidLg, // 34dp — sama persis puncak radius LiquidGlass, TIDAK melebihi
        topEnd = Radius.lg,         // 16dp
        bottomEnd = Radius.liquidLg,// 34dp
        bottomStart = Radius.lg     // 16dp
    )
)

// Batch 656 — SPACE "ORBIT": asimetri CERMIN Aurora (Aurora besar di topStart/bottomEnd; Space besar di
// topEnd/bottomStart) dan lebih dramatis: sudut besar 22/30/42dp vs pasangan kecil 8/10/14dp -> panel terbaca
// sebagai bulan sabit/jalur orbit yang menyapu diagonal. Murni RoundedCornerShape (API yang sudah terbukti compile
// di AuroraShapes; Compose otomatis menskala radius bila jumlah sudut melebihi sisi elemen, jadi aman utk
// elemen pendek). Radius 42dp = pertama melewati rekor liquidLg 34dp, sengaja: itu "megah"-nya tema ini.
private val SpaceOrbitSmall = 22.dp
private val SpaceOrbitMedium = 30.dp
private val SpaceOrbitLarge = 42.dp
val SpaceShapes = Shapes(
    small = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = SpaceOrbitSmall,
        bottomEnd = 8.dp,
        bottomStart = SpaceOrbitSmall
    ),
    medium = RoundedCornerShape(
        topStart = Radius.sm,
        topEnd = SpaceOrbitMedium,
        bottomEnd = Radius.sm,
        bottomStart = SpaceOrbitMedium
    ),
    large = RoundedCornerShape(
        topStart = 14.dp,
        topEnd = SpaceOrbitLarge,
        bottomEnd = 14.dp,
        bottomStart = SpaceOrbitLarge
    )
)

// Batch 758 — ULTRAMARINE "UNDAK": satu-satunya identitas dengan sudut POTONG (chamfer, `CutCornerShape`), bukan sudut bulat:
// dua sudut berhadapan (kiri-atas + kanan-bawah, searah cahaya relief) dipotong 45 derajat, dua sudut lain TETAP siku — panel
// terbaca seperti ubin/undakan batu bersudut, bukan gelembung. Garis potong = bahasa bentuk yang sama dengan cincin segi-delapan
// pada gambar latar sumur. Ukuran dari konstanta bersama (UltramarineWell.kt) supaya relief per panel mengikuti bentuk ini.
// `CutCornerShape` = `CornerBasedShape` -> cocok dgn `Shapes()` M3 tanpa API baru; mesin kedalaman (`neu*`) memakai
// `createOutline()` generik sehingga outline `Generic` ditangani.
val UltramarineShapes = Shapes(
    extraSmall = CutCornerShape(topStart = UltramarineCutXs, topEnd = 0.dp, bottomEnd = UltramarineCutXs, bottomStart = 0.dp),
    small = CutCornerShape(topStart = UltramarineCutSm, topEnd = 0.dp, bottomEnd = UltramarineCutSm, bottomStart = 0.dp),
    medium = CutCornerShape(topStart = UltramarineCutMd, topEnd = 0.dp, bottomEnd = UltramarineCutMd, bottomStart = 0.dp),
    large = CutCornerShape(topStart = UltramarineCutLg, topEnd = 0.dp, bottomEnd = UltramarineCutLg, bottomStart = 0.dp),
    extraLarge = CutCornerShape(topStart = UltramarineCutXl, topEnd = 0.dp, bottomEnd = UltramarineCutXl, bottomStart = 0.dp)
)

// Batch 61 — mode resolution is now completely identity-agnostic (used to take an AppTheme and
// hardcode TACTILE/SKEU_DARK_LITE to always-true). Every identity honors SYSTEM/LIGHT/DARK the
// same way; an identity's own light/dark visual DIFFERENCE lives entirely in colorsFor() below.
@Composable
fun resolveIsDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

// Batch 54/57 dedup helpers — Batch 61: comparison switched from `background` (which now differs
// between an identity's own light/dark expression, so it could never match both) to `primary`
// (the one role every identity's light/dark pair deliberately SHARES — see TactileDarkColors/
// TactileLightColors & SkeuDarkColors/SkeuLightColors comments above), so these helpers now
// correctly report true for their identity regardless of which mode is active.
@Composable
fun isTactileTheme(): Boolean {
    // Batch 752 — aksen terang terpisah (kontras teks 4,5:1): kedua nilai = identitas Tactile (pola `isSkeuTheme`).
    val primary = MaterialTheme.colorScheme.primary
    return primary == TactileAccent || primary == TactileAccentLight
}

@Composable
fun isSkeuTheme(): Boolean {
    // Batch 563 — burgundy punya 2 nilai (gelap/terang), keduanya identitas Neumorphism.
    val primary = MaterialTheme.colorScheme.primary
    return primary == SkeuAccent || primary == SkeuAccentLight
}

@Composable
fun isCalmRetroTheme(): Boolean = MaterialTheme.colorScheme.primary == CalmRetroAccent

// Batch 281 — Liquid Glass fase 3 dimulai: helper ke-4 pola identik 3 di atas, dibutuhkan
// komponen (BlurUtils.kt duluan; call site UI lain menyusul) buat cabang khusus identitas ini,
// sama seperti Tactile/Skeu/Calm Retro dulu.
@Composable
fun isLiquidGlassTheme(): Boolean {
    // Batch 752 — sama alasan `isTactileTheme`: mode terang memakai `LiquidGlassAccentLight`.
    val primary = MaterialTheme.colorScheme.primary
    return primary == LiquidGlassAccent || primary == LiquidGlassAccentLight
}

// Batch 308 — Aurora fase 3/N, helper ke-5 pola identik 4 di atas (Tactile/Skeu/CalmRetro/
// LiquidGlass). Dipakai pertama kali di `MainActivity.kt` (wiring `auroraGlow()` ke root
// Surface) — call site UI lain yang butuh cabang khusus identitas ini menyusul nanti kalau ada.
@Composable
fun isAuroraTheme(): Boolean = MaterialTheme.colorScheme.primary == AuroraAccent

// Batch 656 — helper ke-6 (pola identik 5 di atas): dipakai MainActivity (Scaffold transparan agar latar kosmos terlihat)
// dan BlurUtils.kt (rim panel).
@Composable
fun isSpaceTheme(): Boolean = MaterialTheme.colorScheme.primary == SpaceAccent

// Batch 758 — helper ke-7 (pola identik): dipakai MainActivity (Scaffold transparan agar gambar latar terlihat) dan
// BlurUtils.kt (rim + relief undak per panel). Batch 760 — mode gelap punya aksen sendiri (`UltramarineDarkAccent`): kedua nilai
// = identitas Klein (pola `isTactileTheme`/`isSkeuTheme`).
@Composable
fun isUltramarineTheme(): Boolean {
    val primary = MaterialTheme.colorScheme.primary
    return primary == UltramarineAccent || primary == UltramarineDarkAccent
}

fun colorsFor(identity: ThemeIdentity, isDark: Boolean) = when (identity) {
    ThemeIdentity.TACTILE -> if (isDark) TactileDarkColors else TactileLightColors
    ThemeIdentity.SKEU_DARK_LITE -> if (isDark) SkeuDarkColors else SkeuLightColors
    ThemeIdentity.APPLE -> if (isDark) AppleDarkColors else AppleLightColors
    // isDark sengaja diabaikan — Calm Retro terkunci gelap permanen (instruksi eksplisit user),
    // beda dari Tactile/Skeu yang otonom di kedua mode.
    ThemeIdentity.CALM_RETRO -> CalmRetroColors
    // Batch 279/280 — Liquid Glass otonom di kedua mode (pola sama Apple/Tactile/Skeu).
    ThemeIdentity.LIQUID_GLASS -> if (isDark) LiquidGlassDarkColors else LiquidGlassLightColors
    // Batch 307 — isDark sengaja diabaikan, sama alasan CALM_RETRO di atas: Aurora terkunci
    // gelap permanen (dikonfirmasi user sebelum Batch 306).
    ThemeIdentity.AURORA -> AuroraColors
    // Batch 656 — Space terkunci gelap permanen (isDark diabaikan, sama alasan CALM_RETRO/AURORA).
    ThemeIdentity.SPACE -> SpaceColors
    // Batch 760 — Klein Brutalist otonom di kedua mode (Batch 759 terkunci terang; kini gelap = paket Klein v3 Dark Mode).
    ThemeIdentity.ULTRAMARINE -> if (isDark) UltramarineDarkColors else UltramarineColors
    ThemeIdentity.SYNTHWAVE -> SynthwaveColors
}

@Composable
fun AudioPlayerTheme(
    identity: ThemeIdentity = ThemeIdentity.APPLE,
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    // Batch 760 — Klein Brutalist mengikuti toggle Mode (Batch 759 sempat memaksa terang): tanpa pengecualian di bawah.
    // Batch 656 — Space terkunci gelap: sinyal LocalIsDarkTheme (mesin kedalaman neu*/frostedGlass) WAJIB gelap walau
    // sistem sedang mode terang, kalau tidak panel memakai token terang di atas skema warna gelap. Identitas lain TIDAK diubah.
    val modeIsDark = resolveIsDark(mode)
    val isDark = modeIsDark || identity == ThemeIdentity.SPACE || identity == ThemeIdentity.SYNTHWAVE
    // Batch 61 — provides the mode signal to every descendant (tactileEmboss()/skeuEmboss()/
    // frostedGlass()) so their light/dark token branching stays centralized instead of each call
    // site re-deriving it.
    // Batch 581 — User: "hilangkan atau balikkan seluruh effect bounce ke setelan default karena
    // terasa stuttering dan buggy". Provider `LocalOverscrollFactory provides IosOverscrollFactory`
    // (Batch 364, rubber-band overscroll ala iOS) DICABUT -> semua LazyColumn/LazyRow/verticalScroll/
    // horizontalScroll kembali ke overscroll bawaan platform. `IosOverscrollFactory` (IosScrollPhysics.kt)
    // sengaja TIDAK dihapus (tak terpakai); fling `rememberIosFlingBehavior` TIDAK disentuh.
    // Batch 511 — LocalHapticFeedback diganti implementasi terpusat (lihat AppHaptics.kt): satu baris
    // ini menguatkan SEMUA 75 titik haptic di app tanpa menyentuh call site-nya satu-satu (pola
    // sama CompositionLocal lain di blok ini). Jenis haptic selain LongPress/TextHandleMove tetap
    // diteruskan ke implementasi bawaan Compose.
    // Batch 724 — User: "tampilan aplikasi serba jumbo. gak kelihatan minimalis!!". Log v723: fontScale
    // sistem 1.15 membesarkan semua teks 15% di atas desain. `LocalDensity` di sini = SATU titik skala UI
    // global (kepadatan x0.90, font sistem dibatasi 1.0; angka & alasan di `UiScale.kt`) — berlaku untuk semua
    // layar/sheet/dialog di bawah tema, tanpa menyentuh call site. Dihitung dari density ASLI (di luar override),
    // di-`remember` supaya instans Density stabil antar-rekomposisi.
    val systemDensity = LocalDensity.current
    val uiDensity = remember(systemDensity.density, systemDensity.fontScale) {
        Density(
            density = UiScale.density(systemDensity.density),
            fontScale = UiScale.fontScale(systemDensity.fontScale)
        )
    }
    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalHapticFeedback provides rememberStrongHapticFeedback(),
        LocalDensity provides uiDensity,
    ) {
        MaterialTheme(
            colorScheme = colorsFor(identity, isDark),
            // Batch 57 — Skeu awalnya reuse AppleTypography (no separate type-scale spec supplied
            // for this theme; skeuomorphic identity here is carried by color/shape/bevel, not
            // custom type). Batch 279/280 — LIQUID_GLASS dapat typography sendiri
            // (LiquidGlassTypography, fase 1), bukan reuse Apple — beda dari Skeu, tipografi
            // justru salah satu dari 2 pembeda utama identitas ini (§3b Opsi B: "shape+typography").
            // Batch 302 — CALM_RETRO menyusul dapat typography sendiri (CalmRetroTypography),
            // membalik keputusan reuse-Apple Batch 130 atas instruksi eksplisit user
            // ("perkuat typography khusus tema Calm Retro, murni 100%") — menuntaskan pemurnian
            // identitas itu ke ranah typography (color/shape sudah murni sejak Batch 130).
            // Batch 305 — SKEU_DARK_LITE menyusul terakhir dapat typography sendiri
            // (SkeuTypography) atas instruksi eksplisit user ("sempurnakan typography Neumorphism
            // 100% murni, tuntas!!") — menutup reuse-Apple TERAKHIR dari 5 identitas saat itu;
            // sesudah batch itu ke-5 identitas semuanya punya Typography() murni sendiri.
            // Batch 309 — AURORA menyusul dapat shape sendiri (AuroraShapes) atas instruksi
            // eksplisit user ("sempurnakan shape murni-nya") — menutup 3/3 pemurnian identitas
            // ini (color Batch 307, typography Batch 308, shape batch ini). `else -> AppleShapes`
            // di bawah sekarang murni APPLE saja (satu-satunya identitas tanpa cabang eksplisit).
            typography = when (identity) {
                ThemeIdentity.TACTILE -> TactileTypography
                ThemeIdentity.SKEU_DARK_LITE -> if (isDark) QuietLuxuryTypography else SkeuTypography
                ThemeIdentity.LIQUID_GLASS -> LiquidGlassTypography
                ThemeIdentity.CALM_RETRO -> CalmRetroTypography
                ThemeIdentity.AURORA -> AuroraTypography
                ThemeIdentity.SPACE -> SpaceTypography
                ThemeIdentity.SYNTHWAVE -> SynthwaveTypography
                else -> AppleTypography
            },
            shapes = when (identity) {
                ThemeIdentity.TACTILE -> TactileShapes
                ThemeIdentity.SKEU_DARK_LITE -> if (isDark) QuietLuxuryShapes else SkeuDarkShapes
                ThemeIdentity.CALM_RETRO -> CalmRetroShapes
                ThemeIdentity.LIQUID_GLASS -> LiquidGlassShapes
                ThemeIdentity.AURORA -> AuroraShapes
                ThemeIdentity.SPACE -> SpaceShapes
                ThemeIdentity.ULTRAMARINE -> UltramarineShapes
                ThemeIdentity.SYNTHWAVE -> SynthwaveShapes
                else -> AppleShapes
            },
            content = {
                // Batch 560 — "refactor total ripple ke effect depth": di DALAM MaterialTheme
                // (MaterialTheme sendiri menyuntik ripple ke LocalIndication untuk content-nya, jadi
                // override di luar tertimpa). `LocalIndication` = `NeuDepthIndication` utk semua
                // clickable/selectable/Surface(onClick); `LocalRippleConfiguration = null` mematikan
                // ripple M3 yang di-hardcode (IconButton dst). Tab bawah tetap `indication = null`.
                // Batch 763 — identitas Klein: `BrutalPressIndication` (tinta Klein + dinding cekung) menggantikan redaman lembut.
                CompositionLocalProvider(
                    LocalIndication provides (
                        if (identity == ThemeIdentity.ULTRAMARINE) BrutalPressIndication.of(isDark) else NeuDepthIndication
                    ),
                    LocalRippleConfiguration provides null,
                    content = content
                )
            }
        )
    }
}
