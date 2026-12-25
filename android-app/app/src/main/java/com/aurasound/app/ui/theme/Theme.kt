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
    // Deep Oceanic Teal + Sunset Coral Ambient Palette (inspired by reference photo)
    val DeepTeal = Color(0xFF061F25)
    val MidTeal = Color(0xFF0B2A32)
    val GlassSurface = Color(0xB814343C)
    val GlassElevated = Color(0xD6183D47)
    val GlassBorder = Color(0x28FFFFFF)
    val AquaGlow = Color(0xFF2FA8A3)
    val BrightAqua = Color(0xFF6CD4CF)
    val SunsetCoral = Color(0xFFDC7A54)
    val WarmAmber = Color(0xFFE99B6B)
    val VioletAccent = Color(0xFF7C5CC4)
    val IcyMint = Color(0xFFCDE9E7)
    val TextPrimary = Color(0xFFF3FAFA)
    val TextSecondary = Color(0xFF93AFB3)
    val TextMuted = Color(0xFF6B8A8E)
    val OnMint = Color(0xFF082026)
}

private val AuraDarkScheme = darkColorScheme(
    primary = AuraColors.IcyMint,
    onPrimary = AuraColors.OnMint,
    secondary = AuraColors.AquaGlow,
    onSecondary = AuraColors.DeepTeal,
    tertiary = AuraColors.SunsetCoral,
    background = AuraColors.DeepTeal,
    onBackground = AuraColors.TextPrimary,
    surface = AuraColors.MidTeal,
    onSurface = AuraColors.TextPrimary,
    surfaceVariant = AuraColors.GlassSurface,
    onSurfaceVariant = AuraColors.TextSecondary,
    outline = AuraColors.GlassBorder
)

private val AuraTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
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
        letterSpacing = 0.6.sp,
        color = AuraColors.BrightAqua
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
