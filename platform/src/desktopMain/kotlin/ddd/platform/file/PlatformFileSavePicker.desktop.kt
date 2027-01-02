package ddd.platform.file

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.launch

@Composable
actual fun rememberPlatformFileSavePicker(
    mimeType: String,
    onFilePicked: (String?) -> Unit,
): (String) -> Unit {
  val latestCallback = rememberUpdatedState(onFilePicked)
  val scope = rememberCoroutineScope()
  return remember(scope, mimeType) {
    { suggestedFileName ->
      scope.launch {
        val dotIndex = suggestedFileName.lastIndexOf('.')
        val suggestedName =
            if (dotIndex > 0) suggestedFileName.substring(0, dotIndex) else suggestedFileName
        val extension =
            if (dotIndex > 0 && dotIndex < suggestedFileName.lastIndex) {
              suggestedFileName.substring(dotIndex + 1)
            } else {
              null
            }
        val selectedPath =
            runCatching {
                  FileKit.openFileSaver(suggestedName = suggestedName, defaultExtension = extension)
                }
                .getOrNull()
                ?.path
        latestCallback.value(selectedPath)
      }
    }
  }
}
