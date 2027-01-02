package io.github.raghavsatyadev.camerabutton.presentation.status

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.presentation.remote.rememberPressScale
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme
import io.github.raghavsatyadev.camerabutton.presentation.theme.luminousReadyRing

/** The runtime permissions the remote needs before it can register with Bluetooth. */
private val PERMISSIONS =
  listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)

private data class StatusCopy(
  @DrawableRes val icon: Int,
  @StringRes val title: Int,
  @StringRes val body: Int,
  @StringRes val action: Int,
)

private fun RemoteState.statusCopy(): StatusCopy =
  when (this) {
    RemoteState.NeedsPermission ->
      StatusCopy(
        R.drawable.ic_bluetooth,
        R.string.status_permission_title,
        R.string.status_permission_body,
        R.string.action_allow,
      )
    RemoteState.BluetoothOff ->
      StatusCopy(
        R.drawable.ic_bluetooth,
        R.string.status_off_title,
        R.string.status_off_body,
        R.string.action_turn_on,
      )
    RemoteState.Busy ->
      StatusCopy(
        R.drawable.ic_shutter,
        R.string.status_busy_title,
        R.string.status_busy_body,
        R.string.action_retry,
      )
    else ->
      StatusCopy(
        R.drawable.ic_shutter,
        R.string.status_unsupported_title,
        R.string.status_unsupported_body,
        R.string.action_retry,
      )
  }

/** Explains why the remote cannot work yet, offers the primary fix, and keeps Settings open. */
@Composable
fun StatusScreen(
  state: RemoteState,
  onRetry: () -> Unit,
  onSettings: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  // Android stops showing the permission dialog after two refusals; then send them to settings.
  var refusals by rememberSaveable { mutableIntStateOf(0) }
  val permissions =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      granted ->
      if (granted[Manifest.permission.BLUETOOTH_CONNECT] != true) {
        val activity = context.findActivity()
        val canAskAgain =
          Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            activity == null ||
            ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.BLUETOOTH_CONNECT,
            )
        if (!canAskAgain) {
          context.openAppSettings()
        } else {
          refusals += 1
        }
      }
      onRetry()
    }
  val enable =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      onRetry()
    }

  StatusContent(
    state = state,
    onAction = {
      when (state) {
        RemoteState.NeedsPermission ->
          if (refusals >= 2) context.openAppSettings()
          else permissions.launch(PERMISSIONS.toTypedArray())
        RemoteState.BluetoothOff ->
          try {
            enable.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
          } catch (_: ActivityNotFoundException) {
            context.openBluetoothSettings()
          } catch (_: SecurityException) {
            context.openBluetoothSettings()
          }
        else -> onRetry()
      }
    },
    onSettings = onSettings,
  )
}

private fun Context.findActivity(): Activity? {
  var current = this
  while (current is ContextWrapper) {
    if (current is Activity) return current
    current = current.baseContext
  }
  return null
}

private fun Context.openBluetoothSettings() {
  try {
    startActivity(
      Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  } catch (_: ActivityNotFoundException) {
    // Nothing else to offer; user can still retry after enabling Bluetooth.
  }
}

private fun Context.openAppSettings() {
  val intent =
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
      )
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    runCatching {
      startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
  }
}

@Composable
internal fun StatusContent(
  state: RemoteState,
  onAction: () -> Unit,
  onSettings: (() -> Unit)? = null,
) {
  val copy = state.statusCopy()
  val listState = rememberTransformingLazyColumnState()
  val spec = rememberTransformationSpec()

  val statusHue =
    if (state == RemoteState.Unsupported || state == RemoteState.Busy) EnergyHue.Coral
    else EnergyHue.Cobalt
  val auroraTime = rememberEnergyTime(state)

  ScreenScaffold(
    scrollState = listState,
    edgeButton = {
      EdgeButton(
        onClick = onAction,
        modifier =
          Modifier.scrollable(
            listState,
            orientation = Orientation.Vertical,
            reverseDirection = true,
            overscrollEffect = rememberOverscrollEffect(),
          ),
      ) {
        Text(stringResource(copy.action))
      }
    },
  ) { contentPadding ->
    TransformingLazyColumn(
      state = listState,
      contentPadding = contentPadding,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .aurora(
            hue = { statusHue },
            shape = AuroraShape.HORIZON,
            time = auroraTime,
            gain = { 0.36f },
          ),
    ) {
      item {
        Row(
          modifier =
            Modifier.transformedHeight(this, spec).graphicsLayer {
              with(spec) { applyContainerTransformation(scrollProgress) }
            },
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(38.dp)
                .luminousReadyRing(
                  connected = false,
                  seedColor = MaterialTheme.colorScheme.primary,
                  strokeWidth = 2.dp,
                ),
          ) {
            Icon(
              painter = painterResource(copy.icon),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          if (onSettings != null) {
            val settingsInteraction = remember { MutableInteractionSource() }
            val settingsScale = rememberPressScale(settingsInteraction, pressedScale = 0.88f)
            val settingsLabel = stringResource(R.string.settings)
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(48.dp)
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
                  Modifier.size(36.dp).graphicsLayer {
                    scaleX = settingsScale.value
                    scaleY = settingsScale.value
                  },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
      item {
        Text(
          text = stringResource(copy.title),
          style = MaterialTheme.typography.titleMedium,
          textAlign = TextAlign.Center,
          modifier =
            Modifier.fillMaxWidth()
              .transformedHeight(this, spec)
              .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
        )
      }
      item {
        Text(
          text = stringResource(copy.body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 8.dp)
              .transformedHeight(this, spec)
              .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
        )
      }
    }
  }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun PermissionPreview() {
  CameraButtonTheme {
    StatusContent(state = RemoteState.NeedsPermission, onAction = {}, onSettings = {})
  }
}

@WearPreviewDevices
@Composable
private fun PermissionLightPreview() {
  CameraButtonTheme(dark = false) {
    StatusContent(state = RemoteState.NeedsPermission, onAction = {}, onSettings = {})
  }
}

@WearPreviewDevices
@Composable
private fun BluetoothOffPreview() {
  CameraButtonTheme {
    StatusContent(state = RemoteState.BluetoothOff, onAction = {}, onSettings = {})
  }
}

@WearPreviewDevices
@Composable
private fun BusyPreview() {
  CameraButtonTheme { StatusContent(state = RemoteState.Busy, onAction = {}, onSettings = {}) }
}

@WearPreviewDevices
@Composable
private fun UnsupportedPreview() {
  CameraButtonTheme {
    StatusContent(state = RemoteState.Unsupported, onAction = {}, onSettings = {})
  }
}
