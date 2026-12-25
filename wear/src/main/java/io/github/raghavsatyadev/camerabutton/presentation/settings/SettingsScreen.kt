package io.github.raghavsatyadev.camerabutton.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.ResponsiveTransformationSpec
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.TransformationVariableSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.ReportKind
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.rememberThemeRevealTrigger
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.bluetooth.ShutterKey
import io.github.raghavsatyadev.camerabutton.data.Settings
import io.github.raghavsatyadev.camerabutton.data.SettingsRepository
import io.github.raghavsatyadev.camerabutton.presentation.ErrorConfirmationDialog
import io.github.raghavsatyadev.camerabutton.presentation.RemoteViewModel
import io.github.raghavsatyadev.camerabutton.presentation.theme.CameraButtonTheme

@Composable
fun SettingsScreen(
  viewModel: RemoteViewModel,
  onDevices: () -> Unit = {},
  onSetupGuide: () -> Unit = {},
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val diagnostics by DiagnosticsManager.state.collectAsStateWithLifecycle()
  var reportError by remember { mutableStateOf<Int?>(null) }
  SettingsContent(
    settings = settings,
    onDevices = onDevices,
    onSetupGuide = onSetupGuide,
    onShutterKey = viewModel::setShutterKey,
    onTimer = viewModel::setTimer,
    onKeepScreenOn = viewModel::setKeepScreenOn,
    onThemeMode = viewModel::setThemeMode,
    diagnosticsEnabled = diagnostics.isEnabled,
    hasPendingCrash = diagnostics.pendingCrash != null,
    onDiagnostics = DiagnosticsManager::setOptIn,
    onReportBug = { if (!openIssue()) reportError = R.string.diagnostics_report_failed },
  )
  ErrorConfirmationDialog(errorRes = reportError, onDismiss = { reportError = null })
}

/** Keeps the stack trace short enough to fit in the URL, as a watch can't paste a longer report. */
private const val MAX_TRACE_CHARS = 1200

/** Opens a prefilled GitHub issue; false when nothing on the watch can open the link. */
private fun openIssue(): Boolean {
  val state = DiagnosticsManager.state.value
  val crash = state.pendingCrash
  val payload =
    DiagnosticsManager.buildIssuePayload(
      kind = if (crash != null) ReportKind.CRASH else ReportKind.BUG,
      title = "",
      userDescription = "",
      crashReport = crash?.copy(stackTrace = crash.stackTrace.take(MAX_TRACE_CHARS)),
      includeDeviceInfo = true,
      includeCrashTrace = crash != null,
      includeLogs = state.isEnabled,
    ) ?: return false
  return DiagnosticsManager.submitToGitHub(payload)
}

