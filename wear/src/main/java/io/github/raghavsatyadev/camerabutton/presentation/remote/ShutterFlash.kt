package io.github.raghavsatyadev.camerabutton.presentation.remote

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

/** Total length of the shutter flash. One pass, no loop, so the watch can sleep right after. */
const val SHUTTER_FLASH_MS = 180

/** Fraction of the flash at which the ring is fully visible; the rest fades it out. */
private const val FLASH_PEAK = 0.3f

/**
 * Runs the one-shot shutter flash: the progress goes 0 to 1 over [SHUTTER_FLASH_MS] and then rests
 * at 1, where the ring is invisible. Call it only after the shutter key was really sent.
 */
suspend fun Animatable<Float, AnimationVector1D>.playShutterFlash() {
  snapTo(0f)
  animateTo(1f, tween(durationMillis = SHUTTER_FLASH_MS, easing = LinearEasing))
}

/**
 * A thin ring that snaps out of the shutter's rim and fades: alpha peaks at [FLASH_PEAK] and the ring
 * grows a little. Drawn only while [flash] is in between 0 and 1, so it costs nothing at rest and
 * never animates forever.
 */
@Composable
fun ShutterFlashRing(flash: Animatable<Float, AnimationVector1D>, modifier: Modifier = Modifier) {
  val color = MaterialTheme.colorScheme.onSurface
  Canvas(modifier.fillMaxSize()) {
    val progress = flash.value
    if (progress <= 0f || progress >= 1f) return@Canvas
    val radius = size.minDimension / 2f * (0.96f + 0.08f * progress)
    drawCircle(
      color = color,
      radius = radius,
      center = center,
      alpha = shutterFlashAlpha(progress),
      style = Stroke(width = 4.dp.toPx()),
    )
  }
}

/** Triangle curve: 0 at the start, 1 at [FLASH_PEAK], 0 at the end. */
internal fun shutterFlashAlpha(progress: Float): Float =
  if (progress < FLASH_PEAK) progress / FLASH_PEAK else (1f - progress) / (1f - FLASH_PEAK)

// Render with: android studio render-compose-preview <this file> ShutterFlashPeakPreview

@WearPreviewDevices
@Composable
private fun ShutterFlashPeakPreview() {
  CameraButtonTheme {
    Box(Modifier.size(120.dp)) { ShutterFlashRing(flash = remember { Animatable(0.3f) }) }
  }
}

@WearPreviewDevices
@Composable
private fun ShutterFlashRestPreview() {
  CameraButtonTheme {
    Box(Modifier.size(120.dp)) { ShutterFlashRing(flash = remember { Animatable(0f) }) }
  }
}
