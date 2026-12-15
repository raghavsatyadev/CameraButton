package io.github.raghavsatyadev.camerabutton.presentation.onboarding

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.MaterialTheme as WearMaterialTheme
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import io.github.raghavsatyadev.appkit.onboarding.CompactOnboardingScaffold
import io.github.raghavsatyadev.appkit.onboarding.DeviceLinkGraphic
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMedia
import io.github.raghavsatyadev.appkit.onboarding.OnboardingOption
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.SparkFocusGraphic
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState
import io.github.raghavsatyadev.camerabutton.bluetooth.ShutterKey
import io.github.raghavsatyadev.camerabutton.data.Settings
import io.github.raghavsatyadev.camerabutton.data.ShootingStyle
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

private const val STEP_STYLE = "style"
private const val STEP_BLUETOOTH = "bluetooth_setup"
private const val STEP_TIMER = "timer_duration"
private const val STEP_KEY = "shutter_key"
private const val STEP_HANDS_FREE = "hands_free_tip"
private const val STEP_READY = "ready"

/** Stateful Wear OS adaptive onboarding wired directly to Bluetooth permissions, HID pairing, and DataStore. */
@Composable
fun CameraOnboardingScreen(
  viewModel: RemoteViewModel,
  onFinished: () -> Unit,
  onSkip: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val state by viewModel.state.collectAsStateWithLifecycle()
  val hosts by viewModel.hosts.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  var refusals by remember { mutableIntStateOf(0) }
  var pairing by remember { mutableStateOf(false) }

  val permissionsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
      if (granted[Manifest.permission.BLUETOOTH_CONNECT] != true) refusals++
      viewModel.refresh()
    }
  val enableBluetoothLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refresh()
    }
  val discoverableLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      pairing = result.resultCode != Activity.RESULT_CANCELED
      if (pairing) {
        viewModel.startPairing(result.resultCode.takeIf { it > 0 } ?: DISCOVERABLE_SECONDS)
      }
    }
  val advertisePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) launchDiscoverable(context, discoverableLauncher::launch)
      else context.openBluetoothSettings()
    }

  LaunchedEffect(state) { if (state is RemoteState.Connected) pairing = false }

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
      val firstHost = hosts.firstOrNull()
      if (firstHost != null) {
        viewModel.connect(firstHost.address)
      } else if (context.canAdvertise()) {
        launchDiscoverable(context, discoverableLauncher::launch)
      } else {
        advertisePermissionLauncher.launch(Manifest.permission.BLUETOOTH_ADVERTISE)
      }
    },
    onComplete = { style, timerSeconds, shutterKey, keepScreenOn ->
      viewModel.completeOnboarding(
        style = style,
        timerSeconds = timerSeconds,
        shutterKey = shutterKey,
        keepScreenOn = keepScreenOn,
      )
      onFinished()
    },
    onSkip =
      onSkip?.let { skip ->
        {
          viewModel.skipOnboarding()
          skip()
        }
      },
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
  onComplete: (ShootingStyle, Int, ShutterKey, Boolean) -> Unit,
  onSkip: (() -> Unit)? = null,
) {
  val initialAnswers =
    remember(settings.shootingStyle, settings.timerSeconds, settings.shutterKey) {
      OnboardingAnswers()
        .withOption(STEP_STYLE, settings.shootingStyle.storageId)
        .withOption(STEP_TIMER, (settings.timerSeconds.takeIf { it > 0 } ?: 3).toString())
        .withOption(STEP_KEY, settings.shutterKey.name)
    }

  val eyebrowWatch = stringResource(R.string.onboarding_eyebrow_watch)
  val styleTitle = stringResource(R.string.onboarding_style_title)
  val styleSubtitle = stringResource(R.string.onboarding_style_subtitle)
  val soloTitle = stringResource(R.string.onboarding_style_solo_title)
  val soloSub = stringResource(R.string.onboarding_style_solo_subtitle)
  val soloBadge = stringResource(R.string.onboarding_style_solo_badge)
  val groupTitle = stringResource(R.string.onboarding_style_group_title)
  val groupSub = stringResource(R.string.onboarding_style_group_subtitle)
  val handsFreeTitle = stringResource(R.string.onboarding_style_handsfree_title)
  val handsFreeSub = stringResource(R.string.onboarding_style_handsfree_subtitle)

  val eyebrowConnect = stringResource(R.string.onboarding_eyebrow_connect)
  val btTitle = stringResource(R.string.onboarding_bt_title)
  val btSubtitle = stringResource(R.string.onboarding_bt_subtitle)
  val btItemTitle = stringResource(R.string.onboarding_bt_item_title)
  val btStatusCopy = bluetoothSetupCopy(remoteState)
  val pairItemTitle = stringResource(R.string.onboarding_pair_item_title)
  val pairStatusCopy = pairSetupCopy(remoteState, hosts, pairing)

  val eyebrowTimer = stringResource(R.string.onboarding_eyebrow_timer)
  val timerTitle = stringResource(R.string.onboarding_timer_title)
  val timerSubtitle = stringResource(R.string.onboarding_timer_subtitle)
  val timerPopular = stringResource(R.string.onboarding_timer_popular)
  val timer3Label = stringResource(R.string.timer_seconds, 3)
  val timer5Label = stringResource(R.string.timer_seconds, 5)
  val timer10Label = stringResource(R.string.timer_seconds, 10)
  val timer3Hint = stringResource(R.string.onboarding_timer_3_hint)
  val timer5Hint = stringResource(R.string.onboarding_timer_5_hint)
  val timer10Hint = stringResource(R.string.onboarding_timer_10_hint)

  val eyebrowKey = stringResource(R.string.onboarding_eyebrow_key)
  val keyTitle = stringResource(R.string.onboarding_key_title)
  val keySubtitle = stringResource(R.string.onboarding_key_subtitle)
  val keyDefault = stringResource(R.string.onboarding_key_default)
  val volUpLabel = stringResource(ShutterKey.VOLUME_UP.label)
  val volUpHint = stringResource(ShutterKey.VOLUME_UP.hint)
  val volDownLabel = stringResource(ShutterKey.VOLUME_DOWN.label)
  val volDownHint = stringResource(ShutterKey.VOLUME_DOWN.hint)
  val enterLabel = stringResource(ShutterKey.ENTER.label)
  val enterHint = stringResource(ShutterKey.ENTER.hint)
  val spaceLabel = stringResource(ShutterKey.SPACE.label)

  val eyebrowHandsFree = stringResource(R.string.onboarding_eyebrow_handsfree)
  val hfTitle = stringResource(R.string.onboarding_handsfree_title)
  val hfSubtitle = stringResource(R.string.onboarding_handsfree_subtitle)
  val hfHighlights =
    listOf(
      stringResource(R.string.onboarding_handsfree_tip_1),
      stringResource(R.string.onboarding_handsfree_tip_2),
      stringResource(R.string.onboarding_handsfree_tip_3),
    )

  val eyebrowReady = stringResource(R.string.onboarding_eyebrow_ready)
  val readyTitle = stringResource(R.string.onboarding_ready_title)
  val readySubtitle = stringResource(R.string.onboarding_ready_subtitle)
  val readyCta = stringResource(R.string.onboarding_ready_cta)
  val summaryStyleLabel = stringResource(R.string.onboarding_summary_style)
  val summaryPhoneLabel = stringResource(R.string.onboarding_summary_phone)
  val summaryKeyLabel = stringResource(R.string.onboarding_summary_key)
  val summaryPairLater = stringResource(R.string.onboarding_summary_pair_later)

  val flowState =
    rememberOnboardingFlowState(
      initialAnswers = initialAnswers,
      onComplete = { answers ->
        val chosenStyle = ShootingStyle.fromStorage(answers.selectedOption(STEP_STYLE))
        val timerSeconds =
          when (chosenStyle) {
            ShootingStyle.GROUP_TIMER -> answers.selectedOption(STEP_TIMER)?.toIntOrNull() ?: 3
            ShootingStyle.QUICK_SOLO,
            ShootingStyle.HANDS_FREE -> 0
          }
        val shutterKey =
          answers.selectedOption(STEP_KEY)?.let { name ->
            ShutterKey.entries.firstOrNull { it.name == name }
          } ?: settings.shutterKey
        val keepScreenOn =
          if (chosenStyle == ShootingStyle.HANDS_FREE) true else settings.keepScreenOn
        onComplete(chosenStyle, timerSeconds, shutterKey, keepScreenOn)
      },
    ) { answers ->
      val chosenStyle = ShootingStyle.fromStorage(answers.selectedOption(STEP_STYLE))
      val chosenTimer = answers.selectedOption(STEP_TIMER)?.toIntOrNull() ?: 3
      val chosenKey =
        answers.selectedOption(STEP_KEY)?.let { name ->
          ShutterKey.entries.firstOrNull { it.name == name }
        } ?: ShutterKey.VOLUME_UP

      buildList {
        add(
          OnboardingStep.ChoiceStep(
            id = STEP_STYLE,
            eyebrow = eyebrowWatch,
            title = styleTitle,
            subtitle = styleSubtitle,
            media = OnboardingMedia.Graphic { WatchShutterLinkGraphic(it) },
            options =
              listOf(
                OnboardingOption(
                  id = ShootingStyle.QUICK_SOLO.storageId,
                  title = soloTitle,
                  subtitle = soloSub,
                  icon = OnboardingIcons.Sparkle,
                  badge = soloBadge,
                ),
                OnboardingOption(
                  id = ShootingStyle.GROUP_TIMER.storageId,
                  title = groupTitle,
                  subtitle = groupSub,
                  icon = OnboardingIcons.Play,
                ),
                OnboardingOption(
                  id = ShootingStyle.HANDS_FREE.storageId,
                  title = handsFreeTitle,
                  subtitle = handsFreeSub,
                  icon = OnboardingIcons.Shield,
                ),
              ),
          )
        )

        add(
          OnboardingStep.SetupStep(
            id = STEP_BLUETOOTH,
            eyebrow = eyebrowConnect,
            title = btTitle,
            subtitle = btSubtitle,
            media = OnboardingMedia.Graphic { DeviceLinkGraphic(it) },
            items =
              listOf(
                OnboardingSetupItem(
                  id = "bt_access",
                  title = btItemTitle,
                  subtitle = btStatusCopy.subtitle,
                  actionLabel = btStatusCopy.actionLabel,
                  status = btStatusCopy.status,
                  required =
                    remoteState == RemoteState.NeedsPermission ||
                      remoteState == RemoteState.BluetoothOff,
                  icon = OnboardingIcons.Shield,
                  onAction = onFixBluetooth,
                ),
                OnboardingSetupItem(
                  id = "phone_pair",
                  title = pairItemTitle,
                  subtitle = pairStatusCopy.subtitle,
                  actionLabel = pairStatusCopy.actionLabel,
                  status = pairStatusCopy.status,
                  required = false,
                  icon = OnboardingIcons.Sparkle,
                  onAction = onPairOrConnect,
                ),
              ),
          )
        )

        when (chosenStyle) {
          ShootingStyle.GROUP_TIMER ->
            add(
              OnboardingStep.ChoiceStep(
                id = STEP_TIMER,
                eyebrow = eyebrowTimer,
                title = timerTitle,
                subtitle = timerSubtitle,
                media = OnboardingMedia.Graphic { TimerArcGraphic(it) },
                options =
                  listOf(
                    OnboardingOption("3", timer3Label, timer3Hint, badge = timerPopular),
                    OnboardingOption("5", timer5Label, timer5Hint),
                    OnboardingOption("10", timer10Label, timer10Hint),
                  ),
              )
            )
          ShootingStyle.QUICK_SOLO ->
            add(
              OnboardingStep.ChoiceStep(
                id = STEP_KEY,
                eyebrow = eyebrowKey,
                title = keyTitle,
                subtitle = keySubtitle,
                media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
                options =
                  listOf(
                    OnboardingOption(
                      id = ShutterKey.VOLUME_UP.name,
                      title = volUpLabel,
                      subtitle = volUpHint,
                      badge = keyDefault,
                    ),
                    OnboardingOption(
                      id = ShutterKey.VOLUME_DOWN.name,
                      title = volDownLabel,
                      subtitle = volDownHint,
                    ),
                    OnboardingOption(
                      id = ShutterKey.ENTER.name,
                      title = enterLabel,
                      subtitle = enterHint,
                    ),
                  ),
              )
            )
          ShootingStyle.HANDS_FREE ->
            add(
              OnboardingStep.WalkthroughStep(
                id = STEP_HANDS_FREE,
                eyebrow = eyebrowHandsFree,
                title = hfTitle,
                subtitle = hfSubtitle,
                highlights = hfHighlights,
                media = OnboardingMedia.Graphic { HandsFreeButtonGraphic(it) },
              )
            )
        }

        val styleSummary =
          when (chosenStyle) {
            ShootingStyle.QUICK_SOLO -> soloTitle
            ShootingStyle.GROUP_TIMER -> "$groupTitle (${chosenTimer}s)"
            ShootingStyle.HANDS_FREE -> handsFreeTitle
          }
        val phoneSummary =
          when (remoteState) {
            is RemoteState.Connected -> remoteState.host.name
            is RemoteState.Connecting -> remoteState.host.name
            else -> hosts.firstOrNull()?.name ?: summaryPairLater
          }
        val keySummary =
          when (chosenKey) {
            ShutterKey.VOLUME_UP -> volUpLabel
            ShutterKey.VOLUME_DOWN -> volDownLabel
            ShutterKey.ENTER -> enterLabel
            ShutterKey.SPACE -> spaceLabel
          }

        add(
          OnboardingStep.ReadyStep(
            id = STEP_READY,
            eyebrow = eyebrowReady,
            title = readyTitle,
            subtitle = readySubtitle,
            media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
            primaryActionLabel = readyCta,
            summaryItems =
              listOf(
                OnboardingSummaryHighlight(summaryStyleLabel, styleSummary, OnboardingIcons.Sparkle),
                OnboardingSummaryHighlight(summaryPhoneLabel, phoneSummary, OnboardingIcons.Check),
                OnboardingSummaryHighlight(summaryKeyLabel, keySummary, OnboardingIcons.Shield),
              ),
          )
        )
      }
    }

  CameraOnboardingM3Theme(darkTheme = settings.themeMode.isDark) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(WearMaterialTheme.colorScheme.background)
          .padding(horizontal = 6.dp, vertical = 10.dp)
    ) {
      CompactOnboardingScaffold(state = flowState, onSkip = onSkip)
    }
  }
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
      onComplete = { _, _, _, _ -> },
      onSkip = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun CameraOnboardingLightPreview() {
  CameraButtonTheme(dark = false) {
    CameraOnboardingContent(
      remoteState = RemoteState.Connected(Host("Pixel 10 Pro", "AA:BB:CC:DD:EE:FF", isPhone = true)),
      hosts = listOf(Host("Pixel 10 Pro", "AA:BB:CC:DD:EE:FF", isPhone = true)),
      settings = Settings(themeMode = AppThemeMode.LIGHT, shootingStyle = ShootingStyle.GROUP_TIMER),
      pairing = false,
      onFixBluetooth = {},
      onPairOrConnect = {},
      onComplete = { _, _, _, _ -> },
      onSkip = {},
    )
  }
}
