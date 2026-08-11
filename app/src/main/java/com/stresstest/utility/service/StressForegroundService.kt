package com.stresstest.utility.service

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.stresstest.utility.StressApplication
import com.stresstest.utility.data.model.StressConfig
import com.stresstest.utility.stress.StressEngine
import com.stresstest.utility.util.NotificationUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class StressForegroundService : Service() {

    private val binder = LocalBinder()
    private var wakeLock: PowerManager.WakeLock? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isStarted = false

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == NotificationUtils.ACTION_STOP) {
                stopStressSession()
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): StressForegroundService = this@StressForegroundService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        NotificationUtils.createNotificationChannel(this)

        val filter = IntentFilter(NotificationUtils.ACTION_STOP)
        ContextCompat.registerReceiver(
            this,
            stopReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Observe metrics to update notification
        val engine = (application as StressApplication).stressEngine
        serviceScope.launch {
            engine.metricsState.collectLatest { metrics ->
                if (isStarted) {
                    val notification = NotificationUtils.buildNotification(this@StressForegroundService, metrics)
                    val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(NotificationUtils.NOTIFICATION_ID, notification)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == NotificationUtils.ACTION_STOP) {
            stopStressSession()
            return START_NOT_STICKY
        }
        val engine = (application as StressApplication).stressEngine
        val config = engine.activeConfig
        promoteToForeground(config)
        return START_STICKY
    }

    fun startStressSession(config: StressConfig) {
        promoteToForeground(config)

        val engine = (application as StressApplication).stressEngine
        if (!engine.isSessionActive.value) {
            engine.startSession(config)
        }
    }

    private fun promoteToForeground(config: StressConfig) {
        val engine = (application as StressApplication).stressEngine
        val metrics = engine.metricsState.value
        val notification = NotificationUtils.buildNotification(this, metrics)

        // Foreground Service Types for Android 14+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            if (config.isCameraEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            }
            startForeground(NotificationUtils.NOTIFICATION_ID, notification, serviceType)
        } else {
            startForeground(NotificationUtils.NOTIFICATION_ID, notification)
        }

        // Acquire WakeLock
        if (wakeLock == null) {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "StressUtility::SessionWakeLock")
            wakeLock?.acquire(24 * 60 * 60 * 1000L) // max 24h
        }

        isStarted = true
    }

    fun stopStressSession() {
        val engine = (application as StressApplication).stressEngine
        engine.stopSession()

        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
        isStarted = false

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(stopReceiver)
        } catch (e: Exception) {
            // Ignore
        }
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
        super.onDestroy()
    }
}
