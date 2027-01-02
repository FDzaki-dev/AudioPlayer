# PROJECT_STATE.md

[BRANDING_NAME: SONIX]
[TERMUX_ROOT: audioplayer]

## [RESUME POINT] Batch 947
BUG blur terlalu keras -> sigma 2.5 -> CI BELUM dijalankan -> NEXT: CI; HP: nilai kadar blur.

## [RESUME POINT] Batch 946
BUG latar tampak pudar -> blur baked -> CI BELUM dijalankan -> NEXT: CI; HP: nilai kadar blur.
[BREADCRUMBS] GOTCHA: jangan angkat titik hitam (tampak pudar). KEY_FILE: `res/drawable-nodpi/au_scene.webp`.

## [RESUME POINT] Batch 945
BUG latar terlalu kontras, panel tenggelam -> CI BELUM dijalankan -> NEXT: CI; HP: nilai keterbacaan panel.
[BREADCRUMBS] KEY_FILE: `res/drawable-nodpi/au_scene.webp` (redam di gambar, bukan scrim runtime).

## [RESUME POINT] Batch 944
FEAT latar Aurora baked (mockup ACC) -> CI BELUM dijalankan -> NEXT: CI; HP: cek crop potret/landscape + keterbacaan teks.
**Justifikasi >2 berkas kode (944):** latar lama tersebar di 4 berkas.
[BREADCRUMBS] KEY_FILE: `ui/theme/TactileDepth.kt` (`auroraGlow`), `res/drawable-nodpi/au_scene.webp`.

## [RESUME POINT] Batch 943
PERF overdraw (foto 12.09) -> CI BELUM dijalankan -> NEXT: CI; foto ulang. Kotak merah kecil di ikon/huruf = kuad glyph, dibiarkan.
**Justifikasi >2 berkas kode (943):** komponen grup bersama perlu parameter.

## [RESUME POINT] Batch 942
PERF overdraw (video 7.41: latar sudah hijau) -> CI BELUM dijalankan -> NEXT: CI; rekam ulang.
**Justifikasi >2 berkas kode (942):** tiga sumber lapisan di tiga berkas.
[BREADCRUMBS] GOTCHA: sampul di atas bingkai di atas latar = minimal 3 lapis; jangan janjikan nol.

## [RESUME POINT] Batch 941
PERF overdraw Sedang Diputar -> CI BELUM dijalankan -> NEXT: CI; rekam ulang overdraw; sisa: ubin lembar bawah, mini player, dok chip.
[BREADCRUMBS] KEY_FILE: `ui/AlbumArtHero.kt` (`BakedArtBackdrop`).

## [RESUME POINT] Batch 940
FIX temuan CI run 360 -> CI BELUM dijalankan -> NEXT: CI; sisa overdraw (video 2027-01-02, Aurora): mini player, dok chip Pustaka, area daftar Pustaka hijau. Deprecation Gradle x3 dari plugin AGP/detekt (butuh naik versi).
**Justifikasi >2 berkas kode (940):** temuan CI tersebar; pemindahan paket.

## [RESUME POINT] Batch 939
FIX CI run 896 (`HomeLayoutTest` kartu ketiga) -> CI BELUM dijalankan -> NEXT: CI hijau; HP: kartu Beranda, overdraw GPU.
[BREADCRUMBS] GOTCHA: `CARD_GAP_DP` dan `CARD_MIN_DP` saling mengikat di layar 360dp.

## [RESUME POINT] Batch 938
PERF overdraw (audit statis) -> CI BELUM dijalankan -> NEXT: CI; HP: "Tampilkan overdraw GPU" + framestats, kirim tangkapan per layar; kandidat: latar Klein/Synthwave, baris kaca Pustaka.
[BREADCRUMBS] GOTCHA: latar jendela sudah `null` (Batch 860); akar Compose wajib opak.

## [RESUME POINT] Batch 937
FEAT jarak ubin mentok (ACC) -> CI BELUM dijalankan -> NEXT: CI; HP: potret + landscape, font besar.
**Justifikasi >2 berkas kode (937):** konstanta jarak tersebar di Beranda/Pustaka + tes pengunci.
[BREADCRUMBS] KEY_FILE: `ui/HomeModels.kt`, `ui/LibraryModels.kt`.

## [RESUME POINT] Batch 936
BUG snap saat mendarat -> CI BELUM dijalankan -> NEXT: CI; HP: tarik-lepas; nilai apakah jeda sebelum isi berganti masih nyaman.
[BREADCRUMBS] GOTCHA: komposisi halaman tidak boleh jatuh di tengah pegas navigasi (`NAV_LANDED`).

## [RESUME POINT] Batch 935
BUG bilah snap kaku saat dilepas dekat tujuan -> CI BELUM dijalankan -> NEXT: CI; HP: tarik-lepas di dekat tab, ketuk cepat bergantian.
**Justifikasi >2 berkas kode (935):** kontrak `TabFadeHost.awaitGlide` + pegas bilah dan rel.
[BREADCRUMBS] KEY_FILE: `MainActivity.kt` (`navSettleSpec`, `NAV_NEAR_LANDING`).

## [RESUME POINT] Batch 934
FIX keseimbangan animasi vs susun halaman (`TabFadeHost.kt`) -> CI BELUM dijalankan -> NEXT: CI; HP: framestats pindah tab, terutama Perpustakaan pertama kali.
[BREADCRUMBS] GOTCHA: `withFrameMillis` kembali sebelum komposisi frame itu; tunggu dua kali sebelum animasi.

## [RESUME POINT] Batch 933
FEAT cross-fade isi tab + gerak navigasi berpegas -> CI BELUM dijalankan -> NEXT: CI; HP: ketuk/usap cepat antar tab, framestats saat transisi (dua halaman tersusun).
**Justifikasi >2 berkas kode (933):** animasi menyentuh host tab, bilah, rel, dan gambar sumur.
[BREADCRUMBS] KEY_FILE: `ui/TabFadeHost.kt`. GOTCHA: `key(page)` wajib agar state halaman keluar tidak dibuat ulang.

## [RESUME POINT] Batch 932
FIX CI run 890 (`NavDeck.kt` bentrok nama `dp`) -> CI BELUM dijalankan -> NEXT: CI hijau; HP: bandingkan dengan v5, framestats.
[BREADCRUMBS] GOTCHA: di kelas yang memakai ekstensi `.dp`, jangan beri nama anggota `dp`.

## [RESUME POINT] Batch 931
FEAT nav 3D v5 (ACC user, "tuning sampai mentok") -> CI BELUM dijalankan -> NEXT: CI; HP: bandingkan dengan v5, label "Perpustakaan" di layar sempit, framestats saat geser bilah.
**Justifikasi >2 berkas kode (931):** bentuk sumur mengubah klip aksen (`BottomNavBar.kt`) dan pemanggil.
[BREADCRUMBS] KEY_FILE: `ui/theme/NavDeck.kt`. GOTCHA: sumur & klip aksen sama-sama kapsul.

## [RESUME POINT] Batch 930
FEAT nav 3D timbul/cekung (mockup v1) -> CI BELUM dijalankan -> NEXT: CI; HP: rel + bilah bawah di beberapa tema (terang/gelap); lalu dua kolom lagu; tahap 3 Beranda/Pengaturan.
**Justifikasi >2 berkas kode (930):** wajah tab (`BottomNavBar.kt`) dipakai bersama rel dan bilah.
[BREADCRUMBS] KEY_FILE: `ui/theme/NavDeck.kt`. GOTCHA: geometri sumur = `TAB_PILL_*_FRACTION`, sudut 16dp.

## [RESUME POINT] Batch 929
FIX sampul album raksasa + ikon rel di bilah status -> CI BELUM dijalankan -> NEXT: cek HP; dua kolom lagu; tahap 3 Beranda/Pengaturan.
[BREADCRUMBS] GOTCHA: `consumeWindowInsets` di induk meniadakan inset kustom anak.

## [RESUME POINT] Batch 928
FIX tes run 887 + pindah artifact gagal -> CI BELUM dijalankan -> NEXT: CI hijau; lalu dua kolom lagu dan tahap 3.
[BREADCRUMBS] GOTCHA: `SNX_gagal` kini muncul di run "Cek Kode" yang dipicu workflow_run (hanya dari branch default).

## [RESUME POINT] Batch 927
FEAT landscape tahap 2 -> CI BELUM dijalankan -> NEXT: dua kolom lagu (`SongListView` berbasis indeks: seret-pilih + rel huruf ikut diubah); tahap 3 Beranda/Pengaturan.

