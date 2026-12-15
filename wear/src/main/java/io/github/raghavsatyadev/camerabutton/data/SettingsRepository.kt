package io.github.raghavsatyadev.camerabutton.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.camerabutton.bluetooth.ShutterKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Primary shooting style chosen during onboarding; tunes default timer and wake behaviour. */
enum class ShootingStyle(val storageId: String) {
  QUICK_SOLO("quick_solo"),
  GROUP_TIMER("group_timer"),
  HANDS_FREE("hands_free");

  companion object {
    fun fromStorage(raw: String?): ShootingStyle =
      entries.firstOrNull { it.storageId == raw || it.name == raw } ?: QUICK_SOLO
  }
}

data class Settings(
  val shutterKey: ShutterKey = ShutterKey.VOLUME_UP,
  val timerSeconds: Int = 0,
  val keepScreenOn: Boolean = true,
  val lastHostAddress: String? = null,
  val themeMode: AppThemeMode = AppThemeMode.DARK,
  val onboardingCompleted: Boolean = false,
  val shootingStyle: ShootingStyle = ShootingStyle.QUICK_SOLO,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
  private val store = context.applicationContext.dataStore

  val settings: Flow<Settings> = store.data.map { it.toSettings() }

  suspend fun current(): Settings = settings.first()

  suspend fun setShutterKey(key: ShutterKey) = store.edit { it[SHUTTER_KEY] = key.name }

  suspend fun setTimerSeconds(seconds: Int) = store.edit { it[TIMER] = seconds }

  suspend fun setKeepScreenOn(on: Boolean) = store.edit { it[KEEP_SCREEN_ON] = on }

  suspend fun setThemeMode(mode: AppThemeMode) = store.edit { it[THEME_MODE] = mode.toStorage() }

  suspend fun setLastHost(address: String) = store.edit { it[LAST_HOST] = address }

  suspend fun completeOnboarding(
    style: ShootingStyle,
    timerSeconds: Int,
    shutterKey: ShutterKey,
    keepScreenOn: Boolean,
  ) =
    store.edit {
      it[ONBOARDING_COMPLETED] = true
      it[SHOOTING_STYLE] = style.storageId
      it[TIMER] = timerSeconds
      it[SHUTTER_KEY] = shutterKey.name
      it[KEEP_SCREEN_ON] = keepScreenOn
    }

  suspend fun setOnboardingCompleted(completed: Boolean) =
    store.edit { it[ONBOARDING_COMPLETED] = completed }

  /** Forgets the last phone if it was [address]. */
  suspend fun clearLastHost(address: String) =
    store.edit { if (it[LAST_HOST] == address) it.remove(LAST_HOST) }

  private fun Preferences.toSettings() =
    Settings(
      shutterKey = this[SHUTTER_KEY]?.let { name -> ShutterKey.entries.firstOrNull { it.name == name } }
        ?: ShutterKey.VOLUME_UP,
      timerSeconds = this[TIMER] ?: 0,
      keepScreenOn = this[KEEP_SCREEN_ON] ?: true,
      lastHostAddress = this[LAST_HOST],
      // A stored "SYSTEM" from older builds falls back to dark.
      themeMode = AppThemeMode.fromStorage(this[THEME_MODE]),
      onboardingCompleted = this[ONBOARDING_COMPLETED] ?: false,
      shootingStyle = ShootingStyle.fromStorage(this[SHOOTING_STYLE]),
    )

  companion object {
    /** Self-timer choices offered in settings and cycled by the timer button. */
    val TIMER_CHOICES = listOf(0, 3, 5, 10)

    private val SHUTTER_KEY = stringPreferencesKey("shutter_key")
    private val TIMER = intPreferencesKey("timer_seconds")
    private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    private val LAST_HOST = stringPreferencesKey("last_host")
    private val THEME_MODE = stringPreferencesKey("theme_mode")
    private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    private val SHOOTING_STYLE = stringPreferencesKey("shooting_style")
  }
}
