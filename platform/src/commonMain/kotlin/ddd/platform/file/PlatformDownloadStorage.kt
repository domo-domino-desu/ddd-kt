package ddd.platform.file

import androidx.compose.runtime.Composable

/** Describes where and how a downloaded file should be stored. */
data class PlatformDownloadWriteRequest(
    val configuredDirectoryPath: String,
    val defaultFolderName: String,
    val relativeDirectories: List<String> = emptyList(),
    val fileName: String,
    val mimeType: String = "application/octet-stream",
    val allowMediaIndexing: Boolean = true,
    val bytes: ByteArray = byteArrayOf(),
    val transfer: (suspend (write: (ByteArray, Int) -> Unit) -> Unit)? = null,
)

suspend fun PlatformDownloadWriteRequest.writeContent(write: (ByteArray, Int) -> Unit) {
  val stream = transfer
  if (stream != null) stream(write) else write(bytes, bytes.size)
}

sealed interface PlatformDownloadWriteResult {
  data class Saved(val savedPath: String) : PlatformDownloadWriteResult

  data class Failure(val message: String) : PlatformDownloadWriteResult
}

/** Formats a configured save path (or blank for default) into a readable label for UI. */
expect fun formatDownloadSavePath(configuredPath: String, defaultFolderName: String): String

/** Returns a readable display label for the platform default download directory. */
expect fun defaultDownloadSavePathDisplay(defaultFolderName: String): String

/** Remembers a platform download writer supporting both default and custom directories. */
@Composable
expect fun rememberPlatformDownloadWriter():
    suspend (PlatformDownloadWriteRequest) -> PlatformDownloadWriteResult
