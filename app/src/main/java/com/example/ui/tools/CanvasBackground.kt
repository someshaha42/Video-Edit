package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CanvasBackgroundConfig
import com.example.model.CanvasBackgroundType
import com.example.model.DefaultSwatchColors
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * CanvasBackground.kt (Page 27 - "Canvasbackground.kt")
 * None, Custom Image Upload, Blur Intensity Presets, Solid Color, Gradients, Patterns, Textures.
 */
@Composable
fun CanvasBackgroundPanel(
    config: CanvasBackgroundConfig,
    onPickBackgroundImage: () -> Unit,
    onUpdate: (CanvasBackgroundConfig) -> Unit,
    onClose: () -> Unit
) {
    val gradients = listOf(
        0xFF0F2027.toInt() to 0xFF2C5364.toInt(),
        0xFFFF5E62.toInt() to 0xFFFF9966.toInt(),
        0xFF1A2980.toInt() to 0xFF26D0CE.toInt(),
        0xFF4B1248.toInt() to 0xFFF0C27B.toInt(),
        0xFF11998E.toInt() to 0xFF38EF7D.toInt()
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Canvas Background", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("bg_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        // Top row: None | Upload | Blur presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onUpdate(config.copy(type = CanvasBackgroundType.NONE)) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Block, contentDescription = "No Background")
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("bg_upload_image_button")
                    .clickable(onClick = onPickBackgroundImage),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Upload Background Image")
            }

            listOf(0f, 0.25f, 0.5f, 0.75f, 1.0f).forEach { blur ->
                val sel = config.type == CanvasBackgroundType.IMAGE && config.blurLevel == blur
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) EmeraldAccent else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onUpdate(config.copy(type = CanvasBackgroundType.IMAGE, blurLevel = blur)) }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Text(
                        "Blur ${(blur * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) Color.Black else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // COLOR row
        Text("COLOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DefaultSwatchColors.forEach { argb ->
                val sel = config.type == CanvasBackgroundType.COLOR && config.primaryColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(argb))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.Gray, RoundedCornerShape(8.dp))
                        .clickable { onUpdate(config.copy(type = CanvasBackgroundType.COLOR, primaryColorArgb = argb)) }
                )
            }
        }

        // GRADIENT row
        Text("GRADIENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

        // PATTERN row
        Text("PATTERN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Dots", "Chevron", "Grid", "Stripes").forEachIndexed { idx, label ->
                val sel = config.type == CanvasBackgroundType.PATTERN && config.patternIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) EmeraldAccent else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            onUpdate(
                                config.copy(
                                    type = CanvasBackgroundType.PATTERN,
                                    patternIndex = idx,
                                    primaryColorArgb = 0xFF1A2233.toInt(),
                                    secondaryColorArgb = 0xFF2E3D59.toInt()
                                )
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) Color.Black else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // TEXTURE row
        Text("TEXTURE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val textures = listOf(
                Triple("Paper", 0xFFEAE3D2.toInt(), 0xFFD8CEB8.toInt()),
                Triple("Linen", 0xFF3E4A59.toInt(), 0xFF2C3542.toInt()),
                Triple("Kraft", 0xFFB8926A.toInt(), 0xFF9E7750.toInt()),
                Triple("Marble", 0xFFDDE3EA.toInt(), 0xFFB0BAC9.toInt())
            )
            textures.forEachIndexed { idx, (lbl, c1, c2) ->
                val sel = config.type == CanvasBackgroundType.TEXTURE && config.textureIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(c1))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) EmeraldAccent else Color.Gray, RoundedCornerShape(8.dp))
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
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = Color.Black)
                }
            }
        }
    }
}