## [RESUME POINT] Batch 926
FEAT landscape (mockup ACC) tahap 1 -> CI BELUM dijalankan -> NEXT: tahap 2 Pustaka (tab samping, 2 kolom, aksi ke baris judul); tahap 3 Beranda/Pengaturan (kartu menyamping, latar Synthwave). Standar: sentuh >= 48dp.

## [RESUME POINT] Batch 925
BUG panel dua-sisi gepeng di HP landscape -> CI BELUM dijalankan -> NEXT: CI; HP: landscape (mini player, Now Playing penuh); tablet tetap dua panel.

## [RESUME POINT] Batch 924
FEAT bar 10 tema tahap 2 (mini player) -> CI BELUM dijalankan -> NEXT: CI; HP: mini player tiap tema (tombol, geser-tutup, font besar, landscape).

## [RESUME POINT] Batch 923
FIX tabrakan teks/hiasan & sudut sampul (video HP: 922 terpasang, 10 tema tampil) -> CI BELUM dijalankan -> NEXT: CI; cek HP; lalu tahap 2 `ui/MiniPlayerBar.kt`.

## [RESUME POINT] Batch 922
FEAT bar lurus-3D (ACC user) -> CI BELUM dijalankan -> NEXT: CI; HP: widget 1 baris tiap tema vs pratinjau ACC; lalu tahap 2 `ui/MiniPlayerBar.kt`.
[BREADCRUMBS] KEY_FILE: `BarSkin.kt` (geometri, panel, tombol), `BarScenery.kt` (satuan pratinjau, kapsul=158).

## [RESUME POINT] Batch 921
FIX detail bar hilang/menabrak bingkai (tangkapan HP) -> CI BELUM dijalankan -> NEXT: CI; HP: tangkapan widget 1 baris tiap tema vs gambar ACC; lalu tahap 2 `ui/MiniPlayerBar.kt`.
[BREADCRUMBS] GOTCHA: widget 1 baris HP user ~306x65dp; jangan sembunyikan hiasan berdasarkan ambang lebar.

## [RESUME POINT] Batch 920
FIX CI run 879 (`WidgetUpdater` lingkup `wellRes`/`wellTint`) -> CI BELUM dijalankan -> NEXT: CI hijau; HP: widget 1 baris tiap tema; lalu tahap 2 `ui/MiniPlayerBar.kt`.
[BREADCRUMBS] GOTCHA: membungkus blok lama dengan `if/else` = periksa deklarasi yang dipakai di bawahnya.

## [RESUME POINT] Batch 919
FEAT bar 10 tema (ACC gambar user) tahap 1 = widget satu baris -> CI BELUM dijalankan -> NEXT: CI; HP: widget 1 baris di tiap tema; lalu tahap 2 = `ui/MiniPlayerBar.kt` (desain sama + prev/next).
[BREADCRUMBS] KEY_FILE: `widget/BarSkin.kt`. GOTCHA: konstanta dp BarSkin wajib sama dengan `widget_player_bar.xml`.

## [RESUME POINT] Batch 918
FIX kliping rounded widget di semua skin (`paintSafe`) + hiasan sudut bawah menyesuaikan tinggi (Quiet, Tactile, Phosphor) -> CI BELUM dijalankan -> NEXT: CI; HP: ubah ukuran widget (pendek/tinggi) di tiap tema; lalu pratinjau Liquid Glass.
**Justifikasi >2 berkas (918):** pengaman berlaku untuk seluruh skin.
[BREADCRUMBS] KEY_FILE: `widget/CrtWidgetSkin.kt` (`cardRadius`, `cornerFit`, `paintSafe`). Bingkai widget baru WAJIB lewat `paintSafe`.

## [RESUME POINT] Batch 917
FIX emblem Phosphor 916 ditolak ("coretan anak kecil") -> diganti instrumen presisi -> CI BELUM dijalankan -> NEXT: CI; HP; lalu pratinjau Liquid Glass.
[BREADCRUMBS] GOTCHA (selera user): ornamen = garis tipis tajam, jarak seragam, sepusat struktur, angka sejajar; TANPA zigzag/bentuk acak/pendar tebal, tanpa kesan tempelan.

## [RESUME POINT] Batch 916
FEAT Phosphor CRT B "Pusat Radar" dikunci user + emblem garis asimetris -> CI BELUM dijalankan -> NEXT: CI; HP: widget & bubble; lalu pratinjau Liquid Glass (user menolak hiasan yang terkesan tempelan: ornamen harus lahir dari struktur).
**Justifikasi >2 berkas kode (916):** `BakedSkin` mendapat anggota + `mainGlyph`.
[BREADCRUMBS] KEY_FILE: `widget/PhosphorSkin.kt`. Sisa: Liquid Glass, Aurora, Space, Klein, Synthwave.

## [RESUME POINT] Batch 915
FEAT Quiet Luxury P2 "Segel Marun" dikunci user (widget: segel + pita; bubble: segel + kilauan emas, TANPA pita) -> NEXT: CI; HP: widget & bubble; lalu pratinjau Phosphor CRT.
[BREADCRUMBS] KEY_FILE: `widget/QuietLuxurySkin.kt` (`waxSeal`, `ribbons`, `glints`).

## [RESUME POINT] Batch 914
FEAT Quiet Luxury A1 (ACC) -> NEXT: CI; HP: harpa & bubble; lalu pratinjau Phosphor CRT.
**Justifikasi >2 berkas kode (914):** skin baru menambah anggota `BakedSkin`.
[BREADCRUMBS] GOTCHA: identitas Quiet Luxury = `SKEU_DARK_LITE`.

## [RESUME POINT] Batch 913
FIX CI run 873 (TactileSkin:196) -> NEXT: CI hijau; HP: Tactile vs pratinjau v5; lalu pratinjau Quiet Luxury.
[BREADCRUMBS] GOTCHA: RadialGradient dua lingkaran hanya menerima LongArray warna.

## [RESUME POINT] Batch 912
FEAT Tactile v5 (ACC) -> NEXT: CI; HP: bandingkan widget+bubble dengan pratinjau; lalu pratinjau Quiet Luxury.
[BREADCRUMBS] GOTCHA: koordinat TactileSkin = ukuran acuan pratinjau (konstanta DESIGN_*).

## [RESUME POINT] Batch 911
FEAT Tactile Amplifier (ACC E) -> NEXT: CI; HP: widget+bubble Tactile; lalu pratinjau Quiet Luxury.
**Justifikasi >2 berkas kode (911):** kontrak skin panggang (`BakedSkin`) berubah.
[BREADCRUMBS] KEY_FILE: `widget/BakedSkin.kt`, `widget/TactileSkin.kt`.

## [RESUME POINT] Batch 910
FEAT Apple Sutra Biru (ACC C) -> NEXT: CI; HP: widget+bubble Apple; lalu pratinjau Tactile.
**Justifikasi >2 berkas kode (910):** skin baru menyambung widget & bubble.
[BREADCRUMBS] KEY_FILE: `widget/AppleSkin.kt`, `BakedSkinDrawable` di `widget/KotaNadaSkin.kt`.

## [RESUME POINT] Batch 909
FIX chevron bubble samar (908 diterima user di HP) -> NEXT: CI; HP: chevron; lalu pratinjau Apple.
[BREADCRUMBS] KEY_FILE: `bubble/FloatingBubbleService.kt` (`applyKotaNadaSkin`).

## [RESUME POINT] Batch 908
FIX tombol jumbo/offset -> NEXT: CI; HP: widget bawaan penuh; lalu pratinjau Apple.
[BREADCRUMBS] GOTCHA: tombol jangan dilukis di bingkai (ukuran launcher beda); pakai `keyFace`.

## [RESUME POINT] Batch 907
FIX tangkapan HP v906 (judul menabrak emblem, sampul bingkai dobel) -> NEXT: CI; HP: judul panjang; lalu pratinjau Apple.
[BREADCRUMBS] GOTCHA: padding kanan `widget_well` menyisakan ruang emblem; `EMBLEM_END_DP` di WidgetUpdater.

## [RESUME POINT] Batch 906
FEAT skin bawaan Kota Nada (ACC B) -> kompilasi/tes/perangkat BELUM -> NEXT: CI; HP: widget + bubble bawaan; lalu pratinjau Apple.
**Justifikasi >2 berkas kode (906):** skin baru + sambungan widget & bubble + buang kode mati.
[BREADCRUMBS] KEY_FILE: `widget/KotaNadaSkin.kt`. GOTCHA: urutan tema Apple -> Tactile -> Quiet Luxury -> Phosphor CRT menunggu ACC per tema.

