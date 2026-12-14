package io.github.raghavsatyadev.camerabutton

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.wear.remote.interactions.RemoteActivityHelper
import io.github.raghavsatyadev.camerabutton.bluetooth.HidRemote
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteService
import io.github.raghavsatyadev.camerabutton.data.AgentSettingsDrop
import io.github.raghavsatyadev.camerabutton.data.SettingsRepository
import io.github.raghavsatyadev.camerabutton.data.SettingsTransfer
import io.github.raghavsatyadev.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.diagnostics.DiagnosticsManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Owns the process-wide remote so a phone connection outlives any one activity. */
class CameraButtonApp : Application() {
  private val scope = MainScope()

  val settings by lazy { SettingsRepository(this) }
  val remote by lazy { HidRemote(this, settings, scope) }

  override fun onCreate() {
    super.onCreate()
    // Opt-in only, from Settings: nothing is captured or written until the user turns it on.
    DiagnosticsManager.initialize(
      DiagnosticsConfig(
        appName = "Camera Button",
        appVersion = BuildConfig.VERSION_NAME,
        githubRepo = "raghavsatyadev/CameraButton",
      ),
      AndroidDiagnosticsPlatform(
        context = this,
        customUrlOpener = { url ->
          val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
          try {
            RemoteActivityHelper(this).startRemoteActivity(intent)
            true
          } catch (_: Throwable) {
            try {
              startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
              true
            } catch (_: Throwable) {
              false
            }
          }
        },
      ),
      promptOnFirstRun = false,
    )
    val transfer = SettingsTransfer(settings)
    registerActivityLifecycleCallbacks(
      AgentSettingsDrop(this, scope, transfer::exportJson, transfer::importJson)
    )
    // Keep a foreground service up exactly while a phone is connected.
    scope.launch { remote.state.collect { RemoteService.sync(this@CameraButtonApp, it) } }
  }
}
