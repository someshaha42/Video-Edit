package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SpeedParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * SpeedService.kt (Page 24)
 * KeepPinch switch + tick-marked Pinch ruler + Speed | Or Graph radio toggle +
 * blue 0.5 1x 2x 3x 4x 5x tick ruler + percentage badge OR reusable KeyframeCubicGraphPanel.
 */
@Composable
fun SpeedServicePanel(
    speed: SpeedParams,
    onUpdate: (SpeedParams) -> Unit,
    onClose: () -> Unit
) {
    val speedBlue = Color(0xFF0A84FF)
    val onSpeedUpdate by rememberUpdatedState(onUpdate)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF101520))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // KeepPinch switch row (Page 24)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("KeepPinch", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Switch(
                checked = speed.keepPitch,
                onCheckedChange = { onUpdate(speed.copy(keepPitch = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = speedBlue),
                modifier = Modifier.testTag("speed_keep_pitch_switch")
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("speed_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        // Tick-marked Pinch slider row
        val pinchNormalized = ((speed.speedMultiplier - 0.5f) / 4.5f).coerceIn(0f, 1f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEDF2FA))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Pinch", style = MaterialTheme.typography.labelLarge, color = Color(0xFF1A202C), fontWeight = FontWeight.SemiBold)
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .pointerInput(speed) {
                        detectTapGestures { offset ->
                            if (!speed.keepPitch) {
                                val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSpeedUpdate(speed.copy(speedMultiplier = (0.5f + f * 4.5f).coerceIn(0.25f, 5f)))
                            }
                        }
                    }
                    .pointerInput(speed) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (!speed.keepPitch) {
                                val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSpeedUpdate(speed.copy(speedMultiplier = (0.5f + f * 4.5f).coerceIn(0.25f, 5f)))
                            }
                        }
                    }
            ) {
                val midY = size.height * 0.5f
                drawLine(Color(0xFFB7C4D8), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2.dp.toPx())
                for (i in 0..8) {
                    val tx = size.width * (i / 8f)
                    drawLine(Color(0xFF94A3B8), Offset(tx, midY - 6.dp.toPx()), Offset(tx, midY + 6.dp.toPx()), strokeWidth = 1.5.dp.toPx())
                }
                val thumbX = pinchNormalized * size.width
                drawLine(Color(0xFF608CE8), Offset(0f, midY), Offset(thumbX, midY), strokeWidth = 3.dp.toPx())
                drawCircle(
                    if (speed.keepPitch) Color(0xFF98B4ED) else Color(0xFF3A73F0),
                    radius = 7.dp.toPx(),
                    center = Offset(thumbX, midY)
                )
            }
        }

        // Speed Mode Header + Speed / Or Graph Radio Row
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = speedBlue)
            Text("Speed Mode", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onUpdate(speed.copy(useGraph = false)) }
            ) {
                RadioButton(
                    selected = !speed.useGraph,
                    onClick = { onUpdate(speed.copy(useGraph = false)) },
                    colors = RadioButtonDefaults.colors(selectedColor = speedBlue, unselectedColor = Color.White.copy(alpha = 0.7f))
                )
                Text("Speed", style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("speed_mode_graph")
                    .clickable { onUpdate(speed.copy(useGraph = true)) }
            ) {
                RadioButton(
                    selected = speed.useGraph,
                    onClick = { onUpdate(speed.copy(useGraph = true)) },
                    colors = RadioButtonDefaults.colors(selectedColor = speedBlue, unselectedColor = Color.White.copy(alpha = 0.7f))
                )
                Text("Or Graph", style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        }

        if (!speed.useGraph) {
            val marks = listOf(0.5f to "0.5", 1f to "1x", 2f to "2x", 3f to "3x", 4f to "4x", 5f to "5x")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF6F8FC))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 52.dp, end = 48.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    marks.forEach { (v, lbl) ->
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0A3C99),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onUpdate(speed.copy(speedMultiplier = v)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Speed", style = MaterialTheme.typography.labelLarge, color = Color(0xFF141923), fontWeight = FontWeight.SemiBold)
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSpeedUpdate(speed.copy(speedMultiplier = (0.5f + f * 4.5f).coerceIn(0.25f, 5f)))
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSpeedUpdate(speed.copy(speedMultiplier = (0.5f + f * 4.5f).coerceIn(0.25f, 5f)))
                                }
                            }
                    ) {
                        val y = size.height * 0.55f
                        drawLine(Color(0xFFCAD5E8), Offset(0f, y), Offset(size.width, y), strokeWidth = 3.dp.toPx())
                        for (i in 0..5) {
                            val tx = size.width * (i / 5f)
                            drawLine(Color(0xFF5A9BFF), Offset(tx, 2.dp.toPx()), Offset(tx, y), strokeWidth = 1.5.dp.toPx())
                        }
                        val f = ((speed.speedMultiplier - 0.5f) / 4.5f).coerceIn(0f, 1f)
                        val thumbX = f * size.width
                        drawLine(speedBlue, Offset(0f, y), Offset(thumbX, y), strokeWidth = 4.dp.toPx())
                        drawCircle(speedBlue, radius = 9.dp.toPx(), center = Offset(thumbX, y))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0A326E))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${(speed.speedMultiplier * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Reuses the exact same KeyframeCubicGraphPanel module!
            KeyframeCubicGraphPanel(
                curve = speed.speedCurve,
                title = "Speed Curve",
                onCurveChange = { onUpdate(speed.copy(speedCurve = it)) }
            )
        }
    }
}
