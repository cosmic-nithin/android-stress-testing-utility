package com.stresstest.utility.data.model

import java.io.File

data class SessionHistoryItem(
    val file: File,
    val fileName: String,
    val dateFormatted: String,
    val durationFormatted: String,
    val modulesSummary: String,
    val startBatteryPct: Int,
    val endBatteryPct: Int,
    val startTempC: Float,
    val endTempC: Float,
    val fileSizeBytes: Long
)
