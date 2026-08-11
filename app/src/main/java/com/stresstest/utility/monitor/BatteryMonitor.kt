package com.stresstest.utility.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

data class BatterySnapshot(
    val levelPct: Int,
    val tempC: Float,
    val isCharging: Boolean,
    val currentDrawMa: Float
)

class BatteryMonitor(private val context: Context) {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private var lastSnapshot = BatterySnapshot(0, 0f, false, 0f)
    private var receiver: BroadcastReceiver? = null

    fun startMonitoring(onSnapshotUpdate: (BatterySnapshot) -> Unit) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        receiver = object : BroadcastReceiver() {
            override fun onReceive(cntx: Context?, intent: Intent?) {
                intent?.let {
                    val snapshot = parseBatteryIntent(it)
                    lastSnapshot = snapshot
                    onSnapshotUpdate(snapshot)
                }
            }
        }
        context.registerReceiver(receiver, filter)
    }

    fun stopMonitoring() {
        receiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                // Ignore if not registered
            }
            receiver = null
        }
    }

    fun getSnapshot(): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return if (intent != null) {
            parseBatteryIntent(intent)
        } else {
            lastSnapshot
        }
    }

    private fun parseBatteryIntent(intent: Intent): BatterySnapshot {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val levelPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempC = rawTemp / 10.0f

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL ||
                plugged > 0

        // Current draw in microamperes
        var currentMicroAmps = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        if (currentMicroAmps == Int.MIN_VALUE || currentMicroAmps == 0) {
            currentMicroAmps = 0
        }
        val currentDrawMa = currentMicroAmps / 1000.0f

        return BatterySnapshot(
            levelPct = levelPct,
            tempC = tempC,
            isCharging = isCharging,
            currentDrawMa = currentDrawMa
        )
    }
}
