package com.stresstest.utility.stress

import com.stresstest.utility.data.model.NetworkConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.util.concurrent.TimeUnit

class NetworkStressModule {

    private var networkJob: Job? = null
    @Volatile private var isRunning = false

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun start(config: NetworkConfig, scope: CoroutineScope) {
        stop()
        isRunning = true

        networkJob = scope.launch(Dispatchers.IO) {
            val concurrency = config.concurrency.coerceIn(1, 8)
            val jobs = mutableListOf<Job>()

            // Download Workers
            if (config.enableDownload && config.downloadUrl.isNotBlank()) {
                repeat(concurrency) {
                    jobs.add(launch { runDownloadLoop(config.downloadUrl) })
                }
            }

            // Upload Workers
            if (config.enableUpload && config.uploadUrl.isNotBlank()) {
                repeat(concurrency) {
                    jobs.add(launch { runUploadLoop(config.uploadUrl, config.payloadSizeMb) })
                }
            }

            jobs.forEach { it.join() }
        }
    }

    fun stop() {
        isRunning = false
        networkJob?.cancel()
        networkJob = null
    }

    private suspend fun runDownloadLoop(url: String) {
        val request = Request.Builder().url(url).build()
        val buffer = ByteArray(8192)

        while (isRunning) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val inputStream = response.body?.byteStream() ?: return@use
                    while (isRunning && inputStream.read(buffer) != -1) {
                        // Stream read continuously to load cellular/wifi radio
                    }
                }
            } catch (e: Exception) {
                // Ignore transient network failures during stress testing
            }
        }
    }

    private suspend fun runUploadLoop(url: String, payloadSizeMb: Int) {
        val payloadSizeBytes = (payloadSizeMb.coerceIn(1, 50) * 1024 * 1024).toLong()
        val dummyRequestBody = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = payloadSizeBytes

            override fun writeTo(sink: BufferedSink) {
                val chunk = ByteArray(8192)
                var written = 0L
                while (written < payloadSizeBytes) {
                    val toWrite = minOf(chunk.size.toLong(), payloadSizeBytes - written).toInt()
                    sink.write(chunk, 0, toWrite)
                    written += toWrite
                }
            }
        }

        val request = Request.Builder()
            .url(url)
            .post(dummyRequestBody)
            .build()

        while (isRunning) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    // Consume response
                    response.body?.string()
                }
            } catch (e: Exception) {
                // Ignore transient network errors
            }
        }
    }
}
