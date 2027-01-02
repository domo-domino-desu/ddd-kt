package ddd.platform.file

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual fun formatDownloadSavePath(configuredPath: String, defaultFolderName: String): String {
  val trimmed = configuredPath.trim()
  return trimmed.ifBlank { defaultDownloadSavePathDisplay(defaultFolderName) }
}

actual fun defaultDownloadSavePathDisplay(defaultFolderName: String): String =
    resolveDefaultDesktopDownloadDirectory(defaultFolderName).absolutePath

internal fun resolveDefaultDesktopDownloadDirectory(defaultFolderName: String): File {
  val base = resolveSystemDownloadsDirectory()
  val folder = defaultFolderName.trim()
  return if (folder.isNotEmpty()) File(base, folder) else base
}

private fun resolveSystemDownloadsDirectory(): File {
  val home = System.getProperty("user.home").orEmpty().ifBlank { "." }
  val xdgConfigHome =
      System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() } ?: "$home/.config"
  val userDirsFile = File(xdgConfigHome, "user-dirs.dirs")
  if (userDirsFile.isFile) {
    val line =
        runCatching {
              userDirsFile.readLines().firstOrNull { it.trimStart().startsWith("XDG_DOWNLOAD_DIR=") }
            }
            .getOrNull()
    if (line != null) {
      val rawValue = line.substringAfter('=').trim().removeSurrounding("\"")
      val expanded =
          rawValue
              .replace("\$HOME", home)
              .replace("\${HOME}", home)
              .trim()
      if (expanded.isNotEmpty()) {
        return File(expanded)
      }
    }
  }
  return File(home, "Downloads")
}

@Composable
actual fun rememberPlatformDownloadWriter():
    suspend (PlatformDownloadWriteRequest) -> PlatformDownloadWriteResult {
  return remember { { request -> writeDownloadDesktop(request) } }
}

internal suspend fun writeDownloadDesktop(
    request: PlatformDownloadWriteRequest
): PlatformDownloadWriteResult =
    withContext(Dispatchers.IO) {
      if (!hasSafeRelativePath(request.relativeDirectories, request.fileName)) {
        return@withContext PlatformDownloadWriteResult.Failure("Unsafe relative path")
      }
      val configured = request.configuredDirectoryPath.trim()
      val rootDirectory =
          if (configured.isNotEmpty()) {
            File(configured)
          } else {
            resolveDefaultDesktopDownloadDirectory(request.defaultFolderName)
          }

      if (!rootDirectory.exists() && !rootDirectory.mkdirs()) {
        return@withContext PlatformDownloadWriteResult.Failure(
            "Cannot create save directory: ${rootDirectory.absolutePath}"
        )
      }
      if (!rootDirectory.isDirectory) {
        return@withContext PlatformDownloadWriteResult.Failure(
            "Invalid save directory: ${rootDirectory.absolutePath}"
        )
      }

      runCatching { syncDesktopNoMediaFlag(rootDirectory, request.allowMediaIndexing) }

      val canonicalRoot = rootDirectory.canonicalFile
      val targetFile =
          request.relativeDirectories
              .fold(canonicalRoot) { current, segment -> File(current, segment) }
              .resolve(request.fileName)
              .canonicalFile
      if (!targetFile.toPath().startsWith(canonicalRoot.toPath())) {
        return@withContext PlatformDownloadWriteResult.Failure("Unsafe relative path")
      }

      val parent = targetFile.parentFile
      if (parent != null && !parent.exists() && !parent.mkdirs()) {
        return@withContext PlatformDownloadWriteResult.Failure(
            "Cannot create directory: ${parent.absolutePath}"
        )
      }

      try {
        atomicWriteDesktop(targetFile, request)
        PlatformDownloadWriteResult.Saved(savedPath = targetFile.absolutePath)
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Throwable) {
        val reason = error.message?.takeIf { it.isNotBlank() } ?: error::class.simpleName ?: "I/O"
        PlatformDownloadWriteResult.Failure(reason)
      }
    }

private suspend fun atomicWriteDesktop(target: File, request: PlatformDownloadWriteRequest) {
  val parent = requireNotNull(target.parentFile)
  val temporary = Files.createTempFile(parent.toPath(), ".ddd-", ".tmp")
  try {
    Files.newOutputStream(temporary).use { output ->
      request.writeContent { bytes, count -> output.write(bytes, 0, count) }
      output.flush()
    }
    try {
      Files.move(
          temporary,
          target.toPath(),
          StandardCopyOption.ATOMIC_MOVE,
          StandardCopyOption.REPLACE_EXISTING,
      )
    } catch (_: AtomicMoveNotSupportedException) {
      Files.move(temporary, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
  } finally {
    Files.deleteIfExists(temporary)
  }
}

private fun syncDesktopNoMediaFlag(rootDirectory: File, allowMediaIndexing: Boolean) {
  val marker = File(rootDirectory, ".nomedia")
  if (allowMediaIndexing) {
    if (marker.exists()) marker.delete()
  } else if (!marker.exists()) {
    marker.writeText("")
  }
}
