package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// فونت فارسی وزیرمتن بسته‌بندی‌شده به صورت محلی در منابع برنامه
val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold)
)

// دقیقاً ۵ سبک متنی با ارتفاع خط مناسب حروف‌چینی فارسی
object AppTextStyles {
    val title = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 34.sp
    )
    val heading = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 27.sp
    )
    val body = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 25.sp
    )
    val label = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 20.sp
    )
    val caption = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 18.sp
    )
}

// نگاشت ۵ سبک متنی به تایپوگرافی Material 3 برای سازگاری صفحات فعلی
val ParrotTypography = Typography(
    displaySmall = AppTextStyles.title,
    headlineMedium = AppTextStyles.title,
    headlineSmall = AppTextStyles.heading,
    titleLarge = AppTextStyles.title,
    titleMedium = AppTextStyles.heading,
    titleSmall = AppTextStyles.label,
    bodyLarge = AppTextStyles.body,
    bodyMedium = AppTextStyles.body,
    bodySmall = AppTextStyles.caption,
    labelLarge = AppTextStyles.label,
    labelMedium = AppTextStyles.label,
    labelSmall = AppTextStyles.caption
)
