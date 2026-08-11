package com.stresstest.utility.stress

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.stresstest.utility.data.model.GpuPreset
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GpuStressRenderer : GLSurfaceView.Renderer {

    @Volatile var currentPreset: GpuPreset = GpuPreset.HIGH
    @Volatile var currentFps: Float = 60.0f
        private set

    private var programHandle = 0
    private var uTimeHandle = 0
    private var uResolutionHandle = 0
    private var uIterationsHandle = 0
    private var aPositionHandle = 0

    private var startTimeMs = System.currentTimeMillis()
    private var frameCount = 0
    private var lastFpsCalcTimeMs = System.currentTimeMillis()

    private val vertexShaderCode = """
        #version 300 es
        in vec4 aPosition;
        void main() {
            gl_Position = aPosition;
        }
    """.trimIndent()

    private val fragmentShaderCode = """
        #version 300 es
        precision highp float;
        out vec4 fragColor;
        uniform vec2 uResolution;
        uniform float uTime;
        uniform int uIterations;

        float map(vec3 p) {
            vec3 q = fract(p) * 2.0 - 1.0;
            return length(q) - 0.25;
        }

        void main() {
            vec2 uv = (gl_FragCoord.xy - 0.5 * uResolution.xy) / uResolution.y;
            vec3 ro = vec3(0.0, 0.0, -3.0);
            vec3 rd = normalize(vec3(uv, 1.0));
            
            float t = 0.0;
            vec3 col = vec3(0.0);
            
            // Loop count scaled by complexity iterations
            int steps = uIterations;
            for (int i = 0; i < steps; i++) {
                vec3 p = ro + rd * t;
                p.xy *= mat2(cos(uTime * 0.5), -sin(uTime * 0.5), sin(uTime * 0.5), cos(uTime * 0.5));
                p.yz *= mat2(cos(uTime * 0.3), -sin(uTime * 0.3), sin(uTime * 0.3), cos(uTime * 0.3));
                
                float d = map(p);
                if (d < 0.001 || t > 10.0) break;
                t += d * 0.5;
                col += vec3(0.01 / (d * 10.0 + 0.1)) * vec3(sin(float(i) * 0.1 + uTime), cos(float(i) * 0.2), sin(uTime));
            }
            
            fragColor = vec4(col, 1.0);
        }
    """.trimIndent()

    private val quadVertices = floatArrayOf(
        -1.0f, -1.0f,
         1.0f, -1.0f,
        -1.0f,  1.0f,
         1.0f,  1.0f
    )

    private val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(quadVertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(quadVertices)
            position(0)
        }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.0f, 0.0f, 0.0f, 1.0f)

        val vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, fragmentShaderCode)

        programHandle = GLES30.glCreateProgram().also {
            GLES30.glAttachShader(it, vertexShader)
            GLES30.glAttachShader(it, fragmentShader)
            GLES30.glLinkProgram(it)
        }

        aPositionHandle = GLES30.glGetAttribLocation(programHandle, "aPosition")
        uTimeHandle = GLES30.glGetUniformLocation(programHandle, "uTime")
        uResolutionHandle = GLES30.glGetUniformLocation(programHandle, "uResolution")
        uIterationsHandle = GLES30.glGetUniformLocation(programHandle, "uIterations")

        startTimeMs = System.currentTimeMillis()
        lastFpsCalcTimeMs = System.currentTimeMillis()
        frameCount = 0
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        GLES30.glUseProgram(programHandle)
        GLES30.glUniform2f(uResolutionHandle, width.toFloat(), height.toFloat())
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(programHandle)

        val elapsedTimeSec = (System.currentTimeMillis() - startTimeMs) / 1000.0f
        GLES30.glUniform1f(uTimeHandle, elapsedTimeSec)
        GLES30.glUniform1i(uIterationsHandle, currentPreset.iterations)

        GLES30.glEnableVertexAttribArray(aPositionHandle)
        GLES30.glVertexAttribPointer(aPositionHandle, 2, GLES30.GL_FLOAT, false, 0, vertexBuffer)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(aPositionHandle)

        // FPS Calculation
        frameCount++
        val now = System.currentTimeMillis()
        val delta = now - lastFpsCalcTimeMs
        if (delta >= 500) { // Update FPS every 500ms
            currentFps = (frameCount * 1000.0f) / delta
            frameCount = 0
            lastFpsCalcTimeMs = now
        }
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES30.glCreateShader(type).also { shader ->
            GLES30.glShaderSource(shader, shaderCode)
            GLES30.glCompileShader(shader)
        }
    }
}