## [RESUME POINT] Batch 905
REFACTOR pemilih skin + hub -> CI BELUM dijalankan di sandbox -> NEXT: CI; HP: pilih skin widget & bubble, font besar, 9 tema.
**Justifikasi >2 berkas kode (905):** param `accent` di SettingsNavRow (kontrak).
[BREADCRUMBS] WHY: tombol sasaran yang mirip tombol skin = ambigu. KEY_FILE: `ui/SurfaceSkinHub.kt`.

## [RESUME POINT] Batch 904
REFACTOR hierarki/simetri UI Personalisasi + mini player + handle bubble -> CI BELUM dijalankan di sandbox -> NEXT: CI; HP: kisi skin (font besar), tepi mini player, handle di tepi layar.
**Justifikasi >2 berkas kode (904):** tiga kejanggalan visual di layar berbeda.
[BREADCRUMBS] KEY_FILE: `ui/SurfaceSkinHub.kt`.

## [RESUME POINT] Batch 903
FIX pembatas pelat judul Synthwave -> CI BELUM dijalankan di sandbox -> NEXT: CI; HP: bingkai judul widget penuh.
[BREADCRUMBS] WHY: "pembatas marquee" = bingkai pelat judul (bukan hanya `|` antar putaran). KEY_FILE: `widget/SynthwaveSkin.kt` (`titleFrame`).

## [RESUME POINT] Batch 902
FIX kotak bayangan bubble + bayangan/pemisah marquee + kilauan -> CI BELUM dijalankan (897-901 juga) -> NEXT: CI; HP: tepi bubble, judul berjalan (garis pemisah), 9 tema.
**Justifikasi >2 berkas kode (902):** tiga laporan screenshot terpisah.
[BREADCRUMBS] GOTCHA: elevation di overlay WRAP_CONTENT terpotong jadi kotak; jangan dipasang lagi.

## [RESUME POINT] Batch 901
FIX Synthwave kode != pratinjau -> CI BELUM dijalankan (897-900 juga) -> NEXT: CI; HP: widget beberapa ukuran + bubble, bandingkan screenshot.
[BREADCRUMBS] KEY_FILE: `widget/SynthwaveSkin.kt`. GOTCHA: ambang sela kanan harus lolos di 310dp.

## [RESUME POINT] Batch 900
FEAT detail asimetris Synthwave -> CI BELUM dijalankan (897-899 juga) -> NEXT: CI; HP: widget penuh Synthwave, pastikan detail tak tertutup tombol/judul.
[BREADCRUMBS] KEY_FILE: `widget/SynthwaveSkin.kt` (`clouds`, `SPARK`).

## [RESUME POINT] Batch 899
FIX Synthwave: palem uncanny + grafiti ditolak -> lukisan/emblem asimetris -> CI BELUM dijalankan (897-898 juga) -> NEXT: CI; HP: widget & bubble Synthwave.
[BREADCRUMBS] WHY: user: "lukisan/emblem", BUKAN grafiti/coretan. KEY_FILE: `widget/SynthwaveSkin.kt` (`CROWN`, `TRUNK`).

## [RESUME POINT] Batch 898
FEAT Synthwave opsi B dikunci user + grafiti (9/9 tema selesai) -> CI BELUM dijalankan (897 juga) -> NEXT: CI; HP: widget penuh/ringkas/bubble/lencana Synthwave.
**Justifikasi >2 berkas kode (898):** skin baru + pemilih.
[BREADCRUMBS] KEY_FILE: `widget/SynthwaveSkin.kt`. GOTCHA: `when` identitas kini lengkap, jangan tambah `else`.

