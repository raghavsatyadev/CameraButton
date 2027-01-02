package io.github.raghavsatyadev.camerabutton.presentation.onboarding

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material3.Button as WearButton
import androidx.wear.compose.material3.ButtonDefaults as WearButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ChildButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme as WearMaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text as WearText
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowState
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMediaStage
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSegmentedProgress
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStepBody
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveShapes
import io.github.raghavsatyadev.appkit.theme.ui.expressiveTypography

private val ONBOARDING_TOP_SCRIM_HEIGHT = 30.dp
private val MIN_WATCH_BUTTON_HEIGHT = 56.dp

/** Bridges CameraButton's Borealis Gold palette into M3 without nesting a second ThemeRevealHost. */
@Composable
internal fun CameraOnboardingM3Theme(darkTheme: Boolean, content: @Composable () -> Unit) {
  val m3Colors =
    if (darkTheme) energyDarkColorScheme(EnergyHue.Gold) else energyLightColorScheme(EnergyHue.Gold)
  androidx.compose.material3.MaterialTheme(
    colorScheme = m3Colors,
    shapes = ExpressiveShapes,
    typography = expressiveTypography(darkTheme),
  ) {
    CompositionLocalProvider(
      LocalAppEnergyHue provides EnergyHue.Gold,
      androidx.compose.material3.LocalContentColor provides m3Colors.onBackground,
      content = content,
    )
  }
}

/**
 * Wear OS round-bezel onboarding scaffold backed by [ScreenScaffold] and [TransformingLazyColumn]
 * so circular bezel top/bottom clearance, the curved scroll indicator, and rotary crown/bezel
 * scrolling work natively while rendering each card and feature as its own transformed watch item.
 */
