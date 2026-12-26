package ddd.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ddd.ui.app.feedback.AppFeedbackHost

sealed interface Initialization {
  data object Loading : Initialization

  data object Ready : Initialization

  data class Error(val message: String) : Initialization
}

@Composable
fun AppContent(
    initialization: Initialization = Initialization.Ready,
    overlay: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
  Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
      contentColor = MaterialTheme.colorScheme.onBackground,
  ) {
    when (initialization) {
      Initialization.Ready ->
          AppFeedbackHost {
            Box(Modifier.fillMaxSize()) {
              content()
              overlay()
            }
          }
      else ->
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (initialization is Initialization.Error) Text(initialization.message)
            else CircularProgressIndicator()
          }
    }
  }
}
