package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FontRepository
import com.example.model.FontItem
import com.example.ui.theme.EmeraldAccent

/**
 * FontService.kt (Page 12)
 * Centered font showcase rendered in each actual Typeface + right sidebar (RECENT / import / MY FONTS).
 */
@Composable
fun FontServicePanel(
    fonts: List<FontItem>,
    selectedFontId: String,
    onSelectFont: (FontItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onImportCustomTtf: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Recent, 2=My Fonts

    val shown = remember(fonts, filterTab) {
        when (filterTab) {
            1 -> fonts.filter { it.isRecent }.ifEmpty { fonts }
            2 -> fonts.filter { it.isCustomImported || it.isFavorite }
            else -> fonts
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF222428))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Font", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("font_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.id }) { font ->
                    val tf = remember(font.id, font.filePath) {
                        FontRepository.loadTypeface(context, font.id, font.filePath)
                    }
                    val sel = font.id == selectedFontId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                            .clickable { onSelectFont(font) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = font.displayName + if (font.isEmojiFont) " (Emoji)" else "",
                            fontFamily = FontFamily(tf),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (sel) EmeraldAccent else Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onToggleFavorite(font.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (font.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favorite Font",
                                tint = if (font.isFavorite) Color(0xFFFFC107) else Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Right side tabs matching PDF Page 12: RECENT, import, MY FONTS
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FontSideTab("RECENT", Icons.Default.History, filterTab == 1) {
                    filterTab = if (filterTab == 1) 0 else 1
                }
                FontSideTab("import", Icons.Default.Add, false, testTag = "font_import_ttf_button") {
                    onImportCustomTtf()
                }
                FontSideTab("MY FONTS", Icons.Default.Star, filterTab == 2) {
                    filterTab = if (filterTab == 2) 0 else 2
                }
            }
        }
    }
}

@Composable
private fun FontSideTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) EmeraldAccent.copy(alpha = 0.22f) else Color(0xFF33363D))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) EmeraldAccent else Color.White, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) EmeraldAccent else Color.White)
    }
}
