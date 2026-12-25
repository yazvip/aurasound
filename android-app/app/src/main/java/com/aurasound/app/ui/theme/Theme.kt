package com.aurasound.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AuraColors {
    val DeepObsidian = Color(0xFF071B20)
    val SatinTeal = Color(0xFF0C242B)
    val CardSurface = Color(0xCC112A31)
    val ElevatedGlass = Color(0xE616353E)
    val GlassBorder = Color(0x22FFFFFF)
    val ChampagneMint = Color(0xFFD6ECE9)
    val OnMint = Color(0xFF071B20)
    val AquaAccent = Color(0xFF4FB8B3)
    val WarmCoral = Color(0xFFE0805C)
    val TextPrimary = Color(0xFFF3F8F8)
    val TextSecondary = Color(0xFF93AEB3)
    val TextMuted = Color(0xFF668288)
}

private val AuraDarkScheme = darkColorScheme(
    primary = AuraColors.ChampagneMint,
    onPrimary = AuraColors.OnMint,
    secondary = AuraColors.AquaAccent,
    onSecondary = AuraColors.DeepObsidian,
    tertiary = AuraColors.WarmCoral,
    background = AuraColors.DeepObsidian,
    onBackground = AuraColors.TextPrimary,
    surface = AuraColors.SatinTeal,
    onSurface = AuraColors.TextPrimary,
    surfaceVariant = AuraColors.CardSurface,
    onSurfaceVariant = AuraColors.TextSecondary,
    outline = AuraColors.GlassBorder
)

private val AuraTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
        color = AuraColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = (-0.2).sp,
        color = AuraColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = AuraColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = AuraColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 1.0.sp,
        color = AuraColors.TextSecondary
    )
)

@Composable
fun AuraSoundTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuraDarkScheme,
        typography = AuraTypography,
        content = content
    )
}
