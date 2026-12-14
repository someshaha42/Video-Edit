package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.MaskParams
import com.example.model.MaskType
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldRing
import kotlin.math.roundToInt

/**
 * MaskingService.kt (Page 17)
 * 4 Masking Options: Linear, Mirror, Radial, Rectangle + interactive gesture handles + Feather + Invert.
 */
@Composable
fun MaskingCanvasOverlay(
    mask: MaskParams,
    onUpdate: (MaskParams) -> Unit
) {
    if (mask.type == MaskType.NONE) return
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mask) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    onUpdate(
                        mask.copy(
                            centerX = (mask.centerX + pan.x / size.width).coerceIn(0.05f, 0.95f),
                            centerY = (mask.centerY + pan.y / size.height).coerceIn(0.05f, 0.95f),
                            width = (mask.width * zoom).coerceIn(0.1f, 1.5f),
                            height = (mask.height * zoom).coerceIn(0.1f, 1.5f),
                            rotationDeg = (mask.rotationDeg + rotation) % 360f
                        )
                    )
                }
            }
    ) {
        val cx = mask.centerX * size.width
        val cy = mask.centerY * size.height
        val w = mask.width * size.width
        val h = mask.height * size.height

        rotate(degrees = mask.rotationDeg, pivot = Offset(cx, cy)) {
            when (mask.type) {
                MaskType.LINEAR -> {
                    drawLine(GoldRing, Offset(cx - size.width, cy), Offset(cx + size.width, cy), strokeWidth = 4f)
                }
                MaskType.MIRROR -> {
                    drawLine(GoldRing, Offset(cx - size.width, cy - h / 2f), Offset(cx + size.width, cy - h / 2f), strokeWidth = 3.5f)
                    drawLine(GoldRing, Offset(cx - size.width, cy + h / 2f), Offset(cx + size.width, cy + h / 2f), strokeWidth = 3.5f)
                }
                MaskType.RADIAL -> {
                    drawOval(GoldRing, Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(3.5f))
                }
                MaskType.RECTANGLE -> {
                    val cr = mask.cornerRadius * minOf(w, h)
                    drawRoundRect(
                        GoldRing,
                        Offset(cx - w / 2f, cy - h / 2f),
                        Size(w, h),
                        CornerRadius(cr, cr),
                        style = Stroke(3.5f)
                    )
                }
                MaskType.NONE -> Unit
            }
            // Center pivot & feather handle below pivot
            drawCircle(Color.White, radius = 10f, center = Offset(cx, cy))
            drawCircle(GoldRing, radius = 9f, center = Offset(cx, cy + 56f))
        }
    }
}

@Composable
fun MaskingServicePanel(
    mask: MaskParams,
    onUpdate: (MaskParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Mask", style = MaterialTheme.typography.titleMedium)

        // 4 Masking Options Only (Linear, Mirror, Radial, Rectangle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val opts = listOf(
                Triple(MaskType.LINEAR, "Linear", Icons.Default.HorizontalRule),
                Triple(MaskType.MIRROR, "Mirror", Icons.Default.ViewAgenda),
                Triple(MaskType.RADIAL, "Radial", Icons.Default.RadioButtonUnchecked),
                Triple(MaskType.RECTANGLE, "Rectangle", Icons.Default.CropSquare)
            )
            opts.forEach { (type, label, icon) ->
                val sel = mask.type == type
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) GoldRing.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (sel) GoldRing else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("mask_type_${type.name.lowercase()}")
                        .clickable { onUpdate(mask.copy(type = if (sel) MaskType.NONE else type)) }
                        .padding(vertical = 10.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = if (sel) GoldRing else MaterialTheme.colorScheme.onSurface)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) GoldRing else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        if (mask.type != MaskType.NONE) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Feather ${(mask.feather * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.28f))
                Slider(value = mask.feather, onValueChange = { onUpdate(mask.copy(feather = it)) }, valueRange = 0f..1f, modifier = Modifier.weight(0.72f))
            }
            if (mask.type == MaskType.RECTANGLE) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Corner ${(mask.cornerRadius * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.28f))
                    Slider(value = mask.cornerRadius, onValueChange = { onUpdate(mask.copy(cornerRadius = it)) }, valueRange = 0f..0.5f, modifier = Modifier.weight(0.72f))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdate(MaskParams()); onClose() }) {
                Icon(Icons.Default.Close, contentDescription = "Cancel")
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (mask.inverted) GoldRing.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("mask_invert_button")
                    .clickable { onUpdate(mask.copy(inverted = !mask.inverted)) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.InvertColors, contentDescription = "Invert Mask", modifier = Modifier.size(18.dp))
                Text("Invert", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("mask_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = EmeraldAccent)
            }
        }
    }
}
