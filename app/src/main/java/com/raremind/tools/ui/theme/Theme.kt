package com.raremind.tools.ui.theme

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

private val RareToolsLightColorScheme = lightColorScheme(
    primary = GoogleCobaltBlue,
    onPrimary = Color.White,
    primaryContainer = GoogleSkyContainer,
    onPrimaryContainer = OnGoogleSkyContainer,
    secondary = GoogleOceanBlue,
    onSecondary = Color.White,
    secondaryContainer = GoogleIceContainer,
    onSecondaryContainer = OnGoogleIceContainer,
    tertiary = GoogleSlateAccent,
    onTertiary = Color.White,
    tertiaryContainer = GoogleSlateContainer,
    onTertiaryContainer = OnGoogleSlateContainer,
    background = IceWhiteBg,
    onBackground = InkBlack,
    surface = PureWhiteSurface,
    onSurface = InkBlack,
    surfaceVariant = CoolGraySurfaceVariant,
    onSurfaceVariant = InkGray,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = Color(0xFFF3F6FC),
    surfaceContainer = Color(0xFFEDF2FA),
    surfaceContainerHigh = Color(0xFFE4EBF7),
    outline = SubtleOutline,
    outlineVariant = SubtleOutlineVariant,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val RareToolsDarkColorScheme = darkColorScheme(
    primary = PeriwinkleBlue,
    onPrimary = OnPeriwinkleBlue,
    primaryContainer = PeriwinkleContainer,
    onPrimaryContainer = OnPeriwinkleContainer,
    secondary = SkyMistBlue,
    onSecondary = OnSkyMistBlue,
    secondaryContainer = SkyMistContainer,
    onSecondaryContainer = OnSkyMistContainer,
    tertiary = PeriwinkleBlue,
    onTertiary = OnPeriwinkleBlue,
    background = SlateNightBg,
    onBackground = CloudWhite,
    surface = SlateNightSurface,
    onSurface = CloudWhite,
    surfaceVariant = SlateNightSurfaceVariant,
    onSurfaceVariant = CloudMuted,
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF1B1F26),
    surfaceContainer = Color(0xFF21262E),
    surfaceContainerHigh = Color(0xFF2A303A),
    outline = SlateNightOutline,
    outlineVariant = SlateNightOutlineVariant,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

val RareToolsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RareToolsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> RareToolsDarkColorScheme
        else -> RareToolsLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RareToolsTypography,
        shapes = RareToolsShapes,
        content = content
    )
}
