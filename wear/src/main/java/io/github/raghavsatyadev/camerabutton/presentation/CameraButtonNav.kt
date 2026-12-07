package io.github.raghavsatyadev.camerabutton.presentation

import androidx.activity.compose.ReportDrawnWhen
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.res.stringResource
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
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.presentation.devices.DevicesScreen
import io.github.raghavsatyadev.camerabutton.presentation.remote.RemoteScreen
import io.github.raghavsatyadev.camerabutton.presentation.settings.SettingsScreen
import io.github.raghavsatyadev.camerabutton.presentation.status.StatusScreen
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

private sealed interface Route {
  data object Remote : Route

  data object Devices : Route

  data object Settings : Route
}

/**
 * The app's single AppScaffold: a blocking status screen, or the remote and its two sub-screens.
 */
@Composable
fun CameraButtonNav(viewModel: RemoteViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val backStack = remember { mutableStateListOf<Route>(Route.Remote) }
  var error by remember { mutableStateOf<Int?>(null) }

  // Time to full display: once the Bluetooth remote has left Starting (it always falls back to
  // Unsupported after a timeout), the first real screen is up.
  ReportDrawnWhen { state != RemoteState.Starting }

  LaunchedEffect(Unit) { viewModel.messages.collect { error = it } }
  // Picking a phone on the devices screen returns to the shutter as soon as it connects.
  LaunchedEffect(state) {
    if (state is RemoteState.Connected && backStack.lastOrNull() == Route.Devices) {
      backStack.removeAt(backStack.lastIndex)
    }
  }

  AppScaffold {
    // The blocking status screens and the remote cross-fade instead of swapping at once.
    AnimatedContent(
      targetState = state,
      transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
      contentKey = { if (it.isBlocking()) it else REMOTE_CONTENT },
      label = "status or remote",
    ) { shown ->
      if (shown.isBlocking()) StatusScreen(state = shown, onRetry = viewModel::refresh)
      else RemoteNavDisplay(viewModel, backStack)
    }

    ErrorConfirmationDialog(errorRes = error, onDismiss = { error = null })
  }
}

private const val REMOTE_CONTENT = "remote"

private fun RemoteState.isBlocking(): Boolean =
  this == RemoteState.Unsupported ||
    this == RemoteState.NeedsPermission ||
    this == RemoteState.BluetoothOff ||
    this == RemoteState.Busy

/**
 * The remote and its sub-screens. The Wear swipe-dismissable scene supplies the enter, exit, pop and
 * predictive-back animations itself.
 */
@Composable
private fun RemoteNavDisplay(viewModel: RemoteViewModel, backStack: SnapshotStateList<Route>) {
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
          entry<Route.Remote> {
            RemoteScreen(
              viewModel = viewModel,
              onDevices = { backStack.add(Route.Devices) },
              onSettings = { backStack.add(Route.Settings) },
            )
          }
          entry<Route.Devices> { DevicesScreen(viewModel) }
          entry<Route.Settings> { SettingsScreen(viewModel) }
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
  NavDisplay(sceneState = sceneState, navigationEventState = backEventState)
}

@Composable
internal fun ErrorConfirmationDialog(@StringRes errorRes: Int?, onDismiss: () -> Unit) {
  val style = ConfirmationDialogDefaults.curvedTextStyle
  val text = errorRes?.let { stringResource(it) }.orEmpty()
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
