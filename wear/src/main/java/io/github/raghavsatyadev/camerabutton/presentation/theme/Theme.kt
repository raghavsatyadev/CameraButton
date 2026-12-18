package io.github.raghavsatyadev.camerabutton.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import io.github.raghavsatyadev.camerabutton.R

private const val TabularNumerals = "tnum"
private const val OledOpticalGrade = -25
private const val WatchExpressiveRond = 80f
private const val WatchBodyRond = 30f

@OptIn(ExperimentalTextApi::class)
private fun wearGoogleSansFlex(
  opsz: Float,
  rond: Float,
  wdth: Float = 100f,
): FontFamily {
  val weights =
    listOf(
      FontWeight.Normal,
      FontWeight.Medium,
      FontWeight.SemiBold,
      FontWeight.Bold,
    )
  return FontFamily(
    weights.map { weight ->
      Font(
        resId = R.font.gflex_variable,
        weight = weight,
        variationSettings =
          FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.width(wdth),
            FontVariation.grade(OledOpticalGrade),
            FontVariation.Setting("opsz", opsz),
            FontVariation.Setting("ROND", rond),
          ),
      )
    }
  )
}

private val WearHeroFamily = wearGoogleSansFlex(opsz = 72f, rond = WatchExpressiveRond, wdth = 96f)
private val WearNumeralFamily = wearGoogleSansFlex(opsz = 56f, rond = WatchExpressiveRond, wdth = 96f)
private val WearTitleLabelFamily = wearGoogleSansFlex(opsz = 24f, rond = WatchExpressiveRond, wdth = 100f)
private val WearBodyFamily = wearGoogleSansFlex(opsz = 16f, rond = WatchBodyRond, wdth = 100f)

private val BaseWearTypography = Typography(defaultFontFamily = WearBodyFamily)

internal val CameraButtonTypography =
  BaseWearTypography.copy(
    arcLarge = BaseWearTypography.arcLarge.copy(fontFamily = WearTitleLabelFamily),
    arcMedium = BaseWearTypography.arcMedium.copy(fontFamily = WearTitleLabelFamily),
    arcSmall = BaseWearTypography.arcSmall.copy(fontFamily = WearTitleLabelFamily),
    displayLarge =
      BaseWearTypography.displayLarge.copy(
        fontFamily = WearHeroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    displayMedium =
      BaseWearTypography.displayMedium.copy(
        fontFamily = WearHeroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    displaySmall =
      BaseWearTypography.displaySmall.copy(
        fontFamily = WearHeroFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralExtraLarge =
      BaseWearTypography.numeralExtraLarge.copy(
        fontFamily = WearHeroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralLarge =
      BaseWearTypography.numeralLarge.copy(
        fontFamily = WearHeroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralMedium =
      BaseWearTypography.numeralMedium.copy(
        fontFamily = WearNumeralFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralSmall =
      BaseWearTypography.numeralSmall.copy(
        fontFamily = WearNumeralFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralExtraSmall =
      BaseWearTypography.numeralExtraSmall.copy(
        fontFamily = WearNumeralFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    titleLarge =
      BaseWearTypography.titleLarge.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    titleMedium =
      BaseWearTypography.titleMedium.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    titleSmall =
      BaseWearTypography.titleSmall.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelLarge =
      BaseWearTypography.labelLarge.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelMedium =
      BaseWearTypography.labelMedium.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelSmall =
      BaseWearTypography.labelSmall.copy(
        fontFamily = WearTitleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyLarge =
      BaseWearTypography.bodyLarge.copy(
        fontFamily = WearBodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyMedium =
      BaseWearTypography.bodyMedium.copy(
        fontFamily = WearBodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodySmall =
      BaseWearTypography.bodySmall.copy(
        fontFamily = WearBodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyExtraSmall =
      BaseWearTypography.bodyExtraSmall.copy(
        fontFamily = WearBodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
  )

/**
 * From the logo: the red shutter on indigo-violet, on OLED black. Secondary containers stay violet so
 * the shutter is the only red on screen.
 */
private val BrandColors =
  ColorScheme(
    primary = Color(0xFFFF9288),
    primaryDim = Color(0xFFFF544C),
    primaryContainer = Color(0xFF801B19),
    onPrimary = Color(0xFF580005),
    onPrimaryContainer = Color(0xFFFFDEDA),
    secondary = Color(0xFFC8BFFC),
    secondaryContainer = Color(0xFF423B6F),
    onSecondary = Color(0xFF272053),
    onSecondaryContainer = Color(0xFFE8E2FF),
    tertiary = Color(0xFFA9C7FF),
    tertiaryContainer = Color(0xFF064281),
    onTertiary = Color(0xFF002753),
    onTertiaryContainer = Color(0xFFDAE6FF),
    surfaceContainerLow = Color(0xFF1B1828),
    surfaceContainer = Color(0xFF211D2F),
    surfaceContainerHigh = Color(0xFF292539),
    onSurface = Color(0xFFE9E4EA),
    onSurfaceVariant = Color(0xFFC4BFCA),
    outline = Color(0xFF8E8A94),
    outlineVariant = Color(0xFF464159),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE9E4EA),
    error = Color(0xFFFFB692),
    errorContainer = Color(0xFF722D00),
    onError = Color(0xFF481A00),
    onErrorContainer = Color(0xFFFFDFD1),
  )

/** Daylight variant of [BrandColors]: pale violet surfaces with a deeper shutter red for contrast. */
private val BrandLightColors =
  ColorScheme(
    primary = Color(0xFFBA191E),
    primaryDim = Color(0xFF941919),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF500004),
    secondary = Color(0xFF5E588D),
    secondaryContainer = Color(0xFFE5DEFF),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF231C4E),
    tertiary = Color(0xFF315F9F),
    tertiaryContainer = Color(0xFFD6E3FF),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF00234B),
    surfaceContainerLow = Color(0xFFF7F2F7),
    surfaceContainer = Color(0xFFF1ECF2),
    surfaceContainerHigh = Color(0xFFEBE6ED),
    onSurface = Color(0xFF1E1D22),
    onSurfaceVariant = Color(0xFF48454E),
    outline = Color(0xFF79757F),
    outlineVariant = Color(0xFFC9C4D0),
    background = Color(0xFFFDF8FD),
    onBackground = Color(0xFF1E1D22),
    error = Color(0xFF9F4200),
    errorContainer = Color(0xFFFFDBCB),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF411700),
  )

/** Both themes always use the logo's palette, never the watch face's colours. */
@Composable
fun CameraButtonTheme(dark: Boolean = true, content: @Composable () -> Unit) {
  val colors = if (dark) BrandColors else BrandLightColors
  MaterialTheme(
    colorScheme = colors,
    typography = CameraButtonTypography,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
