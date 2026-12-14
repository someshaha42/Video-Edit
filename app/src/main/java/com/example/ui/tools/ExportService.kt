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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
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

    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDismiss,
                    enabled = !progressState.isExporting,
                    modifier = Modifier.testTag("export_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
                Text("Save", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    String.format(Locale.US, "Available Space  %.1f GB", freeGb),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Format: MP4 | PNG
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Format", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                ExportFormat.entries.forEach { fmt ->
                    val selected = config.format == fmt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) CoralPrimary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = !progressState.isExporting) {
                                config = config.copy(
                                    format = fmt,
                                    modeOption = if (fmt == ExportFormat.PNG) ExportModeOption.CURRENT_FRAME_PNG else ExportModeOption.VIDEO_FULL
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(fmt.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Resolution & Frame Rate pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolution", style = MaterialTheme.typography.labelLarge)
                    ExportResolution.entries.forEach { res ->
                        val sel = config.resolution == res
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("export_res_${res.name.lowercase()}")
                                .clickable(enabled = !progressState.isExporting) { config = config.copy(resolution = res) }
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                res.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Frame Rate", style = MaterialTheme.typography.labelLarge)
                    listOf(60, 50, 30, 24).forEach { fps ->
                        val sel = config.frameRate == fps
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("export_fps_$fps")
                                .clickable(enabled = !progressState.isExporting) { config = config.copy(frameRate = fps) }
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$fps",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Codec selector: H.264/AVC | H.265/HEVC
            Text("Codec", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportCodec.entries.forEach { codec ->
                    val sel = config.codec == codec
                    val enabled = !progressState.isExporting && (codec == ExportCodec.H264 || capabilities.supportsHevcEncoder)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFF1E2B48) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                if (sel) 1.5.dp else 0.dp,
                                if (sel) EmeraldAccent else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = enabled) { config = config.copy(codec = codec) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            codec.label + if (codec == ExportCodec.H265 && !capabilities.supportsHevcEncoder) " (N/A)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bitrate slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Low", style = MaterialTheme.typography.labelSmall)
                    Text(
                        String.format(Locale.US, "Bitrate: %.2f Mbps  •  about %.1f MB | %.1f GB free", config.bitrateMbps, estSizeMb, freeGb),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text("High", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = config.bitrateMbps,
                    onValueChange = { config = config.copy(bitrateMbps = it) },
                    valueRange = 2f..35f,
                    enabled = !progressState.isExporting
                )
            }

            // Audio Only / Current Frame as PNG radio options
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !progressState.isExporting) {
                        config = config.copy(
                            modeOption = if (config.modeOption == ExportModeOption.AUDIO_ONLY) {
                                ExportModeOption.VIDEO_FULL
                            } else ExportModeOption.AUDIO_ONLY
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = config.modeOption == ExportModeOption.AUDIO_ONLY,
                    onClick = {
                        config = config.copy(
                            modeOption = if (config.modeOption == ExportModeOption.AUDIO_ONLY) ExportModeOption.VIDEO_FULL else ExportModeOption.AUDIO_ONLY
                        )
                    }
                )
                Icon(Icons.Default.Audiotrack, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Audio Only", style = MaterialTheme.typography.bodyLarge)
                    Text("AAC • 192 kbps • 44.1 kHz • Stereo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !progressState.isExporting) {
                        config = config.copy(
                            modeOption = if (config.modeOption == ExportModeOption.CURRENT_FRAME_PNG) {
                                ExportModeOption.VIDEO_FULL
                            } else ExportModeOption.CURRENT_FRAME_PNG
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = config.modeOption == ExportModeOption.CURRENT_FRAME_PNG,
                    onClick = {
                        config = config.copy(
                            modeOption = if (config.modeOption == ExportModeOption.CURRENT_FRAME_PNG) ExportModeOption.VIDEO_FULL else ExportModeOption.CURRENT_FRAME_PNG
                        )
                    }
                )
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Current Frame as PNG", style = MaterialTheme.typography.bodyLarge)
            }

            if (progressState.isExporting || progressState.outputUri != null || progressState.errorMessage != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (progressState.isExporting) {
                        LinearProgressIndicator(
                            progress = { progressState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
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
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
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
