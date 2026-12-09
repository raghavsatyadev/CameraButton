package io.github.raghavsatyadev.camerabutton.presentation.theme

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun animationsEnabled(): Boolean {
  val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
  return scale > 0f
}

/** Shifts [this] hue ±16° toward a warmer/brighter neighbor instead of flat linear tinting. */
internal fun Color.hueShiftedLuminance(hueDeltaDegrees: Float = 16f, lightnessLift: Float = 0.12f): Color {
  val hsv = FloatArray(3)
  AndroidColor.colorToHSV(toArgb(), hsv)
  hsv[0] = (hsv[0] + hueDeltaDegrees + 360f) % 360f
  hsv[1] = (hsv[1] * 0.88f).coerceIn(0f, 1f)
  hsv[2] = (hsv[2] + lightnessLift).coerceIn(0f, 1f)
  return Color(AndroidColor.HSVToColor((alpha * 255).toInt().coerceIn(0, 255), hsv))
}

/**
 * Lightweight Wear OS luminous ready/connected ring derived from CameraButton's own seed hue.
 * Uses pure Compose Canvas brushes (no heavy shaders) and is strictly gated by [animationsEnabled].
 */
internal fun Modifier.luminousReadyRing(
  connected: Boolean,
  seedColor: Color,
  strokeWidth: Dp = 2.5.dp,
): Modifier = composed {
  val animate = connected && animationsEnabled()
  val warm = remember(seedColor) { seedColor.hueShiftedLuminance(16f, 0.14f) }
  val cool = remember(seedColor) { seedColor.hueShiftedLuminance(-14f, 0.06f) }

  val phase =
    if (animate) {
      val transition = rememberInfiniteTransition(label = "wear_ready_ring")
      val value by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = (2.0 * PI).toFloat(),
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 3800, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "wear_ring_phase",
        )
      value
    } else {
      0.8f
    }

  drawWithCache {
    val strokePx = strokeWidth.toPx()
    val ringAlpha = if (connected) 0.88f else 0.34f
    val haloAlpha = if (connected) 0.22f else 0.10f

    onDrawBehind {
      val maxRadius = size.minDimension * 0.5f
      val ringRadius = (maxRadius - strokePx * 0.5f - 2.dp.toPx()).coerceAtLeast(1f)
      val center = Offset(size.width * 0.5f, size.height * 0.5f)
      val dx = cos(phase) * ringRadius
      val dy = sin(phase) * ringRadius

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(warm.copy(alpha = haloAlpha), Color.Transparent),
            center = center,
            radius = maxRadius,
          ),
        radius = maxRadius,
        center = center,
      )
      drawCircle(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                warm.copy(alpha = ringAlpha),
                seedColor.copy(alpha = ringAlpha * 0.65f),
                cool.copy(alpha = ringAlpha * 0.35f),
              ),
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
          ),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx),
      )
    }
  }
}
