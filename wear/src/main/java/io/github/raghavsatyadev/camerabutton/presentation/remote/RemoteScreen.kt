package io.github.raghavsatyadev.camerabutton.presentation.remote

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.data.ShootingStyle
import io.github.raghavsatyadev.camerabutton.presentation.Countdown
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.ShotEvent
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

@Composable
fun RemoteScreen(viewModel: RemoteViewModel, onDevices: () -> Unit, onSettings: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val countdown by viewModel.countdown.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val pulse = remember { Animatable(1f) }

  LaunchedEffect(Unit) {
    viewModel.shots.collect { event ->
      when (event) {
        ShotEvent.Tick -> haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        is ShotEvent.Fired ->
          if (event.sent) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            pulse.animateTo(0.86f, tween(70))
            pulse.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
          } else {
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
          }
      }
    }
  }

  RemoteContent(
    state = state,
    countdown = countdown,
    timerSeconds = settings.timerSeconds,
    shootingStyle = settings.shootingStyle,
    pulse = pulse,
    onShoot = viewModel::shoot,
    onTimer = viewModel::cycleTimer,
    onDevices = onDevices,
    onSettings = onSettings,
  )
}

/**
 * Hero-first Wear OS home screen: subtle live phone pill on top, one unmistakable giant shutter
 * button in the center, and a compact mode/timer pill + Settings button along the bottom curve.
 */
@Composable
internal fun RemoteContent(
  state: RemoteState,
  countdown: Countdown?,
  timerSeconds: Int,
  shootingStyle: ShootingStyle = ShootingStyle.QUICK_SOLO,
  pulse: Animatable<Float, AnimationVector1D>,
  onShoot: () -> Unit,
  onTimer: () -> Unit,
  onDevices: () -> Unit,
  onSettings: () -> Unit,
) {
  ScreenScaffold { contentPadding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
      val screenWidth = maxWidth
      val bottomButtonSize = if (maxHeight < 165.dp) 34.dp else 38.dp
      val bottomIconSize = if (maxHeight < 165.dp) 16.dp else 18.dp
      Column(
        modifier = Modifier.fillMaxSize().padding(top = 2.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        StatusChip(
          state = state,
          onClick = onDevices,
          modifier = Modifier.widthIn(max = screenWidth * 0.68f),
        )
        BoxWithConstraints(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          val shutterSize = minOf(maxWidth * 0.64f, maxHeight).coerceAtLeast(72.dp)
          ShutterButton(
            enabled = state is RemoteState.Connected,
            countdown = countdown,
            pulse = pulse,
            onClick = onShoot,
            modifier = Modifier.size(shutterSize),
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ModeTimerPill(
            timerSeconds = timerSeconds,
            shootingStyle = shootingStyle,
            onClick = onTimer,
          )
          val settingsInteraction = remember { MutableInteractionSource() }
          val settingsScale = rememberPressScale(settingsInteraction, pressedScale = 0.88f)
          FilledTonalIconButton(
            onClick = onSettings,
            interactionSource = settingsInteraction,
            shapes = IconButtonDefaults.animatedShapes(),
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier =
              Modifier.size(bottomButtonSize).graphicsLayer {
                scaleX = settingsScale.value
                scaleY = settingsScale.value
              },
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_settings),
              contentDescription = stringResource(R.string.settings),
              modifier = Modifier.size(bottomIconSize),
            )
          }
        }
      }
    }
  }
}

private val previewHost = Host("Mi 11X Pro", "00:11:22:33:44:55", isPhone = true)

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun RemoteConnectedPreview() {
  CameraButtonTheme {
    RemoteContent(
      state = RemoteState.Connected(previewHost),
      countdown = null,
      timerSeconds = 3,
      pulse = remember { Animatable(1f) },
      onShoot = {},
      onTimer = {},
      onDevices = {},
      onSettings = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun RemoteCountdownPreview() {
  CameraButtonTheme {
    RemoteContent(
      state = RemoteState.Connected(previewHost),
      countdown = Countdown(left = 2, total = 5),
      timerSeconds = 5,
      pulse = remember { Animatable(1f) },
      onShoot = {},
      onTimer = {},
      onDevices = {},
      onSettings = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun RemoteConnectingPreview() {
  CameraButtonTheme {
    RemoteContent(
      state = RemoteState.Connecting(previewHost),
      countdown = null,
      timerSeconds = 0,
      pulse = remember { Animatable(1f) },
      onShoot = {},
      onTimer = {},
      onDevices = {},
      onSettings = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun RemoteReadyPreview() {
  CameraButtonTheme {
    RemoteContent(
      state = RemoteState.Ready,
      countdown = null,
      timerSeconds = 0,
      pulse = remember { Animatable(1f) },
      onShoot = {},
      onTimer = {},
      onDevices = {},
      onSettings = {},
    )
  }
}

@Composable
private fun StatusChip(state: RemoteState, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val connected = state is RemoteState.Connected
  val label =
    when (state) {
      is RemoteState.Connected -> state.host.name
      is RemoteState.Connecting -> stringResource(R.string.status_connecting, state.host.name)
      RemoteState.Starting -> stringResource(R.string.status_starting)
      else -> stringResource(R.string.status_choose_phone)
    }
  CompactButton(
    onClick = onClick,
    modifier = modifier,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
    colors =
      if (connected)
        ButtonDefaults.filledTonalButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          contentColor = MaterialTheme.colorScheme.onSurface,
          iconColor = MaterialTheme.colorScheme.primary,
        )
      else ButtonDefaults.outlinedButtonColors(),
    border = if (connected) null else ButtonDefaults.outlinedButtonBorder(enabled = true),
    icon = {
      if (connected) {
        Box(
          modifier =
            Modifier.size(7.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.ic_bluetooth),
          contentDescription = null,
          modifier = Modifier.size(14.dp),
        )
      }
    },
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
  )
}

/** Compact pill showing active timer (`3s`/`5s`/`10s`) or chosen shooting style; tap cycles timer. */
@Composable
private fun ModeTimerPill(
  timerSeconds: Int,
  shootingStyle: ShootingStyle,
  onClick: () -> Unit,
) {
  val timerActive = timerSeconds > 0
  val colorSpring = spring<Color>(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
  val container by
    animateColorAsState(
      targetValue =
        if (timerActive) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerLow,
      animationSpec = colorSpring,
      label = "modePillContainer",
    )
  val content by
    animateColorAsState(
      targetValue =
        if (timerActive) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      animationSpec = colorSpring,
      label = "modePillContent",
    )
  val label =
    when {
      timerActive -> stringResource(R.string.timer_short, timerSeconds)
      shootingStyle == ShootingStyle.HANDS_FREE -> stringResource(R.string.mode_hands_free_short)
      else -> stringResource(R.string.mode_solo_short)
    }
  CompactButton(
    onClick = onClick,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    colors =
      ButtonDefaults.filledTonalButtonColors(
        containerColor = container,
        contentColor = content,
        iconColor = content,
      ),
    icon = {
      Icon(
        painter = painterResource(R.drawable.ic_timer),
        contentDescription = stringResource(R.string.settings_timer),
        modifier = Modifier.size(15.dp),
      )
    },
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
      )
    },
  )
}
