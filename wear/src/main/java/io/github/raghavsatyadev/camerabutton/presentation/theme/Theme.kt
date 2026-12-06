package io.github.raghavsatyadev.camerabutton.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme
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
 * Signature shutter-orange (#F57C00) + warm espresso (#322315..#493829) palette on Wear OLED
 * (#000000). Secondary containers stay in warm espresso so the center shutter unmistakably leads.
 */
private val BrandColors =
  ColorScheme(
    primary = Color(0xFFFF9838),
    primaryDim = Color(0xFFF57C00),
    primaryContainer = Color(0xFF7A3B00),
    onPrimary = Color(0xFF3B1800),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFEAC3A4),
    secondaryContainer = Color(0xFF3E2D1E),
    onSecondary = Color(0xFF3A220F),
    onSecondaryContainer = Color(0xFFF7DEC8),
    tertiary = Color(0xFFFFCC80),
    tertiaryContainer = Color(0xFF5A3B12),
    onTertiary = Color(0xFF3B2300),
    onTertiaryContainer = Color(0xFFFFE4BC),
    surfaceContainerLow = Color(0xFF322315),
    surfaceContainer = Color(0xFF3D2D1F),
    surfaceContainerHigh = Color(0xFF493829),
    onSurface = Color(0xFFFEE3CD),
    onSurfaceVariant = Color(0xFFE3C9B4),
    outline = Color(0xFFB9A18E),
    outlineVariant = Color(0xFF8C7563),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    error = Color(0xFFFFBFB0),
    errorContainer = Color(0xFF7D2C19),
    onError = Color(0xFF3B0600),
    onErrorContainer = Color(0xFFFFD7CE),
  )

/** Daylight variant of [BrandColors]: warm paper surfaces with a deeper shutter orange for contrast. */
private val BrandLightColors =
  ColorScheme(
    primary = Color(0xFF9A4A00),
    primaryDim = Color(0xFF7A3B00),
    primaryContainer = Color(0xFFFFDCC2),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF311300),
    secondary = Color(0xFF755845),
    secondaryContainer = Color(0xFFFFDCC4),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF2B1708),
    tertiary = Color(0xFF7A5900),
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF261900),
    surfaceContainerLow = Color(0xFFFCEBDD),
    surfaceContainer = Color(0xFFF6E5D7),
    surfaceContainerHigh = Color(0xFFF0DFD1),
    onSurface = Color(0xFF221A12),
    onSurfaceVariant = Color(0xFF52443A),
    outline = Color(0xFF85746A),
    outlineVariant = Color(0xFFD7C3B6),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF221A12),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF410002),
  )

/** Dark uses the watch's dynamic colours when it has them; light always uses the brand palette. */
@Composable
fun CameraButtonTheme(dark: Boolean = true, content: @Composable () -> Unit) {
  val colors = if (dark) dynamicColorScheme(LocalContext.current) ?: BrandColors else BrandLightColors
  MaterialTheme(
    colorScheme = colors,
    typography = CameraButtonTypography,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
