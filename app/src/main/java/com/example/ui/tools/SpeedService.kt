package com.example.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SpeedParams
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SkyBlueAction
import java.util.Locale
import kotlin.math.roundToInt

/**
 * SpeedService.kt (Page 24)
 * KeepPitch toggle + Uniform Speed slider (0.5x - 5x) OR reusable KeyframeCubicGraphPanel!
 */
@Composable
fun SpeedServicePanel(
    speed: SpeedParams,
    onUpdate: (SpeedParams) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = SkyBlueAction)
            Text("  Speed Mode", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.testTag("speed_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("KeepPitch", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(
                checked = speed.keepPitch,
                onCheckedChange = { onUpdate(speed.copy(keepPitch = it)) },
                modifier = Modifier.testTag("speed_keep_pitch_switch")
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onUpdate(speed.copy(useGraph = false)) }
            ) {
                RadioButton(selected = !speed.useGraph, onClick = { onUpdate(speed.copy(useGraph = false)) })
                Text("Speed", style = MaterialTheme.typography.bodyLarge)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("speed_mode_graph")
                    .clickable { onUpdate(speed.copy(useGraph = true)) }
            ) {
                RadioButton(selected = speed.useGraph, onClick = { onUpdate(speed.copy(useGraph = true)) })
                Text("Or Graph", style = MaterialTheme.typography.bodyLarge)
            }
        }

        if (!speed.useGraph) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Speed", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = speed.speedMultiplier,
                    onValueChange = { onUpdate(speed.copy(speedMultiplier = it)) },
                    valueRange = 0.25f..5f,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    String.format(Locale.US, "%.2fx (%d%%)", speed.speedMultiplier, (speed.speedMultiplier * 100).roundToInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyBlueAction
                )
            }
        } else {
            // Reuses the exact same KeyframeCubicGraphPanel module!
            KeyframeCubicGraphPanel(
                curve = speed.speedCurve,
                title = "Speed Curve",
                onCurveChange = { onUpdate(speed.copy(speedCurve = it)) }
            )
        }
    }
}