## [RESUME POINT] Batch 897
FIX SpotBugs terakhir (CI #317: 773 tes, sisanya lulus) -> CI BELUM dijalankan -> NEXT: user pilih pratinjau Synthwave A/B/C, lalu `widget/SynthwaveSkin.kt` (tahap 9/9); uji HP sentuhan bubble 896.
[BREADCRUMBS] GOTCHA: hasil `zipWithNext`/`map` yang dibuang = UC_USELESS_OBJECT.

## [RESUME POINT] Batch 896
FIX salah sentuh bubble (open app hanya lingkaran sampul) + dugaan 2 temuan SpotBugs -> CI BELUM dijalankan (890-895 juga) -> NEXT: CI; kirim `laporan-untuk-claude.txt`; HP: tap sampul/celah/tepi pill, geser dari badan pill, tap ganda lencana.
**Justifikasi >2 berkas kode (896):** dua permintaan terpisah (bubble; 2 berkas SpotBugs).
[BREADCRUMBS] WHY: user: hanya bagian dalam sampul yang boleh membuka app (membatalkan area lebar Batch 472). KEY_FILE: `bubble/FloatingBubbleService.kt` (`isInCircle`).

## [RESUME POINT] Batch 895
FIX handle bubble Klein tersamar + warna pucat -> CI BELUM dijalankan (890-894 juga) -> NEXT: CI; HP: lencana di tepi kiri/kanan (diam & redup), chevron pill, warna app/widget; lalu pratinjau Synthwave.
**Justifikasi >5 berkas (895):** token warna lintas lapisan + handle bubble + tes pengunci nilai.
[BREADCRUMBS] WHY: user: kalem BUKAN pucat (jaga saturasi). KEY_FILE: `bubble/FloatingBubbleService.kt` (`kleinHandle`). GOTCHA: lencana tepi hanya ~5dp terlihat (EDGE_CLIP_FRACTION 0,9).

## [RESUME POINT] Batch 894
FEAT Klein kalem + tema in-app diseragamkan dengan widget/bubble -> CI BELUM dijalankan (890-893 juga) -> NEXT: CI; HP: Klein terang & gelap (latar, tile, mini player, Now Playing), widget, bubble; lalu pratinjau Synthwave.
**Justifikasi >5 berkas (894):** perubahan identitas lintas lapisan (token, sudut, latar, tombol putar, skin) + tes pengunci nilai.
[BREADCRUMBS] WHY: user: kontras kalem & seragam widget. KEY_FILE: `ui/theme/Color.kt`, `widget/KleinSkin.kt`. GOTCHA: komentar hex lama di Color.kt = riwayat.

## [RESUME POINT] Batch 893
FIX Klein disamakan dengan pratinjau (balok, arsir, kisi, kepala panah) -> CI BELUM dijalankan (890-892 juga) -> NEXT: CI; HP: Klein vs pratinjau; lalu pratinjau Synthwave (9/9).
[BREADCRUMBS] KEY_FILE: `widget/KleinSkin.kt`. GOTCHA: font judul & ikon digambar widget, tidak bisa dijamin identik.

## [RESUME POINT] Batch 892
FEAT Klein Brutalist (tahap 8/9) diterapkan (user kirim ulang pratinjau + ZIP = dianggap "kunci") -> CI BELUM dijalankan (890-891 juga) -> NEXT: CI; HP: Klein di widget penuh/ringkas/bubble; lalu pratinjau Synthwave (9/9).
**Justifikasi >2 berkas kode (892):** skin baru + pemilih + tombol widget + tombol bubble (bentuk persegi).
[BREADCRUMBS] KEY_FILE: `widget/KleinSkin.kt` (digambar kode, tanpa PNG; acuan 310x150 dan tinggi 62). GOTCHA: widget penuh pelat `widget_well` dibuat bening, pelat digambar skin.

## [RESUME POINT] Batch 891
FEAT Space (tahap 7/9) dikunci user -> CI BELUM dijalankan (890 juga) -> NEXT: CI; HP: Space & Aurora di beberapa ukuran + bubble; lalu pratinjau Klein Brutalist, Synthwave.
**Justifikasi >2 berkas kode (891):** skin baru + helper sprite bersama + tombol widget/bubble.
[BREADCRUMBS] WHY: user: SETIAP tema wajib mengikuti ukuran (berlapis/posisional), dilarang satu gambar utuh diregang/dipotong. KEY_FILE: `widget/SpaceSceneSkin.kt`, `widget/SkinSprites.kt`.

## [RESUME POINT] Batch 890
FEAT Aurora berlapis -> CI BELUM dijalankan -> NEXT: CI; HP: Aurora beberapa ukuran widget; nilai user atas pratinjau Space (tahap 7/9), lalu terapkan bila "kunci".
[BREADCRUMBS] KEY_FILE: `widget/AuroraSkin.kt` (`landscape`). GOTCHA: ukuran acuan 310x150; konstanta LAND/LEFT/RIGHT harus sama dengan kotak panggang sprite (dp x3).

## [RESUME POINT] Batch 889
FEAT Aurora (tahap 6/9) dikunci user + FIX LG -> CI BELUM dijalankan (888 hijau run #310, 773 tes) -> NEXT: CI; HP: widget ~310x150 & bubble vs pratinjau, Play bubble tanpa kotak; lalu pratinjau Space.
**Justifikasi >2 berkas kode (889):** skin baru + loader sprite bersama + tombol widget/bubble + 2 bug LG.
[BREADCRUMBS] KEY_FILE: `widget/AuroraSkin.kt`, `widget/SkinSprites.kt`. GOTCHA: pratinjau wajib pakai ukuran HP (~310x150); ornamen tak boleh melewati batas tombol.

## [RESUME POINT] Batch 888
FEAT Liquid Glass (tahap 5/9) dikunci user -> CI BELUM dijalankan -> NEXT: CI (cek R8/resource shrink `lg_*`); HP: widget penuh/ringkas/bubble vs pratinjau; lalu pratinjau Aurora.
**Justifikasi >2 berkas kode (888):** skin baru + painter butuh `Resources` untuk sprite (3 pemanggil) + tombol widget bening.
[BREADCRUMBS] KEY_FILE: `widget/LiquidGlassSkin.kt`. GOTCHA: sprite = dp x3 pada kanvas 340x176; ubah kotak RectF = panggang ulang. SpotBugs run #309: 2 temuan (ThemeSkinPainter, PhosphorSkin) belum dibereskan.

## [RESUME POINT] Batch 887
FEAT Phosphor CRT (tahap 4/9) dikunci user -> CI BELUM dijalankan (886 juga) -> NEXT: CI; HP: widget penuh/ringkas/bubble; lalu pratinjau Liquid Glass.
[BREADCRUMBS] WHY: simbol tiap tema TIDAK boleh sama dan komposisi asimetris. KEY_FILE: `widget/PhosphorSkin.kt`. Jatah: Liquid Glass=tetesan/gelembung/prisma; Aurora=gunung/cemara/kristal; Space=planet/komet/roket; Klein=balok/silang/panah; Synthwave=matahari/palem/kisi.

## [RESUME POINT] Batch 886
FEAT Quiet Luxury (tahap 3/9) dikunci user -> CI BELUM dijalankan -> NEXT: CI; HP: pas/tidaknya pigura & medali di widget penuh, ukuran lain, bubble; lalu pratinjau Phosphor CRT.
**Justifikasi >2 berkas kode (886):** skin baru + pemilih + penerusan area isi widget + warna Play.
[BREADCRUMBS] KEY_FILE: `widget/QuietLuxurySkin.kt`. GOTCHA: posisi ornamen mengikuti `widget_player.xml` (baris 62 + 4 + 40dp); ubah layout = ubah konstanta.

## [RESUME POINT] Batch 885
FEAT Tactile opsi A (tahap 2/9) + pelat judul pekat -> CI BELUM dijalankan -> NEXT: CI, HP: judul berjalan di 9 skin; lalu pratinjau 3 opsi Quiet Luxury.
**Justifikasi >2 berkas kode (885):** berkas skin baru + pemilihnya + pelat judul (permintaan user berlaku semua skin).
[BREADCRUMBS] WHY: user: keterbacaan judul utama. GOTCHA: tint SRC_IN mempertahankan alfa drawable, jadi perlu `widget_well_skin`.

## [RESUME POINT] Batch 884
FEAT Apple opsi B dikunci user -> CI BELUM dijalankan -> NEXT: CI + screenshot HP; lalu tema 2/9 Tactile (bentuk sendiri, tak simetris, pratinjau dulu).
[BREADCRUMBS] WHY: user pilih B; A/C terasa uncanny (hindari tiruan benda realistis: lensa, roda gigi). GOTCHA: judul widget penuh sampai tepi kanan; tombol ringkas di kanan.

## [RESUME POINT] Batch 883
FEAT skin unik per tema, tahap 1/9 Apple -> CI BELUM dijalankan -> NEXT: nilai user, lalu 884 Tactile, Quiet Luxury, Phosphor CRT, Liquid Glass, Aurora, Space, Klein Brutalist, Synthwave (satu berkas per tema).
[BREADCRUMBS] KEY_FILE: `widget/AppleSkin.kt`; dipilih di `ThemeSkinPainter`. Tema lain masih `Engraver`.

## [RESUME POINT] Batch 882
FEAT skin ukir serius (ganti gambar kartun 880/881) -> CI BELUM dijalankan -> NEXT: CI; HP: medali vs judul/tombol, tiap ukuran widget, bubble.
[BREADCRUMBS] WHY: user menolak gaya kekanakan. KEY_FILE: `widget/ThemeSkinPainter.kt` (`Engraver`).

## [RESUME POINT] Batch 881
FEAT emblem tema + ornamen Play bubble -> CI BELUM dijalankan -> NEXT: CI; HP: apakah emblem tertutup judul/tombol di tiap ukuran, teks terbaca (screenshot dari user).
[BREADCRUMBS] KEY_FILE: `widget/ThemeSkinPainter.kt` (`emblem`, `ornament`). CI 880 belum dilaporkan.

## [RESUME POINT] Batch 880
FEAT bingkai gimmick 9 tema (widget + bubble) -> CI BELUM dijalankan -> NEXT: CI; HP: tiap tema di widget semua ukuran, bubble pill + minimized.
[BREADCRUMBS] WHY: user ingin bingkai tema, BUKAN latar ramai. GOTCHA: gimmick hanya di pita tepi 5-7dp. CI 879 hijau (773 tes).

## [RESUME POINT] Batch 879
FIX skin kosong (motif tertutup konten) + tab kaku (jeda kosong) -> CI BELUM dijalankan -> NEXT: CI; HP: skin 9 tema di widget + bubble (teks terbaca?), tap/usap 3 tab, gpu p90.
**Justifikasi 3 berkas kode (879):** dua bug terpisah (host tab; painter + tombol bubble).
[BREADCRUMBS] GOTCHA: pojok widget/bubble tertutup tombol; dekor harus menyebar ke seluruh permukaan. CI 878 hijau (773 tes).

## [RESUME POINT] Batch 878
FEAT tab fade satu halaman + skin widget/bubble bermotif -> CI BELUM dijalankan -> NEXT: CI; HP: usap/tap 3 tab (posisi gulir pulih, Beranda tak berkedip), skin 9 tema di widget semua ukuran + bubble, gpu p90 `settings/SPACE` & `settings/AURORA` (sebelum: hingga 29 ms).
**Justifikasi >5 file (878):** kontrak `SkinPalette` + penggantian pager + perbaikan ArchUnit.
[BREADCRUMBS] KEY_FILE: `ui/TabFadeHost.kt`, `widget/ThemeSkinPainter.kt`. GOTCHA: hanya satu tab tersusun; state tab lewat `SaveableStateHolder`.

## [RESUME POINT] Batch 877
FEAT latar Space/Aurora/Phosphor bergradien + statis -> CI BELUM dijalankan -> NEXT: CI, lalu HP: tampilan 3 latar + gpu p90 saat gulir.
**Justifikasi >5 file (877):** tiga latar, dua pemasang Aurora, dua tes penjaga.
[BREADCRUMBS] WHY: user ingin gradasi tanpa gerak. GOTCHA: gradien kini boleh di kode, tetap dilarang di drawable.

## [RESUME POINT] Batch 876
REVERT latar Space/Aurora/Phosphor ke v872 -> CI BELUM dijalankan -> NEXT: CI, lalu HP: tiga latar + hub skin 875.
**Justifikasi >5 file (876):** salin balik berkas latar berikut tes penjaganya.
[BREADCRUMBS] GOTCHA: onboarding, bilah tab, skin bubble/widget, drawable versi 873 TIDAK di-revert.

## [RESUME POINT] Batch 875
FEAT hub skin widget/bubble -> CI BELUM dijalankan -> NEXT: CI, lalu HP: tukar skin saat bubble aktif; widget semua ukuran; balik ke Bawaan. Revert latar TERTUNDA: sumber pra-perubahan tak ada di ZIP, tunggu user (v872 = Space/Aurora/Phosphor, v867 = adegan Batch 868).
**Justifikasi >5 file (875):** kontrak baru dipakai widget, bubble, dan Pengaturan.
[BREADCRUMBS] KEY_FILE: `data/SurfaceSkinStore.kt`. GOTCHA: tint widget wajib di-null-kan untuk Bawaan.

## [RESUME POINT] Batch 874
FIX kompilasi CI run 845 (`SpaceCosmos.kt`: import `max`) -> CI BELUM dijalankan -> NEXT: CI (tes v873 belum pernah jalan), lalu daftar uji HP Batch 873.
[BREADCRUMBS] GOTCHA: pembersihan import harus dicek terhadap pemakaian yang tersisa.

## [RESUME POINT] Batch 873
FEAT hub Pengaturan ramping, ubin Library 67%, UI statis tahap 4 -> CI BELUM dijalankan -> NEXT: CI; HP: widget, bubble, latar Space/Aurora/Phosphor, geser bilah tab.
**Justifikasi >5 file (873):** tahap 4 menyentuh semua hiasan bergradien/beranimasi.
[BREADCRUMBS] GOTCHA: `DecorBudgetTest` kini melarang gradien + jam frame. Tertunda: Quiet Luxury mode terang/widget/lock screen. Shimmer `SharedComponents` (izin lama) tidak diubah.

## [RESUME POINT] Batch 872
FEAT Pengaturan 3 hub kategori + ubin Library 50% (`surface`, semua tema) -> CI BELUM dijalankan -> NEXT: CI, lalu HP: hub -> kategori -> detail -> Kembali.
[BREADCRUMBS] KEY_FILE: `ui/SettingsPages.kt` (`parent` = hirarki kembali). Tertunda: UI statis tahap 4; Quiet Luxury terang/widget/lock screen.

## [RESUME POINT] Batch 871
FIX 2 tes penjaga gagal CI run 842. FEAT daftar Batch 807 tuntas (mode padat, cari di area jempol; "ke lagu diputar" sudah 849). Bentuk tombol/panel/sampul kini per tema (`ThemeShapeRoles.kt`) -> CI BELUM dijalankan -> NEXT: CI, lalu HP: keyboard vs kolom cari bawah, mode padat, bentuk di 9 tema.
Masih tertunda: UI statis tahap 4; Quiet Luxury mode terang/widget/lock screen.
**Justifikasi >5 file (871):** permintaan user berlaku di seluruh tema dan layar Library.
[BREADCRUMBS] GOTCHA: `consumeWindowInsets(padding)` di Scaffold diperlukan `imePadding` Library.

## [RESUME POINT] Batch 870
FEAT (a) pencegah salah usap tab (`TabSwipeGuard`, slop 3x) (b) baris Library hampir transparan (`LibraryGlassRow.kt`, semua tema) (c) tombol/panel bersudut ikut Synthwave -> BELUM dikompilasi -> NEXT: CI, lalu HP: usap tab datar vs diagonal; baca daftar di tiap tema (terutama Klein + terang).
**Justifikasi >5 file (870):** M3 Button tak membaca `Shapes`, jadi bentuk diteruskan per call site.
[BREADCRUMBS] GOTCHA: `restoreSlop` wajib membungkus isi halaman pager. Kontras dihitung hanya untuk Synthwave.

## [RESUME POINT] Batch 869
FEAT tema Synthwave Noir (identitas ke-9, `synthwave`, selalu gelap) -> dikerjakan, BELUM dikompilasi -> NEXT: CI, lalu HP: pilih tema, cek teks di atas cakram, relief tile, mini player/tab bawah, sampul default.
**Justifikasi >5 file (869):** identitas baru = perubahan kontrak (enum, skema, relief, latar, bentuk, sampul, preview + tes penjaga).
[BREADCRUMBS] GOTCHA: token relief Synthwave dikenali dari warna permukaan PERSIS (`SynthSurfaces`). `primary` = #D468A5 (turunan, demi kontras); #9E2A6B = `primaryContainer`. KEY_FILE: `ui/theme/SynthwaveTheme.kt`, `SynthwaveScene.kt`.

## [RESUME POINT] Batch 868
FEAT latar tema 5/3/2/1 -> `ui/theme/ThemeScenes.kt` dibuat, hanya disimulasikan -> NEXT: CI + nilai di HP (Pratinjau Latar Penuh, lalu layar daftar: teks di atas motif; cek terang + gelap).
**Justifikasi file (868):** `ThemeScenes.kt` (baru, agar penggambar lama tak membengkak), `ThemeOrnaments.kt`, `ThemeOrnamentsTest.kt`.

## Batch 867
FEAT letak mini player + tukar/ikon menu + pratinjau latar -> dikerjakan, belum diverifikasi -> NEXT: CI + uji di HP. Quiet Luxury mode terang/widget/lock screen masih tertunda.
**Justifikasi file (867):** tiga fitur terpisah (FloatingMiniPlayer, SettingsPages, file baru ThemeBackgroundPreview).
FEAT "UI statis, 0 gradien" -> tahap 1-3 selesai -> NEXT tahap 4: `OnboardingScreens`, `BottomNavBar`, animasi Aurora/Space/Phosphor, skin bubble/widget + drawable XML.
[BREADCRUMBS] WHY: user minta semua statis, warna rata bertepi keras. GOTCHA: `DecorBudgetTest` masih mewajibkan `snapshotFlow { gate() }` di `auroraGlow`; ubah tes bersama tahap 4. Window background null: Surface root WAJIB tetap opak penuh. KEY_FILE: `ui/theme/ReliefEngine.kt`, `MainActivity.kt`.

**Justifikasi file (Batch 860):** `MainActivity`, `ReliefEngine`, plus `ThemeOrnamentsTest` + `SettingsPagesTest` (penjaga sumber mengunci kontrak Scaffold lama).

**Justifikasi file (Batch 859):** tahap 3 = `ThemeOrnaments`, `NeuSlider`, `SharedComponents`, `HomeScreen`, `PlaylistHeader`.

**Justifikasi file (Batch 858):** tahap 2 = `AlbumArtHero`, `NowPlayingScreen`, `SettingsComponents`, `LockScreen`, `BlurUtils`.

**Justifikasi file (Batch 857):** kontrak visual Neumorphism tersebar di 5 berkas (`MainActivity`, `TactileDepth`, `NeuSwitch`, `AlbumArtPlaceholder`, `MiniPlayerBar`).

RAM instan sesi kerja — hanya rule AKTIF final. Tanpa histori revisi, kutipan user, atau
kronologi batch. Histori lengkap tiap batch: `CHANGELOG.md`. Ringkasan fitur: `README.md`.
Arsip batch lama: `docs/archive/PROJECT_STATE_ARCHIVE.md` (Batch <=219 + Batch 425-503 [dipindah Batch 523]; Batch 220-424 TIDAK ditemukan di arsip — hanya di `CHANGELOG.md`). Batch 512-783 (paragraf satu-baris catatan/justifikasi) dipindah VERBATIM Batch 794 ke `docs/archive/PROJECT_STATE_ARCHIVE_b512-783.md`.

**ATURAN USER (tetap, Batch 824):** `TERMUX_SCRIPT=NO:python|pkg_install|dependensi_tambahan; cek_penjaga.py cukup di CI/sandbox.` Berlaku untuk semua sesi; mengalahkan catatan lama yang menyuruh menjalankannya di Termux.

**ATURAN USER (tetap):** dilarang keras melampirkan ZIP/file yang hanya berisi perubahan docs; bila sesi tidak menghasilkan perubahan kode, tawarkan pilihan untuk melanjutkan ke tahap mana (minimal beberapa opsi) — tanpa ZIP.

**Justifikasi >5 file (Batch 583-584):** rombak widget + bubble memakai SATU kontrak drawable/bentuk bersama (`widget_background`, `widget_play_button_bg`, kenop `widget_key_bg`, `WidgetUpdater.leafPath/buildArtPlate`) yang dirujuk kedua layar, sehingga mengubah desain/bentuk berarti memperbarui kontrak itu dan kedua konsumennya (`WidgetUpdater.kt`, `bubble_mini_player.xml`, `FloatingBubbleService.kt`) sekaligus; Batch 583 = 8 operasi file (5 diubah, 2 baru, 1 dihapus), Batch 584 = 8 file diubah (0 baru); logika runtime baru hanya di `WidgetUpdater.kt` + clip/pelat sampul di `FloatingBubbleService.kt`.

**Justifikasi file (Batch 798):** komponen baru butuh `widget/PillNudgeActivity.kt` + `widget/WidgetUpdater.kt` + manifest; `util/DumpsysCollector.kt` hanya melebarkan filter log pil.

**Justifikasi file (Batch 803):** `util/DecorBudget.kt` (logika verifikasi) + `util/FrameMonitor.kt` (hanya teks log pengembalian) + `util/DecorBudgetTest.kt` (tes).

**Keputusan aktif (Batch 803) — Governor dekorasi:** log 18/12 (X6850) menunjukkan gpu p90 ~10-14,5 ms di level penuh/ringan/minimal (ui 1-4 ms) = beban GPU BUKAN dari ornamen yang bisa dimatikan Governor. Penurunan kini diverifikasi (2 rentetan GPU-terikat sesudahnya, gpu p90 harus turun >= 15%); gagal -> level dikembalikan + blokir 30 mnt (`DecorBudget.blockDropsUntil`, hidup lintas Governor). NOT VERIFIED: kompilasi Android, CI, perangkat.

**Log 18/12 05:33 (ekspor pid 6883, setelah pasang APK run776):** `dead thread` 0 kali sesudah pembaruan (12 kali di pid v801 sebelum pembaruan; jendela sesudahnya ±30 dtk, belum konklusif). [DIKOREKSI Batch 804: kapsul 05:31:12/05:32:25 di X6850 = kapsul TIMER sistem, BUKAN SONIX; 0 entri MEDIA_PLAYER di semua log X6850.]

**Justifikasi file (Batch 809):** hanya `ui/SharedComponents.kt` (perbaikan CI v808: penjaga animasi tak berhingga). Aturan proses: sebelum mengemas, jalankan lokal SEMUA tes penjaga sumber yang menyentuh berkas yang diubah (`DecorBudgetTest` memindai seluruh `ui/`: animasi tak berhingga maks 2 di `SharedComponents.kt`; loop `withFrameNanos` hanya PhosphorCrtMotion/SpaceCosmos).

**Justifikasi file (Batch 808):** `ui/Utils.kt` (`bouncyPress`) + `ui/SharedComponents.kt` (shimmer) + `test/ui/RecompositionGuardTest.kt` (baru; rumah penjaga audit recomposition berikutnya). CI #234 = v807: 773 tes, SpotBugs 1 lama.

**Audit recomposition (bertahap):** tahap 1 selesai (v808). Sudah beres sebelumnya: stabilitas List/Uri (config), `collectAsStateWithLifecycle`, baca scroll di fase layout. Tahap berikutnya (urut): (2) `ShimmerBrush()` di `HomeScreen.kt:424` -> pola `shimmerBackground`; (3) `contentType` pada LazyColumn campuran (`SongListView`: baris Putar/strip/lagu; `HomeScreen`); (4) `animatedAccent` (`MiniPlayerBar`, `NowPlayingScreen`) baca di komposisi tapi jarang berubah -> periksa saja; (5) alokasi `Brush`/`Shape` di badan composable pada baris daftar.

**Justifikasi file (Batch 807) — 4 berkas kode + 1 tes (fitur baru atas permintaan user "kerjakan paket"):** `ui/LibraryRail.kt` (baru, logika murni + komposabel), `ui/LibraryLists.kt` (integrasi di `SongListView`), `ui/LibraryScreen.kt` (data terakhir diputar), `test/ui/LibraryRailTest.kt`. Keputusan: rel A-Z mengikuti huruf pemisah yang sudah ada (Judul/Artis/Album); strip teks saja (tanpa sampul) agar ringan; batas tampil rel >= 30 lagu & >= 3 huruf. Ide yang belum dikerjakan: mode padat, kolom cari di area jempol, tombol "ke lagu yang diputar".

**Justifikasi file (Batch 806):** `util/FrameMonitor.kt` (+objek `FrameScreenLabel`, `layar=` di baris FrameStats) + `MainActivity.kt` (satu `SideEffect` + impor). CI #232 = v805: 766 tes, SpotBugs 1 (hanya `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0, lama).

**Justifikasi file (Batch 805):** hanya `util/DecorBudget.kt` (perbaikan SpotBugs). CI #231 = Batch 803: 766 tes lulus, SpotBugs 3 (2 baru dari 803 -> diperbaiki 805; `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0 lama, tak tereproduksi lokal).

**Justifikasi file (Batch 804):** `playback/PlaybackService.kt` (`SongArtBitmapLoader`) + `playback/MediaSessionRegistrationTest.kt` (tes pemindai sumber).

**Keputusan aktif (Batch 804) — pil Dynamic Bar, perangkat kedua X6850:** X6855 (kapsul normal) vs X6850 (kapsul kosong/hitam, 0 entri `MEDIA_PLAYER`; versi plugin `Dy(260902)` sama). Sisi aplikasi identik (sesi PLAYING, notifikasi MediaStyle id 1001 sama, PillNudge + `playMedia:true` sama). Beda yang terbukti: lagu di X6850 tanpa sampul tertanam -> `SongArtBitmapLoader` gagal (15 kali) -> notifikasi tanpa gambar; X6855 0 kegagalan. Panjang judul bukan penyebab (diuji user). Perbaikan: gambar pengganti saat sampul gagal. Hipotesis, BELUM terbukti. Bila kapsul X6850 tetap kosong dengan lagu BERSAMPUL: ekspor log dengan `Log pil (Shizuku)` + `Jendela layar` dicentang (log 18/12 06:22 hanya mencentang "Jejak pil: tunda 15 dtk", tanpa baris Dy) lalu cari sebab di sisi sistem/pengaturan Dynamic Bar X6850.

**Log 18/12 05:20 (X6850, v801):** `Handler ... on a dead thread` dari `HardwareRendererObserver` setelah `FrameMonitor.stop()` -> Batch 802: satu thread seumur proses, tak pernah `quit`. Tak ada entri `MEDIA_PLAYER` di log pil X6850, TETAPI belum konklusif (jendela ±4 dtk setelah Putar widget, kapsul TIMER aktif, jejak tunda 15 dtk tak dicentang). `onTaskRemoved` FloatingBubbleService ikut terpanggil saat PillNudge menutup (pesan log menyesatkan, tanpa dampak).

**Temuan log 18/12 (Batch 801, menggantikan catatan 798/799):** pil muncul pada 2/2 uji Putar widget dari jeda di launcher (`updateMediaMap playMedia:true` -> `add and show Capsule` ±1,4 dtk setelah ketuk) dengan `PillNudgeActivity` aktif -> nudge DIPERTAHANKAN (tanpa uji A/B: belum terbukti nudge atau `addSession` v796 penyebabnya). Kapsul disembunyikan saat SONIX terlihat; saat dijeda hilang setelah ±5 dtk (perilaku XOS).

**Justifikasi file (Batch 797):** `util/DumpsysCollector.kt` (jejak pil) + `playback/PlaybackService.kt` (1 anotasi `@Volatile`: 2 temuan SpotBugs dari Batch 796).

**Justifikasi file (Batch 796):** 2 berkas kode = `playback/PlaybackService.kt` + `playback/MediaSessionRegistrationTest.kt` (tes baru).

**Keputusan aktif (Batch 796) — pil Dynamic Bar dari kontrol eksternal:** pil dipicu notifikasi media Media3, yang hanya dipasang untuk sesi yang terdaftar di service. Media3 1.10.1 (sumber dibaca) mendaftarkan sesi hanya saat controller bind atau intent aksi Media3; aksi kustom widget tidak. Kini `addSession` dipanggil di `onCreate`; `onUpdateNotification` menahan permintaan non-foreground selama placeholder aktif. NOT VERIFIED: kompilasi Android, CI, perangkat.

**Terbuka:** SpotBugs `SA_FIELD_SELF_COMPUTATION` HomeModels.kt:0 (satu-satunya temuan CI #228; tak tereproduksi lokal, jangan diubah tanpa bukti); gpu p90 ~10-14,5 ms di semua level dekorasi (log 18/12): sumber beban GPU non-dekor belum diketahui, baris FrameStats kini memuat `layar=` (Batch 806): baca log berikutnya per layar.

**Justifikasi file (Batch 837):** `PlayerViewModel.kt` (tick), `NowPlayingScreen.kt` (bilah posisi), `LibraryScreen.kt` (poles).

**Justifikasi file (Batch 838):** permintaan 2 fitur: `FloatingMiniPlayer.kt` + `MainActivity.kt` (mengambang); `GuidePage.kt` + `SettingsPages.kt` + `SettingsScreen.kt` + `OnboardingHintStore.kt` (panduan).

**Justifikasi file (Batch 840):** `ReliefEngine.kt` + `TactileDepth.kt` (mesin tile bersama semua tema), `LibrarySearch.kt` (dock), `FloatingMiniPlayer.kt` (kebocoran gestur).

**Justifikasi file (Batch 841):** `GestureGuard.kt` (baru) + 3 konsumen: `FloatingMiniPlayer.kt`, `LibraryRail.kt`, `PlaylistScreen.kt`.

**Aturan gestur:** kontrol geser vertikal di bawah tab (Beranda/Perpustakaan/Pengaturan) wajib `blockParentHorizontalSwipe()`.

**Keputusan aktif (Batch 842):** mesin relief mengikuti `Core 3D Relief Engine Pure v2` (vertikal murni, tangga dinding 3 tingkat).

**Justifikasi file (Batch 845):** `ReliefEngine.kt` (semua ubin), `SettingsSections.kt` (keadaan pemilih tema).

[RESUME POINT: REFACTOR tab -> HorizontalPager v852, NOT VERIFIED -> NEXT: cek CI v852; uji perangkat: usap 3 tab, tap/geser bilah, tombol kembali, buka Now Playing lalu kembali, sub-halaman Pengaturan, tab terakhir setelah app ditutup]

**Justifikasi file (Batch 852):** `MainActivity.kt` (pager) + `SettingsScreen.kt` (handler kembali hanya saat halaman tampil) + `LastTabStore.kt` (+ hapus tesnya).

**Justifikasi file (Batch 851):** `MainActivity.kt` (transisi) + `LibraryRail.kt`/`LibraryLists.kt` (luncuran) + `LibraryRailTest.kt`.

**Justifikasi file (Batch 850):** `LibraryLists.kt` (animasi) + `MusicRepository.kt` (query genre) + `PlayerViewModel.kt` (publikasi awal).

**Justifikasi file (Batch 849):** `LibraryRail.kt` (komposabel + logika) + `LibraryLists.kt` (integrasi) + `LibraryRailTest.kt`.

**Justifikasi file (Batch 834):** `LibraryScreen.kt` + `LibrarySearch.kt` (dock); `PermissionEngineDashboard.kt` + `EngineInstrumentationPanel.kt` (isolasi detektDebug, SpotBugs).

**Justifikasi file (Batch 831):** satu kontrak visual widget: skin, ukur judul di `WidgetUpdater`, 4 drawable, 5 layout, tes; plus `PermissionEngineDashboard.kt` (tampilan panel).

**Justifikasi file (Batch 828):** `ui/PermissionEngineDashboard.kt` (baru) + `ui/SettingsPages.kt` + `ui/SettingsScreen.kt` (kontrak halaman bertambah) + `SettingsPagesTest.kt`.

**Justifikasi file (Batch 827):** permintaan user "matikan regang + opsi B": satu pembungkus baru dipakai 15 panel (ubah 1 baris per berkas) + polesan RingtoneCutter/Home/Kontrol Lanjutan + hapus kode mati.

**Justifikasi file (Batch 826):** `ui/NowPlayingDock.kt` (baru) + `ui/NowPlayingScreen.kt` + `ui/AdvancedControlsSheet.kt` + `PlaybackSheetsTest.kt` (kontrak baris berubah) + `update/UpdateManager.kt` (temuan SpotBugs).

**Justifikasi file (Batch 825):** `update/SessionInstaller.kt` (baru) + `update/UpdateManager.kt` + `ui/UpdateCheckSheet.kt` + `AndroidManifest.xml` (receiver/izin) + `MainActivity.kt` (snackbar).

**Justifikasi file (Batch 823):** `ui/HomeScreen.kt` + `ui/HomeModels.kt` + `MainActivity.kt` (kontrak callback HomeScreen berubah) + `test/ui/HomeShortcutsTest.kt`.

**Justifikasi file (Batch 813):** 4 berkas kode (`PlaybackService.kt`, `HomeScreen.kt`, `LyricsSheet.kt`, `VaultSheet.kt`) + `detekt.yml`: satu perbaikan kecil per temuan CI.

## ⛔ ATURAN KERAS — ZIP DILARANG DOCS-ONLY (instruksi eksplisit user, Batch 679; berlaku permanen)
User (Batch 679, setelah v678 yang docs saja): "dilarang keras menyiapkan file zip yang berisikan docs only. wajib terapkan perbaikan yang tersedia dan debugging jika dirasa belum sempurna!!"
- Tiap ZIP yang dikirim WAJIB memuat >= 1 perubahan source/test/config NYATA (bukan hanya `PROJECT_STATE.md`/`CHANGELOG.md`/`README.md`/`FILE_MANIFEST.txt`). Docs hanya pelengkap perubahan itu.
- Bila belum ada laporan CI/log baru: tetap audit kode sendiri (jalur baru/`NOT VERIFIED`, guard Android di konstitusi, pola bug nyata), terapkan perbaikan yang ADA, dan debug yang belum sempurna. "Tak ada temuan -> 0 perubahan" BUKAN hasil yang boleh dikirim; cari sampai ada perbaikan nyata yang bisa dijelaskan "terlihat di kode/log DAN punya perbaikan lokal".
- Tetap berlaku: minimum scope (3-5 file; maks 8 hanya utk kontrak data + justifikasi), tanpa mengarang perubahan kosmetik, tanpa API yang tak bisa diverifikasi (sandbox tak punya android.jar; kompiler Kotlin dari `/opt/gradle-*/lib/kotlin-compiler-embeddable` bisa dipakai utk cek sintaks + menjalankan tes JVM murni).

## ✅ STATUS PROYEK: ACTIVE

Catatan sesi lama: `docs/archive/PROJECT_STATE_ARCHIVE_b504-733.md`.

## Item terbuka warisan (dari daftar "belum-terverifikasi" Batch <=503 — daftar lengkap ada di arsip)
- `docs/archive/MANUAL_QA_CHECKLIST.md` — 0/19 item tercentang (audio focus, Bluetooth, lock-screen,
  headset kabel, process death, background playback jangka panjang).
- Pencabutan efek bounce (Batch 581: overscroll bawaan platform + spring default; sisa `NowPlayingScreen.kt:566`) belum
  dikonfirmasi device asli.
- Stutter cold-start tab Library (Batch 582: indeks pencarian + 4 nilai turunan dibuat lazy) belum dikonfirmasi device asli;
  akar masalah TIDAK terbukti (lihat catatan Batch 582 untuk kandidat sisa).
- **BELUM dikonfirmasi (Batch 452, masih berlaku)**: (1) label 3 tab 0 lagi ellipsis di font
  normal; (2) drag flick cepat + tap-tab biasa berhenti TEPAT di tab tujuan, 0 "mundur 1 kolom".
- **BELUM dikonfirmasi (lama)**: regresi warna ikon/label tema Skeu (video user Batch 451 pakai
  tema default/gelap, bukan Skeu). TalkBack tidak bisa dicek dari rekaman visual.

## Aturan sesi aktif
1. Dilarang edit manual `versionCode`/`versionName` di `app/build.gradle.kts` — auto dari jumlah
   commit git. Tiap kirim ZIP wajib sebut nomor batch + ingatkan versionName pasti baru setelah
   `git push`.
2. Box code pesan commit WAJIB tampil di atas heading "Update Harian" tiap respons chat, isi
   penjelasan fitur singkat dari `CHANGELOG.md` batch itu — dilarang angka versi polos saja.
3. Prioritas versi/dependency/komponen paling mutakhir, bukan kompatibilitas OS lama — user tidak
   peduli dukungan Android <12/API 31. Jangan bikin/pertahankan fallback legacy kalau ada opsi
   modern lebih bersih. `minSdk` tidak pernah diubah otomatis — WAJIB konfirmasi eksplisit user.
4. `docs/archive/ARCHIVED_POLISH_AUDIT.md` / `docs/archive/ARCHIVED_MICRO_UIUX_AUDIT.md` = arsip, tidak aktif diikuti.
   `docs/archive/ROADMAP_LIQUID_GLASS_REDESIGN.md` = 100% tuntas, tidak ada item terbuka.
   `docs/QA_CHECKLIST_SONIX_v488.md` (Batch 489) BUKAN arsip — checklist QA eksternal AKTIF.
   Gap previous-3-detik: percobaan Batch 492 GAGAL CI (revert Batch 493), TAPI bump media3
   1.10.1 (Batch 494) + re-add setter (Batch 495) + fix bug lanjutan (Batch 496) **TUNTAS &
   dikonfirmasi device user Batch 497** [koreksi stale Batch 503 — baris ini sempat salah
   mengklaim "masih butuh bump"]. Gap #3 (shuffle anti-repeat-nearby) TUNTAS Batch 498/499/500.
   Gap #6 (filter audio pendek) TUNTAS Batch 501/502. **0 gap kode tersisa** dari roadmap Gap QA
   v488; #4/#5/#7/#8/#9 murni device-QA. Pindahkan ke `docs/archive/` HANYA setelah device-QA
   #4/#5/#7/#8/#9 dikonfirmasi user, ATAU user instruksikan eksplisit tutup sisanya.
5. Nama folder Termux: `~/projects/audioplayer` (lowercase) — FINAL. `rootProject.name` tetap
   `"AudioPlayer"` (hardcoded `settings.gradle.kts`), tidak terikat nama folder/`git remote`.
6. Sektor DITUTUP — jangan proaktif dibuka ulang pada instruksi generik ("next"/"lanjut"); BOLEH
   dieksekusi kalau user beri instruksi eksplisit spesifik minta sektor ini dibuka lagi:
   - **Thread Safety I/O** — Batch 431: audit pola-blocking menyeluruh selesai untuk 70 file di
     luar `ui/` (KECUALI paket `update/`, waktu itu belum disentuh). Batch 432: paket `update/`
     (3 file) disisir — 1 gap ditemukan+fix (`UpdateManager.kt`, Thread→Coroutines), 2 file
     lainnya (`GitHubReleaseChecker.kt`/`UpdateDownloader.kt`) konfirmasi sudah benar. 0 item
     residual diketahui KECUALI pola di luar 9 kategori grep Batch 431 (mis. Room DAO
     non-suspend, kalau ada — belum dicek eksplisit).
   - **compileSdk/targetSdk** — final di targetSdk 36, compileSdk 36. 0 rencana Play Store,
     device user Android 16 (edge-to-edge/predictive back terverifikasi device asli). 0 item
     residual kecuali user eksplisit minta bump API 37 (blocked di migrasi AGP 9.x) atau ada
     temuan baru.
   - **Compose optimization** — `AlbumArt` TUNTAS Batch 429 (`SubcomposeAsyncImage` →
     `AsyncImage`), device asli konfirmasi render normal 0 regresi (Batch 430).
     `DuplicateFinderSheet.kt` `remember` CPU-heavy TUNTAS Batch 431 (pindah `LaunchedEffect` +
     `Dispatchers.Default`), belum diverifikasi device/CI. 0 utang teknis residual lain diketahui
     di sektor ini.

7. Pelajaran proses (MASIH BERLAKU — dipertahankan dari entri Batch <=503 yang diarsipkan; konteks asli di arsip):
   - (Batch 450) Modifier layout yang meniru API resmi WAJIB diverifikasi ke source/dokumentasi asli dulu, jangan diasumsikan.
   - (Batch 461-463) JANGAN ulangi pola "ganti API/sumber baca metrics lagi" tanpa bukti (3x terbukti bukan akar masalah). Logcat generik saja TERBUKTI TIDAK
     CUKUP — WAJIB ada instrumentasi eksplisit di kode DULU; fix berikutnya diputuskan dari data log, bukan teori baru.
   - (Batch 456-458) Permintaan ubah angka "timbul"/persentase tab minimized tanpa kata eksplisit "sembunyi/klip" vs "timbul/kelihatan" -> WAJIB klarifikasi
     arah dulu, jangan tebak ("timbul" = bagian KELIHATAN tab, bukan fraksi klip `EDGE_CLIP_FRACTION`).
   - (Batch 503) Entri `[RESUME POINT]` WAJIB di-cross-check ke catatan batch detail + source, bukan ditelan mentah (pernah basi).
8. Static analysis (Batch 531, instruksi eksplisit user) = FOKUS & NON-BLOCKING: detekt/lintDebug hanya untuk temuan yang bisa diamati + diperbaiki, tidak memblokir apa pun (CI maupun hook), tanpa baseline, `autoCorrect` mati. Batch 549 (user: "Copas aja template nya" — `build_yml.txt`): struktur CI = SALINAN template user: 1 job `build`; static analysis = langkah PALING AKHIR setelah Release terbit, `continue-on-error`, ringkasan anotasi (`::notice::` + `::warning::` utk detekt > 0 / lint error > 0 / lint warning > 0), marker, artifact `SONIX_static_analysis_v<versi>-run<run>` berdiri sendiri (marker + log + laporan mentah, path asli). DILARANG: job terpisah, gate merah/`exit 1`, zip `ci_report`, step perakit/INDEX, `collect-reports`, instrumentation/emulator di CI (Batch 545-548 dicabut). Whitelist ada di Batch 562 (user: "output ci kosong ... seharusnya ada artifact aplikasi dan hasil lintdebug/detekt"): APK kini JUGA artifact tanpa zip (`upload-artifact@v7` `archive: false`, setelah Release; cadangan v4 zip), ringkasan run memuat hasil detekt/lint, `::warning::` bila laporan tak terbentuk; struktur 1 job + larangan di atas TETAP.
   `config/detekt/detekt.yml` + `lint { checkOnly }` (`app/build.gradle.kts`); menambah rule = harus bisa dijelaskan "terlihat di laporan DAN punya perbaikan lokal". Mengembalikan gate ketat butuh instruksi eksplisit user. Whitelist Batch 570 (user: "adaptasi konfigurasi ini kedalam project" + `github-claude-artifact.md`; konstitusi v4.7): SATU workflow TERPISAH `.github/workflows/android-artifact.yml` (laporan SpotBugs SARIF + ArchUnit -> artifact `SONIX_laporan-untuk-claude_run<N>`, NON-BLOCKING, runner sendiri) berdampingan dgn `build.yml`; `build.yml` tetap 1 job tanpa perubahan. Larangan lain di atas (gate merah/`exit 1`, zip `ci_report`, instrumentation) TETAP. Whitelist Batch 575 (user: "pisahkan static analysis untuk digabungkan kedalam pathway laporan untuk Claude run. Biar ringkas"): detekt + lintDebug DIPINDAH dari `build.yml` ke `android-artifact.yml` (task sama: `gradle detekt lintDebug --continue`); langkah static analysis, marker, ringkasan anotasi/`::warning::`, dan artifact `SONIX_static_analysis_v<versi>-run<run>` di `build.yml` DICABUT; hasilnya masuk `laporan-untuk-claude.txt`. `build.yml` kini = build + tes + Release + artifact APK. Pernyataan "static analysis = langkah PALING AKHIR di build.yml" (Batch 549/562 di atas) SUDAH TIDAK BERLAKU.

9. ZIP DILARANG docs-only (Batch 679, instruksi eksplisit user; teks lengkap di bagian "ATURAN KERAS" paling atas): tiap ZIP wajib memuat perbaikan/debugging source/test/config NYATA; audit kode sendiri bila belum ada laporan baru.

## Keputusan arsitektur utama
Ringkasan penuh + alasan: `docs/ARCHITECTURE.md`. Poin paling kritis:
- `PlaybackService` pakai `MediaLibraryService`, **bukan** `MediaSessionService` — prasyarat
  Playback Resumption resmi.
- `AppLogger` lokal murni (bukan Crashlytics/Sentry) — data diagnostik tidak pernah keluar perangkat (INTERNET hanya untuk lirik LRCLIB + cek pembaruan GitHub).
- `PinLockoutPolicy` dipisah dari `AppLockStore` supaya bisa di-unit-test tanpa Context.
- File paling berisiko diubah tanpa cek dokumentasi dulu: `PlaybackService.kt`,
  `AppLockStore.kt`, `app/build.gradle.kts`.

## Struktur package (ringkas)
```
com.rudi.audioplayer/
├── data/      — Store & repository (SharedPreferences/MediaStore), model data (Song, Playlist,
│                SmartPlaylist — rule-based, resolve live via SmartPlaylistEngine)
├── playback/  — PlaybackService (MediaLibraryService), PlayerViewModel, Equalizer, ShakeDetector
├── ui/        — Semua Composable screen & sheet (Home, Library, NowPlaying, Settings, dst.)
├── ui/theme/  — Apple SYSTEM/LIGHT/DARK (utama) + Matte Noir (custom, kebalikan), warna, tipografi
├── util/      — AppLogger (log diagnostik lokal), ApkSignatureChecker
└── widget/    — Home screen widget (PlayerWidgetProvider, WidgetUpdater)
```

## Konvensi penamaan ZIP & versi
`SONIX_vN.zip` melacak nomor batch percakapan (bukan versionName/versionCode) — diperbarui Batch
446 dari `AudioPlayer-batchN-release.zip` lama (branding aktif = SONIX, lihat `app_name`/README;
`AudioPlayer` cuma nama teknis package/rootProject, SENGAJA tetap, lihat "Aturan sesi aktif" #5).
`versionCode`/`versionName` otomatis dari jumlah commit git — TIDAK terkait, TIDAK ikut berubah.
Detail lengkap: `docs/DEVELOPMENT.md` § "Standar Penomoran Versi".
