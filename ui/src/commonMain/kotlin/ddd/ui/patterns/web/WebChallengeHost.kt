package ddd.ui.patterns.web

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ddd.platform.web.SessionWebViewPort
import ddd.ui.foundation.button.ExpressiveButton
import ddd.ui.foundation.button.ExpressiveFilledTonalButton
import ddd.ui.foundation.button.ExpressiveTextButton
import ddd.ui.resources.Res
import ddd.ui.resources.cancel
import ddd.ui.resources.challenge_verifying
import ddd.ui.resources.reload
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun WebChallengeHost(
    url: String,
    challengeKey: Any,
    verifying: Boolean,
    statusMessage: String,
    confirmLabel: String,
    prepare: suspend (SessionWebViewPort) -> Unit,
    syncUserAgent: suspend (SessionWebViewPort) -> Unit,
    confirm: suspend (SessionWebViewPort) -> Unit,
    cancel: suspend () -> Unit,
    modifier: Modifier = Modifier,
) {
  val adapter = rememberSessionWebViewAdapter(initialUrl = url)
  val scope = rememberCoroutineScope()

  LaunchedEffect(challengeKey) { prepare(adapter.port) }

  LaunchedEffect(adapter.port.lastLoadedUrl) { syncUserAgent(adapter.port) }

  Surface(
      modifier = modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ExpressiveFilledTonalButton(onClick = { adapter.port.loadUrl(url) }) {
          Text(stringResource(Res.string.reload))
        }
        ExpressiveTextButton(onClick = { scope.launch { cancel() } }) {
          Text(stringResource(Res.string.cancel))
        }
        ExpressiveButton(
            enabled = !verifying,
            onClick = { scope.launch { confirm(adapter.port) } },
        ) {
          Text(
              if (verifying) {
                stringResource(Res.string.challenge_verifying)
              } else {
                confirmLabel
              }
          )
        }
      }

      Text(
          text = statusMessage,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(horizontal = 12.dp),
      )

      SessionWebView(
          adapter = adapter,
          modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = 12.dp),
      )
    }
  }
}
