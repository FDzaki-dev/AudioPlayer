package com.rudi.audioplayer.ui.theme

import androidx.compose.ui.graphics.Color

// Apple Music-inspired system palette — true black/white extremes are
// deliberate here (unlike the old boutique palette), matching iOS/Apple
// Music's own OLED-friendly, high-legibility dark mode and crisp light mode.

// Dark mode — mirrors iOS system colors (systemBackground / systemGray6/5 dark)
val AppleDarkBackground = Color(0xFF000000)
val AppleDarkSurface = Color(0xFF1C1C1E)
val AppleDarkSurfaceVariant = Color(0xFF2C2C2E)
val AppleDarkText = Color(0xFFFFFFFF)
val AppleDarkSecondaryText = Color(0xFFB0B0B5)

// Light mode — mirrors iOS system colors (systemBackground / systemGray6/5 light)
val AppleLightBackground = Color(0xFFFFFFFF)
val AppleLightSurface = Color(0xFFF2F2F7)
val AppleLightSurfaceVariant = Color(0xFFE5E5EA)
val AppleLightText = Color(0xFF000000)
val AppleLightSecondaryText = Color(0xFF636366)

// Signature accent — a refined deep blue accent for a calmer, premium interface.
// Used for chrome (buttons, active states); the Now Playing screen itself still
// prefers a per-song accent extracted from the album art, the same way a modern
// music player can tint itself from the artwork.
val AppleAccent = Color(0xFF4F7CFF)

// Batch 752 — aksen MODE TERANG (pola `SkeuAccentLight`): `AppleAccent` di atas kanvas/permukaan terang hanya 3,33-3,71:1 (teks kecil
// butuh 4,5:1, WCAG 1.4.3) dan putih di atasnya 3,71:1. Rona/saturasi sama, nilai (HSV) diturunkan 1,00 -> 0,77: 4,61-5,78:1 pada
// kanvas/permukaan/permukaan-varian terang dan 5,78:1 untuk teks putih. Mode gelap TIDAK berubah.
val AppleAccentLight = Color(0xFF3D5FC4)

// Success/match indicator — iOS system green, one per mode so it stays legible
// against both extremes. Used for positive-confirmation states (e.g. signature
// verification match) instead of a hardcoded color that wouldn't adapt.
val AppleDarkSuccess = Color(0xFF32D74B)
// Batch 744 — WCAG 1.4.3: iOS green 0xFF34C759 hanya 1,99:1 di atas permukaan terang (teks/ikon sukses nyaris tak terbaca);
// diganti hijau pekat 4,78:1 (permukaan) / 5,33:1 (kanvas). Mode gelap tak berubah.
val AppleLightSuccess = Color(0xFF1E7B34)
// Batch 744 — merah galat mode terang: iOS red 0xFFFF3B30 = 3,55:1 di kanvas putih/3,18:1 di permukaan (< 4,5:1 utk teks
// kecil seperti "PIN salah"). Nilai ini 5,87:1 / 5,26:1 / 4,68:1 (kanvas/permukaan/varian). Mode gelap tak berubah.
val AppleLightError = Color(0xFFCC0014)

// ============================================================================
// TACTILE — "Premium AMOLED Hybrid Glassmorphism + Subtle Midnight Blue +
// Micro-Skeuomorphism" — Batch 53: full repaint from the user-supplied
// compose-amoled-hybrid-glass-final.md spec, superseding Batch 52's literal flat
// Midnight Blue palette entirely (that spec is now explicitly listed as an
// anti-pattern by this one — §24: "a full Midnight Blue theme").
//
// Visual priority per spec §2 (heaviest → lightest): AMOLED foundation > frosted
// glass > Midnight Blue ambience > tactile depth > accent/glow. Every token below
// is named for the *role* it plays in that hierarchy, not for a literal color, so
// existing call sites (isTactile comparisons, tactileEmboss(), frostedGlass()) all
// keep working unmodified — only the values, and the two Theme.kt/BlurUtils.kt/
// TactileDepth.kt implementations that interpret them, change this batch.
// ============================================================================

// --- Level 0: AMOLED foundation (spec §3) ---------------------------------
// Near-black, not pure #000000, so glass layers stacked on top stay perceptible
// (spec §3 "Important"). TactileBackground is still the app's isTactile identity
// token (every isTactile check compares colorScheme.background against it).
val TactileBackground = Color(0xFF030508) // spec §3 AmoledBlack — root canvas
val AmoledSurface = Color(0xFF070A0F) // spec §3 AmoledSurface — secondary near-black reference

// --- Level 1-2: Hybrid glass surfaces (spec §5) ----------------------------
val TactileSurface = Color(0xFF0A0F16) // spec §5 GlassBase — Level 1 translucent glass (M3 `surface`)
val TactileSurfaceVariant = Color(0xFF101722) // spec §5 GlassElevated — Level 2 elevated frosted glass ("raised" stop)

// --- Level 3-4: Tactile control surfaces (spec §10-13) ---------------------
// Reserved for a future dedicated TactileButton/TactileSwitch/TactileSlider component set
// (spec §23's `ui/components/` hierarchy — not built yet, same gap noted every batch since
// Batch 52). Removed here (Batch 54 technical debt pass): TactileControl/TactileControlPressed/
// GlassPressed/GlassWhite/TactileMutedText had zero call sites (grep-confirmed) — unused design
// tokens rot silently, and their exact values will need re-deriving from whatever spec drives
// that future component batch anyway, so keeping unused placeholders here added no real value.
// Re-add when that component set is actually built.

// --- Typography (spec §16) --------------------------------------------------
val TactileText = Color(0xFFEAF0F8) // spec §16 TextPrimary
val TactileSecondaryText = Color(0xFFAAB5C4) // spec §16 TextSecondary

