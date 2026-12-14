package io.github.raghavsatyadev.camerabutton.presentation.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.appkit.updater.AppUpdateState
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.camerabutton.CameraButtonApp
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

/** Checks GitHub for a newer release and walks the user through installing it. */
@Composable
fun UpdatePrompt(
  updates: AppUpdates = (LocalContext.current.applicationContext as CameraButtonApp).updates
) {
  if (!updates.isEnabled) return
  LaunchedEffect(updates) { updates.check(manual = false) }
  val state by updates.state.collectAsStateWithLifecycle()
  UpdateDialog(state = state, onConfirm = updates::install, onDismiss = updates::dismiss)
}

/** Wear dialog for the [AppUpdateState]s that need the user; hidden for the rest. */
@Composable
internal fun UpdateDialog(state: AppUpdateState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  val version =
    when (state) {
      is AppUpdateState.Available -> state.version
      is AppUpdateState.Downloading -> state.version
      is AppUpdateState.NeedsPermission -> state.version
      else -> null
    }
  val failed = state is AppUpdateState.Failed
  // Keep the last version so the title does not blank out while the dialog fades away.
  val lastVersion = remember { mutableStateOf(version) }
  SideEffect { if (version != null) lastVersion.value = version }
  val body =
    when (state) {
      is AppUpdateState.Downloading -> R.string.update_downloading
      is AppUpdateState.Failed -> R.string.update_failed
      else -> R.string.update_body
    }
  AlertDialog(
    visible = version != null || (failed && lastVersion.value != null),
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.update_title, (version ?: lastVersion.value).orEmpty())) },
    text = { Text(stringResource(body), textAlign = TextAlign.Center) },
    // install() ignores taps while a download is running.
    confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onConfirm) },
    dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
  )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun UpdateDialogPreview() {
  CameraButtonTheme {
    UpdateDialog(
      state = AppUpdateState.Available(version = "2.1.0", notes = ""),
      onConfirm = {},
      onDismiss = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun UpdateDialogDownloadingPreview() {
  CameraButtonTheme(dark = false) {
    UpdateDialog(
      state = AppUpdateState.Downloading(version = "2.1.0", progress = 0.4f),
      onConfirm = {},
      onDismiss = {},
    )
  }
}
