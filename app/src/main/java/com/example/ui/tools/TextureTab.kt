package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.TextureOverlayParams
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SkyBlueAction
import java.util.Locale
import kotlin.math.roundToInt

/**
 * TextureTab.kt (Page 5)
 * Texture masked inside layer with Zoom, Move X, Move Y, Rotate, and Opacity controls.
 */
@Composable
fun TextureTabPanel(
    params: TextureOverlayParams,
    onPickTexture: () -> Unit,
    onUpdate: (TextureOverlayParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Texture", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("texture_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        if (params.imageUri == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "No texture selected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SkyBlueAction)
                        .testTag("texture_pick_button")
                        .clickable(onClick = onPickTexture),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick Texture", tint = Color.White)
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Texture, contentDescription = null, tint = SkyBlueAction)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Texture", style = MaterialTheme.typography.labelLarge)
                    Text("Masked inside layer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (params.enabled) SkyBlueAction else Color.Gray)
                        .clickable { onUpdate(params.copy(enabled = !params.enabled)) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (params.enabled) "ON" else "OFF", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
                IconButton(onClick = { onUpdate(TextureOverlayParams()) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove Texture")
                }
                IconButton(onClick = onPickTexture) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Replace Texture", tint = SkyBlueAction)
                }
            }

            TexSlider("Zoom", String.format(Locale.US, "%.2fx", params.zoom), params.zoom, 0.25f..8f) {
                onUpdate(params.copy(zoom = it))
            }
            TexSlider("Move X", "${(params.moveX * 100).roundToInt()}%", params.moveX, -2f..2f) {
                onUpdate(params.copy(moveX = it))
            }
            TexSlider("Move Y", "${(params.moveY * 100).roundToInt()}%", params.moveY, -2f..2f) {
                onUpdate(params.copy(moveY = it))
            }
            TexSlider("Rotate", "${params.rotateDeg.roundToInt()}°", params.rotateDeg, -180f..180f) {
                onUpdate(params.copy(rotateDeg = it))
            }
            TexSlider("Opacity", "${(params.opacity * 100).roundToInt()}%", params.opacity, 0f..1f) {
                onUpdate(params.copy(opacity = it))
            }
        }
    }
}

@Composable
private fun TexSlider(
    label: String,
    valueStr: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(valueStr, style = MaterialTheme.typography.labelMedium, color = SkyBlueAction)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SkyBlueAction)
        )
    }
}
