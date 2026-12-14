package com.example.ui.tools

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gesture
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SplineDrawingEngine
import com.example.model.BrushStyle
import com.example.model.DrawingStroke
import com.example.model.SplinePoint
import com.example.ui.theme.EmeraldAccent
import java.util.UUID

/**
 * DrawingService.kt (Page 25)
 * Smooth Drawing Tool using Catmull-Rom Spline + OpenGL GL_TRIANGLE_STRIP,
 * 2x2 parameter grid with icons & 'Real Time' stabilizer badge, Rainbow spectrum bar,
 * Eraser + 7 Canvas-drawn curved-stroke preset cards.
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
    val curColor by rememberUpdatedState(colorArgb)
    val curThick by rememberUpdatedState(thickness)
    val curOpacity by rememberUpdatedState(opacity)
    val curHard by rememberUpdatedState(hardness)
    val curStab by rememberUpdatedState(stabilizer)
    val curStyle by rememberUpdatedState(style)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        activeId = UUID.randomUUID().toString()
                        val nx = (start.x / size.width.coerceAtLeast(1)) * 2f - 1f
                        val ny = 1f - (start.y / size.height.coerceAtLeast(1)) * 2f
                        val first = SplinePoint(nx, ny)
                        activePoints = listOf(first)
                        onLiveStrokeUpdate(
                            DrawingStroke(activeId, activePoints, curColor, curThick, curOpacity, curHard, curStab, curStyle)
                        )
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val rawX = (change.position.x / size.width.coerceAtLeast(1)) * 2f - 1f
                        val rawY = 1f - (change.position.y / size.height.coerceAtLeast(1)) * 2f
                        val stabilized = SplineDrawingEngine.stabilizePoint(
                            activePoints.lastOrNull(),
                            rawX,
                            rawY,
                            curStab
                        )
                        activePoints = activePoints + stabilized
                        onLiveStrokeUpdate(
                            DrawingStroke(activeId, activePoints, curColor, curThick, curOpacity, curHard, curStab, curStyle)
                        )
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            onCommitStroke(
                                DrawingStroke(activeId, activePoints, curColor, curThick, curOpacity, curHard, curStab, curStyle)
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
    val activeStrokeColor = remember(hue) { Color.hsl(hue, 0.95f, 0.55f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF171A21))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = Color.White) }
            IconButton(onClick = onRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = Color.White) }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onReset) { Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color.White) }
            IconButton(onClick = onClose, modifier = Modifier.testTag("drawing_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        // 2x2 Parameter Grid matching Page 25 exact icons & 'Real Time' badge
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.GridOn, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                    Text("Opacity", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                Slider(
                    value = opacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.BlurCircular, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                    Text("Hardness", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                Slider(
                    value = hardness,
                    onValueChange = onHardnessChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f))
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Adjust, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                    Text("Thickness", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                Slider(
                    value = thickness,
                    onValueChange = onThicknessChange,
                    valueRange = 1f..20f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Gesture, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                    Text("Stabilizer", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                Slider(
                    value = stabilizer,
                    onValueChange = onStabilizerChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f))
                )
                Text(
                    "Real Time",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        RainbowHueBar(hue = hue, onHueChange = onHueChange)

        // Eraser + 7 Curved Stroke Style Visual Preset Cards (Page 25)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val eraserSel = style == BrushStyle.ERASER
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (eraserSel) Color(0xFF2D3342) else Color(0xFF222631))
                    .border(1.5.dp, if (eraserSel) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                    .testTag("brush_style_eraser")
                    .clickable { onStyleChange(BrushStyle.ERASER) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoFixNormal, contentDescription = "Eraser", tint = Color.White, modifier = Modifier.size(22.dp))
            }

            listOf(
                BrushStyle.SOLID,
                BrushStyle.TAPERED,
                BrushStyle.DASHED,
                BrushStyle.ARROW,
                BrushStyle.NEON,
                BrushStyle.HIGHLIGHTER,
                BrushStyle.CALLIGRAPHY
            ).forEach { bs ->
                val sel = bs == style
                val strokeColor = if (sel) activeStrokeColor else Color.White.copy(alpha = 0.85f)
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF2B3140) else Color(0xFF20242F))
                        .border(1.5.dp, if (sel) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("brush_style_${bs.name.lowercase()}")
                        .clickable { onStyleChange(bs) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val p = Path().apply {
                            moveTo(w * 0.14f, h * 0.78f)
                            cubicTo(w * 0.14f, h * 0.25f, w * 0.55f, h * 0.18f, w * 0.52f, h * 0.52f)
                            cubicTo(w * 0.48f, h * 0.82f, w * 0.86f, h * 0.72f, w * 0.86f, h * 0.24f)
                        }
                        when (bs) {
                            BrushStyle.SOLID -> drawPath(p, strokeColor, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
                            BrushStyle.TAPERED -> {
                                drawPath(p, strokeColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                                drawCircle(strokeColor, radius = 3.2.dp.toPx(), center = Offset(w * 0.5f, h * 0.48f))
                            }
                            BrushStyle.DASHED -> drawPath(
                                p,
                                strokeColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                            )
                            BrushStyle.ARROW -> {
                                drawPath(p, strokeColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                                drawLine(strokeColor, Offset(w * 0.7f, h * 0.22f), Offset(w * 0.86f, h * 0.24f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(strokeColor, Offset(w * 0.84f, h * 0.42f), Offset(w * 0.86f, h * 0.24f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                            }
                            BrushStyle.NEON -> {
                                drawPath(p, activeStrokeColor.copy(alpha = 0.42f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                                drawPath(p, Color.White, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                            }
                            BrushStyle.HIGHLIGHTER -> drawPath(
                                p,
                                activeStrokeColor.copy(alpha = 0.55f),
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Butt)
                            )
                            BrushStyle.CALLIGRAPHY -> drawPath(
                                p,
                                strokeColor,
                                style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Square)
                            )
                            BrushStyle.ERASER -> Unit
                        }
                    }
                }
            }
        }
    }
}
