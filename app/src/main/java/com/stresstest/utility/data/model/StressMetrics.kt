package com.stresstest.utility.data.model

data class StressMetrics(
    val timestampMs: Long = System.currentTimeMillis(),
    val elapsedSeconds: Long = 0,
    val batteryPct: Int = 0,
    val batteryTempC: Float = 0.0f,
    val isCharging: Boolean = false,
    val currentDrawMa: Float = 0.0f,
    val thermalStatus: ThermalStatusInfo = ThermalStatusInfo.fromStatusCode(0),
    val cpuLoadPct: Float = 0.0f,
    val gpuFps: Float = 0.0f,
    val networkBytesSent: Long = 0,
    val networkBytesReceived: Long = 0,
    val networkRxSpeedKbps: Float = 0.0f,
    val networkTxSpeedKbps: Float = 0.0f,
    val activeSensorsCount: Int = 0,
    val activeModulesSummary: String = "None"
)