// --- Semantic status ---------------------------------------------------------
// Not given literally by the spec (glass/tactile system has no error/success
// tokens) — carried over unchanged from Batch 52, still legible against the new
// darker AMOLED-glass surfaces at normal text sizes.
val TactileError = Color(0xFFFF6B6B)
val TactileSuccess = Color(0xFF34D399)
// Batch 744 — pasangan mode TERANG untuk TactileError/TactileSuccess (token di atas dibuat utk kanvas AMOLED dan hanya
// 2,59:1 (galat) / 1,92:1 (sukses) di atas kaca terang). Merah 5,24:1 (kanvas) / 5,62:1 (permukaan); hijau 5,11:1 / 5,48:1.
val TactileLightError = Color(0xFFC62828)
val TactileLightSuccess = Color(0xFF047857)

// --- Midnight Blue — atmospheric layer ONLY (spec §6) -----------------------
// Never used as a base/background color directly (spec §6 "Incorrect use"). Only
// consumed as a low-alpha ingredient inside ambient gradients (MainActivity root
// backdrop) and focused/selected glass surfaces — never on cards, text, borders,
// navigation, or inactive components (spec §6 "must NOT dominate").
val MidnightBlue = Color(0xFF191970) // spec §6 literal
val MidnightBlueAmbientAlpha = 0.06f // spec §6 literal ambient-gradient alpha
// Batch 62 — user instruksi eksplisit: "radikal", "tanpa mengikuti batasan light/dark
// system" — ambient wash Midnight Blue (dulu Batch 61 digated hanya utk mode gelap,
// dianggap "trait mode" bukan "trait identitas") sekarang SENGAJA tampil di kedua mode.
// Alpha mode-terang dinaikkan jauh di atas versi gelap (0.06f) karena kontrasnya
// terbalik total: di atas AMOLED nyaris-hitam, wash biru tipis 6% sudah cukup terbaca;
// di atas kanvas nyaris-putih, alpha sekecil itu akan nyaris tak kelihatan sama sekali.
val MidnightBlueLightAmbientAlpha = 0.16f

// --- Accent system (spec §17) — restrained cool-blue, functional only -------
val TactileAccent = Color(0xFF6670FF) // spec §6/§17 MidnightBlueAccent == AccentBlue

// Batch 752 — aksen mode terang Tactile (3,33-3,94:1 -> 4,57-5,41:1; putih di atasnya 5,41:1); lihat `AppleAccentLight`.
val TactileAccentLight = Color(0xFF545DD3)

// --- Glass edge / highlight tokens (spec §5, §8) -----------------------------
// Never plain Color.White (spec §8 "Never use Color.White as a normal glass
// border") — the highlight must read as reflected light, not an outline.
val TactileHighlight = Color.White.copy(alpha = 0.065f) // spec §5 GlassHighlight
val TactileEdge = Color.White.copy(alpha = 0.035f) // spec §5 GlassBorder
val TactileShadow = Color.Black.copy(alpha = 0.70f) // spec §5 GlassShadow

// ============================================================================
// TACTILE — LIGHT VARIANT — Batch 61. User instruksi eksplisit: identitas
// light/dark tema custom "dicabut dan dipisahkan total" dari toggle mode —
// Tactile sekarang punya ekspresi terang sendiri, bukan cuma versi gelap yang
// dipaksa tampil terus. Konsepnya tetap "kaca" (spec asli §4/§5), hanya basisnya
// dibalik: kaca bening di atas kanvas nyaris-putih dingin (echo hue Midnight
// Blue lewat undertone biru samar di background), bukan kaca gelap di atas
// AMOLED. TactileAccent/TactileSuccess/TactileError TIDAK diduplikasi — accent
// yang sama sengaja tetap legible di kedua mode (itsendiri sudah divalidasi
// oleh perhitungan luminance onPrimary di Theme.kt).
// ============================================================================
val TactileLightBackground = Color(0xFFF5F7FB) // nyaris-putih, undertone biru dingin tipis
val TactileLightSurface = Color(0xFFFFFFFF)
val TactileLightSurfaceVariant = Color(0xFFE8ECF5)
val TactileLightText = Color(0xFF12141A)
val TactileLightSecondaryText = Color(0xFF5B6472)
// Catch-light & rim untuk kaca terang: highlight putih penuh (dipakai embossSurface()'s
// alpha-replace, bukan alpha bawaan token ini) + rim biru-gelap lembut sebagai stop kedua —
// pola sama seperti TactileHighlight->TactileEdge versi gelap, kontrasnya dibalik supaya tetap
// terbaca di atas kanvas terang (rim putih-di-atas-putih nyaris tak kelihatan).
// Batch 74 — fix: token ini sejak Batch 61 tidak pernah dikasih alpha (opaque penuh),
// berbeda dari SEMUA token Highlight/Edge lain di file ini (semua ber-alpha rendah).
// Dipakai LANGSUNG (bukan lewat .copy(alpha=...) override) sebagai stop gradient border
// di BlurUtils.kt's frostedGlass() — jadi border Tactile Light selama ini garis putih
// SOLID, persis "bright white border" yang komentar proyek sendiri bilang harus dihindari
// (lihat TactileDepth.kt baris ~102). Diberi alpha 0.55f: cukup terbaca sebagai catch-light
// di atas kanvas terang, tapi tidak lagi opaque.
val TactileLightHighlight = Color.White.copy(alpha = 0.55f)
val TactileLightEdge = Color(0xFF1B2436).copy(alpha = 0.06f)
val TactileLightShadow = Color(0xFF1B2436).copy(alpha = 0.18f)

// ============================================================================
// SKEUOMORPHISM 2.0 — HYPER-REALISM UI — Batch 73. Ganti total arah dari "dark
// lite" (Batch 57-63, sekadar bevel highlight+shadow lembut) ke identitas
// fisik yang jauh lebih dramatis: panel dibaca seperti benda logam sungguhan
// yang dipahat/ditekan ke kanvas — bukan cuma kartu dgn pinggiran terang/gelap
// tipis. Dirancang OTONOM total, tidak menumpang baseline Tactile (AMOLED-glass
// biru dingin) — semua nilai & mekanisme (specular glint, brushed-metal grain,
// ambient occlusion, double-bevel carved edge) di bawah ini murni milik Skeu
// sendiri, tidak ada satu pun turunan langsung dari token Tactile manapun.
// Nama token lama (SkeuAccent/SkeuHighlight/SkeuShadow/SkeuAmbientAlpha*/
// SkeuDarkSurfaceVariant/SkeuLightSurfaceVariant) DIPERTAHANKAN karena masih
// dirujuk langsung dari MainActivity.kt (protected) & NowPlayingScreen.kt —
// nilainya diperkuat/diperdalam untuk kontras hyper-realism, bukan diganti
// nama, supaya blast-radius edit tetap terkendali dalam 1 batch atomic.
// ============================================================================