@Composable
internal fun SettingsContent(
  settings: Settings,
  onShutterKey: (ShutterKey) -> Unit,
  onTimer: (Int) -> Unit,
  onKeepScreenOn: (Boolean) -> Unit,
  onDevices: () -> Unit = {},
  onSetupGuide: () -> Unit = {},
  onThemeMode: (AppThemeMode) -> Unit = {},
  diagnosticsEnabled: Boolean = false,
  hasPendingCrash: Boolean = false,
  onDiagnostics: (Boolean) -> Unit = {},
  onReportBug: () -> Unit = {},
) {
  val listState = rememberTransformingLazyColumnState()
  val spec = rememberSettingsTransformationSpec()

  ScreenScaffold(scrollState = listState) { contentPadding ->
    val bg = MaterialTheme.colorScheme.background
    val topScrim =
      remember(bg) {
        Brush.verticalGradient(0f to bg, 0.55f to bg.copy(alpha = 0.92f), 1f to Color.Transparent)
      }
    Box(modifier = Modifier.fillMaxSize()) {
      TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
      item { Header(stringResource(R.string.settings_theme), spec) }
      item {
        // One Light/Dark switch; the new colours are uncovered with a circle from the switch.
        val reveal = rememberThemeRevealTrigger()
        val dark = settings.themeMode.isDark
        SwitchButton(
          checked = dark,
          onCheckedChange = { toDark ->
            val mode = AppThemeMode.of(toDark)
            reveal.run(mode) { onThemeMode(mode) }
          },
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec)
              .then(reveal.modifier),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = {
            Text(stringResource(if (dark) R.string.theme_dark else R.string.theme_light))
          },
          label = { Text(stringResource(R.string.settings_dark_theme)) },
        )
      }
      item { Header(stringResource(R.string.settings_connections), spec) }
      item {
        Button(
          onClick = onDevices,
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = { Text(stringResource(R.string.settings_phones_hint)) },
          label = { Text(stringResource(R.string.settings_phones)) },
        )
      }
      item { Header(stringResource(R.string.settings_shutter_key), spec) }
      items(count = ShutterKey.entries.size) { index ->
        val key = ShutterKey.entries[index]
        RadioButton(
          selected = settings.shutterKey == key,
          onSelect = { onShutterKey(key) },
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = {
            Text(stringResource(key.hint), maxLines = 2, overflow = TextOverflow.Ellipsis)
          },
          label = { Text(stringResource(key.label)) },
        )
      }
      item { Header(stringResource(R.string.settings_timer), spec) }
      items(count = SettingsRepository.TIMER_CHOICES.size) { index ->
        val seconds = SettingsRepository.TIMER_CHOICES[index]
        RadioButton(
          selected = settings.timerSeconds == seconds,
          onSelect = { onTimer(seconds) },
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          label = {
            Text(
              text =
                if (seconds == 0) stringResource(R.string.timer_off)
                else stringResource(R.string.timer_seconds, seconds),
              style =
                androidx.wear.compose.material3.MaterialTheme.typography.labelLarge.copy(
                  fontFeatureSettings = "tnum"
                ),
            )
          },
        )
      }
      item { Header(stringResource(R.string.settings_screen), spec) }
      item {
        SwitchButton(
          checked = settings.keepScreenOn,
          onCheckedChange = onKeepScreenOn,
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = {
            Text(
              stringResource(R.string.settings_keep_screen_on_hint),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          },
          label = { Text(stringResource(R.string.settings_keep_screen_on)) },
        )
      }
      item { Header(stringResource(R.string.settings_guide), spec) }
      item {
        Button(
          onClick = onSetupGuide,
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = { Text(stringResource(R.string.settings_setup_guide_hint)) },
          label = { Text(stringResource(R.string.settings_setup_guide)) },
        )
      }
      item { Header(stringResource(R.string.settings_diagnostics), spec) }
      item {
        SwitchButton(
          checked = diagnosticsEnabled,
          onCheckedChange = onDiagnostics,
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel = {
            Text(
              stringResource(R.string.settings_crash_logs_hint),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          },
          label = { Text(stringResource(R.string.settings_crash_logs)) },
        )
      }
      item {
        Button(
          onClick = onReportBug,
          modifier =
            Modifier.minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding
              )
              .fillMaxWidth()
              .transformedHeight(this, spec),
          transformation = SurfaceTransformation(spec),
          secondaryLabel =
            if (hasPendingCrash) {
              { Text(stringResource(R.string.diagnostics_crash_saved)) }
            } else {
              null
            },
          label = { Text(stringResource(R.string.diagnostics_report_bug)) },
        )
      }
      }
      // Masks headers and rows while they pass behind TimeText during scrolling.
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(TOP_SCRIM_HEIGHT)
            .background(topScrim)
      )
    }
  }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun SettingsPreview() {
  CameraButtonTheme {
    SettingsContent(
      settings = Settings(shutterKey = ShutterKey.VOLUME_UP, timerSeconds = 3, keepScreenOn = true),
      onShutterKey = {},
      onTimer = {},
      onKeepScreenOn = {},
    )
  }
}

@WearPreviewDevices
@Composable
private fun SettingsLightPreview() {
  CameraButtonTheme(dark = false) {
    SettingsContent(
      settings = Settings(themeMode = AppThemeMode.LIGHT),
      onShutterKey = {},
      onTimer = {},
      onKeepScreenOn = {},
      diagnosticsEnabled = true,
      hasPendingCrash = true,
    )
  }
}

private val TOP_SCRIM_HEIGHT = 30.dp

@Composable
private fun rememberSettingsTransformationSpec(): TransformationSpec =
  rememberTransformationSpec(
    ResponsiveTransformationSpec.smallScreen(
      contentAlpha =
        TransformationVariableSpec(
          0f,
          transformationZoneEnterFraction = 0.35f,
          transformationZoneExitFraction = 0.95f,
        ),
      containerAlpha = TransformationVariableSpec(0.3f),
      scale = TransformationVariableSpec(0.6f),
    ),
    ResponsiveTransformationSpec.largeScreen(
      contentAlpha =
        TransformationVariableSpec(
          0f,
          transformationZoneEnterFraction = 0.4f,
          transformationZoneExitFraction = 1f,
        ),
      containerAlpha = TransformationVariableSpec(0.3f),
      scale = TransformationVariableSpec(0.55f),
    ),
  )

@Composable
private fun TransformingLazyColumnItemScope.Header(text: String, spec: TransformationSpec) {
  ListHeader(
    modifier =
      Modifier.minimumVerticalContentPadding(
          ListHeaderDefaults.minimumTopListContentPadding,
          ListHeaderDefaults.minimumBottomListContentPadding,
        )
        .transformedHeight(this, spec),
    transformation = SurfaceTransformation(spec),
  ) {
    Text(text)
  }
}
