// Plugin classpaths (including SymbolCraft and AGP) are resolved before project plugins run.
gradle.beforeProject {
  fun ConfigurationContainer.applySecurityUpdates() {
    configureEach {
      resolutionStrategy.eachDependency {
        val version = requested.version.orEmpty()
        val patched =
            when (requested.group) {
              "io.netty" -> if (version.startsWith("4.1.")) "4.1.137.Final" else null
              "io.ktor" -> if (version == "2.3.12") "2.3.13" else null
              "org.bouncycastle" ->
                  if (requested.name.endsWith("-jdk18on") || requested.name.endsWith("-jdk15to18"))
                      "1.86"
                  else null
              else ->
                  when ("${requested.group}:${requested.name}") {
                    "com.google.guava:guava" ->
                        if (version.endsWith("-android")) "33.7.2-android" else "33.7.2-jre"
                    "junit:junit" -> "4.13.2"
                    "org.apache.commons:commons-compress" -> "1.27.1"
                    "org.apache.commons:commons-lang3" -> "3.18.0"
                    "org.apache.httpcomponents.client5:httpclient5" -> "5.6.4"
                    "org.apache.httpcomponents.core5:httpcore5-h2",
                    "org.apache.httpcomponents.core5:httpcore5" ->
                        if (version == "5.4") "5.4.3" else null
                    "org.apache.httpcomponents:httpclient" -> "4.5.14"
                    "org.bitbucket.b_c:jose4j" -> "0.9.6"
                    "org.codehaus.plexus:plexus-utils" -> "3.6.1"
                    "org.jdom:jdom2" -> "2.0.6.1"
                    else -> null
                  }
            }
        // Leave newer upstream versions and managed (versionless) requests alone.
        if (patched != null && version.isNotEmpty()) {
          fun numericParts(value: String) =
              value.substringBefore("-").removeSuffix(".Final").split(".").map {
                it.toIntOrNull() ?: 0
              }
          val current = numericParts(version)
          val minimum = numericParts(patched)
          val firstDifference =
              minimum.indices.firstOrNull { current.getOrElse(it) { 0 } != minimum[it] }
          if (
              firstDifference != null &&
                  current.getOrElse(firstDifference) { 0 } < minimum[firstDifference]
          ) {
            useVersion(patched)
            because("Apply security fixes to transitive dependencies")
          }
        }
      }
    }
  }
  buildscript.configurations.applySecurityUpdates()
  configurations.applySecurityUpdates()
}
