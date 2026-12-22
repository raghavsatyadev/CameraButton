package io.github.raghavsatyadev.camerabutton.baselineprofile

import android.view.KeyEvent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import io.github.raghavsatyadev.appkit.benchmark.BenchmarkEnvironment
import io.github.raghavsatyadev.appkit.benchmark.shell
import io.github.raghavsatyadev.appkit.benchmark.startAndWait

internal const val TARGET_APP_ID = "io.github.raghavsatyadev.camerabutton"

private const val UI_WAIT_MS = 5_000L
private const val SHORT_WAIT_MS = 2_000L

/** Every first screen the app can land on, depending on Bluetooth state. */
private val FIRST_SCREEN_TEXTS =
  listOf(
    "Take photo", // remote
    "Connect", // remote, no phone yet
    "Allow Bluetooth",
    "Bluetooth is off",
    "Remote in use",
    "Not supported",
  )

/** The app under test; the Gradle module passes the real id of the built variant. */
internal fun benchmarkTargetPackageName(): String =
  BenchmarkEnvironment.targetPackage(TARGET_APP_ID).ifBlank { TARGET_APP_ID }

/**
 * Lets the app reach its remote screen where it can. Nothing here fakes app state: on a watch with
 * a Bluetooth HID stack the grants are what the user would tap "Allow" for.
 */
internal fun MacrobenchmarkScope.grantRuntimePermissions() {
  listOf(
      "android.permission.BLUETOOTH_CONNECT",
      "android.permission.BLUETOOTH_ADVERTISE",
      "android.permission.POST_NOTIFICATIONS",
    )
    // Lenient on purpose: a watch without a HID stack has nothing to grant (AppKit's
    // grantPermissions would throw).
    .forEach { shell("pm grant $packageName $it") }
}

/** Cold start from the launcher icon, then wait until some first screen is drawn. */
internal fun MacrobenchmarkScope.coldStart() {
  pressHome()
  startAndWait()
  clickLabel("Skip") // the first-run guide, on a fresh install
  waitForFirstScreen()
}

/**
 * The manifest has a single LAUNCHER entry. The only other input path is the programmable stem
 * button, which fires the shutter; there are no deep links, share targets, widgets or tiles.
 */
internal fun MacrobenchmarkScope.pressStemButton() {
  device.pressKeyCode(KeyEvent.KEYCODE_STEM_1)
  device.waitForIdle()
}

internal fun MacrobenchmarkScope.waitForFirstScreen(): Boolean {
  val deadline = System.currentTimeMillis() + UI_WAIT_MS
  while (System.currentTimeMillis() < deadline) {
    if (FIRST_SCREEN_TEXTS.any { hasLabel(it) }) return true
    device.waitForIdle(250)
  }
  return false
}

/** True when [label] is on screen as text or as a content description (icon buttons). */
internal fun MacrobenchmarkScope.hasLabel(label: String): Boolean =
  device.hasObject(By.textContains(label)) || device.hasObject(By.descContains(label))

/** Taps the first match; every screen is optional because the app's state depends on the device. */
internal fun MacrobenchmarkScope.clickLabel(
  label: String,
  timeoutMs: Long = SHORT_WAIT_MS,
): Boolean {
  val selector =
    when {
      device.wait(Until.hasObject(By.descContains(label)), timeoutMs) -> By.descContains(label)
      device.wait(Until.hasObject(By.textContains(label)), timeoutMs) -> By.textContains(label)
      else -> return false
    }
  val clicked = onFresh(selector) { it.click() }
  device.waitForIdle()
  return clicked
}

/** Wear swipe-to-dismiss, the way a user leaves a sub-screen. */
internal fun MacrobenchmarkScope.swipeBack() {
  val y = device.displayHeight / 2
  device.swipe(device.displayWidth / 20, y, device.displayWidth * 9 / 10, y, 12)
  device.waitForIdle()
}

internal fun MacrobenchmarkScope.scrollList() {
  if (!device.wait(Until.hasObject(By.scrollable(true)), SHORT_WAIT_MS)) return
  listOf(Direction.DOWN, Direction.UP).forEach { direction ->
    onFresh(By.scrollable(true)) {
      it.setGestureMargin(device.displayWidth / 5)
      it.fling(direction)
    }
    device.waitForIdle()
  }
}

/**
 * Finds the object afresh for every try: a recomposition or screen transition between the find and
 * the use leaves a held UiObject2 stale. False when nothing matches.
 */
private fun MacrobenchmarkScope.onFresh(
  selector: BySelector,
  action: (UiObject2) -> Unit,
): Boolean {
  repeat(3) {
    val target = device.findObject(selector) ?: return false
    try {
      action(target)
      return true
    } catch (_: StaleObjectException) {
      device.waitForIdle()
    }
  }
  return false
}
