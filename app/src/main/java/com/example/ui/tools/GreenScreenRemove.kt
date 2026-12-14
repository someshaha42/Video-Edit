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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GreenScreenParams
import com.example.model.GreenScreenPreviewMode
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * GreenScreenRemove.kt (Page 3)
 * GPU Chroma Key controls + canvas pen-drop reticle overlay + secondary '+' multi-green sampling.
 */
@Composable
fun GreenScreenCanvasReticle(
    params: GreenScreenParams,
    onMoveReticle: (Float, Float) -> Unit
) {
    val curRx by rememberUpdatedState(params.reticleX)
    val curRy by rememberUpdatedState(params.reticleY)
    val moveReticle by rememberUpdatedState(onMoveReticle)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    moveReticle(nx, ny)
                }
            }
    ) {
        val cx = curRx * size.width
        val cy = curRy * size.height
        drawCircle(Color(params.keyColorArgb), radius = 36f, center = Offset(cx, cy))
        drawCircle(Color.White, radius = 38f, center = Offset(cx, cy), style = Stroke(4f))
        drawLine(Color.White, Offset(cx - 22f, cy), Offset(cx + 22f, cy), strokeWidth = 3f)
        drawLine(Color.White, Offset(cx, cy - 22f), Offset(cx, cy + 22f), strokeWidth = 3f)

        params.secondaryKeyColorArgb?.let { sec ->
            val badge = Offset(cx + 28f, cy + 28f)
            drawCircle(Color(sec), radius = 12f, center = badge)
            drawCircle(Color.White, radius = 12f, center = badge, style = Stroke(2.5f))
        }
    }
}

@Composable
fun GreenScreenRemovePanel(
    params: GreenScreenParams,
    onPickColorSample: () -> Unit,
    onAddSecondaryColorSample: () -> Unit,
    onUpdate: (GreenScreenParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("gs_close_button")) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
            Text("Color Sample", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = params.enabled,
                onCheckedChange = { onUpdate(params.copy(enabled = it)) },
                modifier = Modifier.testTag("gs_enable_switch")
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("gs_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = EmeraldAccent)
            }
        }

        // Color Sample Row: Pick Color (samples GL pixel at reticle), + Secondary sample, sampled/preset swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("gs_pick_color_button")
                    .clickable(onClick = onPickColorSample)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Colorize, contentDescription = "Pick Color", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Color", style = MaterialTheme.typography.labelLarge)
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (params.secondaryKeyColorArgb != null) Color(params.secondaryKeyColorArgb)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        1.5.dp,
                        if (params.secondaryKeyColorArgb != null) Color.White else Color.Gray.copy(alpha = 0.5f),
                        CircleShape
                    )
                    .testTag("gs_add_secondary_button")
                    .clickable {
                        if (params.secondaryKeyColorArgb != null) {
                            onUpdate(params.copy(secondaryKeyColorArgb = null))
                        } else {
                            onAddSecondaryColorSample()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (params.secondaryKeyColorArgb != null) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = "Add Secondary Color Sample",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            listOf(0xFF1DB954.toInt(), 0xFF00FF00.toInt(), 0xFF007AFF.toInt(), 0xFF00C853.toInt()).forEach { col ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(col))
                        .border(
                            if (params.keyColorArgb == col) 2.5.dp else 1.dp,
                            if (params.keyColorArgb == col) Color.White else Color.Gray,
                            CircleShape
                        )
                        .clickable { onUpdate(params.copy(enabled = true, keyColorArgb = col)) }
                )
            }
        }

        GsSlider(
            label = "Tolerance / Range",
            icon = Icons.Default.Tune,
            valueText = "${(params.tolerance * 100).roundToInt()}%",
            value = params.tolerance,
            range = 0.05f..0.95f,
            trackColor = EmeraldAccent
        ) { onUpdate(params.copy(enabled = true, tolerance = it)) }

        GsSlider(
            label = "Edge Feather / Softness",
            icon = Icons.Default.Gradient,
            valueText = "${(params.edgeFeather * 100).roundToInt()}%",
            value = params.edgeFeather,
            range = 0f..1f,
            trackColor = EmeraldAccent
        ) { onUpdate(params.copy(edgeFeather = it)) }

        GsSlider(
            label = "Edge Choke / Shrink (-/+)",
            icon = Icons.Default.OpenWith,
            valueText = "${(params.edgeChoke * 10).roundToInt()}px",
            value = params.edgeChoke,
            range = -1f..1f,
            trackColor = EmeraldAccent
        ) { onUpdate(params.copy(edgeChoke = it)) }

        GsSlider(
            label = "De-Spill (Green Suppress)",
            icon = Icons.Default.WaterDrop,
            valueText = "${(params.deSpill * 100).roundToInt()}%",
            value = params.deSpill,
            range = 0f..1f,
            trackColor = EmeraldAccent
        ) { onUpdate(params.copy(deSpill = it)) }

        GsSlider(
            label = "Color Match / Temp",
            icon = Icons.Default.Contrast,
            valueText = "${(params.colorMatch * 100).roundToInt()}%",
            value = params.colorMatch,
            range = 0f..1f,
            trackColor = Color(0xFFFF9800),
            useRainbowIcon = true
        ) { onUpdate(params.copy(colorMatch = it)) }

        // Preview mode tabs: Final Video | Alpha Matte (B&W) | Split View
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GreenScreenPreviewMode.entries.forEach { mode ->
                val selected = params.previewMode == mode
                val icon = when (mode) {
                    GreenScreenPreviewMode.FINAL -> Icons.Default.SmartDisplay
                    GreenScreenPreviewMode.ALPHA_MATTE -> Icons.Default.GridOn
                    GreenScreenPreviewMode.SPLIT_VIEW -> Icons.Default.ViewColumn
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, if (selected) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("gs_mode_${mode.name.lowercase()}")
                        .clickable { onUpdate(params.copy(previewMode = mode)) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (selected) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GsSlider(
    label: String,
    icon: ImageVector,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    trackColor: Color,
    useRainbowIcon: Boolean = false,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (useRainbowIcon) {
            Canvas(modifier = Modifier.size(22.dp)) {
                drawCircle(
                    brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))
                )
            }
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White.copy(alpha = 0.78f))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(valueText, style = MaterialTheme.typography.labelMedium, color = trackColor)
            }
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = trackColor)
            )
        }
    }
}
