package com.stresstest.utility.stress

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.stresstest.utility.data.model.CameraConfig
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraStressModule {

    private var cameraProvider: ProcessCameraProvider? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun bindCamera(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        config: CameraConfig
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                cameraProvider?.unbindAll()

                val cameraSelector = if (config.useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val preview = Preview.Builder()
                    .build()
                    .also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                if (config.recordToFile) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.SD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
                        .build()
                    videoCapture = VideoCapture.withOutput(recorder)

                    try {
                        cameraProvider?.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            videoCapture
                        )

                        // Start recording to a temporary file
                        val videoFile = File(context.cacheDir, "camera_stress_${System.currentTimeMillis()}.mp4")
                        val outputOptions = FileOutputOptions.Builder(videoFile).build()
                        activeRecording = videoCapture?.output
                            ?.prepareRecording(context, outputOptions)
                            ?.start(ContextCompat.getMainExecutor(context)) { event ->
                                // Ignore recording event callbacks
                            }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        // Fallback: bind preview only
                        try {
                            cameraProvider?.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview
                            )
                        } catch (ex: Exception) {
                            ex.printStackTrace()
                        }
                    }
                } else {
                    try {
                        cameraProvider?.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun unbindCamera(context: Context? = null) {
        try {
            activeRecording?.stop()
            activeRecording = null
            cameraProvider?.unbindAll()
            cameraProvider = null

            if (context != null) {
                try {
                    val files = context.cacheDir.listFiles { _, name -> name.startsWith("camera_stress_") && name.endsWith(".mp4") }
                    files?.forEach { it.delete() }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
