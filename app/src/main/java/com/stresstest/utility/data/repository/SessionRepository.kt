package com.stresstest.utility.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.stresstest.utility.data.model.SessionHistoryItem
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionRepository(private val context: Context) {

    fun getPastSessions(): List<SessionHistoryItem> {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val files = dir.listFiles { _, name -> name.startsWith("session_") && name.endsWith(".csv") } ?: emptyArray()
        
        return files.sortedByDescending { it.lastModified() }
            .mapNotNull { parseSessionFile(it) }
    }

    private fun parseSessionFile(file: File): SessionHistoryItem? {
        try {
            val lines = file.readLines().filter { it.isNotBlank() }
            if (lines.size < 2) return null // Only header or empty

            val header = lines[0]
            val firstDataRow = splitCsvLine(lines[1])
            val lastDataRow = splitCsvLine(lines.last())

            // Header columns: timestamp, elapsed_seconds, battery_pct, battery_temp_c, is_charging, thermal_status, cpu_load_estimate_pct, gpu_fps, network_bytes_sent, network_bytes_received, active_modules
            val elapsedSec = lastDataRow.getOrNull(1)?.toLongOrNull() ?: 0L
            val startBat = firstDataRow.getOrNull(2)?.toIntOrNull() ?: 0
            val endBat = lastDataRow.getOrNull(2)?.toIntOrNull() ?: 0
            val startTemp = firstDataRow.getOrNull(3)?.toFloatOrNull() ?: 0f
            val endTemp = lastDataRow.getOrNull(3)?.toFloatOrNull() ?: 0f
            
            // Clean up modules string quotes if present
            var modules = lastDataRow.getOrNull(10) ?: "Unknown"
            modules = modules.replace("\"", "").trim()

            val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified()))
            val durationStr = formatDuration(elapsedSec)

            android.util.Log.d("SessionRepository", "Parsing file ${file.name}, lines count = ${lines.size}")
            return SessionHistoryItem(
                file = file,
                fileName = file.name,
                dateFormatted = dateStr,
                durationFormatted = durationStr,
                modulesSummary = modules,
                startBatteryPct = startBat,
                endBatteryPct = endBat,
                startTempC = startTemp,
                endTempC = endTemp,
                fileSizeBytes = file.length()
            )
        } catch (e: Exception) {
            android.util.Log.e("SessionRepository", "Error parsing ${file.name}", e)
            return null
        }
    }

    fun shareSessionFile(file: File) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Stress Test Log - ${file.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, "Share Session CSV Log").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun deleteSessionFile(file: File): Boolean {
        return if (file.exists()) file.delete() else false
    }

    fun pruneOldLogs(maxLogsToKeep: Int = 20) {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val files = dir.listFiles { _, name -> name.startsWith("session_") && name.endsWith(".csv") } ?: return
        if (files.size > maxLogsToKeep) {
            val sorted = files.sortedBy { it.lastModified() }
            val toDeleteCount = files.size - maxLogsToKeep
            for (i in 0 until toDeleteCount) {
                sorted[i].delete()
            }
        }
    }

    private fun formatDuration(seconds: Long): String {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%dh %02dm %02ds", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02dm %02ds", mins, secs)
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }
}
