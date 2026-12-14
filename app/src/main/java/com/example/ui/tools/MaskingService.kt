package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.MaskParams
import com.example.model.MaskType
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldRing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * MaskingService.kt (Page 17)
 * 4 Masking Options ONLY: Linear, Mirror, Radial, Rectangle
 * Interactive handles for center pan, rotation, vertical mirror band expand,
 * radial/rect width+height, rectangle corner radius, and centered feather handle.
 */
@Composable
fun MaskingCanvasOverlay(
    mask: MaskParams,
    onUpdate: (MaskParams) -> Unit
) {
    if (mask.type == MaskType.NONE) return
    val currentMask by rememberUpdatedState(mask)
    val onMaskUpdate by rememberUpdatedState(onUpdate)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mask.type) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val m0 = currentMask
                    val cx = m0.centerX * size.width
                    val cy = m0.centerY * size.height
                    val w = m0.width * size.width
                    val h = m0.height * size.height
                    val rad = (m0.rotationDeg * PI / 180.0)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()

                    fun toLocal(p: Offset): Offset {
                        val dx = p.x - cx
                        val dy = p.y - cy
                        return Offset(dx * cosA + dy * sinA, -dx * sinA + dy * cosA)
                    }

                    val localStart = toLocal(down.position)
                    val featherY = 54f + m0.feather * 80f

                    // 1=Feather handle, 2=Height edge (Mirror/Radial/Rect), 3=Width edge (Radial/Rect), 4=CornerRadius (Rect), 0=Transform
                    val handleMode = when {
                        hypot(localStart.x, localStart.y - featherY) < 48f -> 1
                        (m0.type == MaskType.MIRROR || m0.type == MaskType.RADIAL || m0.type == MaskType.RECTANGLE) &&
                            (hypot(localStart.x, localStart.y + h / 2f) < 48f || hypot(localStart.x, localStart.y - h / 2f) < 48f) -> 2
                        (m0.type == MaskType.RADIAL || m0.type == MaskType.RECTANGLE) &&
                            (hypot(localStart.x - w / 2f, localStart.y) < 48f || hypot(localStart.x + w / 2f, localStart.y) < 48f) -> 3
                        m0.type == MaskType.RECTANGLE &&
                            hypot(localStart.x - (-w / 2f + 22f), localStart.y - (-h / 2f + 22f)) < 48f -> 4
                        else -> 0
                    }

                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount == 0) break

                        val m = currentMask
                        if (handleMode != 0 && event.changes.size == 1) {
                            val change = event.changes[0]
                            val delta = change.position - change.previousPosition
                            val localDelta = Offset(delta.x * cosA + delta.y * sinA, -delta.x * sinA + delta.y * cosA)
                            if (change.positionChanged()) {
                                change.consume()
                                when (handleMode) {
                                    1 -> onMaskUpdate(m.copy(feather = (m.feather + localDelta.y / 140f).coerceIn(0f, 1f)))
                                    2 -> {
                                        val sign = if (localStart.y < 0f) -1f else 1f
                                        val dH = (localDelta.y * 2f * sign) / size.height.coerceAtLeast(1)
                                        onMaskUpdate(m.copy(height = (m.height + dH).coerceIn(0.08f, 1.5f)))
                                    }
                                    3 -> {
                                        val sign = if (localStart.x < 0f) -1f else 1f
                                        val dW = (localDelta.x * 2f * sign) / size.width.coerceAtLeast(1)
                                        onMaskUpdate(m.copy(width = (m.width + dW).coerceIn(0.08f, 1.5f)))
                                    }
                                    4 -> {
                                        val dCr = (localDelta.x + localDelta.y) / 220f
                                        onMaskUpdate(m.copy(cornerRadius = (m.cornerRadius + dCr).coerceIn(0f, 0.5f)))
                                    }
                                }
                            }
                        } else {
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val rot = event.calculateRotation()
                            if (pan != Offset.Zero || zoom != 1f || rot != 0f) {
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                onMaskUpdate(
                                    m.copy(
                                        centerX = (m.centerX + pan.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f),
                                        centerY = (m.centerY + pan.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f),
                                        width = (m.width * zoom).coerceIn(0.08f, 1.5f),
                                        height = (m.height * zoom).coerceIn(0.08f, 1.5f),
                                        rotationDeg = (m.rotationDeg + rot) % 360f
                                    )
                                )
                            }
                        }
                    } while (true)
                }
            }
    ) {
        val cx = mask.centerX * size.width
        val cy = mask.centerY * size.height
        val w = mask.width * size.width
        val h = mask.height * size.height
        val featherY = 54f + mask.feather * 80f

        rotate(degrees = mask.rotationDeg, pivot = Offset(cx, cy)) {
            when (mask.type) {
                MaskType.LINEAR -> {
                    drawLine(GoldRing, Offset(cx - size.width, cy), Offset(cx + size.width, cy), strokeWidth = 4f)
                    // Rotation curved arc indicator
                    drawArc(Color.White.copy(alpha = 0.75f), startAngle = 150f, sweepAngle = 60f, useCenter = false, topLeft = Offset(cx - 34f, cy - 34f), size = Size(68f, 68f), style = Stroke(2.5f))
                    drawArc(Color.White.copy(alpha = 0.75f), startAngle = -30f, sweepAngle = 60f, useCenter = false, topLeft = Offset(cx - 34f, cy - 34f), size = Size(68f, 68f), style = Stroke(2.5f))
                }
                MaskType.MIRROR -> {
                    drawLine(GoldRing, Offset(cx - size.width, cy - h / 2f), Offset(cx + size.width, cy - h / 2f), strokeWidth = 3.5f)
                    drawLine(GoldRing, Offset(cx - size.width, cy + h / 2f), Offset(cx + size.width, cy + h / 2f), strokeWidth = 3.5f)
                    // Symmetrical height dots
                    drawCircle(Color.White, radius = 8f, center = Offset(cx, cy - h / 2f))
                    drawCircle(Color.White, radius = 8f, center = Offset(cx, cy + h / 2f))
                }
                MaskType.RADIAL -> {
                    drawOval(GoldRing, Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(3.5f))
                    // Edge width & height handles
                    drawCircle(Color.White, radius = 8f, center = Offset(cx, cy - h / 2f))
                    drawCircle(Color.White, radius = 8f, center = Offset(cx + w / 2f, cy))
                    drawCircle(Color.White, radius = 8f, center = Offset(cx - w / 2f, cy))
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
                    // Height & width dots + corner radius dot
                    drawCircle(Color.White, radius = 8f, center = Offset(cx, cy - h / 2f))
                    drawCircle(Color.White, radius = 8f, center = Offset(cx + w / 2f, cy))
                    drawCircle(GoldRing, radius = 9f, center = Offset(cx - w / 2f + 22f, cy - h / 2f + 22f))
                    drawCircle(Color.White, radius = 4f, center = Offset(cx - w / 2f + 22f, cy - h / 2f + 22f))
                }
                MaskType.NONE -> Unit
            }
            // Center pivot & centered feather handle below pivot (all 4 types per Page 17)
            drawCircle(Color.White, radius = 9f, center = Offset(cx, cy), style = Stroke(3f))
            drawLine(Color.White.copy(alpha = 0.65f), Offset(cx, cy + 12f), Offset(cx, cy + featherY - 12f), strokeWidth = 2f)
            drawCircle(GoldRing, radius = 14f, center = Offset(cx, cy + featherY))
            drawRoundRect(
                Color.White,
                topLeft = Offset(cx - 5.5f, cy + featherY - 5.5f),
                size = Size(11f, 11f),
                cornerRadius = CornerRadius(2.5f)
            )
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

        // Page 17: 4 Masking Options ONLY (Linear, Mirror, Radial, Rectangle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MaskTypeTile(MaskType.LINEAR, "Linear", mask.type == MaskType.LINEAR, Modifier.weight(1f)) {
                onUpdate(mask.copy(type = if (mask.type == MaskType.LINEAR) MaskType.NONE else MaskType.LINEAR))
            }
            MaskTypeTile(MaskType.MIRROR, "Mirror", mask.type == MaskType.MIRROR, Modifier.weight(1f)) {
                onUpdate(mask.copy(type = if (mask.type == MaskType.MIRROR) MaskType.NONE else MaskType.MIRROR))
            }
            MaskTypeTile(MaskType.RADIAL, "Radial", mask.type == MaskType.RADIAL, Modifier.weight(1f)) {
                onUpdate(mask.copy(type = if (mask.type == MaskType.RADIAL) MaskType.NONE else MaskType.RADIAL))
            }
            MaskTypeTile(MaskType.RECTANGLE, "Rectangle", mask.type == MaskType.RECTANGLE, Modifier.weight(1f)) {
                onUpdate(mask.copy(type = if (mask.type == MaskType.RECTANGLE) MaskType.NONE else MaskType.RECTANGLE))
            }
        }

        if (mask.type != MaskType.NONE) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Feather ${(mask.feather * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.28f))
                Slider(
                    value = mask.feather,
                    onValueChange = { onUpdate(mask.copy(feather = it)) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = GoldRing),
                    modifier = Modifier.weight(0.72f)
                )
            }
            if (mask.type == MaskType.RECTANGLE) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Corner ${(mask.cornerRadius * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.28f))
                    Slider(
                        value = mask.cornerRadius,
                        onValueChange = { onUpdate(mask.copy(cornerRadius = it)) },
                        valueRange = 0f..0.5f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = GoldRing),
                        modifier = Modifier.weight(0.72f)
                    )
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
                    .border(1.dp, if (mask.inverted) GoldRing else Color.Transparent, RoundedCornerShape(10.dp))
                    .testTag("mask_invert_button")
                    .clickable { onUpdate(mask.copy(inverted = !mask.inverted)) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.InvertColors, contentDescription = "Invert Mask", modifier = Modifier.size(18.dp), tint = if (mask.inverted) GoldRing else MaterialTheme.colorScheme.onSurface)
                Text("Invert", style = MaterialTheme.typography.labelMedium, color = if (mask.inverted) GoldRing else MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("mask_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = EmeraldAccent)
            }
        }
    }
}

