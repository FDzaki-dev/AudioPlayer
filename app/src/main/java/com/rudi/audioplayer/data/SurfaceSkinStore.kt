package com.rudi.audioplayer.data

import android.content.Context
import android.content.SharedPreferences
import com.rudi.audioplayer.ui.theme.ThemeIdentity

/** Permukaan di luar app yang skinnya bisa dipilih sendiri, lepas dari tema in-app. */
enum class SkinSurface(val prefKey: String, val title: String) {
    WIDGET("widget_skin", "Widget layar utama"),
    BUBBLE("bubble_skin", "Bubble musik")
}

/** Warna rata (ARGB) satu skin. */
data class SkinPalette(
    val identity: ThemeIdentity,
    val casing: Int,
    val accent: Int,
    val onAccent: Int,
    val text: Int,
    val textDim: Int
)

private fun ThemeIdentity.palette(casing: Long, accent: Long, onAccent: Long, text: Long, textDim: Long) =
    SkinPalette(this, casing.toInt(), accent.toInt(), onAccent.toInt(), text.toInt(), textDim.toInt())

fun skinPaletteOf(identity: ThemeIdentity): SkinPalette = when (identity) {
    ThemeIdentity.APPLE -> identity.palette(0xFF1C1C1E, 0xFF0A84FF, 0xFF000000, 0xFFF2F2F7, 0xFFAEAEB2)
    ThemeIdentity.TACTILE -> identity.palette(0xFF111A2E, 0xFF7FA6FF, 0xFF08101F, 0xFFEDF2FF, 0xFFA9B6D3)
    ThemeIdentity.SKEU_DARK_LITE -> identity.palette(0xFF241B17, 0xFFD6BC82, 0xFF21170F, 0xFFF3E9DA, 0xFFBFAE98)
    ThemeIdentity.CALM_RETRO -> identity.palette(0xFF0C140E, 0xFF9BD3A0, 0xFF07100A, 0xFFDDF3DF, 0xFF8FB394)
    ThemeIdentity.LIQUID_GLASS -> identity.palette(0xFF1A1630, 0xFFB9A8FF, 0xFF150F2B, 0xFFF1EEFF, 0xFFB5AFD1)
    ThemeIdentity.AURORA -> identity.palette(0xFF071A1C, 0xFF4FE0C0, 0xFF03201A, 0xFFE8FFF9, 0xFF98C4BA)
    ThemeIdentity.SPACE -> identity.palette(0xFF070B1E, 0xFF5FD8FF, 0xFF06112E, 0xFFEAF0FF, 0xFF9AA5CC)
    ThemeIdentity.ULTRAMARINE -> identity.palette(0xFF111C6C, 0xFFF0E8D2, 0xFF080B24, 0xFFF6F1E2, 0xFFAEBBF2)
    ThemeIdentity.SYNTHWAVE -> identity.palette(0xFF14101F, 0xFFD468A5, 0xFF17081A, 0xFFF4E9F2, 0xFFB7A3B8)
}

/** Pilihan skin widget & bubble. `null` = tampilan bawaan masing-masing (perilaku lama). */
class SurfaceSkinStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(surface: SkinSurface): ThemeIdentity? {
        val key = prefs.getString(surface.prefKey, null) ?: return null
        return ThemeIdentity.entries.firstOrNull { it.storageKey == key }
    }

    fun set(surface: SkinSurface, identity: ThemeIdentity?) {
        prefs.edit().putString(surface.prefKey, identity?.storageKey).apply()
    }

    fun palette(surface: SkinSurface): SkinPalette? = get(surface)?.let(::skinPaletteOf)

    /** SharedPreferences menyimpan listener secara lemah: pemanggil wajib memegang referensinya. */
    fun register(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregister(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    private companion object {
        const val PREFS_NAME = "surface_skin"
    }
}
