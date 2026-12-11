package com.pintv.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PinColors {
    val Bg = Color(0xFF0B0B10)
    val Surface = Color(0xFF15151C)
    val SurfaceHi = Color(0xFF22222C)
    val Accent = Color(0xFFE60023)
    val AccentLight = Color(0xFFFF3B5C)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9A9AA6)
    val Glass = Color(0xF21A1A22)
}

private val scheme = darkColorScheme(
    primary = PinColors.Accent,
    onPrimary = Color.White,
    background = PinColors.Bg,
    onBackground = PinColors.TextPrimary,
    surface = PinColors.Surface,
    onSurface = PinColors.TextPrimary,
    surfaceVariant = PinColors.SurfaceHi,
    onSurfaceVariant = PinColors.TextSecondary,
)

@Composable
fun PinTVTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
