package com.example.ui.tools

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import com.example.model.ExportCodec
import com.example.model.ExportConfig
import com.example.model.ExportFormat
import com.example.model.ExportModeOption
import com.example.model.ExportProgressState
import com.example.model.ExportResolution
import com.example.model.HardwareCapabilities
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldAccent
import java.util.Locale

/**
 * ExportService.kt (Page 6)
 * Drives VideoExportEngine32 (OpenGL ES 3.2 + EGL14 + MediaCodec + MediaMuxer).
 * Matches PDF Page 6 alternating dark/light bands, wheel arrow pickers, segmented Codec pill,
 * bitrate/size readout, Audio Only / Current Frame radio rows, and CTA button.
 */
@Composable
fun ExportServiceSheet(
    totalDurationMs: Long,
    capabilities: HardwareCapabilities,
    progressState: ExportProgressState,
    onStartExport: (ExportConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var config by remember { mutableStateOf(ExportConfig()) }
    val freeGb = remember {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            (stat.availableBytes / (1024f * 1024f * 1024f))
        } catch (_: Exception) {
            20.1f
        }
    }
    val estSizeMb = remember(config, totalDurationMs) {
        val secs = (totalDurationMs / 1000f).coerceAtLeast(1f)
        (config.bitrateMbps * secs / 8f).coerceAtLeast(0.5f)
    }

    val resolutions = ExportResolution.entries
    val fpsOptions = listOf(60, 50, 30, 24)

    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = Color(0xFFF6F8FC),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Dark Header Bar (Page 6)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1118))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    enabled = !progressState.isExporting,
                    modifier = Modifier.testTag("export_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                Text("Save", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }

            // Light Available Space Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF6F8FC))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available Space", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF1A1E29))
                Text(
                    String.format(Locale.US, "%.1fGB", freeGb),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1A1E29),
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Dark Format + Resolution + Frame Rate Band
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF11141C))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Format", style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                    ExportFormat.entries.forEach { fmt ->
                        val selected = config.format == fmt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) Color(0xFFE53935) else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !progressState.isExporting) {
                                    config = config.copy(
                                        format = fmt,
                                        modeOption = if (fmt == ExportFormat.PNG) ExportModeOption.CURRENT_FRAME_PNG else ExportModeOption.VIDEO_FULL
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(fmt.label, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Wheel-style Resolution & Frame Rate pickers with ▲ / ▼ arrows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val resIdx = resolutions.indexOf(config.resolution).coerceAtLeast(0)
                    WheelColumnPicker(
                        title = "Resolution",
                        items = resolutions.map { it.label },
                        selectedIndex = resIdx,
                        enabled = !progressState.isExporting,
                        tagPrefix = "export_res",
                        modifier = Modifier.weight(1f),
                        onSelectIndex = { idx -> config = config.copy(resolution = resolutions[idx]) }
                    )

                    val fpsIdx = fpsOptions.indexOf(config.frameRate).coerceAtLeast(0)
                    WheelColumnPicker(
                        title = "Frame Rate",
                        items = fpsOptions.map { "$it" },
                        selectedIndex = fpsIdx,
                        enabled = !progressState.isExporting,
                        tagPrefix = "export_fps",
                        modifier = Modifier.weight(1f),
                        onSelectIndex = { idx -> config = config.copy(frameRate = fpsOptions[idx]) }
                    )
                }
            }

            // Light Codec Segmented Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF6F8FC))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Codec", style = MaterialTheme.typography.titleMedium, color = Color(0xFF1A1E29))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE7ECF4))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExportCodec.entries.forEach { codec ->
                        val sel = config.codec == codec
                        val enabled = !progressState.isExporting && (codec == ExportCodec.H264 || capabilities.supportsHevcEncoder)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) Color(0xFF151C2F) else Color.White)
                                .clickable(enabled = enabled) { config = config.copy(codec = codec) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                codec.label + if (codec == ExportCodec.H265 && !capabilities.supportsHevcEncoder) " (N/A)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) Color(0xFF4EC2FF) else Color(0xFF2B3140),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Dark Bitrate Slider Band
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF11141C))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Slider(
                    value = config.bitrateMbps,
                    onValueChange = { config = config.copy(bitrateMbps = it) },
                    valueRange = 2f..35f,
                    enabled = !progressState.isExporting,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF343B4D))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Low", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    Text("High", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    String.format(Locale.US, "Bitrate: %.2fMbps", config.bitrateMbps),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Text(
                    String.format(Locale.US, "about %.1fMB  |  %.2f GB free", estSizeMb, freeGb),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            // Light Audio Only / PNG Radio Options + Save CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF6F8FC))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExportRadioOptionRow(
                    selected = config.modeOption == ExportModeOption.AUDIO_ONLY,
                    icon = Icons.Default.Audiotrack,
                    title = "Audio Only",
                    subtitle = "AAC • 192 kbps • 44.1 kHz • Stereo",
                    trailingArrow = true,
                    onClick = {
                        if (!progressState.isExporting) {
                            config = config.copy(
                                modeOption = if (config.modeOption == ExportModeOption.AUDIO_ONLY) ExportModeOption.VIDEO_FULL else ExportModeOption.AUDIO_ONLY
                            )
                        }
                    }
                )

                ExportRadioOptionRow(
                    selected = config.modeOption == ExportModeOption.CURRENT_FRAME_PNG,
                    icon = Icons.Default.Image,
                    title = "Current Frame as PNG",
                    subtitle = null,
                    trailingArrow = false,
                    onClick = {
                        if (!progressState.isExporting) {
                            config = config.copy(
                                modeOption = if (config.modeOption == ExportModeOption.CURRENT_FRAME_PNG) ExportModeOption.VIDEO_FULL else ExportModeOption.CURRENT_FRAME_PNG
                            )
                        }
                    }
                )

                if (progressState.isExporting || progressState.outputUri != null || progressState.errorMessage != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (progressState.isExporting) {
                            LinearProgressIndicator(progress = { progressState.progress }, modifier = Modifier.fillMaxWidth())
                        }
                        Text(
                            text = progressState.errorMessage ?: progressState.statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (progressState.errorMessage != null) CoralPrimary else EmeraldAccent
                        )
                    }
                }

                Button(
                    onClick = { onStartExport(config) },
                    enabled = !progressState.isExporting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF141923)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, Color(0xFFE0E5EE), RoundedCornerShape(14.dp))
                        .testTag("export_save_button")
                ) {
                    val cta = when (config.modeOption) {
                        ExportModeOption.AUDIO_ONLY -> "Export Audio"
                        ExportModeOption.CURRENT_FRAME_PNG -> "Save Current Frame as PNG"
                        ExportModeOption.VIDEO_FULL -> "Save as Video"
                    }
                    Text(if (progressState.isExporting) "Rendering on GPU..." else cta, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WheelColumnPicker(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    onSelectIndex: (Int) -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = Color.White)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1C2029))
                .padding(vertical = 4.dp, horizontal = 6.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = "Previous",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(enabled = enabled) {
                            onSelectIndex((selectedIndex - 1).coerceAtLeast(0))
                        }
                )
                items.forEachIndexed { idx, label ->
                    val sel = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) Color(0xFF2B3140) else Color.Transparent)
                            .testTag("${tagPrefix}_$idx")
                            .clickable(enabled = enabled) { onSelectIndex(idx) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = if (sel) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            color = if (sel) Color.White else Color.White.copy(alpha = 0.55f)
                        )
                    }
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Next",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(enabled = enabled) {
                            onSelectIndex((selectedIndex + 1).coerceAtMost(items.lastIndex))
                        }
                )
            }
        }
    }
}

@Composable
private fun ExportRadioOptionRow(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    trailingArrow: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFFE78E6B) else Color.Transparent)
                .border(2.dp, Color(0xFF202530), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF202530)))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(icon, contentDescription = null, tint = Color(0xFF141923), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF141923), fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF7B8395))
            }
        }
        if (trailingArrow) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF6B7280))
        }
    }
}
