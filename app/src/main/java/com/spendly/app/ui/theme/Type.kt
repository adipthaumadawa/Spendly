package com.spendly.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.spendly.app.data.preferences.Language
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.unit.sp
import com.spendly.app.R

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

private fun inter(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.4f).sp,
    letterSpacing = 0.sp
)

internal val SpendlyTypography = Typography(
    headlineLarge = inter(36, FontWeight.SemiBold),
    headlineMedium = inter(28, FontWeight.SemiBold),
    headlineSmall = inter(24, FontWeight.SemiBold),
    titleMedium = inter(18, FontWeight.SemiBold),
    bodyLarge = inter(16),
    bodyMedium = inter(14),
    bodySmall = inter(13),
    labelLarge = inter(16, FontWeight.SemiBold),
    labelMedium = inter(14, FontWeight.SemiBold),
    labelSmall = inter(10, FontWeight.SemiBold)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
internal val ActivityHeading = TextStyle(
    fontFamily = FontFamily(
        Font(R.font.playfair_display, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    ),
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = 0.sp
)

private val Sinhala = FontFamily(
    Font(R.font.abhaya_regular, FontWeight.Normal),
    Font(R.font.abhaya_bold, FontWeight.SemiBold),
    Font(R.font.abhaya_bold, FontWeight.Bold)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Tamil = FontFamily(
    Font(R.font.noto_sans_tamil),
    Font(R.font.noto_sans_tamil, weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val TamilHeading = FontFamily(
    Font(R.font.noto_serif_tamil, weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

internal fun typographyFor(language: Language): Typography {
    val family = when (language) {
        Language.English -> return SpendlyTypography
        Language.Sinhala -> Sinhala
        Language.Tamil -> Tamil
    }
    fun TextStyle.localized() = copy(fontFamily = family, lineHeight = (fontSize.value * 1.5f).sp)
    return SpendlyTypography.copy(
        headlineLarge = SpendlyTypography.headlineLarge.localized(),
        headlineMedium = SpendlyTypography.headlineMedium.localized(),
        headlineSmall = SpendlyTypography.headlineSmall.localized(),
        titleMedium = SpendlyTypography.titleMedium.localized(),
        bodyLarge = SpendlyTypography.bodyLarge.localized(),
        bodyMedium = SpendlyTypography.bodyMedium.localized(),
        bodySmall = SpendlyTypography.bodySmall.localized(),
        labelLarge = SpendlyTypography.labelLarge.localized(),
        labelMedium = SpendlyTypography.labelMedium.localized(),
        labelSmall = SpendlyTypography.labelSmall.localized()
    )
}

@Composable
internal fun SetupHeadingStyle(): TextStyle {
    val language = LocalContext.current.resources.configuration.locales[0].language
    return when (language) {
        "si" -> ActivityHeading.copy(fontFamily = Sinhala, fontSize = 26.sp, lineHeight = 39.sp)
        "ta" -> ActivityHeading.copy(fontFamily = TamilHeading, fontSize = 26.sp, lineHeight = 39.sp)
        else -> ActivityHeading.copy(fontSize = 26.sp, lineHeight = 36.4.sp)
    }
}
