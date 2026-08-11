package com.stresstest.utility.stress

import android.content.Context
import com.stresstest.utility.data.logger.CsvLogger
import com.stresstest.utility.data.model.StressConfig
import com.stresstest.utility.data.model.StressMetrics
import com.stresstest.utility.monitor.BatteryMonitor
import com.stresstest.utility.monitor.CpuUsageMonitor
import com.stresstest.utility.monitor.NetworkMonitor
import com.stresstest.utility.monitor.ThermalMonitor
import com.stresstest.utility.service.SafetyCheckResult
import com.stresstest.utility.service.SafetyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class StressEngine(private val context: Context) {

    private val engineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    val cpuModule = CpuStressModule()
    val gpuRenderer = GpuStressRenderer()
    val cameraModule = CameraStressModule()
    val sensorModule = SensorStressModule(context)
    val networkModule = NetworkStressModule()

    private val batteryMonitor = BatteryMonitor(context)
    private val thermalMonitor = ThermalMonitor(context)
    private val cpuMonitor = CpuUsageMonitor()
    private val networkMonitor = NetworkMonitor()

    private val csvLogger = CsvLogger(context)
    private val safetyManager = SafetyManager()

    private val _metricsState = MutableStateFlow(StressMetrics())
    val metricsState: StateFlow<StressMetrics> = _metricsState.asStateFlow()

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _cutoffEvent = MutableStateFlow<String?>(null)
    val cutoffEvent: StateFlow<String?> = _cutoffEvent.asStateFlow()

    private var monitorJob: Job? = null
    private var sessionStartTimeMs = 0L
    var activeConfig = StressConfig()
        private set

    fun startSession(config: StressConfig): File {
        stopSession()

        activeConfig = config
        _cutoffEvent.value = null
        sessionStartTimeMs = System.currentTimeMillis()
        val logFile = csvLogger.startNewSession()

        // Start Monitors
        batteryMonitor.startMonitoring {}
        thermalMonitor.startMonitoring {}
        networkMonitor.reset()

        // Start Enabled Stress Modules
        if (config.isCpuEnabled) {
            cpuModule.start(config.cpuConfig, engineScope)
        }
        if (config.isGpuEnabled) {
            gpuRenderer.currentPreset = config.gpuConfig.preset
        }
        if (config.isSensorEnabled) {
            sensorModule.start()
        }
        if (config.isNetworkEnabled) {
            networkModule.start(config.networkConfig, engineScope)
        }

        // Populate initial metrics snapshot synchronously at T=0
        val initBattery = batteryMonitor.getSnapshot()
        val initThermal = thermalMonitor.getCurrentStatus()
        val initCpu = cpuMonitor.getCpuUsageEstimate(config.isCpuEnabled, config.cpuConfig.dutyCyclePct)
        val initNet = networkMonitor.sample()
        val activeStr = config.activeModuleNames().joinToString(" + ")

        _isSessionActive.value = true
        val initialMetrics = StressMetrics(
            timestampMs = sessionStartTimeMs,
            elapsedSeconds = 0,
            batteryPct = initBattery.levelPct,
            batteryTempC = initBattery.tempC,
            isCharging = initBattery.isCharging,
            currentDrawMa = initBattery.currentDrawMa,
            thermalStatus = initThermal,
            cpuLoadPct = initCpu,
            gpuFps = 0.0f,
            networkBytesSent = initNet.txBytes,
            networkBytesReceived = initNet.rxBytes,
            networkRxSpeedKbps = 0.0f,
            networkTxSpeedKbps = 0.0f,
            activeSensorsCount = if (config.isSensorEnabled) sensorModule.registeredSensorsCount else 0,
            activeModulesSummary = activeStr.ifEmpty { "None" }
        )
        _metricsState.value = initialMetrics
        csvLogger.logSample(initialMetrics)

        // 1 Hz Telemetry & Safety Check Loop
        monitorJob = engineScope.launch(Dispatchers.Main.immediate) {
            while (isActive && _isSessionActive.value) {
                try {
                    val now = System.currentTimeMillis()
                    val elapsedSec = (now - sessionStartTimeMs) / 1000

                    // Session Duration Cutoff Check
                    if (config.sessionConfig.durationMinutes > 0) {
                        val maxSec = config.sessionConfig.durationMinutes * 60L
                        if (elapsedSec >= maxSec) {
                            _cutoffEvent.value = "Session completed scheduled duration of ${config.sessionConfig.durationMinutes} min."
                            stopSession()
                            break
                        }
                    }

                    // Sample Telemetry Safely
                    val batterySnap = try { batteryMonitor.getSnapshot() } catch (e: Exception) { com.stresstest.utility.monitor.BatterySnapshot(0, 0f, false, 0f) }
                    val thermalInfo = try { thermalMonitor.getCurrentStatus() } catch (e: Exception) { com.stresstest.utility.data.model.ThermalStatusInfo.fromStatusCode(0) }
                    val cpuLoad = try { cpuMonitor.getCpuUsageEstimate(config.isCpuEnabled, config.cpuConfig.dutyCyclePct) } catch (e: Exception) { 0.0f }
                    val networkSnap = try { networkMonitor.sample() } catch (e: Exception) { com.stresstest.utility.monitor.NetworkSnapshot(0, 0, 0f, 0f) }
                    val activeModulesStr = config.activeModuleNames().joinToString(" + ")

                    val metrics = StressMetrics(
                        timestampMs = now,
                        elapsedSeconds = elapsedSec,
                        batteryPct = batterySnap.levelPct,
                        batteryTempC = batterySnap.tempC,
                        isCharging = batterySnap.isCharging,
                        currentDrawMa = batterySnap.currentDrawMa,
                        thermalStatus = thermalInfo,
                        cpuLoadPct = cpuLoad,
                        gpuFps = if (config.isGpuEnabled) gpuRenderer.currentFps else 0.0f,
                        networkBytesSent = networkSnap.txBytes,
                        networkBytesReceived = networkSnap.rxBytes,
                        networkRxSpeedKbps = networkSnap.rxSpeedKbps,
                        networkTxSpeedKbps = networkSnap.txSpeedKbps,
                        activeSensorsCount = if (config.isSensorEnabled) sensorModule.registeredSensorsCount else 0,
                        activeModulesSummary = activeModulesStr.ifEmpty { "None" }
                    )

                    _metricsState.value = metrics
                    csvLogger.logSample(metrics)

                    // Safety Evaluation
                    val safetyCheck = safetyManager.evaluateSafety(metrics, config.sessionConfig)
                    if (safetyCheck is SafetyCheckResult.CutoffRequired) {
                        _cutoffEvent.value = "AUTO-CUTOFF TRIGGERED: ${safetyCheck.reason}"
                        stopSession()
                        break
                    }
                } catch (e: Exception) {
                    android.util.Log.e("StressEngine", "Error in monitor loop tick", e)
                }

                delay(1000)
            }
        }

        return logFile
    }

    fun stopSession() {
        if (!_isSessionActive.value) return

        _isSessionActive.value = false
        monitorJob?.cancel()
        monitorJob = null

        cpuModule.stop()
        cameraModule.unbindCamera()
        sensorModule.stop()
        networkModule.stop()

        batteryMonitor.stopMonitoring()
        thermalMonitor.stopMonitoring()

        csvLogger.closeSession()
    }

    fun clearCutoffEvent() {
        _cutoffEvent.value = null
    }
}
