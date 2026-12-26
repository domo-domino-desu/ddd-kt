package ddd.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import dev.zwander.compose.rememberThemeInfo

/** Can wrap desktop decorations without drawing a window surface. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppEnvironment(forceDarkMode: Boolean?, content: @Composable () -> Unit) {
  val colors = rememberThemeInfo(isDarkMode = forceDarkMode ?: isSystemInDarkTheme()).colors
  MaterialExpressiveTheme(colorScheme = colors, content = content)
}
