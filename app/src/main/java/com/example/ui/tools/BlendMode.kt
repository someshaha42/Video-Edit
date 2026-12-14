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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BlendModeType
import com.example.model.BlendParams
import com.example.model.DefaultSwatchColors
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * BlendMode.kt (Page 23)
 * 10 Blend Presets (Lighten, Screen, Dodge, Darken, Multiply, Overlay, Hard, Isolate, Contrast, Divide)
 * + Invert Mask + Solid Background + Opacity.
 */
@Composable
fun BlendModePanel(
    blend: BlendParams,
    onUpdate: (BlendParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Blend", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdate(BlendParams()) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Blend")
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("blend_confirm_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text("Invert", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Switch(checked = blend.invertMask, onCheckedChange = { onUpdate(blend.copy(invertMask = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text("Background", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Switch(checked = blend.solidBackgroundEnabled, onCheckedChange = { onUpdate(blend.copy(solidBackgroundEnabled = it)) })
            }
        }

        if (blend.solidBackgroundEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DefaultSwatchColors.forEach { argb ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(argb))
                            .border(
                                if (blend.solidBackgroundColorArgb == argb) 2.dp else 1.dp,
                                if (blend.solidBackgroundColorArgb == argb) EmeraldAccent else Color.Gray,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onUpdate(blend.copy(solidBackgroundColorArgb = argb)) }
                            .padding(14.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Opacity", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = blend.opacity,
                onValueChange = { onUpdate(blend.copy(opacity = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            Text("${(blend.opacity * 100).roundToInt()}", style = MaterialTheme.typography.labelMedium)
        }

        // Horizontal 10-Preset Carousel + Normal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BlendModeType.entries.forEach { mode ->
                val sel = blend.mode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) EmeraldAccent else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("blend_preset_${mode.name.lowercase()}")
                        .clickable { onUpdate(blend.copy(mode = mode)) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) Color.Black else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
