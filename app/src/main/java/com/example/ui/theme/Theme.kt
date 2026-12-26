package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SanctuaryLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldAccent,
    onSecondary = OnGold,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF5A4005),
    tertiary = Color(0xFF1A6B5C),
    onTertiary = Color.White,
    background = IvoryBg,
    onBackground = CharcoalText,
    surface = PureWhiteSurface,
    onSurface = CharcoalText,
    surfaceVariant = SoftCardSurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = SoftCardSurface,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerHigh = Color(0xFFEEF1EE),
    surfaceContainerHighest = Color(0xFFE4EAE6),
    outline = CrispOutline,
    outlineVariant = CrispOutlineSubtle,
    error = DangerRed,
    onError = OnDangerRed,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFF7A1818)
)

private val SanctuaryDarkColorScheme = darkColorScheme(
    primary = SanctuaryEmerald,
    onPrimary = OnSanctuaryEmerald,
    primaryContainer = SanctuaryEmeraldContainer,
    onPrimaryContainer = SanctuaryEmerald,
    secondary = ChampagneGold,
    onSecondary = OnChampagneGold,
    secondaryContainer = ChampagneGoldContainer,
    onSecondaryContainer = ChampagneGold,
    tertiary = Color(0xFF67D2F5),
    onTertiary = Color(0xFF07222B),
    background = MidnightBg,
    onBackground = MoonlightText,
    surface = MidnightSurface,
    onSurface = MoonlightText,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = MoonlightMuted,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceElevated,
    surfaceContainerHigh = MidnightSurfaceHighest,
    surfaceContainerHighest = Color(0xFF214B3C),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSubtle,
    error = Color(0xFFEF6C6C),
    onError = Color(0xFF280507),
    errorContainer = Color(0xFF3E1618),
    onErrorContainer = Color(0xFFFFB4B4)
)

val MasjidShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MasjidTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SanctuaryDarkColorScheme else SanctuaryLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = MasjidShapes,
        content = content
    )
}