@Composable
private fun MaskTypeTile(
    type: MaskType,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) GoldRing else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GoldRing.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, if (selected) GoldRing else Color.Transparent, RoundedCornerShape(10.dp))
            .testTag("mask_type_${type.name.lowercase()}")
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            drawRoundRect(tint.copy(alpha = 0.28f), Offset.Zero, size, CornerRadius(4f), style = Stroke(2f))
            when (type) {
                MaskType.LINEAR -> drawLine(tint, Offset(2f, size.height * 0.52f), Offset(size.width - 2f, size.height * 0.52f), strokeWidth = 3f)
                MaskType.MIRROR -> {
                    drawLine(tint, Offset(2f, size.height * 0.34f), Offset(size.width - 2f, size.height * 0.34f), strokeWidth = 2.6f)
                    drawLine(tint, Offset(2f, size.height * 0.66f), Offset(size.width - 2f, size.height * 0.66f), strokeWidth = 2.6f)
                }
                MaskType.RADIAL -> drawCircle(tint, radius = size.minDimension * 0.3f, style = Stroke(2.6f))
                MaskType.RECTANGLE -> drawRoundRect(tint, Offset(4f, 4f), Size(size.width - 8f, size.height - 8f), CornerRadius(4f), style = Stroke(2.6f))
                MaskType.NONE -> Unit
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, modifier = Modifier.padding(top = 4.dp))
    }
}
