package com.example.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EditorToolId
import com.example.model.LayerType
import com.example.model.StudioLayer
import com.example.model.StudioProject
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldGroupBar
import com.example.ui.theme.SkyBlueAction
import java.util.Locale

@Composable
fun GroupModeTopBar(
    selectedCount: Int,
    isPlaying: Boolean,
    onExit: () -> Unit,
    onSelectAll: () -> Unit,
    onAlignCenter: () -> Unit,
    onGroupLayers: () -> Unit,
    onDeleteSelected: () -> Unit,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(EmeraldGroupBar)
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onExit, modifier = Modifier.testTag("group_close_button")) {
            Icon(Icons.Default.Close, contentDescription = "Exit Group Mode", tint = Color.Black)
        }
        Text(
            "$selectedCount layers selected",
            style = MaterialTheme.typography.titleSmall,
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onSelectAll, modifier = Modifier.testTag("group_select_all_button")) {
            Icon(Icons.Default.SelectAll, contentDescription = "Select All Bounds", tint = Color.Black)
        }
        IconButton(onClick = onAlignCenter, modifier = Modifier.testTag("group_align_button")) {
            Icon(Icons.Default.AlignHorizontalCenter, contentDescription = "Center Align", tint = Color.Black)
        }
        IconButton(onClick = onGroupLayers, modifier = Modifier.testTag("group_merge_button")) {
            Icon(Icons.Default.GroupWork, contentDescription = "Group Layers", tint = Color.Black)
        }
        IconButton(onClick = onDeleteSelected, modifier = Modifier.testTag("group_delete_button")) {
            Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = Color.Black)
        }
        IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("group_play_button")) {
            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.Black)
        }
    }
}

@Composable
fun EditorNormalTopBar(
    aspectLabel: String,
    inspectZoom: Boolean,
    masterMuted: Boolean,
    onBack: () -> Unit,
    onToggleZoom: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenCanvas: () -> Unit,
    onOpenExport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B0E14))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        IconButton(onClick = onToggleZoom, modifier = Modifier.testTag("editor_zoom_inspect")) {
            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom Inspect", tint = if (inspectZoom) EmeraldAccent else Color.White)
        }
        IconButton(onClick = onToggleMute, modifier = Modifier.testTag("editor_mute_toggle")) {
            Icon(
                if (masterMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Mute Audio",
                tint = if (masterMuted) CoralPrimary else Color.White
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A202C))
                .clickable(onClick = onOpenCanvas)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(aspectLabel, style = MaterialTheme.typography.labelLarge, color = Color.White)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
        // Page 2 exact match: plain "Export" label + blue rounded-square Upload icon button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .testTag("editor_export_button")
                .clickable(onClick = onOpenExport)
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Export", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SkyBlueAction),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Upload, contentDescription = "Export", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun FilmstripSprocketRow(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(9.dp).background(Color(0xFF0A0D12))) {
        val holeW = 8.dp.toPx()
        val holeH = 5.dp.toPx()
        val step = 18.dp.toPx()
        val y = (size.height - holeH) * 0.5f
        var x = 6.dp.toPx()
        while (x + holeW < size.width) {
            drawRoundRect(
                color = Color(0xFF282E3D),
                topLeft = Offset(x, y),
                size = Size(holeW, holeH),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            x += step
        }
    }
}

@Composable
fun EditorActionToolbar(
    isPlaying: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDelete: () -> Unit,
    onResetFit: () -> Unit,
    onTogglePlay: () -> Unit,
    onSplit: () -> Unit,
    onAddKeyframe: () -> Unit,
    onAddPip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF10131C))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onUndo, modifier = Modifier.testTag("action_undo")) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = Color.White)
        }
        IconButton(onClick = onRedo, modifier = Modifier.testTag("action_redo")) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = Color.White)
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("action_delete")) {
            Icon(Icons.Default.Delete, contentDescription = "Delete Layer", tint = Color.White)
        }
        IconButton(onClick = onResetFit, modifier = Modifier.testTag("action_fit")) {
            Icon(Icons.Default.CenterFocusStrong, contentDescription = "Fit Canvas", tint = Color.White)
        }
        IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("action_play_pause")) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play/Pause",
                tint = Color.White
            )
        }
        // Page 2 Split icon: [|] (two halves split by vertical divider)
        IconButton(onClick = onSplit, modifier = Modifier.testTag("action_split")) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                drawLine(Color.White, Offset(w * 0.5f, 1.dp.toPx()), Offset(w * 0.5f, h - 1.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(1.dp.toPx(), 4.dp.toPx()),
                    size = Size(w * 0.34f, h - 8.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(1.8.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.66f - 1.dp.toPx(), 4.dp.toPx()),
                    size = Size(w * 0.34f, h - 8.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(1.8.dp.toPx())
                )
            }
        }
        // Page 2 Keyframe Add icon: inverted white triangle with + subscript
        IconButton(onClick = onAddKeyframe, modifier = Modifier.testTag("action_add_keyframe")) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val p = Path().apply {
                        moveTo(2.dp.toPx(), 3.dp.toPx())
                        lineTo(size.width - 2.dp.toPx(), 3.dp.toPx())
                        lineTo(size.width * 0.5f, size.height - 2.dp.toPx())
                        close()
                    }
                    drawPath(p, Color.White)
                }
                Text("+", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd))
            }
        }
        // Page 2 PIP icon with "PIP" label directly below
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .testTag("action_pip")
                .clickable(onClick = onAddPip)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Add PIP", tint = Color.White, modifier = Modifier.size(20.dp))
            Text("PIP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White)
        }
    }
}

