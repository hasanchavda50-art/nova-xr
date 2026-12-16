package com.novaxr.os.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object NovaColors {
    val DeepSpace = Color(0xFF05070E)
    val GlassSurface = Color(0xCC0F172A)
    val GlassBorder = Color(0x4494A3B8)
    val CyanAccent = Color(0xFF38BDF8)
    val IndigoAccent = Color(0xFF818CF8)
    val EmeraldAccent = Color(0xFF34D399)
    val AmberWarning = Color(0xFFFBBF24)
    val RoseDanger = Color(0xFFFB7185)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val NovaDarkScheme = darkColorScheme(
    primary = NovaColors.CyanAccent,
    secondary = NovaColors.IndigoAccent,
    tertiary = NovaColors.EmeraldAccent,
    background = NovaColors.DeepSpace,
    surface = NovaColors.GlassSurface,
    onPrimary = Color(0xFF020617),
    onSecondary = Color(0xFF020617),
    onBackground = NovaColors.TextPrimary,
    onSurface = NovaColors.TextPrimary,
    error = NovaColors.RoseDanger
)

@Composable
fun NovaXRTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkScheme,
        content = content
    )
}
