package ddd.platform.file

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import java.net.URLDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "PlatformDownloadStorage"

actual fun defaultDownloadSavePathDisplay(defaultFolderName: String): String {
  val folder = defaultFolderName.trim()
  return if (folder.isNotEmpty()) "${Environment.DIRECTORY_DOWNLOADS}/$folder"
  else Environment.DIRECTORY_DOWNLOADS
}

actual fun formatDownloadSavePath(configuredPath: String, defaultFolderName: String): String {
  val trimmed = configuredPath.trim()
  if (trimmed.isBlank()) return defaultDownloadSavePathDisplay(defaultFolderName)
  return formatAndroidTreeUriForDisplay(trimmed)
}

internal fun formatAndroidTreeUriForDisplay(rawPath: String): String {
  if (!rawPath.startsWith("content://", ignoreCase = true)) return rawPath
  val decoded = runCatching { URLDecoder.decode(rawPath, "UTF-8") }.getOrDefault(rawPath)
  val treePart =
      decoded.substringAfter("/tree/", missingDelimiterValue = "").ifBlank {
        decoded.substringAfter("/document/", missingDelimiterValue = "")
      }
  if (treePart.isBlank()) return decoded
  val colonIndex = treePart.indexOf(':')
  if (colonIndex < 0) return treePart
  val volume = treePart.substring(0, colonIndex)
  val relative = treePart.substring(colonIndex + 1).trimStart('/')
  val prefix =
      when {
        volume.equals("primary", ignoreCase = true) -> ""
        volume.equals("home", ignoreCase = true) -> "Documents"
        else -> volume
      }
  return when {
    prefix.isEmpty() && relative.isEmpty() -> "Internal Storage"
    prefix.isEmpty() -> relative
    relative.isEmpty() -> prefix
    else -> "$prefix/$relative"
  }
}

@Composable
actual fun rememberPlatformDownloadWriter():
    suspend (PlatformDownloadWriteRequest) -> PlatformDownloadWriteResult {
  val context = LocalContext.current
  return remember(context) { { request -> writeDownloadAndroid(request, context) } }
}

internal suspend fun writeDownloadAndroid(
    request: PlatformDownloadWriteRequest,
    context: Context,
): PlatformDownloadWriteResult =
    withContext(Dispatchers.IO) {
      if (!hasSafeRelativePath(request.relativeDirectories, request.fileName)) {
        return@withContext PlatformDownloadWriteResult.Failure("Unsafe relative path")
      }
      val configured = request.configuredDirectoryPath.trim()
      if (configured.isBlank()) {
        writeToMediaStoreDownloads(request, context)
      } else {
        writeToSafDirectory(request, configured, context)
      }
    }

private suspend fun writeToMediaStoreDownloads(
    request: PlatformDownloadWriteRequest,
    context: Context,
): PlatformDownloadWriteResult {
  val resolver = context.contentResolver
  val segments =
      buildList {
        add(Environment.DIRECTORY_DOWNLOADS)
        val appFolder = request.defaultFolderName.trim()
        if (appFolder.isNotEmpty()) add(appFolder)
        addAll(request.relativeDirectories)
      }
  val relativePath = segments.joinToString("/") + "/"

  // Replace existing entry with the same name in the same folder if owned by this app.
  runCatching {
    resolver.delete(
        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
        "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
        arrayOf(request.fileName, relativePath),
    )
  }

  val values =
      ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, request.fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, request.mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
      }

  val itemUri =
      try {
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      } catch (error: Throwable) {
        Log.w(TAG, "Failed to insert MediaStore download entry", error)
        return PlatformDownloadWriteResult.Failure(
            error.message?.takeIf { it.isNotBlank() } ?: "Cannot create download entry"
        )
      } ?: return PlatformDownloadWriteResult.Failure("Cannot create download entry")

  var committed = false
  return try {
    val output = resolver.openOutputStream(itemUri, "w") ?: error("Cannot open output stream")
    output.use { stream ->
      request.writeContent { bytes, count -> stream.write(bytes, 0, count) }
      stream.flush()
    }
    val finalizeValues = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
    resolver.update(itemUri, finalizeValues, null, null)
    committed = true
    PlatformDownloadWriteResult.Saved(savedPath = "$relativePath${request.fileName}")
  } catch (cancelled: CancellationException) {
    throw cancelled
  } catch (error: Throwable) {
    Log.w(TAG, "Failed to write MediaStore download", error)
    PlatformDownloadWriteResult.Failure(
        error.message?.takeIf { it.isNotBlank() } ?: error::class.simpleName ?: "I/O"
    )
  } finally {
    if (!committed) {
      runCatching { resolver.delete(itemUri, null, null) }
    }
  }
}

