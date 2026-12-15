package io.github.raghavsatyadev.camerabutton.presentation.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

@Composable
private fun rememberPhase(durationMillis: Int, label: String, reverse: Boolean = false): Float {
  if (!animationsEnabled()) return 0.45f
  val transition = rememberInfiniteTransition(label = label)
  val value by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = LinearEasing),
          repeatMode = if (reverse) RepeatMode.Reverse else RepeatMode.Restart,
        ),
      label = "${label}_value",
    )
  return value
}

/**
 * Animated round-watch-to-phone shutter graphic: pulsing watch shutter button on the left,
 * traveling Bluetooth HID signal packets across the arc, and a phone camera lens flash on the right.
 */
@Composable
fun WatchShutterLinkGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val phase = rememberPhase(durationMillis = 2600, label = "watchShutterLink")
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cy = h * 0.52f
    val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left: round watch bezel + pulsing shutter core
    val watchR = min(w * 0.16f, h * 0.34f)
    val watchCenter = Offset(w * 0.22f, cy)
    val strapW = watchR * 0.85f
    val strapH = watchR * 0.42f
    drawRoundRect(
      color = accentColor.copy(alpha = 0.22f),
      topLeft = Offset(watchCenter.x - strapW / 2f, watchCenter.y - watchR - strapH * 0.72f),
      size = Size(strapW, strapH),
      cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawRoundRect(
      color = accentColor.copy(alpha = 0.22f),
      topLeft = Offset(watchCenter.x - strapW / 2f, watchCenter.y + watchR - strapH * 0.28f),
      size = Size(strapW, strapH),
      cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawCircle(color = accentColor.copy(alpha = 0.14f), radius = watchR, center = watchCenter)
    drawCircle(color = accentColor, radius = watchR, center = watchCenter, style = stroke)

    val pulse = 0.56f + 0.12f * sin(phase * 2f * PI.toFloat())
    drawCircle(color = accentColor, radius = watchR * pulse, center = watchCenter)

    // Right: phone camera viewfinder + lens capture ring
    val phoneW = w * 0.21f
    val phoneH = h * 0.68f
    val phoneLeft = w * 0.68f
    val phoneTop = cy - phoneH / 2f
    drawRoundRect(
      color = secondaryColor.copy(alpha = 0.14f),
      topLeft = Offset(phoneLeft, phoneTop),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(9.dp.toPx()),
    )
    drawRoundRect(
      color = secondaryColor,
      topLeft = Offset(phoneLeft, phoneTop),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(9.dp.toPx()),
      style = stroke,
    )
    val lensCenter = Offset(phoneLeft + phoneW * 0.5f, cy)
    val flashPulse = ((phase + 0.7f) % 1f)
    drawCircle(
      color = accentColor.copy(alpha = (1f - flashPulse) * 0.45f),
      radius = phoneW * (0.20f + flashPulse * 0.22f),
      center = lensCenter,
      style = Stroke(width = 1.8.dp.toPx()),
    )
    drawCircle(color = secondaryColor, radius = phoneW * 0.18f, center = lensCenter)

    // Signal bridge arc with traveling HID pulse dot
    val startX = watchCenter.x + watchR + 6.dp.toPx()
    val endX = phoneLeft - 6.dp.toPx()
    val midX = (startX + endX) * 0.5f
    val lift = h * 0.24f
    val arcPath =
      Path().apply {
        moveTo(startX, cy)
        quadraticTo(midX, cy - lift, endX, cy)
      }
    drawPath(path = arcPath, color = accentColor.copy(alpha = 0.35f), style = stroke)

    for (i in 0 until 2) {
      val t = (phase + i * 0.5f) % 1f
      val inv = 1f - t
      val px = inv * inv * startX + 2 * inv * t * midX + t * t * endX
      val py = inv * inv * cy + 2 * inv * t * (cy - lift) + t * t * cy
      drawCircle(
        color = if (i == 0) accentColor else secondaryColor,
        radius = (3.5f + sin(t * PI).toFloat() * 2f).dp.toPx(),
        center = Offset(px, py),
      )
    }
  }
}

/** Animated self-timer sweep ring around a central shutter dot for the Group Timer branch. */
@Composable
fun TimerArcGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val phase = rememberPhase(durationMillis = 2400, label = "timerArc")
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val radius = min(size.width, size.height) * 0.36f
    val strokeW = 4.dp.toPx()

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
          center = Offset(cx, cy),
          radius = radius * 1.45f,
        ),
      radius = radius * 1.45f,
      center = Offset(cx, cy),
    )
    drawCircle(
      color = secondaryColor.copy(alpha = 0.24f),
      radius = radius,
      center = Offset(cx, cy),
      style = Stroke(width = strokeW),
    )
    drawArc(
      color = accentColor,
      startAngle = -90f,
      sweepAngle = 360f * phase,
      useCenter = false,
      topLeft = Offset(cx - radius, cy - radius),
      size = Size(radius * 2f, radius * 2f),
      style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )
    drawCircle(color = accentColor, radius = radius * 0.42f, center = Offset(cx, cy))
  }
}

/** Round watch silhouette with highlighted side stem button and shutter ripples for Hands-Free mode. */
@Composable
fun HandsFreeButtonGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val breath = rememberPhase(durationMillis = 1800, label = "handsFree", reverse = true)
  Canvas(modifier = modifier) {
    val cx = size.width * 0.46f
    val cy = size.height * 0.5f
    val r = min(size.width, size.height) * 0.34f
    val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)

    drawCircle(color = accentColor.copy(alpha = 0.14f), radius = r, center = Offset(cx, cy))
    drawCircle(color = secondaryColor, radius = r, center = Offset(cx, cy), style = stroke)
    drawCircle(
      color = accentColor.copy(alpha = 0.35f + 0.45f * breath),
      radius = r * (0.40f + 0.08f * breath),
      center = Offset(cx, cy),
    )

    // Highlighted side stem button on upper-right edge
    val btnX = cx + r + 3.dp.toPx()
    val btnY = cy - r * 0.42f
    drawRoundRect(
      color = accentColor,
      topLeft = Offset(btnX, btnY),
      size = Size(6.dp.toPx(), r * 0.56f),
      cornerRadius = CornerRadius(3.dp.toPx()),
    )

    // Outward haptic / trigger arcs from the side button
    for (i in 0 until 2) {
      val waveR = (10f + i * 7f + breath * 5f).dp.toPx()
      drawArc(
        color = accentColor.copy(alpha = (0.75f - i * 0.3f) * (0.5f + 0.5f * breath)),
        startAngle = -42f,
        sweepAngle = 84f,
        useCenter = false,
        topLeft = Offset(btnX + 4.dp.toPx() - waveR, btnY + r * 0.28f - waveR),
        size = Size(waveR * 2f, waveR * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

@WearPreviewDevices
@Composable
private fun OnboardingGraphicsDarkPreview() {
  CameraButtonTheme(dark = true) {
    CameraOnboardingM3Theme(darkTheme = true) {
      Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WatchShutterLinkGraphic(Modifier.fillMaxWidth().height(72.dp))
        TimerArcGraphic(Modifier.fillMaxWidth().height(56.dp))
      }
    }
  }
}

@WearPreviewDevices
@Composable
private fun OnboardingGraphicsLightPreview() {
  CameraButtonTheme(dark = false) {
    CameraOnboardingM3Theme(darkTheme = false) {
      HandsFreeButtonGraphic(Modifier.fillMaxSize().padding(24.dp))
    }
  }
}