// Batch 563 — ROMBAK PALET NEUMORPHISM "OLD MONEY" (instruksi eksplisit user: primary burgundy,
// sekunder warna calm + estetik). NAMA TOKEN `Skeu*`/`Titanium*`/`SilverHighlight`/`SkeuEmerald`
// SENGAJA dipertahankan (dirujuk MainActivity.kt/TactileDepth.kt/Theme.kt; pola blast-radius-terkendali
// yang sama dgn Batch 63/79) — HANYA nilainya berganti: Titanium -> wine, SilverHighlight -> champagne,
// SkeuEmerald -> ruby (glint tekan tile + titik streak ambient). Keluarga baru: BURGUNDY (primary) +
// CHAMPAGNE/SAND hangat (sekunder, calm) + sage redam (status sukses); kanvas gelap = arang berundertone
// anggur, kanvas terang = perkamen/greige hangat.
// --- Foundation --------------------------------------------------------------
// Charcoal netral, kontras dinaikkan sedikit dari versi Dark Lite lama supaya
// bevel timbul yang jauh lebih dalam (lihat TactileDepth.kt skeuEmboss()) tetap
// punya "ruang" kontras yang jelas antara kanvas & permukaan panel.
val SkeuDarkBackground = Color(0xFF161412) // Batch 866 Quiet Luxury
val SkeuDarkSurface = Color(0xFF201D1A) // Batch 866 Quiet Luxury
val SkeuDarkSurfaceVariant = Color(0xFF2B2622) // Batch 866 Quiet Luxury

// --- Typography ----------------------------------------------------------------
// Batch 63 — undertone digeser dari krem hangat ("kertas/kulit") ke abu-perak dingin,
// supaya koheren dgn pergantian aksen tembaga -> Titanium+Silver metalik di bawah
// (metal dingin di atas typography hangat akan terasa nabrak/tidak otonom).
val SkeuDarkText = Color(0xFFF2EFE9) // Batch 866 Quiet Luxury
val SkeuDarkSecondaryText = Color(0xFFA8A096) // Batch 866 Quiet Luxury

// --- Semantic status -------------------------------------------------------------
val SkeuDarkError = Color(0xFFE5675A)
val SkeuDarkSuccess = Color(0xFF9DB58A) // sage redam

// --- Accent ------------------------------------------------------------------
// Batch 63 — GANTI TOTAL atas instruksi eksplisit user: tembaga/amber hangat
// (0xFFCB8B4B, identitas sejak Batch 53) DIHAPUS PERMANEN, diganti keluarga
// Titanium+Silver metalik. SkeuAccent (representasi flat, dipakai di role M3
// primary/surfaceTint & isSkeuTheme() — role itu cuma bisa 1 Color, bukan Brush)
// + 3 token gradient (Titanium.../SilverHighlight) di bawah untuk efek "brushed
// metal" nyata di elemen non-M3-role (root ambient wash — lihat MainActivity.kt).
// Hue sengaja dingin-netral, kontras total dgn AppleAccent (biru) & TactileAccent
// (biru-ungu) — sekarang murni dibedakan lewat TEMPERATUR (dingin vs dingin lain)
// bukan lagi lewat hue hangat-vs-dingin seperti sebelumnya; pembeda utama Skeu kini
// ada di STRUKTUR (bevel timbul + brushed-metal streak), bukan lagi warna hangat.
// Batch 563 — BURGUNDY. Dua nilai karena 1 warna tak bisa lolos kontras di kanvas gelap DAN terang:
// SkeuAccent = claret terang (mode gelap; 3.7:1 thd kanvas, ivory di atasnya 4.7:1); SkeuAccentLight =
// burgundy pekat (mode terang; 8.3:1 thd kanvas, ivory di atasnya 9.8:1). `isSkeuTheme()` (Theme.kt)
// mengenali KEDUANYA.
val SkeuAccent = Color(0xFFBE5D70) // Batch 866 Quiet Luxury
val SkeuAccentLight = Color(0xFF741C32)
val TitaniumDark = Color(0xFF6A2A3B) // wine (streak ambient)
val TitaniumLight = Color(0xFFD9B8AE) // rose-sand (tak dipakai, nilai selaras palet)
val SilverHighlight = Color(0xFFF2DDCB) // champagne (kilau streak ambient)

// --- Bevel tokens (dipakai skeuEmboss() & frostedGlass()'s Skeu branch) ------
// Batch 73 — Hyper-Realism: highlight & shadow dinaikkan lebih jauh lagi dari
// Batch 62/63 (0.10f/0.55f) — panel sekarang harus terbaca sebagai objek fisik
// bertekstur logam yang dipahat, bukan kartu dgn pinggiran lembut.
val SkeuHighlight = Color.White.copy(alpha = 0.16f)
val SkeuShadow = Color.Black.copy(alpha = 0.65f)
// Batch 62 — ambient root wash Skeu pertama kali (dulu selalu flat total).
// Batch 63 — sumber warna wash diganti dari SkeuDarkAccent (tembaga, sudah tidak ada)
// ke TitaniumDark/SilverHighlight, DAN strukturnya sendiri diganti dari resep 3-stop
// yang sama persis dgn Tactile (background->tint->surfaceVariant) menjadi 4-stop
// "brushed-metal streak" (lihat MainActivity.kt) — supaya Tactile & Skeu tidak lagi
// berbagi baseline struktural yang identik, sesuai instruksi eksplisit user.
val SkeuAmbientAlphaDark = 0.05f
val SkeuAmbientAlphaLight = 0.12f
// Batch 58 — SkeuEdge (dulu 0xFF000000 alpha 0.12f, dipakai sebagai stop kedua
// border frostedGlass()'s Skeu branch) dihapus: diganti SkeuShadow di sana
// (BlurUtils.kt) supaya border-nya kebaca bevel terukir/carved, bukan lagi rim
// kaca lembut ala Tactile — grep dicek nihil pemanggil lain sebelum dihapus.

