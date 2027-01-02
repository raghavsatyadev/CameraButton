package io.github.raghavsatyadev.camerabutton.presentation.onboarding

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.data.Settings
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

/**
 * Setup guide: what the app does, pairing in place, then how to shoot. Changes no other setting.
 */
@Composable
fun CameraOnboardingScreen(
  viewModel: RemoteViewModel,
  onFinished: () -> Unit,
  onSkip: (() -> Unit)? = null,
  onCanGoBackChanged: (Boolean) -> Unit = {},
) {
  val context = LocalContext.current
  val state by viewModel.state.collectAsStateWithLifecycle()
  val hosts by viewModel.hosts.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val pairing by viewModel.pairing.collectAsStateWithLifecycle()

  var refusals by rememberSaveable { mutableIntStateOf(0) }

  val permissionsLauncher =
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
      viewModel.refresh()
    }
  val enableBluetoothLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refresh()
    }
  val discoverableLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode != Activity.RESULT_CANCELED) {
        viewModel.startPairing(result.resultCode.takeIf { it > 0 } ?: DISCOVERABLE_SECONDS)
      }
    }
  val advertisePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) launchDiscoverable(context, discoverableLauncher::launch)
      else context.openBluetoothSettings()
    }

  CameraOnboardingContent(
    remoteState = state,
    hosts = hosts,
    settings = settings,
    pairing = pairing,
    onFixBluetooth = {
      when (state) {
        RemoteState.NeedsPermission ->
          if (refusals >= 2) context.openAppSettings()
          else permissionsLauncher.launch(BLUETOOTH_PERMISSIONS.toTypedArray())
        RemoteState.BluetoothOff ->
          try {
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
          } catch (_: ActivityNotFoundException) {
            context.openBluetoothSettings()
          } catch (_: SecurityException) {
            context.openBluetoothSettings()
          }
        else -> viewModel.refresh()
      }
    },
    onPairOrConnect = {
      val firstPhone = hosts.firstOrNull { it.isPhone }
      if (firstPhone != null) {
        viewModel.connect(firstPhone.address)
      } else if (context.canAdvertise()) {
        launchDiscoverable(context, discoverableLauncher::launch)
      } else {
        advertisePermissionLauncher.launch(Manifest.permission.BLUETOOTH_ADVERTISE)
      }
    },
    onComplete = {
      viewModel.completeOnboarding()
      onFinished()
    },
    onSkip =
      onSkip?.let { skip ->
        {
          viewModel.completeOnboarding()
          skip()
        }
      },
    onCanGoBackChanged = onCanGoBackChanged,
  )
}

@Composable
internal fun CameraOnboardingContent(
  remoteState: RemoteState,
  hosts: List<Host>,
  settings: Settings,
  pairing: Boolean,
  onFixBluetooth: () -> Unit,
  onPairOrConnect: () -> Unit,
  onComplete: () -> Unit,
  onSkip: (() -> Unit)? = null,
  onCanGoBackChanged: (Boolean) -> Unit = {},
) {
  val steps =
    listOf(
      introStep(),
      connectStep(remoteState, hosts, pairing, onFixBluetooth, onPairOrConnect),
      shootStep(),
    )
  val flowState = rememberOnboardingFlowState(onComplete = { onComplete() }) { steps }

  CameraOnboardingM3Theme(darkTheme = settings.themeMode.isDark) {
    WearOnboardingScaffold(
      state = flowState,
      onSkip = onSkip,
      onCanGoBackChanged = onCanGoBackChanged,
    )
  }
}

@Composable
private fun introStep() =
  OnboardingStep.WalkthroughStep(
    id = "intro",
    title = stringResource(R.string.onboarding_intro_title),
    subtitle = stringResource(R.string.onboarding_intro_subtitle),
  )

