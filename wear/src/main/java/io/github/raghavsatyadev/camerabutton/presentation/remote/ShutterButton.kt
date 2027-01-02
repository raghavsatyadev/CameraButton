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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.presentation.Countdown
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.presentation.theme.luminousReadyRing

private val EnergyInk = Color(0xFF07130D)

/**
 * Borealis Gold volumetric shutter orb. Glows with a hue-shifting Gold-to-Blossom gradient when
 * connected (or quiet smoked glass when disconnected), morphs on press, shows a smooth ring during
 * the self-timer, and kicks via [pulse] on each sent shot.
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
  val target = countdown?.let { 1f - (it.left - 1f) / it.total } ?: 0f
  val progress by
    animateFloatAsState(
      targetValue = target,
      animationSpec = if (countdown == null) snap() else tween(1_000, easing = LinearEasing),
      label = "countdown",
    )

  val interactionSource = remember { MutableInteractionSource() }
  val pressScale = rememberPressScale(interactionSource, pressedScale = 0.92f)

  Box(
    modifier
      .aspectRatio(1f)
      .luminousReadyRing(
        connected = enabled,
        seedColor = if (enabled) EnergyHue.Gold.core else EnergyHue.Cobalt.core,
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
    val notConnectedLabel = stringResource(R.string.status_not_connected)
    val animate = animationsEnabled()
    val orbModifier =
      Modifier.fillMaxSize()
        .padding(8.dp)
        .semantics {
          if (countdown != null) onClick(label = cancelTimerLabel, action = null)
          if (!enabled && countdown == null) stateDescription = notConnectedLabel
        }
        .graphicsLayer {
          val scale = combinedScale(pulse.value, pressScale.value)
          scaleX = scale
          scaleY = scale
        }

    if (enabled) {
      Box(
        modifier =
          orbModifier
            .clip(CircleShape)
            .background(Brush.linearGradient(EnergyHue.Gold.fill()))
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Button,
              onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
      ) {
        ShutterGlyph(countdown = countdown, animate = animate, tint = EnergyInk)
      }
    } else {
      GlassPanel(
        shape = CircleShape,
        hue = EnergyHue.Cobalt,
        glow = { 0.20f },
        modifier =
          orbModifier
            .clip(CircleShape)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Button,
              onClick = onClick,
            ),
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          ShutterGlyph(
            countdown = countdown,
            animate = animate,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (flash != null) {
      ShutterFlashRing(flash = flash, modifier = Modifier.fillMaxSize())
    }
  }
}

@Composable
private fun ShutterGlyph(countdown: Countdown?, animate: Boolean, tint: Color) {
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
        color = tint,
        style = MaterialTheme.typography.numeralLarge.copy(fontFeatureSettings = "tnum"),
      )
    } else {
      Icon(
        painter = painterResource(R.drawable.ic_shutter),
        contentDescription = stringResource(R.string.take_photo),
        tint = tint,
        modifier = Modifier.fillMaxWidth(0.45f).aspectRatio(1f),
      )
    }
  }
}

/** A spring-driven scale for a control: sinks to [pressedScale] on press and bounces back. */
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

internal fun combinedScale(pulse: Float, press: Float): Float =
  minOf(pulse, press, 1f) + maxOf(pulse, press, 1f) - 1f

@WearPreviewDevices
@Composable
private fun ShutterButtonIdlePreview() {
  CameraButtonTheme {
    ShutterButton(
      enabled = true,
      countdown = null,
      pulse = remember { Animatable(1f) },
      onClick = {},
    )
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

@WearPreviewDevices
@Composable
private fun ShutterButtonDisconnectedLightPreview() {
  CameraButtonTheme(dark = false) {
    ShutterButton(
      enabled = false,
      countdown = null,
      pulse = remember { Animatable(1f) },
      onClick = {},
    )
  }
}
