package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AspectRatioOption
import com.example.ui.theme.EmeraldAccent

/**
 * CanvasService.kt (Page 11)
 * Aspect ratios (Original, 9:16, 1:1, 16:9, 4:5, 5.8, 3:4, 4:3) + Canvas Zoom slider + Fit button.
 */
@Composable
fun CanvasServicePanel(
    aspectRatio: AspectRatioOption,
    zoom: Float,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onZoomChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1C1F26))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(modifier = Modifier.weight(1f))
            Text("Canvas", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("canvas_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = Color.White)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Zoom", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Slider(
                value = zoom,
                onValueChange = onZoomChange,
                valueRange = 0.25f..6.0f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF3E4451)),
                modifier = Modifier.weight(1f)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .testTag("canvas_fit_button")
                    .clickable { onZoomChange(1f) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.FitScreen, contentDescription = "Fit", tint = Color.Black, modifier = Modifier.size(18.dp))
                Text("Fit", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        val order = listOf(
            AspectRatioOption.ORIGINAL,
            AspectRatioOption.R_9_16,
            AspectRatioOption.R_1_1,
            AspectRatioOption.R_16_9,
            AspectRatioOption.R_4_5,
            AspectRatioOption.R_5_8,
            AspectRatioOption.R_3_4,
            AspectRatioOption.R_4_3
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            order.forEach { opt ->
                val selected = opt == aspectRatio
                val bg = when {
                    selected -> Color.White
                    opt == AspectRatioOption.R_5_8 -> Color(0xFFF3F4F6)
                    else -> Color(0xFF2B2F3A)
                }
                val fg = if (selected || opt == AspectRatioOption.R_5_8) Color.Black else Color.White
                val cardPadV = when (opt) {
                    AspectRatioOption.R_9_16, AspectRatioOption.R_5_8 -> 14.dp
                    AspectRatioOption.R_16_9, AspectRatioOption.R_4_3 -> 8.dp
                    else -> 11.dp
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(if (selected) 2.dp else 0.dp, if (selected) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("canvas_ratio_${opt.name.lowercase()}")
                        .clickable { onAspectRatioChange(opt) }
                        .padding(horizontal = 14.dp, vertical = cardPadV)
                ) {
                    when (opt) {
                        AspectRatioOption.ORIGINAL -> {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                drawRoundRect(fg, Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), CornerRadius(3f), style = Stroke(2.2f))
                                drawRoundRect(fg, Offset(6f, 6f), Size(size.width - 12f, size.height - 12f), CornerRadius(2f), style = Stroke(1.8f))
                            }
                        }
                        AspectRatioOption.R_9_16 -> Icon(Icons.Default.MusicNote, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        AspectRatioOption.R_1_1, AspectRatioOption.R_4_5 -> Icon(Icons.Default.CameraAlt, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        AspectRatioOption.R_16_9 -> Icon(Icons.Default.PlayArrow, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        AspectRatioOption.R_5_8 -> Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        else -> Spacer(modifier = Modifier.size(4.dp))
                    }
                    Text(opt.label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
