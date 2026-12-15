package io.github.raghavsatyadev.camerabutton.presentation.onboarding

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.wear.compose.material3.MaterialTheme as WearMaterialTheme
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState

internal const val DISCOVERABLE_SECONDS = 120

internal val BLUETOOTH_PERMISSIONS = buildList {
  add(Manifest.permission.BLUETOOTH_CONNECT)
  add(Manifest.permission.BLUETOOTH_ADVERTISE)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    add(Manifest.permission.POST_NOTIFICATIONS)
  }
}

internal data class SetupRowState(
  val subtitle: String,
  val actionLabel: String,
  val status: OnboardingSetupStatus,
)

/**
 * Bridges CameraButton's Wear Material 3 palette into AppKit's Material 3 Expressive theme so
 * [io.github.raghavsatyadev.appkit.onboarding.CompactOnboardingScaffold] matches the watch's
 * shutter-orange OLED dark and warm-paper light themes.
 */
@Composable
internal fun CameraOnboardingM3Theme(darkTheme: Boolean, content: @Composable () -> Unit) {
  val wear = WearMaterialTheme.colorScheme
  val m3Colors =
    if (darkTheme) {
      darkColorScheme(
        primary = wear.primary,
        onPrimary = wear.onPrimary,
        primaryContainer = wear.primaryContainer,
        onPrimaryContainer = wear.onPrimaryContainer,
        secondary = wear.secondary,
        onSecondary = wear.onSecondary,
        secondaryContainer = wear.secondaryContainer,
        onSecondaryContainer = wear.onSecondaryContainer,
        tertiary = wear.tertiary,
        onTertiary = wear.onTertiary,
        tertiaryContainer = wear.tertiaryContainer,
        onTertiaryContainer = wear.onTertiaryContainer,
        background = wear.background,
        onBackground = wear.onBackground,
        surface = wear.background,
        onSurface = wear.onSurface,
        surfaceVariant = wear.surfaceContainer,
        onSurfaceVariant = wear.onSurfaceVariant,
        surfaceContainerLow = wear.surfaceContainerLow,
        surfaceContainer = wear.surfaceContainer,
        surfaceContainerHigh = wear.surfaceContainerHigh,
        surfaceContainerHighest = wear.surfaceContainerHigh,
        outline = wear.outline,
        outlineVariant = wear.outlineVariant,
        error = wear.error,
        onError = wear.onError,
        errorContainer = wear.errorContainer,
        onErrorContainer = wear.onErrorContainer,
      )
    } else {
      lightColorScheme(
        primary = wear.primary,
        onPrimary = wear.onPrimary,
        primaryContainer = wear.primaryContainer,
        onPrimaryContainer = wear.onPrimaryContainer,
        secondary = wear.secondary,
        onSecondary = wear.onSecondary,
        secondaryContainer = wear.secondaryContainer,
        onSecondaryContainer = wear.onSecondaryContainer,
        tertiary = wear.tertiary,
        onTertiary = wear.onTertiary,
        tertiaryContainer = wear.tertiaryContainer,
        onTertiaryContainer = wear.onTertiaryContainer,
        background = wear.background,
        onBackground = wear.onBackground,
        surface = wear.background,
        onSurface = wear.onSurface,
        surfaceVariant = wear.surfaceContainer,
        onSurfaceVariant = wear.onSurfaceVariant,
        surfaceContainerLow = wear.surfaceContainerLow,
        surfaceContainer = wear.surfaceContainer,
        surfaceContainerHigh = wear.surfaceContainerHigh,
        surfaceContainerHighest = wear.surfaceContainerHigh,
        outline = wear.outline,
        outlineVariant = wear.outlineVariant,
        error = wear.error,
        onError = wear.onError,
        errorContainer = wear.errorContainer,
        onErrorContainer = wear.onErrorContainer,
      )
    }

  ExpressiveAppTheme(mode = AppThemeMode.of(darkTheme), colorScheme = m3Colors, content = content)
}

@Composable
internal fun bluetoothSetupCopy(state: RemoteState): SetupRowState =
  when (state) {
    RemoteState.NeedsPermission ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_perm),
        actionLabel = stringResource(R.string.action_allow),
        status = OnboardingSetupStatus.Pending,
      )
    RemoteState.BluetoothOff ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_off),
        actionLabel = stringResource(R.string.action_turn_on),
        status = OnboardingSetupStatus.NeedsAttention(stringResource(R.string.status_off_title)),
      )
    RemoteState.Starting ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_starting),
        actionLabel = stringResource(R.string.action_retry),
        status = OnboardingSetupStatus.InProgress,
      )
    RemoteState.Busy ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_busy),
        actionLabel = stringResource(R.string.action_retry),
        status = OnboardingSetupStatus.NeedsAttention(stringResource(R.string.status_busy_title)),
      )
    RemoteState.Unsupported ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_unsupported),
        actionLabel = stringResource(R.string.action_retry),
        status =
          OnboardingSetupStatus.NeedsAttention(stringResource(R.string.status_unsupported_title)),
      )
    RemoteState.Ready,
    is RemoteState.Connecting,
    is RemoteState.Connected ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_bt_item_ready),
        actionLabel = stringResource(R.string.action_retry),
        status = OnboardingSetupStatus.Completed,
      )
  }

@Composable
internal fun pairSetupCopy(state: RemoteState, hosts: List<Host>, pairing: Boolean): SetupRowState =
  when {
    state is RemoteState.Connected ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_connected, state.host.name),
        actionLabel = stringResource(R.string.onboarding_connect_action),
        status = OnboardingSetupStatus.Completed,
      )
    state is RemoteState.Connecting ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_connecting, state.host.name),
        actionLabel = stringResource(R.string.onboarding_connect_action),
        status = OnboardingSetupStatus.InProgress,
      )
    pairing ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_discoverable),
        actionLabel = stringResource(R.string.onboarding_pair_action),
        status = OnboardingSetupStatus.InProgress,
      )
    hosts.isNotEmpty() ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_saved, hosts.first().name),
        actionLabel = stringResource(R.string.onboarding_connect_action),
        status = OnboardingSetupStatus.Pending,
      )
    else ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_idle),
        actionLabel = stringResource(R.string.onboarding_pair_action),
        status = OnboardingSetupStatus.Pending,
      )
  }

internal fun launchDiscoverable(context: Context, launch: (Intent) -> Unit) {
  val intent =
    Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
      .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_SECONDS)
  try {
    launch(intent)
  } catch (_: ActivityNotFoundException) {
    context.openBluetoothSettings()
  } catch (_: SecurityException) {
    context.openBluetoothSettings()
  }
}

internal fun Context.canAdvertise(): Boolean =
  Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) ==
      PackageManager.PERMISSION_GRANTED

internal fun Context.openAppSettings() {
  startActivity(
    Intent(
        AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
      )
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  )
}

internal fun Context.openBluetoothSettings() {
  try {
    startActivity(
      Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  } catch (_: ActivityNotFoundException) {
    // Nothing else to offer; user can still continue and pair later.
  }
}
