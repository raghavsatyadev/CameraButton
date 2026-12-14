pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    mavenLocal { content { includeGroup("com.github.raghavsatyadev.LocalDiagnostics") } }
    maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\.raghavsatyadev.*") } }
  }
}

rootProject.name = "CameraButton"

include(":wear", ":baselineprofile")
