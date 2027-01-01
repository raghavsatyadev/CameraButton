import java.util.Properties

plugins {
  alias(appkit.plugins.android.application)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.baselineprofile)
}

// Compose HotSwan hot reload is opt-in (-Photswan=true), matching sibling apps.
if (providers.gradleProperty("hotswan").orNull == "true") {
  apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}

val secretProps =
  Properties().apply {
    rootProject.file("secret.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
  }

// One APK per ABI. Off for app bundles (Play splits those itself); -PenableAbiSplits overrides.
val enableAbiSplits =
  providers
    .gradleProperty("enableAbiSplits")
    .map { it.toBoolean() }
    .orElse(gradle.startParameter.taskNames.none { it.contains("bundle", ignoreCase = true) })
    .get()

android {
  namespace = "io.github.raghavsatyadev.camerabutton"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    minSdk = 30
    targetSdk = 37
    versionCode = 14
    versionName = "2.0.12"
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
      vcsInfo { include = false }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  androidResources { localeFilters += listOf("en") }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
  packaging {
    resources {
      excludes +=
        listOf(
          "/META-INF/{AL2.0,LGPL2.1}",
          "DebugProbesKt.bin",
          "kotlin-tooling-metadata.json",
          "META-INF/native-image/**",
          "META-INF/third_party_licenses/**",
        )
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
  splits {
    abi {
      isEnable = enableAbiSplits
      reset()
      if (enableAbiSplits) {
        include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        isUniversalApk = false
      }
    }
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

kotlin {
  jvmToolchain(21)
  // HotSwan's debug interpreter can't run the indy typeSwitch that `when` on a sealed type emits
  // for JVM 21, which leaves DevDebug on a blank screen.
  compilerOptions { freeCompilerArgs.add("-Xwhen-expressions=inline") }
}

dependencies {
  implementation(platform(appkit.androidx.compose.bom))
  // Keep androidx Compose foundation on the same version as ui.
  implementation(appkit.androidx.compose.ui)
  implementation(appkit.androidx.compose.foundation)
  implementation(appkit.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.wear.compose.material3)
  implementation(libs.androidx.wear.compose.foundation)
  implementation(libs.androidx.wear.compose.navigation3)
  implementation(appkit.bundles.navigation)
  implementation(libs.androidx.wear.compose.ui.tooling)
  implementation(libs.androidx.wear.tooling.preview)
  implementation(appkit.androidx.activity.compose)
  implementation(appkit.lifecycle.viewmodel.compose)
  implementation(appkit.lifecycle.runtime.compose)
  implementation(appkit.lifecycle.viewmodel.navigation3)
  implementation(appkit.androidx.core.ktx)
  implementation(appkit.androidx.splashscreen)
  implementation(appkit.androidx.datastore.preferences)
  implementation(appkit.androidx.profileinstaller)
  implementation(appkit.appkit.diagnostics.core)
  implementation(appkit.bundles.appkit.energy)
  implementation(appkit.appkit.onboarding)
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
  testImplementation(appkit.junit)
  debugImplementation(appkit.androidx.compose.ui.tooling)
}
