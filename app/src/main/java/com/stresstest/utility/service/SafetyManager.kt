package com.stresstest.utility.service

import com.stresstest.utility.data.model.SessionConfig
import com.stresstest.utility.data.model.StressMetrics
import com.stresstest.utility.data.model.ThermalSeverity

sealed class SafetyCheckResult {
    object Safe : SafetyCheckResult()
    data class CutoffRequired(val reason: String) : SafetyCheckResult()
    data class Warning(val message: String) : SafetyCheckResult()
}

class SafetyManager {

    fun evaluateSafety(metrics: StressMetrics, sessionConfig: SessionConfig): SafetyCheckResult {
        // 1. Thermal status check (SEVERE or higher)
        if (metrics.thermalStatus.severity == ThermalSeverity.CRITICAL) {
            return SafetyCheckResult.CutoffRequired(
                "Thermal Status limit reached: ${metrics.thermalStatus.label}"
            )
        }

        // 2. Battery temperature ceiling check
        if (metrics.batteryTempC >= sessionConfig.maxTempCeilingC) {
            return SafetyCheckResult.CutoffRequired(
                "Battery temperature (%.1f°C) exceeded safety limit (%.1f°C)".format(
                    metrics.batteryTempC,
                    sessionConfig.maxTempCeilingC
                )
            )
        }

        // 3. Critical Low Battery guard (<5%)
        if (!metrics.isCharging && metrics.batteryPct in 1..4 && metrics.batteryPct > 0) {
            return SafetyCheckResult.CutoffRequired(
                "Critical battery level (${metrics.batteryPct}%) reached while unplugged."
            )
        }

        // 4. Low Battery warning (<15%)
        if (!metrics.isCharging && metrics.batteryPct <= sessionConfig.lowBatteryGuardPct) {
            return SafetyCheckResult.Warning(
                "Battery level is low (${metrics.batteryPct}%)."
            )
        }

        return SafetyCheckResult.Safe
    }
}
