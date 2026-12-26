plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.androidKotlinMultiplatformLibrary)
}

group = "ddd.kt"

kotlin {
  android {
    namespace = "ddd.translation"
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
      api(libs.ktor.client.core)
      implementation(libs.kotlinx.serialization.json)
    }
    commonTest.dependencies { implementation(libs.ktor.client.mock) }
  }
}
