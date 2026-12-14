package io.github.raghavsatyadev.camerabutton.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import io.github.raghavsatyadev.camerabutton.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A GitHub release newer than the running app. */
data class AppUpdate(val version: String, val apkUrl: String)

/** Finds, downloads and hands over to the system installer the latest GitHub release APK. */
object SelfUpdater {
  private const val LATEST_RELEASE =
    "https://api.github.com/repos/raghavsatyadev/CameraButton/releases/latest"
  private const val APK_MIME = "application/vnd.android.package-archive"
  private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L
  private const val TIMEOUT_MS = 15_000
  private const val CHECKED_AT = "checked_at"
  private const val VERSION = "version"
  private const val APK_URL = "apk_url"

  /** Set once the user closes the prompt; it stays closed until the process restarts. */
  var dismissed = false

  /** GitHub is tried once per process, so an offline watch is not retried on every launch. */
  private var checkedThisSession = false

  /**
   * The newer release, or null when up to date, offline or dismissed. GitHub is asked at most once
   * per session and day; in between, the last successful answer is reused.
   */
  suspend fun findUpdate(context: Context): AppUpdate? {
    if (!BuildConfig.SELF_UPDATE_ENABLED || dismissed) return null
    return withContext(Dispatchers.IO) {
      runCatching {
          val prefs = context.getSharedPreferences("self_update", Context.MODE_PRIVATE)
          val now = System.currentTimeMillis()
          val stale = now - prefs.getLong(CHECKED_AT, 0) !in 0 until CHECK_INTERVAL_MS
          if (stale && !checkedThisSession) {
            checkedThisSession = true
            // A failed check keeps the previous answer.
            runCatching { fetchLatest() }
              .onSuccess { latest ->
                prefs.edit {
                  putLong(CHECKED_AT, now)
                  putString(VERSION, latest?.version)
                  putString(APK_URL, latest?.apkUrl)
                }
              }
          }
          val version = prefs.getString(VERSION, null)
          val apkUrl = prefs.getString(APK_URL, null)
          if (version != null && apkUrl != null && isNewer(version, BuildConfig.VERSION_NAME)) {
            AppUpdate(version, apkUrl)
          } else {
            null
          }
        }
        .getOrNull()
    }
  }

  /** Downloads the APK into the cache; throws if it cannot be fetched completely. */
  suspend fun download(context: Context, update: AppUpdate): File =
    withContext(Dispatchers.IO) {
      val directory = File(context.cacheDir, "updates").apply { mkdirs() }
      val partial = File(directory, "update.part")
      val apk = File(directory, "update.apk")
      val connection = open(update.apkUrl)
      try {
        check(connection.responseCode == HttpURLConnection.HTTP_OK)
        connection.inputStream.use { input ->
          partial.outputStream().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
              ensureActive()
              val count = input.read(buffer)
              if (count < 0) break
              output.write(buffer, 0, count)
            }
          }
        }
        val expected = connection.contentLengthLong
        check(expected < 0 || partial.length() == expected)
        check(partial.renameTo(apk))
      } finally {
        connection.disconnect()
      }
      apk
    }

  /** The system screen where the user allows this app to install APKs. */
  fun allowInstallsIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      Uri.parse("package:${context.packageName}"),
    )

  fun installIntent(context: Context, apk: File): Intent =
    Intent(Intent.ACTION_VIEW)
      .setDataAndType(
        FileProvider.getUriForFile(context, "${context.packageName}.updates", apk),
        APK_MIME,
      )
      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

  private fun fetchLatest(): AppUpdate? {
    val connection = open(LATEST_RELEASE)
    try {
      connection.setRequestProperty("Accept", "application/vnd.github+json")
      check(connection.responseCode == HttpURLConnection.HTTP_OK)
      val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
      val assets = release.getJSONArray("assets")
      val apk =
        (0 until assets.length())
          .map(assets::getJSONObject)
          .firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
      return AppUpdate(
        version = release.getString("tag_name").removePrefix("v"),
        apkUrl = apk.getString("browser_download_url"),
      )
    } finally {
      connection.disconnect()
    }
  }

  private fun open(url: String): HttpURLConnection {
    require(url.startsWith("https://"))
    return (URL(url).openConnection() as HttpURLConnection).apply {
      connectTimeout = TIMEOUT_MS
      readTimeout = TIMEOUT_MS
      setRequestProperty("User-Agent", "CameraButton")
    }
  }

  private fun isNewer(candidate: String, current: String): Boolean {
    val new = numbers(candidate)
    val old = numbers(current)
    for (i in 0 until maxOf(new.size, old.size)) {
      val order = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
      if (order != 0) return order > 0
    }
    return false
  }

  private fun numbers(version: String): List<Int> =
    version.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
}
