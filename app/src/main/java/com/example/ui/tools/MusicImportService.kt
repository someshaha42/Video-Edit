package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrackItem
import com.example.model.SortOption
import com.example.ui.home.SortServiceSheet
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import java.util.Locale

/**
 * MusicImportService.kt (Page 9)
 * White search pill + top-right Extract + ♡ Favorite + white 'sort- ... >' + white 'From File' button
 * + audio library list with trailing heart buttons.
 */
@Composable
fun MusicImportServicePanel(
    tracks: List<AudioTrackItem>,
    sortOption: SortOption,
    onSortChange: (SortOption) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onImportFromFile: () -> Unit,
    onExtractFromVideo: () -> Unit,
    onAddTrackToTimeline: (AudioTrackItem) -> Unit,
    onClose: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var favoriteOnly by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }

    val displayed = remember(tracks, search, favoriteOnly) {
        tracks.filter {
            (!favoriteOnly || it.isFavorite) &&
                (search.isBlank() || it.title.contains(search, ignoreCase = true) || it.artist.contains(search, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF181C24))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // White search pill + Extract + Close
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(Color.White)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF4B5563), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text("Search", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF9CA3AF))
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF111827)),
                        cursorBrush = SolidColor(Color(0xFF111827)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("music_extract_button")
                    .clickable(onClick = onExtractFromVideo)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.SmartDisplay, contentDescription = "Extract Audio", tint = Color.White, modifier = Modifier.size(22.dp))
                Text("Extract", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f))
            }
        }

        // ♡ Favorite | white sort- ... > | white From File
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { favoriteOnly = !favoriteOnly }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    if (favoriteOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (favoriteOnly) CoralPrimary else Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text("Favorite", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .testTag("music_sort_button")
                    .clickable { showSort = true }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("sort- ", style = MaterialTheme.typography.labelMedium, color = Color.Black, fontWeight = FontWeight.Bold)
                Text(sortOption.label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F2937), maxLines = 1, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .testTag("music_from_file_button")
                    .clickable(onClick = onImportFromFile)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text("From File", style = MaterialTheme.typography.labelLarge, color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (displayed.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Tap 'From File' to import audio or 'Extract' from video",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayed, key = { it.id }) { track ->
                    val sec = (track.durationMs / 1000L).coerceAtLeast(1L)
                    val dur = String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAddTrackToTimeline(track) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF282D38)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = EmeraldAccent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1)
                            Text("${track.artist} / $dur", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        IconButton(onClick = { onToggleFavorite(track.id) }) {
                            Icon(
                                if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSort) {
        SortServiceSheet(
            selected = sortOption,
            onSelect = onSortChange,
            onDismiss = { showSort = false }
        )
    }
}
