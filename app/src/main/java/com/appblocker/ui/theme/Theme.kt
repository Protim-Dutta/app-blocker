package com.appblocker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CharcoalBg = Color(0xFF121212)
val SurfaceCard = Color(0xFF1C1C1E)
val SurfaceElevated = Color(0xFF242426)
val SurfaceBorder = Color(0xFF2E2E32)

val TealAccent = Color(0xFF2DD4BF)
val EmeraldAccent = Color(0xFF10B981)
val TealContainer = Color(0xFF13332F)
val TealBorder = Color(0xFF1F5C54)

val TextPrimary = Color(0xFFF4F4F5)
val TextSecondary = Color(0xFF9CA3AF)
val WarningAmber = Color(0xFFF59E0B)
val WarningBg = Color(0xFF261E11)
val WarningBorder = Color(0xFF5C4115)

private val AppBlockerDarkScheme = darkColorScheme(
    primary = TealAccent,
    onPrimary = Color(0xFF06201D),
    primaryContainer = TealContainer,
    onPrimaryContainer = TealAccent,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF052418),
    background = CharcoalBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder
)

@Composable
fun AppBlockerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppBlockerDarkScheme,
        content = content
    )
}
