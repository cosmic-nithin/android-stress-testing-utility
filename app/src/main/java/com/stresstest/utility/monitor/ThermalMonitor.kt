package com.stresstest.utility.monitor

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.stresstest.utility.data.model.ThermalStatusInfo

class ThermalMonitor(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var listener: Any? = null

    fun startMonitoring(onStatusChanged: (ThermalStatusInfo) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
                val info = ThermalStatusInfo.fromStatusCode(status)
                onStatusChanged(info)
            }
            listener = thermalListener
            try {
                powerManager.addThermalStatusListener(thermalListener)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        // Emit initial status
        onStatusChanged(getCurrentStatus())
    }

    fun stopMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (listener as? PowerManager.OnThermalStatusChangedListener)?.let {
                try {
                    powerManager.removeThermalStatusListener(it)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            listener = null
        }
    }

    fun getCurrentStatus(): ThermalStatusInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ThermalStatusInfo.fromStatusCode(powerManager.currentThermalStatus)
        } else {
            ThermalStatusInfo.fromStatusCode(0) // Default NORMAL for older Android
        }
    }
}
