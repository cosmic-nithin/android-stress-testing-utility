package com.stresstest.utility.ui.components

import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.stresstest.utility.stress.GpuStressRenderer

@Composable
fun GpuSurfaceView(
    renderer: GpuStressRenderer,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(3)
                setPreserveEGLContextOnPause(true)
                setZOrderMediaOverlay(true)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
        },
        modifier = modifier
    )
}