private suspend fun writeToSafDirectory(
    request: PlatformDownloadWriteRequest,
    treeUriString: String,
    context: Context,
): PlatformDownloadWriteResult {
  val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
  if (treeUri == null || treeUri.scheme?.lowercase() != "content") {
    return PlatformDownloadWriteResult.Failure("Invalid directory path")
  }
  val rootDirectory = DocumentFile.fromTreeUri(context, treeUri)
  if (rootDirectory == null || !rootDirectory.isDirectory) {
    return PlatformDownloadWriteResult.Failure(
        "Cannot access directory; please re-select save path"
    )
  }
  if (!rootDirectory.canWrite()) {
    return PlatformDownloadWriteResult.Failure(
        "Directory permission expired; please re-select save path"
    )
  }

  // Best-effort .nomedia sync: some SAF providers reject dot-files; never block downloads on it.
  runCatching { syncSafNoMediaFlag(rootDirectory, request.allowMediaIndexing) }
      .onFailure { error -> Log.w(TAG, "Cannot sync .nomedia in SAF directory", error) }

  val targetDirectory =
      request.relativeDirectories.fold(rootDirectory) { current, segment ->
        current.findFile(segment)?.takeIf { file -> file.isDirectory }
            ?: current.createDirectory(segment)
            ?: return PlatformDownloadWriteResult.Failure("Cannot create subfolder: $segment")
      }

  // Reuse or create target file directly (avoid .part + renameTo which fails on many SAF providers).
  val existing = targetDirectory.findFile(request.fileName)
  val createdNew: Boolean
  val document =
      if (existing != null && existing.isFile && existing.canWrite()) {
        createdNew = false
        existing
      } else {
        existing?.delete()
        createdNew = true
        // Use octet-stream first so ExternalStorageProvider does not append a duplicate extension.
        targetDirectory.createFile("application/octet-stream", request.fileName)
            ?: targetDirectory.createFile(request.mimeType, request.fileName)
            ?: return PlatformDownloadWriteResult.Failure("Cannot create target file")
      }

  var committed = false
  return try {
    val output =
        context.contentResolver.openOutputStream(document.uri, "wt")
            ?: context.contentResolver.openOutputStream(document.uri, "w")
            ?: error("Cannot open output stream")
    output.use { stream ->
      request.writeContent { bytes, count -> stream.write(bytes, 0, count) }
      stream.flush()
    }
    committed = true
    val displayRoot = formatAndroidTreeUriForDisplay(treeUriString)
    val displayPath =
        (listOf(displayRoot) + request.relativeDirectories + request.fileName)
            .filter { it.isNotBlank() }
            .joinToString("/")
    PlatformDownloadWriteResult.Saved(savedPath = displayPath)
  } catch (cancelled: CancellationException) {
    throw cancelled
  } catch (error: Throwable) {
    Log.w(TAG, "Failed to write file into SAF directory", error)
    PlatformDownloadWriteResult.Failure(
        error.message?.takeIf { it.isNotBlank() } ?: error::class.simpleName ?: "I/O"
    )
  } finally {
    if (!committed && createdNew) {
      runCatching { document.delete() }
    }
  }
}

private fun syncSafNoMediaFlag(rootDirectory: DocumentFile, allowMediaIndexing: Boolean) {
  val marker = rootDirectory.findFile(".nomedia")
  if (allowMediaIndexing) {
    marker?.delete()
  } else if (marker == null) {
    rootDirectory.createFile("application/octet-stream", ".nomedia")
  }
}
