package ddd.platform.file

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.launch

@Composable
actual fun rememberPlatformDirectoryPicker(onDirectoryPicked: (String?) -> Unit): () -> Unit {
  val latestCallback = rememberUpdatedState(onDirectoryPicked)
  val scope = rememberCoroutineScope()
  return remember(scope) {
    {
      scope.launch {
        val selectedPath =
            runCatching {
                  FileKit.openDirectoryPicker(
                      dialogSettings = FileKitDialogSettings(title = "Choose save path")
                  )
                }
                .getOrNull()
                ?.path
        latestCallback.value(selectedPath)
      }
    }
  }
}
