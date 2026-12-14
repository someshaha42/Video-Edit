package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PerspectiveParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.hypot

/**
 * PerspectiveService.kt (Page 26 - "PerceptiveService.kt")
 * 4-Point Corner Pin Warp with live subdivision mesh overlay and 4 geometric trapezoid/tilt icons.
 */
@Composable
fun PerspectiveCanvasOverlay(
    persp: PerspectiveParams,
    onUpdate: (PerspectiveParams) -> Unit
) {
    var activePin by remember { mutableIntStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR
    val currentPersp by rememberUpdatedState(persp)
    val onPerspUpdate by rememberUpdatedState(onUpdate)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p ->
                        val ps = currentPersp
                        val tl = Offset(ps.topLeftX * size.width, ps.topLeftY * size.height)
                        val tr = Offset(ps.topRightX * size.width, ps.topRightY * size.height)
                        val bl = Offset(ps.bottomLeftX * size.width, ps.bottomLeftY * size.height)
                        val br = Offset(ps.bottomRightX * size.width, ps.bottomRightY * size.height)
                        activePin = listOf(1 to tl, 2 to tr, 3 to bl, 4 to br)
                            .minByOrNull { hypot(p.x - it.second.x, p.y - it.second.y) }
                            ?.takeIf { hypot(p.x - it.second.x, p.y - it.second.y) < 100f }
                            ?.first ?: 0
                    },
                    onDragEnd = { activePin = 0 },
                    onDragCancel = { activePin = 0 },
                    onDrag = { change, drag ->
                        change.consume()
                        val ps = currentPersp
                        val dx = drag.x / size.width.coerceAtLeast(1)
                        val dy = drag.y / size.height.coerceAtLeast(1)
                        val next = when (activePin) {
                            1 -> ps.copy(
                                topLeftX = (ps.topLeftX + dx).coerceIn(0f, 0.9f),
                                topLeftY = (ps.topLeftY + dy).coerceIn(0f, 0.9f)
                            )
                            2 -> ps.copy(
                                topRightX = (ps.topRightX + dx).coerceIn(0.1f, 1f),
                                topRightY = (ps.topRightY + dy).coerceIn(0f, 0.9f)
                            )
                            3 -> ps.copy(
                                bottomLeftX = (ps.bottomLeftX + dx).coerceIn(0f, 0.9f),
                                bottomLeftY = (ps.bottomLeftY + dy).coerceIn(0.1f, 1f)
                            )
                            4 -> ps.copy(
                                bottomRightX = (ps.bottomRightX + dx).coerceIn(0.1f, 1f),
                                bottomRightY = (ps.bottomRightY + dy).coerceIn(0.1f, 1f)
                            )
                            else -> ps
                        }
                        onPerspUpdate(next)
                    }
                )
            }
    ) {
        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
        fun evalPin(u: Float, v: Float): Offset {
            val topX = lerp(persp.topLeftX, persp.topRightX, u)
            val topY = lerp(persp.topLeftY, persp.topRightY, u)
            val botX = lerp(persp.bottomLeftX, persp.bottomRightX, u)
            val botY = lerp(persp.bottomLeftY, persp.bottomRightY, u)
            return Offset(lerp(topX, botX, v) * size.width, lerp(topY, botY, v) * size.height)
        }

        // Subdivision mesh visualization (6x6)
        val steps = 6
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            drawLine(Color.White.copy(alpha = 0.65f), evalPin(t, 0f), evalPin(t, 1f), strokeWidth = 1.8f)
            drawLine(Color.White.copy(alpha = 0.65f), evalPin(0f, t), evalPin(1f, t), strokeWidth = 1.8f)
        }

        // 4 draggable white circular corner nodes
        listOf(evalPin(0f, 0f), evalPin(1f, 0f), evalPin(0f, 1f), evalPin(1f, 1f)).forEach { pt ->
            drawCircle(Color.White, radius = 17f, center = pt)
            drawCircle(Color(0xFF8AA899), radius = 17f, center = pt, style = Stroke(2.5f))
            drawCircle(EmeraldAccent, radius = 6f, center = pt)
        }
    }
}

@Composable
fun PerspectiveServicePanel(
    persp: PerspectiveParams,
    onUpdate: (PerspectiveParams) -> Unit,
    onClose: () -> Unit
) {
    val presets = listOf(
        PerspectiveParams(0.18f, 0.08f, 0.82f, 0.08f, 0f, 1f, 1f, 1f),
        PerspectiveParams(0.12f, 0.14f, 0.92f, 0f, 0.12f, 0.86f, 0.92f, 1f),
        PerspectiveParams(0.08f, 0f, 0.88f, 0.14f, 0.08f, 1f, 0.88f, 0.86f),
        PerspectiveParams(0f, 0f, 1f, 0f, 0.18f, 0.92f, 0.82f, 0.92f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("perspective_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.weight(1f))
            Text("Corner Pin", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdate(PerspectiveParams()) }, modifier = Modifier.testTag("perspective_reset_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Corner Pin")
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("perspective_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Preset", style = MaterialTheme.typography.labelLarge)
            presets.forEachIndexed { idx, preset ->
                val isSelected = persp == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) EmeraldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (isSelected) EmeraldAccent else Color.Transparent, RoundedCornerShape(8.dp))
                        .testTag("perspective_preset_$idx")
                        .clickable { onUpdate(preset) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val stroke = if (isSelected) EmeraldAccent else Color.White.copy(alpha = 0.85f)
                        fun eval(u: Float, v: Float): Offset {
                            val topX = preset.topLeftX + (preset.topRightX - preset.topLeftX) * u
                            val topY = preset.topLeftY + (preset.topRightY - preset.topLeftY) * u
                            val botX = preset.bottomLeftX + (preset.bottomRightX - preset.bottomLeftX) * u
                            val botY = preset.bottomLeftY + (preset.bottomRightY - preset.bottomLeftY) * u
                            return Offset(
                                (topX + (botX - topX) * v) * size.width,
                                (topY + (botY - topY) * v) * size.height
                            )
                        }
                        val outline = Path().apply {
                            val p0 = eval(0f, 0f)
                            val p1 = eval(1f, 0f)
                            val p2 = eval(1f, 1f)
                            val p3 = eval(0f, 1f)
                            moveTo(p0.x, p0.y)
                            lineTo(p1.x, p1.y)
                            lineTo(p2.x, p2.y)
                            lineTo(p3.x, p3.y)
                            close()
                        }
                        drawPath(outline, stroke, style = Stroke(2.2f))
                        for (i in 1..2) {
                            val t = i / 3f
                            drawLine(stroke.copy(alpha = 0.65f), eval(t, 0f), eval(t, 1f), strokeWidth = 1.4f)
                            drawLine(stroke.copy(alpha = 0.65f), eval(0f, t), eval(1f, t), strokeWidth = 1.4f)
                        }
                    }
                }
            }
        }
    }
}
