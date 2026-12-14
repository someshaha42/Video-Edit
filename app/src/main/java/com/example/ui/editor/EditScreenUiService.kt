package com.example.ui.editor

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.FontRepository
import com.example.model.AdjustParams
import com.example.model.BlendParams
import com.example.model.BrushStyle
import com.example.model.CropParams
import com.example.model.CubicBezierCurve
import com.example.model.EditorToolId
import com.example.model.EffectParams
import com.example.model.EraserMaskParams
import com.example.model.ExportConfig
import com.example.model.ExportModeOption
import com.example.model.GreenScreenParams
import com.example.model.LayerTransform
import com.example.model.LayerType
import com.example.model.MaskParams
import com.example.model.MosaicParams
import com.example.model.PerspectiveParams
import com.example.model.ProjectMode
import com.example.model.SpeedParams
import com.example.model.StudioLayer
import com.example.model.TextLayerConfig
import com.example.model.TextureOverlayParams
import com.example.model.ThreeDAxisTab
import com.example.model.ThreeDParams
import com.example.ui.theme.EmeraldAccent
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

/**
 * EditScreenUiService.kt (Page 2 & Page 1 GroupMode.kt)
 * Unified Studio Workspace hosting the OpenGL ES 3.2 GLSurfaceView, interactive tool overlays,
 * action bar, scrollable tool dock, and multi-track timeline.
 */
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

    val eyedropperActive by viewModel.eyedropperActive.collectAsState()
    val mosaicEraserActive by viewModel.mosaicEraserActive.collectAsState()

    val selectedLayer = project.layers.firstOrNull { it.id == selectedLayerId } ?: project.layers.firstOrNull()

    BackHandler(enabled = eyedropperActive || activeTool != EditorToolId.NONE || groupModeActive) {
        when {
            eyedropperActive -> viewModel.cancelEyedropperPick()
            activeTool == EditorToolId.FONTS -> viewModel.openTool(EditorToolId.TEXT)
            activeTool != EditorToolId.NONE -> viewModel.closeTool()
            groupModeActive -> viewModel.exitGroupMode()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14))
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            if (groupModeActive) {
                GroupModeTopBar(
                    selectedCount = groupSelectedIds.size,
                    isPlaying = isPlaying,
                    onExit = { viewModel.exitGroupMode() },
                    onSelectAll = { viewModel.toggleGroupSelectAll() },
                    onAlignCenter = { viewModel.alignCenterGroupSelected() },
                    onGroupLayers = { viewModel.groupSelectedLayers() },
                    onDeleteSelected = { viewModel.deleteGroupSelected() },
                    onTogglePlay = { viewModel.togglePlayPause() }
                )
            } else {
                EditorNormalTopBar(
                    aspectLabel = project.aspectRatio.label,
                    inspectZoom = inspectZoom,
                    masterMuted = masterMuted,
                    onBack = onBack,
                    onToggleZoom = { viewModel.toggleInspectZoom() },
                    onToggleMute = { viewModel.toggleMasterMute() },
                    onOpenCanvas = { viewModel.openTool(EditorToolId.CANVAS) },
                    onOpenExport = { viewModel.openTool(EditorToolId.EXPORT) }
                )
            }

            if (project.mode == ProjectMode.VIDEO) {
                FilmstripSprocketRow()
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
                if (selectedLayer != null && !eyedropperActive) {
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
                            MosaicCanvasOverlay(
                                mosaic = selectedLayer.mosaic,
                                eraserActive = mosaicEraserActive
                            ) { nextMosaic ->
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
                        EditorToolId.TEXTURE -> {
                            // Page 5: "control everything using selection service Gesture and this all controller"
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(selectedLayer.id, selectedLayer.textureOverlay) {
                                        detectTransformGestures { _, pan, zoom, rotation ->
                                            val cur = selectedLayer.textureOverlay
                                            val next = cur.copy(
                                                enabled = true,
                                                zoom = (cur.zoom * zoom).coerceIn(0.2f, 8f),
                                                moveX = (cur.moveX + pan.x / size.width.coerceAtLeast(1) * 2f).coerceIn(-2f, 2f),
                                                moveY = (cur.moveY + pan.y / size.height.coerceAtLeast(1) * 2f).coerceIn(-2f, 2f),
                                                rotateDeg = (cur.rotateDeg + rotation) % 360f
                                            )
                                            viewModel.mutateSelectedLayer(recordUndo = false) { it.copy(textureOverlay = next) }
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

                // Live GPU Eyedropper tap overlay when picking a color directly from rendered canvas
                if (eyedropperActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("eyedropper_canvas_overlay")
                            .pointerInput(eyedropperActive) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    viewModel.sampleCanvasPixelAt(nx, ny)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(SkyBlueAction)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Colorize, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                "Tap canvas to sample color",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Cancel",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .clickable { viewModel.cancelEyedropperPick() }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Bottom-Right Quick Buttons on Viewport (Keyframe Curve & Canvas Fit - Pages 1 & 2)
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

            if (project.mode == ProjectMode.VIDEO) {
                FilmstripSprocketRow()
            }

            EditorActionToolbar(
                isPlaying = isPlaying,
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onDelete = { viewModel.deleteSelectedLayer() },
                onResetFit = { viewModel.resetCanvasFit() },
                onTogglePlay = { viewModel.togglePlayPause() },
                onSplit = { viewModel.splitSelectedLayerAtPlayhead() },
                onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
                onAddPip = onPickMediaLayer
            )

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
                        mosaicEraserActive = mosaicEraserActive,
                        onPickTextureImage = onPickTextureImage,
                        onPickBackgroundImage = onPickBackgroundImage,
                        onImportAudioFile = onImportAudioFile,
                        onExtractAudioFromVideo = onExtractAudioFromVideo,
                        onImportCustomFont = onImportCustomFont
                    )
                }
            } else {
                EditorToolDock(
                    tools = EditorToolId.dockToolsFor(project.mode),
                    onSelectTool = { viewModel.openTool(it) }
                )

                EditorTimelinePanel(
                    project = project,
                    selectedLayer = selectedLayer,
                    currentTimeMs = currentTimeMs,
                    groupModeActive = groupModeActive,
                    groupSelectedIds = groupSelectedIds,
                    onSeek = { viewModel.seekTo(it) },
                    onAddLayer = onPickMediaLayer,
                    onSelectLayer = { viewModel.selectLayer(it) },
                    onToggleVisibility = { viewModel.toggleLayerVisibility(it) },
                    onEnterGroupMode = { viewModel.enterGroupModeWithLayer(it) },
                    onToggleGroupSelect = { viewModel.toggleGroupSelection(it) },
                    onMoveOrder = { id, dir -> viewModel.moveLayerOrder(id, dir) }
                )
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
    active3dTab: ThreeDAxisTab,
    audioTracks: List<com.example.model.AudioTrackItem>,
    audioSort: com.example.model.SortOption,
    fonts: List<com.example.model.FontItem>,
    drawHue: Float,
    drawThickness: Float,
    drawOpacity: Float,
    drawHardness: Float,
    drawStabilizer: Float,
    drawStyle: BrushStyle,
    eraserSize: Float,
    eraserOpacity: Float,
    eraserHardness: Float,
    eraserRestore: Boolean,
    mosaicEraserActive: Boolean,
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
            speed = selectedLayer?.speed ?: SpeedParams(),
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
                val latestCurve = selectedLayer?.keyframes?.lastOrNull()?.easing ?: CubicBezierCurve()
                KeyframeCubicGraphPanel(
                    curve = latestCurve,
                    title = "Curve",
                    onCurveChange = { viewModel.updateLatestKeyframeCurve(it) }
                )
            }
        }
        EditorToolId.MASK -> MaskingServicePanel(
            mask = selectedLayer?.mask ?: MaskParams(),
            onUpdate = { mk -> viewModel.mutateSelectedLayer { it.copy(mask = mk) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.ADJUST -> AdjustOptionPanel(
            params = selectedLayer?.adjust ?: AdjustParams(),
            onUpdate = { adj -> viewModel.mutateSelectedLayer { it.copy(adjust = adj) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.BACKGROUND -> CanvasBackgroundPanel(
            config = project.background,
            onPickBackgroundImage = onPickBackgroundImage,
            onStartEyedropper = { cb -> viewModel.startEyedropperPick(cb) },
            onUpdate = { bg -> viewModel.mutateProject { it.copy(background = bg) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.GREEN_SCREEN -> {
            val gs = selectedLayer?.greenScreen ?: GreenScreenParams()
            GreenScreenRemovePanel(
                params = gs,
                onPickColorSample = {
                    viewModel.sampleCanvasPixelAt(gs.reticleX, gs.reticleY) { sampled ->
                        viewModel.mutateSelectedLayer { it.copy(greenScreen = it.greenScreen.copy(enabled = true, keyColorArgb = sampled)) }
                    }
                },
                onAddSecondaryColorSample = {
                    viewModel.sampleCanvasPixelAt(gs.reticleX, gs.reticleY) { sampled ->
                        viewModel.mutateSelectedLayer { it.copy(greenScreen = it.greenScreen.copy(enabled = true, secondaryKeyColorArgb = sampled)) }
                    }
                },
                onUpdate = { nextGs -> viewModel.mutateSelectedLayer { it.copy(greenScreen = nextGs) } },
                onClose = { viewModel.closeTool() }
            )
        }
        EditorToolId.CROP -> CropServicePanel(
            crop = selectedLayer?.crop ?: CropParams(),
            transform = selectedLayer?.transform ?: LayerTransform(),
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
            params = selectedLayer?.textureOverlay ?: TextureOverlayParams(),
            onPickTexture = onPickTextureImage,
            onUpdate = { tx -> viewModel.mutateSelectedLayer { it.copy(textureOverlay = tx) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.ERASER -> EraserToolPanel(
            brushSize = eraserSize,
            brushOpacity = eraserOpacity,
            brushHardness = eraserHardness,
            isRestoreMode = eraserRestore,
            maskParams = selectedLayer?.eraserMask ?: EraserMaskParams(),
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
            params = selectedLayer?.threeD ?: ThreeDParams(),
            onTabChange = { viewModel.set3dTab(it) },
            onUpdate = { td -> viewModel.mutateSelectedLayer { it.copy(threeD = td) } },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.EFFECT -> EffectServicePanel(
            effects = selectedLayer?.effects ?: EffectParams(),
            onStartEyedropper = { cb -> viewModel.startEyedropperPick(cb) },
            onUpdate = { ef -> viewModel.mutateSelectedLayer { it.copy(effects = ef) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.MOSAIC -> MosaicServicePanel(
            mosaic = selectedLayer?.mosaic ?: MosaicParams(),
            eraserActive = mosaicEraserActive,
            onEraserActiveChange = { viewModel.setMosaicEraserActive(it) },
            onUpdate = { mo -> viewModel.mutateSelectedLayer { it.copy(mosaic = mo) } },
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.BLEND -> BlendModePanel(
            blend = selectedLayer?.blend ?: BlendParams(),
            onStartEyedropper = { cb -> viewModel.startEyedropperPick(cb) },
            onUpdate = { bl -> viewModel.mutateSelectedLayer { it.copy(blend = bl) } },
            onClose = { viewModel.closeTool() }
        )
        EditorToolId.PERSPECTIVE -> PerspectiveServicePanel(
            persp = selectedLayer?.perspective ?: PerspectiveParams(),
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
