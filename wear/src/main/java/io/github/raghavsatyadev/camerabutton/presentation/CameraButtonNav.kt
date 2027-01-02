package io.github.raghavsatyadev.camerabutton.presentation

import androidx.activity.compose.ReportDrawnWhen
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.TimeTextDefaults
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.timeTextCurvedText
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.currentBackStackEntryAsState
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.compose.navigation.rememberSwipeDismissableNavHostState
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.camerabutton.BuildConfig
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.presentation.devices.DevicesScreen
import io.github.raghavsatyadev.camerabutton.presentation.onboarding.CameraOnboardingScreen
import io.github.raghavsatyadev.camerabutton.presentation.remote.RemoteScreen
import io.github.raghavsatyadev.camerabutton.presentation.settings.SettingsScreen
import io.github.raghavsatyadev.camerabutton.presentation.status.StatusScreen
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.presentation.update.UpdatePrompt

private enum class Route(val key: String) {
  Remote("remote"),
  Devices("devices"),
  Settings("settings"),
  Onboarding("onboarding"),
}

/**
 * The app's single AppScaffold: first-launch adaptive onboarding, or the Wear OS
 * [SwipeDismissableNavHost] hosting the shutter remote (or blocking Bluetooth status screen) and
 * its sub-screens with native predictive back on API 36+ and swipe-to-dismiss on API 30–35.
 */
@Composable
fun CameraButtonNav(viewModel: RemoteViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val countdown by viewModel.countdown.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  var error by remember { mutableStateOf<Int?>(null) }

  // Time to full display: once settings are read and the Bluetooth remote has left Starting,
  // the first real screen is up.
  ReportDrawnWhen { settingsLoaded && state != RemoteState.Starting }

  LaunchedEffect(viewModel) {
    viewModel.shots.collect { event ->
      when (event) {
        ShotEvent.Tick -> haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        ShotEvent.Cancelled -> haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
        is ShotEvent.Fired ->
          haptics.performHapticFeedback(
            if (event.sent) HapticFeedbackType.Confirm else HapticFeedbackType.Reject
          )
      }
    }
  }
  LaunchedEffect(Unit) { viewModel.messages.collect { error = it } }

  val animate = animationsEnabled()
  val showInitialOnboarding = settingsLoaded && !settings.onboardingCompleted

  AppScaffold(
    timeText = {
      val timeStyle =
        TimeTextDefaults.timeTextStyle(color = MaterialTheme.colorScheme.onBackground)
      TimeText { time -> timeTextCurvedText(time, timeStyle) }
    }
  ) {
    when {
      !settingsLoaded -> Unit
      showInitialOnboarding ->
        CameraOnboardingScreen(
          viewModel = viewModel,
          onFinished = {},
          onSkip = {},
        )
      else ->
        RemoteNavHost(
          viewModel = viewModel,
          state = state,
          countdown = countdown,
          animate = animate,
        )
    }

    ErrorConfirmationDialog(errorRes = error, onDismiss = { error = null })

    // Constant false in ProdRelease, so R8 drops the whole updater there.
    if (BuildConfig.SELF_UPDATE_ENABLED) UpdatePrompt()
  }
}

private const val REMOTE_CONTENT = "remote"

private fun RemoteState.isBlocking(): Boolean =
  this == RemoteState.Unsupported ||
    this == RemoteState.NeedsPermission ||
    this == RemoteState.BluetoothOff ||
    this == RemoteState.Busy

/** Instant swap used when the system "Remove animations" setting is on. */
private fun noTransition(): ContentTransform = EnterTransition.None togetherWith ExitTransition.None

private fun NavHostController.navigateSingleTop(route: Route) {
  navigate(route.key) { launchSingleTop = true }
}

/**
 * Pure Wear OS [SwipeDismissableNavHost] (`PredictiveBackNavHost` on API 36+,
 * `BasicSwipeToDismissBoxNavHost` on API 30–35). At root ([Route.Remote]), system swipe/back exits
 * cleanly to the watchface.
 */
