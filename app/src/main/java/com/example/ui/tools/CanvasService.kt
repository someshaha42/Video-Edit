package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AspectRatioOption
import com.example.ui.theme.EmeraldAccent

/**
 * CanvasService.kt (Page 11)
 * Aspect ratios (Original, 9:16, 1:1, 16:9, 4:5, 5.8, 3:4, 4:3) + Canvas Zoom slider + Fit reset.
 */
@Composable
fun CanvasServicePanel(
    aspectRatio: AspectRatioOption,
    zoom: Float,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onZoomChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(modifier = Modifier.weight(1f))
            Text("Canvas", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("canvas_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = EmeraldAccent)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Zoom", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = zoom,
                onValueChange = onZoomChange,
                valueRange = 0.25f..6.0f,
                modifier = Modifier.weight(1f)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("canvas_fit_button")
                    .clickable { onZoomChange(1f) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.FitScreen, contentDescription = "Fit", modifier = Modifier.size(18.dp))
                Text("Fit", style = MaterialTheme.typography.labelSmall)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioOption.entries.filter { it != AspectRatioOption.FREE }.forEach { opt ->
                val selected = opt == aspectRatio
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            1.dp,
                            if (selected) EmeraldAccent else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("canvas_ratio_${opt.name.lowercase()}")
                        .clickable { onAspectRatioChange(opt) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        Icons.Default.AspectRatio,
                        contentDescription = null,
                        tint = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        opt.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
