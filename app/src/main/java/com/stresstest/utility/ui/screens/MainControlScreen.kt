package com.stresstest.utility.ui.screens

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresstest.utility.data.model.GpuPreset
import com.stresstest.utility.ui.components.ModuleToggleCard
import com.stresstest.utility.ui.theme.AccentCyan
import com.stresstest.utility.ui.theme.AccentOrange
import com.stresstest.utility.ui.theme.AccentRed
import com.stresstest.utility.ui.theme.DarkBackground
import com.stresstest.utility.ui.theme.SurfaceBorder
import com.stresstest.utility.ui.theme.SurfaceDark
import com.stresstest.utility.ui.theme.TextPrimary
import com.stresstest.utility.ui.theme.TextSecondary
import com.stresstest.utility.ui.viewmodel.StressViewModel

@Composable
fun MainControlScreen(
    viewModel: StressViewModel,
    onStartSessionRequested: () -> Unit,
    onStopSessionRequested: () -> Unit
) {
    val config by viewModel.stressConfig.collectAsState()
    val isSessionActive by viewModel.isSessionActive.collectAsState()
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var showCellularWarningDialog by remember { mutableStateOf(false) }

    val availableCores = remember { Runtime.getRuntime().availableProcessors() }
    val maxThreads = availableCores * 2

    // Check if on cellular network
    fun isCellularData(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val activeNet = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNet) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    fun handleStartClick() {
        if (isSessionActive) {
            onStopSessionRequested()
        } else {
            onStartSessionRequested()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "STRESS CONTROL",
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    val allEnabled = config.activeModuleNames().size == 5
                    viewModel.toggleAllModules(!allEnabled)
                },
                enabled = !isSessionActive,
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = if (config.activeModuleNames().size == 5) "Disable All" else "Select All",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. CPU Module
            ModuleToggleCard(
                title = "CPU Stress Engine",
                subtitle = "Pinned multi-threaded computation loops",
                icon = Icons.Default.Memory,
                isEnabled = config.isCpuEnabled,
                isInteractionEnabled = !isSessionActive,
                onToggle = { viewModel.updateCpuToggle(it) }
            ) {
                Text(
                    text = "Worker Threads: ${config.cpuConfig.threadCount} / $maxThreads (Cores: $availableCores)",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Slider(
                    value = config.cpuConfig.threadCount.toFloat(),
                    onValueChange = { viewModel.updateCpuConfig(it.toInt(), config.cpuConfig.dutyCyclePct) },
                    valueRange = 1f..maxThreads.toFloat(),
                    steps = maxThreads - 2,
                    enabled = !isSessionActive,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Duty Cycle: ${config.cpuConfig.dutyCyclePct}% (Busy / Idle ratio)",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Slider(
                    value = config.cpuConfig.dutyCyclePct.toFloat(),
                    onValueChange = { viewModel.updateCpuConfig(config.cpuConfig.threadCount, it.toInt()) },
                    valueRange = 10f..100f,
                    steps = 8,
                    enabled = !isSessionActive,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )
            }

            // 2. GPU Module
            ModuleToggleCard(
                title = "GPU Shader Engine",
                subtitle = "OpenGL ES 3.0 raymarched continuous renderer",
                icon = Icons.Default.Speed,
                isEnabled = config.isGpuEnabled,
                isInteractionEnabled = !isSessionActive,
                onToggle = { viewModel.updateGpuToggle(it) }
            ) {
                Text(
                    text = "Rendering Preset Complexity:",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GpuPreset.values().forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            RadioButton(
                                selected = config.gpuConfig.preset == preset,
                                onClick = { viewModel.updateGpuPreset(preset) },
                                enabled = !isSessionActive,
                                colors = RadioButtonDefaults.colors(selectedColor = AccentCyan)
                            )
                            Text(
                                text = preset.label,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // 3. Camera Module
            ModuleToggleCard(
                title = "Camera & ISP Engine",
                subtitle = "CameraX max resolution active preview stream",
                icon = Icons.Default.CameraAlt,
                isEnabled = config.isCameraEnabled,
                isInteractionEnabled = !isSessionActive,
                onToggle = { viewModel.updateCameraToggle(it) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = config.cameraConfig.useFrontCamera,
                        onCheckedChange = { viewModel.updateCameraConfig(it, config.cameraConfig.recordToFile) },
                        enabled = !isSessionActive
                    )
                    Text("Use Front Camera", fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = config.cameraConfig.recordToFile,
                        onCheckedChange = { viewModel.updateCameraConfig(config.cameraConfig.useFrontCamera, it) },
                        enabled = !isSessionActive
                    )
                    Text("Record Video to File (Storage I/O Stress)", fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // 4. Sensor Module
            ModuleToggleCard(
                title = "Sensor Suite Engine",
                subtitle = "FASTEST sampling rate on all available sensors",
                icon = Icons.Default.Sensors,
                isEnabled = config.isSensorEnabled,
                isInteractionEnabled = !isSessionActive,
                onToggle = { viewModel.updateSensorToggle(it) }
            )

            // 5. Network Module
            ModuleToggleCard(
                title = "Network Radio Engine",
                subtitle = "Concurrent HTTP GET/POST continuous streams",
                icon = Icons.Default.Wifi,
                isEnabled = config.isNetworkEnabled,
                isInteractionEnabled = !isSessionActive,
                onToggle = { viewModel.updateNetworkToggle(it) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = config.networkConfig.enableDownload,
                        onCheckedChange = {
                            viewModel.updateNetworkConfig(
                                it, config.networkConfig.enableUpload,
                                config.networkConfig.downloadUrl, config.networkConfig.uploadUrl,
                                config.networkConfig.concurrency, config.networkConfig.payloadSizeMb
                            )
                        },
                        enabled = !isSessionActive
                    )
                    Text("Download Stream", fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.width(16.dp))
                    Checkbox(
                        checked = config.networkConfig.enableUpload,
                        onCheckedChange = {
                            viewModel.updateNetworkConfig(
                                config.networkConfig.enableDownload, it,
                                config.networkConfig.downloadUrl, config.networkConfig.uploadUrl,
                                config.networkConfig.concurrency, config.networkConfig.payloadSizeMb
                            )
                        },
                        enabled = !isSessionActive
                    )
                    Text("Upload Stream", fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                }

                Text(
                    text = "Parallel Request Streams: ${config.networkConfig.concurrency}",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Slider(
                    value = config.networkConfig.concurrency.toFloat(),
                    onValueChange = {
                        viewModel.updateNetworkConfig(
                            config.networkConfig.enableDownload, config.networkConfig.enableUpload,
                            config.networkConfig.downloadUrl, config.networkConfig.uploadUrl,
                            it.toInt(), config.networkConfig.payloadSizeMb
                        )
                    },
                    valueRange = 1f..8f,
                    steps = 6,
                    enabled = !isSessionActive,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = config.networkConfig.downloadUrl,
                    onValueChange = {
                        viewModel.updateNetworkConfig(
                            config.networkConfig.enableDownload, config.networkConfig.enableUpload,
                            it, config.networkConfig.uploadUrl,
                            config.networkConfig.concurrency, config.networkConfig.payloadSizeMb
                        )
                    },
                    label = { Text("Download Endpoint URL") },
                    enabled = !isSessionActive,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentCyan)
                )
            }

            // 6. Safety & Cutoff Config
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(12.dp))
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = AccentOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAFETY AUTO-CUTOFF CONFIG",
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Battery Temperature Limit: ${config.sessionConfig.maxTempCeilingC.toInt()}°C",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Slider(
                    value = config.sessionConfig.maxTempCeilingC,
                    onValueChange = {
                        viewModel.updateSessionConfig(
                            config.sessionConfig.durationMinutes,
                            it,
                            config.sessionConfig.lowBatteryGuardPct
                        )
                    },
                    valueRange = 40f..55f,
                    steps = 14,
                    enabled = !isSessionActive,
                    colors = SliderDefaults.colors(thumbColor = AccentOrange, activeTrackColor = AccentOrange)
                )

                Text(
                    text = "Scheduled Session Duration:",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(0 to "Indefinite", 15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h").forEach { (mins, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = config.sessionConfig.durationMinutes == mins,
                                onClick = {
                                    viewModel.updateSessionConfig(
                                        mins,
                                        config.sessionConfig.maxTempCeilingC,
                                        config.sessionConfig.lowBatteryGuardPct
                                    )
                                },
                                enabled = !isSessionActive,
                                colors = RadioButtonDefaults.colors(selectedColor = AccentOrange)
                            )
                            Text(text = label, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Start / Stop Session Action Button
        Button(
            onClick = { handleStartClick() },
            enabled = isSessionActive || config.activeModuleNames().isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSessionActive) AccentRed else AccentCyan,
                contentColor = if (isSessionActive) TextPrimary else DarkBackground
            )
        ) {
            Icon(
                imageVector = if (isSessionActive) Icons.Default.PlayArrow else Icons.Default.PlayArrow,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSessionActive) {
                    "STOP STRESS SESSION (${config.activeModuleNames().joinToString(", ")})"
                } else {
                    "START STRESS SESSION (${config.activeModuleNames().joinToString(", ")})"
                },
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showCellularWarningDialog) {
        AlertDialog(
            onDismissRequest = { showCellularWarningDialog = false },
            title = { Text("Cellular Data Warning") },
            text = {
                Text(
                    "You are running the Network Stress module on a Mobile Cellular connection. This will consume high mobile data traffic. Continue?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCellularWarningDialog = false
                        onStartSessionRequested()
                    }
                ) {
                    Text("Continue", color = AccentOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCellularWarningDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
