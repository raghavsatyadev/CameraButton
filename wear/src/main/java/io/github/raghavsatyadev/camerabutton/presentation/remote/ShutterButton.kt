package io.github.raghavsatyadev.camerabutton.presentation.remote

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.presentation.Countdown
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.presentation.theme.luminousReadyRing

/**
 * The big round shutter. Its corners morph while pressed (expressive animated shapes), a ring
 * fills during the self-timer, and [pulse] gives it a small kick each time a photo is sent. A
 * press sinks it on a soft spring and lets it bounce back on release.
 */
@Composable
fun ShutterButton(
  enabled: Boolean,
  countdown: Countdown?,
  pulse: Animatable<Float, AnimationVector1D>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  flash: Animatable<Float, AnimationVector1D>? = null,
) {
  // Aim for where the ring should be when the current second ends, so it moves smoothly.
  val target = countdown?.let { 1f - (it.left - 1f) / it.total } ?: 0f
  val progress by
    animateFloatAsState(
      targetValue = target,
      animationSpec = if (countdown == null) snap() else tween(1_000, easing = LinearEasing),
      label = "countdown",
    )

  val interactionSource = remember { MutableInteractionSource() }
  // Read only inside graphicsLayer, so the press spring never recomposes the button.
  val pressScale = rememberPressScale(interactionSource, pressedScale = 0.92f)

  Box(
    modifier
      .aspectRatio(1f)
      .luminousReadyRing(
        connected = enabled,
        seedColor = MaterialTheme.colorScheme.primary,
        visible = countdown == null,
      ),
    contentAlignment = Alignment.Center,
  ) {
    if (countdown != null) {
      CircularProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxSize(),
        strokeWidth = 6.dp,
      )
    }
    val cancelTimerLabel = stringResource(R.string.cancel_timer)
    val animate = animationsEnabled()
    val defaultColors =
      IconButtonDefaults.filledIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      )
    val buttonColors =
      if (enabled) defaultColors
      else
        IconButtonDefaults.filledIconButtonColors(
          containerColor = defaultColors.disabledContainerColor,
          contentColor = defaultColors.disabledContentColor,
        )
    FilledIconButton(
      onClick = onClick,
      interactionSource = interactionSource,
      shapes = IconButtonDefaults.animatedShapes(),
      colors = buttonColors,
      modifier =
        Modifier.fillMaxSize()
          .padding(8.dp)
          .semantics { if (countdown != null) onClick(label = cancelTimerLabel, action = null) }
          .graphicsLayer {
            val scale = combinedScale(pulse.value, pressScale.value)
            scaleX = scale
            scaleY = scale
          },
    ) {
      AnimatedContent(
        targetState = countdown?.left,
        transitionSpec = {
          if (animate) (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
          else EnterTransition.None togetherWith ExitTransition.None
        },
        contentAlignment = Alignment.Center,
        label = "shutterContent",
      ) { left ->
        if (left != null) {
          Text(
            text = left.toString(),
            style = MaterialTheme.typography.numeralLarge.copy(fontFeatureSettings = "tnum"),
          )
        } else {
          Icon(
            painter = painterResource(R.drawable.ic_shutter),
            contentDescription = stringResource(R.string.take_photo),
            modifier = Modifier.fillMaxWidth(0.45f).aspectRatio(1f),
          )
        }
      }
    }
    if (flash != null) {
      ShutterFlashRing(flash = flash, modifier = Modifier.fillMaxSize())
    }
  }
}

/**
 * A spring-driven scale for a control: it sinks to [pressedScale] while [interactionSource] is
 * pressed and bounces back to 1 on release.
 */
@Composable
internal fun rememberPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float,
): State<Float> {
  val pressed by interactionSource.collectIsPressedAsState()
  return animateFloatAsState(
    targetValue = if (pressed) pressedScale else 1f,
    animationSpec =
      if (pressed) spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
      else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
    label = "pressScale",
  )
}

/**
 * Folds the shot [pulse] and the [press] spring into one scale without multiplying their dips (a tap
 * releases the press just as the pulse kicks in, which would stack to ~0.79x with two out-of-phase
 * bounces): the deepest dip and the largest overshoot win, summed so the result never jumps when
 * one of them crosses 1.
 */
internal fun combinedScale(pulse: Float, press: Float): Float =
  minOf(pulse, press, 1f) + maxOf(pulse, press, 1f) - 1f

// Render with: android studio render-compose-preview <this file> ShutterButtonIdlePreview

@WearPreviewDevices
@Composable
private fun ShutterButtonIdlePreview() {
  CameraButtonTheme {
    ShutterButton(enabled = true, countdown = null, pulse = remember { Animatable(1f) }, onClick = {})
  }
}

@WearPreviewDevices
@Composable
private fun ShutterButtonCountdownPreview() {
  CameraButtonTheme {
    ShutterButton(
      enabled = true,
      countdown = Countdown(left = 2, total = 3),
      pulse = remember { Animatable(1f) },
      onClick = {},
    )
  }
}
