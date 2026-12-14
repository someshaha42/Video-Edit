package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.TextAlignOption
import com.example.model.TextCaseOption
import com.example.model.TextLayerConfig
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * AfterTextInputService.kt (Page 13)
 * Vector Text + Color Emoji editor: Keyboard input, Italic, Underline, FontService trigger,
 * Case (AA/Aa/aa), Alignment, Font Size, Line Spacing, Letter Spacing.
 */
@Composable
fun AfterTextInputServicePanel(
    config: TextLayerConfig,
    onUpdate: (TextLayerConfig) -> Unit,
    onOpenFontService: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = config.text,
                onValueChange = { onUpdate(config.copy(text = it)) },
                label = { Text("Vector Text & Emoji") },
                maxLines = 2,
                modifier = Modifier
                    .weight(1f)
                    .testTag("text_input_field")
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("text_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        // Toolbar: Keyboard, I, U, Font
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Keyboard, contentDescription = "Keyboard")
            IconButton(onClick = { onUpdate(config.copy(isItalic = !config.isItalic)) }) {
                Icon(
                    Icons.Default.FormatItalic,
                    contentDescription = "Italic",
                    tint = if (config.isItalic) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = { onUpdate(config.copy(isUnderline = !config.isUnderline)) }) {
                Icon(
                    Icons.Default.FormatUnderlined,
                    contentDescription = "Underline",
                    tint = if (config.isUnderline) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(EmeraldAccent.copy(alpha = 0.16f))
                    .testTag("text_open_font_service")
                    .clickable(onClick = onOpenFontService)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.FontDownload, contentDescription = "Font", tint = EmeraldAccent)
                Text("Font", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
            }
        }

        // Case (AA / Aa / aa) & Alignment row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    TextCaseOption.UPPER to "AA",
                    TextCaseOption.TITLE to "Aa",
                    TextCaseOption.LOWER to "aa"
                ).forEach { (cs, lbl) ->
                    val sel = config.textCase == cs
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) EmeraldAccent else Color.Transparent)
                            .clickable { onUpdate(config.copy(textCase = cs)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelLarge, color = if (sel) Color.Black else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { onUpdate(config.copy(align = TextAlignOption.LEFT)) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.FormatAlignLeft,
                        contentDescription = "Align Left",
                        tint = if (config.align == TextAlignOption.LEFT) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { onUpdate(config.copy(align = TextAlignOption.CENTER)) }) {
                    Icon(
                        Icons.Default.FormatAlignCenter,
                        contentDescription = "Align Center",
                        tint = if (config.align == TextAlignOption.CENTER) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { onUpdate(config.copy(align = TextAlignOption.RIGHT)) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.FormatAlignRight,
                        contentDescription = "Align Right",
                        tint = if (config.align == TextAlignOption.RIGHT) EmeraldAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Size, Line Spacing, Letter Spacing sliders
        TextSliderRow("Size (TT)", "${config.fontSizeSp.roundToInt()}", config.fontSizeSp, 12f..120f) {
            onUpdate(config.copy(fontSizeSp = it))
        }
        TextSliderRow("Line Spacing", String.format("%.2f", config.lineSpacing), config.lineSpacing, 0.7f..2.5f) {
            onUpdate(config.copy(lineSpacing = it))
        }
        TextSliderRow("Letter Spacing", "${config.letterSpacing.roundToInt()}", config.letterSpacing, -4f..16f) {
            onUpdate(config.copy(letterSpacing = it))
        }
    }
}

@Composable
private fun TextSliderRow(
    label: String,
    valStr: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.28f))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(0.58f))
        Text(valStr, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.14f))
    }
}
