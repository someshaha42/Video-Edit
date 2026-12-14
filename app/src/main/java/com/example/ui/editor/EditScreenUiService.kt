package com.example.ui.editor

import android.opengl.GLSurfaceView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Timeline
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.FontRepository
import com.example.model.EditorToolId
import com.example.model.ExportConfig
import com.example.model.ExportModeOption
import com.example.model.LayerType
import com.example.model.StudioLayer
import com.example.model.TextLayerConfig
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldGroupBar
import com.example.ui.theme.SkyBlueAction
import com.example.ui.tools.AdjustOptionPanel
import com.example.ui.tools.AfterTextInputServicePanel
import com.example.ui.tools.BlendModePanel
import com.example.ui.tools.CanvasBackgroundPanel
import com.example.ui.tools.CanvasServicePanel
import com.example.ui.tools.CropCanvasOverlay
import com.example.ui.tools.CropServicePanel
import com.example.ui.tools.DrawingCanvasInputOverlay
import com.example.ui.tools.DrawingServicePanel
import com.example.ui.tools.EffectServicePanel
import com.example.ui.tools.EraserCanvasOverlay
import com.example.ui.tools.EraserToolPanel
import com.example.ui.tools.ExportServiceSheet
import com.example.ui.tools.FontServicePanel
import com.example.ui.tools.GreenScreenCanvasReticle
import com.example.ui.tools.GreenScreenRemovePanel
import com.example.ui.tools.KeyframeCubicGraphPanel
import com.example.ui.tools.MaskingCanvasOverlay
import com.example.ui.tools.MaskingServicePanel
import com.example.ui.tools.MosaicCanvasOverlay
import com.example.ui.tools.MosaicServicePanel
import com.example.ui.tools.MusicImportServicePanel
import com.example.ui.tools.PerspectiveCanvasOverlay
import com.example.ui.tools.PerspectiveServicePanel
import com.example.ui.tools.SelectionServiceOverlay
import com.example.ui.tools.SpeedServicePanel
import com.example.ui.tools.TextureTabPanel
import com.example.ui.tools.ThreeDCanvasOverlay
import com.example.ui.tools.ThreeDServicePanel
import java.util.Locale

