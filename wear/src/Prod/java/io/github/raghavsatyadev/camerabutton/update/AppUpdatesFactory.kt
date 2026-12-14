package io.github.raghavsatyadev.camerabutton.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.NoOpAppUpdates
import io.github.raghavsatyadev.camerabutton.BuildConfig

/** Google Play updates the Play build; it never installs APKs itself. */
@Suppress("UNUSED_PARAMETER")
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates =
  NoOpAppUpdates(BuildConfig.VERSION_NAME)
