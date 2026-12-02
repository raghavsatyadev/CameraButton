package io.github.raghavsatyadev.camerabutton.data

import io.github.raghavsatyadev.camerabutton.bluetooth.ShutterKey
import org.json.JSONArray
import org.json.JSONObject

/**
 * Every user setting as one JSON document, so an AI agent can read or set all of them at once. The
 * format is published as `docs/settings.schema.json`; see `docs/agent-settings.md`.
 *
 * Import applies only the fields present and checks each one: a bad field is reported and skipped,
 * the rest still apply. Unknown keys are reported as ignored.
 */
class SettingsTransfer(private val repository: SettingsRepository) {

  suspend fun exportJson(): String {
    val s = repository.current()
    return JSONObject()
      .put("\$schema", SCHEMA_URL)
      .put("schemaVersion", SCHEMA_VERSION)
      .put("app", APP_ID)
      .put("shutterKey", s.shutterKey.name)
      .put("timerSeconds", s.timerSeconds)
      .put("keepScreenOn", s.keepScreenOn)
      .put("lastHostAddress", s.lastHostAddress ?: JSONObject.NULL)
      .toString(2)
  }

  /** Applies [text] and returns the result document as JSON. */
  suspend fun importJson(text: String): String {
    val applied = mutableListOf<String>()
    val errors = mutableListOf<String>()
    val root =
      try {
        JSONObject(text)
      } catch (e: Exception) {
        return result(listOf(), listOf(), listOf("Not a valid settings file: ${e.message}"))
      }
    val ignored = root.keys().asSequence().filter { it !in KNOWN_KEYS }.toList()
    val app = root.optString("app", APP_ID)
    if (app != APP_ID) return result(listOf(), ignored, listOf("This file is for \"$app\""))

    if (root.has("shutterKey")) {
      val name = root.optString("shutterKey")
      val key = ShutterKey.entries.firstOrNull { it.name == name }
      if (key == null) errors += "shutterKey: must be one of ${ShutterKey.entries.map { it.name }}"
      else repository.setShutterKey(key).also { applied += "shutterKey" }
    }
    if (root.has("timerSeconds")) {
      val seconds = root.opt("timerSeconds") as? Int
      if (seconds == null || seconds !in SettingsRepository.TIMER_CHOICES)
        errors += "timerSeconds: must be one of ${SettingsRepository.TIMER_CHOICES}"
      else repository.setTimerSeconds(seconds).also { applied += "timerSeconds" }
    }
    if (root.has("keepScreenOn")) {
      val on = root.opt("keepScreenOn") as? Boolean
      if (on == null) errors += "keepScreenOn: must be true or false"
      else repository.setKeepScreenOn(on).also { applied += "keepScreenOn" }
    }
    if (root.has("lastHostAddress")) {
      val address = root.opt("lastHostAddress")
      if (address == JSONObject.NULL) {
        repository.current().lastHostAddress?.let { repository.clearLastHost(it) }
        applied += "lastHostAddress"
      } else if (address is String && MAC.matches(address)) {
        repository.setLastHost(address.uppercase())
        applied += "lastHostAddress"
      } else {
        errors += "lastHostAddress: must be null or a Bluetooth address like AA:BB:CC:DD:EE:FF"
      }
    }
    return result(applied, ignored, errors)
  }

  private fun result(applied: List<String>, ignored: List<String>, errors: List<String>) =
    JSONObject()
      .put("ok", errors.isEmpty())
      .put("applied", JSONArray(applied))
      .put("ignored", JSONArray(ignored))
      .put("errors", JSONArray(errors))
      .toString(2)

  private companion object {
    const val SCHEMA_VERSION = 1
    const val APP_ID = "camerabutton"
    const val SCHEMA_URL =
      "https://raw.githubusercontent.com/raghavsatyadev/CameraButton/master/docs/settings.schema.json"
    val KNOWN_KEYS =
      setOf(
        "\$schema",
        "schemaVersion",
        "app",
        "shutterKey",
        "timerSeconds",
        "keepScreenOn",
        "lastHostAddress",
      )
    val MAC = Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$")
  }
}