/**
 * EditScreenUiService.kt (Page 2 & Page 1 GroupMode.kt)
 * Unified Studio Workspace hosting the OpenGL ES 3.2 GLSurfaceView, interactive tool overlays,
 * action bar, scrollable tool dock, and multi-track timeline.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditScreenUiService(
    viewModel: StudioEditorViewModel,
    onBack: () -> Unit,
    onPickMediaLayer: () -> Unit,
    onPickTextureImage: () -> Unit,
    onPickBackgroundImage: () -> Unit,
    onImportAudioFile: () -> Unit,
    onExtractAudioFromVideo: () -> Unit,
    onImportCustomFont: () -> Unit
) {
    val project by viewModel.project.collectAsState()
    val selectedLayerId by viewModel.selectedLayerId.collectAsState()
    val groupModeActive by viewModel.groupModeActive.collectAsState()
    val groupSelectedIds by viewModel.groupSelectedIds.collectAsState()
    val activeTool by viewModel.activeTool.collectAsState()
    val currentTimeMs by viewModel.currentTimeMs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val masterMuted by viewModel.masterMuted.collectAsState()
    val inspectZoom by viewModel.inspectZoomMode.collectAsState()
    val active3dTab by viewModel.active3dTab.collectAsState()
    val audioTracks by viewModel.audioTracks.collectAsState()
    val audioSort by viewModel.audioSort.collectAsState()
    val fonts by viewModel.fonts.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val drawHue by viewModel.drawHue.collectAsState()
    val drawThickness by viewModel.drawThickness.collectAsState()
    val drawOpacity by viewModel.drawOpacity.collectAsState()
    val drawHardness by viewModel.drawHardness.collectAsState()
    val drawStabilizer by viewModel.drawStabilizer.collectAsState()
    val drawStyle by viewModel.drawStyle.collectAsState()

    val eraserSize by viewModel.eraserSize.collectAsState()
    val eraserOpacity by viewModel.eraserOpacity.collectAsState()
    val eraserHardness by viewModel.eraserHardness.collectAsState()
    val eraserRestore by viewModel.eraserRestore.collectAsState()

    val selectedLayer = project.layers.firstOrNull { it.id == selectedLayerId } ?: project.layers.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E14))
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // TOP BAR: GroupMode (Page 1) OR EditScreenUiService Top Bar (Page 2)
            if (groupModeActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldGroupBar)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.exitGroupMode() }, modifier = Modifier.testTag("group_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Group Mode", tint = Color.Black)
                    }
                    Text(
                        "${groupSelectedIds.size} layers selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.groupSelectedLayers() }, modifier = Modifier.testTag("group_merge_button")) {
                        Icon(Icons.Default.GroupWork, contentDescription = "Group Layers", tint = Color.Black)
                    }
                    IconButton(onClick = { viewModel.alignCenterGroupSelected() }) {
                        Icon(Icons.Default.AlignHorizontalCenter, contentDescription = "Center Align", tint = Color.Black)
                    }
                    IconButton(onClick = { viewModel.deleteGroupSelected() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = Color.Black)
                    }
                    IconButton(onClick = { viewModel.togglePlayPause() }) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.Black)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF10141D))
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.toggleInspectZoom() }, modifier = Modifier.testTag("editor_zoom_inspect")) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom Inspect", tint = if (inspectZoom) EmeraldAccent else Color.White)
                    }
                    IconButton(onClick = { viewModel.toggleMasterMute() }, modifier = Modifier.testTag("editor_mute_toggle")) {
                        Icon(
                            if (masterMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute Audio",
                            tint = if (masterMuted) CoralPrimary else Color.White
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1D2434))
                            .clickable { viewModel.openTool(EditorToolId.CANVAS) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(project.aspectRatio.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SkyBlueAction)
                            .testTag("editor_export_button")
                            .clickable { viewModel.openTool(EditorToolId.EXPORT) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Export", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.Upload, contentDescription = "Export", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // PREVIEW VIEWPORT (OpenGL ES 3.2 GLSurfaceView + Active Canvas Tool Overlay)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0A0D12))
            ) {
                AndroidView(
                    factory = { ctx ->
                        GLSurfaceView(ctx).apply {
                            setEGLContextClientVersion(3)
                            setRenderer(viewModel.glRenderer)
                            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                            viewModel.attachGlSurfaceView(this)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Interactive Canvas Overlays matching active tool
                if (selectedLayer != null) {
                    when (activeTool) {
                        EditorToolId.GREEN_SCREEN -> {
                            GreenScreenCanvasReticle(selectedLayer.greenScreen) { rx, ry ->
                                viewModel.mutateSelectedLayer(recordUndo = false) {
                                    it.copy(greenScreen = it.greenScreen.copy(enabled = true, reticleX = rx, reticleY = ry))
                                }
                            }
                        }
                        EditorToolId.CROP -> {
                            CropCanvasOverlay(selectedLayer.crop) { nextCrop ->
                                viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(crop = nextCrop) }
                            }
                        }
                        EditorToolId.MASK -> {
                            MaskingCanvasOverlay(selectedLayer.mask) { nextMask ->
                                viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(mask = nextMask) }
                            }
                        }
                        EditorToolId.MOSAIC -> {
                            MosaicCanvasOverlay(selectedLayer.mosaic) { nextMosaic ->
                                viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(mosaic = nextMosaic) }
                            }
                        }
                        EditorToolId.PERSPECTIVE -> {
                            PerspectiveCanvasOverlay(selectedLayer.perspective) { nextPersp ->
                                viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(perspective = nextPersp) }
                            }
                        }
                        EditorToolId.THREE_D -> {
                            ThreeDCanvasOverlay(active3dTab, selectedLayer.threeD) { next3d ->
                                viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(threeD = next3d) }
                            }
                        }
                        EditorToolId.DRAWING -> {
                            DrawingCanvasInputOverlay(
                                colorArgb = viewModel.currentDrawColorArgb(),
                                thickness = drawThickness,
                                opacity = drawOpacity,
                                hardness = drawHardness,
                                stabilizer = drawStabilizer,
                                style = drawStyle,
                                onLiveStrokeUpdate = { viewModel.updateLiveDrawingStroke(it) },
                                onCommitStroke = { viewModel.commitDrawingStroke(it) }
                            )
                        }
                        EditorToolId.ERASER -> {
                            EraserCanvasOverlay(
                                brushSize = eraserSize,
                                brushOpacity = eraserOpacity,
                                brushHardness = eraserHardness,
                                isRestoreMode = eraserRestore,
                                onCommitStroke = { st ->
                                    viewModel.mutateSelectedLayer { l ->
                                        l.copy(eraserMask = l.eraserMask.copy(strokes = l.eraserMask.strokes + st))
                                    }
                                }
                            )
                        }
                        else -> {
                            SelectionServiceOverlay(
                                layer = selectedLayer,
                                onUpdateTransform = { tr ->
                                    viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(transform = tr) }
                                },
                                onDeleteLayer = { viewModel.deleteSelectedLayer() },
                                onDuplicateLayer = { viewModel.duplicateSelectedLayer() }
                            )
                        }
                    }
                }

                // Bottom-Right Quick Buttons on Viewport (Keyframe Curve & Canvas Fit - Page 2)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC161B26))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .testTag("viewport_keyframe_curve_btn")
                            .clickable { viewModel.openTool(EditorToolId.KEYFRAME_GRAPH) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Timeline, contentDescription = "Keyframe Curve", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC161B26))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .testTag("viewport_canvas_fit_btn")
                            .clickable { viewModel.openTool(EditorToolId.CANVAS) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.FitScreen, contentDescription = "Canvas", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // ACTION TOOLBAR ROW (Undo, Redo, Trash, CenterFit, Play/Pause, Split, Add Keyframe, PIP)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141822))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.undo() }, modifier = Modifier.testTag("action_undo")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = Color.White)
                }
                IconButton(onClick = { viewModel.redo() }, modifier = Modifier.testTag("action_redo")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = Color.White)
                }
                IconButton(onClick = { viewModel.deleteSelectedLayer() }, modifier = Modifier.testTag("action_delete")) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Layer", tint = Color.White)
                }
                IconButton(onClick = { viewModel.resetCanvasFit() }, modifier = Modifier.testTag("action_fit")) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Fit Canvas", tint = Color.White)
                }
                IconButton(onClick = { viewModel.togglePlayPause() }, modifier = Modifier.testTag("action_play_pause")) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = EmeraldAccent
                    )
                }
                IconButton(onClick = { viewModel.splitSelectedLayerAtPlayhead() }, modifier = Modifier.testTag("action_split")) {
                    Icon(Icons.Default.ContentCut, contentDescription = "Split Layer", tint = Color.White)
                }
                IconButton(onClick = { viewModel.addKeyframeAtPlayhead() }, modifier = Modifier.testTag("action_add_keyframe")) {
                    Icon(Icons.Default.Timeline, contentDescription = "Add Keyframe", tint = Color.White)
                }
                IconButton(onClick = onPickMediaLayer, modifier = Modifier.testTag("action_pip")) {
                    Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Add PIP", tint = Color.White)
                }
            }

            // EITHER ACTIVE TOOL PANEL OR DEFAULT TOOL DOCK + TIMELINE
            if (activeTool != EditorToolId.NONE && activeTool != EditorToolId.EXPORT) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActiveToolPanelContent(
                        tool = activeTool,
                        viewModel = viewModel,
                        selectedLayer = selectedLayer,
                        active3dTab = active3dTab,
                        audioTracks = audioTracks,
                        audioSort = audioSort,
                        fonts = fonts,
                        drawHue = drawHue,
                        drawThickness = drawThickness,
                        drawOpacity = drawOpacity,
                        drawHardness = drawHardness,
                        drawStabilizer = drawStabilizer,
                        drawStyle = drawStyle,
                        eraserSize = eraserSize,
                        eraserOpacity = eraserOpacity,
                        eraserHardness = eraserHardness,
                        eraserRestore = eraserRestore,
                        onPickTextureImage = onPickTextureImage,
                        onPickBackgroundImage = onPickBackgroundImage,
                        onImportAudioFile = onImportAudioFile,
                        onExtractAudioFromVideo = onExtractAudioFromVideo,
                        onImportCustomFont = onImportCustomFont
                    )
                }
            } else {
                // SCROLLABLE TOOL DOCK (All unified tools mapped via EditorToolId)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111520))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorToolId.dockToolsFor(project.mode).forEach { tool ->
                        ToolDockItem(
                            tool = tool,
                            icon = toolIcon(tool),
                            onClick = { viewModel.openTool(tool) }
                        )
                    }
                }

                // MULTI-TRACK TIMELINE (Page 2 & Page 1 GroupMode 1s hold)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0D1018))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    // Time readout + scrubber
                    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTimecode(currentTimeMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Slider(
                            value = currentTimeMs.toFloat(),
                            onValueChange = { viewModel.seekTo(it.toLong()) },
                            valueRange = 0f..totalMs.toFloat(),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 180.dp)
                    ) {
                        // Left Red '+' Add Media button
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp, top = 4.dp)
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CoralPrimary)
                                .testTag("timeline_add_media_button")
                                .clickable(onClick = onPickMediaLayer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Layer", tint = Color.White)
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
                                        .height(36.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left control pill: Visibility Eye OR GroupMode Checkbox (1s hold opens GroupMode!)
                                    Box(
                                        modifier = Modifier
                                            .width(46.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isGroupSel) EmeraldGroupBar else Color(0xFF191F2D)
                                            )
                                            .testTag("layer_left_pill_${layer.id}")
                                            .combinedClickable(
                                                onClick = {
                                                    if (groupModeActive) {
                                                        viewModel.toggleGroupSelection(layer.id)
                                                    } else {
                                                        viewModel.toggleLayerVisibility(layer.id)
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.enterGroupModeWithLayer(layer.id)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (groupModeActive) {
                                            Icon(
                                                imageVector = if (isGroupSel) Icons.Default.Check else Icons.Default.Layers,
                                                contentDescription = "Group Select",
                                                tint = if (isGroupSel) Color.Black else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle Visibility",
                                                tint = if (layer.visible) Color.White else Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    // Layer Track Bar
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(layerColor(layer.type))
                                            .border(
                                                width = if (isSel) 2.dp else 0.dp,
                                                color = if (isSel) Color.White else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .testTag("timeline_layer_${layer.id}")
                                            .clickable { viewModel.selectLayer(layer.id) }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = layer.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (layer.keyframes.isNotEmpty()) {
                                            Icon(
                                                Icons.Default.Timeline,
                                                contentDescription = null,
                                                tint = Color(0xFFFFC107),
                                                modifier = Modifier.size(14.dp).padding(end = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.moveLayerOrder(layer.id, if (idx > 0) -1 else 1) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.DragHandle, contentDescription = "Reorder", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Export Sheet Overlay
        if (activeTool == EditorToolId.EXPORT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(enabled = !exportState.isExporting) { viewModel.closeTool() },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(modifier = Modifier.clickable(enabled = false) {}) {
                    ExportServiceSheet(
                        totalDurationMs = project.totalDurationMs,
                        capabilities = viewModel.capabilities,
                        progressState = exportState,
                        onStartExport = { cfg -> viewModel.startExport(cfg) },
                        onDismiss = {
                            viewModel.resetExportState()
                            viewModel.closeTool()
                        }
                    )
                }
            }
        }

        statusBanner?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(12.dp),
                action = {
                    TextButton(onClick = { viewModel.clearBanner() }) { Text("OK") }
                }
            ) {
                Text(msg)
            }
        }
    }
}

@Composable
private fun ActiveToolPanelContent(
    tool: EditorToolId,
    viewModel: StudioEditorViewModel,
    selectedLayer: StudioLayer?,
    active3dTab: com.example.model.ThreeDAxisTab,
    audioTracks: List<com.example.model.AudioTrackItem>,
    audioSort: com.example.model.SortOption,
    fonts: List<com.example.model.FontItem>,
    drawHue: Float,
    drawThickness: Float,
    drawOpacity: Float,
    drawHardness: Float,
    drawStabilizer: Float,
    drawStyle: com.example.model.BrushStyle,
    eraserSize: Float,
    eraserOpacity: Float,
    eraserHardness: Float,
    eraserRestore: Boolean,
    onPickTextureImage: () -> Unit,
    onPickBackgroundImage: () -> Unit,
    onImportAudioFile: () -> Unit,
    onExtractAudioFromVideo: () -> Unit,
    onImportCustomFont: () -> Unit
) {
    val project by viewModel.project.collectAsState()

    when (tool) {
        EditorToolId.AUDIO -> MusicImportServicePanel(
            tracks = audioTracks,
            sortOption = audioSort,
            onSortChange = { viewModel.setAudioSort(it) },
            onToggleFavorite = { viewModel.toggleAudioFavorite(it) },
            onImportFromFile = onImportAudioFile,
            onExtractFromVideo = onExtractAudioFromVideo,
            onAddTrackToTimeline = { viewModel.addAudioLayer(it) },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.TEXT -> {
            val tc = selectedLayer?.textConfig ?: TextLayerConfig()
            AfterTextInputServicePanel(
                config = tc,
                onUpdate = { next -> viewModel.mutateSelectedLayer { it.copy(textConfig = next) } },
                onOpenFontService = { viewModel.openTool(EditorToolId.FONTS) },
                onClose = { viewModel.closeTool() }
            )
        }
        EditorToolId.FONTS -> {
            val tc = selectedLayer?.textConfig ?: TextLayerConfig()
            FontServicePanel(
                fonts = fonts,
                selectedFontId = tc.fontId,
                onSelectFont = { font ->
                    FontRepository.markUsed(font.id)
                    viewModel.mutateSelectedLayer { layer ->
                        val cur = layer.textConfig ?: TextLayerConfig()
                        val updated = if (font.isEmojiFont) {
                            cur.copy(emojiFontPath = font.filePath)
                        } else {
                            cur.copy(fontId = font.id, fontPath = font.filePath)
                        }
                        layer.copy(textConfig = updated)
                    }
                },
                onToggleFavorite = { viewModel.toggleFontFavorite(it) },
                onImportCustomTtf = onImportCustomFont,
                onClose = { viewModel.openTool(EditorToolId.TEXT) }
            )
        }
        EditorToolId.DRAWING -> DrawingServicePanel(
            hue = drawHue,
            thickness = drawThickness,
            opacity = drawOpacity,
            hardness = drawHardness,
            stabilizer = drawStabilizer,
            style = drawStyle,
            onHueChange = { viewModel.setDrawParams(hue = it) },
            onThicknessChange = { viewModel.setDrawParams(thickness = it) },
            onOpacityChange = { viewModel.setDrawParams(opacity = it) },
            onHardnessChange = { viewModel.setDrawParams(hardness = it) },
            onStabilizerChange = { viewModel.setDrawParams(stabilizer = it) },
            onStyleChange = { viewModel.setDrawParams(style = it) },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onReset = { viewModel.mutateSelectedLayer { it.copy(drawingStrokes = emptyList()) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.SPEED -> SpeedServicePanel(
            speed = selectedLayer?.speed ?: com.example.model.SpeedParams(),
            onUpdate = { sp -> viewModel.mutateSelectedLayer { it.copy(speed = sp) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.KEYFRAME_GRAPH -> {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Keyframe Easing Curve", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.closeTool() }) {
                        Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
                    }
                }
                val latestCurve = selectedLayer?.keyframes?.lastOrNull()?.easing ?: com.example.model.CubicBezierCurve()
                KeyframeCubicGraphPanel(
                    curve = latestCurve,
                    title = "Curve",
                    onCurveChange = { viewModel.updateLatestKeyframeCurve(it) }
                )
            }
        }
        EditorToolId.MASK -> MaskingServicePanel(
            mask = selectedLayer?.mask ?: com.example.model.MaskParams(),
            onUpdate = { mk -> viewModel.mutateSelectedLayer { it.copy(mask = mk) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.ADJUST -> AdjustOptionPanel(
            params = selectedLayer?.adjust ?: com.example.model.AdjustParams(),
            onUpdate = { adj -> viewModel.mutateSelectedLayer { it.copy(adjust = adj) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.BACKGROUND -> CanvasBackgroundPanel(
            config = project.background,
            onPickBackgroundImage = onPickBackgroundImage,
            onUpdate = { bg -> viewModel.mutateProject { it.copy(background = bg) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.GREEN_SCREEN -> GreenScreenRemovePanel(
            params = selectedLayer?.greenScreen ?: com.example.model.GreenScreenParams(),
            onUpdate = { gs -> viewModel.mutateSelectedLayer { it.copy(greenScreen = gs) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.CROP -> CropServicePanel(
            crop = selectedLayer?.crop ?: com.example.model.CropParams(),
            transform = selectedLayer?.transform ?: com.example.model.LayerTransform(),
            onUpdateCrop = { cp -> viewModel.mutateSelectedLayer { it.copy(crop = cp) } },
            onUpdateTransform = { tr -> viewModel.mutateSelectedLayer { it.copy(transform = tr) } },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onDirectSaveFrame = {
                viewModel.startExport(ExportConfig(modeOption = ExportModeOption.CURRENT_FRAME_PNG))
            },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.TEXTURE -> TextureTabPanel(
            params = selectedLayer?.textureOverlay ?: com.example.model.TextureOverlayParams(),
            onPickTexture = onPickTextureImage,
            onUpdate = { tx -> viewModel.mutateSelectedLayer { it.copy(textureOverlay = tx) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.ERASER -> EraserToolPanel(
            brushSize = eraserSize,
            brushOpacity = eraserOpacity,
            brushHardness = eraserHardness,
            isRestoreMode = eraserRestore,
            maskParams = selectedLayer?.eraserMask ?: com.example.model.EraserMaskParams(),
            onBrushSizeChange = { viewModel.setEraserParams(size = it) },
            onBrushOpacityChange = { viewModel.setEraserParams(opacity = it) },
            onBrushHardnessChange = { viewModel.setEraserParams(hardness = it) },
            onRestoreModeChange = { viewModel.setEraserParams(restore = it) },
            onInvertMask = {
                viewModel.mutateSelectedLayer { l ->
                    l.copy(eraserMask = l.eraserMask.copy(inverted = !l.eraserMask.inverted))
                }
            },
            onUndoStroke = { viewModel.undo() },
            onRedoStroke = { viewModel.redo() },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.THREE_D -> ThreeDServicePanel(
            activeTab = active3dTab,
            params = selectedLayer?.threeD ?: com.example.model.ThreeDParams(),
            onTabChange = { viewModel.set3dTab(it) },
            onUpdate = { td -> viewModel.mutateSelectedLayer { it.copy(threeD = td) } },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.EFFECT -> EffectServicePanel(
            effects = selectedLayer?.effects ?: com.example.model.EffectParams(),
            onUpdate = { ef -> viewModel.mutateSelectedLayer { it.copy(effects = ef) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.MOSAIC -> MosaicServicePanel(
            mosaic = selectedLayer?.mosaic ?: com.example.model.MosaicParams(),
            onUpdate = { mo -> viewModel.mutateSelectedLayer { it.copy(mosaic = mo) } },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.BLEND -> BlendModePanel(
            blend = selectedLayer?.blend ?: com.example.model.BlendParams(),
            onUpdate = { bl -> viewModel.mutateSelectedLayer { it.copy(blend = bl) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.PERSPECTIVE -> PerspectiveServicePanel(
            persp = selectedLayer?.perspective ?: com.example.model.PerspectiveParams(),
            onUpdate = { ps -> viewModel.mutateSelectedLayer { it.copy(perspective = ps) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.CANVAS -> CanvasServicePanel(
            aspectRatio = project.aspectRatio,
            zoom = project.canvasZoom,
            onAspectRatioChange = { ar -> viewModel.mutateProject { it.copy(aspectRatio = ar) } },
            onZoomChange = { z ->
                viewModel.glRenderer.canvasZoom = z
                viewModel.mutateProject(recordUndo = false) { it.copy(canvasZoom = z) }
            },
            onClose = { viewModel.closeTool() }
        )
        else -> Unit
    }
}

@Composable
private fun ToolDockItem(
    tool: EditorToolId,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .testTag("dock_tool_${tool.name.lowercase()}")
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = tool.label, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(tool.label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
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