// --- NEUMORPHISM layer set (Batch 79 — supersedes Batch 73's HYPER-REALISM layer set;
// "upgrade Skeuomorphism -> Neumorphism" atas instruksi eksplisit user). SkeuSpecular/
// SkeuAmbientOcclusion NAMANYA DIPERTAHANKAN (masih dipakai TactileDepth.kt & NowPlayingScreen.kt,
// pola blast-radius-terkendali yang sama seperti Batch 73 dulu) tapi PERANNYA bergeser: dulu
// masing-masing 1 layer tunggal (glint radial / kontak-shadow tunggal), sekarang jadi layer
// TERKUAT/TERDEKAT dari tumpukan multi-layer dual-shadow skeuEmboss() yang baru — teknik
// "banyak layer offset+alpha bertingkat" yang meniru soft-shadow blur ganda ala CSS neumorphism
// klasik (DrawScope Compose tidak punya blur asli tanpa RenderEffect API 31+). SkeuInnerGroove/
// SkeuBrushGrain*/SkeuInnerGroovePressed DIHAPUS TOTAL (grep-confirmed, 0 caller lain setelah
// redesign) — neumorphism generik TIDAK PUNYA border/groove/tekstur SAMA SEKALI, kedalamannya
// murni dari bayangan, ini justru penyederhanaan besar dari 7-layer Hyper-Realism lama.
// "Ultra realistic depth" (instruksi eksplisit user) diterjemahkan sebagai KONTRAS TINGGI pada
// alpha layer-layer ini (jauh di atas neumorphism generik yang sering nyaris tak kelihatan),
// bukan sebagai lebih banyak jenis layer.
val SkeuSpecular = Color.White.copy(alpha = 0.55f)
val SkeuAmbientOcclusion = Color.Black.copy(alpha = 0.40f)
// Pressed-state: sisi terang/gelap TERTUKAR di skeuEmboss() (bukan cuma diredupkan) — bahasa
// visual baku neumorphism utk "permukaan masuk ke kanvas" (concave), lihat TactileDepth.kt.
val SkeuSpecularPressed = Color.White.copy(alpha = 0.10f)

// --- Panel fill Neumorphism (Batch 79, BARU) — hampir sewarna dengan SkeuDarkBackground/
// SkeuLightBackground, BUKAN turunan SkeuDarkSurface/SkeuLightSurfaceVariant (dua token itu
// TETAP dipakai apa adanya utk role M3 surface/surfaceVariant di Theme.kt — Card/Sheet/
// NavigationBar M3 polos di luar skeuEmboss() sengaja TIDAK ikut berubah kontrasnya, supaya
// blast radius perubahan ini tetap murni di dalam skeuEmboss() sendiri). Prinsip inti
// neumorphism: panel terbaca "dipahat dari material yang sama dengan kanvas", bukan lagi
// panel logam 4-stop yang jelas beda warna dari kanvas seperti Hyper-Realism lama.
// Batch 564 — panel kini membawa UNDERTONE ANGGUR yang terbaca (dulu 0xFF1C1517 / 0xFFEFE8DE nyaris netral,
// aksen burgundy hanya hidup sebagai titik kilau). Setelah diangkat mesin kedalaman (+9% putih) tile gelap
// ~0xFF382A2E = arang-anggur, bukan abu-abu cokelat. Kontras ivory/champagne di atasnya tetap > 11:1 (hitungan offline).
val SkeuNeuSurfaceDark = Color(0xFF201D1A) // Batch 866 Quiet Luxury
val SkeuNeuSurfaceLight = Color(0xFFF1E8DF)

// --- Aksen Zamrud (Batch 79, BARU) — "aksen Titanium yang dominan dengan sedikit sentuhan
// zamrud" per instruksi eksplisit user. SkeuAccent (Titanium+Silver) TIDAK diganti/disentuh —
// tetap satu-satunya token di role M3 primary/surfaceTint, jadi Titanium tetap dominan di
// semua tempat yang otomatis mengikuti M3 (NavigationBar terpilih, tombol, dst). Emerald HANYA
// dipakai di 2 titik kecil yang sengaja dipilih manual (bukan lewat role M3 apa pun, supaya
// mustahil "menyebar" tanpa sengaja ke tempat lain): (1) inti glow skeuEmboss() saat DITEKAN
// saja (tidak pernah terlihat di state normal), (2) satu color-stop sempit tambahan di root
// ambient streak (MainActivity.kt, protected/parsial).
val SkeuEmerald = Color(0xFFB03A55) // Batch 563: kini RUBY (nama lama dipertahankan)
val SkeuLightEmerald = Color(0xFF8E2440) // Batch 563: kini RUBY pekat

// --- Batch 564 — SISTEM AKSEN BURGUNDY (menggantikan bintik kilau "emerald" per-tile) --------------
// Tiga keluarga, satu aturan pakai (komposisi 60-30-10 ala interior "old money"):
//   ANGGUR (burgundy)  = permukaan/keadaan AKTIF: wash tile, rel penanda, lantai saklar ON, medali ikon.
//   RUBY               = titik cahaya kecil: permata kenop saklar, ujung atas rel, kilau lantai ON.
//   GILT (emas champagne) = DETAIL halus saja: hairline tepi atas tile, cincin medali, garis header, tanda "I".
// Nama baru, tidak menimpa token lama (SkeuEmerald/SkeuLightEmerald tetap dipakai streak ambient MainActivity).
val SkeuWineDeep = Color(0xFF40101E) // anggur tergelap (lantai saklar ON bagian atas, dasar medali)
val SkeuWine = Color(0xFF6E1B30) // burgundy inti (wash tile, rel, lantai ON)
val SkeuWineLit = Color(0xFFA33550) // anggur terang (dasar lantai ON, puncak medali, halo)
val SkeuRubyHi = Color(0xFFEA6A83) // ruby terang (permata, ujung rel aktif)
val SkeuRubyLo = Color(0xFF7E1830) // ruby gelap (tepi permata)
val SkeuGilt = Color(0xFFDCC393) // emas champagne (mode gelap)
val SkeuGiltDeep = Color(0xFF9C7E4E) // emas tua (mode terang — champagne terang hilang di perkamen)

