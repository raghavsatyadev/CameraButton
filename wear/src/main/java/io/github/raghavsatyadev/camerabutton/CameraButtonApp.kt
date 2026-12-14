package io.github.raghavsatyadev.camerabutton

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.wear.remote.interactions.RemoteActivityHelper
import io.github.raghavsatyadev.appkit.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.settings.AgentSettingsDrop
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.camerabutton.bluetooth.HidRemote
import io.github.raghavsatyadev.camerabutton.bluetooth.RemoteService
import io.github.raghavsatyadev.camerabutton.data.SettingsRepository
import io.github.raghavsatyadev.camerabutton.data.SettingsTransfer
import io.github.raghavsatyadev.camerabutton.update.createAppUpdates
import java.lang.ref.WeakReference
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Owns the process-wide remote so a phone connection outlives any one activity. */
class CameraButtonApp : Application() {
  private val scope = MainScope()

  val settings by lazy { SettingsRepository(this) }
  val remote by lazy { HidRemote(this, settings, scope) }

  /** GitHub self-update in Dev and Git builds; a no-op in the Play (Prod) build. */
  val updates: AppUpdates by lazy { createAppUpdates(this) { resumed.get() } }

  private var resumed = WeakReference<Activity>(null)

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
    AgentSettingsDrop(this, scope, transfer::exportJson, transfer::importJson).register(this)
    registerActivityLifecycleCallbacks(ResumedActivityTracker())
    // Keep a foreground service up exactly while a phone is connected.
    scope.launch { remote.state.collect { RemoteService.sync(this@CameraButtonApp, it) } }
  }

  /** Remembers the activity in front, so the updater can open the installer from it. */
  private inner class ResumedActivityTracker : ActivityLifecycleCallbacks {
    override fun onActivityResumed(activity: Activity) {
      resumed = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
      if (resumed.get() === activity) resumed = WeakReference(null)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {}

    override fun onActivityStopped(activity: Activity) {}

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {}
  }
}
