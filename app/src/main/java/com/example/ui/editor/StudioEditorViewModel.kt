package com.example.ui.editor

import android.app.Application
import android.net.Uri
import android.opengl.GLSurfaceView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioRepository
import com.example.data.FontRepository
import com.example.data.ProjectRepository
import com.example.data.SettingsRepository
import com.example.engine.StudioGlRenderer
import com.example.media.AudioMasterClockEngine
import com.example.media.HardwareCapabilityInspector
import com.example.media.MultiVideoEngine
import com.example.media.VideoExportEngine32
import com.example.model.AspectRatioOption
import com.example.model.AudioTrackItem
import com.example.model.BrushStyle
import com.example.model.CubicBezierCurve
import com.example.model.DrawingStroke
import com.example.model.EditorToolId
import com.example.model.ExportConfig
import com.example.model.ExportProgressState
import com.example.model.FontItem
import com.example.model.LayerKeyframe
import com.example.model.LayerType
import com.example.model.ProjectMode
import com.example.model.SortOption
import com.example.model.StudioLayer
import com.example.model.StudioProject
import com.example.model.TextLayerConfig
import com.example.model.ThreeDAxisTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class StudioEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val capabilities = HardwareCapabilityInspector.inspect()

    private val _project = MutableStateFlow(
        StudioProject(
            id = UUID.randomUUID().toString(),
            name = "New Project",
            mode = ProjectMode.VIDEO,
            createdAtMs = System.currentTimeMillis(),
            modifiedAtMs = System.currentTimeMillis()
        )
    )
    val project: StateFlow<StudioProject> = _project.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>(null)
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _groupModeActive = MutableStateFlow(false)
    val groupModeActive: StateFlow<Boolean> = _groupModeActive.asStateFlow()

    private val _groupSelectedIds = MutableStateFlow<Set<String>>(emptySet())
    val groupSelectedIds: StateFlow<Set<String>> = _groupSelectedIds.asStateFlow()

    private val _activeTool = MutableStateFlow(EditorToolId.NONE)
    val activeTool: StateFlow<EditorToolId> = _activeTool.asStateFlow()

    private val _currentTimeMs = MutableStateFlow(0L)
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _masterMuted = MutableStateFlow(false)
    val masterMuted: StateFlow<Boolean> = _masterMuted.asStateFlow()

    private val _inspectZoomMode = MutableStateFlow(false)
    val inspectZoomMode: StateFlow<Boolean> = _inspectZoomMode.asStateFlow()

    private val _active3dTab = MutableStateFlow(ThreeDAxisTab.YAW)
    val active3dTab: StateFlow<ThreeDAxisTab> = _active3dTab.asStateFlow()

    private val _audioSort = MutableStateFlow(SortOption.NEWEST_FIRST)
    val audioSort: StateFlow<SortOption> = _audioSort.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<AudioTrackItem>>(emptyList())
    val audioTracks: StateFlow<List<AudioTrackItem>> = _audioTracks.asStateFlow()

    private val _fonts = MutableStateFlow<List<FontItem>>(emptyList())
    val fonts: StateFlow<List<FontItem>> = _fonts.asStateFlow()

    private val _exportState = MutableStateFlow(ExportProgressState())
    val exportState: StateFlow<ExportProgressState> = _exportState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Drawing brush state
    private val _drawHue = MutableStateFlow(160f)
    val drawHue: StateFlow<Float> = _drawHue.asStateFlow()
    private val _drawThickness = MutableStateFlow(6f)
    val drawThickness: StateFlow<Float> = _drawThickness.asStateFlow()
    private val _drawOpacity = MutableStateFlow(1f)
    val drawOpacity: StateFlow<Float> = _drawOpacity.asStateFlow()
    private val _drawHardness = MutableStateFlow(0.85f)
    val drawHardness: StateFlow<Float> = _drawHardness.asStateFlow()
    private val _drawStabilizer = MutableStateFlow(0.55f)
    val drawStabilizer: StateFlow<Float> = _drawStabilizer.asStateFlow()
    private val _drawStyle = MutableStateFlow(BrushStyle.SOLID)
    val drawStyle: StateFlow<BrushStyle> = _drawStyle.asStateFlow()

    // Eraser brush state
    private val _eraserSize = MutableStateFlow(68f)
    val eraserSize: StateFlow<Float> = _eraserSize.asStateFlow()
    private val _eraserOpacity = MutableStateFlow(1f)
    val eraserOpacity: StateFlow<Float> = _eraserOpacity.asStateFlow()
    private val _eraserHardness = MutableStateFlow(0.53f)
    val eraserHardness: StateFlow<Float> = _eraserHardness.asStateFlow()
    private val _eraserRestore = MutableStateFlow(false)
    val eraserRestore: StateFlow<Boolean> = _eraserRestore.asStateFlow()

    // Eyedropper GPU pixel pick state
    private val _eyedropperActive = MutableStateFlow(false)
    val eyedropperActive: StateFlow<Boolean> = _eyedropperActive.asStateFlow()
    private var eyedropperCallback: ((Int) -> Unit)? = null

    // Mosaic brush vs eraser mode state
    private val _mosaicEraserActive = MutableStateFlow(false)
    val mosaicEraserActive: StateFlow<Boolean> = _mosaicEraserActive.asStateFlow()

    private val undoStack = ArrayDeque<StudioProject>()
    private val redoStack = ArrayDeque<StudioProject>()

    private var glSurfaceView: GLSurfaceView? = null
    private val audioEngine = AudioMasterClockEngine(appContext)
    private val exportEngine = VideoExportEngine32(appContext)

    val multiVideoEngine = MultiVideoEngine(appContext) {
        glSurfaceView?.requestRender()
    }

    val glRenderer: StudioGlRenderer = StudioGlRenderer(
        context = appContext,
        externalTextureLookup = { layerId -> multiVideoEngine.getExternalTextureId(layerId) },
        onSurfaceReady = {
            syncGlAndVideoStreams()
        }
    )

    init {
        SettingsRepository.init(appContext)
        _fonts.value = FontRepository.listFonts(appContext)
        _audioTracks.value = AudioRepository.loadTracks(appContext, _audioSort.value)
    }

    fun attachGlSurfaceView(view: GLSurfaceView) {
        glSurfaceView = view
    }

    fun loadProject(projectId: String) {
        val loaded = ProjectRepository.loadProject(appContext, projectId)
        if (loaded != null) {
            _project.value = loaded
            _selectedLayerId.value = loaded.layers.firstOrNull()?.id
            pushToRenderer()
        }
    }

    private fun pushToRenderer() {
        val proj = _project.value
        val settings = SettingsRepository.settings.value
        glRenderer.project = proj
        glRenderer.currentTimeMs = _currentTimeMs.value
        glRenderer.previewScale = settings.previewScale
        multiVideoEngine.codecMode = settings.codecMode
        audioEngine.updateTimeline(proj.layers, proj.totalDurationMs, _masterMuted.value)
        glSurfaceView?.queueEvent {
            syncGlAndVideoStreams()
        }
        glSurfaceView?.requestRender()
    }

    private fun syncGlAndVideoStreams() {
        val settings = SettingsRepository.settings.value
        val maxStreams = if (settings.allowUnlimitedVideoLayers) 6 else capabilities.max4kConcurrentStreams
        multiVideoEngine.syncLayers(_project.value.layers, maxStreams)
        multiVideoEngine.updateTexImagesAndTargets(_project.value.layers, _currentTimeMs.value)
    }

    fun mutateProject(recordUndo: Boolean = true, block: (StudioProject) -> StudioProject) {
        val prev = _project.value
        val next = block(prev)
        if (next == prev) return
        if (recordUndo) {
            if (undoStack.size >= 30) undoStack.removeFirst()
            undoStack.addLast(prev)
            redoStack.clear()
        }
        val saved = ProjectRepository.saveProject(appContext, next)
        _project.value = saved
        pushToRenderer()
    }

    fun mutateSelectedLayer(recordUndo: Boolean = true, block: (StudioLayer) -> StudioLayer) {
        val targetId = _selectedLayerId.value ?: _project.value.layers.firstOrNull()?.id ?: return
        mutateProject(recordUndo) { p ->
            p.copy(layers = p.layers.map { if (it.id == targetId) block(it) else it })
        }
    }

    fun selectedLayer(): StudioLayer? {
        val id = _selectedLayerId.value
        return _project.value.layers.firstOrNull { it.id == id } ?: _project.value.layers.firstOrNull()
    }

    fun selectLayer(layerId: String?) {
        _selectedLayerId.value = layerId
    }

    fun openTool(tool: EditorToolId) {
        // Ensure appropriate layer exists for Text or Drawing when opened directly
        if (tool == EditorToolId.TEXT && selectedLayer()?.type != LayerType.TEXT) {
            addTextLayer()
        } else if (tool == EditorToolId.DRAWING && selectedLayer()?.type != LayerType.DRAWING) {
            addDrawingLayer()
        }
        _eyedropperActive.value = false
        eyedropperCallback = null
        _activeTool.value = tool
        glRenderer.activeTool = tool
        glSurfaceView?.requestRender()
    }

    fun closeTool() {
        _eyedropperActive.value = false
        eyedropperCallback = null
        _activeTool.value = EditorToolId.NONE
        glRenderer.activeTool = EditorToolId.NONE
        glSurfaceView?.requestRender()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_project.value)
        _project.value = ProjectRepository.saveProject(appContext, prev)
        pushToRenderer()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_project.value)
        _project.value = ProjectRepository.saveProject(appContext, next)
        pushToRenderer()
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    fun startPlayback() {
        val dur = _project.value.totalDurationMs
        val startFrom = if (_currentTimeMs.value >= dur - 50L) 0L else _currentTimeMs.value
        _currentTimeMs.value = startFrom
        _isPlaying.value = true
        multiVideoEngine.isPlaying = true
        audioEngine.updateTimeline(_project.value.layers, dur, _masterMuted.value)
        audioEngine.start(
            fromTimeMs = startFrom,
            onPositionTickMs = { posMs ->
                _currentTimeMs.value = posMs
                glRenderer.currentTimeMs = posMs
                glSurfaceView?.queueEvent {
                    multiVideoEngine.updateTexImagesAndTargets(_project.value.layers, posMs)
                }
                glSurfaceView?.requestRender()
            },
            onPlaybackCompleted = {
                _isPlaying.value = false
                multiVideoEngine.isPlaying = false
                _currentTimeMs.value = 0L
                seekTo(0L)
            }
        )
    }

    fun pausePlayback() {
        _isPlaying.value = false
        multiVideoEngine.isPlaying = false
        audioEngine.stop()
    }

    fun seekTo(timeMs: Long) {
        val clamped = timeMs.coerceIn(0L, _project.value.totalDurationMs)
        _currentTimeMs.value = clamped
        audioEngine.seekTo(clamped)
        glRenderer.currentTimeMs = clamped
        glSurfaceView?.queueEvent {
            multiVideoEngine.seekAll(_project.value.layers, clamped)
            multiVideoEngine.updateTexImagesAndTargets(_project.value.layers, clamped)
        }
        glSurfaceView?.requestRender()
    }

    fun toggleMasterMute() {
        _masterMuted.value = !_masterMuted.value
        audioEngine.updateTimeline(_project.value.layers, _project.value.totalDurationMs, _masterMuted.value)
    }

    fun toggleInspectZoom() {
        _inspectZoomMode.value = !_inspectZoomMode.value
        glRenderer.canvasZoom = if (_inspectZoomMode.value) 2.2f else 1f
        glSurfaceView?.requestRender()
    }

    fun resetCanvasFit() {
        _inspectZoomMode.value = false
        glRenderer.canvasZoom = 1f
        mutateProject(recordUndo = false) { it.copy(canvasZoom = 1f) }
    }

    fun addMediaLayer(uri: Uri, isVideo: Boolean) {
        val settings = SettingsRepository.settings.value
        val maxStreams = if (settings.allowUnlimitedVideoLayers) 99 else capabilities.max4kConcurrentStreams
        val currentVideoCount = _project.value.layers.count { it.type == LayerType.VIDEO }
        if (isVideo && currentVideoCount >= maxStreams) {
            _statusBanner.value = "Hardware limit: $maxStreams concurrent 4K streams (enable Unlimited in Settings)"
            return
        }
        val dur = if (isVideo) {
            ProjectRepository.probeMediaDurationMs(appContext, uri) ?: 5000L
        } else {
            (settings.defaultPhotoDurationSec * 1000L).toLong()
        }
        val count = _project.value.layers.size + 1
        val newLayer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = if (isVideo) "Video $count" else "Photo $count",
            type = if (isVideo) LayerType.VIDEO else LayerType.PHOTO,
            mediaUri = uri.toString(),
            startMs = 0L,
            durationMs = dur
        )
        mutateProject { p -> p.copy(layers = listOf(newLayer) + p.layers) }
        _selectedLayerId.value = newLayer.id
    }

    fun addTextLayer() {
        val count = _project.value.layers.count { it.type == LayerType.TEXT } + 1
        val layer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = "Text $count",
            type = LayerType.TEXT,
            startMs = _currentTimeMs.value,
            durationMs = 4500L,
            textConfig = TextLayerConfig(text = "New Text")
        )
        mutateProject { p -> p.copy(layers = listOf(layer) + p.layers) }
        _selectedLayerId.value = layer.id
    }

    fun addDrawingLayer() {
        val count = _project.value.layers.count { it.type == LayerType.DRAWING } + 1
        val layer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = "Drawing $count",
            type = LayerType.DRAWING,
            startMs = 0L,
            durationMs = _project.value.totalDurationMs
        )
        mutateProject { p -> p.copy(layers = listOf(layer) + p.layers) }
        _selectedLayerId.value = layer.id
    }

    fun addAudioLayer(track: AudioTrackItem) {
        val layer = StudioLayer(
            id = UUID.randomUUID().toString(),
            name = track.title,
            type = LayerType.AUDIO,
            mediaUri = track.uri,
            startMs = _currentTimeMs.value,
            durationMs = track.durationMs
        )
        mutateProject { p -> p.copy(layers = p.layers + layer) }
        _selectedLayerId.value = layer.id
        _activeTool.value = EditorToolId.NONE
    }

    fun deleteSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        mutateProject { p -> p.copy(layers = p.layers.filterNot { it.id == id }) }
        _selectedLayerId.value = _project.value.layers.firstOrNull()?.id
    }

    fun duplicateSelectedLayer() {
        val layer = selectedLayer() ?: return
        val copy = layer.copy(
            id = UUID.randomUUID().toString(),
            name = "${layer.name} Copy",
            transform = layer.transform.copy(offsetX = (layer.transform.offsetX + 0.08f).coerceAtMost(0.8f))
        )
        mutateProject { p -> p.copy(layers = listOf(copy) + p.layers) }
        _selectedLayerId.value = copy.id
    }

    fun splitSelectedLayerAtPlayhead() {
        val layer = selectedLayer() ?: return
        val t = _currentTimeMs.value
        if (t <= layer.startMs + 200L || t >= layer.startMs + layer.durationMs - 200L) {
            _statusBanner.value = "Move playhead inside the selected layer to split"
            return
        }
        val firstDur = t - layer.startMs
        val secondDur = layer.durationMs - firstDur
        val secondHalf = layer.copy(
            id = UUID.randomUUID().toString(),
            name = "${layer.name} (2)",
            startMs = t,
            durationMs = secondDur
        )
        mutateProject { p ->
            p.copy(layers = p.layers.flatMap {
                if (it.id == layer.id) listOf(it.copy(durationMs = firstDur), secondHalf) else listOf(it)
            })
        }
        _selectedLayerId.value = secondHalf.id
    }

    fun addKeyframeAtPlayhead() {
        val layer = selectedLayer() ?: return
        val t = _currentTimeMs.value
        val kf = LayerKeyframe(
            timeMs = t,
            offsetX = layer.transform.offsetX,
            offsetY = layer.transform.offsetY,
            scaleX = layer.transform.scaleX,
            scaleY = layer.transform.scaleY,
            rotationDeg = layer.transform.rotationDeg,
            opacity = layer.adjust.opacity,
            easing = CubicBezierCurve()
        )
        mutateSelectedLayer { l ->
            val filtered = l.keyframes.filterNot { kotlin.math.abs(it.timeMs - t) < 80L }
            l.copy(keyframes = (filtered + kf).sortedBy { it.timeMs })
        }
        _activeTool.value = EditorToolId.KEYFRAME_GRAPH
    }

    fun updateLatestKeyframeCurve(curve: CubicBezierCurve) {
        mutateSelectedLayer(recordUndo = false) { l ->
            if (l.keyframes.isEmpty()) {
                l.copy(
                    keyframes = listOf(
                        LayerKeyframe(
                            timeMs = _currentTimeMs.value,
                            offsetX = l.transform.offsetX,
                            offsetY = l.transform.offsetY,
                            scaleX = l.transform.scaleX,
                            scaleY = l.transform.scaleY,
                            rotationDeg = l.transform.rotationDeg,
                            opacity = l.adjust.opacity,
                            easing = curve
                        )
                    )
                )
            } else {
                val target = l.keyframes.minByOrNull { kotlin.math.abs(it.timeMs - _currentTimeMs.value) }
                l.copy(keyframes = l.keyframes.map { if (it == target) it.copy(easing = curve) else it })
            }
        }
    }

    fun toggleLayerVisibility(layerId: String) {
        mutateProject { p ->
            p.copy(layers = p.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it })
        }
    }

    fun moveLayerOrder(layerId: String, direction: Int) {
        val list = _project.value.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == layerId }
        val nextIdx = (idx + direction).coerceIn(0, list.lastIndex)
        if (idx >= 0 && idx != nextIdx) {
            val item = list.removeAt(idx)
            list.add(nextIdx, item)
            mutateProject { it.copy(layers = list) }
        }
    }

    // GroupMode (Page 1): triggered by 1s long-press on left side of layer row
    fun enterGroupModeWithLayer(layerId: String) {
        _groupModeActive.value = true
        _groupSelectedIds.value = _groupSelectedIds.value + layerId
    }

    fun toggleGroupSelection(layerId: String) {
        val cur = _groupSelectedIds.value
        val next = if (layerId in cur) cur - layerId else cur + layerId
        _groupSelectedIds.value = next
        if (next.isEmpty()) _groupModeActive.value = false
    }

    fun exitGroupMode() {
        _groupModeActive.value = false
        _groupSelectedIds.value = emptySet()
    }

    fun groupSelectedLayers() {
        val ids = _groupSelectedIds.value
        if (ids.size < 2) return
        val gid = "group_${UUID.randomUUID().toString().take(6)}"
        mutateProject { p ->
            p.copy(layers = p.layers.map { if (it.id in ids) it.copy(groupId = gid) else it })
        }
        _statusBanner.value = "${ids.size} layers grouped"
        exitGroupMode()
    }

    fun alignCenterGroupSelected() {
        val ids = _groupSelectedIds.value
        mutateProject { p ->
            p.copy(layers = p.layers.map {
                if (it.id in ids) it.copy(transform = it.transform.copy(offsetX = 0f, offsetY = 0f)) else it
            })
        }
    }

    fun toggleGroupSelectAll() {
        val allIds = _project.value.layers.map { it.id }.toSet()
        _groupSelectedIds.value = if (_groupSelectedIds.value.size == allIds.size) {
            emptySet()
        } else {
            allIds
        }
        if (_groupSelectedIds.value.isEmpty()) {
            _groupModeActive.value = false
        }
    }

    fun deleteGroupSelected() {
        val ids = _groupSelectedIds.value
        mutateProject { p -> p.copy(layers = p.layers.filterNot { it.id in ids }) }
        exitGroupMode()
    }

    fun startEyedropperPick(onPicked: (Int) -> Unit) {
        eyedropperCallback = onPicked
        _eyedropperActive.value = true
        _statusBanner.value = "Tap preview canvas to pick color"
    }

    fun cancelEyedropperPick() {
        _eyedropperActive.value = false
        eyedropperCallback = null
    }

    fun sampleCanvasPixelAt(normX: Float, normY: Float, onResult: ((Int) -> Unit)? = null) {
        val targetCb = onResult ?: eyedropperCallback
        glRenderer.requestPixelSample(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f)) { argb ->
            glSurfaceView?.post {
                targetCb?.invoke(argb)
                if (onResult == null) {
                    _eyedropperActive.value = false
                    eyedropperCallback = null
                    _statusBanner.value = null
                }
            }
        }
        glSurfaceView?.requestRender()
    }

    fun setMosaicEraserActive(eraser: Boolean) {
        _mosaicEraserActive.value = eraser
    }

    // Drawing brush controls
    fun setDrawParams(
        hue: Float = _drawHue.value,
        thickness: Float = _drawThickness.value,
        opacity: Float = _drawOpacity.value,
        hardness: Float = _drawHardness.value,
        stabilizer: Float = _drawStabilizer.value,
        style: BrushStyle = _drawStyle.value
    ) {
        _drawHue.value = hue
        _drawThickness.value = thickness
        _drawOpacity.value = opacity
        _drawHardness.value = hardness
        _drawStabilizer.value = stabilizer
        _drawStyle.value = style
    }

    fun currentDrawColorArgb(): Int = Color.hsl(_drawHue.value, 0.95f, 0.52f).toArgb()

    fun updateLiveDrawingStroke(stroke: DrawingStroke?) {
        val layer = selectedLayer() ?: return
        if (layer.type != LayerType.DRAWING) return
        val base = layer.drawingStrokes.filterNot { it.id == stroke?.id }
        val updated = if (stroke != null) base + stroke else base
        mutateSelectedLayer(recordUndo = false) { it.copy(drawingStrokes = updated) }
    }

    fun commitDrawingStroke(stroke: DrawingStroke) {
        val layer = selectedLayer() ?: return
        if (layer.type != LayerType.DRAWING) return
        val base = layer.drawingStrokes.filterNot { it.id == stroke.id }
        mutateSelectedLayer(recordUndo = true) { it.copy(drawingStrokes = base + stroke) }
    }

    fun setEraserParams(
        size: Float = _eraserSize.value,
        opacity: Float = _eraserOpacity.value,
        hardness: Float = _eraserHardness.value,
        restore: Boolean = _eraserRestore.value
    ) {
        _eraserSize.value = size
        _eraserOpacity.value = opacity
        _eraserHardness.value = hardness
        _eraserRestore.value = restore
    }

    fun set3dTab(tab: ThreeDAxisTab) {
        _active3dTab.value = tab
    }

    fun setAudioSort(sort: SortOption) {
        _audioSort.value = sort
        _audioTracks.value = AudioRepository.loadTracks(appContext, sort)
    }

    fun toggleAudioFavorite(trackId: String) {
        _audioTracks.value = AudioRepository.sortTracks(
            AudioRepository.toggleFavorite(appContext, trackId),
            _audioSort.value
        )
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            AudioRepository.importAudioFromUri(appContext, uri)
            _audioTracks.value = AudioRepository.loadTracks(appContext, _audioSort.value)
        }
    }

    fun extractAudioFromVideo(uri: Uri) {
        viewModelScope.launch {
            val item = AudioRepository.extractAudioFromVideo(appContext, uri)
            _audioTracks.value = AudioRepository.loadTracks(appContext, _audioSort.value)
            _statusBanner.value = if (item != null) "Extracted: ${item.title}" else "No audio track found in video"
        }
    }

    fun importFontFile(uri: Uri) {
        val imported = FontRepository.importFontFromUri(appContext, uri)
        _fonts.value = FontRepository.listFonts(appContext)
        if (imported != null) {
            mutateSelectedLayer { layer ->
                val tc = layer.textConfig ?: TextLayerConfig()
                val updatedTc = if (imported.isEmojiFont) {
                    tc.copy(emojiFontPath = imported.filePath)
                } else {
                    tc.copy(fontId = imported.id, fontPath = imported.filePath)
                }
                layer.copy(textConfig = updatedTc)
            }
            _statusBanner.value = "Imported ${imported.displayName}"
        }
    }

    fun toggleFontFavorite(fontId: String) {
        FontRepository.toggleFavorite(fontId)
        _fonts.value = FontRepository.listFonts(appContext)
    }

    fun startExport(config: ExportConfig) {
        pausePlayback()
        _exportState.value = ExportProgressState(isExporting = true, progress = 0.01f, statusMessage = "Starting VideoExportEngine32...")
        viewModelScope.launch {
            val result = exportEngine.export(
                project = _project.value,
                config = config,
                codecMode = SettingsRepository.settings.value.codecMode,
                currentTimeMs = _currentTimeMs.value
            ) { pct, msg ->
                _exportState.value = ExportProgressState(isExporting = true, progress = pct, statusMessage = msg)
            }
            result.fold(
                onSuccess = { uri ->
                    _exportState.value = ExportProgressState(
                        isExporting = false,
                        progress = 1f,
                        statusMessage = "Saved to Gallery!",
                        outputUri = uri
                    )
                },
                onFailure = { err ->
                    _exportState.value = ExportProgressState(
                        isExporting = false,
                        progress = 0f,
                        errorMessage = err.message ?: "Export failed"
                    )
                }
            )
        }
    }

    fun resetExportState() {
        _exportState.value = ExportProgressState()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        multiVideoEngine.releaseAll()
        glRenderer.release()
    }
}
