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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.DarkModePref

private val ParrotLightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealSoftLight,
    onPrimaryContainer = TealDark,
    secondary = AmberAccent,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = AmberSoftLight,
    onSecondaryContainer = Color(0xFF5A3D00),
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessSoftLight,
    onTertiaryContainer = Color(0xFF0A4721),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoftLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE1ECE9)
)

private val ParrotDarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF00382F),
    primaryContainer = TealSoftDark,
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF3A2500),
    secondaryContainer = AmberSoftDark,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF003915),
    tertiaryContainer = SuccessSoftDark,
    onTertiaryContainer = Color(0xFFBBF7D0),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = DangerSoftDark,
    onErrorContainer = Color(0xFFFECACA),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF23332E)
)

private val ParrotShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// تم مرکزی طوطی‌یار با پشتیبانی از حالت تاریک و چیدمان اجباری راست‌به‌چپ (RTL)
@Composable
fun ParrotYarTheme(
    darkModePref: DarkModePref = DarkModePref.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePref) {
        DarkModePref.SYSTEM -> isSystemInDarkTheme()
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
    }
    val colors = if (isDark) ParrotDarkColors else ParrotLightColors

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colors,
            typography = ParrotTypography,
            shapes = ParrotShapes,
            content = content
        )
    }
}
