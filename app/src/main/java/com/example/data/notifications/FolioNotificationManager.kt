package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

enum class FolioNotificationCategory {
  PROCESSING_COMPLETED,
  PROCESSING_FAILED,
  OCR_COMPLETED,
  CONVERSION_COMPLETED,
  AI_COMPLETED,
  BACKGROUND_PROGRESS,
  STORAGE_WARNING,
}

@Singleton
class FolioNotificationManager @Inject constructor(
  @ApplicationContext private val context: Context,
  private val preferencesRepository: PreferencesRepository,
) {
  companion object {
    const val CHANNEL_PROCESSING = "folio_processing"
    const val CHANNEL_AI = "folio_ai"
    const val CHANNEL_STORAGE = "folio_storage"
  }

  fun ensureChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val processing =
        NotificationChannel(
          CHANNEL_PROCESSING,
          "PDF Processing & OCR",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Compression, OCR, conversion, and batch PDF task alerts" }

      val ai =
        NotificationChannel(
          CHANNEL_AI,
          "AI Assistant Tasks",
          NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Notifications when AI document summaries finish" }

      val storage =
        NotificationChannel(
          CHANNEL_STORAGE,
          "Storage & Cache Warnings",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Low storage and cache limit alerts" }

      manager.createNotificationChannels(listOf(processing, ai, storage))
    }
  }

  fun hasNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else true
  }

  suspend fun notifyIfEnabled(
    category: FolioNotificationCategory,
    title: String,
    message: String,
    notificationId: Int = category.ordinal + 100,
  ) {
    if (!hasNotificationPermission()) return
    val prefs = preferencesRepository.preferences.first()
    val allowed =
      when (category) {
        FolioNotificationCategory.PROCESSING_COMPLETED -> prefs.notifyProcessingCompleted
        FolioNotificationCategory.PROCESSING_FAILED -> prefs.notifyProcessingFailed
        FolioNotificationCategory.OCR_COMPLETED -> prefs.notifyOcrCompleted
        FolioNotificationCategory.CONVERSION_COMPLETED -> prefs.notifyConversionCompleted
        FolioNotificationCategory.AI_COMPLETED -> prefs.notifyAiCompleted
        FolioNotificationCategory.BACKGROUND_PROGRESS -> prefs.notifyBackgroundProgress
        FolioNotificationCategory.STORAGE_WARNING -> prefs.notifyStorageWarnings
      }
    if (!allowed) return

    ensureChannels()
    val channelId =
      when (category) {
        FolioNotificationCategory.AI_COMPLETED -> CHANNEL_AI
        FolioNotificationCategory.STORAGE_WARNING -> CHANNEL_STORAGE
        else -> CHANNEL_PROCESSING
      }

    val notification =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_pdf_badge)
        .setContentTitle(title)
        .setContentText(message)
        .setAutoCancel(true)
        .build()

    runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
  }
}
