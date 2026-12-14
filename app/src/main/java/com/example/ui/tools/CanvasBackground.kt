package com.example.ui.tools

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CanvasBackgroundConfig
import com.example.model.CanvasBackgroundType
import com.example.model.DefaultSwatchColors
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * CanvasBackground.kt (Page 27 - "Canvasbackground.kt")
 * None, Custom Image Upload, 5 circular progressive Blur Presets, GPU Eyedropper + Spectrum Wheel +
 * Solid Colors, 8 Gradients, 8 visual Pattern tiles, and 5 tactile Texture tiles matching OpenGL shaders.
 */
@Composable
fun CanvasBackgroundPanel(
    config: CanvasBackgroundConfig,
    onPickBackgroundImage: () -> Unit,
    onStartEyedropper: ((Int) -> Unit) -> Unit,
    onUpdate: (CanvasBackgroundConfig) -> Unit,
    onClose: () -> Unit
) {
    var showSpectrumDialog by remember { mutableStateOf(false) }

    val gradients = listOf(
        0xFFE8EEF5.toInt() to 0xFFD0D9E8.toInt(),
        0xFF232B38.toInt() to 0xFF4B5568.toInt(),
        0xFFFF5E62.toInt() to 0xFFFF9966.toInt(),
        0xFF1A2980.toInt() to 0xFF26D0CE.toInt(),
        0xFF4B1248.toInt() to 0xFFF0C27B.toInt(),
        0xFF11998E.toInt() to 0xFF38EF7D.toInt(),
        0xFFFC5C7D.toInt() to 0xFF6A82FB.toInt(),
        0xFF0F2027.toInt() to 0xFF2C5364.toInt()
    )

    val patterns = listOf(
        Triple("Dots", 0xFFF2F4F8.toInt(), 0xFF222834.toInt()),
        Triple("Chevron", 0xFF41D3BD.toInt(), 0xFFFFFFFF.toInt()),
        Triple("Grid", 0xFFE3ECF8.toInt(), 0xFF5D7699.toInt()),
        Triple("Stripes", 0xFFFFE53B.toInt(), 0xFFFFB703.toInt()),
        Triple("Polka", 0xFFFBFBFB.toInt(), 0xFF1D2432.toInt()),
        Triple("Rings", 0xFF243B55.toInt(), 0xFF9FB8D8.toInt()),
        Triple("Checker", 0xFF111827.toInt(), 0xFF374151.toInt()),
        Triple("Diamond", 0xFF8E24AA.toInt(), 0xFFF8BBD0.toInt())
    )

    val textures = listOf(
        Triple("Paper", 0xFFEAE3D2.toInt(), 0xFFD8CEB8.toInt()),
        Triple("Linen", 0xFF3E4A59.toInt(), 0xFF2C3542.toInt()),
        Triple("Kraft", 0xFFB8926A.toInt(), 0xFF9E7750.toInt()),
        Triple("Marble", 0xFFF3CED8.toInt(), 0xFFD8849C.toInt()),
        Triple("Slate", 0xFF1E242E.toInt(), 0xFF343E4F.toInt())
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF171A22))
            .heightIn(max = 390.dp)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Canvas Background", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("bg_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        // Top row: None | Upload | 5 Circular Progressive Blur Thumbnails (Page 27)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF252A36))
                    .border(if (config.type == CanvasBackgroundType.NONE) 2.dp else 0.dp, EmeraldAccent, CircleShape)
                    .clickable { onUpdate(config.copy(type = CanvasBackgroundType.NONE)) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Block, contentDescription = "No Background", tint = Color.White)
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF252A36))
                    .testTag("bg_upload_image_button")
                    .clickable(onClick = onPickBackgroundImage),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Upload Background Image", tint = Color.White)
            }

            listOf(0f, 0.25f, 0.5f, 0.75f, 1.0f).forEach { blur ->
                val sel = config.type == CanvasBackgroundType.IMAGE && config.blurLevel == blur
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFFD5E1EE), Color(0xFF5D728A))))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable { onUpdate(config.copy(type = CanvasBackgroundType.IMAGE, blurLevel = blur)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (config.imageUri != null) {
                        UriBitmapThumbnail(
                            uriString = config.imageUri,
                            contentDescription = "Blur ${(blur * 100).roundToInt()}%",
                            modifier = Modifier
                                .matchParentSize()
                                .blur((blur * 8f).dp, BlurredEdgeTreatmentCompat)
                        )
                    } else {
                        Text(
                            "${(blur * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10141D)
                        )
                    }
                }
            }
        }

        // COLOR row with Eyedropper + Spectrum Wheel + Swatches
        Text("COLOR", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF272D3B))
                    .testTag("bg_eyedropper_button")
                    .clickable {
                        onStartEyedropper { col ->
                            onUpdate(config.copy(type = CanvasBackgroundType.COLOR, primaryColorArgb = col))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Colorize, contentDescription = "Eyedropper", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                    .clickable { showSpectrumDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Palette, contentDescription = "Color Spectrum", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            DefaultSwatchColors.forEach { argb ->
                val sel = config.type == CanvasBackgroundType.COLOR && config.primaryColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(argb))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .clickable { onUpdate(config.copy(type = CanvasBackgroundType.COLOR, primaryColorArgb = argb)) }
                )
            }
        }

        // GRADIENT row
        Text("GRADIENT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            gradients.forEach { (c1, c2) ->
                val sel = config.type == CanvasBackgroundType.GRADIENT && config.primaryColorArgb == c1
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(Color(c1), Color(c2))))
                        .border(if (sel) 2.5.dp else 0.dp, EmeraldAccent, RoundedCornerShape(8.dp))
                        .clickable {
                            onUpdate(config.copy(type = CanvasBackgroundType.GRADIENT, primaryColorArgb = c1, secondaryColorArgb = c2))
                        }
                )
            }
        }

        // PATTERN visual grid matching shader uPatternIndex 0..7
        Text("PATTERN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            patterns.forEachIndexed { idx, (_, c1, c2) ->
                val sel = config.type == CanvasBackgroundType.PATTERN && config.patternIndex == idx
                Canvas(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(c1))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .testTag("bg_pattern_$idx")
                        .clickable {
                            onUpdate(
                                config.copy(
                                    type = CanvasBackgroundType.PATTERN,
                                    patternIndex = idx,
                                    primaryColorArgb = c1,
                                    secondaryColorArgb = c2
                                )
                            )
                        }
                ) {
                    val sec = Color(c2)
                    when (idx) {
                        0, 4 -> { // Dots / Polka
                            for (r in 0..3) for (c in 0..3) {
                                drawCircle(sec, radius = if (idx == 4 && (r + c) % 2 == 0) 4.dp.toPx() else 2.dp.toPx(), center = Offset((c + 0.5f) * size.width / 4f, (r + 0.5f) * size.height / 4f))
                            }
                        }
                        1 -> { // Chevron
                            for (r in 0..3) {
                                val y = r * size.height / 4f + 4.dp.toPx()
                                val p = Path().apply {
                                    moveTo(0f, y)
                                    lineTo(size.width * 0.25f, y + 6.dp.toPx())
                                    lineTo(size.width * 0.5f, y)
                                    lineTo(size.width * 0.75f, y + 6.dp.toPx())
                                    lineTo(size.width, y)
                                }
                                drawPath(p, sec, style = Stroke(2.dp.toPx()))
                            }
                        }
                        2 -> { // Grid
                            for (i in 1..3) {
                                drawLine(sec, Offset(i * size.width / 4f, 0f), Offset(i * size.width / 4f, size.height), strokeWidth = 1.5.dp.toPx())
                                drawLine(sec, Offset(0f, i * size.height / 4f), Offset(size.width, i * size.height / 4f), strokeWidth = 1.5.dp.toPx())
                            }
                        }
                        3 -> { // Diagonal Stripes
                            for (i in -2..5) {
                                val sx = i * size.width / 4f
                                drawLine(sec, Offset(sx, 0f), Offset(sx + size.height, size.height), strokeWidth = 3.dp.toPx())
                            }
                        }
                        5 -> { // Concentric Rings
                            for (r in 0..1) for (c in 0..1) {
                                drawCircle(sec, radius = size.width * 0.2f, center = Offset((c + 0.5f) * size.width / 2f, (r + 0.5f) * size.height / 2f), style = Stroke(2.dp.toPx()))
                            }
                        }
                        6 -> { // Checkerboard
                            val step = size.width / 4f
                            for (r in 0..3) for (c in 0..3) {
                                if ((r + c) % 2 == 0) drawRect(sec, Offset(c * step, r * step), Size(step, step))
                            }
                        }
                        else -> { // Diamond Lattice
                            for (r in 0..2) for (c in 0..2) {
                                val cx = (c + 0.5f) * size.width / 3f
                                val cy = (r + 0.5f) * size.height / 3f
                                drawRect(sec, Offset(cx - 4f, cy - 4f), Size(8f, 8f), style = Stroke(1.8.dp.toPx()))
                            }
                        }
                    }
                }
            }
        }

        // TEXTURE tactile swatches matching shader uTextureIndex 0..4
        Text("TEXTURE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            textures.forEachIndexed { idx, (_, c1, c2) ->
                val sel = config.type == CanvasBackgroundType.TEXTURE && config.textureIndex == idx
                Canvas(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(c1))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .testTag("bg_texture_$idx")
                        .clickable {
                            onUpdate(
                                config.copy(
                                    type = CanvasBackgroundType.TEXTURE,
                                    textureIndex = idx,
                                    primaryColorArgb = c1,
                                    secondaryColorArgb = c2
                                )
                            )
                        }
                ) {
                    val sec = Color(c2)
                    when (idx) {
                        0, 2 -> { // Paper / Kraft grain
                            for (i in 0..14) {
                                val px = ((i * 37) % 100) / 100f * size.width
                                val py = ((i * 53) % 100) / 100f * size.height
                                drawCircle(sec.copy(alpha = 0.45f), radius = 1.6.dp.toPx(), center = Offset(px, py))
                            }
                        }
                        1 -> { // Linen weave
                            for (i in 1..6) {
                                drawLine(sec.copy(alpha = 0.5f), Offset(0f, i * size.height / 7f), Offset(size.width, i * size.height / 7f), strokeWidth = 1.dp.toPx())
                                drawLine(sec.copy(alpha = 0.5f), Offset(i * size.width / 7f, 0f), Offset(i * size.width / 7f, size.height), strokeWidth = 1.dp.toPx())
                            }
                        }
                        else -> { // Marble / Slate veins
                            val vein = Path().apply {
                                moveTo(0f, size.height * 0.3f)
                                cubicTo(size.width * 0.35f, size.height * 0.1f, size.width * 0.65f, size.height * 0.8f, size.width, size.height * 0.45f)
                            }
                            drawPath(vein, sec.copy(alpha = 0.65f), style = Stroke(2.2.dp.toPx()))
                        }
                    }
                }
            }
        }
    }

    if (showSpectrumDialog) {
        var hue by remember { mutableFloatStateOf(0f) }
        var sat by remember { mutableFloatStateOf(0.85f) }
        var light by remember { mutableFloatStateOf(0.5f) }
        val previewColor = remember(hue, sat, light) { Color.hsl(hue, sat, light) }
        AlertDialog(
            onDismissRequest = { showSpectrumDialog = false },
            title = { Text("Background Color") },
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
                    onUpdate(config.copy(type = CanvasBackgroundType.COLOR, primaryColorArgb = previewColor.toArgb()))
                    showSpectrumDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showSpectrumDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private val BlurredEdgeTreatmentCompat = BlurredEdgeTreatment.Rectangle
