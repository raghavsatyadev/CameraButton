package io.github.raghavsatyadev.camerabutton.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.appkit.updater.android.AndroidGitHubUpdater
import io.github.raghavsatyadev.camerabutton.BuildConfig

/** Sideloaded builds update themselves from GitHub Releases. */
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates =
  AndroidGitHubUpdater(
    context = context,
    client =
      GitHubReleasesClient(
        owner = "raghavsatyadev",
        repo = "CameraButton",
        userAgent = "CameraButton",
      ),
    currentVersion = BuildConfig.VERSION_NAME,
    currentActivity = currentActivity,
  )
