package com.rudi.audioplayer.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Bentuk untuk elemen yang dulu memakai sudut hardcode. Kontrol dan panel membaca `Shapes` milik tema aktif, sehingga
// SEMUA identitas mendapat bahasa bentuknya sendiri. Sampul punya tabel sendiri: radius besar tema (mis. Liquid Glass,
// Space) akan membuat sampul kecil jadi gumpalan.

/** Tombol, chip, kolom isian, rel. Tombol M3 berbentuk pil penuh bawaan, jadi bentuk ini diteruskan eksplisit. */
@Composable
fun themedControlShape(): Shape = MaterialTheme.shapes.small

/** Dock, bilah, kartu melayang. */
@Composable
fun themedPanelShape(): Shape = MaterialTheme.shapes.medium

private val AppleArt = RoundedCornerShape(12.dp)
private val TactileArt = RoundedCornerShape(10.dp)
private val LuxuryArt = RoundedCornerShape(6.dp)
private val RetroArt = RoundedCornerShape(4.dp)
private val LiquidArt = RoundedCornerShape(16.dp)
private val AuroraArt = RoundedCornerShape(topStart = 14.dp, topEnd = 6.dp, bottomEnd = 14.dp, bottomStart = 6.dp)
private val SpaceArt = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
private val SynthArt = RoundedCornerShape(2.dp)
private val KleinArt = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)

/** Sampul lagu/album/avatar di daftar dan mini player. */
@Composable
fun themedArtShape(): Shape = when {
    isSynthwaveTheme() -> SynthArt
    isUltramarineTheme() -> KleinArt
    isTactileTheme() -> TactileArt
    isSkeuTheme() -> LuxuryArt
    isCalmRetroTheme() -> RetroArt
    isLiquidGlassTheme() -> LiquidArt
    isAuroraTheme() -> AuroraArt
    isSpaceTheme() -> SpaceArt
    else -> AppleArt
}
