plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.androidKotlinMultiplatformLibrary)
  alias(libs.plugins.composeCompiler)
  alias(libs.plugins.composeMultiplatform)
  alias(libs.plugins.symbolCraft)
}

group = "ddd.kt"

kotlin {
  android {
    namespace = "ddd.ui"
    androidResources { enable = true }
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
    commonMain {
      kotlin.srcDir(layout.buildDirectory.dir("generated/symbols"))
      dependencies {
        api(libs.compose.material3)
        api(project(":platform"))
        api(libs.compose.foundation)
        implementation("org.jetbrains.compose.components:components-resources:1.11.1")
        implementation(libs.koin.compose)
        implementation("dev.zwander:materialyou:0.4.0")
        api("dev.nucleusframework:composewebview:1.0.1")
        implementation(libs.kotlinx.coroutines.core)
      }
    }
  }
}

symbolCraft {
  packageName.set("ddd.ui.generated.symbols")
  outputDirectory.set(layout.buildDirectory.dir("generated/symbols").get().asFile.absolutePath)
  generatePreview.set(false)
  cacheEnabled.set(true)
  naming { pascalCase() }
  materialSymbols(
      "keyboard_arrow_right",
      "expand_more",
      "restart_alt",
      "code",
      "receipt_long",
      "add",
      "close",
      "info",
      "search",
      "vertical_align_top",
      "arrow_upward_alt",
      "arrow_downward_alt",
      "vertical_align_bottom",
      "attribution",
      "output_circle",
  ) {
    style(
        weight = 400,
        variant = io.github.kingsword09.symbolcraft.model.SymbolVariant.OUTLINED,
        fill = io.github.kingsword09.symbolcraft.model.SymbolFill.UNFILLED,
    )
  }
}

tasks.configureEach { if (name.startsWith("compile")) dependsOn("generateSymbolCraftIcons") }

compose.resources { packageOfResClass = "ddd.ui.resources" }
