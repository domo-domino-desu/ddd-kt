package ddd.platform.file

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PlatformDownloadStorageDesktopTest {
  @Test
  fun writesToConfiguredDirectoryWithSubfoldersAndNoMediaFlag() = runTest {
    val root = Files.createTempDirectory("ddd-download-test").toFile()
    try {
      val payload = "hello-download".encodeToByteArray()
      val result =
          writeDownloadDesktop(
              PlatformDownloadWriteRequest(
                  configuredDirectoryPath = root.absolutePath,
                  defaultFolderName = "TestApp",
                  relativeDirectories = listOf("artist", "post-1"),
                  fileName = "clip.mp4",
                  mimeType = "video/mp4",
                  allowMediaIndexing = false,
                  bytes = payload,
              )
          )
      assertIs<PlatformDownloadWriteResult.Saved>(result)
      val savedFile = root.resolve("artist/post-1/clip.mp4")
      assertTrue(savedFile.isFile)
      assertContentEquals(payload, savedFile.readBytes())
      assertTrue(root.resolve(".nomedia").isFile)
    } finally {
      root.deleteRecursively()
    }
  }

  @Test
  fun rejectsUnsafeRelativePath() = runTest {
    val root = Files.createTempDirectory("ddd-download-unsafe").toFile()
    try {
      val result =
          writeDownloadDesktop(
              PlatformDownloadWriteRequest(
                  configuredDirectoryPath = root.absolutePath,
                  defaultFolderName = "TestApp",
                  relativeDirectories = listOf(".."),
                  fileName = "escape.txt",
                  bytes = byteArrayOf(1),
              )
          )
      assertIs<PlatformDownloadWriteResult.Failure>(result)
    } finally {
      root.deleteRecursively()
    }
  }

  @Test
  fun formatDownloadSavePathFallsBackToDefaultDirectory() {
    val formatted = formatDownloadSavePath("", "KC")
    assertTrue(formatted.endsWith("KC"))
    assertEquals("/custom/dir", formatDownloadSavePath(" /custom/dir ", "KC"))
  }
}
