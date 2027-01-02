package io.github.raghavsatyadev.camerabutton.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import io.github.raghavsatyadev.camerabutton.R

private const val TabularNumerals = "tnum"
private const val OledOpticalGrade = -25
private const val LightOpticalGrade = 0
private const val WatchExpressiveRond = 80f
private const val WatchBodyRond = 30f

@OptIn(ExperimentalTextApi::class)
private fun wearGoogleSansFlex(
  opsz: Float,
  rond: Float,
  grade: Int,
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
            FontVariation.grade(grade),
            FontVariation.Setting("opsz", opsz),
            FontVariation.Setting("ROND", rond),
          ),
      )
    }
  )
}

private fun buildCameraButtonTypography(grade: Int): Typography {
  val heroFamily = wearGoogleSansFlex(opsz = 72f, rond = WatchExpressiveRond, grade = grade, wdth = 96f)
  val numeralFamily = wearGoogleSansFlex(opsz = 56f, rond = WatchExpressiveRond, grade = grade, wdth = 96f)
  val titleLabelFamily = wearGoogleSansFlex(opsz = 24f, rond = WatchExpressiveRond, grade = grade, wdth = 100f)
  val bodyFamily = wearGoogleSansFlex(opsz = 16f, rond = WatchBodyRond, grade = grade, wdth = 100f)
  val base = Typography(defaultFontFamily = bodyFamily)
  return base.copy(
    arcLarge = base.arcLarge.copy(fontFamily = titleLabelFamily),
    arcMedium = base.arcMedium.copy(fontFamily = titleLabelFamily),
    arcSmall = base.arcSmall.copy(fontFamily = titleLabelFamily),
    displayLarge =
      base.displayLarge.copy(
        fontFamily = heroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    displayMedium =
      base.displayMedium.copy(
        fontFamily = heroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    displaySmall =
      base.displaySmall.copy(
        fontFamily = heroFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralExtraLarge =
      base.numeralExtraLarge.copy(
        fontFamily = heroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralLarge =
      base.numeralLarge.copy(
        fontFamily = heroFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralMedium =
      base.numeralMedium.copy(
        fontFamily = numeralFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralSmall =
      base.numeralSmall.copy(
        fontFamily = numeralFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    numeralExtraSmall =
      base.numeralExtraSmall.copy(
        fontFamily = numeralFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    titleLarge =
      base.titleLarge.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    titleMedium =
      base.titleMedium.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TabularNumerals,
      ),
    titleSmall =
      base.titleSmall.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelLarge =
      base.labelLarge.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelMedium =
      base.labelMedium.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    labelSmall =
      base.labelSmall.copy(
        fontFamily = titleLabelFamily,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyLarge =
      base.bodyLarge.copy(
        fontFamily = bodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyMedium =
      base.bodyMedium.copy(
        fontFamily = bodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodySmall =
      base.bodySmall.copy(
        fontFamily = bodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
    bodyExtraSmall =
      base.bodyExtraSmall.copy(
        fontFamily = bodyFamily,
        fontFeatureSettings = TabularNumerals,
      ),
  )
}

internal val DarkCameraButtonTypography = buildCameraButtonTypography(OledOpticalGrade)
internal val LightCameraButtonTypography = buildCameraButtonTypography(LightOpticalGrade)

/** Borealis Gold shutter + Cobalt pairing on pure OLED black (`#000000`) and smoked glass. */
private val BrandColors =
  ColorScheme(
    primary = EnergyHue.Gold.core,
    primaryDim = EnergyHue.Gold.mid,
    primaryContainer = Color(0xFF2B2108),
    onPrimary = Color(0xFF07130D),
    onPrimaryContainer = Color(0xFFFFF2CC),
    secondary = EnergyHue.Cobalt.darkInk,
    secondaryContainer = Color(0xFF101F3A),
    onSecondary = Color(0xFF07130D),
    onSecondaryContainer = Color(0xFFDCEAFF),
    tertiary = EnergyHue.Emerald.darkInk,
    tertiaryContainer = Color(0xFF08261B),
    onTertiary = Color(0xFF07130D),
    onTertiaryContainer = Color(0xFFD3FFE9),
    surfaceContainerLow = Color(0xFF0B0D12),
    surfaceContainer = Color(0xFF12151D),
    surfaceContainerHigh = Color(0xFF1A1E28),
    onSurface = Color(0xFFF5F7FA),
    onSurfaceVariant = Color(0xFFA8B0BD),
    outline = Color(0xFF475061),
    outlineVariant = Color(0xFF232834),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F7FA),
    error = EnergyHue.Coral.darkInk,
    errorContainer = Color(0xFF331116),
    onError = Color(0xFF07130D),
    onErrorContainer = Color(0xFFFFDCE0),
  )

/** Borealis daylight variant: pure `#FFFFFF` canvas, crystal frost glass, deep Gold & Cobalt. */
private val BrandLightColors =
  ColorScheme(
    primary = EnergyHue.Gold.ink,
    primaryDim = EnergyHue.Gold.core,
    primaryContainer = Color(0xFFFFF3CC),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF261A00),
    secondary = EnergyHue.Cobalt.ink,
    secondaryContainer = Color(0xFFDCEAFF),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF0A1F44),
    tertiary = EnergyHue.Emerald.ink,
    tertiaryContainer = Color(0xFFD2F7E4),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF052919),
    surfaceContainerLow = Color(0xFFF7F9FC),
    surfaceContainer = Color(0xFFEFF3F8),
    surfaceContainerHigh = Color(0xFFE6ECF5),
    onSurface = Color(0xFF07130D),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFD8E0EB),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF07130D),
    error = EnergyHue.Coral.ink,
    errorContainer = Color(0xFFFFDCE0),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF3D0A10),
  )

/** Borealis Wear OS theme syncing Wear M3 + AppKit Energy tokens and signature Gold hue. */
@Composable
fun CameraButtonTheme(dark: Boolean = true, content: @Composable () -> Unit) {
  val colors = if (dark) BrandColors else BrandLightColors
  val energyScheme =
    if (dark) energyDarkColorScheme(EnergyHue.Gold) else energyLightColorScheme(EnergyHue.Gold)
  CompositionLocalProvider(LocalAppEnergyHue provides EnergyHue.Gold) {
    androidx.compose.material3.MaterialTheme(colorScheme = energyScheme) {
      MaterialTheme(
        colorScheme = colors,
        typography = if (dark) DarkCameraButtonTypography else LightCameraButtonTypography,
        motionScheme = MotionScheme.expressive(),
        content = content,
      )
    }
  }
}
