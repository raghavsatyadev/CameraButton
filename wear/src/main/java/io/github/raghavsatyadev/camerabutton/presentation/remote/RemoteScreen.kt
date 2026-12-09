package io.github.raghavsatyadev.camerabutton.presentation.remote

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.raghavsatyadev.camerabutton.data.ThemeMode
import io.github.raghavsatyadev.camerabutton.presentation.Countdown
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.ShotEvent
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.presentation.theme.rememberThemeRevealTrigger

@Composable
fun RemoteScreen(viewModel: RemoteViewModel, onDevices: () -> Unit, onSettings: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val countdown by viewModel.countdown.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val systemDark = isSystemInDarkTheme()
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
    pulse = pulse,
    onShoot = viewModel::shoot,
    onTimer = viewModel::cycleTimer,
    onDevices = onDevices,
    onSettings = onSettings,
    darkTheme = settings.themeMode.isDark(systemDark),
    onThemeToggle = { toDark ->
      viewModel.setThemeMode(if (toDark) ThemeMode.DARK else ThemeMode.LIGHT)
    },
  )
}

/** Phone chip and theme toggle on top, the shutter in the middle, timer and settings along the bottom curve. */
@Composable
internal fun RemoteContent(
  state: RemoteState,
  countdown: Countdown?,
  timerSeconds: Int,
  pulse: Animatable<Float, AnimationVector1D>,
  onShoot: () -> Unit,
  onTimer: () -> Unit,
  onDevices: () -> Unit,
  onSettings: () -> Unit,
  darkTheme: Boolean = true,
  onThemeToggle: (toDark: Boolean) -> Unit = {},
) {
  // Non-scrolling three-band Column sized inside round-watch chords so controls never touch or clip.
  ScreenScaffold { contentPadding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
      val screenWidth = maxWidth
      val bottomButtonSize = if (maxHeight < 165.dp) 38.dp else 42.dp
      val bottomIconSize = if (maxHeight < 165.dp) 18.dp else 20.dp
      Column(
        modifier = Modifier.fillMaxSize().padding(top = 2.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.width(screenWidth * 0.73f),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusChip(state = state, onClick = onDevices, modifier = Modifier.weight(1f))
          ThemeToggle(dark = darkTheme, onToggle = onThemeToggle)
        }
        BoxWithConstraints(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          val shutterSize = minOf(maxWidth * 0.50f, maxHeight).coerceAtLeast(56.dp)
          ShutterButton(
            enabled = state is RemoteState.Connected,
            countdown = countdown,
            pulse = pulse,
            onClick = onShoot,
            modifier = Modifier.size(shutterSize),
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(screenWidth * 0.14f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val timerActive = timerSeconds > 0
          // Press sinks on a spring; switching the timer on or off springs the colours across. The scales
          // are read only inside graphicsLayer, so a press never recomposes this screen frame by frame.
          val timerInteraction = remember { MutableInteractionSource() }
          val timerScale = rememberPressScale(timerInteraction, pressedScale = 0.88f)
          val settingsInteraction = remember { MutableInteractionSource() }
          val settingsScale = rememberPressScale(settingsInteraction, pressedScale = 0.88f)
          val colorSpring = spring<Color>(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
          val timerContainer by
            animateColorAsState(
              targetValue =
                if (timerActive) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainerLow,
              animationSpec = colorSpring,
              label = "timerContainer",
            )
          val timerContent by
            animateColorAsState(
              targetValue =
                if (timerActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              animationSpec = colorSpring,
              label = "timerContent",
            )
          FilledTonalIconButton(
            onClick = onTimer,
            interactionSource = timerInteraction,
            shapes = IconButtonDefaults.animatedShapes(),
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = timerContainer,
                contentColor = timerContent,
              ),
            modifier =
              Modifier.size(bottomButtonSize).graphicsLayer {
                scaleX = timerScale.value
                scaleY = timerScale.value
              },
          ) {
            if (!timerActive) {
              Icon(
                painter = painterResource(R.drawable.ic_timer),
                contentDescription = stringResource(R.string.timer_off),
                modifier = Modifier.size(bottomIconSize),
              )
            } else {
              Text(
                text = stringResource(R.string.timer_short, timerSeconds),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              )
            }
          }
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
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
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
      Icon(
        painter = painterResource(if (connected) R.drawable.ic_phone else R.drawable.ic_bluetooth),
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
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

/** Sun while dark, moon while light; one tap flips Light <-> Dark, revealed from the button. */
@Composable
private fun ThemeToggle(dark: Boolean, onToggle: (toDark: Boolean) -> Unit) {
  val reveal = rememberThemeRevealTrigger()
  val label = stringResource(if (dark) R.string.theme_light else R.string.theme_dark)
  FilledTonalIconButton(
    onClick = { reveal.run(!dark) { onToggle(!dark) } },
    shapes = IconButtonDefaults.animatedShapes(),
    colors =
      IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
    modifier = Modifier.size(32.dp).then(reveal.modifier),
  ) {
    Icon(
      painter = painterResource(if (dark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
      contentDescription = label,
      modifier = Modifier.size(17.dp),
    )
  }
}
