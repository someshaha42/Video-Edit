package com.example.ui.tools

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AdjustParams
import com.example.model.HslChannelAdjust
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldRing
import kotlin.math.roundToInt

/**
 * AdjustOption.kt (Page 15 - "AdjestOption.kt")
 * Global Opacity + Exposure, Saturation, Shadow, 8-Channel HSL, Sharpen, Hue.
 */
@Composable
fun AdjustOptionPanel(
    params: AdjustParams,
    onUpdate: (AdjustParams) -> Unit,
    onClose: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(3) } // 0=Exposure,1=Sat,2=Shadow,3=HSL,4=Sharpen,5=Hue

    val hslBandColors = remember {
        listOf(
            Color(0xFFFF3B30), // Red
            Color(0xFFFF9500), // Orange
            Color(0xFFFFCC00), // Yellow
            Color(0xFF34C759), // Green
            Color(0xFF00C7BE), // Cyan
            Color(0xFF007AFF), // Blue
            Color(0xFFAF52DE), // Purple
            Color(0xFFFF2D55)  // Magenta
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header & Global Layer Opacity
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Adjust", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${(params.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = GoldRing)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Opacity", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = params.opacity,
                onValueChange = { onUpdate(params.copy(opacity = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
        }

        // Tool Carousel
        val items = listOf(
            Triple("EXPOSURE", params.exposure.roundToInt(), Icons.Default.Brightness6),
            Triple("SATURATION", params.saturation.roundToInt(), Icons.Default.Tonality),
            Triple("SHADOW", params.shadow.roundToInt(), Icons.Default.Contrast),
            Triple("HSL", 0, Icons.Default.ColorLens),
            Triple("SHARPEN", params.sharpen.roundToInt(), Icons.Default.ChangeHistory),
            Triple("HUE", params.hue.roundToInt(), Icons.Default.Grain)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items.forEachIndexed { idx, (label, valInt, icon) ->
                val active = activeTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .testTag("adjust_tab_${label.lowercase()}")
                        .clickable { activeTab = idx }
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, if (active) GoldRing else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (valInt != 0 && idx != 3) {
                            Text(
                                text = if (valInt > 0) "+$valInt" else "$valInt",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) GoldRing else MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(icon, contentDescription = label, tint = if (active) GoldRing else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) GoldRing else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Dedicated Sub-Controls
        when (activeTab) {
            0 -> AdjustSliderRow("Exposure", "${params.exposure.roundToInt()}", params.exposure, -100f..100f) {
                onUpdate(params.copy(exposure = it))
            }
            1 -> AdjustSliderRow("Saturation", "${params.saturation.roundToInt()}", params.saturation, -100f..100f) {
                onUpdate(params.copy(saturation = it))
            }
            2 -> AdjustSliderRow("Shadow", "${params.shadow.roundToInt()}", params.shadow, -100f..100f) {
                onUpdate(params.copy(shadow = it))
            }
            3 -> {
                // 8-Channel HSL Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    hslBandColors.forEachIndexed { idx, color ->
                        val sel = params.selectedHslChannel == idx
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                                .testTag("hsl_channel_$idx")
                                .clickable { onUpdate(params.copy(selectedHslChannel = idx)) }
                        )
                    }
                }
                val ch = params.hslChannels.getOrElse(params.selectedHslChannel) { HslChannelAdjust() }
                fun updateChannel(nextCh: HslChannelAdjust) {
                    val list = params.hslChannels.toMutableList()
                    if (params.selectedHslChannel in list.indices) {
                        list[params.selectedHslChannel] = nextCh
                    }
                    onUpdate(params.copy(hslChannels = list))
                }
                AdjustSliderRow("Hue", "${ch.hue.roundToInt()}", ch.hue, -180f..180f) {
                    updateChannel(ch.copy(hue = it))
                }
                AdjustSliderRow("Saturation", "${ch.saturation.roundToInt()}", ch.saturation, -100f..100f) {
                    updateChannel(ch.copy(saturation = it))
                }
                AdjustSliderRow("Lightness", "${ch.lightness.roundToInt()}", ch.lightness, -100f..100f) {
                    updateChannel(ch.copy(lightness = it))
                }
            }
            4 -> AdjustSliderRow("Sharpen", "${params.sharpen.roundToInt()}", params.sharpen, 0f..100f) {
                onUpdate(params.copy(sharpen = it))
            }
            5 -> AdjustSliderRow("Hue", "${params.hue.roundToInt()}°", params.hue, -180f..180f) {
                onUpdate(params.copy(hue = it))
            }
        }

        // Bottom Bar: Cancel, Reset, Confirm
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Cancel") }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdate(AdjustParams()) }, modifier = Modifier.testTag("adjust_reset_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Adjustments")
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("adjust_apply_button")) {
                Icon(Icons.Default.Check, contentDescription = "Apply", tint = EmeraldAccent)
            }
        }
    }
}

@Composable
private fun AdjustSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.24f))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = GoldRing),
            modifier = Modifier.weight(0.60f)
        )
        Box(
            modifier = Modifier
                .weight(0.16f)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(valueText, style = MaterialTheme.typography.labelSmall)
        }
    }
}
