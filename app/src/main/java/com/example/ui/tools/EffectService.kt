package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EffectParams
import com.example.ui.theme.SkyBlueAction
import kotlin.math.roundToInt

/**
 * EffectService.kt (Page 20)
 * Crisp light (#F6F8FC) sheet for 3D Oblique, Outline, Glow, and Type 1 / Type 2 Background,
 * sharing gradient pill sliders, ColorServicePanel, and live GPU canvas Eyedropper.
 */
@Composable
fun EffectServicePanel(
    effects: EffectParams,
    onStartEyedropper: ((Int) -> Unit) -> Unit,
    onUpdate: (EffectParams) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=3D Oblique, 1=Outline, 2=Glow, 3=Background

    Surface(
        color = Color(0xFFF6F8FC),
        contentColor = Color(0xFF141923),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Effects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.testTag("effect_done_button")) {
                    Icon(Icons.Default.Check, contentDescription = "Done", tint = SkyBlueAction)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("3D Oblique", "Outline", "Glow", "Background").forEachIndexed { idx, label ->
                    val sel = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFF1A73E8) else Color(0xFFE6EBF3))
                            .testTag("effect_tab_$idx")
                            .clickable { tab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) Color.White else Color(0xFF2B3242),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            val switchColors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF5C7CFF),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD2E1)
            )

            when (tab) {
                0 -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("3D Oblique", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                        Switch(checked = effects.obliqueEnabled, onCheckedChange = { onUpdate(effects.copy(obliqueEnabled = it)) }, colors = switchColors)
                    }
                    TextureGradientSlider("Depth", "${effects.obliqueDepth.roundToInt()}", effects.obliqueDepth, 1f..30f) {
                        onUpdate(effects.copy(obliqueDepth = it, obliqueEnabled = true))
                    }
                    TextureGradientSlider("Angle", "${effects.obliqueAngleDeg.roundToInt()}°", effects.obliqueAngleDeg, 0f..360f) {
                        onUpdate(effects.copy(obliqueAngleDeg = it, obliqueEnabled = true))
                    }
                    ColorServicePanel(
                        spec = effects.obliqueColor,
                        title = "3D Color",
                        opacityLabel = "3D Opacity",
                        onEyedropperClick = {
                            onStartEyedropper { col ->
                                onUpdate(effects.copy(obliqueColor = effects.obliqueColor.copy(primaryColorArgb = col), obliqueEnabled = true))
                            }
                        }
                    ) {
                        onUpdate(effects.copy(obliqueColor = it, obliqueEnabled = true))
                    }
                }
                1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Outline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                        Switch(checked = effects.outlineEnabled, onCheckedChange = { onUpdate(effects.copy(outlineEnabled = it)) }, colors = switchColors)
                    }
                    TextureGradientSlider("Weight", "+${effects.outlineWeight.roundToInt()}", effects.outlineWeight, 1f..30f) {
                        onUpdate(effects.copy(outlineWeight = it, outlineEnabled = true))
                    }
                    ColorServicePanel(
                        spec = effects.outlineColor,
                        title = "Outline Color",
                        opacityLabel = "Outline Opacity",
                        onEyedropperClick = {
                            onStartEyedropper { col ->
                                onUpdate(effects.copy(outlineColor = effects.outlineColor.copy(primaryColorArgb = col), outlineEnabled = true))
                            }
                        }
                    ) {
                        onUpdate(effects.copy(outlineColor = it, outlineEnabled = true))
                    }
                }
                2 -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Glow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                        Switch(checked = effects.glowEnabled, onCheckedChange = { onUpdate(effects.copy(glowEnabled = it)) }, colors = switchColors)
                    }
                    TextureGradientSlider("Spread", "+${effects.glowSpread.roundToInt()}", effects.glowSpread, 1f..40f) {
                        onUpdate(effects.copy(glowSpread = it, glowEnabled = true))
                    }
                    TextureGradientSlider("Size", "+${effects.glowSize.roundToInt()}", effects.glowSize, 1f..40f) {
                        onUpdate(effects.copy(glowSize = it, glowEnabled = true))
                    }
                    ColorServicePanel(
                        spec = effects.glowColor,
                        title = "Glow Color",
                        opacityLabel = "Glow Opacity",
                        onEyedropperClick = {
                            onStartEyedropper { col ->
                                onUpdate(effects.copy(glowColor = effects.glowColor.copy(primaryColorArgb = col), glowEnabled = true))
                            }
                        }
                    ) {
                        onUpdate(effects.copy(glowColor = it, glowEnabled = true))
                    }
                }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Background", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                        Switch(checked = effects.backgroundEnabled, onCheckedChange = { onUpdate(effects.copy(backgroundEnabled = it)) }, colors = switchColors)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "TYPE 1 BACKGROUND", 2 to "TYPE 2 BACKGROUND").forEach { (typeId, lbl) ->
                            val sel = effects.backgroundType == typeId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) Color(0xFF1A73E8) else Color(0xFFE6EBF3))
                                    .border(1.5.dp, if (sel) Color(0xFF1A73E8) else Color(0xFFC5CDD9), RoundedCornerShape(8.dp))
                                    .clickable { onUpdate(effects.copy(backgroundType = typeId, backgroundEnabled = true)) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (sel) Color.White else Color(0xFF141923))
                            }
                        }
                    }
                    TextureGradientSlider("Corner Radius", "${effects.backgroundCornerRadius.roundToInt()}", effects.backgroundCornerRadius, 0f..40f) {
                        onUpdate(effects.copy(backgroundCornerRadius = it, backgroundEnabled = true))
                    }
                    TextureGradientSlider("Size", "${effects.backgroundSize.roundToInt()}", effects.backgroundSize, 0f..50f) {
                        onUpdate(effects.copy(backgroundSize = it, backgroundEnabled = true))
                    }
                    ColorServicePanel(
                        spec = effects.backgroundColor,
                        title = "Background Color",
                        opacityLabel = "Background Opacity",
                        onEyedropperClick = {
                            onStartEyedropper { col ->
                                onUpdate(effects.copy(backgroundColor = effects.backgroundColor.copy(primaryColorArgb = col), backgroundEnabled = true))
                            }
                        }
                    ) {
                        onUpdate(effects.copy(backgroundColor = it, backgroundEnabled = true))
                    }
                }
            }
        }
    }
}
