package com.raremind.tools.ui.theme

import android.os.Build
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
    primary = OnyxInk,
    onPrimary = Color.White,
    primaryContainer = PearlContainer,
    onPrimaryContainer = OnPearlContainer,
    secondary = CharcoalSlate,
    onSecondary = Color.White,
    secondaryContainer = AlabasterContainer,
    onSecondaryContainer = OnAlabasterContainer,
    tertiary = StoneAccent,
    onTertiary = Color.White,
    tertiaryContainer = StoneContainer,
    onTertiaryContainer = OnStoneContainer,
    background = SnowWhiteBg,
    onBackground = InkBlack,
    surface = PureWhiteSurface,
    onSurface = InkBlack,
    surfaceVariant = SoftPearlVariant,
    onSurfaceVariant = InkGray,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = Color(0xFFF8F8FA),
    surfaceContainer = Color(0xFFF3F3F6),
    surfaceContainerHigh = Color(0xFFEBEBEF),
    outline = NeutralOutline,
    outlineVariant = NeutralOutlineVariant,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val RareToolsDarkColorScheme = darkColorScheme(
    primary = ChalkWhite,
    onPrimary = OnChalkWhite,
    primaryContainer = CharcoalContainer,
    onPrimaryContainer = OnCharcoalContainer,
    secondary = MistGray,
    onSecondary = OnMistGray,
    secondaryContainer = MistContainer,
    onSecondaryContainer = OnMistContainer,
    tertiary = ChalkWhite,
    onTertiary = OnChalkWhite,
    background = CarbonBg,
    onBackground = CloudWhite,
    surface = CarbonSurface,
    onSurface = CloudWhite,
    surfaceVariant = CarbonSurfaceVariant,
    onSurfaceVariant = CloudMuted,
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF202024),
    surfaceContainerHigh = Color(0xFF27272C),
    outline = CarbonOutline,
    outlineVariant = CarbonOutlineVariant,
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
    darkTheme: Boolean = false,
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
