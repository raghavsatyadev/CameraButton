package io.github.raghavsatyadev.camerabutton.presentation.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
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
  // Keep the last version, mode, and progress so the dialog does not blank out while fading away.
  val lastVersion = remember { mutableStateOf(version) }
  val lastDownloading = remember { mutableStateOf(false) }
  val lastProgress = remember { mutableStateOf<Float?>(null) }
  val body =
    when {
      failed -> R.string.update_failed
      state is AppUpdateState.NeedsPermission -> R.string.update_permission_body
      else -> R.string.update_body
    }
  val lastBody = remember { mutableStateOf(body) }
  val isVisible = version != null || (failed && lastVersion.value != null)
  SideEffect {
    if (version != null) lastVersion.value = version
    if (isVisible) lastDownloading.value = state is AppUpdateState.Downloading
    if (isVisible) lastBody.value = body
    if (state is AppUpdateState.Downloading) lastProgress.value = state.progress?.coerceIn(0f, 1f)
  }
  val titleText = stringResource(R.string.update_title, (version ?: lastVersion.value).orEmpty())
  val showDownloading =
    if (isVisible) state is AppUpdateState.Downloading else lastDownloading.value
  if (showDownloading) {
    val progress =
      if (state is AppUpdateState.Downloading) state.progress?.coerceIn(0f, 1f)
      else lastProgress.value
    AlertDialog(
      visible = isVisible,
      onDismissRequest = onDismiss,
      title = { Text(titleText) },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) {
          Text(stringResource(R.string.update_downloading), textAlign = TextAlign.Center)
          if (progress != null) {
            EnergyBar(
              progress = { progress },
              hue = EnergyHue.Gold,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            EnergyOpenRing(hue = EnergyHue.Gold, size = 28.dp)
          }
        }
      },
      edgeButton = {
        AlertDialogDefaults.EdgeButton(onClick = onDismiss) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  } else {
    AlertDialog(
      visible = isVisible,
      onDismissRequest = onDismiss,
      title = { Text(titleText) },
      text = {
        Text(stringResource(if (isVisible) body else lastBody.value), textAlign = TextAlign.Center)
      },
      confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onConfirm) },
      dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
    )
  }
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
