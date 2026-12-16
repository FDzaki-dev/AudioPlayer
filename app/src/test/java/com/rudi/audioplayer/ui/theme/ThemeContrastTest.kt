package com.rudi.audioplayer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow

/**
 * Batch 744 — gerbang kontras WCAG 2.x untuk SEMUA skema warna yang benar-benar dikirim (`colorsFor`), bukan token mentah.
 * Ambang: 4,5:1 untuk teks isi (1.4.3), 3:1 untuk ikon/komponen antarmuka dan teks besar-tebal (1.4.11). `outline` tidak
 * diuji: dibuat sengaja halus sebagai pemisah dekoratif (bukan batas yang dibutuhkan untuk mengenali kontrol).
 * Menurunkan nilai warna di Color.kt/Theme.kt sampai gagal di sini = teks kembali sulit dibaca.
 */
class ThemeContrastTest {

    private fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val argb = color.toArgb()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    private data class Variant(val label: String, val scheme: ColorScheme)

    private fun variants(): List<Variant> =
        ThemeIdentity.entries.flatMap { id ->
            listOf(true, false).map { dark -> Variant("${id.name}/${if (dark) "gelap" else "terang"}", colorsFor(id, dark)) }
        }

    private fun check(minRatio: Double, pairs: (ColorScheme) -> List<Triple<String, Color, Color>>) {
        val failures = mutableListOf<String>()
        variants().forEach { v ->
            pairs(v.scheme).forEach { (name, fg, bg) ->
                val r = ratio(fg, bg)
                if (r < minRatio) failures += "${v.label}: $name = ${"%.2f".format(r)}:1 (min $minRatio:1)"
            }
        }
        assertTrue("Kontras di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `teks isi dan teks sekunder lolos 4,5 banding 1 di atas kanvas dan permukaannya`() {
        check(4.5) { c ->
            listOf(
                Triple("onBackground/background", c.onBackground, c.background),
                Triple("onSurface/surface", c.onSurface, c.surface),
                Triple("onSurface/surfaceVariant", c.onSurface, c.surfaceVariant),
                Triple("onSurfaceVariant/surface", c.onSurfaceVariant, c.surface),
                Triple("onSurfaceVariant/surfaceVariant", c.onSurfaceVariant, c.surfaceVariant),
                Triple("secondary/background", c.secondary, c.background),
                Triple("secondary/surface", c.secondary, c.surface)
            )
        }
    }

    @Test
    fun `teks galat dan teks sukses lolos 4,5 banding 1 di atas kanvas dan permukaan`() {
        check(4.5) { c ->
            listOf(
                Triple("error/background", c.error, c.background),
                Triple("error/surface", c.error, c.surface),
                Triple("tertiary/surface", c.tertiary, c.surface)
            )
        }
    }

    @Test
    fun `ikon dan komponen aksen lolos 3 banding 1`() {
        check(3.0) { c ->
            listOf(
                Triple("onPrimary/primary", c.onPrimary, c.primary),
                Triple("primary/background", c.primary, c.background),
                Triple("primary/surface", c.primary, c.surface)
            )
        }
    }

    @Test
    fun `tombol terisi galat dan sukses di mode terang tetap terbaca 4,5 banding 1`() {
        // Hanya skema terang yang otonom (Apple/Tactile/Neumorphism/Liquid Glass): onError bawaan M3 di sana = putih,
        // onTertiary di-set eksplisit di Theme.kt. Tema yang terkunci gelap tidak ikut (nilai bawaan M3 gelap bukan milik kita).
        val failures = mutableListOf<String>()
        listOf(ThemeIdentity.APPLE, ThemeIdentity.TACTILE, ThemeIdentity.SKEU_DARK_LITE, ThemeIdentity.LIQUID_GLASS).forEach { id ->
            val c = colorsFor(id, false)
            listOf(
                Triple("onError/error", c.onError, c.error),
                Triple("onTertiary/tertiary", c.onTertiary, c.tertiary)
            ).forEach { (name, fg, bg) ->
                val r = ratio(fg, bg)
                if (r < 4.5) failures += "${id.name}/terang: $name = ${"%.2f".format(r)}:1 (min 4.5:1)"
            }
        }
        assertTrue("Kontras di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `aksen primary di mode terang lolos 4,5 banding 1 sebagai teks dan label tombol terisi`() {
        // Batch 752 — teks kecil berwarna aksen (tautan, tab terpilih, angka) di atas kanvas, permukaan, dan permukaan-varian
        // terang, plus label putih/hitam di tombol terisi aksen. Tema terkunci gelap ikut (nilainya tak bergantung mode).
        val failures = mutableListOf<String>()
        ThemeIdentity.entries.forEach { id ->
            val c = colorsFor(id, false)
            listOf(
                Triple("primary/background", c.primary, c.background),
                Triple("primary/surface", c.primary, c.surface),
                Triple("primary/surfaceVariant", c.primary, c.surfaceVariant),
                Triple("onPrimary/primary", c.onPrimary, c.primary)
            ).forEach { (name, fg, bg) ->
                val r = ratio(fg, bg)
                if (r < 4.5) failures += "${id.name}/terang: $name = ${"%.2f".format(r)}:1 (min 4.5:1)"
            }
        }
        assertTrue("Kontras aksen di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `penanda identitas menerima aksen gelap dan aksen terang`() {
        val dir = listOf("src/main/java/com/rudi/audioplayer/ui/theme", "app/src/main/java/com/rudi/audioplayer/ui/theme")
            .map { File(it) }.firstOrNull { it.isDirectory }
        assumeTrue("Dilewati: direktori sumber tak ditemukan (cwd=" + File("").absolutePath + ")", dir != null)
        val src = File(dir!!, "Theme.kt").readText()
        // Mode terang memakai token aksen sendiri; tanpa ini `isXTheme()` salah mengira identitas lain saat mode terang.
        assertTrue(src.contains("primary == TactileAccent || primary == TactileAccentLight"))
        assertTrue(src.contains("primary == LiquidGlassAccent || primary == LiquidGlassAccentLight"))
        assertTrue(src.contains("primary == SkeuAccent || primary == SkeuAccentLight"))
    }

    // Batch 765 — keterbacaan Klein gelap + peran Space. `primary` dipakai sbg TEKS/ikon (tombol teks, tab terpilih, judul seksi)
    // di atas kanvas, surface, varian, dan ubin timbul; #6B8BFF = hue Klein dinaikkan (Batch 766, palet v5: 5,83 / 5,19 / 4,62 /
    // 5,19:1 di atas kanvas #12161F / surface #1B212E / varian #232A3A / ubin timbul = surface).
    @Test
    fun `Klein gelap menjaga aksen primary 4,5 banding 1 sebagai teks di semua permukaan termasuk ubin timbul`() {
        val c = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        val failures = mutableListOf<String>()
        listOf(
            Triple("primary/background", c.primary, c.background),
            Triple("primary/surface", c.primary, c.surface),
            Triple("primary/surfaceVariant", c.primary, c.surfaceVariant),
            Triple("primary/ubinTimbul", c.primary, BrutalDarkRaisedFace),
            Triple("onPrimary/primary", c.onPrimary, c.primary),
            Triple("onSurface/ubinTimbul", c.onSurface, BrutalDarkRaisedFace),
            Triple("onSurfaceVariant/ubinTimbul", c.onSurfaceVariant, BrutalDarkRaisedFace)
        ).forEach { (name, fg, bg) ->
            val r = ratio(fg, bg)
            if (r < 4.5) failures += "ULTRAMARINE/gelap: $name = ${"%.2f".format(r)}:1 (min 4.5:1)"
        }
        assertTrue("Kontras Klein gelap di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    // Batch 766 (paket v5 Calm Dark): teks isi = Soft Alabaster Mist #CBD5E1 (12,19:1 di atas kanvas #12161F, 10,85:1 di atas surface
    // #1B212E, 9,66:1 di atas varian #232A3A); batas bawah 9:1 menjaga keterbacaan, batas atas 17:1 menjaga agar tak kembali ke
    // putih-nyaris-murni (#F1F5F9 = silau yang dikoreksi paket). Garis tepi/outline = Alabaster yang sama (identitas Klein).
    @Test
    fun `Klein gelap memakai teks isi Alabaster kalem tanpa turun di bawah 9 banding 1`() {
        val c = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        val pairs = listOf(
            Triple("onBackground/background", c.onBackground, c.background),
            Triple("onSurface/surface", c.onSurface, c.surface),
            Triple("onSurface/surfaceVariant", c.onSurface, c.surfaceVariant)
        )
        pairs.forEach { (name, fg, bg) ->
            val r = ratio(fg, bg)
            assertTrue("$name = $r harus <= 17", r <= 17.0)
            assertTrue("$name = $r harus >= 9.0", r >= 9.0)
        }
        assertEquals(UltramarineDarkText, c.onSurface)
        assertEquals(UltramarineDarkIce, c.outline)
    }

    // Batch 766 — paket `Paket_Lengkap_Neo_Brutalist_Klein-v5.txt` (Calm Dark): token = nilai paket, bukan perkiraan.
    @Test
    fun `Klein gelap memakai token paket v5 Calm Dark dan tanpa putih silau`() {
        assertEquals(Color(0xFF12161F), UltramarineDarkBackground)
        assertEquals(Color(0xFF1B212E), UltramarineDarkSurface)
        assertEquals(Color(0xFF0B0E14), UltramarineDarkRecessed)
        assertEquals(Color(0xFF1B3B96), UltramarineDarkKlein)
        assertEquals(Color(0xFFCBD5E1), UltramarineDarkIce)
        assertEquals(Color(0xFFCBD5E1), UltramarineDarkText)
        assertEquals(Color(0xFF94A3B8), UltramarineDarkSilver)
        assertEquals(Color(0xFF67B7DC), UltramarineDarkCyan)
        assertEquals(Color(0xFF05070B), UltramarineDarkCavity)
        assertEquals(Color(0xFF3B465C), UltramarineDarkBevel)
        assertEquals(Color(0xFF2D3648), UltramarineDarkRim)
        assertEquals(Color(0xFF080A10), UltramarineDarkExtrudeWall)
        // urutan keterangkatan: dasar cekung < kanvas < permukaan timbul (anti-kamuflase: bayangan #05070B punya ruang di atas kanvas).
        assertTrue(luminance(UltramarineDarkRecessed) < luminance(UltramarineDarkBackground))
        assertTrue(luminance(UltramarineDarkBackground) < luminance(UltramarineDarkSurface))
        assertTrue(luminance(UltramarineDarkCavity) < luminance(UltramarineDarkRecessed))
        assertTrue("tanpa putih silau #F1F5F9/putih murni", UltramarineDarkIce != Color(0xFFF1F5F9) && UltramarineDarkIce != Color.White)
        val c = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        assertEquals(UltramarineDarkRecessed, c.surfaceContainerLow)
        assertEquals(UltramarineDarkBevel, c.outlineVariant)
    }

    @Test
    fun `peran label tombol terisi dan container di Klein dan Space lolos 4,5 banding 1`() {
        val failures = mutableListOf<String>()
        listOf(true, false).forEach { dark ->
            val c = colorsFor(ThemeIdentity.ULTRAMARINE, dark)
            listOf(
                Triple("onPrimary/primary", c.onPrimary, c.primary),
                Triple("onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer),
                Triple("onSecondaryContainer/secondaryContainer", c.onSecondaryContainer, c.secondaryContainer),
                Triple("onTertiary/tertiary", c.onTertiary, c.tertiary),
                Triple("onError/error", c.onError, c.error)
            ).forEach { (name, fg, bg) ->
                val r = ratio(fg, bg)
                if (r < 4.5) failures += "ULTRAMARINE/${if (dark) "gelap" else "terang"}: $name = ${"%.2f".format(r)}:1"
            }
        }
        val s = colorsFor(ThemeIdentity.SPACE, true)
        listOf(
            Triple("onTertiary/tertiary", s.onTertiary, s.tertiary),
            Triple("onError/error", s.onError, s.error),
            Triple("tertiary/surfaceVariant", s.tertiary, s.surfaceVariant),
            Triple("tertiary/surface", s.tertiary, s.surface)
        ).forEach { (name, fg, bg) ->
            val r = ratio(fg, bg)
            if (r < 4.5) failures += "SPACE/gelap: $name = ${"%.2f".format(r)}:1"
        }
        assertTrue("Kontras peran di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    // Batch 783 — tema "Calm Retro" DIGANTI Phosphor CRT (`blueprint-phosphor-crt-player-v3.txt`). Kunci identitas + id tersimpan HARUS tetap
    // (preferensi tema pengguna lama), nilai token = literal blueprint, dan semua peran teks lolos 4,5:1 (phosphor-dim hanya dekorasi).
    @Test
    fun `Phosphor CRT memakai token blueprint v3, kunci identitas tetap, dan peran teks lolos 4,5 banding 1`() {
        assertEquals("id tersimpan tak boleh berubah", "calm_retro", ThemeIdentity.CALM_RETRO.storageKey)
        assertEquals("Phosphor CRT", ThemeIdentity.CALM_RETRO.displayName)
        assertEquals(Color(0xFF181D1B), PhosphorCasing)
        assertEquals(Color(0xFF111514), PhosphorBezel)
        assertEquals(Color(0xFF080C0A), PhosphorGlass)
        assertEquals(Color(0xFF84BCA2), PhosphorCore)
        assertEquals(Color(0xFFB8DFCD), PhosphorBright)
        assertEquals(Color(0xFF3E594E), PhosphorDim)
        assertEquals(Color(0xFFC99A63), PhosphorAmber)
        assertEquals(0.20f, PhosphorGlowAlpha, 0f)
        assertEquals("alias dipertahankan utk isCalmRetroTheme()", PhosphorCore, CalmRetroAccent)
        val c = colorsFor(ThemeIdentity.CALM_RETRO, false)
        // Batch 784 — `onReliefLadder()` (Batch 767) mengangkat kanvas/permukaan/varian skema gelap ke tangga luminansi relief (kaca #080C0A
        // -> #121C17 dst; CI run 757 gagal di sini): token literal blueprint tetap di konstanta Phosphor* (diuji di atas), sedangkan skema
        // diuji menurut sifatnya = tak lebih gelap dari token, dan kaca < bingkai < bodi.
        assertTrue("kanvas tak boleh lebih gelap dari kaca blueprint", luminance(c.background) >= luminance(PhosphorGlass))
        assertTrue("permukaan di atas kanvas", luminance(c.surface) > luminance(c.background))
        assertTrue("varian di atas permukaan", luminance(c.surfaceVariant) > luminance(c.surface))
        assertEquals(PhosphorBright, c.onSurface)
        assertEquals(PhosphorCore, c.primary)
        assertEquals(PhosphorAmber, c.error)
        assertEquals(PhosphorDim, c.outline)
        val failures = mutableListOf<String>()
        listOf(
            Triple("onBackground/background", c.onBackground, c.background),
            Triple("onSurface/surface", c.onSurface, c.surface),
            Triple("onSurface/surfaceVariant", c.onSurface, c.surfaceVariant),
            Triple("onSurfaceVariant/background", c.onSurfaceVariant, c.background),
            Triple("onSurfaceVariant/surface", c.onSurfaceVariant, c.surface),
            Triple("onSurfaceVariant/surfaceVariant", c.onSurfaceVariant, c.surfaceVariant),
            Triple("primary/background", c.primary, c.background),
            Triple("primary/surface", c.primary, c.surface),
            Triple("primary/surfaceVariant", c.primary, c.surfaceVariant),
            Triple("onPrimary/primary", c.onPrimary, c.primary),
            Triple("onTertiary/tertiary", c.onTertiary, c.tertiary),
            Triple("tertiary/surface", c.tertiary, c.surface),
            Triple("onError/error", c.onError, c.error),
            Triple("error/surface", c.error, c.surface)
        ).forEach { (name, fg, bg) ->
            val r = ratio(fg, bg)
            if (r < 4.5) failures += "CALM_RETRO: $name = ${"%.2f".format(r)}:1 (min 4.5:1)"
        }
        assertTrue("Kontras Phosphor CRT di bawah ambang:\n" + failures.joinToString("\n"), failures.isEmpty())
        assertTrue("phosphor-dim sengaja hanya dekorasi (bukan teks)", ratio(PhosphorDim, PhosphorGlass) < 4.5)
        assertTrue("glow-soft rgba(132,188,162,0.20) = fosfor inti", PhosphorCore.toArgb() == 0xFF84BCA2.toInt())
    }
}
