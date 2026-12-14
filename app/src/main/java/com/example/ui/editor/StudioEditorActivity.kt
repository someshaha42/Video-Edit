package com.example.ui.editor

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.SettingsRepository
import com.example.model.EditorToolId
import com.example.ui.theme.RenderStudioTheme

/**
 * StudioEditorActivity:
 * Single reusable Activity for ALL Video & Photo editing and ALL unified Tool Modules.
 * No duplicate Activities are ever spawned per tool.
 */
class StudioEditorActivity : ComponentActivity() {

    private val viewModel: StudioEditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SettingsRepository.init(this)

        val projectId = intent.getStringExtra(EXTRA_PROJECT_ID)

        setContent {
            val settings by SettingsRepository.settings.collectAsState()
            val activeTool by viewModel.activeTool.collectAsState()
            val groupMode by viewModel.groupModeActive.collectAsState()

            LaunchedEffect(projectId) {
                if (projectId != null) {
                    viewModel.loadProject(projectId)
                }
            }

            // Pick Photo or Video layer to add to Timeline / PIP
            val addMediaPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    val mime = contentResolver.getType(uri) ?: ""
                    val isVideo = mime.startsWith("video/")
                    viewModel.addMediaLayer(uri, isVideo)
                }
            }

            // Pick Texture Overlay image (TextureTab)
            val texturePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.mutateSelectedLayer { l ->
                        l.copy(textureOverlay = l.textureOverlay.copy(enabled = true, imageUri = uri.toString()))
                    }
                }
            }

            // Pick Canvas Background image (CanvasBackground)
            val bgImagePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.mutateProject { p ->
                        p.copy(
                            background = p.background.copy(
                                type = com.example.model.CanvasBackgroundType.IMAGE,
                                imageUri = uri.toString()
                            )
                        )
                    }
                }
            }

            // Extract Audio from Video (MusicImportService)
            val extractVideoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.extractAudioFromVideo(uri)
                }
            }

            // Import Audio File via SAF (MusicImportService)
            val audioFilePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importAudioFile(uri)
                }
            }

            // Import Custom TTF / Color Emoji TTF via SAF (FontService)
            val fontFilePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importFontFile(uri)
                }
            }

            BackHandler(enabled = groupMode || activeTool != EditorToolId.NONE) {
                when {
                    groupMode -> viewModel.exitGroupMode()
                    activeTool != EditorToolId.NONE -> viewModel.closeTool()
                }
            }

            RenderStudioTheme(themeMode = settings.themeMode) {
                EditScreenUiService(
                    viewModel = viewModel,
                    onBack = {
                        viewModel.pausePlayback()
                        finish()
                    },
                    onPickMediaLayer = {
                        addMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    onPickTextureImage = {
                        texturePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPickBackgroundImage = {
                        bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onImportAudioFile = {
                        audioFilePicker.launch(arrayOf("audio/*"))
                    },
                    onExtractAudioFromVideo = {
                        extractVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onImportCustomFont = {
                        fontFilePicker.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*"))
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pausePlayback()
    }

    companion object {
        private const val EXTRA_PROJECT_ID = "extra_project_id"

        fun createIntent(context: Context, projectId: String): Intent =
            Intent(context, StudioEditorActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId)
    }
}
