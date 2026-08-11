package com.stresstest.utility

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.stresstest.utility.service.StressForegroundService
import com.stresstest.utility.stress.StressEngine
import com.stresstest.utility.ui.components.RequestPermissions
import com.stresstest.utility.ui.screens.LiveDashboardScreen
import com.stresstest.utility.ui.screens.MainControlScreen
import com.stresstest.utility.ui.screens.SessionHistoryScreen
import com.stresstest.utility.ui.theme.AccentCyan
import com.stresstest.utility.ui.theme.DarkBackground
import com.stresstest.utility.ui.theme.StressTestingUtilityTheme
import com.stresstest.utility.ui.theme.SurfaceBorder
import com.stresstest.utility.ui.theme.SurfaceDark
import com.stresstest.utility.ui.theme.TextSecondary
import com.stresstest.utility.ui.viewmodel.StressViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: StressViewModel by viewModels()

    val stressEngine: StressEngine
        get() = (application as StressApplication).stressEngine

    private var foregroundService: StressForegroundService? = null
    private var isBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as StressForegroundService.LocalBinder
            foregroundService = binder.getService()
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            foregroundService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bind service
        Intent(this, StressForegroundService::class.java).also { intent ->
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }

        setContent {
            StressTestingUtilityTheme {
                RequestPermissions {
                    // Permissions granted callback
                }
                MainAppStructure(
                    viewModel = viewModel,
                    onStartSession = {
                        startStressSession()
                    },
                    onStopSession = {
                        stopStressSession()
                    }
                )
            }
        }
    }

    private fun startStressSession() {
        val config = viewModel.stressConfig.value
        val intent = Intent(this, StressForegroundService::class.java)
        startForegroundService(intent)
        if (foregroundService != null) {
            foregroundService?.startStressSession(config)
        } else {
            stressEngine.startSession(config)
        }
    }

    private fun stopStressSession() {
        foregroundService?.stopStressSession()
    }

    override fun onDestroy() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        super.onDestroy()
    }
}

@Composable
fun MainAppStructure(
    viewModel: StressViewModel,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isSessionActive by viewModel.isSessionActive.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                contentColor = AccentCyan
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(imageVector = Icons.Default.Tune, contentDescription = null) },
                    label = { Text("Control", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentCyan,
                        selectedTextColor = AccentCyan,
                        indicatorColor = SurfaceBorder
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(imageVector = Icons.Default.Assessment, contentDescription = null) },
                    label = { Text("Dashboard", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentCyan,
                        selectedTextColor = AccentCyan,
                        indicatorColor = SurfaceBorder
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(imageVector = Icons.Default.History, contentDescription = null) },
                    label = { Text("Logs", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentCyan,
                        selectedTextColor = AccentCyan,
                        indicatorColor = SurfaceBorder
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DarkBackground)
        ) {
            when (selectedTab) {
                0 -> MainControlScreen(
                    viewModel = viewModel,
                    onStartSessionRequested = {
                        onStartSession()
                        selectedTab = 1 // Switch to dashboard automatically when starting
                    },
                    onStopSessionRequested = {
                        onStopSession()
                    }
                )
                1 -> LiveDashboardScreen(
                    viewModel = viewModel,
                    onStopSessionRequested = {
                        onStopSession()
                    }
                )
                2 -> SessionHistoryScreen(
                    viewModel = viewModel
                )
            }
        }
    }
}
