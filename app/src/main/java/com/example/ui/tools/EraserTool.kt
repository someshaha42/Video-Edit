package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Lens
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.EraserMaskParams
import com.example.model.EraserStroke
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MagentaActive
import kotlin.math.roundToInt

/**
 * EraserTool.kt (Page 14 - "EareserTool.kt")
 * Live circular brush reticle + single-tap/drag erasure + Restore / Erase / Invert masking modes +
 * Size / Opacity / Hardness magenta sliders with left icons & numeric readout badges.
 */
@Composable
fun EraserCanvasOverlay(
    brushSize: Float,
    brushOpacity: Float,
    brushHardness: Float,
    isRestoreMode: Boolean,
    onCommitStroke: (EraserStroke) -> Unit
) {
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var cursorPos by remember { mutableStateOf<Offset?>(null) }
    val curSize by rememberUpdatedState(brushSize)
    val curOpacity by rememberUpdatedState(brushOpacity)
    val curHardness by rememberUpdatedState(brushHardness)
    val curRestore by rememberUpdatedState(isRestoreMode)
    val commit by rememberUpdatedState(onCommitStroke)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val pt = (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                        (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    commit(
                        EraserStroke(
                            points = listOf(pt),
                            size = curSize,
                            opacity = curOpacity,
                            hardness = curHardness,
                            isRestore = curRestore
                        )
                    )
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p ->
                        activePoints.clear()
                        cursorPos = p
                        activePoints.add((p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val p = change.position
                        cursorPos = p
                        activePoints.add((p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            commit(
                                EraserStroke(
                                    points = activePoints.toList(),
                                    size = curSize,
                                    opacity = curOpacity,
                                    hardness = curHardness,
                                    isRestore = curRestore
                                )
                            )
                        }
                        activePoints.clear()
                        cursorPos = null
                    },
                    onDragCancel = {
                        activePoints.clear()
                        cursorPos = null
                    }
                )
            }
    ) {
        cursorPos?.let { c ->
            val r = (brushSize / 100f) * size.minDimension * 0.12f
            drawCircle(
                color = Color.White,
                radius = r.coerceAtLeast(12f),
                center = c,
                style = Stroke(3.5f)
            )
        }
    }
}

@Composable
fun EraserToolPanel(
    brushSize: Float,
    brushOpacity: Float,
    brushHardness: Float,
    isRestoreMode: Boolean,
    maskParams: EraserMaskParams,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    onBrushHardnessChange: (Float) -> Unit,
    onRestoreModeChange: (Boolean) -> Unit,
    onInvertMask: () -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("eraser_cancel_button")) {
                Icon(Icons.Default.Close, contentDescription = "Cancel")
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onUndoStroke) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
            IconButton(onClick = onRedoStroke) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("eraser_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        EraserSliderRow("Size", Icons.Default.Lens, "${brushSize.roundToInt()}", brushSize, 5f..100f, onBrushSizeChange)
        EraserSliderRow("Opacity", Icons.Default.Adjust, "${(brushOpacity * 100).roundToInt()}", brushOpacity * 100f, 5f..100f) {
            onBrushOpacityChange(it / 100f)
        }
        EraserSliderRow("Hardness", Icons.Default.BlurCircular, "${(brushHardness * 100).roundToInt()}", brushHardness * 100f, 0f..100f) {
            onBrushHardnessChange(it / 100f)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EraserModeChip(
                label = "Restore",
                icon = Icons.Default.Brush,
                active = isRestoreMode,
                modifier = Modifier.weight(1f).testTag("eraser_restore_mode"),
                onClick = { onRestoreModeChange(true) }
            )
            EraserModeChip(
                label = "Erase",
                icon = Icons.Default.AutoFixHigh,
                active = !isRestoreMode,
                modifier = Modifier.weight(1f).testTag("eraser_erase_mode"),
                onClick = { onRestoreModeChange(false) }
            )
            EraserModeChip(
                label = "Invert",
                icon = Icons.Default.InvertColors,
                active = maskParams.inverted,
                modifier = Modifier.weight(1f).testTag("eraser_invert_mode"),
                onClick = onInvertMask
            )
        }
    }
}

@Composable
private fun EraserSliderRow(
    label: String,
    icon: ImageVector,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White.copy(alpha = 0.78f))
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.20f))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = MagentaActive),
            modifier = Modifier.weight(0.60f)
        )
        Box(
            modifier = Modifier
                .weight(0.14f)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(valueText, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun EraserModeChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) MagentaActive.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, if (active) MagentaActive else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) MagentaActive else MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) MagentaActive else MaterialTheme.colorScheme.onSurface)
    }
}
