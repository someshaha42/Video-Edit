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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GreenScreenParams
import com.example.model.GreenScreenPreviewMode
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * GreenScreenRemove.kt (Page 3)
 * GPU Chroma Key controls + canvas pen-drop reticle overlay.
 */
@Composable
fun GreenScreenCanvasReticle(
    params: GreenScreenParams,
    onMoveReticle: (Float, Float) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(params.reticleX, params.reticleY) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nx = (change.position.x / size.width).coerceIn(0.05f, 0.95f)
                    val ny = (change.position.y / size.height).coerceIn(0.05f, 0.95f)
                    onMoveReticle(nx, ny)
                }
            }
    ) {
        val cx = params.reticleX * size.width
        val cy = params.reticleY * size.height
        drawCircle(Color(params.keyColorArgb), radius = 36f, center = Offset(cx, cy))
        drawCircle(Color.White, radius = 38f, center = Offset(cx, cy), style = Stroke(4f))
        drawLine(Color.White, Offset(cx - 22f, cy), Offset(cx + 22f, cy), strokeWidth = 3f)
        drawLine(Color.White, Offset(cx, cy - 22f), Offset(cx, cy + 22f), strokeWidth = 3f)
    }
}

@Composable
fun GreenScreenRemovePanel(
    params: GreenScreenParams,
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
            Text("Green Screen / Chroma Key", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = params.enabled,
                onCheckedChange = { onUpdate(params.copy(enabled = it)) },
                modifier = Modifier.testTag("gs_enable_switch")
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("gs_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = EmeraldAccent)
            }
        }

        // Color sample + preset green/blue swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onUpdate(params.copy(enabled = true)) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Colorize, contentDescription = "Pick Color", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Color", style = MaterialTheme.typography.labelLarge)
            }
            listOf(0xFF1DB954.toInt(), 0xFF00FF00.toInt(), 0xFF007AFF.toInt(), 0xFF00C853.toInt()).forEach { col ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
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

        GsSlider("Tolerance / Range", "${(params.tolerance * 100).roundToInt()}%", params.tolerance, 0.05f..0.95f) {
            onUpdate(params.copy(enabled = true, tolerance = it))
        }
        GsSlider("Edge Feather / Softness", "${(params.edgeFeather * 100).roundToInt()}%", params.edgeFeather, 0f..1f) {
            onUpdate(params.copy(edgeFeather = it))
        }
        GsSlider("Edge Choke / Shrink (-/+)", "${(params.edgeChoke * 10).roundToInt()}px", params.edgeChoke, -1f..1f) {
            onUpdate(params.copy(edgeChoke = it))
        }
        GsSlider("De-Spill (Green Suppress)", "${(params.deSpill * 100).roundToInt()}%", params.deSpill, 0f..1f) {
            onUpdate(params.copy(deSpill = it))
        }
        GsSlider("Color Match / Temp", "${(params.colorMatch * 100).roundToInt()}%", params.colorMatch, 0f..1f) {
            onUpdate(params.copy(colorMatch = it))
        }

        // Preview mode tabs: Final Video | Alpha Matte (B&W) | Split View
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GreenScreenPreviewMode.entries.forEach { mode ->
                val selected = params.previewMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            1.dp,
                            if (selected) EmeraldAccent else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("gs_mode_${mode.name.lowercase()}")
                        .clickable { onUpdate(params.copy(previewMode = mode)) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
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
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = EmeraldAccent)
        )
    }
}
