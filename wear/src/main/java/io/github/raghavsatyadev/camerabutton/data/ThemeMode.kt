package io.github.raghavsatyadev.camerabutton.data

/** The app's colours: follow the watch, or always light or dark. */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK;

  fun isDark(systemDark: Boolean): Boolean =
    when (this) {
      SYSTEM -> systemDark
      LIGHT -> false
      DARK -> true
    }
}
