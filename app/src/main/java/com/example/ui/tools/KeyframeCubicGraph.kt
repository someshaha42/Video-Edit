package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CubicBezierCurve
import com.example.ui.theme.EmeraldAccent
import kotlin.math.hypot

/**
 * KeyframeCubicGraph.kt (Page 16 & Page 24)
 * Reusable Cubic Bezier Graph Controller shared between Keyframe Animation easing AND Speed Ramp Graph.
 * Features dashed alignment guides, dual 360-degree white tangent handles, and linear reset button.
 */
@Composable
fun KeyframeCubicGraphPanel(
    curve: CubicBezierCurve,
    title: String = "Curve",
    onCurveChange: (CubicBezierCurve) -> Unit,
    modifier: Modifier = Modifier
) {
    var draggingHandle by remember { mutableIntStateOf(0) } // 0=none, 1=lower, 2=upper
    val currentCurve by rememberUpdatedState(curve)
    val onUpdate by rememberUpdatedState(onCurveChange)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A202C))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Easing Presets row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val presets = listOf(
                "Linear" to CubicBezierCurve(0.25f, 0.25f, 0.75f, 0.75f),
                "Ease In" to CubicBezierCurve(0.42f, 0f, 1f, 1f),
                "Ease Out" to CubicBezierCurve(0f, 0f, 0.58f, 1f),
                "Ease I/O" to CubicBezierCurve(0.42f, 0f, 0.58f, 1f),
                "Elastic" to CubicBezierCurve(0.3f, 1.25f, 0.6f, 0.9f)
            )
            presets.forEach { (label, preset) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF283142))
                        .clickable { onUpdate(preset) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Interactive Cubic Bezier Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF121620))
                .testTag("keyframe_cubic_graph_canvas")
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val c = currentCurve
                            val pad = 28f
                            val w = size.width - pad * 2f
                            val h = size.height - pad * 2f
                            val p1 = Offset(pad + c.p1x * w, size.height - pad - c.p1y * h)
                            val p2 = Offset(pad + c.p2x * w, size.height - pad - c.p2y * h)
                            val d1 = hypot(start.x - p1.x, start.y - p1.y)
                            val d2 = hypot(start.x - p2.x, start.y - p2.y)
                            draggingHandle = if (d1 <= d2 && d1 < 96f) 1 else if (d2 < 96f) 2 else 0
                        },
                        onDragEnd = { draggingHandle = 0 },
                        onDragCancel = { draggingHandle = 0 },
                        onDrag = { change, _ ->
                            change.consume()
                            val c = currentCurve
                            val pad = 28f
                            val w = (size.width - pad * 2f).coerceAtLeast(1f)
                            val h = (size.height - pad * 2f).coerceAtLeast(1f)
                            val nx = ((change.position.x - pad) / w).coerceIn(0f, 1f)
                            val ny = ((size.height - pad - change.position.y) / h).coerceIn(-0.35f, 1.35f)
                            if (draggingHandle == 1) {
                                onUpdate(c.copy(p1x = nx, p1y = ny))
                            } else if (draggingHandle == 2) {
                                onUpdate(c.copy(p2x = nx, p2y = ny))
                            }
                        }
                    )
                }
        ) {
            val pad = 28f
            val w = size.width - pad * 2f
            val h = size.height - pad * 2f

            fun toScreen(nx: Float, ny: Float): Offset =
                Offset(pad + nx * w, size.height - pad - ny * h)

            // Coordinate grid
            val gridColor = Color(0xFF283244)
            for (i in 0..4) {
                val fx = pad + (w * i / 4f)
                val fy = pad + (h * i / 4f)
                drawLine(gridColor, Offset(fx, pad), Offset(fx, size.height - pad), strokeWidth = 1.2f)
                drawLine(gridColor, Offset(pad, fy), Offset(size.width - pad, fy), strokeWidth = 1.2f)
            }

            val startPt = toScreen(0f, 0f)
            val endPt = toScreen(1f, 1f)
            val h1 = toScreen(curve.p1x, curve.p1y)
            val h2 = toScreen(curve.p2x, curve.p2y)

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))

            // Dashed linear reference diagonal
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = startPt,
                end = endPt,
                strokeWidth = 2f,
                pathEffect = dashEffect
            )

            // Dashed orthogonal alignment snap guides (Page 16)
            drawLine(Color.White.copy(alpha = 0.22f), Offset(pad, h2.y), Offset(size.width - pad, h2.y), strokeWidth = 1.5f, pathEffect = dashEffect)
            drawLine(Color.White.copy(alpha = 0.22f), Offset(h2.x, pad), Offset(h2.x, size.height - pad), strokeWidth = 1.5f, pathEffect = dashEffect)
            drawLine(Color.White.copy(alpha = 0.22f), Offset(pad, h1.y), Offset(size.width - pad, h1.y), strokeWidth = 1.5f, pathEffect = dashEffect)

            // Tangent lever lines
            drawLine(Color.White.copy(alpha = 0.65f), startPt, h1, strokeWidth = 2.5f)
            drawLine(Color.White.copy(alpha = 0.65f), endPt, h2, strokeWidth = 2.5f)

            // Real-time Cubic Bezier Curve
            val path = Path().apply {
                moveTo(startPt.x, startPt.y)
                cubicTo(h1.x, h1.y, h2.x, h2.y, endPt.x, endPt.y)
            }
            drawPath(path, color = EmeraldAccent, style = Stroke(width = 6f, cap = StrokeCap.Round))

            // Fixed green anchor endpoints
            drawCircle(EmeraldAccent, radius = 9f, center = startPt)
            drawCircle(EmeraldAccent, radius = 9f, center = endPt)

            // Dual draggable large white tangent handles
            drawCircle(Color.White, radius = 16f, center = h1)
            drawCircle(EmeraldAccent, radius = 5f, center = h1)
            drawCircle(Color.White, radius = 16f, center = h2)
            drawCircle(EmeraldAccent, radius = 5f, center = h2)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onUpdate(CubicBezierCurve(0.25f, 0.25f, 0.75f, 0.75f)) },
                modifier = Modifier.testTag("keyframe_graph_reset")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Curve", tint = Color.White)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}
