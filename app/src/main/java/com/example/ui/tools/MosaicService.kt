package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.MosaicParams
import com.example.model.MosaicShape
import com.example.model.MosaicStyle
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * MosaicService.kt (Page 22)
 * Blur, Glass, Mosaic, Hexagon, Triangle GPU effects + Shape selector + Intensity & Opacity.
 */
@Composable
fun MosaicCanvasOverlay(
    mosaic: MosaicParams,
    onUpdate: (MosaicParams) -> Unit
) {
    if (!mosaic.enabled) return
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mosaic) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    onUpdate(
                        mosaic.copy(
                            centerX = (mosaic.centerX + pan.x / size.width).coerceIn(0.05f, 0.95f),
                            centerY = (mosaic.centerY + pan.y / size.height).coerceIn(0.05f, 0.95f),
                            width = (mosaic.width * zoom).coerceIn(0.1f, 0.95f),
                            height = (mosaic.height * zoom).coerceIn(0.1f, 0.95f),
                            rotationDeg = (mosaic.rotationDeg + rotation) % 360f
                        )
                    )
                }
            }
    ) {
        val cx = mosaic.centerX * size.width
        val cy = mosaic.centerY * size.height
        val w = mosaic.width * size.width
        val h = mosaic.height * size.height
        rotate(degrees = mosaic.rotationDeg, pivot = Offset(cx, cy)) {
            drawRect(Color.White, Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(3f))
            // Red anchor handles
            val anchors = listOf(
                Offset(cx, cy - h / 2f),
                Offset(cx, cy + h / 2f),
                Offset(cx - w / 2f, cy),
                Offset(cx + w / 2f, cy)
            )
            anchors.forEach { drawCircle(CoralPrimary, radius = 10f, center = it) }
        }
    }
}

@Composable
fun MosaicServicePanel(
    mosaic: MosaicParams,
    onUpdate: (MosaicParams) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdate(MosaicParams()) }) { Icon(Icons.Default.Refresh, contentDescription = "Reset") }
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
            IconButton(onClick = onRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
            Spacer(modifier = Modifier.weight(1f))
            Switch(checked = mosaic.enabled, onCheckedChange = { onUpdate(mosaic.copy(enabled = it)) })
            IconButton(onClick = onClose, modifier = Modifier.testTag("mosaic_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Intensity ${(mosaic.intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = mosaic.intensity,
                    onValueChange = { onUpdate(mosaic.copy(enabled = true, intensity = it)) },
                    valueRange = 0.05f..1f
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Opacity ${(mosaic.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = mosaic.opacity,
                    onValueChange = { onUpdate(mosaic.copy(enabled = true, opacity = it)) },
                    valueRange = 0.05f..1f
                )
            }
        }

        // Shape presets: Square, Circle, Pill, Teardrop
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MosaicShape.entries.forEach { shape ->
                val sel = mosaic.shape == shape
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) CoralPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, if (sel) CoralPrimary else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { onUpdate(mosaic.copy(enabled = true, shape = shape)) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(shape.label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Effect Style Presets: BLUR, GLASS, MOSAIC, HEXAGON, TRIANGLE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MosaicStyle.entries.forEach { st ->
                val sel = mosaic.style == st
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) EmeraldAccent else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("mosaic_style_${st.name.lowercase()}")
                        .clickable { onUpdate(mosaic.copy(enabled = true, style = st)) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        st.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) Color.Black else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
