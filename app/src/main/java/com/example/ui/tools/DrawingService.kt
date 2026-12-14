package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.SplineDrawingEngine
import com.example.model.BrushStyle
import com.example.model.DrawingStroke
import com.example.model.SplinePoint
import com.example.ui.theme.EmeraldAccent
import java.util.UUID
import kotlin.math.roundToInt

/**
 * DrawingService.kt (Page 25)
 * Smooth Drawing Tool using Catmull-Rom Spline + OpenGL GL_TRIANGLE_STRIP.
 */
@Composable
fun DrawingCanvasInputOverlay(
    colorArgb: Int,
    thickness: Float,
    opacity: Float,
    hardness: Float,
    stabilizer: Float,
    style: BrushStyle,
    onLiveStrokeUpdate: (DrawingStroke?) -> Unit,
    onCommitStroke: (DrawingStroke) -> Unit
) {
    var activePoints by remember { mutableStateOf<List<SplinePoint>>(emptyList()) }
    var activeId by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(colorArgb, thickness, opacity, hardness, stabilizer, style) {
                detectDragGestures(
                    onDragStart = { start ->
                        activeId = UUID.randomUUID().toString()
                        val nx = (start.x / size.width) * 2f - 1f
                        val ny = 1f - (start.y / size.height) * 2f
                        val first = SplinePoint(nx, ny)
                        activePoints = listOf(first)
                        onLiveStrokeUpdate(
                            DrawingStroke(activeId, activePoints, colorArgb, thickness, opacity, hardness, stabilizer, style)
                        )
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val rawX = (change.position.x / size.width) * 2f - 1f
                        val rawY = 1f - (change.position.y / size.height) * 2f
                        val stabilized = SplineDrawingEngine.stabilizePoint(
                            activePoints.lastOrNull(),
                            rawX,
                            rawY,
                            stabilizer
                        )
                        activePoints = activePoints + stabilized
                        onLiveStrokeUpdate(
                            DrawingStroke(activeId, activePoints, colorArgb, thickness, opacity, hardness, stabilizer, style)
                        )
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            onCommitStroke(
                                DrawingStroke(activeId, activePoints, colorArgb, thickness, opacity, hardness, stabilizer, style)
                            )
                        }
                        activePoints = emptyList()
                        onLiveStrokeUpdate(null)
                    },
                    onDragCancel = {
                        activePoints = emptyList()
                        onLiveStrokeUpdate(null)
                    }
                )
            }
    )
}

@Composable
fun DrawingServicePanel(
    hue: Float,
    thickness: Float,
    opacity: Float,
    hardness: Float,
    stabilizer: Float,
    style: BrushStyle,
    onHueChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onHardnessChange: (Float) -> Unit,
    onStabilizerChange: (Float) -> Unit,
    onStyleChange: (BrushStyle) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
            IconButton(onClick = onRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
            Spacer(modifier = Modifier.weight(1f))
            Text("Smooth Spline Draw", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onReset) { Icon(Icons.Default.Refresh, contentDescription = "Reset") }
            IconButton(onClick = onClose, modifier = Modifier.testTag("drawing_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Opacity ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = opacity, onValueChange = onOpacityChange, valueRange = 0.1f..1f)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Hardness ${(hardness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = hardness, onValueChange = onHardnessChange, valueRange = 0f..1f)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Thickness ${thickness.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = thickness, onValueChange = onThicknessChange, valueRange = 1f..20f)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Stabilizer ${(stabilizer * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = stabilizer, onValueChange = onStabilizerChange, valueRange = 0f..1f)
            }
        }

        RainbowHueBar(hue = hue, onHueChange = onHueChange)

        // Eraser + 7 Stroke Style Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrushStyle.entries.forEach { bs ->
                val sel = bs == style
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) EmeraldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (sel) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("brush_style_${bs.name.lowercase()}")
                        .clickable { onStyleChange(bs) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (bs == BrushStyle.ERASER) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                    }
                    Text(
                        bs.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
