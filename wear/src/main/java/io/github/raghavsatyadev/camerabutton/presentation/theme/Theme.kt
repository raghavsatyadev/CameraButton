package io.github.raghavsatyadev.camerabutton.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.dynamicColorScheme

/**
 * Brand scheme used when the watch offers no dynamic colours: shutter orange (#F57C00), generated
 * by MaterialKolor builder (Watch platform): https://materialkolor.com/t/AfV8AFMEABAMQ2FtZXJhQnV0dG9uVQ
 */
private val BrandColors =
  ColorScheme(
    primary = Color(0xFFFFC198),
    primaryDim = Color(0xFFE3935A),
    primaryContainer = Color(0xFF713703),
    onPrimary = Color(0xFF4A2100),
    onPrimaryContainer = Color(0xFFFFD9C1),
    secondary = Color(0xFFC7DFFF),
    secondaryContainer = Color(0xFF314862),
    onSecondary = Color(0xFF263D57),
    onSecondaryContainer = Color(0xFFCDE2FF),
    tertiary = Color(0xFFA6D2FF),
    tertiaryContainer = Color(0xFF55A4E5),
    onTertiary = Color(0xFF002C49),
    onTertiaryContainer = Color(0xFF001221),
    surfaceContainerLow = Color(0xFF322315),
    surfaceContainer = Color(0xFF3D2D1F),
    surfaceContainerHigh = Color(0xFF493829),
    onSurface = Color(0xFFFEE3CD),
    onSurfaceVariant = Color(0xFFE3C9B4),
    outline = Color(0xFFB9A18E),
    outlineVariant = Color(0xFF98826F),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    error = Color(0xFFFFBFB0),
    errorContainer = Color(0xFF7D2C19),
    onError = Color(0xFF3B0600),
    onErrorContainer = Color(0xFFFFD7CE),
  )

@Composable
fun CameraButtonTheme(content: @Composable () -> Unit) {
  val colors = dynamicColorScheme(LocalContext.current) ?: BrandColors
  MaterialTheme(colorScheme = colors, content = content)
}
