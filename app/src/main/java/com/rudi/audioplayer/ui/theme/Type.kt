package com.rudi.audioplayer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Emulates the SF Pro feel (bold weight, tight tracking, clear size jumps
// between hierarchy levels) using the system sans-serif — SF Pro itself is
// Apple's proprietary font and isn't licensed for use outside Apple platforms,
// so this is a deliberate look-alike, not a bundled copy of the real thing.
val AppleTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 35.6.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 25.5.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.4.sp,
        letterSpacing = (-0.1).sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    )
)

// Tactile (Skeuomorphism-lite) typography — Batch 49. The spec (compose-skeuomorphism-lite.md)
// doesn't prescribe a typeface; sans-serif kept throughout (no separate serif/sans split like
// the old Matte identity) since the tactile identity here comes from the surfaces themselves
// (bevel/gradient/press), not from lettering — titles just go bolder than Apple's for a
// "machined label" read.
val TactileTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 35.6.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 25.5.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.4.sp,
        letterSpacing = (-0.1).sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    )
)

// Batch 279 — ROADMAP_LIQUID_GLASS_REDESIGN.md §5 fase 1, §3b Opsi B ("Liquid Glass LOOK":
// shape+typography murni, TANPA blur asli/minSdk bump). CONVX-terinspirasi "tipografi lebih
// ringan" — dikontraskan sengaja terhadap AppleTypography di atas: weight 1 tingkat lebih
// RINGAN di tiap slot judul (Bold->SemiBold, SemiBold->Medium) sesuai riset roadmap (README
// CONVX: "clean+minimalis", motion & permukaan yang jadi ciri khas, bukan huruf tebal), dan
// letterSpacing dibuka positif/mendekati 0 (bukan negatif rapat ala Apple) untuk kesan lapang.
// fontSize/lineHeight SENGAJA dipertahankan sama seperti AppleTypography — perubahan hierarki
// ukuran teks itu risiko layout terpisah (reflow/wrap beda), di luar scope fase 1 ("token
// murni, belum diterapkan ke komponen mana pun"). Purely ADDITIF — belum dipakai di Theme.kt
// manapun sampai `LiquidGlassShapes`+dispatch identitas baru ditambahkan (fase 2).
// Batch 298 — perkuat typography Liquid Glass, dipasangkan sengaja dengan blurRadius yang
// dinaikkan di BlurUtils.kt (blur lebih kuat = backdrop lebih "ramai", header/label butuh
// kontras lebih tinggi biar tetap kebaca di atasnya — bukan 2 perubahan lepas-lepas).
// 2 kelompok perubahan dari baseline Batch 279:
// 1) BOBOT: titleLarge/titleMedium/labelSmall naik 1 tingkat (SemiBold->Bold, Medium->SemiBold,
//    Medium->SemiBold) — ukuran & letterSpacing TIDAK disentuh (tetap sengaja terbuka/0, bukan
//    rapat ala Apple, sesuai identitas asli), murni bobot yang naik.
// 2) SLOT BARU: headlineSmall/titleSmall/bodyLarge/labelLarge/labelMedium — 5 slot M3 yang
//    dipakai luas di app (StatsDashboardScreen, LibraryScreen, SettingsScreen, LyricsView/Sheet,
//    SmartPlaylistScreen dkk — grep MaterialTheme.typography) tapi belum pernah didefinisikan di
//    sini, jadi diam-diam jatuh ke Typography() default Material3 (Roboto) tiap Liquid Glass
//    aktif — 1 satu-satunya identitas dari 5 yang punya lubang ini. Nilai baru mengikuti pola
//    ukuran "app selalu +-beberapa sp di atas default M3" yang sudah ada di slot lama (bukan
//    angka M3 mentah), dan mengikuti aturan tier bobot yang sama: slot berperan header/label
//    (headlineSmall/titleSmall/labelLarge) ikut naik ke SemiBold/Bold, slot berperan teks baca
//    (bodyLarge) tetap Normal seperti bodyMedium/bodySmall di sebelahnya — SENGAJA tidak semua
//    teks ditebalkan, kontras datang dari header vs body, bukan dari blanket bold.
val LiquidGlassTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 35.6.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 25.5.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.4.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.3.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    )
)