@Composable
private fun connectStep(
  remoteState: RemoteState,
  hosts: List<Host>,
  pairing: Boolean,
  onFixBluetooth: () -> Unit,
  onPairOrConnect: () -> Unit,
): OnboardingStep {
  val bluetooth = bluetoothSetupCopy(remoteState)
  val pair = pairSetupCopy(remoteState, hosts, pairing)
  return OnboardingStep.SetupStep(
    id = "bluetooth_setup",
    title = stringResource(R.string.onboarding_bt_title),
    subtitle = stringResource(R.string.onboarding_bt_subtitle),
    items =
      listOfNotNull(
        OnboardingSetupItem(
          id = "bt_access",
          title = stringResource(R.string.onboarding_bt_item_title),
          subtitle = bluetooth.subtitle,
          actionLabel = bluetooth.actionLabel,
          status = bluetooth.status,
          required =
            remoteState == RemoteState.NeedsPermission || remoteState == RemoteState.BluetoothOff,
          onAction = onFixBluetooth,
        ),
        OnboardingSetupItem(
            id = "phone_pair",
            title = stringResource(R.string.onboarding_pair_item_title),
            subtitle = pair.subtitle,
            actionLabel = pair.actionLabel,
            status = pair.status,
            onAction = onPairOrConnect,
          )
          // Pairing works only once the watch's own Bluetooth remote is running.
          .takeIf { bluetooth.status == OnboardingSetupStatus.Completed },
      ),
  )
}

@Composable
private fun shootStep() =
  OnboardingStep.WalkthroughStep(
    id = "shoot",
    title = stringResource(R.string.onboarding_shoot_title),
    subtitle = stringResource(R.string.onboarding_shoot_subtitle),
    primaryActionLabel = stringResource(R.string.onboarding_ready_cta),
    features =
      listOf(
        OnboardingFeature(
          title = stringResource(R.string.settings_timer),
          description = stringResource(R.string.onboarding_shoot_timer),
        ),
        OnboardingFeature(
          title = stringResource(R.string.onboarding_shoot_button_title),
          description = stringResource(R.string.onboarding_shoot_button),
        ),
        OnboardingFeature(
          title = stringResource(R.string.onboarding_shoot_key_title),
          description = stringResource(R.string.onboarding_shoot_key),
        ),
      ),
  )

private fun Context.findActivity(): Activity? {
  var current = this
  while (current is ContextWrapper) {
    if (current is Activity) return current
    current = current.baseContext
  }
  return null
}

@WearPreviewDevices
@Composable
private fun CameraOnboardingDarkPreview() {
  CameraButtonTheme(dark = true) {
    CameraOnboardingContent(
      remoteState = RemoteState.Ready,
      hosts = listOf(Host("Pixel 10 Pro", "AA:BB:CC:DD:EE:FF", isPhone = true)),
      settings = Settings(),
      pairing = false,
      onFixBluetooth = {},
      onPairOrConnect = {},
      onComplete = {},
      onSkip = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun CameraOnboardingNonPhoneOnlyPreview() {
  CameraButtonTheme(dark = true) {
    CameraOnboardingContent(
      remoteState = RemoteState.Ready,
      hosts = listOf(Host("Pixel Buds Pro", "11:22:33:44:55:66", isPhone = false)),
      settings = Settings(),
      pairing = false,
      onFixBluetooth = {},
      onPairOrConnect = {},
      onComplete = {},
      onSkip = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun CameraOnboardingLightPreview() {
  CameraButtonTheme(dark = false) {
    CameraOnboardingContent(
      remoteState =
        RemoteState.Connected(Host("Pixel 10 Pro", "AA:BB:CC:DD:EE:FF", isPhone = true)),
      hosts = listOf(Host("Pixel 10 Pro", "AA:BB:CC:DD:EE:FF", isPhone = true)),
      settings = Settings(themeMode = AppThemeMode.LIGHT, timerSeconds = 10),
      pairing = false,
      onFixBluetooth = {},
      onPairOrConnect = {},
      onComplete = {},
      onSkip = {},
    )
  }
}
