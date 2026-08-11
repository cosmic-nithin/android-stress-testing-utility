package com.stresstest.utility.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresstest.utility.ui.theme.AccentCyan
import com.stresstest.utility.ui.theme.AccentOrange
import com.stresstest.utility.ui.theme.SurfaceBorder
import com.stresstest.utility.ui.theme.SurfaceDark
import com.stresstest.utility.ui.theme.TextSecondary

data class ChartPoint(
    val elapsedSeconds: Long,
    val batteryPct: Int,
    val batteryTempC: Float
)

@Composable
fun MetricChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(SurfaceDark, RoundedCornerShape(12.dp))
            .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TELEMETRY HISTORY",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.weight(1f))
            // Legend
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(AccentCyan, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Bat %", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(AccentOrange, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Temp °C", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val pad = 10f

                // Draw Background Grid
                val gridRows = 4
                val gridCols = 5
                for (r in 0..gridRows) {
                    val y = pad + (r.toFloat() / gridRows) * (height - 2 * pad)
                    drawLine(
                        color = SurfaceBorder,
                        start = Offset(pad, y),
                        end = Offset(width - pad, y),
                        strokeWidth = 1f
                    )
                }
                for (c in 0..gridCols) {
                    val x = pad + (c.toFloat() / gridCols) * (width - 2 * pad)
                    drawLine(
                        color = SurfaceBorder,
                        start = Offset(x, pad),
                        end = Offset(x, height - pad),
                        strokeWidth = 1f
                    )
                }

                if (points.size < 2) return@Canvas

                val minSec = points.first().elapsedSeconds.toFloat()
                val maxSec = points.last().elapsedSeconds.coerceAtLeast(points.first().elapsedSeconds + 60L).toFloat()
                val rangeSec = (maxSec - minSec).coerceAtLeast(1.0f)

                // Battery path (0% to 100%)
                val batPath = Path()
                // Temp path (20°C to 60°C)
                val tempPath = Path()

                points.forEachIndexed { i, p ->
                    val normX = ((p.elapsedSeconds.toFloat() - minSec) / rangeSec).coerceIn(0.0f, 1.0f)
                    val x = pad + normX * (width - 2 * pad)
                    
                    val batY = height - pad - ((p.batteryPct.coerceIn(0, 100) / 100.0f) * (height - 2 * pad))
                    
                    val tempNorm = ((p.batteryTempC - 20.0f) / 40.0f).coerceIn(0.0f, 1.0f)
                    val tempY = height - pad - (tempNorm * (height - 2 * pad))

                    if (i == 0) {
                        batPath.moveTo(x, batY)
                        tempPath.moveTo(x, tempY)
                    } else {
                        batPath.lineTo(x, batY)
                        tempPath.lineTo(x, tempY)
                    }
                }

                drawPath(batPath, color = AccentCyan, style = Stroke(width = 3.5f))
                drawPath(tempPath, color = AccentOrange, style = Stroke(width = 3.5f))
            }

            if (points.size < 2) {
                Text(
                    text = "Awaiting session telemetry samples...",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
