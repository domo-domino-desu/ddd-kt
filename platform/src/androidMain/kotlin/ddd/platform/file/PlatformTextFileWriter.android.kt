package ddd.platform.file

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun rememberPlatformTextFileWriter():
    suspend (PlatformTextFileWriteRequest) -> PlatformTextFileWriteResult {
  val context = LocalContext.current
  return remember(context) { { request -> writeTextFile(request, context) } }
}

private suspend fun writeTextFile(
    request: PlatformTextFileWriteRequest,
    context: Context,
): PlatformTextFileWriteResult =
    withContext(Dispatchers.IO) {
      when (val destination = request.destination) {
        is PlatformTextFileDestination.Directory ->
            writeTextFileIntoDirectory(request, destination, context)

        is PlatformTextFileDestination.File ->
            writeTextFileToDocumentUri(request, destination.path, context)
      }
    }

private suspend fun writeTextFileIntoDirectory(
    request: PlatformTextFileWriteRequest,
    destination: PlatformTextFileDestination.Directory,
    context: Context,
): PlatformTextFileWriteResult {
  if (!hasSafeRelativePath(destination.relativeDirectories, request.fileName)) {
    return PlatformTextFileWriteResult.Failure("Unsafe relative path")
  }
  val configured = destination.path.trim()
  if (configured.isBlank() && destination.defaultFolderName.isNotBlank()) {
    return when (
        val result =
            writeDownloadAndroid(
                PlatformDownloadWriteRequest(
                    configuredDirectoryPath = "",
                    defaultFolderName = destination.defaultFolderName,
                    relativeDirectories = destination.relativeDirectories,
                    fileName = request.fileName,
                    mimeType = "text/plain",
                    bytes = request.content.toByteArray(Charsets.UTF_8),
                ),
                context,
            )
    ) {
      is PlatformDownloadWriteResult.Saved -> PlatformTextFileWriteResult.Saved(result.savedPath)
      is PlatformDownloadWriteResult.Failure -> PlatformTextFileWriteResult.Failure(result.message)
    }
  }
  val treeUri = runCatching { Uri.parse(configured) }.getOrNull()
  if (treeUri == null || treeUri.scheme?.lowercase() != "content") {
    return PlatformTextFileWriteResult.Failure("Invalid directory path")
  }
  val rootDirectory = DocumentFile.fromTreeUri(context, treeUri)
  if (rootDirectory == null || !rootDirectory.isDirectory) {
    return PlatformTextFileWriteResult.Failure("Cannot access directory")
  }
  val targetDirectory =
      destination.relativeDirectories.fold(rootDirectory) { current, segment ->
        current.findFile(segment)?.takeIf { file -> file.isDirectory }
            ?: current.createDirectory(segment)
            ?: return PlatformTextFileWriteResult.Failure("Cannot create parent directory")
      }

  val document =
      targetDirectory.findFile(request.fileName)
          ?: targetDirectory.createFile("text/plain", request.fileName)
  if (document == null) {
    return PlatformTextFileWriteResult.Failure("Cannot create target file")
  }
  return writeTextFileToDocumentUri(request, document.uri.toString(), context)
}

private fun writeTextFileToDocumentUri(
    request: PlatformTextFileWriteRequest,
    uriPath: String,
    context: Context,
): PlatformTextFileWriteResult {
  val targetUri = runCatching { Uri.parse(uriPath) }.getOrNull()
  if (targetUri == null || targetUri.scheme?.lowercase() != "content") {
    return PlatformTextFileWriteResult.Failure("Invalid target file")
  }

  val writeSuccess =
      runCatching {
            context.contentResolver.openOutputStream(targetUri, "w")?.bufferedWriter()?.use {
              it.write(request.content)
            } ?: error("Cannot open output stream")
          }
          .isSuccess
  return if (writeSuccess) {
    PlatformTextFileWriteResult.Saved(savedPath = uriPath)
  } else {
    PlatformTextFileWriteResult.Failure("Cannot write target file")
  }
}
