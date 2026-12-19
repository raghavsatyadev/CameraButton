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
    mavenLocal { content { includeGroup("com.github.raghavsatyadev.AppKit") } }
    maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\.raghavsatyadev.*") } }
  }
  versionCatalogs {
    create("appkit") { from("com.github.raghavsatyadev.AppKit:catalog:0.2.13") }
  }
}

rootProject.name = "CameraButton"

include(":wear", ":baselineprofile")