// Batch 302 — permintaan user langsung "perkuat typography khusus tema Calm Retro, murni
// 100%". Menutup celah yang SENGAJA dibiarkan terbuka di Batch 130 ("pemurnian" Calm Retro):
// waktu itu tertiary/error/shape sudah dilepas dari token pinjaman identitas lain
// (CalmRetroShapes dibuat sendiri), TAPI typography SENGAJA dibiarkan tetap reuse
// AppleTypography ("spec tidak beri spesifikasi tipografi... bukan kebocoran identitas, beda
// kasus dari tertiary/error/shape"). Keputusan itu sekarang dibalik atas instruksi eksplisit
// user — giliran typography ikut murni jadi token milik sendiri, bukan pinjaman, menuntaskan
// pemurnian Calm Retro 5/5 (color+tertiary+error+shape+typography).
//
// fontFamily tetap FontFamily.Default (sans) di 5 slot ini — larangan eksplisit spec §4 (Batch
// 133: "FontFamily.Monospace HANYA di 2 Text durasi/waktu Now Playing... SENGAJA tidak disentuh
// ke judul/lirik") masih berlaku dan TIDAK dilonggarkan batch ini. "Murni" di sini berarti
// WEIGHT+LETTERSPACING+LINEHEIGHT jadi kurva sendiri, bukan migrasi seluruh scale ke monospace
// (itu akan membalik keputusan sadar yang sudah didokumentasikan, bukan "penguatan").
//
// Pembeda dari 3 identitas lain (bukan angka acak):
// - vs AppleTypography: letterSpacing dibalik dari NEGATIF/rapat ala iOS modern jadi POSITIF/
//   terbuka (+0.15sp s/d +1.2sp tiap slot) — mengesankan jarak antar-huruf mesin ketik/label
//   cetak vintage, sejalan visual CRT-scanline+chromatic-aberration identitas ini.
// - vs TactileTypography (ExtraBold/Bold, "machined label" fisik/embossed): Calm Retro TIDAK
//   ikut naik ke tier itu — identitas ini flat/opaque by design (Batch 130), bukan fisik, jadi
//   weight ditahan di tier Bold/SemiBold yang sama seperti Apple; pembeda murni dari spacing +
//   lineHeight, bukan dari menaikkan weight lebih jauh.
// - labelSmall (dipakai luas sbg kicker/eyebrow app-wide — "BERANDA"/"SEDANG DIPUTAR" dkk) dapat
//   lompatan tracking PALING besar (0.6sp->1.2sp, dua kali lipat) — kicker bertracking lebar
//   adalah ciri khas label cetak/prangko vintage, titik paling terasa "retro" dari 5 slot ini.
// - lineHeight tiap slot dilonggarkan sedikit dari padanan Apple (bukan dipadatkan) — "calm"
//   secara harfiah berarti ruang napas antar-baris lebih lega, konsisten nama identitasnya.
val CalmRetroTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.4.sp,
        letterSpacing = 0.3.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 26.5.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.5.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.3.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.4.sp,
        letterSpacing = 1.2.sp
    )
)

