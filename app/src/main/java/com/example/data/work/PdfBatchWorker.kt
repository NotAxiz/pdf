package com.example.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.PdfDocumentDao
import com.example.data.notifications.FolioNotificationCategory
import com.example.data.notifications.FolioNotificationManager
import com.example.data.pdf.PdfConversionAndCompressionEngine
import com.example.domain.model.CompressionPreset
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class PdfBatchWorker @AssistedInject constructor(
  @Assisted appContext: Context,
  @Assisted params: WorkerParameters,
  private val documentDao: PdfDocumentDao,
  private val conversionEngine: PdfConversionAndCompressionEngine,
  private val notificationManager: FolioNotificationManager,
) : CoroutineWorker(appContext, params) {

  companion object {
    const val KEY_MODE = "mode" // "COMPRESS" or "OCR"
    const val KEY_DOC_IDS = "doc_ids"
    const val KEY_PRESET = "preset"
    const val KEY_PROGRESS = "progress"
    const val KEY_TOTAL = "total"
    const val KEY_CURRENT_TITLE = "current_title"
    const val KEY_PROCESSED_COUNT = "processed_count"
  }

  override suspend fun doWork(): Result {
    val mode = inputData.getString(KEY_MODE) ?: "COMPRESS"
    val docIds = inputData.getLongArray(KEY_DOC_IDS) ?: return Result.failure()
    val presetName = inputData.getString(KEY_PRESET) ?: CompressionPreset.RECOMMENDED.name
    val preset = runCatching { CompressionPreset.valueOf(presetName) }.getOrDefault(CompressionPreset.RECOMMENDED)

    var processed = 0
    val total = docIds.size
    for ((index, id) in docIds.withIndex()) {
      if (isStopped) return Result.failure()
      val doc = documentDao.getDocumentById(id)?.toDomain() ?: continue
      setProgress(
        workDataOf(
          KEY_PROGRESS to index,
          KEY_TOTAL to total,
          KEY_CURRENT_TITLE to doc.title,
        )
      )
      notificationManager.notifyIfEnabled(
        category = FolioNotificationCategory.BACKGROUND_PROGRESS,
        title = "Batch $mode (${index + 1}/$total)",
        message = "Processing ${doc.title}...",
        notificationId = 201,
      )
      when (mode) {
        "OCR" -> {
          val res =
            conversionEngine.createSearchablePdfWithOcr(doc, "${doc.title}_ocr")
          if (res.isSuccess) processed++
        }
        else -> {
          val previewRes =
            conversionEngine.generateCompressionPreview(
              doc = doc,
              preset = preset,
              grayscale = false,
              removeMetadata = preset.stripMetadata,
            )
          previewRes.getOrNull()?.let { preview ->
            val commitRes =
              conversionEngine.commitCompressedPdf(
                preview = preview,
                sourceDoc = doc,
                outputTitle = "${doc.title}_compressed",
                overwriteOriginal = false,
              )
            if (commitRes.isSuccess) processed++
          }
        }
      }
    }

    if (processed > 0) {
      val cat =
        if (mode == "OCR") FolioNotificationCategory.OCR_COMPLETED
        else FolioNotificationCategory.PROCESSING_COMPLETED
      notificationManager.notifyIfEnabled(
        category = cat,
        title = "Batch $mode Finished",
        message = "Processed $processed of $total PDF document(s).",
        notificationId = 202,
      )
    } else {
      notificationManager.notifyIfEnabled(
        category = FolioNotificationCategory.PROCESSING_FAILED,
        title = "Batch $mode Failed",
        message = "No documents could be processed.",
        notificationId = 203,
      )
    }

    return Result.success(
      Data.Builder()
        .putInt(KEY_PROCESSED_COUNT, processed)
        .putInt(KEY_TOTAL, total)
        .build()
    )
  }
}
