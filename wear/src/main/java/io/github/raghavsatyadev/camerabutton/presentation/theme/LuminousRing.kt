package io.github.raghavsatyadev.camerabutton.presentation.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.motion.hueShiftedLuminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STATIC_PHASE = 0.8f
private const val RING_ANIMATE_MS = 5_000
private const val RING_PERIOD_MS = 3_800

/**
 * Lightweight Wear OS luminous ready/connected ring derived from CameraButton's own seed hue.
 * Uses pure Compose Canvas brushes (no heavy shaders), is gated by [animationsEnabled], animates
 * for 5 s after connecting, and reads the phase only in the draw pass so idle frames stay still.
 */
internal fun Modifier.luminousReadyRing(
  connected: Boolean,
  seedColor: Color,
  strokeWidth: Dp = 2.5.dp,
  visible: Boolean = true,
): Modifier = composed {
  val animate = connected && animationsEnabled()
  val warm = remember(seedColor) { seedColor.hueShiftedLuminance(16f, 0.14f) }
  val cool = remember(seedColor) { seedColor.hueShiftedLuminance(-14f, 0.06f) }
  val phase = remember { Animatable(STATIC_PHASE) }
  val isVisible by rememberUpdatedState(visible)

  LaunchedEffect(animate) {
    if (animate) {
      phase.snapTo(STATIC_PHASE)
      val delta = (2.0 * PI * RING_ANIMATE_MS / RING_PERIOD_MS).toFloat()
      phase.animateTo(
        targetValue = STATIC_PHASE + delta,
        animationSpec = tween(durationMillis = RING_ANIMATE_MS, easing = LinearEasing),
      )
    } else {
      phase.snapTo(STATIC_PHASE)
    }
  }

  drawWithCache {
    val strokePx = strokeWidth.toPx()
    val ringAlpha = if (connected) 0.88f else 0.34f
    val haloAlpha = if (connected) 0.22f else 0.10f
    val maxRadius = size.minDimension * 0.5f
    val ringRadius = (maxRadius - strokePx * 0.5f - 2.dp.toPx()).coerceAtLeast(1f)
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val haloBrush =
      Brush.radialGradient(
        colors = listOf(warm.copy(alpha = haloAlpha), Color.Transparent),
        center = center,
        radius = maxRadius,
      )
    val ringColors =
      listOf(
        warm.copy(alpha = ringAlpha),
        seedColor.copy(alpha = ringAlpha * 0.65f),
        cool.copy(alpha = ringAlpha * 0.35f),
      )
    val stroke = Stroke(width = strokePx)

    onDrawBehind {
      if (!isVisible) return@onDrawBehind
      val angle = phase.value
      val dx = cos(angle) * ringRadius
      val dy = sin(angle) * ringRadius

      drawCircle(brush = haloBrush, radius = maxRadius, center = center)
      drawCircle(
        brush =
          Brush.linearGradient(
            colors = ringColors,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
          ),
        radius = ringRadius,
        center = center,
        style = stroke,
      )
    }
  }
}
