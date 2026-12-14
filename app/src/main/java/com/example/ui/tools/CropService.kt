package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AspectRatioOption
import com.example.model.CropParams
import com.example.model.LayerTransform
import com.example.ui.theme.EmeraldAccent
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * CropService.kt (Page 4)
 * Interactive crop frame with 4 corner & 4 edge green handles, Rule-of-Thirds grid,
 * Zero-Margin Tight Crop Fit, Flip, Mirror, Aspect Ratio presets, Fine-tune angle, and Direct Save.
 */
@Composable
fun CropCanvasOverlay(
    crop: CropParams,
    onChange: (CropParams) -> Unit
) {
    // 1=TL, 2=TR, 3=BL, 4=BR, 5=Move, 6=Top, 7=Bottom, 8=Left, 9=Right
    var activeHandle by remember { mutableIntStateOf(0) }
    val currentCrop by rememberUpdatedState(crop)
    val onCropUpdate by rememberUpdatedState(onChange)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p ->
                        val c = currentCrop
                        val l = c.left * size.width
                        val t = c.top * size.height
                        val r = c.right * size.width
                        val b = c.bottom * size.height
                        val midX = (l + r) * 0.5f
                        val midY = (t + b) * 0.5f
                        activeHandle = when {
                            hypot(p.x - l, p.y - t) < 64f -> 1
                            hypot(p.x - r, p.y - t) < 64f -> 2
                            hypot(p.x - l, p.y - b) < 64f -> 3
                            hypot(p.x - r, p.y - b) < 64f -> 4
                            hypot(p.x - midX, p.y - t) < 56f || (abs(p.y - t) < 42f && p.x in l..r) -> 6
                            hypot(p.x - midX, p.y - b) < 56f || (abs(p.y - b) < 42f && p.x in l..r) -> 7
                            hypot(p.x - l, p.y - midY) < 56f || (abs(p.x - l) < 42f && p.y in t..b) -> 8
                            hypot(p.x - r, p.y - midY) < 56f || (abs(p.x - r) < 42f && p.y in t..b) -> 9
                            p.x in l..r && p.y in t..b -> 5
                            else -> 0
                        }
                    },
                    onDragEnd = { activeHandle = 0 },
                    onDragCancel = { activeHandle = 0 },
                    onDrag = { change, drag ->
                        change.consume()
                        val c = currentCrop
                        val dx = drag.x / size.width.coerceAtLeast(1)
                        val dy = drag.y / size.height.coerceAtLeast(1)
                        val next = when (activeHandle) {
                            1 -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - 0.1f),
                                top = (c.top + dy).coerceIn(0f, c.bottom - 0.1f)
                            )
                            2 -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + 0.1f, 1f),
                                top = (c.top + dy).coerceIn(0f, c.bottom - 0.1f)
                            )
                            3 -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - 0.1f),
                                bottom = (c.bottom + dy).coerceIn(c.top + 0.1f, 1f)
                            )
                            4 -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + 0.1f, 1f),
                                bottom = (c.bottom + dy).coerceIn(c.top + 0.1f, 1f)
                            )
                            5 -> {
                                val w = c.right - c.left
                                val h = c.bottom - c.top
                                val nl = (c.left + dx).coerceIn(0f, 1f - w)
                                val nt = (c.top + dy).coerceIn(0f, 1f - h)
                                c.copy(left = nl, top = nt, right = nl + w, bottom = nt + h)
                            }
                            6 -> c.copy(top = (c.top + dy).coerceIn(0f, c.bottom - 0.1f))
                            7 -> c.copy(bottom = (c.bottom + dy).coerceIn(c.top + 0.1f, 1f))
                            8 -> c.copy(left = (c.left + dx).coerceIn(0f, c.right - 0.1f))
                            9 -> c.copy(right = (c.right + dx).coerceIn(c.left + 0.1f, 1f))
                            else -> c
                        }
                        onCropUpdate(next)
                    }
                )
            }
    ) {
        val l = crop.left * size.width
        val t = crop.top * size.height
        val r = crop.right * size.width
        val b = crop.bottom * size.height
        val w = r - l
        val h = b - t

        // Dim outside crop bounds
        drawRect(Color.Black.copy(alpha = 0.45f), Offset.Zero, Size(size.width, t))
        drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, b), Size(size.width, size.height - b))
        drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, t), Size(l, h))
        drawRect(Color.Black.copy(alpha = 0.45f), Offset(r, t), Size(size.width - r, h))

        // Rule-of-Thirds grid
        val thirdW = w / 3f
        val thirdH = h / 3f
        for (i in 1..2) {
            drawLine(Color.White.copy(alpha = 0.45f), Offset(l + thirdW * i, t), Offset(l + thirdW * i, b), 1.5f)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(l, t + thirdH * i), Offset(r, t + thirdH * i), 1.5f)
        }

        // Crop border
        drawRect(EmeraldAccent, Offset(l, t), Size(w, h), style = Stroke(3.5f))

        // 4 green circular corner handles
        listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { pt ->
            drawCircle(EmeraldAccent, radius = 12f, center = pt)
            drawCircle(Color.White, radius = 4.5f, center = pt)
        }

        // 4 green pill edge handles (Top, Bottom, Left, Right) per Page 4
        val pillLong = 34f
        val pillShort = 12f
        val midX = (l + r) * 0.5f
        val midY = (t + b) * 0.5f
        // Top & Bottom horizontal pills
        drawRoundRect(EmeraldAccent, Offset(midX - pillLong / 2f, t - pillShort / 2f), Size(pillLong, pillShort), CornerRadius(6f))
        drawRoundRect(EmeraldAccent, Offset(midX - pillLong / 2f, b - pillShort / 2f), Size(pillLong, pillShort), CornerRadius(6f))
        // Left & Right vertical pills
        drawRoundRect(EmeraldAccent, Offset(l - pillShort / 2f, midY - pillLong / 2f), Size(pillShort, pillLong), CornerRadius(6f))
        drawRoundRect(EmeraldAccent, Offset(r - pillShort / 2f, midY - pillLong / 2f), Size(pillShort, pillLong), CornerRadius(6f))
    }
}

