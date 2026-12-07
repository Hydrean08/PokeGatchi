package com.tamapoke.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object TamaColors {
    val CreamBg = Color(0xFFF2EFE1)
    val CardWhite = Color(0xFFFFFFFF)
    val TrackBeige = Color(0xFFDCD6C2)
    val InkDark = Color(0xFF2A2A36)
    val InkMuted = Color(0xFF6F6B5E)
    val EmeraldOk = Color(0xFF4FB864)
    val AmberWarn = Color(0xFFE8A23C)
    val CrimsonBad = Color(0xFFE8503A)
    val CobaltBlue = Color(0xFF4A90D9)
    val BerryPink = Color(0xFFD4527E)
}

private val LightColors = lightColorScheme(
    primary = TamaColors.CobaltBlue,
    secondary = TamaColors.EmeraldOk,
    tertiary = TamaColors.AmberWarn,
    error = TamaColors.CrimsonBad,
    background = TamaColors.CreamBg,
    surface = TamaColors.CardWhite,
    surfaceVariant = Color(0xFFE8E3D2),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TamaColors.InkDark,
    onSurface = TamaColors.InkDark,
)

@Composable
fun TamaPokeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
