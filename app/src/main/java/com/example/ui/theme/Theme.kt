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
    primary = PrimaryBrand,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = PrimaryBrand,
    secondary = LightTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessSoftLight,
    onTertiaryContainer = SuccessGreen,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoftLight,
    onErrorContainer = DangerRed,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val ParrotDarkColors = darkColorScheme(
    primary = PrimaryBrandDark,
    onPrimary = PrimaryOnDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = PrimaryContainerLight,
    secondary = DarkTextSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = SuccessGreenDark,
    onTertiary = SuccessOnDark,
    tertiaryContainer = SuccessSoftDark,
    onTertiaryContainer = SuccessSoftLight,
    error = DangerRedDark,
    onError = DangerOnDark,
    errorContainer = DangerSoftDark,
    onErrorContainer = DangerSoftLight,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val ParrotShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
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
