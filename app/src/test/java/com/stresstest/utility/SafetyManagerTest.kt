package com.stresstest.utility

import com.stresstest.utility.data.model.SessionConfig
import com.stresstest.utility.data.model.StressMetrics
import com.stresstest.utility.data.model.ThermalSeverity
import com.stresstest.utility.data.model.ThermalStatusInfo
import com.stresstest.utility.service.SafetyCheckResult
import com.stresstest.utility.service.SafetyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyManagerTest {

    private val safetyManager = SafetyManager()
    private val defaultConfig = SessionConfig(maxTempCeilingC = 45.0f, lowBatteryGuardPct = 15)

    @Test
    fun testSafeMetrics() {
        val metrics = StressMetrics(
            batteryPct = 80,
            batteryTempC = 35.0f,
            isCharging = false,
            thermalStatus = ThermalStatusInfo(0, "NONE", ThermalSeverity.NORMAL)
        )
        val result = safetyManager.evaluateSafety(metrics, defaultConfig)
        assertTrue(result is SafetyCheckResult.Safe)
    }

    @Test
    fun testThermalSevereCutoff() {
        val metrics = StressMetrics(
            batteryPct = 50,
            batteryTempC = 38.0f,
            isCharging = false,
            thermalStatus = ThermalStatusInfo(3, "SEVERE", ThermalSeverity.CRITICAL)
        )
        val result = safetyManager.evaluateSafety(metrics, defaultConfig)
        assertTrue(result is SafetyCheckResult.CutoffRequired)
        val reason = (result as SafetyCheckResult.CutoffRequired).reason
        assertTrue(reason.contains("Thermal Status limit reached"))
    }

    @Test
    fun testTemperatureCeilingCutoff() {
        val metrics = StressMetrics(
            batteryPct = 50,
            batteryTempC = 46.5f,
            isCharging = false,
            thermalStatus = ThermalStatusInfo(0, "NONE", ThermalSeverity.NORMAL)
        )
        val result = safetyManager.evaluateSafety(metrics, defaultConfig)
        assertTrue(result is SafetyCheckResult.CutoffRequired)
        val reason = (result as SafetyCheckResult.CutoffRequired).reason
        assertTrue(reason.contains("exceeded safety limit"))
    }

    @Test
    fun testCriticalLowBatteryCutoff() {
        val metrics = StressMetrics(
            batteryPct = 3,
            batteryTempC = 30.0f,
            isCharging = false,
            thermalStatus = ThermalStatusInfo(0, "NONE", ThermalSeverity.NORMAL)
        )
        val result = safetyManager.evaluateSafety(metrics, defaultConfig)
        assertTrue(result is SafetyCheckResult.CutoffRequired)
        val reason = (result as SafetyCheckResult.CutoffRequired).reason
        assertTrue(reason.contains("Critical battery level"))
    }
}
