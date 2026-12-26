# ddd-kt

Shared Kotlin Multiplatform libraries for Android and desktop JVM.

| Module | Scope |
| --- | --- |
| `ui` | Material 3 Expressive controls, forms, search, pagination, settings, About and adaptive navigation |
| `platform` | File pickers, checked relative paths, text export, image progress and WebView session contracts |
| `translation` | Ktor clients, provider selection, fallback and request models |

## Build

Use JDK 21 and Android SDK platform 37.0 with build tools 37.0.0.
Set `ANDROID_HOME` or configure `sdk.dir` in a local `local.properties`.

```sh
./gradlew :ui:generateSymbolCraftIcons desktopTest compileAndroidMain
```

The build generates the symbols used by this library. Applications retain their own SymbolCraft configurations.

## Local consumption

Add the composite build to the application's `settings.gradle.kts`.

```kotlin
includeBuild(providers.gradleProperty("dddKtPath").orElse("../ddd-kt").get()) {
  dependencySubstitution {
    listOf("platform", "ui", "translation").forEach { name ->
      substitute(module("ddd.kt:$name")).using(project(":$name"))
    }
  }
}
```

Use `implementation("ddd.kt:ui")`, `implementation("ddd.kt:platform")` or
`implementation("ddd.kt:translation")` in commonMain. CI checks out a pinned Git revision
and sets `ORG_GRADLE_PROJECT_dddKtPath` to its absolute path. Concurrent builds should
use separate checkouts to avoid writing the same generated sources and jars.

## UI structure

Under `ui/src/commonMain/kotlin/ddd/ui`, use the lowest layer that owns the whole behavior.

- `foundation` contains controls, visual primitives and accessibility helpers.
- `components` combines controls into fields, loading indicators and settings rows.
- `patterns` owns complete interactions such as filter panels and page navigation.
- `screens` assembles full page content with application-specific slots.
- `app` provides the window environment, feedback and tab navigation.

Applications own their routes, credentials, persisted drafts and site-specific state.
