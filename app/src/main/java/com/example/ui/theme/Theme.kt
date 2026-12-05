package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val PocketKitLightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = ForestTealContainer,
    onPrimaryContainer = OnForestTealContainer,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = SageSlate,
    onTertiary = Color.White,
    tertiaryContainer = SageSlateContainer,
    onTertiaryContainer = OnSageSlateContainer,
    background = AlabasterBg,
    onBackground = InkCharcoal,
    surface = AlabasterSurface,
    onSurface = InkCharcoal,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = Color(0xFFF9FAF8),
    surfaceContainer = Color(0xFFF0F3EF),
    surfaceContainerHigh = Color(0xFFE8EDE8),
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFDDE4DF),
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val PocketKitDarkColorScheme = darkColorScheme(
    primary = LuminousTeal,
    onPrimary = OnLuminousTeal,
    primaryContainer = LuminousTealContainer,
    onPrimaryContainer = OnLuminousTealContainer,
    secondary = WarmAmber,
    onSecondary = OnWarmAmber,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = LuminousTeal,
    onTertiary = OnLuminousTeal,
    background = ObsidianBg,
    onBackground = MistWhite,
    surface = ObsidianSurface,
    onSurface = MistWhite,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MistMuted,
    surfaceContainerLowest = Color(0xFF0C1011),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = Color(0xFF1B2527),
    surfaceContainerHigh = Color(0xFF233033),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF2B393B),
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

val PocketKitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PocketKitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> PocketKitDarkColorScheme
        else -> PocketKitLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PocketKitTypography,
        shapes = PocketKitShapes,
        content = content
    )
}
