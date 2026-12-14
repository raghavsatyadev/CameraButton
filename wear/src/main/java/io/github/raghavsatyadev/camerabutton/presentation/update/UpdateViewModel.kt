package io.github.raghavsatyadev.camerabutton.presentation.update

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.raghavsatyadev.camerabutton.update.AppUpdate
import io.github.raghavsatyadev.camerabutton.update.SelfUpdater
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class UpdatePhase {
  AVAILABLE,
  DOWNLOADING,
  FAILED,
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {
  var update by mutableStateOf<AppUpdate?>(null)
    private set

  var phase by mutableStateOf(UpdatePhase.AVAILABLE)
    private set

  /** The downloaded APK, waiting for the UI to open the installer. */
  var apk by mutableStateOf<File?>(null)
    private set

  private var downloadJob: Job? = null

  init {
    viewModelScope.launch { update = SelfUpdater.findUpdate(getApplication()) }
  }

  fun download() {
    val target = update ?: return
    if (phase == UpdatePhase.DOWNLOADING) return
    phase = UpdatePhase.DOWNLOADING
    downloadJob =
      viewModelScope.launch {
        try {
          apk = SelfUpdater.download(getApplication(), target)
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          phase = UpdatePhase.FAILED
        }
      }
  }

  fun installFailed() {
    apk = null
    phase = UpdatePhase.FAILED
  }

  fun dismiss() {
    downloadJob?.cancel()
    SelfUpdater.dismissed = true
    apk = null
    update = null
  }
}
