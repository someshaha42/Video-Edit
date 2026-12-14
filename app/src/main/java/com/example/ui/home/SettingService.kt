package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.CodecMode
import com.example.model.HardwareCapabilities
import com.example.model.PreviewScale
import com.example.model.ThemeMode
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import java.util.Locale

/**
 * SettingService.kt (Page 8)
 * Engine settings, preview scaling (FULL/HALF/QUARTER), theme selector, and live Hardware Codec inspector.
 */
@Composable
fun SettingServiceScreen(
    settings: AppSettings,
    capabilities: HardwareCapabilities,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    var themeMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0E121B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Upper dark section (Page 8)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "Reset setting",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onResetSettings,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .testTag("settings_reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Settings", tint = Color(0xFF141824))
                    }
                }

                SettingToggleRow(
                    title = "Allow unlimited video layers",
                    checked = settings.allowUnlimitedVideoLayers,
                    accentColor = CoralPrimary,
                    textColor = Color.White,
                    subtitleColor = Color(0xFF9EA6B8),
                    testTag = "toggle_unlimited_video_layers",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(allowUnlimitedVideoLayers = v) } }
                )

                SettingToggleRow(
                    title = "Use source media files",
                    subtitle = "ON: Source media files deleted from the Gallery app cannot be used in editing",
                    checked = settings.useSourceMediaFiles,
                    accentColor = CoralPrimary,
                    textColor = Color.White,
                    subtitleColor = Color(0xFF9EA6B8),
                    testTag = "toggle_source_media",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(useSourceMediaFiles = v) } }
                )
            }

            // Middle light surface section (Page 8)
            Surface(
                color = Color(0xFFF5F7FB),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingToggleRow(
                        title = "Low Quality Preview",
                        checked = settings.lowQualityPreview,
                        textColor = Color(0xFF141824),
                        subtitleColor = Color(0xFF5A6375),
                        testTag = "toggle_low_quality_preview",
                        onCheckedChange = { v ->
                            onUpdateSettings {
                                it.copy(
                                    lowQualityPreview = v,
                                    previewScale = if (v && it.previewScale == PreviewScale.FULL) PreviewScale.HALF else if (!v) PreviewScale.FULL else it.previewScale
                                )
                            }
                        }
                    )

                    // FULL / HALF / QUARTER resolution scaling segmented selector (selected dark charcoal, unselected light)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE4E8F0))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PreviewScale.entries.forEach { scale ->
                            val selected = settings.previewScale == scale
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(0xFF1E222B) else Color.Transparent)
                                    .testTag("preview_scale_${scale.name.lowercase()}")
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(previewScale = scale, lowQualityPreview = scale != PreviewScale.FULL)
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scale.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else Color(0xFF4F5666)
                                )
                            }
                        }
                    }

                    // Default photo duration
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Default photo duration", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF141824))
                            Text(
                                String.format(Locale.US, "%.1fs", settings.defaultPhotoDurationSec),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Slider(
                            value = settings.defaultPhotoDurationSec,
                            onValueChange = { v -> onUpdateSettings { it.copy(defaultPhotoDurationSec = v) } },
                            valueRange = 1f..10f,
                            modifier = Modifier.testTag("slider_photo_duration")
                        )
                    }

                    // Default transition duration
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Default transition duration", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF141824))
                            Text(
                                String.format(Locale.US, "%.1fs", settings.defaultTransitionDurationSec),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Slider(
                            value = settings.defaultTransitionDurationSec,
                            onValueChange = { v -> onUpdateSettings { it.copy(defaultTransitionDurationSec = v) } },
                            valueRange = 0.2f..5f,
                            modifier = Modifier.testTag("slider_transition_duration")
                        )
                    }

                    SettingToggleRow(
                        title = "Link Elements to Frame",
                        subtitle = "Attach elements (stickers, text, PIP, effects, details, doodles, recordings, and sound effects) to a specific frame of the clip.",
                        checked = settings.linkElementsToFrame,
                        accentColor = EmeraldAccent,
                        textColor = Color(0xFF141824),
                        subtitleColor = Color(0xFF5A6375),
                        testTag = "toggle_link_elements",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(linkElementsToFrame = v) } }
                    )

                    HorizontalDivider(color = Color(0xFFDCE2EE))

                    // Theme selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Theme", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF141824))
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE4E8F0),
                                modifier = Modifier
                                    .testTag("theme_dropdown_button")
                                    .clickable { themeMenuExpanded = true }
                            ) {
                                Text(
                                    text = "${settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} ▾",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF141824),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = themeMenuExpanded,
                                onDismissRequest = { themeMenuExpanded = false }
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                        onClick = {
                                            onUpdateSettings { it.copy(themeMode = mode) }
                                            themeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Codec & Hardware Inspector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Codec", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                    CodecMode.entries.forEach { mode ->
                        val selected = settings.codecMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) CoralPrimary else Color(0xFF3E4658),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .background(if (selected) CoralPrimary.copy(alpha = 0.16f) else Color.Transparent)
                                .testTag("codec_mode_${mode.name.lowercase()}")
                                .clickable { onUpdateSettings { it.copy(codecMode = mode) } }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF171C28),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Max Encoder", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(0.36f))
                            Text(
                                capabilities.maxEncoderSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFA0A9BA),
                                modifier = Modifier.weight(0.64f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Max Decoder", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(0.36f))
                            Text(
                                capabilities.maxDecoderSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFA0A9BA),
                                modifier = Modifier.weight(0.64f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("4K Streams", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(0.36f))
                            Text(
                                "${capabilities.max4kConcurrentStreams} concurrent hardware streams (${capabilities.glVersionString})",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAccent,
                                modifier = Modifier.weight(0.64f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = textColor)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(checkedTrackColor = accentColor)
        )
    }
}
