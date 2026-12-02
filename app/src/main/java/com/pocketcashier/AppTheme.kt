package com.pocketcashier

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ألوان الهوية الجديدة (أزرق داكن ملكي + أخضر زمردي)
val PrimaryBlue = Color(0xFF0F172A) // كحلي عميق جداً
val SecondaryBlue = Color(0xFF1E293B)
val AccentTeal = Color(0xFF10B981) // أخضر زمردي للأرباح والنجاح
val AccentOrange = Color(0xFFF59E0B) // للتنبيهات
val AccentRed = Color(0xFFEF4444) // للخسائر والأخطاء
val BackgroundLight = Color(0xFFF8FAFC) // رمادي فاتح جداً مريح للعين
val SurfaceLight = Color(0xFFFFFFFF)

val LightColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = PrimaryBlue,
    secondary = AccentTeal,
    onSecondary = Color.White,
    background = BackgroundLight,
    surface = SurfaceLight,
    error = AccentRed
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF94A3B8),
    onPrimary = PrimaryBlue,
    primaryContainer = SecondaryBlue,
    onPrimaryContainer = Color.White,
    secondary = AccentTeal,
    onSecondary = Color.White,
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    error = AccentRed
)

// توحيد الزوايا (شكل دائري احترافي)
val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp)
)

// توحيد الخطوط
val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 14.sp)
)

@Composable
fun PocketCashierTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