// ============================================================================
// SKEUOMORPHISM — LIGHT VARIANT — Batch 61. Sama alasan dengan TACTILE LIGHT di
// atas: identitas Skeu dipisah total dari mode gelap/terang.
// Batch 63 — basis digeser lagi dari krem/parchment hangat (cocok dgn tembaga lama)
// ke platinum/silver dingin (cocok dgn Titanium+Silver baru) — tetap mempertahankan
// jarak kontras background->panel yang jadi ciri khas bevel Skeu, cuma temperatur
// warnanya yang dibalik total supaya identitasnya tetap 1 kesatuan koheren, bukan
// aksen dingin di atas kanvas hangat yang terasa "nabrak".
// ============================================================================
val SkeuLightBackground = Color(0xFFE9E1D6) // perkamen/greige hangat
val SkeuLightSurface = Color(0xFFF4EEE5) // panel timbul level 1
val SkeuLightSurfaceVariant = Color(0xFFFAF6EF) // panel timbul level 2 (lebih terangkat)
val SkeuLightText = Color(0xFF2A2024) // near-black undertone anggur (13:1)
val SkeuLightSecondaryText = Color(0xFF62524A) // umber calm (6.1:1 di atas tile)
// Batch 744 — mode terang sebelumnya memakai SkeuDarkError (0xFFE5675A, utk kanvas arang) = 2,52:1 di perkamen. Merah-bata
// ini 5,04:1 (kanvas) / 5,67:1 (panel) / 6,07:1 (panel terangkat) dan tetap terbaca beda dari burgundy primary.
val SkeuLightError = Color(0xFFB3261E)
// Batch 74 — bug sama persis dengan TactileLightHighlight di atas (opaque penuh sejak
// Batch 61, tidak pernah dikasih alpha). Dipakai langsung di frostedGlass()'s Skeu edge
// (BlurUtils.kt) DAN di skeuEmboss()'s outer bevel border (TactileDepth.kt, Batch 73 —
// pola `highlight.alpha * outerBorderAlpha` di situ MENGALIKAN, jadi alpha 1.0 yang salah
// ini lolos bulat-bulat jadi border putih solid 1.5dp di setiap panel Skeu Light).
// Alpha 0.65f dipilih lebih tinggi dari Tactile (0.55f) — konsisten dengan SkeuHighlight
// dark (0.16f) yang juga lebih kuat dari TactileHighlight dark (0.065f), sesuai identitas
// bevel Skeu yang memang lebih tegas/"hyper-realism".
val SkeuLightHighlight = Color.White.copy(alpha = 0.65f)
val SkeuLightShadow = Color(0xFF2A2024).copy(alpha = 0.38f)

// --- NEUMORPHISM layer set — LIGHT (Batch 79, supersedes Batch 73's Hyper-Realism light
// set) — kontras tetap dibalik dari versi gelap seperti sebelumnya (spec/AO harus tetap legibel
// di atas kanvas terang), tapi SkeuLightInnerGroove/SkeuLightBrushGrainLight/Dark/
// SkeuLightInnerGroovePressed DIHAPUS TOTAL sama seperti versi gelap (lihat komentar di atas —
// grep-confirmed 0 caller lain setelah redesign).
val SkeuLightSpecular = Color.White
val SkeuLightAmbientOcclusion = Color(0xFF2A2024).copy(alpha = 0.22f)
val SkeuLightSpecularPressed = Color.White.copy(alpha = 0.25f)

// ============================================================================
// PHOSPHOR CRT — Batch 783: tema "Calm Retro" DIGANTI `blueprint-phosphor-crt-player-v3.txt` (Phosphor CRT Music Player V3, palet
// "Calm Phosphor Dark"). Kunci identitas TETAP `ThemeIdentity.CALM_RETRO` / id "calm_retro" (id itu tersimpan di DataStore pengguna: mengganti
// id = pengguna lama jatuh ke tema bawaan) dan token `CalmRetro*` di bawah dipertahankan sebagai ALIAS agar ~40 pemakai (`isCalmRetroTheme()`,
// skema warna, aberasi/scanline) tak berubah. Hanya NILAI + label tampil ("Phosphor CRT") yang diganti. Terkunci GELAP permanen.
// Nilai HEX = literal blueprint; satu-satunya turunan: `CalmRetroSecondaryText` (lihat catatan di barisnya).
// ============================================================================
val PhosphorCasing = Color(0xFF181D1B) // --casing-outer: bodi plastik/logam monitor gelap
val PhosphorBezel = Color(0xFF111514) // --casing-bezel: bingkai dalam layar
val PhosphorGlass = Color(0xFF080C0A) // --crt-glass: kaca tabung fosfor gelap
val PhosphorCore = Color(0xFF84BCA2) // --phosphor-core: hijau fosfor sage kalem
val PhosphorBright = Color(0xFFB8DFCD) // --phosphor-bright: pendar puncak teks
val PhosphorDim = Color(0xFF3E594E) // --phosphor-dim: grid osiloskop & teks redup (HANYA dekorasi/garis: 2,57:1 di atas kaca = di bawah 4,5:1 sbg teks)
val PhosphorAmber = Color(0xFFC99A63) // --amber-alert: indikator peak / tape reel
const val PhosphorGlowAlpha = 0.20f // --glow-soft: rgba(132, 188, 162, 0.20)
val CalmRetroBackground = PhosphorGlass
val CalmRetroSurface = PhosphorBezel
val CalmRetroBorder = PhosphorCasing // surfaceVariant (bodi luar); garis `outline` = PhosphorDim
val CalmRetroText = PhosphorBright // 13,56:1 (kaca) / 12,68:1 (bingkai) / 11,76:1 (bodi)
// Teks sekunder TURUNAN: 65% jalur phosphor-dim -> phosphor-core (blueprint tak punya teks sekunder; phosphor-dim sendiri 2,4:1). 6,12:1 (kaca) / 5,72:1 (bingkai) / 5,31:1 (bodi).
val CalmRetroSecondaryText = Color(0xFF6C9985)
val CalmRetroAccent = PhosphorCore // 9,08:1 (kaca) / 8,50:1 (bingkai) / 7,88:1 (bodi)
// Bias "aberasi" CTA = pendar konvergensi tabung: hangat amber di kiri/atas, dingin fosfor di kanan/bawah (dulu rose/denim). Alpha diterapkan saat dipakai.
val CalmRetroAberrationLeft = PhosphorAmber
val CalmRetroAberrationRight = PhosphorCore

