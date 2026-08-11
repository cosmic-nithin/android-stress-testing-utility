package com.stresstest.utility.monitor

import android.net.TrafficStats
import android.os.Process

data class NetworkSnapshot(
    val rxBytes: Long,
    val txBytes: Long,
    val rxSpeedKbps: Float,
    val txSpeedKbps: Float
)

class NetworkMonitor {

    private val uid = Process.myUid()
    private var lastRxBytes: Long = 0
    private var lastTxBytes: Long = 0
    private var lastTimestampMs: Long = 0

    fun reset() {
        lastRxBytes = TrafficStats.getUidRxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0 else it }
        lastTxBytes = TrafficStats.getUidTxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0 else it }
        lastTimestampMs = System.currentTimeMillis()
    }

    fun sample(): NetworkSnapshot {
        val now = System.currentTimeMillis()
        val currentRx = TrafficStats.getUidRxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0 else it }
        val currentTx = TrafficStats.getUidTxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0 else it }

        if (lastTimestampMs == 0L) {
            lastTimestampMs = now
            lastRxBytes = currentRx
            lastTxBytes = currentTx
            return NetworkSnapshot(currentRx, currentTx, 0f, 0f)
        }

        val timeDiffSec = (now - lastTimestampMs) / 1000.0f
        val rxDiff = if (currentRx >= lastRxBytes) currentRx - lastRxBytes else 0L
        val txDiff = if (currentTx >= lastTxBytes) currentTx - lastTxBytes else 0L

        val rxSpeedKbps = if (timeDiffSec > 0) (rxDiff / 1024.0f) / timeDiffSec else 0f
        val txSpeedKbps = if (timeDiffSec > 0) (txDiff / 1024.0f) / timeDiffSec else 0f

        lastTimestampMs = now
        lastRxBytes = currentRx
        lastTxBytes = currentTx

        return NetworkSnapshot(
            rxBytes = currentRx,
            txBytes = currentTx,
            rxSpeedKbps = rxSpeedKbps,
            txSpeedKbps = txSpeedKbps
        )
    }
}
