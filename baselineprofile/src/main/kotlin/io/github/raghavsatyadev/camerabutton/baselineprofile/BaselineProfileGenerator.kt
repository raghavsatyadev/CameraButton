package io.github.raghavsatyadev.camerabutton.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Collects the baseline and startup profiles. The app's screens depend on Bluetooth state, so each
 * journey checks that its entry point is on screen and skips itself otherwise. On a phone-image
 * managed device only the status screen exists; run on a real watch to cover the rest.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {
  @get:Rule val rule = BaselineProfileRule()

  /** Cold start plus the stem-button entry, both folded into the startup profile (dex layout). */
  @Test
  fun generateStartupProfile() =
    rule.collect(
      packageName = benchmarkTargetPackageName(),
      includeInStartupProfile = true,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      grantRuntimePermissions()
      coldStart()
      pressStemButton()
    }

  @Test
  fun generateBaselineProfile() =
    rule.collect(
      packageName = benchmarkTargetPackageName(),
      includeInStartupProfile = false,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      grantRuntimePermissions()
      coldStart()
      remoteJourney()
      devicesJourney()
      settingsJourney()
      statusJourney()
    }

  /** Main screen: the self-timer button cycles through its choices, then the shutter is pressed. */
  private fun MacrobenchmarkScope.remoteJourney() {
    if (!hasLabel("Take photo")) return
    repeat(2) { clickLabel("Timer") }
    clickLabel("Take photo")
  }

  /** Detail screen: the phones list behind the status chip, then swipe back. */
  private fun MacrobenchmarkScope.devicesJourney() {
    if (!hasLabel("Take photo")) return
    if (!clickLabel("Connect")) return
    scrollList()
    swipeBack()
  }

  /** Settings: shutter key, self-timer, theme, scrolled through, then swipe back. */
  private fun MacrobenchmarkScope.settingsJourney() {
    if (!hasLabel("Take photo")) return
    if (!clickLabel("Settings")) return
    scrollList()
    clickLabel("Self-timer")
    swipeBack()
  }

  /** Blocking screens (permission, Bluetooth off, busy, not supported) when they are the screen. */
  private fun MacrobenchmarkScope.statusJourney() {
    if (hasLabel("Take photo")) return
    scrollList()
    clickLabel("Retry")
  }
}