// Batch 305 — permintaan user langsung "sempurnakan typography Neumorphism 100% murni,
// tuntas!!". Menutup gap TERAKHIR yang tersisa dari pola "pemurnian typography per-identitas"
// (Batch 298 Liquid Glass, Batch 302 Calm Retro): sejak Batch 57, SKEU_DARK_LITE ("Neumorphism"
// sejak Batch 79) masih 100% reuse AppleTypography lewat cabang `else` di dispatcher Theme.kt —
// alasan awalnya eksplisit "no separate type-scale spec supplied for this theme". Batch 302
// sengaja TIDAK menyentuh Skeu krn user waktu itu cuma minta Calm Retro. Sekarang giliran Skeu:
// dari 5 identitas, ini yang terakhir masih pinjam Apple — sesudah batch ini, ke-5 identitas
// (Apple/Tactile/Skeu/CalmRetro/LiquidGlass) semuanya punya Typography() murni sendiri.
//
// Sama seperti Batch 302, ini murni 5 slot yang SUDAH terdefinisi lewat reuse Apple
// (titleLarge/titleMedium/bodyMedium/bodySmall/labelSmall) — mengganti isinya, bukan menambal
// lubang slot M3 baru (beda kasus dari Liquid Glass Batch 298).
//
// 3 sumbu pembeda, masing-masing ditarik LANGSUNG dari mekanisme skeuEmboss() (TactileDepth.kt)
// dan spec identitas ini sendiri (Batch 79), bukan angka acak:
// 1. WEIGHT satu tingkat lebih RINGAN dari Apple di tiap slot berjenjang (Bold->SemiBold,
//    SemiBold->Medium) — kebalikan Tactile (naik ke ExtraBold/Bold, "machined label" fisik
//    ditempa keras). Filosofi skeuEmboss(): panel "dipahat dari material yang sama dengan
//    kanvas", 0 border/0 grain, kedalaman MURNI dari dual soft-shadow — bukan dari kontras
//    tinta tebal. Huruf berat/tebal akan terbaca seperti cetakan tinta di ATAS permukaan
//    (metafora Apple/Tactile/CalmRetro/LiquidGlass), bertentangan dengan "molded", bukan
//    "printed", yang jadi identitas visual Skeu. Satu-satunya dari 5 identitas yang LEBIH
//    RINGAN dari baseline Apple (4 lainnya β Bold/SemiBold sama seperti Apple, atau lebih berat
//    khusus Tactile) — sumbu berat jadi milik eksklusif Skeu, tidak tumpang tindih Tactile.
// 2. letterSpacing DATAR 0.sp di SEMUA 5 slot — TIDAK ada dorongan gaya tracking sama sekali,
//    beda dari 4 identitas lain yang semua punya arah tracking (Apple negatif/rapat, Tactile
//    0 tapi lewat weight, CalmRetro positif/lebar ala label cetak vintage, LiquidGlass
//    positif/terbuka ala CONVX). ini perpanjangan LANGSUNG dari ciri khas paling literal
//    identitas ini: "0 border, 0 tekstur grain — kedalaman murni dari bayangan" (README/Batch
//    79) — kalau permukaan sengaja dilucuti dari SEMUA gaya selain bayangan, huruf ikut
//    dilucuti dari gaya tracking; definisi datang murni dari skeuEmboss() di sekitarnya (mis.
//    swatch tema, kartu panel), bukan dari bentuk hurufnya sendiri.
// 3. lineHeight PALING LONGGAR dari 5 identitas (lebih dari CalmRetro yang sudah dilonggarkan
//    dari Apple) — mencerminkan panel Skeu yang lembut/empuk, tanpa sudut/border tegas; teks
//    ikut "bernapas" di ruang lebih lega, selaras kesan dipahat dari bantalan material lunak,
//    bukan dicetak rapat di atas permukaan keras.
//
// fontFamily TETAP FontFamily.Default (sans) di kelima slot — TIDAK dialihkan ke Monospace,
// larangan eksplisit Batch 133 §4 (Monospace HANYA 2 Text durasi/waktu Now Playing, di luar
// sistem Typography M3) tetap berlaku sama seperti Batch 302 tidak melonggarkannya utk Calm
// Retro. fontSize/fontFamily dipertahankan identik ke 4 identitas lain — perubahan ukuran teks
// beresiko reflow/wrap layout terpisah, di luar scope permintaan "typography", sama seperti
// batasan yang sudah dipatuhi Batch 279/298/302.
val SkeuTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 37.2.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 27.2.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.2.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    )
)

