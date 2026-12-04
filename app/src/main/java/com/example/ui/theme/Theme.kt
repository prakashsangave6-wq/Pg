package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = NavyBlue,
    onPrimary = PureWhite,
    primaryContainer = ColorMix.NavyContainerLight,
    onPrimaryContainer = NavyBlue,
    secondary = SportsOrange,
    onSecondary = PureWhite,
    secondaryContainer = SportsOrangeContainer,
    onSecondaryContainer = NavyBlue,
    tertiary = SuccessGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessGreenContainer,
    onTertiaryContainer = NavyBlue,
    background = LightBackground,
    onBackground = NavyBlue,
    surface = PureWhite,
    onSurface = NavyBlue,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SlateText,
    outline = BorderLight,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorRedContainer,
    onErrorContainer = ErrorRed
)

private val DarkColors = darkColorScheme(
    primary = SportsOrange,
    onPrimary = NavyBlueDark,
    primaryContainer = NavyBlueLight,
    onPrimaryContainer = PureWhite,
    secondary = SportsOrangeLight,
    onSecondary = NavyBlueDark,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = SportsOrangeLight,
    tertiary = SuccessGreen,
    onTertiary = NavyBlueDark,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = SuccessGreen,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ColorMix.ErrorDarkContainer,
    onErrorContainer = ColorMix.ErrorDarkText
)

private object ColorMix {
    val NavyContainerLight = androidx.compose.ui.graphics.Color(0xFFDCE6F4)
    val ErrorDarkContainer = androidx.compose.ui.graphics.Color(0xFF4C181B)
    val ErrorDarkText = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
}

val AcademyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PGAcademyTheme(
    darkTheme: Boolean = false,
    isMarathi: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = academyTypography(isMarathi = isMarathi),
        shapes = AcademyShapes,
        content = content
    )
}
