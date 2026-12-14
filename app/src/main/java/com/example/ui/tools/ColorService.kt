package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ColorFillMode
import com.example.model.ColorSpec
import com.example.model.DefaultSwatchColors
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SkyBlueAction
import kotlin.math.roundToInt

/**
 * ColorService.kt (Page 21)
 * Reusable color controller used by EffectService, BlendMode, CanvasBackground, and Text tools.
 */
@Composable
fun ColorServicePanel(
    spec: ColorSpec,
    title: String = "3D Color",
    opacityLabel: String = "Opacity",
    showModes: Boolean = true,
    onEyedropperClick: (() -> Unit)? = null,
    onChange: (ColorSpec) -> Unit
) {
    var showSpectrumDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showModes) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorFillMode.entries.forEach { mode ->
                    val selected = spec.mode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) SkyBlueAction else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("color_mode_${mode.name.lowercase()}")
                            .clickable { onChange(spec.copy(mode = mode)) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(title, style = MaterialTheme.typography.labelLarge)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onEyedropperClick != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .testTag("color_eyedropper_button")
                        .clickable(onClick = onEyedropperClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Colorize, contentDescription = "Eyedropper", modifier = Modifier.size(18.dp))
                }
            }

            // Spectrum rainbow wheel button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                            )
                        )
                    )
                    .testTag("color_spectrum_button")
                    .clickable { showSpectrumDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Palette, contentDescription = "Spectrum Wheel", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            DefaultSwatchColors.forEach { argb ->
                val isSelected = spec.primaryColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) EmeraldAccent else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onChange(spec.copy(primaryColorArgb = argb)) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(opacityLabel, style = MaterialTheme.typography.bodyMedium)
            Text("${(spec.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
        }

        Slider(
            value = spec.opacity,
            onValueChange = { onChange(spec.copy(opacity = it)) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = SkyBlueAction,
                activeTrackColor = EmeraldAccent
            ),
            modifier = Modifier.testTag("color_opacity_slider")
        )
    }

    if (showSpectrumDialog) {
        var hue by remember { mutableFloatStateOf(0f) }
        var sat by remember { mutableFloatStateOf(1f) }
        var light by remember { mutableFloatStateOf(0.5f) }
        val previewColor = remember(hue, sat, light) {
            Color.hsl(hue, sat, light)
        }
        AlertDialog(
            onDismissRequest = { showSpectrumDialog = false },
            title = { Text("Color Spectrum") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewColor)
                    )
                    RainbowHueBar(hue = hue, onHueChange = { hue = it })
                    Text("Saturation ${(sat * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
                    Text("Lightness ${(light * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = light, onValueChange = { light = it }, valueRange = 0.05f..0.95f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(spec.copy(primaryColorArgb = previewColor.toArgb()))
                    showSpectrumDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showSpectrumDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun RainbowHueBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val rainbow = remember {
        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    onHueChange(((pos.x / size.width).coerceIn(0f, 1f)) * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onHueChange(((change.position.x / size.width).coerceIn(0f, 1f)) * 360f)
                }
            }
    ) {
        drawRect(Brush.horizontalGradient(rainbow))
        val cx = (hue / 360f).coerceIn(0f, 1f) * size.width
        drawCircle(color = Color.White, radius = size.height * 0.48f, center = Offset(cx, size.height / 2f))
        drawCircle(color = Color.hsl(hue, 1f, 0.5f), radius = size.height * 0.34f, center = Offset(cx, size.height / 2f))
    }
}
