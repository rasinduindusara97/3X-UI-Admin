package com.example.data.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
  fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    if (gb < 1024.0) return String.format(Locale.US, "%.2f GB", gb)
    val tb = gb / 1024.0
    return String.format(Locale.US, "%.2f TB", tb)
  }

  fun formatSpeed(bytesPerSec: Long): String = "${formatBytes(bytesPerSec)}/s"

  fun formatUptime(seconds: Long): String {
    val s = seconds.coerceAtLeast(0L)
    if (s == 0L) return "—"
    val days = s / 86400
    val hours = (s % 86400) / 3600
    val minutes = (s % 3600) / 60
    return when {
      days > 0 -> "${days}d ${hours}h"
      hours > 0 -> "${hours}h ${minutes}m"
      else -> "${minutes}m"
    }
  }

  fun formatExpiry(expiryTimeMillis: Long): String {
    if (expiryTimeMillis <= 0L) return "Unlimited"
    val diff = expiryTimeMillis - System.currentTimeMillis()
    if (diff <= 0L) {
      val daysAgo = abs(diff) / 86_400_000L
      return if (daysAgo == 0L) "Expired today" else "Expired ${daysAgo}d ago"
    }
    val days = diff / 86_400_000L
    val hours = (diff % 86_400_000L) / 3_600_000L
    return when {
      days > 365 -> SimpleDateFormat("MMM yyyy", Locale.US).format(Date(expiryTimeMillis))
      days > 0 -> "${days}d left"
      hours > 0 -> "${hours}h left"
      else -> "<1h left"
    }
  }

  fun formatTime(timestampMillis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMillis))

  fun gbToBytes(gb: Double): Long {
    if (gb <= 0.0) return 0L
    return (gb * 1024.0 * 1024.0 * 1024.0).toLong()
  }

  fun bytesToGb(bytes: Long): Double {
    if (bytes <= 0L) return 0.0
    return bytes / (1024.0 * 1024.0 * 1024.0)
  }

  fun daysFromNowMillis(days: Int): Long {
    if (days <= 0) return 0L
    return System.currentTimeMillis() + days * 86_400_000L
  }
}
