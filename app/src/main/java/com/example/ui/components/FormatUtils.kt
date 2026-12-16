package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "0 B"
  val units = arrayOf("B", "KB", "MB", "GB")
  val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
  val value = bytes / 1024.0.pow(digitGroups.toDouble())
  return String.format(Locale.US, if (digitGroups == 0) "%.0f %s" else "%.1f %s", value, units[digitGroups])
}

fun formatRelativeDate(epochMillis: Long): String {
  if (epochMillis <= 0L) return "Just now"
  val diff = System.currentTimeMillis() - epochMillis
  val mins = diff / 60_000L
  val hours = diff / 3_600_000L
  val days = diff / 86_400_000L
  return when {
    mins < 2 -> "Just now"
    mins < 60 -> "$mins min ago"
    hours < 24 -> "$hours hr ago"
    days < 7 -> "$days d ago"
    else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMillis))
  }
}
