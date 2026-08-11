package com.stresstest.utility.data.model

enum class GpuPreset(val label: String, val iterations: Int) {
    LOW("Low", 15),
    MEDIUM("Medium", 40),
    HIGH("High", 80),
    ULTRA("Ultra", 150)
}

data class CpuConfig(
    val threadCount: Int = Runtime.getRuntime().availableProcessors(),
    val dutyCyclePct: Int = 100 // 10% to 100%
)

data class GpuConfig(
    val preset: GpuPreset = GpuPreset.HIGH,
    val uncappedFps: Boolean = true
)

data class CameraConfig(
    val useFrontCamera: Boolean = false,
    val recordToFile: Boolean = false
)

data class SensorConfig(
    val enableAllAvailable: Boolean = true
)

data class NetworkConfig(
    val enableDownload: Boolean = true,
    val enableUpload: Boolean = true,
    val downloadUrl: String = "https://httpbin.org/bytes/5000000",
    val uploadUrl: String = "https://httpbin.org/post",
    val concurrency: Int = 4,
    val payloadSizeMb: Int = 10
)

data class SessionConfig(
    val durationMinutes: Int = 0, // 0 = indefinite
    val maxTempCeilingC: Float = 45.0f,
    val lowBatteryGuardPct: Int = 15
)

data class StressConfig(
    val isCpuEnabled: Boolean = true,
    val isGpuEnabled: Boolean = true,
    val isCameraEnabled: Boolean = true,
    val isSensorEnabled: Boolean = true,
    val isNetworkEnabled: Boolean = true,
    val cpuConfig: CpuConfig = CpuConfig(),
    val gpuConfig: GpuConfig = GpuConfig(),
    val cameraConfig: CameraConfig = CameraConfig(),
    val sensorConfig: SensorConfig = SensorConfig(),
    val networkConfig: NetworkConfig = NetworkConfig(),
    val sessionConfig: SessionConfig = SessionConfig()
) {
    fun activeModuleNames(): List<String> {
        val list = mutableListOf<String>()
        if (isCpuEnabled) list.add("CPU")
        if (isGpuEnabled) list.add("GPU")
        if (isCameraEnabled) list.add("Camera")
        if (isSensorEnabled) list.add("Sensors")
        if (isNetworkEnabled) list.add("Network")
        return list
    }
}