// Batch 308 — Aurora fase 3/N, permintaan user eksplisit ("sempurnakan juga typography-nya",
// bersamaan dgn wiring auroraGlow() ke MainActivity.kt). Sebelum batch ini Aurora jatuh ke
// `else -> AppleTypography` (bootstrap sementara, pola sama 5 identitas lain sebelum dimurnikan
// masing-masing — LiquidGlass Batch 298, CalmRetro Batch 302, Skeu Batch 305 di atas).
//
// Aurora menempati sumbu WEIGHT paling ekstrem dari 6 identitas — bukan sekadar "1 tingkat lebih
// ringan dari Apple" seperti SkeuTypography di atas (titleLarge masih SemiBold, tetap di tier
// Bold-keluarga), tapi turun 1 tingkat LEBIH JAUH ke Light/Normal: titleLarge=Light,
// titleMedium=Normal — 0 slot di seluruh scale ini menyentuh tier Bold/SemiBold/ExtraBold, satu-
// satunya dari 6 identitas dengan sifat itu. 3 sumbu pembeda, ditarik LANGSUNG dari mekanisme
// `auroraGlow()` (TactileDepth.kt, Batch 306) & spec identitas ini sendiri, bukan angka acak:
// 1. WEIGHT — aurora borealis bukan material fisik yang "dicetak" (Apple/CalmRetro), "ditempa"
//    (Tactile), atau "dipahat lembut dari bantalan" (Skeu) — dia gas terionisasi tanpa bentuk
//    padat, jadi huruf dilucuti ke tier PALING ringan yang ada di scale ini. labelSmall tetap
//    Medium (bukan ikut turun ke Normal) — kicker (mis. "BERANDA"/"SEDANG DIPUTAR") tetap butuh
//    sedikit bobot supaya kebaca di atas AuroraSurfaceVariant gelap, tapi masih di bawah
//    SemiBold yang dipakai 5 identitas lain di slot yang sama.
// 2. LETTER SPACING — arah POSITIF/terbuka di semua 5 slot (arah sama dgn CalmRetro/LiquidGlass,
//    ALASAN beda): bukan tracking label cetak vintage (CalmRetro) atau kelapangan ala CONVX
//    (LiquidGlass), tapi meniru cahaya yang berdifusi/menyebar keluar dari sumbernya. labelSmall
//    dapat lompatan PALING lebar dari 6 identitas (1.4sp, melewati rekor CalmRetro 1.2sp) —
//    kicker adalah slot yang paling sering berdiri sendiri di atas ambient wash `auroraGlow()`,
//    makin lebar diffusion-nya makin terasa "menyala", bukan cuma berlabel.
// 3. LINE HEIGHT — dilonggarkan dari baseline Apple (arah sama CalmRetro/Skeu), ALASAN beda:
//    bukan "ruang napas" (CalmRetro) atau "material lunak" (Skeu), tapi ruang vertikal supaya
//    animasi `auroraGlow()` yang "mengalir pelan" (20 detik/arah, TactileDepth.kt) tidak terasa
//    terpotong-potong oleh baris teks yang berdempetan.
//
// fontSize/fontFamily TETAP identik ke 5 identitas lain (28/17/15/13/11sp, FontFamily.Default) —
// larangan Monospace-hanya-2-slot-durasi (Batch 133 §4) tetap berlaku, dan perubahan fontSize
// beresiko reflow layout di luar scope permintaan "typography" (batasan sama yg dipatuhi Batch
// 279/298/302/305 di atas).
val AuroraTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Light,
        fontSize = 28.sp,
        lineHeight = 37.6.sp,
        letterSpacing = 0.8.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.6.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.8.sp,
        letterSpacing = 0.4.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.6.sp,
        letterSpacing = 0.35.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 17.2.sp,
        letterSpacing = 1.4.sp
    )
)

// Batch 656 -- SPACE, tipografi "kontrol misi": Medium (bukan Light ala Aurora, bukan Bold/SemiBold ala
// 4 identitas lain) di titleLarge/titleMedium dgn tracking terbuka (1.2sp/0.9sp), body Normal agak longgar,
// dan labelSmall SemiBold dgn tracking PALING lebar dari 7 identitas (2.0sp, melewati rekor Aurora 1.4sp) --
// kicker (mis. "LIBRARY") terbaca seperti label panel instrumen. fontSize/fontFamily TETAP 28/17/15/13/11sp +
// FontFamily.Default (larangan Monospace-hanya-durasi Batch 133 §4; ubah fontSize = risiko reflow layout).
val SpaceTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 38.sp,
        letterSpacing = 1.2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.9.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.5.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.45.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        letterSpacing = 2.0.sp
    )
)

// Batch 866 — Quiet Luxury (mode gelap): judul serif editorial bawaan sistem, label berjarak lebar. Ukuran tetap
// mengikuti SkeuTypography agar tata letak tak bergeser.
private val QuietBase = Typography()

val QuietLuxuryTypography = SkeuTypography.copy(
    displaySmall = QuietBase.displaySmall.copy(fontFamily = FontFamily.Serif, letterSpacing = 0.5.sp),
    headlineLarge = QuietBase.headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = QuietBase.headlineMedium.copy(fontFamily = FontFamily.Serif, letterSpacing = 0.4.sp),
    headlineSmall = QuietBase.headlineSmall.copy(fontFamily = FontFamily.Serif, letterSpacing = 0.4.sp),
    titleLarge = SkeuTypography.titleLarge.copy(fontFamily = FontFamily.Serif, letterSpacing = 0.25.sp),
    titleMedium = SkeuTypography.titleMedium.copy(letterSpacing = 0.3.sp),
    labelLarge = SkeuTypography.labelLarge.copy(letterSpacing = 1.2.sp),
    labelSmall = SkeuTypography.labelSmall.copy(letterSpacing = 1.4.sp)
)
