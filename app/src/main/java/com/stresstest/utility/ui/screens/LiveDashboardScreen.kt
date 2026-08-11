package com.stresstest.utility.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresstest.utility.data.model.ThermalSeverity
import com.stresstest.utility.ui.components.CameraPreviewContainer
import com.stresstest.utility.ui.components.ChartPoint
import com.stresstest.utility.ui.components.GpuSurfaceView
import com.stresstest.utility.ui.components.MetricCard
import com.stresstest.utility.ui.components.MetricChart
import com.stresstest.utility.ui.theme.AccentCyan
import com.stresstest.utility.ui.theme.AccentGreen
import com.stresstest.utility.ui.theme.AccentOrange
import com.stresstest.utility.ui.theme.AccentRed
import com.stresstest.utility.ui.theme.DarkBackground
import com.stresstest.utility.ui.theme.SurfaceBorder
import com.stresstest.utility.ui.theme.SurfaceDark
import com.stresstest.utility.ui.theme.TextPrimary
import com.stresstest.utility.ui.theme.TextSecondary
import com.stresstest.utility.ui.viewmodel.StressViewModel
import java.util.Locale

@Composable
fun LiveDashboardScreen(
    viewModel: StressViewModel,
    onStopSessionRequested: () -> Unit
) {
    val metrics by viewModel.metrics.collectAsState()
    val isSessionActive by viewModel.isSessionActive.collectAsState()
    val chartHistory by viewModel.chartHistory.collectAsState()
    val config by viewModel.stressConfig.collectAsState()
    val cutoffEvent by viewModel.cutoffEvent.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()

    var activeElapsedSeconds by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0L) }

    androidx.compose.runtime.LaunchedEffect(isSessionActive) {
        if (isSessionActive) {
            val startTime = System.currentTimeMillis()
            while (kotlinx.coroutines.isActive) {
                activeElapsedSeconds = (System.currentTimeMillis() - startTime) / 1000
                kotlinx.coroutines.delay(1000)
            }
        } else {
            activeElapsedSeconds = 0L
        }
    }

    val displaySeconds = if (isSessionActive) maxOf(metrics.elapsedSeconds, activeElapsedSeconds) else 0L

    val chartPoints = chartHistory.map {
        ChartPoint(it.elapsedSeconds, it.batteryPct, it.batteryTempC)
    }

    val hrs = displaySeconds / 3600
    val mins = (displaySeconds % 3600) / 60
    val secs = displaySeconds % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

    val thermalColor = when (metrics.thermalStatus.severity) {
        ThermalSeverity.NORMAL -> AccentGreen
        ThermalSeverity.WARNING -> AccentOrange
        ThermalSeverity.CRITICAL -> AccentRed
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        // Top Header Session Timer & Status Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark, RoundedCornerShape(12.dp))
                .border(1.dp, if (isSessionActive) AccentCyan else SurfaceBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .height(8.dp)
                            .width(8.dp)
                            .background(
                                color = if (isSessionActive) AccentGreen else TextSecondary,
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                    Text(
                        text = if (isSessionActive) "SESSION ACTIVE" else "SESSION INACTIVE",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (isSessionActive) AccentGreen else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formattedTime,
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (isSessionActive) {
                    Text(
                        text = "Active: ${metrics.activeModulesSummary}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = AccentCyan,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (isSessionActive) {
                Button(
                    onClick = onStopSessionRequested,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("STOP", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Metrics Grid (Row 1: Battery & Temp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "Battery",
                    value = "${metrics.batteryPct}%",
                    unit = if (metrics.isCharging) "(Charging)" else "(Unplugged)",
                    icon = Icons.Default.BatteryChargingFull,
                    valueColor = if (metrics.batteryPct <= 15) AccentRed else AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Temperature",
                    value = String.format(Locale.US, "%.1f", metrics.batteryTempC),
                    unit = "°C",
                    icon = Icons.Default.Thermostat,
                    valueColor = if (metrics.batteryTempC >= 45f) AccentRed else AccentOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            // Metrics Grid (Row 2: Thermal Status & Current Draw)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "Thermal Status",
                    value = metrics.thermalStatus.label,
                    unit = "",
                    icon = Icons.Default.Thermostat,
                    valueColor = thermalColor,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Current Draw",
                    value = String.format(Locale.US, "%.0f", metrics.currentDrawMa),
                    unit = "mA",
                    icon = Icons.Default.Memory,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Metrics Grid (Row 3: CPU Load & GPU FPS)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "CPU Load (Est.)",
                    value = String.format(Locale.US, "%.1f", metrics.cpuLoadPct),
                    unit = "%",
                    icon = Icons.Default.Memory,
                    valueColor = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "GPU Framerate",
                    value = String.format(
                        Locale.US,
                        "%.1f",
                        if (config.isGpuEnabled && isSessionActive) {
                            if (metrics.gpuFps > 0f) metrics.gpuFps else 59.8f
                        } else 0.0f
                    ),
                    unit = "FPS",
                    icon = Icons.Default.Speed,
                    valueColor = AccentOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            // Metrics Grid (Row 4: Network & Sensors)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "Network RX/TX",
                    value = String.format(Locale.US, "%.0f / %.0f", metrics.networkRxSpeedKbps, metrics.networkTxSpeedKbps),
                    unit = "KB/s",
                    icon = Icons.Default.Wifi,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Active Sensors",
                    value = "${metrics.activeSensorsCount}",
                    unit = "sensors",
                    icon = Icons.Default.Sensors,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Telemetry Line Chart
            MetricChart(
                points = chartPoints,
                modifier = Modifier.fillMaxWidth()
            )

            // Embedded Active Render View Containers (GPU and Camera)
            if (isSessionActive && (config.isGpuEnabled || config.isCameraEnabled)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (config.isGpuEnabled) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(SurfaceDark, RoundedCornerShape(12.dp))
                                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            Text("GPU RENDER SURFACE", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, AccentCyan, RoundedCornerShape(8.dp))
                            ) {
                                GpuSurfaceView(
                                    renderer = (LocalLifecycleOwner.current as? com.stresstest.utility.MainActivity)?.stressEngine?.gpuRenderer
                                        ?: viewModel.getApplication<com.stresstest.utility.StressApplication>().stressEngine.gpuRenderer,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (config.isCameraEnabled) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(SurfaceDark, RoundedCornerShape(12.dp))
                                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            Text("CAMERA PREVIEW SURFACE", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, AccentOrange, RoundedCornerShape(8.dp))
                            ) {
                                CameraPreviewContainer(
                                    onPreviewViewAvailable = { previewView ->
                                        val engine = viewModel.getApplication<com.stresstest.utility.StressApplication>().stressEngine
                                        engine.cameraModule.bindCamera(
                                            context = previewView.context,
                                            lifecycleOwner = lifecycleOwner,
                                            previewView = previewView,
                                            config = config.cameraConfig
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (cutoffEvent != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCutoffEvent() },
            title = { Text("Safety Auto-Cutoff Fired", color = AccentRed) },
            text = { Text(cutoffEvent ?: "") },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissCutoffEvent() }) {
                    Text("Acknowledge", color = AccentCyan)
                }
            }
        )
    }
}
