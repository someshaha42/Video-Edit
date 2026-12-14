package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ProjectMode
import com.example.model.SortOption
import com.example.model.StudioProject
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * HomeScreen.kt (Page 7)
 * Project Hub launching the single reusable StudioEditorActivity in either VIDEO or PHOTO mode.
 */
@Composable
fun HomeScreen(
    projects: List<StudioProject>,
    searchQuery: String,
    sortOption: SortOption,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onCreateVideoProject: () -> Unit,
    onCreatePhotoProject: () -> Unit,
    onCreateBlankCanvas: (ProjectMode) -> Unit,
    onOpenProject: (StudioProject) -> Unit,
    onDuplicateProject: (StudioProject) -> Unit,
    onDeleteProjects: (Set<String>) -> Unit,
    onOpenSettings: () -> Unit
) {
    var showSortSheet by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filtered = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0E14))
                .safeDrawingPadding()
        ) {
            // Top bar: App Name + Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RenderStudio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
            }

            // Hero Creation Banner: Video & Photo cards
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(AmberWarm, CoralPrimary, Color(0xFFE53958))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HeroActionCard(
                        title = "Video",
                        badgeIcon = Icons.Default.Movie,
                        accentGradient = listOf(Color(0xFFFF6E7F), Color(0xFFFF3B5C)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_create_video"),
                        blankTag = "hero_blank_video",
                        onClick = onCreateVideoProject,
                        onBlankClick = { onCreateBlankCanvas(ProjectMode.VIDEO) }
                    )
                    HeroActionCard(
                        title = "Photo",
                        badgeIcon = Icons.Default.Photo,
                        accentGradient = listOf(Color(0xFFFF9A62), Color(0xFFFF5F49)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_create_photo"),
                        blankTag = "hero_blank_photo",
                        onClick = onCreatePhotoProject,
                        onBlankClick = { onCreateBlankCanvas(ProjectMode.PHOTO) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Light surface Projects & Search section (Page 7)
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = Color(0xFFF6F7FA),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = "Projects",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14171F)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search", color = Color(0xFF7C8394)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF7C8394)) },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color(0xFFE9ECF2),
                            focusedContainerColor = Color.White,
                            unfocusedTextColor = Color(0xFF14171F),
                            focusedTextColor = Color(0xFF14171F),
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = CoralPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )
                }
            }

            // Sort + Select row on dark background
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showSortSheet = true }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("home_sort_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sortOption.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Sort",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (selectMode && selectedIds.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onDeleteProjects(selectedIds)
                            selectedIds = emptySet()
                            selectMode = false
                        },
                        modifier = Modifier.testTag("home_delete_selected_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete selected", tint = CoralPrimary)
                    }
                }
                TextButton(
                    onClick = {
                        selectMode = !selectMode
                        if (!selectMode) selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("home_select_toggle")
                ) {
                    Text(if (selectMode) "Done" else "Select", color = Color.White)
                }
            }

            // Projects List
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No projects yet — tap Video or Photo above to start",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { project ->
                        ProjectRowItem(
                            project = project,
                            selectMode = selectMode,
                            isSelected = project.id in selectedIds,
                            onToggleSelect = {
                                selectedIds = if (project.id in selectedIds) {
                                    selectedIds - project.id
                                } else {
                                    selectedIds + project.id
                                }
                            },
                            onOpen = { onOpenProject(project) },
                            onDuplicate = { onDuplicateProject(project) },
                            onDelete = { onDeleteProjects(setOf(project.id)) }
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortServiceSheet(
            selected = sortOption,
            onSelect = onSortChange,
            onDismiss = { showSortSheet = false }
        )
    }
}

@Composable
private fun HeroActionCard(
    title: String,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    accentGradient: List<Color>,
    modifier: Modifier = Modifier,
    blankTag: String,
    onClick: () -> Unit,
    onBlankClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            IconButton(
                onClick = onBlankClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
                    .testTag(blankTag)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "New Blank $title",
                    tint = Color(0xFF9EA6B8),
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(accentGradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(badgeIcon, contentDescription = "Create $title", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF14171F))
            }
        }
    }
}

@Composable
private fun ProjectRowItem(
    project: StudioProject,
    selectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateStr = remember(project.modifiedAtMs) {
        SimpleDateFormat("yyyy.MM.dd a hh:mm", Locale.US).format(Date(project.modifiedAtMs))
    }
    val durSec = (project.totalDurationMs / 1000L).coerceAtLeast(1L)
    val durStr = String.format(Locale.US, "%02d:%02d", durSec / 60, durSec % 60)
    val sizeKb = String.format(Locale.US, "%.1f KB", (project.fileSizeBytes.coerceAtLeast(1024L)) / 1024f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
            .clickable { if (selectMode) onToggleSelect() else onOpen() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Select project",
                    tint = if (isSelected) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }

            // Preview thumbnail box using project background color & mode icon
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(project.background.primaryColorArgb)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (project.mode == ProjectMode.VIDEO) Icons.Default.Movie else Icons.Default.Photo,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${project.aspectRatio.label}  |  $durStr  |  $sizeKb",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("project_menu_${project.id}")
                ) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "Project actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Open in Studio") },
                        onClick = { menuExpanded = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = CoralPrimary) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}
