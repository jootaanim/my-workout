package com.jootaanim.myworkout

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 토스 스타일 팔레트. */
object TossColors {
    val Blue = Color(0xFF3182F6)
    val BlueDeep = Color(0xFF1B64DA)
    val BlueSoft = Color(0xFFE8F3FF)
    val Ground = Color(0xFFF2F4F6)
    val Card = Color(0xFFFFFFFF)
    val Text = Color(0xFF191F28)
    val Sub = Color(0xFF6B7684)
    val Muted = Color(0xFF8B95A1)
    val Line = Color(0xFFE5E8EB)
    val Chip = Color(0xFFF2F4F6)
    val Red = Color(0xFFF04452)
    val RedSoft = Color(0xFFFFEEF0)
    val Green = Color(0xFF1E9E6A)
    val GreenSoft = Color(0xFFE3F4EC)
    val White70 = Color(0xB3FFFFFF)
}

data class PaletteColor(val bg: Color, val accent: Color)

val WORKOUT_PALETTE: List<PaletteColor> = listOf(
    PaletteColor(Color(0xFFFFE8E3), Color(0xFFE8553D)),
    PaletteColor(Color(0xFFE3F4EC), Color(0xFF1E9E6A)),
    PaletteColor(Color(0xFFFFF0D6), Color(0xFFE0940B)),
    PaletteColor(Color(0xFFE4EEFA), Color(0xFF3B6FD4)),
    PaletteColor(Color(0xFFEEE6FB), Color(0xFF7C4DDB)),
    PaletteColor(Color(0xFFFFE7F1), Color(0xFFD6428B)),
    PaletteColor(Color(0xFFE0F4F6), Color(0xFF0E93A3)),
    PaletteColor(Color(0xFFEAF0D9), Color(0xFF6B8E23)),
)

const val COLOR_PALETTE_SIZE = 8

fun paletteFor(colorIndex: Int): PaletteColor =
    WORKOUT_PALETTE[((colorIndex % COLOR_PALETTE_SIZE) + COLOR_PALETTE_SIZE) % COLOR_PALETTE_SIZE]

private val LightColors = lightColorScheme(
    primary = TossColors.Blue,
    onPrimary = Color.White,
    secondary = TossColors.Blue,
    background = TossColors.Ground,
    onBackground = TossColors.Text,
    surface = TossColors.Card,
    onSurface = TossColors.Text,
    surfaceVariant = TossColors.Chip,
    onSurfaceVariant = TossColors.Sub,
    outline = TossColors.Line,
    error = TossColors.Red,
)

@Composable
fun MyWorkoutTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
