plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.androidKotlinMultiplatformLibrary)
  alias(libs.plugins.composeCompiler)
  alias(libs.plugins.composeMultiplatform)
}

group = "ddd.kt"

kotlin {
  android {
    namespace = "ddd.platform"
    compileSdk = providers.gradleProperty("ANDROID_COMPILE_SDK").get().toInt()
    withHostTest {}
    minSdk = providers.gradleProperty("ANDROID_MIN_SDK").get().toInt()
  }
  jvm("desktop")
  sourceSets {
    commonTest.dependencies {
      implementation(kotlin("test"))
      implementation(libs.kotlinx.coroutines.test)
    }
    commonMain.dependencies {
      api(libs.compose.runtime)
      implementation(libs.filekit.core)
      implementation(libs.filekit.dialogs)
      implementation(libs.kotlinx.coroutines.core)
    }
    androidMain.dependencies {
      implementation(libs.androidx.activity.compose)
      implementation(libs.documentfile)
    }
  }
}