// ============================================================================
// LIQUID GLASS — Batch 279/280, ROADMAP_LIQUID_GLASS_REDESIGN.md §5 fase 2. §3b Opsi B
// ("Liquid Glass LOOK": shape+typography+PALET WARNA STATIS, TANPA blur/sampling asli — lihat
// `BlurUtils.kt` frostedGlass() KDoc utk kenapa blur asli belum memungkinkan di minSdk 23 app
// ini saat ini). Palet statis dulu sesuai catatan roadmap ("boleh mulai palet statis, upgrade
// ke ekstraksi-dari-artwork Material You nanti sebagai fase terpisah") — BUKAN dari screenshot
// resmi CONVX (roadmap §1 sendiri jujur catat 0 screenshot resmi ditemukan), jadi ini
// interpretasi "cool glassy tone" dari teks riset, bukan color-matching pixel-perfect.
// Otonom di kedua mode (light & dark) — pola sama Apple/Tactile/Skeu, BUKAN terkunci gelap
// permanen seperti Calm Retro.

// Dark mode — netral sejuk (bukan true-black seperti Apple, sedikit lebih "berkabut/glassy")
val LiquidGlassDarkBackground = Color(0xFF0D0F14)
val LiquidGlassDarkSurface = Color(0xFF171A22)
val LiquidGlassDarkSurfaceVariant = Color(0xFF242836)
val LiquidGlassDarkText = Color(0xFFF3F4F8)
val LiquidGlassDarkSecondaryText = Color(0xFFA6ACC0)

// Light mode — netral sejuk terang, kontras lebih lembut dari Apple's pure white/black
val LiquidGlassLightBackground = Color(0xFFF7F8FC)
val LiquidGlassLightSurface = Color(0xFFFFFFFF)
val LiquidGlassLightSurfaceVariant = Color(0xFFE9EBF4)
val LiquidGlassLightText = Color(0xFF13151C)
val LiquidGlassLightSecondaryText = Color(0xFF61667A)

// Aksen — violet-glass sejuk, sengaja dipilih beda dari 4 aksen tema lain (Apple biru murni
// 0x4F7CFF, Tactile biru-ungu 0x6670FF, Neumorphism Titanium+Zamrud, Calm Retro Muted Sage
// hijau) supaya langsung kebeda di picker Settings, bukan varian-mirip.
val LiquidGlassAccent = Color(0xFF8E7CFF)

// Batch 752 — aksen mode terang Liquid Glass (2,73-3,24:1 -> 4,57-5,43:1; putih di atasnya 5,43:1); lihat `AppleAccentLight`.
// `BlurUtils` tetap memakai `LiquidGlassAccent` (tint kaca dekoratif berpelat alfa, bukan teks).
val LiquidGlassAccentLight = Color(0xFF695CBD)

// Success — teal/mint sejuk (bukan hijau standar iOS Apple/Tactile), selaras nuansa "glass"
// dingin, satu per mode biar tetap legible di kedua ekstrem.
val LiquidGlassDarkSuccess = Color(0xFF5EEAD4)
// Batch 744 — teal 0xFF14B8A6 hanya 2,49:1 di atas permukaan putih; 0xFF0F766E = 5,47:1 (permukaan) / 5,16:1 (kanvas).
val LiquidGlassLightSuccess = Color(0xFF0F766E)
// Batch 744 — sebelumnya memakai iOS red 0xFFFF3B30 inline (3,34:1 di kanvas). 5,30:1 (kanvas) / 5,62:1 (permukaan).
val LiquidGlassLightError = Color(0xFFC62828)

// ============================================================================
// AURORA -- Batch 306, tema ke-6. Permintaan user eksplisit: "100% karya hasil ide sendiri
// tanpa contek gaya desain visual apapun" -- bukan reuse mekanisme/nama identitas manapun di
// atas. FASE 1/N: hanya token warna gradien ambient + mekanisme animasinya (auroraGlow(),
// TactileDepth.kt). Belum didaftarkan ke ThemeIdentity/colorsFor() -- lihat komentar panjang di
// atas auroraGlow() utk kenapa registrasi sengaja ditunda ke fase terpisah. 0 pemakaian di luar
// definisi ini, 0 perubahan visual sampai fase registrasi identitas.
//
// Dikonfirmasi user sebelum batch ini: kunci GELAP PERMANEN (aurora borealis = fenomena malam,
// pola sama CalmRetroColors di atas -- bukan otonom 2 mode ala Apple/Tactile/Skeu/LiquidGlass),
// cakupan efek AMBIENT BACKGROUND SAJA dulu (rim-glow tiap panel eksplisit ditunda, bukan
// dibatalkan).
//
// 4 hue mengikuti spektrum aurora borealis asli (hijau = warna aurora paling umum/dominan,
// lalu teal, ungu, magenta-pink di aurora yang kuat) -- BUKAN reuse 5 aksen tema lain: hijau di
// sini jauh lebih vivid/saturated drpd CalmRetroAccent (Muted Sage, sengaja pudar/lo-fi), ungu
// di sini beda hue dari TactileAccent (biru-ungu 0x6670FF) maupun LiquidGlassAccent
// (ungu-violet lebih dingin 0x8E7CFF) -- dipakai HANYA sbg ingredient gradien alpha-rendah,
// jadi kemiripan hue longgar dgn 2 aksen itu tidak pernah tabrakan langsung di UI.
val AuroraAccent = Color(0xFF3DE8A0) // hijau aurora vivid -- calon role `primary` fase
                                      // registrasi nanti, & calon dasar isAuroraTheme()
                                      // (pola sama TactileAccent/SkeuAccent/dst)
