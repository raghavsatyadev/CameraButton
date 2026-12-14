// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(appkit.plugins.android.application) apply false
  alias(appkit.plugins.android.test) apply false
  alias(appkit.plugins.baselineprofile) apply false
  alias(appkit.plugins.compose.compiler) apply false
  alias(appkit.plugins.hotswan.compiler) apply false
}
