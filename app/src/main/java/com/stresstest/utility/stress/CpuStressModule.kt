package com.stresstest.utility.stress

import com.stresstest.utility.data.model.CpuConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.security.MessageDigest
import kotlin.math.sqrt

class CpuStressModule {

    private var workersJob: Job? = null
    @Volatile private var isRunning = false

    fun start(config: CpuConfig, scope: CoroutineScope) {
        stop()
        isRunning = true

        workersJob = scope.launch(Dispatchers.Default) {
            val numThreads = config.threadCount.coerceAtLeast(1)
            val dutyCycle = config.dutyCyclePct.coerceIn(10, 100)

            val jobs = List(numThreads) { threadIndex ->
                launch {
                    val digest = MessageDigest.getInstance("SHA-256")
                    var counter = threadIndex.toLong()

                    while (isActive && isRunning) {
                        if (dutyCycle == 100) {
                            // 100% duty cycle - tight computational loop
                            for (i in 0 until 50_000) {
                                counter++
                                digest.update(counter.toByte())
                                val primeCheck = isPrime(counter % 100_000)
                                if (primeCheck && counter % 7 == 0L) {
                                    digest.digest()
                                }
                            }
                            ensureActive()
                            kotlinx.coroutines.yield()
                        } else {
                            // Partial duty cycle (e.g. 80ms busy, 20ms idle per 100ms frame)
                            val frameTimeMs = 100L
                            val busyTimeMs = (frameTimeMs * dutyCycle) / 100L
                            val idleTimeMs = frameTimeMs - busyTimeMs

                            val startTime = System.currentTimeMillis()
                            while (System.currentTimeMillis() - startTime < busyTimeMs && isActive) {
                                for (i in 0 until 2_000) {
                                    counter++
                                    digest.update(counter.toByte())
                                    isPrime(counter % 50_000)
                                }
                            }
                            if (idleTimeMs > 0 && isActive) {
                                delay(idleTimeMs)
                            }
                        }
                    }
                }
            }
            jobs.forEach { it.join() }
        }
    }

    fun stop() {
        isRunning = false
        workersJob?.cancel()
        workersJob = null
    }

    private fun isPrime(n: Long): Boolean {
        if (n <= 1) return false
        if (n <= 3) return true
        if (n % 2 == 0L || n % 3 == 0L) return false
        var i = 5L
        while (i * i <= n) {
            if (n % i == 0L || n % (i + 2) == 0L) return false
            i += 6
        }
        return true
    }
}