val AuroraGreen = AuroraAccent
val AuroraTeal = Color(0xFF2BC9C9)
val AuroraViolet = Color(0xFF7C6FE0)
val AuroraMagenta = Color(0xFFD46FC7)
// Alpha puncak tiap stop gradien ambient (auroraGlow(), TactileDepth.kt) -- titik awal yang
// SENGAJA belum final, WAJIB dituning ulang begitu tampil di device sungguhan, pola sama semua
// tuning ambient/blur lain di file ini (MidnightBlueAmbientAlpha/SkeuAmbientAlphaDark/
// liquidGlassAlpha semuanya juga "titik awal" pas pertama ditambah, lalu direvisi ulang
// setelah feedback device -- lihat histori Batch 296/298/299/300 di CHANGELOG.md).
val AuroraGlowAlpha = 0.34f

// Batch 327 — user (device sungguhan, setelah rim-glow animated Batch 326): "terlalu tipis,
// hampir tak kasat mata" — TAPI scope dikonfirmasi user cuma rim-glow per-panel (`frostedGlass()`,
// BlurUtils.kt), BUKAN ambient wash (`auroraGlow()`, TactileDepth.kt) yang 0 dikeluhkan. Token
// TERPISAH (bukan naikkan `AuroraGlowAlpha` di atas) supaya wash root tidak ikut berubah tanpa
// diminta — 2 use-case ini sekarang genuinely beda kebutuhan, bukan lagi "1 alpha cukup utk
// keduanya" seperti asumsi Batch 306/310. Nilai puncak (stop pertama) 0.44f BUKAN tebakan acak —
// disamakan ke level "accent-glow biasa" yang sudah didokumentasikan di tempat lain app ini
// (~0.42-0.45f, lihat komentar emerald streak Skeu Batch 80, MainActivity.kt) — patokan yang
// sudah ada, bukan angka baru dari nol.
val AuroraRimGlowAlpha = 0.44f

// Batch 307 — Fase 2/N: token permukaan/teks yang dibutuhkan `AuroraColors` (Theme.kt) — hue
// 4 di atas (AuroraGreen/Teal/Violet/Magenta) murni ingredient gradien ambient, BUKAN utk
// role M3 background/surface/text (kontras gagal kalau dipaksa jadi warna solid latar/teks).
// Base near-black navy-teal — hex sengaja beda dari AmoledSurface/CalmRetroBackground/
// LiquidGlassDarkBackground (semua "near-black" itu memang wajar mirip secara alami; pembeda
// asli identitas ini bukan di sini, tapi di overlay `auroraGlow()` animasi di atasnya).
val AuroraBackground = Color(0xFF05080C)
val AuroraSurface = Color(0xFF0B1015)
val AuroraSurfaceVariant = Color(0xFF161D22)
// Teks nyaris putih dgn sentuhan hijau-dingin sangat tipis — bukan putih murni ala LiquidGlass
// (0xF3F4F8) atau abu-terang ala CalmRetro (0xE2E4E9), selaras nuansa hijau aurora tanpa
// mengorbankan kontras baca.
val AuroraText = Color(0xFFE7F3EC)
val AuroraSecondaryText = Color(0xFF7E8C90)

// ============================================================================
// SPACE -- Batch 656, tema ke-7 (permintaan user: "skin baru theme space dengan shape yang megah
// dan masterpiece"). Terkunci GELAP permanen (antariksa = malam abadi; pola sama CalmRetro/Aurora:
// `colorsFor()` mengabaikan isDark). Palet = 1 aksen + 3 hue nebula + 2 bintang, semuanya turunan
// langit malam sendiri -- BUKAN reuse hue Aurora (hijau-teal), Tactile (biru-ungu 6670FF) maupun
// Liquid Glass (violet 8E7CFF): primer di sini cyan-pulsar dingin, nebula indigo/violet/rose hanya
// ingredient gradien alpha-rendah di latar (`SpaceCosmosBackdrop()`, SpaceCosmos.kt) dan rim panel.
// ============================================================================
val SpaceAccent = Color(0xFF5CD6FF)        // Pulsar Cyan -> role `primary`, dasar isSpaceTheme()
val SpaceNebulaIndigo = Color(0xFF4B3FD8)
val SpaceNebulaViolet = Color(0xFF8E5CF7)
val SpaceNebulaRose = Color(0xFFE0589F)
val SpaceStarWhite = Color(0xFFF2F5FF)
val SpaceStarGold = Color(0xFFFFD58A)
// Kanvas: void biru-navy di atas -> hitam pekat -> ungu-hitam di bawah (gradien latar kosmos).
val SpaceVoidTop = Color(0xFF070A1E)
val SpaceBackground = Color(0xFF03040C)
val SpaceVoidBottom = Color(0xFF06030F)
val SpaceSurface = Color(0xFF0A0D1F)
val SpaceSurfaceVariant = Color(0xFF151A38)
val SpaceText = Color(0xFFEAF0FF)
val SpaceSecondaryText = Color(0xFF8B94BD)
val SpaceTertiary = Color(0xFF9869FA)             // Batch 765: violet nebula terangkat utk role `tertiary` (4,64:1 di atas varian; label gelap 5,6:1). Dekorasi tetap `SpaceNebulaViolet`
// Alpha puncak rim panel kaca (frostedGlass(), BlurUtils.kt) -- statis (Batch 328: animasi rim = stutter).
val SpaceRimGlowAlpha = 0.46f

