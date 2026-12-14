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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BrushStyle
import com.example.model.DrawingStroke
import com.example.model.MosaicParams
import com.example.model.MosaicShape
import com.example.model.MosaicStyle
import com.example.model.SplinePoint
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * MosaicService.kt (Page 22)
 * Bounding box with top-left dismiss (X), 4 red edge anchors, bottom-right scale/rotate handle,
 * freehand Brush & Eraser painting, 4 mask shapes (Square/Circle/Pill/Teardrop),
 * and 5 visual style thumbnails (BLUR, GLASS, MOSAIC, HEXAGON, TRIANGLE).
 */
@Composable
fun MosaicCanvasOverlay(
    mosaic: MosaicParams,
    eraserActive: Boolean,
    onUpdate: (MosaicParams) -> Unit
) {
    if (!mosaic.enabled) return
    val currentMosaic by rememberUpdatedState(mosaic)
    val onMosaicUpdate by rememberUpdatedState(onUpdate)
    val currentEraser by rememberUpdatedState(eraserActive)

    if (mosaic.isBrushMode) {
        val activePoints = remember { mutableStateListOf<SplinePoint>() }
        var cursorPos by remember { mutableStateOf<Offset?>(null) }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mosaic.isBrushMode) {
                    detectDragGestures(
                        onDragStart = { p ->
                            cursorPos = p
                            activePoints.clear()
                            activePoints.add(SplinePoint(p.x / size.width.coerceAtLeast(1), p.y / size.height.coerceAtLeast(1)))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val p = change.position
                            cursorPos = p
                            activePoints.add(
                                SplinePoint(
                                    (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            )
                        },
                        onDragEnd = {
                            if (activePoints.isNotEmpty()) {
                                val m = currentMosaic
                                val stroke = DrawingStroke(
                                    id = UUID.randomUUID().toString(),
                                    points = activePoints.toList(),
                                    colorArgb = 0xFFFFFFFF.toInt(),
                                    thickness = 22f + m.intensity * 18f,
                                    opacity = m.opacity,
                                    hardness = 0.85f,
                                    stabilizer = 0.3f,
                                    style = if (currentEraser) BrushStyle.ERASER else BrushStyle.SOLID
                                )
                                onMosaicUpdate(m.copy(enabled = true, brushStrokes = m.brushStrokes + stroke))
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
            cursorPos?.let { pt ->
                drawCircle(
                    color = if (currentEraser) CoralPrimary else Color.White,
                    radius = 28f,
                    center = pt,
                    style = Stroke(3f)
                )
            }
        }
        return
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val m0 = currentMosaic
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
                    // 1=Dismiss(TL), 2=ScaleRotate(BR), 3=Top, 4=Bottom, 5=Left, 6=Right, 0=PanZoomRotate
                    val handle = when {
                        hypot(localStart.x + w / 2f, localStart.y + h / 2f) < 48f -> 1
                        hypot(localStart.x - w / 2f, localStart.y - h / 2f) < 52f -> 2
                        hypot(localStart.x, localStart.y + h / 2f) < 46f -> 3
                        hypot(localStart.x, localStart.y - h / 2f) < 46f -> 4
                        hypot(localStart.x + w / 2f, localStart.y) < 46f -> 5
                        hypot(localStart.x - w / 2f, localStart.y) < 46f -> 6
                        else -> 0
                    }

                    if (handle == 1) {
                        down.consume()
                        onMosaicUpdate(m0.copy(enabled = false))
                        return@awaitEachGesture
                    }

                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                        val m = currentMosaic
                        if (handle in 2..6 && event.changes.size == 1) {
                            val ch = event.changes[0]
                            val d = ch.position - ch.previousPosition
                            val ld = Offset(d.x * cosA + d.y * sinA, -d.x * sinA + d.y * cosA)
                            if (ch.positionChanged()) {
                                ch.consume()
                                when (handle) {
                                    2 -> {
                                        val prevVec = ch.previousPosition - Offset(m.centerX * size.width, m.centerY * size.height)
                                        val curVec = ch.position - Offset(m.centerX * size.width, m.centerY * size.height)
                                        val angleDelta = ((atan2(curVec.y, curVec.x) - atan2(prevVec.y, prevVec.x)) * 180.0 / PI).toFloat()
                                        val prevLen = hypot(prevVec.x, prevVec.y).coerceAtLeast(10f)
                                        val curLen = hypot(curVec.x, curVec.y).coerceAtLeast(10f)
                                        val ratio = (curLen / prevLen).coerceIn(0.85f, 1.15f)
                                        onMosaicUpdate(
                                            m.copy(
                                                width = (m.width * ratio).coerceIn(0.1f, 0.95f),
                                                height = (m.height * ratio).coerceIn(0.1f, 0.95f),
                                                rotationDeg = (m.rotationDeg + angleDelta) % 360f
                                            )
                                        )
                                    }
                                    3 -> onMosaicUpdate(m.copy(height = (m.height - ld.y * 2f / size.height.coerceAtLeast(1)).coerceIn(0.08f, 0.95f)))
                                    4 -> onMosaicUpdate(m.copy(height = (m.height + ld.y * 2f / size.height.coerceAtLeast(1)).coerceIn(0.08f, 0.95f)))
                                    5 -> onMosaicUpdate(m.copy(width = (m.width - ld.x * 2f / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.95f)))
                                    6 -> onMosaicUpdate(m.copy(width = (m.width + ld.x * 2f / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.95f)))
                                }
                            }
                        } else {
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val rot = event.calculateRotation()
                            if (pan != Offset.Zero || zoom != 1f || rot != 0f) {
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                onMosaicUpdate(
                                    m.copy(
                                        centerX = (m.centerX + pan.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f),
                                        centerY = (m.centerY + pan.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f),
                                        width = (m.width * zoom).coerceIn(0.1f, 0.95f),
                                        height = (m.height * zoom).coerceIn(0.1f, 0.95f),
                                        rotationDeg = (m.rotationDeg + rot) % 360f
                                    )
                                )
                            }
                        }
                    } while (true)
                }
            }
    ) {
        val cx = mosaic.centerX * size.width
        val cy = mosaic.centerY * size.height
        val w = mosaic.width * size.width
        val h = mosaic.height * size.height
        rotate(degrees = mosaic.rotationDeg, pivot = Offset(cx, cy)) {
            drawRect(Color.White, Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(3f))

            // Top-Left Dismiss (X) dark handle
            val tl = Offset(cx - w / 2f, cy - h / 2f)
            drawCircle(Color(0xDD111520), radius = 16f, center = tl)
            drawCircle(Color.White, radius = 16f, center = tl, style = Stroke(2f))
            drawLine(Color.White, tl + Offset(-6f, -6f), tl + Offset(6f, 6f), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(Color.White, tl + Offset(6f, -6f), tl + Offset(-6f, 6f), strokeWidth = 2.4f, cap = StrokeCap.Round)

            // 4 Red Edge Anchor handles
            val anchors = listOf(
                Offset(cx, cy - h / 2f),
                Offset(cx, cy + h / 2f),
                Offset(cx - w / 2f, cy),
                Offset(cx + w / 2f, cy)
            )
            anchors.forEach { drawCircle(CoralPrimary, radius = 11f, center = it) }

            // Bottom-Right Scale & Rotate coral handle
            val br = Offset(cx + w / 2f, cy + h / 2f)
            drawCircle(CoralPrimary, radius = 17f, center = br)
            drawCircle(Color.White, radius = 17f, center = br, style = Stroke(2f))
            drawLine(Color.White, br + Offset(-6f, -6f), br + Offset(6f, 6f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun MosaicServicePanel(
    mosaic: MosaicParams,
    eraserActive: Boolean,
    onEraserActiveChange: (Boolean) -> Unit,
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
        // Top Action Bar (Reset, Redo, Undo, Confirm) matching Page 22
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdate(MosaicParams(enabled = true)) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset")
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
            IconButton(onClick = onClose, modifier = Modifier.testTag("mosaic_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        // Compact side-by-side Intensity & Opacity sliders with Page 22 icons
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CenterFocusWeak, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White.copy(alpha = 0.8f))
                    Text("Intensity", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("${(mosaic.intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
                Slider(
                    value = mosaic.intensity,
                    onValueChange = { onUpdate(mosaic.copy(enabled = true, intensity = it)) },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.8f))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White.copy(alpha = 0.8f))
                    Text("Opacity", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("${(mosaic.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
                Slider(
                    value = mosaic.opacity,
                    onValueChange = { onUpdate(mosaic.copy(enabled = true, opacity = it)) },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.8f))
                )
            }
        }

        // Eraser, Brush, and 4 Shape icons (Square, Circle, Pill, Teardrop) per Page 22
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val eraserSel = mosaic.isBrushMode && eraserActive
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (eraserSel) CoralPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (eraserSel) CoralPrimary else Color.Transparent, RoundedCornerShape(10.dp))
                    .testTag("mosaic_eraser_mode")
                    .clickable {
                        onEraserActiveChange(true)
                        onUpdate(mosaic.copy(enabled = true, isBrushMode = true))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoFixNormal, contentDescription = "Eraser Mode", tint = if (eraserSel) CoralPrimary else Color.White)
            }

            val brushSel = mosaic.isBrushMode && !eraserActive
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (brushSel) EmeraldAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (brushSel) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                    .testTag("mosaic_brush_mode")
                    .clickable {
                        onEraserActiveChange(false)
                        onUpdate(mosaic.copy(enabled = true, isBrushMode = true))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Brush, contentDescription = "Brush Mode", tint = if (brushSel) EmeraldAccent else Color.White)
            }

            MosaicShape.entries.forEach { shape ->
                val sel = !mosaic.isBrushMode && mosaic.shape == shape
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (sel) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("mosaic_shape_${shape.name.lowercase()}")
                        .clickable { onUpdate(mosaic.copy(enabled = true, isBrushMode = false, shape = shape)) },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val c = if (sel) Color.White else Color.White.copy(alpha = 0.72f)
                        when (shape) {
                            MosaicShape.SQUARE -> drawRoundRect(c, Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), CornerRadius(3f))
                            MosaicShape.CIRCLE -> drawCircle(c, radius = size.minDimension * 0.42f)
                            MosaicShape.PILL -> drawRoundRect(c, Offset(1f, size.height * 0.24f), Size(size.width - 2f, size.height * 0.52f), CornerRadius(12f))
                            MosaicShape.TEARDROP -> {
                                val p = Path().apply {
                                    moveTo(size.width * 0.5f, 1.5f)
                                    cubicTo(size.width * 0.92f, size.height * 0.48f, size.width * 0.88f, size.height * 0.95f, size.width * 0.5f, size.height * 0.95f)
                                    cubicTo(size.width * 0.12f, size.height * 0.95f, size.width * 0.08f, size.height * 0.48f, size.width * 0.5f, 1.5f)
                                    close()
                                }
                                drawPath(p, c)
                            }
                        }
                    }
                }
            }
        }

        // 5 Visual Effect Style Thumbnails: BLUR, GLASS, MOSAIC, HEXAGON, TRIANGLE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MosaicStyle.entries.forEach { st ->
                val sel = mosaic.style == st
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF232B3A) else Color(0xFF171B24))
                        .border(1.5.dp, if (sel) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("mosaic_style_${st.name.lowercase()}")
                        .clickable { onUpdate(mosaic.copy(enabled = true, style = st)) }
                        .padding(6.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF3E4656))
                    ) {
                        when (st) {
                            MosaicStyle.BLUR -> {
                                drawCircle(Color(0xFFE0B28C).copy(alpha = 0.7f), radius = size.minDimension * 0.38f)
                                drawCircle(Color(0xFF9FB8D8).copy(alpha = 0.45f), radius = size.minDimension * 0.25f, center = Offset(size.width * 0.35f, size.height * 0.35f))
                            }
                            MosaicStyle.GLASS -> {
                                for (i in 0..4) {
                                    drawRect(Color.White.copy(alpha = if (i % 2 == 0) 0.28f else 0.1f), Offset(i * size.width / 5f, 0f), Size(size.width / 5f, size.height))
                                }
                            }
                            MosaicStyle.MOSAIC -> {
                                val cell = size.width / 4f
                                for (r in 0..3) for (c in 0..3) {
                                    val tone = 0.25f + ((r * 3 + c * 5) % 6) * 0.1f
                                    drawRect(Color(tone, tone * 0.85f, tone * 0.72f), Offset(c * cell, r * cell), Size(cell, cell))
                                }
                            }
                            MosaicStyle.HEXAGON -> {
                                val cell = size.width / 3f
                                for (r in 0..2) for (c in 0..2) {
                                    drawCircle(Color(0xFFD0A98A).copy(alpha = 0.45f + (c * 0.15f)), radius = cell * 0.45f, center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell))
                                }
                            }
                            MosaicStyle.TRIANGLE -> {
                                val p1 = Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.5f, 0f); lineTo(size.width, size.height); close() }
                                val p2 = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.5f, size.height); lineTo(size.width, 0f); close() }
                                drawPath(p1, Color(0xFFD79F7E).copy(alpha = 0.75f))
                                drawPath(p2, Color(0xFF6B7F9E).copy(alpha = 0.55f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        st.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (sel) Color.White else Color.White.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
