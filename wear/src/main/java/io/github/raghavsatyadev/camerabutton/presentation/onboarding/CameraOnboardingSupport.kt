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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material3.Button as WearButton
import androidx.wear.compose.material3.ButtonDefaults as WearButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.MaterialTheme as WearMaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text as WearText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowState
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMediaStage
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSegmentedProgress
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStepBody
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.Host
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteState

internal const val DISCOVERABLE_SECONDS = 120

internal val BLUETOOTH_PERMISSIONS =
  listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)

internal data class SetupRowState(
  val subtitle: String,
  val actionLabel: String,
  val status: OnboardingSetupStatus,
)

/**
 * Bridges CameraButton's Wear Material 3 palette into AppKit's Material 3 Expressive theme so
 * [io.github.raghavsatyadev.appkit.onboarding.CompactOnboardingScaffold] matches the watch's
 * shutter-red OLED dark and pale-violet light themes.
 * Finished rows use the blue container, because the red one reads as an error.
 */
@Composable
internal fun CameraOnboardingM3Theme(darkTheme: Boolean, content: @Composable () -> Unit) {
  val wear = WearMaterialTheme.colorScheme
  val m3Colors =
    if (darkTheme) {
      darkColorScheme(
        primary = wear.primary,
        onPrimary = wear.onPrimary,
        primaryContainer = wear.tertiaryContainer,
        onPrimaryContainer = wear.onTertiaryContainer,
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
        primaryContainer = wear.tertiaryContainer,
        onPrimaryContainer = wear.onTertiaryContainer,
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

/**
 * Wear OS round-bezel onboarding scaffold backed by [ScreenScaffold] and [TransformingLazyColumn]
 * so circular bezel top/bottom clearance, the curved scroll indicator, and rotary crown/bezel
 * scrolling work natively while rendering AppKit's adaptive onboarding steps and media.
 */
@Composable
internal fun WearOnboardingScaffold(
  state: OnboardingFlowState,
  modifier: Modifier = Modifier,
  labels: OnboardingFlowLabels = OnboardingFlowLabels(),
  onSkip: (() -> Unit)? = null,
) {
  val step = state.currentStep ?: return
  val listState = rememberTransformingLazyColumnState()
  val spec = rememberTransformationSpec()
  val haptics = LocalHapticFeedback.current
  val ctaLabel = step.primaryActionLabel ?: if (state.isLastStep) labels.done else labels.next

  LaunchedEffect(state.currentStepIndex) { listState.scrollToItem(0) }

  NavigationBackHandler(
    state = rememberNavigationEventState(NavigationEventInfo.None),
    isBackEnabled = state.canGoBack,
    onBackCompleted = { state.back() },
  )

  val scaffold: @Composable () -> Unit = {
    ScreenScaffold(scrollState = listState, modifier = modifier) { contentPadding ->
      TransformingLazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().background(WearMaterialTheme.colorScheme.background),
      ) {
        item(key = "progress") {
          OnboardingSegmentedProgress(
            currentIndex = state.currentStepIndex,
            stepCount = state.stepCount,
            contentDescription =
              labels.stepOf(state.currentStepIndex + 1, state.stepCount.coerceAtLeast(1)),
            modifier =
              Modifier.fillMaxWidth(0.68f)
                .padding(top = 4.dp)
                .transformedHeight(this, spec)
                .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
          )
        }

        if (step.media != null) {
          item(key = "media-${step.id}") {
            OnboardingMediaStage(
              media = step.media!!,
              compact = true,
              modifier =
                Modifier.fillMaxWidth()
                  .height(88.dp)
                  .transformedHeight(this, spec)
                  .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
            )
          }
        }

        item(key = "header-${step.id}") {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 4.dp)
                .transformedHeight(this, spec)
                .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (!step.eyebrow.isNullOrBlank()) {
              WearText(
                text = step.eyebrow!!.uppercase(),
                style = WearMaterialTheme.typography.labelSmall,
                color = WearMaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
              )
            }
            WearText(
              text = step.title,
              style = WearMaterialTheme.typography.titleMedium,
              color = WearMaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            if (step.subtitle.isNotBlank()) {
              WearText(
                text = step.subtitle,
                style = WearMaterialTheme.typography.bodySmall,
                color = WearMaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        item(key = "body-${step.id}") {
          OnboardingStepBody(
            step = step,
            answers = state.answers,
            onSelectOption = state::selectOption,
            // Plain text needs more room from the round bezel than the setup cards do.
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = if (step is OnboardingStep.WalkthroughStep) 16.dp else 0.dp)
                .transformedHeight(this, spec)
                .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
          )
        }

        item(key = "cta-${step.id}") {
          WearButton(
            onClick = {
              haptics.performHapticFeedback(
                if (state.isLastStep) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick
              )
              state.advance()
            },
            enabled = state.canAdvance,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp).transformedHeight(this, spec),
            transformation = SurfaceTransformation(spec),
            label = {
              WearText(
                ctaLabel,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
          )
        }

        if (state.canGoBack || (onSkip != null && !state.isLastStep)) {
          item(key = "secondary-${step.id}") {
            Row(
              modifier = Modifier.transformedHeight(this, spec),
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (state.canGoBack) {
                CompactButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    state.back()
                  },
                  transformation = SurfaceTransformation(spec),
                  colors = WearButtonDefaults.childButtonColors(),
                  label = { WearText(labels.back, maxLines = 1) },
                )
              }
              if (onSkip != null && !state.isLastStep) {
                CompactButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSkip()
                  },
                  transformation = SurfaceTransformation(spec),
                  colors = WearButtonDefaults.childButtonColors(),
                  label = { WearText(labels.skip, maxLines = 1) },
                )
              }
            }
          }
        }
      }
    }
  }

  if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
    val swipeState = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentStepIndex) { swipeState.snapTo(SwipeToDismissValue.Default) }
    SwipeToDismissBox(
      state = swipeState,
      onDismissed = { state.back() },
      userSwipeEnabled = state.canGoBack,
      contentKey = step.id,
    ) { isBackground ->
      if (isBackground) {
        Box(Modifier.fillMaxSize().background(WearMaterialTheme.colorScheme.background))
      } else {
        scaffold()
      }
    }
  } else {
    scaffold()
  }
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
internal fun pairSetupCopy(state: RemoteState, hosts: List<Host>, pairing: Boolean): SetupRowState {
  val firstPhone = hosts.firstOrNull { it.isPhone }
  return when {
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
    firstPhone != null ->
      SetupRowState(
        subtitle = stringResource(R.string.onboarding_pair_item_saved, firstPhone.name),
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
  val intent =
    Intent(
        AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
      )
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    runCatching { startActivity(Intent(AndroidSettings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
  }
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
