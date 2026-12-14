package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.ProjectRepository
import com.example.data.SettingsRepository
import com.example.media.HardwareCapabilityInspector
import com.example.model.ProjectMode
import com.example.model.SortOption
import com.example.model.StudioProject
import com.example.ui.editor.StudioEditorActivity
import com.example.ui.home.HomeScreen
import com.example.ui.home.SettingServiceScreen
import com.example.ui.theme.RenderStudioTheme

class MainActivity : ComponentActivity() {

    private val resumeTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SettingsRepository.init(this)

        setContent {
            val context = LocalContext.current
            val settings by SettingsRepository.settings.collectAsState()
            val capabilities = remember { HardwareCapabilityInspector.inspect() }

            var showSettings by remember { mutableStateOf(false) }
            var sortOption by remember { mutableStateOf(SortOption.NEWEST_FIRST) }
            var searchQuery by remember { mutableStateOf("") }
            var projects by remember { mutableStateOf<List<StudioProject>>(emptyList()) }
            var pendingMode by remember { mutableStateOf(ProjectMode.VIDEO) }
            val resumeTick by resumeTrigger

            fun refreshProjects() {
                projects = ProjectRepository.listProjects(context, sortOption)
            }

            LaunchedEffect(sortOption, resumeTick) {
                refreshProjects()
            }

            // Zero-permission Android Photo Picker (Google Play policy compliant)
            val mediaPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    val created = ProjectRepository.createNewProject(context, pendingMode, uri)
                    refreshProjects()
                    startActivity(StudioEditorActivity.createIntent(context, created.id))
                }
            }

            RenderStudioTheme(themeMode = settings.themeMode) {
                if (showSettings) {
                    BackHandler { showSettings = false }
                    SettingServiceScreen(
                        settings = settings,
                        capabilities = capabilities,
                        onUpdateSettings = { transform -> SettingsRepository.update(context, transform) },
                        onResetSettings = { SettingsRepository.reset(context) },
                        onBack = { showSettings = false }
                    )
                } else {
                    HomeScreen(
                        projects = projects,
                        searchQuery = searchQuery,
                        sortOption = sortOption,
                        onSearchChange = { searchQuery = it },
                        onSortChange = { sortOption = it },
                        onCreateVideoProject = {
                            pendingMode = ProjectMode.VIDEO
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onCreatePhotoProject = {
                            pendingMode = ProjectMode.PHOTO
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onCreateBlankCanvas = { mode ->
                            val created = ProjectRepository.createNewProject(context, mode, null)
                            refreshProjects()
                            startActivity(StudioEditorActivity.createIntent(context, created.id))
                        },
                        onOpenProject = { proj ->
                            startActivity(StudioEditorActivity.createIntent(context, proj.id))
                        },
                        onDuplicateProject = { proj ->
                            ProjectRepository.duplicateProject(context, proj)
                            refreshProjects()
                        },
                        onDeleteProjects = { ids ->
                            ProjectRepository.deleteProjects(context, ids)
                            refreshProjects()
                        },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTrigger.value += 1
    }
}