@Composable
private fun RemoteNavHost(
  viewModel: RemoteViewModel,
  state: RemoteState,
  countdown: Countdown?,
  animate: Boolean,
) {
  val navController = rememberSwipeDismissableNavController()
  val navHostState = rememberSwipeDismissableNavHostState()
  val currentEntry by navController.currentBackStackEntryAsState()
  val currentRoute = currentEntry?.destination?.route
  var onboardingCanGoBack by remember { mutableStateOf(false) }

  LaunchedEffect(countdown != null) {
    if (countdown != null && currentRoute != null && currentRoute != Route.Remote.key) {
      navController.popBackStack(Route.Remote.key, inclusive = false)
    }
  }
  // Picking a phone on the devices screen returns to the shutter as soon as it connects.
  LaunchedEffect(state) {
    if (state is RemoteState.Connected && currentRoute == Route.Devices.key) {
      navController.popBackStack()
    }
  }

  SwipeDismissableNavHost(
    navController = navController,
    startDestination = Route.Remote.key,
    state = navHostState,
    // When Re-run Setup Guide is on Step 2 or 3, let the onboarding flow step back cleanly
    // without competing with the outer navigation swipe-to-dismiss gesture on API 30–35.
    userSwipeEnabled = !(currentRoute == Route.Onboarding.key && onboardingCanGoBack),
  ) {
    composable(Route.Remote.key) {
      // The blocking status screens and the remote cross-fade instead of swapping at once,
      // while keeping Settings reachable for theme, diagnostics, and bug reporting.
      AnimatedContent(
        targetState = state,
        transitionSpec = {
          if (animate) fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120))
          else noTransition()
        },
        contentKey = { if (it.isBlocking()) it else REMOTE_CONTENT },
        label = "status or remote",
      ) { shown ->
        if (shown.isBlocking()) {
          StatusScreen(
            state = shown,
            onRetry = viewModel::refresh,
            onSettings = { navController.navigateSingleTop(Route.Settings) },
          )
        } else {
          RemoteScreen(
            viewModel = viewModel,
            onDevices = { navController.navigateSingleTop(Route.Devices) },
            onSettings = { navController.navigateSingleTop(Route.Settings) },
          )
        }
      }
    }
    composable(Route.Devices.key) { DevicesScreen(viewModel) }
    composable(Route.Settings.key) {
      SettingsScreen(
        viewModel = viewModel,
        onDevices = { navController.navigateSingleTop(Route.Devices) },
        onSetupGuide = { navController.navigateSingleTop(Route.Onboarding) },
      )
    }
    composable(Route.Onboarding.key) {
      CameraOnboardingScreen(
        viewModel = viewModel,
        onFinished = { navController.popBackStack(Route.Remote.key, inclusive = false) },
        onSkip = { navController.popBackStack() },
        onCanGoBackChanged = { onboardingCanGoBack = it },
      )
    }
  }
}

@Composable
internal fun ErrorConfirmationDialog(@StringRes errorRes: Int?, onDismiss: () -> Unit) {
  // Keep the last message so the curved text does not blank out during the exit animation.
  val lastError = remember { mutableStateOf(errorRes) }
  SideEffect { if (errorRes != null) lastError.value = errorRes }
  val style = ConfirmationDialogDefaults.curvedTextStyle
  val text = (errorRes ?: lastError.value)?.let { stringResource(it) }.orEmpty()
  FailureConfirmationDialog(
    visible = errorRes != null,
    onDismissRequest = onDismiss,
    curvedText = { confirmationDialogCurvedText(text, style) },
  )
}

@WearPreviewDevices
@Composable
private fun ErrorConfirmationDialogPreview() {
  CameraButtonTheme {
    ErrorConfirmationDialog(errorRes = R.string.error_connect, onDismiss = {})
  }
}
