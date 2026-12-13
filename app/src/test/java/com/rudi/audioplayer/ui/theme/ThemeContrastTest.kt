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
    // di atas kanvas, surface, varian, dan ubin timbul #1A243C; #315EFF hanya 3,53 / 2,91 / 3,07:1 -> kini #6B8BFF (>= 4,7:1).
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

    // Teks isi Klein gelap dilunakkan dari Ice (17,97:1 di atas kanvas = silau) ke #E2E8F0 (15,96:1); batas bawah 12:1 menjaga
    // keterbacaan, batas atas 17:1 menjaga agar tak kembali ke putih-nyaris-murni. Garis tepi/outline TETAP Ice (identitas Klein).
    @Test
    fun `Klein gelap melunakkan teks isi dari Ice tanpa turun di bawah 11,5 banding 1`() {
        val c = colorsFor(ThemeIdentity.ULTRAMARINE, true)
        val pairs = listOf(
            Triple("onBackground/background", c.onBackground, c.background),
            Triple("onSurface/surface", c.onSurface, c.surface),
            Triple("onSurface/surfaceVariant", c.onSurface, c.surfaceVariant)
        )
        pairs.forEach { (name, fg, bg) ->
            val r = ratio(fg, bg)
            assertTrue("$name = $r harus <= 17", r <= 17.0)
            assertTrue("$name = $r harus >= 11.5", r >= 11.5)
        }
        assertEquals(UltramarineDarkText, c.onSurface)
        assertEquals(UltramarineDarkIce, c.outline)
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
}
