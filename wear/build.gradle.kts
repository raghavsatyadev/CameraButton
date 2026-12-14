import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.hotswan.compiler)
  alias(libs.plugins.baselineprofile)
}

val secretProps =
  Properties().apply {
    rootProject.file("secret.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
  }

android {
  namespace = "io.github.raghavsatyadev.camerabutton"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    minSdk = 30
    targetSdk = 37
    versionCode = 5
    versionName = "2.0.3"
  }

  flavorDimensions += "isPlayStoreVersion"
  productFlavors {
    create("Prod") {
      dimension = "isPlayStoreVersion"
      applicationId = "io.github.raghavsatyadev.camerabutton"
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
    }
    // The GitHub Releases APK: Prod's identity, plus the in-app updater.
    create("Git") {
      dimension = "isPlayStoreVersion"
      applicationId = "io.github.raghavsatyadev.camerabutton"
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
    create("Dev") {
      dimension = "isPlayStoreVersion"
      applicationId = "io.github.raghavsatyadev.camerabutton.debug"
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
  }

  signingConfigs {
    create("release") {
      secretProps.getProperty("storeFile")?.let { storeFile = rootProject.file("wear/$it") }
      storePassword = secretProps.getProperty("storePassword")
      keyAlias = secretProps.getProperty("keyAlias")
      keyPassword = secretProps.getProperty("keyPassword")
    }
  }

  buildTypes {
    release {
      signingConfig = signingConfigs.getByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }
  buildFeatures {
    buildConfig = true
    compose = true
  }
}

androidComponents {
  beforeVariants { variant ->
    // Dev is debug only; Prod and Git cover release plus the profile-generation clones of it.
    if ((variant.flavorName == "Dev") != (variant.buildType == "debug")) {
      variant.enable = false
    }
  }
}

baselineProfile {
  // Generated on demand (see .github/workflows/baseline-profile.yml), then committed.
  automaticGenerationDuringBuild = false
  saveInSrc = true
  mergeIntoMain = true
  dexLayoutOptimization = true
}

kotlin { jvmToolchain(21) }

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.wear.compose.material3)
  implementation(libs.androidx.wear.compose.foundation)
  implementation(libs.androidx.wear.compose.navigation3)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.wear.compose.ui.tooling)
  implementation(libs.androidx.wear.tooling.preview)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.service)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.profileinstaller)
  implementation(appkit.appkit.diagnostics.core)
  implementation(appkit.appkit.theme.reveal)
  implementation(appkit.appkit.ui.motion)
  implementation(appkit.appkit.updater.core)
  implementation(appkit.appkit.settings.transfer)
  // GitHub APK installer: Dev (debug-only) and Git (release-only) flavors, never Prod (Play
  // policy). Flavor-level so the baseline-profile clones of GitRelease get it too.
  "DevImplementation"(appkit.appkit.updater.android.installer)
  "GitImplementation"(appkit.appkit.updater.android.installer)
  implementation(libs.androidx.wear.remote.interactions)
  "baselineProfile"(project(":baselineprofile"))
  testImplementation(libs.junit)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
