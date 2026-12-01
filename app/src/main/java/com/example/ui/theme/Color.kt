package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Warm Alabaster, Deep Pine, Terracotta, Solid Opaque Surfaces (Zero Transparency)
val AlabasterBackground = Color(0xFFF6F4EE)
val PurePaperSurface = Color(0xFFFFFFFF)
val WarmSandContainer = Color(0xFFEBE6DC)
val WarmSandHigh = Color(0xFFE1DBD0)
val DeepPinePrimary = Color(0xFF18362D)
val MintPineContainer = Color(0xFFD6E5DD)
val TerracottaSecondary = Color(0xFFB55638)
val TerracottaContainer = Color(0xFFF5DDD4)
val SageTertiary = Color(0xFF28664E)
val SageContainer = Color(0xFFD3E7DC)
val InkCharcoal = Color(0xFF191D1B)
val SlateMuted = Color(0xFF565E59)
val CrispBorder = Color(0xFFD5CFC3)
val ErrorCrimson = Color(0xFFB3261E)
val ErrorContainerLight = Color(0xFFF9DEDC)

// Dark Palette — Obsidian Pine, Forest Slate, Soft Sage, Warm Amber (Zero Transparency)
val ObsidianPineBackground = Color(0xFF101614)
val ForestSlateSurface = Color(0xFF19221F)
val MossElevatedContainer = Color(0xFF232F2A)
val MossHighContainer = Color(0xFF2C3A34)
val SoftSagePrimary = Color(0xFF88CCA9)
val DeepSageContainer = Color(0xFF1D4435)
val WarmAmberSecondary = Color(0xFFE89B7D)
val WarmAmberContainer = Color(0xFF4F2B1E)
val SoftLeafTertiary = Color(0xFF9AD5B8)
val DeepLeafContainer = Color(0xFF1E4838)
val DarkInkLight = Color(0xFFEFF2EE)
val DarkSlateMuted = Color(0xFFB3BDB7)
val DarkBorder = Color(0xFF2E3B35)
val DarkError = Color(0xFFF2B8B5)
val DarkErrorContainer = Color(0xFF601410)

@Immutable
data class ReliefSemanticColors(
    val verifiedContainer: Color,
    val onVerifiedContainer: Color,
    val verifiedAccent: Color,
    val urgentContainer: Color,
    val onUrgentContainer: Color,
    val urgentAccent: Color,
    val cardBorder: Color,
    val heroSurface: Color,
    val onHeroSurface: Color,
    val heroSubtext: Color,
    val chartTrack: Color
)

val LightReliefSemanticColors = ReliefSemanticColors(
    verifiedContainer = SageContainer,
    onVerifiedContainer = Color(0xFF0E3827),
    verifiedAccent = SageTertiary,
    urgentContainer = TerracottaContainer,
    onUrgentContainer = Color(0xFF5D220F),
    urgentAccent = TerracottaSecondary,
    cardBorder = CrispBorder,
    heroSurface = DeepPinePrimary,
    onHeroSurface = Color(0xFFF6F4EE),
    heroSubtext = Color(0xFFC8DDD3),
    chartTrack = WarmSandContainer
)

val DarkReliefSemanticColors = ReliefSemanticColors(
    verifiedContainer = DeepLeafContainer,
    onVerifiedContainer = Color(0xFFBDEBD2),
    verifiedAccent = SoftLeafTertiary,
    urgentContainer = WarmAmberContainer,
    onUrgentContainer = Color(0xFFFFDBD0),
    urgentAccent = WarmAmberSecondary,
    cardBorder = DarkBorder,
    heroSurface = MossElevatedContainer,
    onHeroSurface = DarkInkLight,
    heroSubtext = DarkSlateMuted,
    chartTrack = MossHighContainer
)

val LocalReliefColors = staticCompositionLocalOf { LightReliefSemanticColors }
