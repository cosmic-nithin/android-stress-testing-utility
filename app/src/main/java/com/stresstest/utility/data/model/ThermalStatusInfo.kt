package com.stresstest.utility.data.model

import android.os.Build
import android.os.PowerManager

enum class ThermalSeverity {
    NORMAL, WARNING, CRITICAL
}

data class ThermalStatusInfo(
    val statusCode: Int,
    val label: String,
    val severity: ThermalSeverity
) {
    companion object {
        fun fromStatusCode(code: Int): ThermalStatusInfo {
            return when (code) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalStatusInfo(code, "NONE (Normal)", ThermalSeverity.NORMAL)
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalStatusInfo(code, "LIGHT", ThermalSeverity.NORMAL)
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalStatusInfo(code, "MODERATE", ThermalSeverity.WARNING)
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalStatusInfo(code, "SEVERE", ThermalSeverity.WARNING)
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalStatusInfo(code, "CRITICAL", ThermalSeverity.CRITICAL)
                PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalStatusInfo(code, "EMERGENCY", ThermalSeverity.CRITICAL)
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalStatusInfo(code, "SHUTDOWN", ThermalSeverity.CRITICAL)
                else -> ThermalStatusInfo(code, "UNKNOWN ($code)", ThermalSeverity.NORMAL)
            }
        }
    }
}