@Composable
fun CropServicePanel(
    crop: CropParams,
    transform: LayerTransform,
    onUpdateCrop: (CropParams) -> Unit,
    onUpdateTransform: (LayerTransform) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDirectSaveFrame: () -> Unit,
    onClose: () -> Unit
) {
    var subMode by remember { mutableIntStateOf(0) } // 0=none, 1=canvas ratios, 2=adjust angle
    val dimW = ((crop.right - crop.left) * 1080).roundToInt()
    val dimH = ((crop.bottom - crop.top) * 1080).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top bar: Discard, Undo, Redo, Dimension Pill + Direct Save, Reset, Done
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("crop_discard_button")) {
                Icon(Icons.Default.Close, contentDescription = "Discard")
            }
            IconButton(onClick = onUndo) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = onRedo) {
                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.clickable { subMode = if (subMode == 1) 0 else 1 },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$dimW × $dimH", style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Aspect Presets", modifier = Modifier.size(16.dp))
                }
                Icon(
                    Icons.Default.Download,
                    contentDescription = "Direct save to gallery",
                    tint = EmeraldAccent,
                    modifier = Modifier
                        .size(18.dp)
                        .testTag("crop_direct_save_button")
                        .clickable(onClick = onDirectSaveFrame)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { onUpdateCrop(CropParams()) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Crop")
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("crop_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        if (subMode == 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioOption.entries.forEach { opt ->
                    val selected = crop.aspectRatio == opt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) EmeraldAccent else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val r = opt.ratio
                                if (r == null) {
                                    onUpdateCrop(crop.copy(aspectRatio = opt, left = 0f, top = 0f, right = 1f, bottom = 1f))
                                } else {
                                    val w = if (r >= 1f) 1f else r
                                    val h = if (r >= 1f) 1f / r else 1f
                                    onUpdateCrop(
                                        crop.copy(
                                            aspectRatio = opt,
                                            left = (1f - w) / 2f,
                                            top = (1f - h) / 2f,
                                            right = (1f + w) / 2f,
                                            bottom = (1f + h) / 2f
                                        )
                                    )
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            opt.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else if (subMode == 2) {
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Fine Angle", style = MaterialTheme.typography.labelMedium)
                    Text("${crop.fineAngleDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = crop.fineAngleDeg,
                    onValueChange = { onUpdateCrop(crop.copy(fineAngleDeg = it)) },
                    valueRange = -45f..45f
                )
            }
        }

        // Bottom Transform Tools: Tight Fit, Flip, Mirror, Canvas, Adjust
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CropToolButton("Tight Fit", Icons.Default.FitScreen, crop.left == 0f && crop.top == 0f && crop.right == 1f && crop.bottom == 1f) {
                onUpdateCrop(crop.copy(left = 0f, top = 0f, right = 1f, bottom = 1f, fineAngleDeg = 0f))
            }
            CropToolButton("Flip", Icons.Default.Flip, transform.flipHorizontal) {
                onUpdateTransform(transform.copy(flipHorizontal = !transform.flipHorizontal))
            }
            CropToolButton("Mirror", Icons.Default.SwapVert, transform.flipVertical) {
                onUpdateTransform(transform.copy(flipVertical = !transform.flipVertical))
            }
            CropToolButton("Canvas", Icons.Default.AspectRatio, subMode == 1) {
                subMode = if (subMode == 1) 0 else 1
            }
            CropToolButton("Adjust", Icons.Default.Tune, subMode == 2) {
                subMode = if (subMode == 2) 0 else 2
            }
        }
    }
}

@Composable
private fun CropToolButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) EmeraldAccent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) EmeraldAccent else MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) EmeraldAccent else MaterialTheme.colorScheme.onSurface)
    }
}
