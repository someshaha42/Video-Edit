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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PerspectiveParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.hypot

/**
 * PerspectiveService.kt (Page 26 - "PerceptiveService.kt")
 * 4-Point Corner Pin Warp with live subdivision mesh overlay and 4 geometric warp presets.
 */
@Composable
fun PerspectiveCanvasOverlay(
    persp: PerspectiveParams,
    onUpdate: (PerspectiveParams) -> Unit
) {
    var activePin by remember { mutableIntStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(persp) {
                detectDragGestures(
                    onDragStart = { p ->
                        val tl = Offset(persp.topLeftX * size.width, persp.topLeftY * size.height)
                        val tr = Offset(persp.topRightX * size.width, persp.topRightY * size.height)
                        val bl = Offset(persp.bottomLeftX * size.width, persp.bottomLeftY * size.height)
                        val br = Offset(persp.bottomRightX * size.width, persp.bottomRightY * size.height)
                        activePin = listOf(1 to tl, 2 to tr, 3 to bl, 4 to br)
                            .minByOrNull { hypot(p.x - it.second.x, p.y - it.second.y) }
                            ?.takeIf { hypot(p.x - it.second.x, p.y - it.second.y) < 95f }
                            ?.first ?: 0
                    },
                    onDragEnd = { activePin = 0 },
                    onDragCancel = { activePin = 0 },
                    onDrag = { change, drag ->
                        change.consume()
                        val dx = drag.x / size.width
                        val dy = drag.y / size.height
                        val next = when (activePin) {
                            1 -> persp.copy(
                                topLeftX = (persp.topLeftX + dx).coerceIn(0f, 0.9f),
                                topLeftY = (persp.topLeftY + dy).coerceIn(0f, 0.9f)
                            )
                            2 -> persp.copy(
                                topRightX = (persp.topRightX + dx).coerceIn(0.1f, 1f),
                                topRightY = (persp.topRightY + dy).coerceIn(0f, 0.9f)
                            )
                            3 -> persp.copy(
                                bottomLeftX = (persp.bottomLeftX + dx).coerceIn(0f, 0.9f),
                                bottomLeftY = (persp.bottomLeftY + dy).coerceIn(0.1f, 1f)
                            )
                            4 -> persp.copy(
                                bottomRightX = (persp.bottomRightX + dx).coerceIn(0.1f, 1f),
                                bottomRightY = (persp.bottomRightY + dy).coerceIn(0.1f, 1f)
                            )
                            else -> persp
                        }
                        onUpdate(next)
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
            drawLine(Color.White.copy(alpha = 0.55f), evalPin(t, 0f), evalPin(t, 1f), strokeWidth = 1.8f)
            drawLine(Color.White.copy(alpha = 0.55f), evalPin(0f, t), evalPin(1f, t), strokeWidth = 1.8f)
        }

        // 4 draggable white circular corner nodes
        listOf(evalPin(0f, 0f), evalPin(1f, 0f), evalPin(0f, 1f), evalPin(1f, 1f)).forEach { pt ->
            drawCircle(Color.White, radius = 16f, center = pt)
            drawCircle(EmeraldAccent, radius = 7f, center = pt)
        }
    }
}

@Composable
fun PerspectiveServicePanel(
    persp: PerspectiveParams,
    onUpdate: (PerspectiveParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Spacer(modifier = Modifier.weight(1f))
            Text("Corner Pin", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdate(PerspectiveParams()) }) {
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
            val presets = listOf(
                "Top Taper" to PerspectiveParams(0.18f, 0.08f, 0.82f, 0.08f, 0f, 1f, 1f, 1f),
                "Tilt Left" to PerspectiveParams(0.12f, 0.14f, 0.95f, 0f, 0.12f, 0.86f, 0.95f, 1f),
                "Tilt Right" to PerspectiveParams(0.05f, 0f, 0.88f, 0.14f, 0.05f, 1f, 0.88f, 0.86f),
                "Bottom Taper" to PerspectiveParams(0f, 0f, 1f, 0f, 0.18f, 0.92f, 0.82f, 0.92f)
            )
            presets.forEach { (label, preset) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onUpdate(preset) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
