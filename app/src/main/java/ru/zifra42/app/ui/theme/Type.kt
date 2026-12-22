package ru.zifra42.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ru.zifra42.app.R

val Manrope = FontFamily(
    Font(R.font.manrope_variable, FontWeight.Normal),
    Font(R.font.manrope_variable, FontWeight.Medium),
    Font(R.font.manrope_variable, FontWeight.SemiBold),
    Font(R.font.manrope_variable, FontWeight.Bold),
)

private val BaseTypography = Typography()

private fun TextStyle.manrope(
    weight: FontWeight = FontWeight.Normal,
    fontSize: Int = 16,
    lineHeight: Int = fontSize + 6,
    tracking: Double = 0.0,
): TextStyle = copy(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = fontSize.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
)

val ZifraTypography: Typography = BaseTypography.copy(
    displayLarge = BaseTypography.displayLarge.manrope(FontWeight.Bold, 56, 62, -1.5),
    displayMedium = BaseTypography.displayMedium.manrope(FontWeight.Bold, 46, 52, -1.0),
    displaySmall = BaseTypography.displaySmall.manrope(FontWeight.SemiBold, 38, 44, -0.8),
    headlineLarge = BaseTypography.headlineLarge.manrope(FontWeight.Bold, 34, 40, -0.7),
    headlineMedium = BaseTypography.headlineMedium.manrope(FontWeight.SemiBold, 28, 34, -0.4),
    headlineSmall = BaseTypography.headlineSmall.manrope(FontWeight.SemiBold, 24, 30, -0.25),
    titleLarge = BaseTypography.titleLarge.manrope(FontWeight.SemiBold, 21, 27, -0.15),
    titleMedium = BaseTypography.titleMedium.manrope(FontWeight.SemiBold, 17, 23, 0.0),
    titleSmall = BaseTypography.titleSmall.manrope(FontWeight.Medium, 15, 21, 0.05),
    bodyLarge = BaseTypography.bodyLarge.manrope(FontWeight.Normal, 16, 24, 0.15),
    bodyMedium = BaseTypography.bodyMedium.manrope(FontWeight.Normal, 14, 21, 0.1),
    bodySmall = BaseTypography.bodySmall.manrope(FontWeight.Normal, 12, 17, 0.25),
    labelLarge = BaseTypography.labelLarge.manrope(FontWeight.SemiBold, 14, 19, 0.05),
    labelMedium = BaseTypography.labelMedium.manrope(FontWeight.Medium, 12, 16, 0.3),
    labelSmall = BaseTypography.labelSmall.manrope(FontWeight.SemiBold, 11, 15, 0.55),
)
