rootProject.name = "ddd-kt"

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven("https://jitpack.io") { content { includeGroup("com.github.zacharee") } }
  }
}

include(":ui", ":platform", ":translation")

apply(from = "gradle/security-updates.settings.gradle.kts")
