package com.stresstest.utility.data.logger

import android.content.Context
import com.stresstest.utility.data.model.StressMetrics
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CsvLogger(private val context: Context) {

    private var currentFile: File? = null
    private var printWriter: PrintWriter? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US)

    @Synchronized
    fun startNewSession(): File {
        closeSession()
        val timestamp = dateFormat.format(Date())
        val fileName = "session_$timestamp.csv"
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(dir, fileName)
        
        currentFile = file
        printWriter = PrintWriter(FileWriter(file, true))
        
        // Write CSV Header
        val header = "timestamp,elapsed_seconds,battery_pct,battery_temp_c,is_charging,thermal_status,cpu_load_estimate_pct,gpu_fps,network_bytes_sent,network_bytes_received,active_modules"
        printWriter?.println(header)
        printWriter?.flush()
        
        return file
    }

    @Synchronized
    fun logSample(metrics: StressMetrics) {
        val writer = printWriter ?: return
        try {
            val timestampStr = isoFormat.format(Date(metrics.timestampMs))
            val line = "${timestampStr},${metrics.elapsedSeconds},${metrics.batteryPct}," +
                    "${String.format(Locale.US, "%.1f", metrics.batteryTempC)},${metrics.isCharging}," +
                    "${metrics.thermalStatus.label},${String.format(Locale.US, "%.1f", metrics.cpuLoadPct)}," +
                    "${String.format(Locale.US, "%.1f", metrics.gpuFps)},${metrics.networkBytesSent}," +
                    "${metrics.networkBytesReceived},\"${metrics.activeModulesSummary}\""
            writer.println(line)
            writer.flush()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Synchronized
    fun closeSession() {
        printWriter?.flush()
        printWriter?.close()
        printWriter = null
        currentFile = null
    }

    fun getCurrentFile(): File? = currentFile
}