// ============================================================================
// Batch 894 -- seluruh nilai diganti palet KALEM yang sama dengan skin widget/bubble Klein (navy, krem, oranye); catatan hex lama di bawah = riwayat.
// NEO-BRUTALIST KLEIN -- Batch 759, identitas kunci `ultramarine` (nama simbol `Ultramarine*` dipertahankan). Batch 760: kini
// OTONOM di kedua mode (terang = token `Ultramarine*` di bawah, gelap = blok `UltramarineDark*` di akhir bagian ini).
// Rasio panduan user 50-30-15-5: Glacial Mist (kanvas) / Klein (blok + aksen) / Obsidian (garis + teks) / Cryo Cyan (stiker);
// Raw Concrete = latar sekunder. Dijaga `ThemeContrastTest`. `primary` tak boleh sama dengan identitas lain
// (dasar `isUltramarineTheme()`). Cyan TIDAK dipakai sebagai teks di atas kanvas terang (kontras < 3:1).
// ============================================================================
val UltramarineAccent = Color(0xFF35448A)       // Klein Ultramarine -> role `primary`
val UltramarineOnAccent = Color(0xFFF1EEE4)
val UltramarineInk = Color(0xFF1C2040)          // Obsidian: teks, border, bayangan padat
val UltramarineCyan = Color(0xFFE8AC90)         // Cryo Cyan: bidang penanda berteks Obsidian
val UltramarineBackground = Color(0xFFECE9DF)   // Glacial Mist: kanvas + permukaan panel
val UltramarineSurface = Color(0xFFECE9DF)
val UltramarineSurfaceVariant = Color(0xFFD6D3CB) // Raw Concrete
val UltramarineText = Color(0xFF1C2040)
val UltramarineSecondaryText = Color(0xFF414766)
val UltramarineOrange = Color(0xFFD9825F)       // oranye kalem seragam widget/bubble: tombol putar (ikon Obsidian)
val UltramarineError = Color(0xFFB3261E)

// Batch 760 -- NEO-BRUTALIST KLEIN MODE GELAP (acuan awal: `Paket_Lengkap_Neo_Brutalist_Klein-v3.txt`). Dasar `isUltramarineTheme()`
// (harus unik antar identitas, dijaga `SettingsPagesTest`). `primary` gelap = Klein TERANGKAT (Klein padat hanya sebagai BLOK:
// `primaryContainer`, bayangan, blok pahlawan latar), bukan teks/ikon. Pantangan paket: tanpa putih murni.
// Batch 765 -- `primary` dipakai sbg TEKS/ikon di atas surface, varian, dan ubin timbul: #6B8BFF = hue Klein dinaikkan
// (>= 4,6:1 di semua permukaan gelap).
// Batch 766 -- PALET DISETEL ULANG ke `Paket_Lengkap_Neo_Brutalist_Klein-v5.txt` (CALM DARK + ANTI-CAMOUFLAGE 3D). Tiga prinsip paket:
//   (1) kalem: putih silau -> Soft Alabaster Mist #CBD5E1 + Muted Steel #94A3B8; Klein listrik -> Architectural Klein #1B3B96;
//   (2) kanvas dinaikkan dari hampir-hitam ke Deep Basalt Slate #12161F agar bayangan #05070B punya ruang kontras;
//   (3) dwi-tepi: bibir terang atas/kiri #3B465C + bibir pantul bawah/kanan #2D3648 memisahkan siluet 3D dari kanvas.
// Peta rasio paket 50-30-15-5: kanvas (Background) / Klein (blok) / alabaster (garis + teks) / Frost (penanda). Nama simbol `Ultramarine*`
// dipertahankan (kunci simpan `ultramarine`); hanya NILAI yang berganti.
val UltramarineDarkAccent = Color(0xFF9CAAE0)      // Klein terangkat -> role `primary` (>= 4,6:1 di semua permukaan gelap)
val UltramarineDarkOnAccent = Color(0xFF0E1128)    // Void Cavity Shadow: label di atas aksen terang (6,4:1)
val UltramarineDarkKlein = Color(0xFF34448C)       // Architectural Klein: blok padat + lapis Klein ekstrusi; label Alabaster 6,7:1
val UltramarineDarkIce = Color(0xFFD6D3C9)         // Soft Alabaster Mist: garis struktural + judul (bukan putih silau #F1F5F9)
val UltramarineDarkSilver = Color(0xFFA2A7C2)      // Muted Steel: teks sekunder (6,3:1 di atas permukaan timbul)
val UltramarineDarkText = Color(0xFFD6D3C9)        // teks isi = Alabaster (10,8:1 di atas permukaan timbul, 12,2:1 di atas kanvas)
val UltramarineDarkCyan = Color(0xFFD9937A)        // Frost Glacier Blue: penanda aktif, label teknis
val UltramarineDarkBackground = Color(0xFF15182C)  // Deep Basalt Slate: kanvas dasar
val UltramarineDarkSurface = Color(0xFF1E2238)     // Elevated Graphite Concrete: permukaan timbul (+Z), lebih terang dari kanvas
val UltramarineDarkRecessed = Color(0xFF10132A)    // Recessed Obsidian Well: dasar cekung (-Z), lebih gelap dari kanvas
val UltramarineDarkSurfaceVariant = Color(0xFF262B46) // titik tengah permukaan timbul dan Cavity Rim Light (varian/chip; aksen tetap >= 4,5:1)
val UltramarineDarkCavity = Color(0xFF080A16)      // Void Cavity Shadow: bayangan terdalam (dinding cekung, bibir bawah/kanan timbul)
val UltramarineDarkBevel = Color(0xFF3E4568)       // Bevel Top/Left: bibir cahaya dingin tepi atas/kiri tile timbul
val UltramarineDarkRim = Color(0xFF333A5C)         // Cavity Rim Light: bibir pantul bawah/kanan cekung + lapis terluar ekstrusi
val UltramarineDarkExtrudeWall = Color(0xFF0B0D1C) // Extrude Wall Dark: dinding ekstrusi dalam di belakang blok beton
val UltramarineDarkError = Color(0xFFFF6B6B)
