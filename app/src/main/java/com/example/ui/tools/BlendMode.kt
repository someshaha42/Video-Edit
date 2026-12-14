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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlendModeType
import com.example.model.BlendParams
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * BlendMode.kt (Page 23)
 * 10 Blend Presets (Lighten, Screen, Dodge, Darken, Multiply, Overlay, Hard, Isolate, Contrast, Divide)
 * + Invert Mask + Background Switch + Color Palette Dropdown (9 swatches + Spectrum wheel + Eyedropper) + Opacity.
 */
@Composable
fun BlendModePanel(
    blend: BlendParams,
    onStartEyedropper: ((Int) -> Unit) -> Unit,
    onUpdate: (BlendParams) -> Unit,
    onClose: () -> Unit
) {
    var paletteExpanded by remember { mutableStateOf(false) }
    var showSpectrumDialog by remember { mutableStateOf(false) }

    val quickNineColors = remember {
        listOf(
            0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF34C759.toInt(),
            0xFFAF52DE.toInt(), 0xFFFF3B30.toInt(), 0xFFFFCC00.toInt(),
            0xFF00C7BE.toInt(), 0xFF007AFF.toInt(), 0xFFFF2D55.toInt()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF151821))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(modifier = Modifier.width(36.dp))
            Text("Blend", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdate(BlendParams()) }, modifier = Modifier.testTag("blend_reset_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Blend", tint = Color.White)
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("blend_confirm_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        // Invert | Background | Palette Dropdown toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.InvertColors, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                Text("Invert", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(1f))
                Switch(
                    checked = blend.invertMask,
                    onCheckedChange = { onUpdate(blend.copy(invertMask = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldAccent)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1.35f)
            ) {
                Icon(Icons.Default.FlipToBack, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                Text("Background", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(1f))
                Switch(
                    checked = blend.solidBackgroundEnabled,
                    onCheckedChange = { enabled ->
                        onUpdate(blend.copy(solidBackgroundEnabled = enabled))
                        if (enabled) paletteExpanded = true
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldAccent)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(blend.solidBackgroundColorArgb))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        .testTag("blend_palette_dropdown_btn")
                        .clickable { paletteExpanded = !paletteExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (paletteExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Color Palette Dropdown",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Color Palette Dropdown (Page 23: 9 swatches + spectrum wheel + canvas eyedropper)
        if (paletteExpanded) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF232836))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (rowIdx in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (colIdx in 0..2) {
                            val idx = rowIdx * 3 + colIdx
                            val argb = quickNineColors[idx]
                            val sel = blend.solidBackgroundColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        if (sel) 2.5.dp else 1.dp,
                                        if (sel) EmeraldAccent else Color.White.copy(alpha = 0.35f),
                                        CircleShape
                                    )
                                    .clickable {
                                        onUpdate(blend.copy(solidBackgroundEnabled = true, solidBackgroundColorArgb = argb))
                                    }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                            .clickable { showSpectrumDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Spectrum Wheel", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF333A4D))
                            .testTag("blend_eyedropper_button")
                            .clickable {
                                onStartEyedropper { col ->
                                    onUpdate(blend.copy(solidBackgroundEnabled = true, solidBackgroundColorArgb = col))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Colorize, contentDescription = "Canvas Eyedropper", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Opacity Slider
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
            Text("Opacity", style = MaterialTheme.typography.labelMedium, color = Color.White)
            Slider(
                value = blend.opacity,
                onValueChange = { onUpdate(blend.copy(opacity = it)) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF353C4D)),
                modifier = Modifier.weight(1f)
            )
            Text("${(blend.opacity * 100).roundToInt()}", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }

        // Horizontal 10-Preset Thumbnail Strip + Normal (Page 23)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BlendModeType.entries.forEach { mode ->
                val sel = blend.mode == mode
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF283042) else Color(0xFF1D222E))
                        .border(1.5.dp, if (sel) EmeraldAccent else Color.Transparent, RoundedCornerShape(10.dp))
                        .testTag("blend_preset_${mode.name.lowercase()}")
                        .clickable { onUpdate(blend.copy(mode = mode)) }
                        .padding(4.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF2A3142))
                    ) {
                        val tint1 = when (mode) {
                            BlendModeType.NORMAL -> Color(0xFFE0B48C)
                            BlendModeType.LIGHTEN -> Color(0xFFFFD8A8)
                            BlendModeType.SCREEN -> Color(0xFF9BE7FF)
                            BlendModeType.DODGE -> Color(0xFFFFF59D)
                            BlendModeType.DARKEN -> Color(0xFF4A6B82)
                            BlendModeType.MULTIPLY -> Color(0xFF543C6E)
                            BlendModeType.OVERLAY -> Color(0xFF81C784)
                            BlendModeType.HARD -> Color(0xFFFF8A65)
                            BlendModeType.ISOLATE -> Color(0xFF80CBC4)
                            BlendModeType.CONTRAST -> Color(0xFFCE93D8)
                            BlendModeType.DIVIDE -> Color(0xFFFFCC80)
                        }
                        val tint2 = when (mode) {
                            BlendModeType.DARKEN, BlendModeType.MULTIPLY -> Color(0xFF202A3A)
                            BlendModeType.ISOLATE -> Color(0xFFB2DFDB)
                            BlendModeType.DIVIDE -> Color(0xFFFFE0B2)
                            else -> Color(0xFF425573)
                        }
                        drawRect(tint2, Offset.Zero, size)
                        drawCircle(tint1.copy(alpha = 0.85f), radius = size.minDimension * 0.34f, center = Offset(size.width * 0.44f, size.height * 0.44f))
                        drawRect(Color.White.copy(alpha = 0.16f), Offset(size.width * 0.35f, size.height * 0.35f), Size(size.width * 0.55f, size.height * 0.55f))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = if (sel) EmeraldAccent else Color.White.copy(alpha = 0.82f),
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (showSpectrumDialog) {
        var hue by remember { mutableFloatStateOf(0f) }
        var sat by remember { mutableFloatStateOf(1f) }
        var light by remember { mutableFloatStateOf(0.5f) }
        val previewColor = remember(hue, sat, light) { Color.hsl(hue, sat, light) }
        AlertDialog(
            onDismissRequest = { showSpectrumDialog = false },
            title = { Text("Backdrop Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(8.dp)).background(previewColor))
                    RainbowHueBar(hue = hue, onHueChange = { hue = it })
                    Slider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
                    Slider(value = light, onValueChange = { light = it }, valueRange = 0.05f..0.95f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdate(blend.copy(solidBackgroundEnabled = true, solidBackgroundColorArgb = previewColor.toArgb()))
                    showSpectrumDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showSpectrumDialog = false }) { Text("Cancel") }
            }
        )
    }
}
