package com.stresstest.utility.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stresstest.utility.StressApplication
import com.stresstest.utility.data.model.CameraConfig
import com.stresstest.utility.data.model.CpuConfig
import com.stresstest.utility.data.model.GpuConfig
import com.stresstest.utility.data.model.GpuPreset
import com.stresstest.utility.data.model.NetworkConfig
import com.stresstest.utility.data.model.SensorConfig
import com.stresstest.utility.data.model.SessionConfig
import com.stresstest.utility.data.model.SessionHistoryItem
import com.stresstest.utility.data.model.StressConfig
import com.stresstest.utility.data.model.StressMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class StressViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<StressApplication>()
    private val engine = app.stressEngine
    private val repository = app.sessionRepository

    private val _stressConfig = MutableStateFlow(StressConfig())
    val stressConfig: StateFlow<StressConfig> = _stressConfig.asStateFlow()

    val isSessionActive: StateFlow<Boolean> = engine.isSessionActive
    val metrics: StateFlow<StressMetrics> = engine.metricsState
    val cutoffEvent: StateFlow<String?> = engine.cutoffEvent

    private val _historyItems = MutableStateFlow<List<SessionHistoryItem>>(emptyList())
    val historyItems: StateFlow<List<SessionHistoryItem>> = _historyItems.asStateFlow()

    private val _chartHistory = MutableStateFlow<List<StressMetrics>>(emptyList())
    val chartHistory: StateFlow<List<StressMetrics>> = _chartHistory.asStateFlow()

    init {
        refreshHistory()
        viewModelScope.launch {
            isSessionActive.collect { active ->
                if (!active) {
                    // Retain existing chart history or clear when a new session starts
                } else {
                    _chartHistory.value = listOf(metrics.value)
                }
            }
        }
        viewModelScope.launch {
            metrics.collect { newMetric ->
                if (isSessionActive.value) {
                    val currentList = _chartHistory.value.toMutableList()
                    if (currentList.isEmpty() || currentList.last().timestampMs != newMetric.timestampMs) {
                        currentList.add(newMetric)
                        // Keep last 300 samples (5 minutes) for smooth line chart rendering
                        if (currentList.size > 300) {
                            currentList.removeAt(0)
                        }
                        _chartHistory.value = currentList
                    }
                }
            }
        }
    }

    fun updateCpuToggle(enabled: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(isCpuEnabled = enabled)
    }

    fun updateCpuConfig(threadCount: Int, dutyCyclePct: Int) {
        val newCpu = _stressConfig.value.cpuConfig.copy(
            threadCount = threadCount,
            dutyCyclePct = dutyCyclePct
        )
        _stressConfig.value = _stressConfig.value.copy(cpuConfig = newCpu)
    }

    fun updateGpuToggle(enabled: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(isGpuEnabled = enabled)
    }

    fun updateGpuPreset(preset: GpuPreset) {
        val newGpu = _stressConfig.value.gpuConfig.copy(preset = preset)
        _stressConfig.value = _stressConfig.value.copy(gpuConfig = newGpu)
    }

    fun updateCameraToggle(enabled: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(isCameraEnabled = enabled)
    }

    fun updateCameraConfig(useFront: Boolean, recordToFile: Boolean) {
        val newCam = _stressConfig.value.cameraConfig.copy(
            useFrontCamera = useFront,
            recordToFile = recordToFile
        )
        _stressConfig.value = _stressConfig.value.copy(cameraConfig = newCam)
    }

    fun updateSensorToggle(enabled: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(isSensorEnabled = enabled)
    }

    fun updateNetworkToggle(enabled: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(isNetworkEnabled = enabled)
    }

    fun updateNetworkConfig(
        download: Boolean,
        upload: Boolean,
        downloadUrl: String,
        uploadUrl: String,
        concurrency: Int,
        payloadSizeMb: Int
    ) {
        val newNet = _stressConfig.value.networkConfig.copy(
            enableDownload = download,
            enableUpload = upload,
            downloadUrl = downloadUrl,
            uploadUrl = uploadUrl,
            concurrency = concurrency,
            payloadSizeMb = payloadSizeMb
        )
        _stressConfig.value = _stressConfig.value.copy(networkConfig = newNet)
    }

    fun updateSessionConfig(durationMins: Int, maxTempC: Float, lowBatteryPct: Int) {
        val newSession = _stressConfig.value.sessionConfig.copy(
            durationMinutes = durationMins,
            maxTempCeilingC = maxTempC,
            lowBatteryGuardPct = lowBatteryPct
        )
        _stressConfig.value = _stressConfig.value.copy(sessionConfig = newSession)
    }

    fun toggleAllModules(enable: Boolean) {
        _stressConfig.value = _stressConfig.value.copy(
            isCpuEnabled = enable,
            isGpuEnabled = enable,
            isCameraEnabled = enable,
            isSensorEnabled = enable,
            isNetworkEnabled = enable
        )
    }

    fun clearChartHistory() {
        _chartHistory.value = emptyList()
    }

    fun refreshHistory() {
        viewModelScope.launch {
            _historyItems.value = repository.getPastSessions()
        }
    }

    fun shareLogFile(file: File) {
        repository.shareSessionFile(file)
    }

    fun deleteLogFile(file: File) {
        repository.deleteSessionFile(file)
        refreshHistory()
    }

    fun dismissCutoffEvent() {
        engine.clearCutoffEvent()
    }
}
