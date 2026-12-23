package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerColors(
    val cardSoft: Color,
    val softBorder: Color,
    val mintBorder: Color,
    val mintHighlight: Color,
    val whatsapp: Color,
    val dangerBg: Color,
    val dangerText: Color,
    val dangerBorder: Color,
    val amberBg: Color,
    val amberBorder: Color,
    val amberText: Color,
    val segmentTrack: Color,
    val heroStart: Color,
    val heroEnd: Color,
)

private val LightLedgerColors = LedgerColors(
    cardSoft = CardSoft,
    softBorder = StoneBorder,
    mintBorder = MintBorder,
    mintHighlight = MintSoft,
    whatsapp = WhatsAppGreen,
    dangerBg = DangerSoft,
    dangerText = DangerRed,
    dangerBorder = DangerBorder,
    amberBg = AmberBg,
    amberBorder = AmberBorder,
    amberText = AmberText,
    segmentTrack = StoneTrack,
    heroStart = ForestEmerald,
    heroEnd = JadeGreen,
)

private val DarkLedgerColors = LedgerColors(
    cardSoft = DarkSurfaceSoft,
    softBorder = DarkBorder,
    mintBorder = Color(0xFF3E6354),
    mintHighlight = DarkMintSoft,
    whatsapp = Color(0xFF17A859),
    dangerBg = DarkDangerSoft,
    dangerText = DarkDangerText,
    dangerBorder = Color(0xFF6B2B2B),
    amberBg = DarkAmberBg,
    amberBorder = DarkAmberBorder,
    amberText = DarkAmberText,
    segmentTrack = Color(0xFF21302A),
    heroStart = Color(0xFF0E3A2D),
    heroEnd = Color(0xFF13503C),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

private val LightColors = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = MintSoft,
    onPrimaryContainer = ForestEmerald,
    secondary = JadeGreen,
    onSecondary = Color.White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = ForestEmerald,
    tertiary = WhatsAppGreen,
    onTertiary = Color.White,
    background = WarmParchment,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = CardSoft,
    onSurfaceVariant = InkMuted,
    outline = StoneBorder,
    outlineVariant = MintBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed,
)

private val DarkColors = darkColorScheme(
    primary = DarkMint,
    onPrimary = Color(0xFF062519),
    primaryContainer = DarkMintSoft,
    onPrimaryContainer = DarkText,
    secondary = Color(0xFF52B788),
    onSecondary = Color(0xFF062519),
    secondaryContainer = Color(0xFF1A3A2D),
    onSecondaryContainer = DarkText,
    tertiary = Color(0xFF2BC46E),
    onTertiary = Color(0xFF042211),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceSoft,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    outlineVariant = Color(0xFF3E6354),
    error = DarkDangerText,
    onError = Color(0xFF3B0909),
    errorContainer = DarkDangerSoft,
    onErrorContainer = DarkDangerText,
)

private val LedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TotalHisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TotalHisabTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}

object LedgerTheme {
    val colors: LedgerColors
        @Composable get() = LocalLedgerColors.current
}
