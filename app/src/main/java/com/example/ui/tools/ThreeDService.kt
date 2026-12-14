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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ThreeDAxisTab
import com.example.model.ThreeDParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * ThreeDService.kt (Page 18 - "3dservice.kt")
 * Exclusive active axis tab lock (Yaw / Pitch / Roll) + 1-finger drag + 2-finger zoom + infinite ruler slider.
 */
@Composable
fun ThreeDCanvasOverlay(
    activeTab: ThreeDAxisTab,
    params: ThreeDParams,
    onUpdate: (ThreeDParams) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(activeTab, params) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val deltaDeg = when (activeTab) {
                        ThreeDAxisTab.YAW -> pan.x * 0.25f
                        ThreeDAxisTab.PITCH -> -pan.y * 0.25f
                        ThreeDAxisTab.ROLL -> (pan.x + pan.y) * 0.22f
                    }
                    onUpdate(
                        when (activeTab) {
                            ThreeDAxisTab.YAW -> params.copy(
                                yawDeg = params.yawDeg + deltaDeg,
                                zoomScale = (params.zoomScale * zoom).coerceIn(0.3f, 3f)
                            )
                            ThreeDAxisTab.PITCH -> params.copy(
                                pitchDeg = params.pitchDeg + deltaDeg,
                                zoomScale = (params.zoomScale * zoom).coerceIn(0.3f, 3f)
                            )
                            ThreeDAxisTab.ROLL -> params.copy(
                                rollDeg = params.rollDeg + deltaDeg,
                                zoomScale = (params.zoomScale * zoom).coerceIn(0.3f, 3f)
                            )
                        }
                    )
                }
            }
    )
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("3D MODE: ACTIVE", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
            Text("${activeAngle.roundToInt()}°", style = MaterialTheme.typography.labelLarge)
        }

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
                        .background(if (sel) EmeraldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, if (sel) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("3d_tab_${tab.name.lowercase()}")
                        .clickable { onTabChange(tab) }
                        .padding(vertical = 8.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = if (sel) EmeraldAccent else MaterialTheme.colorScheme.onSurface)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) EmeraldAccent else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Infinite Seamless Ruler Slider synced with canvas gesture
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF10141D))
                .testTag("3d_infinite_slider")
                .pointerInput(activeTab, params) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount.x * 0.35f
                        onUpdate(
                            when (activeTab) {
                                ThreeDAxisTab.YAW -> params.copy(yawDeg = params.yawDeg + delta)
                                ThreeDAxisTab.PITCH -> params.copy(pitchDeg = params.pitchDeg + delta)
                                ThreeDAxisTab.ROLL -> params.copy(rollDeg = params.rollDeg + delta)
                            }
                        )
                    }
                }
        ) {
            val center = size.width / 2f
            val stepPx = 18f
            val offsetPx = (activeAngle * 2f) % stepPx
            var x = offsetPx
            while (x < size.width) {
                val h = if (((x - offsetPx) / stepPx).roundToInt() % 5 == 0) size.height * 0.55f else size.height * 0.3f
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(x, size.height - h - 6f),
                    end = Offset(x, size.height - 6f),
                    strokeWidth = 2f
                )
                x += stepPx
            }
            drawLine(EmeraldAccent, Offset(center, 4f), Offset(center, size.height - 4f), strokeWidth = 4f)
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
