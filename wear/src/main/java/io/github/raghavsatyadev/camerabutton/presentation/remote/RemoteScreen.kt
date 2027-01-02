package io.github.raghavsatyadev.camerabutton.presentation.remote

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.presentation.Countdown
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.ShotEvent
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun RemoteScreen(viewModel: RemoteViewModel, onDevices: () -> Unit, onSettings: () -> Unit) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val countdown by viewModel.countdown.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val pulse = remember { Animatable(1f) }
  val flash = remember { Animatable(0f) }
  val flashEnabled by rememberUpdatedState(animationsEnabled())
  val scope = rememberCoroutineScope()

  LaunchedEffect(viewModel) {
    var pulseJob: Job? = null
    viewModel.shots.collect { event ->
      if (event is ShotEvent.Fired && event.sent) {
        if (flashEnabled) scope.launch { flash.playShutterFlash() }
        pulseJob?.cancel()
        pulseJob = scope.launch {
          pulse.animateTo(0.86f, tween(70))
          pulse.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }
      }
    }
  }

  RemoteContent(
    state = state,
    countdown = countdown,
    timerSeconds = settings.timerSeconds,
    pulse = pulse,
    flash = flash,
    onShoot = viewModel::shoot,
    onTimer = viewModel::cycleTimer,
    onDevices = onDevices,
    onSettings = onSettings,
  )
}

/**
 * Borealis Wear OS home screen: ambient Gold/Cobalt aurora halo on pure black/white, glass live
 * phone pill on top, volumetric Gold shutter orb in the center, and glass timer + Settings pills.
 */
@Composable
internal fun RemoteContent(
  state: RemoteState,
  countdown: Countdown?,
  timerSeconds: Int,
  pulse: Animatable<Float, AnimationVector1D>,
  flash: Animatable<Float, AnimationVector1D>,
  onShoot: () -> Unit,
  onTimer: () -> Unit,
  onDevices: () -> Unit,
  onSettings: () -> Unit,
) {
  val connected = state is RemoteState.Connected || countdown != null
  val haloHue = if (connected) EnergyHue.Gold else EnergyHue.Cobalt
  val auroraTime = rememberEnergyTime(connected)

  ScreenScaffold { contentPadding ->
    BoxWithConstraints(
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .aurora(
          hue = { haloHue },
          shape = AuroraShape.HALO,
          time = auroraTime,
          gain = { if (connected) 0.44f else 0.24f },
        )
        .padding(contentPadding)
    ) {
      val screenWidth = maxWidth
      val compact = maxHeight < 165.dp
      val verticalInset = if (compact) 0.dp else 2.dp
      val bottomButtonSize = if (compact) 34.dp else 38.dp
      val bottomIconSize = if (compact) 16.dp else 18.dp
      Column(
        modifier = Modifier.fillMaxSize().padding(vertical = verticalInset),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        StatusChip(
          state = state,
          onClick = onDevices,
          modifier = Modifier.widthIn(max = screenWidth * 0.72f),
        )
        BoxWithConstraints(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = verticalInset),
          contentAlignment = Alignment.Center,
        ) {
          val shutterSize = minOf(maxWidth * 0.64f, maxHeight)
          ShutterButton(
            enabled = connected,
            countdown = countdown,
            pulse = pulse,
            flash = flash,
            onClick = onShoot,
            modifier = Modifier.size(shutterSize),
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ModeTimerPill(timerSeconds = timerSeconds, onClick = onTimer)
          val settingsInteraction = remember { MutableInteractionSource() }
          val settingsScale = rememberPressScale(settingsInteraction, pressedScale = 0.88f)
          val settingsLabel = stringResource(R.string.settings)
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .clickable(
                  interactionSource = settingsInteraction,
                  indication = null,
                  role = Role.Button,
                  onClick = onSettings,
                )
                .semantics { contentDescription = settingsLabel },
          ) {
            GlassPanel(
              shape = CircleShape,
              modifier =
                Modifier.size(bottomButtonSize).graphicsLayer {
                  scaleX = settingsScale.value
                  scaleY = settingsScale.value
                },
            ) {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                  painter = painterResource(R.drawable.ic_settings),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(bottomIconSize),
                )
              }
            }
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
      flash = remember { Animatable(0f) },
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
      flash = remember { Animatable(0f) },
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
      flash = remember { Animatable(0f) },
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
      flash = remember { Animatable(0f) },
      onShoot = {},
      onTimer = {},
      onDevices = {},
      onSettings = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun RemoteLightPreview() {
  CameraButtonTheme(dark = false) {
    RemoteContent(
      state = RemoteState.Connected(previewHost),
      countdown = null,
      timerSeconds = 3,
      pulse = remember { Animatable(1f) },
      flash = remember { Animatable(0f) },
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
  val connecting = state is RemoteState.Connecting
  val label =
    when (state) {
      is RemoteState.Connected -> state.host.name
      is RemoteState.Connecting -> state.host.name
      RemoteState.Starting -> stringResource(R.string.status_starting)
      else -> stringResource(R.string.status_choose_phone)
    }
  val a11yDescription =
    when (state) {
      is RemoteState.Connected -> stringResource(R.string.status_connected, state.host.name)
      is RemoteState.Connecting -> stringResource(R.string.status_connecting, state.host.name)
      else -> null
    }
  val chipHue = if (connected) EnergyHue.Emerald else EnergyHue.Cobalt
  GlassPanel(
    shape = CircleShape,
    hue = chipHue,
    glow = { if (connected) 0.45f else 0.22f },
    modifier =
      modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).let { m ->
        if (a11yDescription != null) m.semantics { contentDescription = a11yDescription } else m
      },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      when {
        connected ->
          Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(EnergyHue.Emerald.core))
        connecting -> EnergyOpenRing(hue = EnergyHue.Cobalt, size = 14.dp)
        else ->
          Icon(
            painter = painterResource(R.drawable.ic_bluetooth),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(14.dp),
          )
      }
      Text(
        text = label,
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** Compact glass pill showing active timer (`3s`/`5s`/`10s`) or "Off"; tap cycles timer. */
@Composable
private fun ModeTimerPill(timerSeconds: Int, onClick: () -> Unit) {
  val timerActive = timerSeconds > 0
  val label =
    if (timerActive) stringResource(R.string.timer_short, timerSeconds)
    else stringResource(R.string.mode_solo_short)
  val a11yDescription =
    if (timerActive) stringResource(R.string.timer_seconds, timerSeconds)
    else stringResource(R.string.timer_off)
  val contentTint =
    if (timerActive) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
  GlassPanel(
    shape = CircleShape,
    hue = if (timerActive) EnergyHue.Gold else null,
    glow = { if (timerActive) 0.40f else 0f },
    modifier =
      Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics {
        contentDescription = a11yDescription
      },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_timer),
        contentDescription = null,
        tint = contentTint,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        color = contentTint,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
      )
    }
  }
}