@Composable
internal fun WearOnboardingScaffold(
  state: OnboardingFlowState,
  modifier: Modifier = Modifier,
  labels: OnboardingFlowLabels = OnboardingFlowLabels(),
  onSkip: (() -> Unit)? = null,
  onCanGoBackChanged: (Boolean) -> Unit = {},
) {
  val step = state.currentStep ?: return
  val listState = rememberTransformingLazyColumnState()
  val spec = rememberTransformationSpec()
  val haptics = LocalHapticFeedback.current
  val ctaLabel = step.primaryActionLabel ?: if (state.isLastStep) labels.done else labels.next

  LaunchedEffect(state.currentStepIndex) { listState.scrollToItem(0) }
  LaunchedEffect(state.canGoBack) { onCanGoBackChanged(state.canGoBack) }
  DisposableEffect(Unit) { onDispose { onCanGoBackChanged(false) } }

  BackHandler(enabled = state.canGoBack) { state.back() }

  val auroraTime = rememberEnergyTime(state.currentStepIndex)
  val scaffold: @Composable () -> Unit = {
    ScreenScaffold(scrollState = listState, modifier = modifier) { contentPadding ->
      val bg = WearMaterialTheme.colorScheme.background
      val topScrim =
        remember(bg) {
          Brush.verticalGradient(0f to bg, 0.55f to bg.copy(alpha = 0.92f), 1f to Color.Transparent)
        }
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(bg)
            .aurora(
              hue = { EnergyHue.Gold },
              shape = AuroraShape.HORIZON,
              time = auroraTime,
              gain = { 0.34f },
            )
      ) {
        TransformingLazyColumn(
          state = listState,
          contentPadding = contentPadding,
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxSize(),
        ) {
          item(key = "progress") {
            OnboardingSegmentedProgress(
              currentIndex = state.currentStepIndex,
              stepCount = state.stepCount,
              contentDescription =
                labels.stepOf(state.currentStepIndex + 1, state.stepCount.coerceAtLeast(1)),
              modifier =
                Modifier.fillMaxWidth(0.66f)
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
                    .height(84.dp)
                    .transformedHeight(this, spec)
                    .graphicsLayer { with(spec) { applyContainerTransformation(scrollProgress) } },
              )
            }
          }

          item(key = "header-${step.id}") {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 8.dp)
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

          when (step) {
            is OnboardingStep.SetupStep -> {
              step.items.forEach { setupItem ->
                item(key = "setup-card-${step.id}-${setupItem.id}") {
                  WearSetupInfoCard(item = setupItem, labels = labels, spec = spec)
                }
                if (setupItem.status !is OnboardingSetupStatus.Completed) {
                  item(key = "setup-action-${step.id}-${setupItem.id}") {
                    WearSetupActionButton(
                      item = setupItem,
                      spec = spec,
                      onAction = {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        setupItem.onAction()
                      },
                    )
                  }
                }
              }
            }
            is OnboardingStep.WalkthroughStep -> {
              items(
                count = step.features.size,
                key = { idx -> "feature-${step.id}-$idx" },
              ) { idx ->
                WearFeatureCard(feature = step.features[idx], spec = spec)
              }
            }
            else -> {
              item(key = "body-${step.id}") {
                OnboardingStepBody(
                  step = step,
                  answers = state.answers,
                  onSelectOption = state::selectOption,
                  modifier =
                    Modifier.fillMaxWidth()
                      .padding(horizontal = 8.dp)
                      .transformedHeight(this, spec)
                      .graphicsLayer {
                        with(spec) { applyContainerTransformation(scrollProgress) }
                      },
                )
              }
            }
          }

          item(key = "cta-${step.id}") {
            WearButton(
              onClick = {
                haptics.performHapticFeedback(
                  if (state.isLastStep) HapticFeedbackType.Confirm
                  else HapticFeedbackType.SegmentTick
                )
                state.advance()
              },
              enabled = state.canAdvance,
              modifier =
                Modifier.minimumVerticalContentPadding(
                    WearButtonDefaults.minimumVerticalListContentPadding
                  )
                  .fillMaxWidth()
                  .heightIn(min = MIN_WATCH_BUTTON_HEIGHT)
                  .transformedHeight(this, spec),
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

          if (state.canGoBack) {
            item(key = "back-${step.id}") {
              ChildButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  state.back()
                },
                modifier =
                  Modifier.minimumVerticalContentPadding(
                      WearButtonDefaults.minimumVerticalListContentPadding
                    )
                    .fillMaxWidth()
                    .heightIn(min = MIN_WATCH_BUTTON_HEIGHT)
                    .transformedHeight(this, spec),
                transformation = SurfaceTransformation(spec),
                label = {
                  WearText(
                    labels.back,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                  )
                },
              )
            }
          }

          if (onSkip != null && !state.isLastStep) {
            item(key = "skip-${step.id}") {
              ChildButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  onSkip()
                },
                modifier =
                  Modifier.minimumVerticalContentPadding(
                      WearButtonDefaults.minimumVerticalListContentPadding
                    )
                    .fillMaxWidth()
                    .heightIn(min = MIN_WATCH_BUTTON_HEIGHT)
                    .transformedHeight(this, spec),
                transformation = SurfaceTransformation(spec),
                label = {
                  WearText(
                    labels.skip,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                  )
                },
              )
            }
          }
        }

        // Masks cards and badges while they pass behind AppScaffold's TimeText during scrolling.
        Box(
          modifier =
            Modifier.align(Alignment.TopCenter)
              .fillMaxWidth()
              .height(ONBOARDING_TOP_SCRIM_HEIGHT)
              .background(topScrim)
        )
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
private fun TransformingLazyColumnItemScope.WearSetupInfoCard(
  item: OnboardingSetupItem,
  labels: OnboardingFlowLabels,
  spec: TransformationSpec,
) {
  val colors = WearMaterialTheme.colorScheme
  val (statusText, statusColor) =
    when (val status = item.status) {
      OnboardingSetupStatus.Completed -> labels.completed to colors.tertiary
      OnboardingSetupStatus.InProgress -> labels.settingUp to colors.primary
      OnboardingSetupStatus.Skipped -> labels.skipped to colors.onSurfaceVariant
      is OnboardingSetupStatus.NeedsAttention -> status.message to colors.error
      OnboardingSetupStatus.Pending ->
        if (item.required) labels.required to colors.primary else null to colors.onSurfaceVariant
    }

  Card(
    modifier =
      Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
        .fillMaxWidth()
        .transformedHeight(this, spec),
    transformation = SurfaceTransformation(spec),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(3.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!statusText.isNullOrBlank()) {
        WearText(
          text = statusText,
          style = WearMaterialTheme.typography.labelSmall,
          color = statusColor,
          textAlign = TextAlign.Center,
        )
      }
      WearText(
        text = item.title,
        style = WearMaterialTheme.typography.titleSmall,
        color = colors.onSurface,
        textAlign = TextAlign.Center,
      )
      if (item.subtitle.isNotBlank()) {
        WearText(
          text = item.subtitle,
          style = WearMaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun TransformingLazyColumnItemScope.WearSetupActionButton(
  item: OnboardingSetupItem,
  spec: TransformationSpec,
  onAction: () -> Unit,
) {
  val enabled = item.status !is OnboardingSetupStatus.InProgress
  val buttonModifier =
    Modifier.minimumVerticalContentPadding(WearButtonDefaults.minimumVerticalListContentPadding)
      .fillMaxWidth()
      .heightIn(min = MIN_WATCH_BUTTON_HEIGHT)
      .transformedHeight(this, spec)
  val labelContent: @Composable () -> Unit = {
    WearText(
      text = item.actionLabel,
      modifier = Modifier.fillMaxWidth(),
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
  if (item.required) {
    WearButton(
      onClick = onAction,
      enabled = enabled,
      modifier = buttonModifier,
      transformation = SurfaceTransformation(spec),
      label = { labelContent() },
    )
  } else {
    FilledTonalButton(
      onClick = onAction,
      enabled = enabled,
      modifier = buttonModifier,
      transformation = SurfaceTransformation(spec),
      label = { labelContent() },
    )
  }
}

@Composable
private fun TransformingLazyColumnItemScope.WearFeatureCard(
  feature: OnboardingFeature,
  spec: TransformationSpec,
) {
  Card(
    modifier =
      Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
        .fillMaxWidth()
        .transformedHeight(this, spec),
    transformation = SurfaceTransformation(spec),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(3.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      WearText(
        text = feature.title,
        style = WearMaterialTheme.typography.titleSmall,
        color = WearMaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      if (feature.description.isNotBlank()) {
        WearText(
          text = feature.description,
          style = WearMaterialTheme.typography.bodySmall,
          color = WearMaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
