package io.github.raghavsatyadev.camerabutton.presentation.update

import android.content.ActivityNotFoundException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Text
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.update.SelfUpdater

/** Checks GitHub for a newer release and walks the user through installing it. */
@Composable
fun UpdatePrompt(viewModel: UpdateViewModel = viewModel()) {
  val context = LocalContext.current
  val apk = viewModel.apk

  // Only a resumed activity may open the installer.
  LifecycleResumeEffect(apk) {
    if (apk != null) {
      try {
        context.startActivity(SelfUpdater.installIntent(context, apk))
        viewModel.dismiss()
      } catch (_: ActivityNotFoundException) {
        viewModel.installFailed()
      }
    }
    onPauseOrDispose {}
  }

  UpdateDialog(
    version = viewModel.update?.version,
    phase = viewModel.phase,
    onConfirm = {
      var askedPermission = false
      if (!context.packageManager.canRequestPackageInstalls()) {
        // Some watches have no such screen; the installer then does the asking.
        try {
          context.startActivity(SelfUpdater.allowInstallsIntent(context))
          askedPermission = true
        } catch (_: ActivityNotFoundException) {}
      }
      if (!askedPermission) viewModel.download()
    },
    onDismiss = viewModel::dismiss,
  )
}

/** Offers [version]; hidden while it is null. */
@Composable
internal fun UpdateDialog(
  version: String?,
  phase: UpdatePhase,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  // Keep the last version so the title does not blank out while the dialog fades away.
  val lastVersion = remember { mutableStateOf(version) }
  SideEffect { if (version != null) lastVersion.value = version }
  val shown = version ?: lastVersion.value
  val body =
    when (phase) {
      UpdatePhase.AVAILABLE -> R.string.update_body
      UpdatePhase.DOWNLOADING -> R.string.update_downloading
      UpdatePhase.FAILED -> R.string.update_failed
    }
  AlertDialog(
    visible = version != null,
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.update_title, shown.orEmpty())) },
    text = { Text(stringResource(body), textAlign = TextAlign.Center) },
    confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onConfirm) },
    dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
  )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun UpdateDialogPreview() {
  CameraButtonTheme {
    UpdateDialog(version = "2.1.0", phase = UpdatePhase.AVAILABLE, onConfirm = {}, onDismiss = {})
  }
}

@WearPreviewDevices
@Composable
private fun UpdateDialogDownloadingPreview() {
  CameraButtonTheme(dark = false) {
    UpdateDialog(version = "2.1.0", phase = UpdatePhase.DOWNLOADING, onConfirm = {}, onDismiss = {})
  }
}
