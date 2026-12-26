package io.github.raghavsatyadev.camerabutton.presentation

import androidx.activity.compose.ReportDrawnWhen
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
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

private sealed interface Route {
  val key: String

  data object Remote : Route {
    override val key = "remote"
  }

  data object Devices : Route {
    override val key = "devices"
  }

  data object Settings : Route {
    override val key = "settings"
  }

  data object Onboarding : Route {
    override val key = "onboarding"
  }

  companion object {
    fun fromKey(key: String): Route? =
      when (key) {
        Remote.key -> Remote
        Devices.key -> Devices
        Settings.key -> Settings
        Onboarding.key -> Onboarding
        else -> null
      }
  }
}

private val RouteListSaver: Saver<SnapshotStateList<Route>, List<String>> =
  Saver(
    save = { list -> list.map { it.key } },
    restore = { keys ->
      val restored = keys.mapNotNull(Route::fromKey)
      mutableStateListOf<Route>().apply {
        if (restored.isEmpty()) add(Route.Remote) else addAll(restored)
      }
    },
  )

/**
 * The app's single AppScaffold: first-launch adaptive onboarding, a blocking status screen when
 * Bluetooth prerequisites are missing, or the hero shutter remote and its sub-screens.
 */
@Composable
fun CameraButtonNav(viewModel: RemoteViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val countdown by viewModel.countdown.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val backStack = rememberSaveable(saver = RouteListSaver) { mutableStateListOf<Route>(Route.Remote) }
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
  LaunchedEffect(countdown != null) {
    if (countdown != null && backStack.lastOrNull() != Route.Remote) {
      backStack.clear()
      backStack.add(Route.Remote)
    }
  }
  LaunchedEffect(Unit) { viewModel.messages.collect { error = it } }
  // Picking a phone on the devices screen returns to the shutter as soon as it connects.
  LaunchedEffect(state) {
    if (state is RemoteState.Connected && backStack.lastOrNull() == Route.Devices) {
      backStack.removeAt(backStack.lastIndex)
    }
  }

  val animate = animationsEnabled()
  val showInitialOnboarding = settingsLoaded && !settings.onboardingCompleted

  AppScaffold {
    when {
      !settingsLoaded -> Unit
      showInitialOnboarding ->
        CameraOnboardingScreen(
          viewModel = viewModel,
          onFinished = {
            backStack.clear()
            backStack.add(Route.Remote)
          },
          onSkip = {
            backStack.clear()
            backStack.add(Route.Remote)
          },
        )
      else ->
        // The blocking status screens and the remote cross-fade instead of swapping at once.
        AnimatedContent(
          targetState = state,
          transitionSpec = {
            if (animate) fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120))
            else noTransition()
          },
          contentKey = { if (it.isBlocking()) it else REMOTE_CONTENT },
          label = "status or remote",
        ) { shown ->
          if (shown.isBlocking()) StatusScreen(state = shown, onRetry = viewModel::refresh)
          else RemoteNavDisplay(viewModel, backStack, animate)
        }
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

// Screen-level motion uses fixed-duration M3 emphasized tweens, not springs: predictive back
// (swipe-to-dismiss on API 36+) scrubs these deterministically under the finger with no spring
// velocity artifacts. The controls keep the springy feel.
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val SlideSpec = tween<IntOffset>(300, easing = Emphasized)
private val ScaleSpec = tween<Float>(300, easing = Emphasized)
private val FadeInSpec = tween<Float>(200, delayMillis = 40)
private val FadeOutSpec = tween<Float>(110)

/** Instant swap used when the system "Remove animations" setting is on. */
private fun noTransition(): ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/** Forward: the new screen slides in from the right, growing from 92% while it fades up. */
private fun wearPushTransition(animate: Boolean): ContentTransform =
  if (!animate) {
    noTransition()
  } else {
    (slideInHorizontally(SlideSpec) { it / 3 } +
      scaleIn(ScaleSpec, initialScale = 0.92f) +
      fadeIn(FadeInSpec)) togetherWith
      (slideOutHorizontally(SlideSpec) { -it / 4 } +
        scaleOut(ScaleSpec, targetScale = 0.92f) +
        fadeOut(FadeOutSpec))
  }

/**
 * Back: the top screen follows the swipe-to-dismiss direction (to the right) and shrinks away while
 * the screen underneath settles back in. Software back and the system swipe share this exactly.
 */
private fun wearPopTransition(animate: Boolean): ContentTransform =
  if (!animate) {
    noTransition()
  } else {
    (slideInHorizontally(SlideSpec) { -it / 4 } +
      scaleIn(ScaleSpec, initialScale = 0.92f) +
      fadeIn(FadeInSpec)) togetherWith
      (slideOutHorizontally(SlideSpec) { it / 3 } +
        scaleOut(ScaleSpec, targetScale = 0.92f) +
        fadeOut(FadeOutSpec))
  }

/**
 * On API 36+ the Wear predictive-back scene puts its own specs in the scene metadata, merged under
 * each entry's metadata, and scene metadata outranks the NavDisplay defaults. So every entry
 * carries the same three specs that NavDisplay gets, including the instant swap when animations are
 * off.
 */
private fun wearMotionMetadata(animate: Boolean) =
  NavDisplay.transitionSpec { wearPushTransition(animate) } +
    NavDisplay.popTransitionSpec { wearPopTransition(animate) } +
    NavDisplay.predictivePopTransitionSpec { _ -> wearPopTransition(animate) }

/**
 * The remote and its sub-screens, with one shared scale + slide + fade for push, pop and predictive
 * back.
 */
@Composable
private fun RemoteNavDisplay(
  viewModel: RemoteViewModel,
  backStack: SnapshotStateList<Route>,
  animate: Boolean,
) {
  val motionMetadata = remember(animate) { wearMotionMetadata(animate) }
  val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
  val entries =
    rememberDecoratedNavEntries(
      backStack = backStack,
      entryDecorators =
        listOf(
          rememberSaveableStateHolderNavEntryDecorator(),
          rememberViewModelStoreNavEntryDecorator(),
        ),
      entryProvider =
        entryProvider {
          entry<Route.Remote>(metadata = motionMetadata) {
            RemoteScreen(
              viewModel = viewModel,
              onDevices = { backStack.add(Route.Devices) },
              onSettings = { backStack.add(Route.Settings) },
            )
          }
          entry<Route.Devices>(metadata = motionMetadata) { DevicesScreen(viewModel) }
          entry<Route.Settings>(metadata = motionMetadata) {
            SettingsScreen(
              viewModel = viewModel,
              onDevices = { backStack.add(Route.Devices) },
              onSetupGuide = { backStack.add(Route.Onboarding) },
            )
          }
          entry<Route.Onboarding>(metadata = motionMetadata) {
            CameraOnboardingScreen(
              viewModel = viewModel,
              onFinished = {
                backStack.clear()
                backStack.add(Route.Remote)
              },
              onSkip = onBack,
            )
          }
        },
    )
  val sceneState =
    rememberSceneState(
      entries = entries,
      sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
      onBack = onBack,
    )
  val backEventState = rememberNavigationEventState(sceneState)
  NavigationBackHandler(sceneState, backEventState, onBackCompleted = onBack)
  NavDisplay(
    sceneState = sceneState,
    navigationEventState = backEventState,
    transitionSpec = { wearPushTransition(animate) },
    popTransitionSpec = { wearPopTransition(animate) },
    predictivePopTransitionSpec = { _ -> wearPopTransition(animate) },
  )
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
