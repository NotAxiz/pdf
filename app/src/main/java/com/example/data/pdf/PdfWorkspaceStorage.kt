package com.example.data.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.PdfDocumentDao
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.toEntity
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.StorageUsageInfo
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PdfInspectionResult {
  data class Valid(val pageCount: Int, val isEncrypted: Boolean) : PdfInspectionResult

  data class Invalid(val reason: String) : PdfInspectionResult
}

@Singleton
class PdfWorkspaceStorage @Inject constructor(
  @ApplicationContext private val context: Context,
  private val documentDao: PdfDocumentDao,
) {
  val documentsRoot: File
    get() = File(context.filesDir, "documents").apply { mkdirs() }

  val thumbnailsRoot: File
    get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

  val signaturesRoot: File
    get() = File(context.filesDir, "signatures").apply { mkdirs() }

  val exportsRoot: File
    get() = File(context.filesDir, "exports").apply { mkdirs() }

  val tempRoot: File
    get() = File(context.cacheDir, "folio_temp").apply { mkdirs() }

  fun folderDir(folderName: String): File {
    val sanitized = folderName.trim().ifEmpty { "Workspace" }.replace(Regex("[^a-zA-Z0-9_ -]"), "_")
    return File(documentsRoot, sanitized).apply { mkdirs() }
  }

  fun allocateOutputFile(
    baseName: String,
    folderName: String = "Workspace",
    extension: String = "pdf",
  ): File {
    val cleanBase =
      baseName
        .removeSuffix(".$extension")
        .trim()
        .ifEmpty { "Document" }
        .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
    val dir = folderDir(folderName)
    var candidate = File(dir, "$cleanBase.$extension")
    var counter = 1
    while (candidate.exists()) {
      candidate = File(dir, "${cleanBase}_$counter.$extension")
      counter++
    }
    return candidate
  }

  suspend fun importFromUri(
    uri: Uri,
    folderName: String = "Workspace",
    takePersistable: Boolean = true,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        if (takePersistable) {
          runCatching {
            context.contentResolver.takePersistableUriPermission(
              uri,
              Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
          }
        }
        val existing = documentDao.getDocumentByUri(uri.toString())
        if (existing != null && File(existing.filePath).exists()) {
          val now = System.currentTimeMillis()
          documentDao.updateReadProgress(existing.id, now, existing.lastReadPage)
          return@runCatching existing.copy(lastOpenedAt = now).toDomain()
        }

        val displayName = resolveDisplayName(uri) ?: "Imported_${System.currentTimeMillis()}.pdf"
        val destFile = allocateOutputFile(displayName, folderName, "pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
          copyStreamSafely(input, destFile)
        } ?: error("Unable to open selected document stream.")

        val inspection = inspectPdfFile(destFile)
        if (inspection is PdfInspectionResult.Invalid) {
          destFile.delete()
          error(inspection.reason)
        }
        val valid = inspection as PdfInspectionResult.Valid
        registerLocalPdfFile(
          file = destFile,
          title = destFile.nameWithoutExtension,
          sourceUri = uri.toString(),
          folderName = folderName,
          pageCount = valid.pageCount,
          isEncrypted = valid.isEncrypted,
        )
      }
    }

  suspend fun registerLocalPdfFile(
    file: File,
    title: String = file.nameWithoutExtension,
    sourceUri: String? = null,
    folderName: String = "Workspace",
    pageCount: Int? = null,
    isEncrypted: Boolean? = null,
  ): PdfDocumentItem =
    withContext(Dispatchers.IO) {
      val inspection =
        if (pageCount != null && isEncrypted != null) {
          PdfInspectionResult.Valid(pageCount, isEncrypted)
        } else {
          when (val res = inspectPdfFile(file)) {
            is PdfInspectionResult.Valid -> res
            is PdfInspectionResult.Invalid -> error(res.reason)
          }
        }
      val thumbPath =
        if (!inspection.isEncrypted) {
          generateFirstPageThumbnail(file)
        } else {
          null
        }
      val now = System.currentTimeMillis()
      val existing = documentDao.getDocumentByPath(file.absolutePath)
      val entity =
        if (existing != null) {
          existing.copy(
            title = title,
            fileSizeBytes = file.length(),
            pageCount = inspection.pageCount,
            modifiedAt = now,
            lastOpenedAt = now,
            isEncrypted = inspection.isEncrypted,
            thumbnailPath = thumbPath ?: existing.thumbnailPath,
            folderName = folderName,
          )
        } else {
          PdfDocumentEntity(
            title = title,
            filePath = file.absolutePath,
            sourceUri = sourceUri,
            fileSizeBytes = file.length(),
            pageCount = inspection.pageCount,
            createdAt = now,
            modifiedAt = now,
            lastOpenedAt = now,
            isEncrypted = inspection.isEncrypted,
            thumbnailPath = thumbPath,
            folderName = folderName,
          )
        }
      val id = documentDao.insertDocument(entity)
      entity.copy(id = if (entity.id != 0L) entity.id else id).toDomain()
    }

  suspend fun createBlankPdf(
    title: String,
    pageCount: Int,
    pageSize: PdfPageSize,
    landscape: Boolean,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val outFile = allocateOutputFile(title, folderName, "pdf")
        val baseRect =
          when (pageSize) {
            PdfPageSize.LETTER -> PDRectangle.LETTER
            PdfPageSize.LEGAL -> PDRectangle.LEGAL
            else -> PDRectangle.A4
          }
        val rect =
          if (landscape) PDRectangle(baseRect.height, baseRect.width) else baseRect
        PDDocument().use { doc ->
          repeat(pageCount.coerceIn(1, 200)) {
            doc.addPage(PDPage(rect))
          }
          doc.save(outFile)
        }
        registerLocalPdfFile(
          file = outFile,
          title = outFile.nameWithoutExtension,
          folderName = folderName,
          pageCount = pageCount.coerceIn(1, 200),
          isEncrypted = false,
        )
      }
    }

  fun inspectPdfFile(file: File): PdfInspectionResult {
    if (!file.exists() || file.length() < 8L) {
      return PdfInspectionResult.Invalid("File is empty or missing.")
    }
    val header = ByteArray(5)
    file.inputStream().use { it.read(header) }
    val headerStr = String(header, Charsets.US_ASCII)
    if (!headerStr.startsWith("%PDF-")) {
      return PdfInspectionResult.Invalid("Not a valid PDF file (missing PDF header).")
    }
    return try {
      ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          PdfInspectionResult.Valid(pageCount = renderer.pageCount.coerceAtLeast(1), isEncrypted = false)
        }
      }
    } catch (_: SecurityException) {
      PdfInspectionResult.Valid(pageCount = 1, isEncrypted = true)
    } catch (e: Exception) {
      // Fallback inspect with PDFBox to distinguish encrypted vs corrupted
      try {
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          PdfInspectionResult.Valid(pageCount = doc.numberOfPages, isEncrypted = doc.isEncrypted)
        }
      } catch (_: InvalidPasswordException) {
        PdfInspectionResult.Valid(pageCount = 1, isEncrypted = true)
      } catch (pdfErr: Exception) {
        PdfInspectionResult.Invalid(
          "Corrupted or unsupported PDF: ${pdfErr.localizedMessage ?: e.localizedMessage ?: "unknown error"}"
        )
      }
    }
  }

  fun generateFirstPageThumbnail(file: File): String? {
    return runCatching {
      ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          if (renderer.pageCount <= 0) return null
          renderer.openPage(0).use { page ->
            val targetWidth = 320
            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
            val targetHeight = (page.height * scale).toInt().coerceIn(120, 560)
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val thumbFile = File(thumbnailsRoot, "${UUID.randomUUID()}.jpg")
            FileOutputStream(thumbFile).use { fos ->
              bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            bitmap.recycle()
            thumbFile.absolutePath
          }
        }
      }
    }.getOrNull()
  }

  suspend fun renameDocument(doc: PdfDocumentItem, newTitle: String): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanTitle = newTitle.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_")
        require(cleanTitle.isNotEmpty()) { "Document name cannot be empty." }
        val srcFile = File(doc.filePath)
        val destFile = allocateOutputFile(cleanTitle, doc.folderName, "pdf")
        if (srcFile.exists() && srcFile.absolutePath != destFile.absolutePath) {
          if (!srcFile.renameTo(destFile)) {
            srcFile.copyTo(destFile, overwrite = true)
            srcFile.delete()
          }
        }
        val updated =
          doc.copy(
            title = destFile.nameWithoutExtension,
            filePath = destFile.absolutePath,
            modifiedAt = System.currentTimeMillis(),
          )
        documentDao.updateDocument(updated.toEntity())
        updated
      }
    }

  suspend fun copyDocument(doc: PdfDocumentItem, targetFolder: String): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val srcFile = File(doc.filePath)
        require(srcFile.exists()) { "Source file missing." }
        val destFile = allocateOutputFile("${doc.title}_copy", targetFolder, "pdf")
        srcFile.copyTo(destFile, overwrite = false)
        registerLocalPdfFile(
          file = destFile,
          title = destFile.nameWithoutExtension,
          folderName = targetFolder,
          pageCount = doc.pageCount,
          isEncrypted = doc.isEncrypted,
        )
      }
    }

  suspend fun moveDocument(doc: PdfDocumentItem, targetFolder: String): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val srcFile = File(doc.filePath)
        require(srcFile.exists()) { "Source file missing." }
        val destFile = allocateOutputFile(doc.title, targetFolder, "pdf")
        if (!srcFile.renameTo(destFile)) {
          srcFile.copyTo(destFile, overwrite = true)
          srcFile.delete()
        }
        val updated =
          doc.copy(
            filePath = destFile.absolutePath,
            folderName = targetFolder,
            modifiedAt = System.currentTimeMillis(),
          )
        documentDao.updateDocument(updated.toEntity())
        updated
      }
    }

  suspend fun deleteDocument(doc: PdfDocumentItem) =
    withContext(Dispatchers.IO) {
      File(doc.filePath).takeIf { it.exists() }?.delete()
      doc.thumbnailPath?.let { path -> File(path).takeIf { it.exists() }?.delete() }
      documentDao.deleteById(doc.id)
    }

  suspend fun exportDocumentToUri(doc: PdfDocumentItem, destinationUri: Uri): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        require(src.exists()) { "Document file not found." }
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
          src.inputStream().use { input -> input.copyTo(out) }
        } ?: error("Could not open destination output stream.")
        Unit
      }
    }

  fun shareUriForFile(file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

  fun shareDocumentIntent(doc: PdfDocumentItem): Intent {
    val file = File(doc.filePath)
    val uri = shareUriForFile(file)
    return Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, doc.title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun shareMultipleDocumentsIntent(docs: List<PdfDocumentItem>): Intent {
    val uris = ArrayList(docs.mapNotNull { doc -> File(doc.filePath).takeIf { it.exists() }?.let { shareUriForFile(it) } })
    return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
      type = "application/pdf"
      putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  suspend fun getStorageUsage(documentCount: Int): StorageUsageInfo =
    withContext(Dispatchers.IO) {
      val workspaceBytes = directorySize(documentsRoot) + directorySize(exportsRoot) + directorySize(signaturesRoot)
      val thumbBytes = directorySize(thumbnailsRoot)
      val tempBytes = directorySize(tempRoot)
      val cacheBytes = thumbBytes + tempBytes + directorySize(context.cacheDir)
      val stat = StatFs(Environment.getDataDirectory().path)
      StorageUsageInfo(
        workspaceBytes = workspaceBytes,
        cacheBytes = cacheBytes,
        availableDeviceBytes = stat.availableBytes,
        totalDeviceBytes = stat.totalBytes,
        documentCount = documentCount,
        thumbnailCacheBytes = thumbBytes,
        tempBytes = tempBytes,
      )
    }

  suspend fun autoTrimCacheIfNeeded(maxCacheMb: Int): Long =
    withContext(Dispatchers.IO) {
      val maxBytes = maxCacheMb.coerceAtLeast(16) * 1024L * 1024L
      val tempBytes = directorySize(tempRoot)
      val thumbBytes = directorySize(thumbnailsRoot)
      var freed = 0L
      if (tempBytes + thumbBytes > maxBytes) {
        freed += clearTemporaryFiles()
        if (directorySize(thumbnailsRoot) > maxBytes) {
          val files = thumbnailsRoot.listFiles()?.sortedBy { it.lastModified() }.orEmpty()
          var remaining = directorySize(thumbnailsRoot)
          for (f in files) {
            if (remaining <= maxBytes) break
            val len = f.length()
            if (f.delete()) {
              remaining -= len
              freed += len
            }
          }
        }
      }
      freed
    }

  suspend fun clearTemporaryFiles(): Long =
    withContext(Dispatchers.IO) {
      val freed = directorySize(tempRoot)
      tempRoot.deleteRecursively()
      tempRoot.mkdirs()
      freed
    }

  suspend fun clearThumbnailAndCache(): Long =
    withContext(Dispatchers.IO) {
      val freed = directorySize(thumbnailsRoot) + directorySize(tempRoot)
      tempRoot.deleteRecursively()
      tempRoot.mkdirs()
      thumbnailsRoot.listFiles()?.forEach { it.delete() }
      freed
    }

  fun resolveDisplayName(uri: Uri): String? {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx) else null
        } else null
      }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
  }

  private fun copyStreamSafely(input: InputStream, destFile: File) {
    val stat = StatFs(context.filesDir.path)
    if (stat.availableBytes < 1024L * 1024L * 5L) {
      error("Insufficient storage space on device.")
    }
    FileOutputStream(destFile).use { output ->
      val buffer = ByteArray(16 * 1024)
      var read: Int
      while (input.read(buffer).also { read = it } != -1) {
        output.write(buffer, 0, read)
      }
      output.flush()
    }
  }

  private fun directorySize(dir: File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
  }
}
