package io.github.raghavsatyadev.camerabutton.data

import io.github.raghavsatyadev.appkit.settings.SettingsImportResult
import io.github.raghavsatyadev.appkit.settings.SettingsTransferEnvelope
import io.github.raghavsatyadev.appkit.settings.jsonFields
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.camerabutton.bluetooth.ShutterKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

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
    val document =
      ENVELOPE.wrap(
        mapOf(
          "shutterKey" to JsonPrimitive(s.shutterKey.name),
          "timerSeconds" to JsonPrimitive(s.timerSeconds),
          "keepScreenOn" to JsonPrimitive(s.keepScreenOn),
          "themeMode" to JsonPrimitive(s.themeMode.toStorage()),
          "lastHostAddress" to (s.lastHostAddress?.let(::JsonPrimitive) ?: JsonNull),
        )
      )
    return PRETTY.encodeToString(JsonObject.serializer(), document)
  }

  /** Applies [text] and returns the result document as JSON. */
  suspend fun importJson(text: String): String {
    val root =
      try {
        Json.parseToJsonElement(text).jsonObject
      } catch (e: Exception) {
        return SettingsImportResult.failure("Not a valid settings file: ${e.message}").toJson()
      }
    ENVELOPE.checkApp(root)?.let { error ->
      return SettingsImportResult.failure(error).toJson()
    }
    // Field savers are plain lambdas; the DataStore writes run afterwards, in order.
    val writes = mutableListOf<suspend () -> Unit>()
    val fields = jsonFields {
      string("shutterKey", oneOf = ShutterKey.entries.map { it.name }) { name ->
        writes += { repository.setShutterKey(ShutterKey.valueOf(name)) }
      }
      custom(
        "timerSeconds",
        expected = "one of ${SettingsRepository.TIMER_CHOICES}",
        parse = { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.intOrNull },
        validate = {
          if (it in SettingsRepository.TIMER_CHOICES) null
          else "must be one of ${SettingsRepository.TIMER_CHOICES}"
        },
      ) { seconds ->
        writes += { repository.setTimerSeconds(seconds) }
      }
      boolean("keepScreenOn") { on -> writes += { repository.setKeepScreenOn(on) } }
      string("themeMode", oneOf = AppThemeMode.entries.map { it.toStorage() }) { name ->
        writes += { repository.setThemeMode(AppThemeMode.fromStorage(name)) }
      }
      custom(
        "lastHostAddress",
        expected = "null or a Bluetooth address like AA:BB:CC:DD:EE:FF",
        parse = {
          when {
            it is JsonNull -> CLEAR_HOST
            it is JsonPrimitive && it.isString && MAC.matches(it.content) -> it.content.uppercase()
            else -> null
          }
        },
      ) { address ->
        writes += {
          if (address != CLEAR_HOST) repository.setLastHost(address)
          else repository.current().lastHostAddress?.let { repository.clearLastHost(it) }
        }
      }
    }
    val result = SettingsImportResult.Builder()
    fields.applyPatch(ENVELOPE.body(root), result)
    writes.forEach { it() }
    return result.build().toJson()
  }

  private companion object {
    val ENVELOPE =
      SettingsTransferEnvelope(
        appId = "camerabutton",
        schemaUrl =
          "https://raw.githubusercontent.com/raghavsatyadev/CameraButton/master/docs/" +
            "settings.schema.json",
      )
    val PRETTY = Json { prettyPrint = true }
    /** Stands for a JSON `null` host: forget the last phone. */
    const val CLEAR_HOST = ""
    val MAC = Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$")
  }
}
