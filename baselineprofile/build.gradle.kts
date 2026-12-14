plugins {
  alias(libs.plugins.android.test)
  alias(libs.plugins.baselineprofile)
}

kotlin { jvmToolchain(21) }

android {
  namespace = "io.github.raghavsatyadev.camerabutton.baselineprofile"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  defaultConfig {
    minSdk = 30
    targetSdk = 37
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  targetProjectPath = ":wear"

  // Mirror the app's flavors so variant matching works; Prod and Git have release variants.
  flavorDimensions += "isPlayStoreVersion"
  productFlavors {
    create("Prod") { dimension = "isPlayStoreVersion" }
    create("Git") { dimension = "isPlayStoreVersion" }
    create("Dev") { dimension = "isPlayStoreVersion" }
  }

  // Gradle Managed Device: a rootable AOSP phone image, which profile generation needs. A phone
  // image installs the watch app fine (adb ignores uses-feature) and runs the same Compose code, but
  // it has no Wear Bluetooth HID stack, so the app lands on its "Not supported" status screen.
  // Collect the full remote, devices and settings flows on a real watch (useConnectedDevices).
  testOptions {
    managedDevices {
      localDevices {
        create("pixel6Api34") {
          device = "Pixel 6"
          apiLevel = 34
          systemImageSource = "aosp"
        }
      }
    }
  }
}

baselineProfile {
  managedDevices += "pixel6Api34"
  useConnectedDevices = false
}

androidComponents {
  // `.debug` (Dev) has no release variant to profile.
  beforeVariants { variant -> if (variant.flavorName == "Dev") variant.enable = false }

  onVariants { v ->
    val artifactsLoader = v.artifacts.getBuiltArtifactsLoader()
    val targetAppIdProvider =
      v.testedApks.map { testedApk -> artifactsLoader.load(testedApk)?.applicationId ?: "" }
    v.instrumentationRunnerArguments.put("targetAppId", targetAppIdProvider)
  }
}

dependencies {
  implementation(libs.androidx.junit)
  implementation(libs.androidx.test.core)
  implementation(libs.androidx.uiautomator)
  implementation(libs.androidx.benchmark.macro.junit4)
  implementation(appkit.appkit.benchmark.support)
}