@Composable
fun EditorToolDock(
    tools: List<EditorToolId>,
    onSelectTool: (EditorToolId) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF10141E))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tools.forEach { tool ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(min = 66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("dock_tool_${tool.name.lowercase()}")
                    .clickable { onSelectTool(tool) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Box {
                    Icon(
                        toolIcon(tool),
                        contentDescription = tool.label,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    if (tool == EditorToolId.TEXT) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD54F))
                                .align(Alignment.TopEnd)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    tool.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorTimelinePanel(
    project: StudioProject,
    selectedLayer: StudioLayer?,
    currentTimeMs: Long,
    groupModeActive: Boolean,
    groupSelectedIds: Set<String>,
    onSeek: (Long) -> Unit,
    onAddLayer: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onEnterGroupMode: (String) -> Unit,
    onToggleGroupSelect: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit
) {
    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0D14))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Centered timecode + draggable timeline ruler (matches PDF Pages 1 & 2, zero Slider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(totalMs, currentTimeMs) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaMs = (-dragAmount / size.width.coerceAtLeast(1)) * totalMs
                            onSeek((currentTimeMs + deltaMs.toLong()).coerceIn(0L, totalMs))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = size.width / 16f
                    for (i in 0..16) {
                        val x = i * step
                        val h = if (i % 4 == 0) 6.dp.toPx() else 3.dp.toPx()
                        drawLine(
                            Color.White.copy(alpha = 0.28f),
                            Offset(x, size.height - h),
                            Offset(x, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
                Text(
                    text = formatTimecode(currentTimeMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .background(Color(0xFF0A0D14).copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 112.dp, max = 168.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Left Coral-Pink '+' Add Media button
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp, top = 4.dp)
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CoralPrimary)
                            .testTag("timeline_add_media_button")
                            .clickable(onClick = onAddLayer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Layer", tint = Color.White, modifier = Modifier.size(24.dp))
                    }

                    // Layer rows
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(project.layers, key = { _, l -> l.id }) { idx, layer ->
                            val isSel = layer.id == selectedLayer?.id
                            val isGroupSel = layer.id in groupSelectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left control pill: Visibility Eye OR GroupMode CheckCircle (1s hold opens GroupMode)
                                Box(
                                    modifier = Modifier
                                        .width(46.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(19.dp))
                                        .background(if (isGroupSel) EmeraldGroupBar else Color(0xFF171C28))
                                        .testTag("layer_left_pill_${layer.id}")
                                        .combinedClickable(
                                            onClick = {
                                                if (groupModeActive) onToggleGroupSelect(layer.id)
                                                else onToggleVisibility(layer.id)
                                            },
                                            onLongClick = { onEnterGroupMode(layer.id) }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (groupModeActive) {
                                        Icon(
                                            imageVector = if (isGroupSel) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Group Select",
                                            tint = if (isGroupSel) Color.Black else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle Visibility",
                                            tint = if (layer.visible) Color.White else Color.Gray,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Layer Track Bar
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(layerColor(layer.type))
                                        .border(
                                            width = if (isSel) 1.5.dp else 0.dp,
                                            color = if (isSel) Color.White else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .testTag("timeline_layer_${layer.id}")
                                        .clickable { onSelectLayer(layer.id) }
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.28f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(layerSmallIcon(layer.type), contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = layer.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (layer.keyframes.isNotEmpty()) {
                                        Icon(Icons.Default.Speed, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveOrder(layer.id, if (idx > 0) -1 else 1) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.DragHandle, contentDescription = "Reorder", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Continuous vertical white playhead indicator line slicing tracks (Pages 1 & 2)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = size.width * 0.52f
                    drawLine(
                        color = Color.White,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
    }
}


private fun layerSmallIcon(type: LayerType): ImageVector = when (type) {
    LayerType.VIDEO -> Icons.Default.Movie
    LayerType.PHOTO -> Icons.Default.Photo
    LayerType.TEXT -> Icons.Default.TextFields
    LayerType.DRAWING -> Icons.Default.Brush
    LayerType.AUDIO -> Icons.Default.MusicNote
}

private fun toolIcon(tool: EditorToolId): ImageVector = when (tool) {
    EditorToolId.AUDIO -> Icons.Default.MusicNote
    EditorToolId.TEXT -> Icons.Default.TextFields
    EditorToolId.DRAWING -> Icons.Default.Brush
    EditorToolId.SPEED -> Icons.Default.Speed
    EditorToolId.MASK -> Icons.Default.FilterBAndW
    EditorToolId.ADJUST -> Icons.Default.Tune
    EditorToolId.BACKGROUND -> Icons.Default.Wallpaper
    EditorToolId.GREEN_SCREEN -> Icons.Default.AutoFixHigh
    EditorToolId.CROP -> Icons.Default.Crop
    EditorToolId.TEXTURE -> Icons.Default.Texture
    EditorToolId.ERASER -> Icons.Default.AutoFixHigh
    EditorToolId.THREE_D -> Icons.Default.ViewInAr
    EditorToolId.EFFECT -> Icons.Default.BlurOn
    EditorToolId.MOSAIC -> Icons.Default.BlurOn
    EditorToolId.BLEND -> Icons.Default.Layers
    EditorToolId.PERSPECTIVE -> Icons.Default.Transform
    EditorToolId.CANVAS -> Icons.Default.AspectRatio
    else -> Icons.Default.Tune
}

private fun layerColor(type: LayerType): Color = when (type) {
    LayerType.VIDEO -> Color(0xFF28436B)
    LayerType.PHOTO -> Color(0xFF3E3868)
    LayerType.TEXT -> Color(0xFF6A385E)
    LayerType.DRAWING -> Color(0xFF4F5D99)
    LayerType.AUDIO -> Color(0xFF1E6655)
}

private fun formatTimecode(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}
