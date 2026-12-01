package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepPinePrimary,
    onPrimary = PurePaperSurface,
    primaryContainer = MintPineContainer,
    onPrimaryContainer = DeepPinePrimary,
    secondary = TerracottaSecondary,
    onSecondary = PurePaperSurface,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = Color(0xFF4F1D0C),
    tertiary = SageTertiary,
    onTertiary = PurePaperSurface,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = Color(0xFF0E3827),
    background = AlabasterBackground,
    onBackground = InkCharcoal,
    surface = PurePaperSurface,
    onSurface = InkCharcoal,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = PurePaperSurface,
    surfaceContainerLow = AlabasterBackground,
    surfaceContainer = WarmSandContainer,
    surfaceContainerHigh = WarmSandHigh,
    surfaceContainerHighest = WarmSandHigh,
    outline = CrispBorder,
    outlineVariant = CrispBorder,
    error = ErrorCrimson,
    onError = PurePaperSurface,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftSagePrimary,
    onPrimary = Color(0xFF08261B),
    primaryContainer = DeepSageContainer,
    onPrimaryContainer = Color(0xFFBDEBD2),
    secondary = WarmAmberSecondary,
    onSecondary = Color(0xFF3E180B),
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = SoftLeafTertiary,
    onTertiary = Color(0xFF092A1E),
    tertiaryContainer = DeepLeafContainer,
    onTertiaryContainer = Color(0xFFBDEBD2),
    background = ObsidianPineBackground,
    onBackground = DarkInkLight,
    surface = ForestSlateSurface,
    onSurface = DarkInkLight,
    surfaceVariant = MossElevatedContainer,
    onSurfaceVariant = DarkSlateMuted,
    surfaceContainerLowest = ObsidianPineBackground,
    surfaceContainerLow = ForestSlateSurface,
    surfaceContainer = MossElevatedContainer,
    surfaceContainerHigh = MossHighContainer,
    surfaceContainerHighest = MossHighContainer,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkError,
    onError = Color(0xFF601410),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFF9DEDC)
)

val QuietReliefShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QuietReliefTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkReliefSemanticColors else LightReliefSemanticColors

    CompositionLocalProvider(LocalReliefColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = QuietReliefShapes,
            content = content
        )
    }
}
