package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import com.example.model.EffectParams
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SkyBlueAction
import kotlin.math.roundToInt

/**
 * EffectService.kt (Page 20)
 * 3D Oblique, Outline, Glow, and Background (Type 1 / Type 2) — all reusing ColorServicePanel.
 */
@Composable
fun EffectServicePanel(
    effects: EffectParams,
    onUpdate: (EffectParams) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=3D Oblique, 1=Outline, 2=Glow, 3=Background

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Effects", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("effect_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("3D Oblique", "Outline", "Glow", "Background").forEachIndexed { idx, label ->
                val sel = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) SkyBlueAction else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { tab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        when (tab) {
            0 -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("3D Oblique", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = effects.obliqueEnabled, onCheckedChange = { onUpdate(effects.copy(obliqueEnabled = it)) })
                }
                Text("Depth ${effects.obliqueDepth.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.obliqueDepth, onValueChange = { onUpdate(effects.copy(obliqueDepth = it, obliqueEnabled = true)) }, valueRange = 1f..30f)
                Text("Angle ${effects.obliqueAngleDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.obliqueAngleDeg, onValueChange = { onUpdate(effects.copy(obliqueAngleDeg = it, obliqueEnabled = true)) }, valueRange = 0f..360f)
                ColorServicePanel(spec = effects.obliqueColor, title = "3D Color", opacityLabel = "3D Opacity") {
                    onUpdate(effects.copy(obliqueColor = it, obliqueEnabled = true))
                }
            }
            1 -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Outline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = effects.outlineEnabled, onCheckedChange = { onUpdate(effects.copy(outlineEnabled = it)) })
                }
                Text("Weight +${effects.outlineWeight.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.outlineWeight, onValueChange = { onUpdate(effects.copy(outlineWeight = it, outlineEnabled = true)) }, valueRange = 1f..30f)
                ColorServicePanel(spec = effects.outlineColor, title = "Outline Color", opacityLabel = "Outline Opacity") {
                    onUpdate(effects.copy(outlineColor = it, outlineEnabled = true))
                }
            }
            2 -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Glow", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = effects.glowEnabled, onCheckedChange = { onUpdate(effects.copy(glowEnabled = it)) })
                }
                Text("Spread +${effects.glowSpread.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.glowSpread, onValueChange = { onUpdate(effects.copy(glowSpread = it, glowEnabled = true)) }, valueRange = 1f..40f)
                Text("Size +${effects.glowSize.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.glowSize, onValueChange = { onUpdate(effects.copy(glowSize = it, glowEnabled = true)) }, valueRange = 1f..40f)
                ColorServicePanel(spec = effects.glowColor, title = "Glow Color", opacityLabel = "Glow Opacity") {
                    onUpdate(effects.copy(glowColor = it, glowEnabled = true))
                }
            }
            else -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Background", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = effects.backgroundEnabled, onCheckedChange = { onUpdate(effects.copy(backgroundEnabled = it)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "TYPE 1 BACKGROUND", 2 to "TYPE 2 BACKGROUND").forEach { (typeId, lbl) ->
                        val sel = effects.backgroundType == typeId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) SkyBlueAction else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onUpdate(effects.copy(backgroundType = typeId, backgroundEnabled = true)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Text("Corner Radius ${effects.backgroundCornerRadius.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.backgroundCornerRadius, onValueChange = { onUpdate(effects.copy(backgroundCornerRadius = it, backgroundEnabled = true)) }, valueRange = 0f..40f)
                Text("Size ${effects.backgroundSize.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = effects.backgroundSize, onValueChange = { onUpdate(effects.copy(backgroundSize = it, backgroundEnabled = true)) }, valueRange = 0f..50f)
                ColorServicePanel(spec = effects.backgroundColor, title = "Background Color", opacityLabel = "Background Opacity") {
                    onUpdate(effects.copy(backgroundColor = it, backgroundEnabled = true))
                }
            }
        }
    }
}
