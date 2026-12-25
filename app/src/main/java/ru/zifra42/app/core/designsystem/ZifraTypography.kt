package ru.zifra42.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import ru.zifra42.app.R
import ru.zifra42.app.core.model.ZifraFont

private val Onest = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold),
)

private val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
)

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

fun ZifraFont.family(): FontFamily = when (this) {
    ZifraFont.ONEST -> Onest
    ZifraFont.MANROPE -> Manrope
    ZifraFont.INTER -> Inter
    ZifraFont.MONTSERRAT -> Montserrat
}

fun ZifraFont.previewFamily(): FontFamily = family()

private val zifraPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val zifraLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/**
 * Типографическая шкала Zifra. Onest - шрифт оригинального Mini App; все четыре
 * семьи имеют полные статические начертания 400-700, кириллицу, `·`, `№` и `tnum`.
 * `includeFontPadding = false` + `LineHeightStyle.Center` выравнивают бейджи и строки.
 */
object ZifraTypography {
    fun build(font: ZifraFont): Typography = Typography().withFamily(font.family())

    private fun Typography.withFamily(family: FontFamily): Typography = Typography(
        displayLarge = displayLarge.style(family, FontWeight.Bold, 32, 37, -0.55),
        displayMedium = displayMedium.style(family, FontWeight.Bold, 28, 33, -0.45),
        displaySmall = displaySmall.style(family, FontWeight.SemiBold, 22, 27, -0.3),
        headlineLarge = headlineLarge.style(family, FontWeight.Bold, 24, 29, -0.35),
        headlineMedium = headlineMedium.style(family, FontWeight.SemiBold, 20, 25, -0.25),
        headlineSmall = headlineSmall.style(family, FontWeight.SemiBold, 19, 24, -0.2),
        titleLarge = titleLarge.style(family, FontWeight.SemiBold, 17, 22, -0.15),
        titleMedium = titleMedium.style(family, FontWeight.SemiBold, 15, 20, -0.1),
        titleSmall = titleSmall.style(family, FontWeight.SemiBold, 14, 19, -0.05),
        bodyLarge = bodyLarge.style(family, FontWeight.Normal, 15, 22, -0.05),
        bodyMedium = bodyMedium.style(family, FontWeight.Normal, 14, 21, 0.0),
        bodySmall = bodySmall.style(family, FontWeight.Normal, 13, 18, 0.0),
        labelLarge = labelLarge.style(family, FontWeight.Medium, 14, 18, -0.05),
        labelMedium = labelMedium.style(family, FontWeight.Medium, 12, 16, 0.0),
        labelSmall = labelSmall.style(family, FontWeight.Medium, 11, 14, 0.1),
    )

    private fun TextStyle.style(
        family: FontFamily,
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        tracking: Double,
    ): TextStyle = copy(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = tracking.sp,
        platformStyle = zifraPlatformTextStyle,
        lineHeightStyle = zifraLineHeightStyle,
    )

    /** Табличные цифры: время и таймеры не меняют ширину при обновлении. */
    fun tabular(style: TextStyle): TextStyle = style.copy(fontFeatureSettings = "tnum, lnum")
}
