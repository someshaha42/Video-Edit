package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ThreeDAxisTab
import com.example.model.ThreeDParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * ThreeDService.kt (Page 18 - "3dservice.kt")
 * Exclusive active axis tab lock (Yaw / Pitch / Roll) + active-axis canvas visual arrow +
 * 1-finger drag + 2-finger pinch zoom + endless seamless ruler slider.
 */
@Composable
fun ThreeDCanvasOverlay(
    activeTab: ThreeDAxisTab,
    params: ThreeDParams,
    onUpdate: (ThreeDParams) -> Unit
) {
    val currentTab by rememberUpdatedState(activeTab)
    val currentParams by rememberUpdatedState(params)
    val on3dUpdate by rememberUpdatedState(onUpdate)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(activeTab) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val tab = currentTab
                    val p = currentParams
                    val nextZoom = (p.zoomScale * zoom).coerceIn(0.3f, 3f)
                    val deltaDeg = when (tab) {
                        ThreeDAxisTab.YAW -> pan.x * 0.25f
                        ThreeDAxisTab.PITCH -> -pan.y * 0.25f
                        ThreeDAxisTab.ROLL -> (pan.x + pan.y) * 0.22f
                    }
                    on3dUpdate(
                        when (tab) {
                            ThreeDAxisTab.YAW -> p.copy(yawDeg = p.yawDeg + deltaDeg, zoomScale = nextZoom)
                            ThreeDAxisTab.PITCH -> p.copy(pitchDeg = p.pitchDeg + deltaDeg, zoomScale = nextZoom)
                            ThreeDAxisTab.ROLL -> p.copy(rollDeg = p.rollDeg + deltaDeg, zoomScale = nextZoom)
                        }
                    )
                }
            }
    ) {
        // Exclusive Active Canvas Interaction Arrow (Page 18)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val arrowColor = Color(0xFF4CD6E8)
            when (activeTab) {
                ThreeDAxisTab.YAW -> {
                    drawArc(
                        color = arrowColor,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - 120f, cy - 45f),
                        size = Size(240f, 90f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawCircle(arrowColor, radius = 8f, center = Offset(cx - 110f, cy - 15f))
                    drawCircle(arrowColor, radius = 8f, center = Offset(cx + 110f, cy - 15f))
                }
                ThreeDAxisTab.PITCH -> {
                    drawArc(
                        color = arrowColor,
                        startAngle = -70f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - 45f, cy - 120f),
                        size = Size(90f, 240f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawCircle(arrowColor, radius = 8f, center = Offset(cx + 15f, cy - 110f))
                    drawCircle(arrowColor, radius = 8f, center = Offset(cx + 15f, cy + 110f))
                }
                ThreeDAxisTab.ROLL -> {
                    drawArc(
                        color = arrowColor,
                        startAngle = -45f,
                        sweepAngle = 285f,
                        useCenter = false,
                        topLeft = Offset(cx - 95f, cy - 95f),
                        size = Size(190f, 190f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawCircle(arrowColor, radius = 8f, center = Offset(cx + 67f, cy - 67f))
                }
            }
        }

        // Top-left & Top-right status indicators from Page 18
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xBB10141E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("3D MODE: ACTIVE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = EmeraldAccent)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xBB10141E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    "TOUCH INPUT: 1-FINGER ACTIVE AXIS | 2-FINGER ZOOM",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Bottom-left Gesture Sync pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xCC121722))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                "Gesture Sync: Canvas Drag ⇄ Slider Scroll",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
fun ThreeDServicePanel(
    activeTab: ThreeDAxisTab,
    params: ThreeDParams,
    onTabChange: (ThreeDAxisTab) -> Unit,
    onUpdate: (ThreeDParams) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClose: () -> Unit
) {
    val activeAngle = when (activeTab) {
        ThreeDAxisTab.YAW -> params.yawDeg
        ThreeDAxisTab.PITCH -> params.pitchDeg
        ThreeDAxisTab.ROLL -> params.rollDeg
    }
    val currentTab by rememberUpdatedState(activeTab)
    val currentParams by rememberUpdatedState(params)
    val on3dUpdate by rememberUpdatedState(onUpdate)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode Selection Tabs (Exclusive Active Tab Lock)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tabs = listOf(
                Triple(ThreeDAxisTab.YAW, "Horizontal (Yaw)", Icons.Default.SwapHoriz),
                Triple(ThreeDAxisTab.PITCH, "Vertical (Pitch)", Icons.Default.SwapVert),
                Triple(ThreeDAxisTab.ROLL, "Roll (Z)", Icons.Default.RotateRight)
            )
            tabs.forEach { (tab, label, icon) ->
                val sel = tab == activeTab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF1A2934) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (sel) Color(0xFF4CD6E8) else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("3d_tab_${tab.name.lowercase()}")
                        .clickable { onTabChange(tab) }
                        .padding(vertical = 8.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = if (sel) Color(0xFF4CD6E8) else MaterialTheme.colorScheme.onSurface)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) Color(0xFF4CD6E8) else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Infinite Seamless Ruler Slider Row synced with canvas gesture
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Slider", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF10141D))
                    .testTag("3d_infinite_slider")
                    .pointerInput(activeTab) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val p = currentParams
                            val delta = dragAmount.x * 0.35f
                            on3dUpdate(
                                when (currentTab) {
                                    ThreeDAxisTab.YAW -> p.copy(yawDeg = p.yawDeg + delta)
                                    ThreeDAxisTab.PITCH -> p.copy(pitchDeg = p.pitchDeg + delta)
                                    ThreeDAxisTab.ROLL -> p.copy(rollDeg = p.rollDeg + delta)
                                }
                            )
                        }
                    }
            ) {
                val center = size.width / 2f
                val stepPx = 14f
                val rawOffset = ((activeAngle * 2.4f) % stepPx + stepPx) % stepPx
                var x = rawOffset
                var tickIdx = 0
                while (x < size.width) {
                    val isMajor = tickIdx % 5 == 0
                    val h = if (isMajor) size.height * 0.56f else size.height * 0.28f
                    drawLine(
                        color = Color.White.copy(alpha = if (isMajor) 0.7f else 0.35f),
                        start = Offset(x, size.height * 0.5f - h * 0.5f),
                        end = Offset(x, size.height * 0.5f + h * 0.5f),
                        strokeWidth = 2f
                    )
                    x += stepPx
                    tickIdx++
                }
                drawLine(EmeraldAccent, Offset(center, 4f), Offset(center, size.height - 4f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            }
            Text("${activeAngle.roundToInt()}°", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
        }

        // Bottom Bar: Cancel, Active Tab Reset, Undo, Redo, Confirm
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close") }
            IconButton(onClick = {
                onUpdate(
                    when (activeTab) {
                        ThreeDAxisTab.YAW -> params.copy(yawDeg = 0f)
                        ThreeDAxisTab.PITCH -> params.copy(pitchDeg = 0f)
                        ThreeDAxisTab.ROLL -> params.copy(rollDeg = 0f)
                    }
                )
            }) { Icon(Icons.Default.Refresh, contentDescription = "Reset Active Axis") }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
            IconButton(onClick = onRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("3d_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }
    }
}
