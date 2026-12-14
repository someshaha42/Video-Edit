package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TextAlignOption
import com.example.model.TextCaseOption
import com.example.model.TextLayerConfig
import com.example.ui.theme.EmeraldAccent
import kotlin.math.roundToInt

/**
 * AfterTextInputService.kt (Page 13)
 * Vector Text + Color Emoji editor: Keyboard focus trigger, Italic, Underline, FontService trigger,
 * Case (AA/Aa/aa + PLUS badge), Alignment pill, Font Size (TT), Line Spacing, Letter Spacing.
 */
@Composable
fun AfterTextInputServicePanel(
    config: TextLayerConfig,
    onUpdate: (TextLayerConfig) -> Unit,
    onOpenFontService: () -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1D1F24))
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
                    .focusRequester(focusRequester)
                    .testTag("text_input_field")
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("text_done_button")) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = EmeraldAccent)
            }
        }

        // Toolbar: [Keyboard] | I | U | [Aa Font ◢]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2B2E36))
                    .testTag("text_keyboard_focus_button")
                    .clickable {
                        focusRequester.requestFocus()
                        keyboard?.show()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Keyboard, contentDescription = "Show Keyboard", tint = Color.White, modifier = Modifier.size(24.dp))
            }

            IconButton(onClick = { onUpdate(config.copy(isItalic = !config.isItalic)) }) {
                Icon(
                    Icons.Default.FormatItalic,
                    contentDescription = "Italic",
                    tint = if (config.isItalic) EmeraldAccent else Color.White
                )
            }

            IconButton(onClick = { onUpdate(config.copy(isUnderline = !config.isUnderline)) }) {
                Icon(
                    Icons.Default.FormatUnderlined,
                    contentDescription = "Underline",
                    tint = if (config.isUnderline) EmeraldAccent else Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2B2E36))
                    .testTag("text_open_font_service")
                    .clickable(onClick = onOpenFontService)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text("Aᵃ", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Medium)
                Text("Font", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White.copy(alpha = 0.85f))
            }
        }

        // Case (AA / Aa / aa + PLUS) & Alignment Pill Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    TextCaseOption.UPPER to "AA",
                    TextCaseOption.TITLE to "Aa",
                    TextCaseOption.LOWER to "aa"
                ).forEach { (cs, lbl) ->
                    val sel = config.textCase == cs
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Color(0xFF343842) else Color.Transparent)
                            .clickable { onUpdate(config.copy(textCase = cs)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (cs == TextCaseOption.LOWER) {
                                Text(
                                    "PLUS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFD946EF))
                                        .padding(horizontal = 4.dp, vertical = 0.dp)
                                )
                            }
                            Text(lbl, style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    TextAlignOption.LEFT to Icons.AutoMirrored.Filled.FormatAlignLeft,
                    TextAlignOption.CENTER to Icons.Default.FormatAlignCenter,
                    TextAlignOption.RIGHT to Icons.AutoMirrored.Filled.FormatAlignRight
                ).forEach { (al, ic) ->
                    val sel = config.align == al
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Color(0xFF343842) else Color.Transparent)
                            .clickable { onUpdate(config.copy(align = al)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(ic, contentDescription = al.name, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Size (TT), Line Spacing, Letter Spacing sliders matching Page 13 icons
        TextSliderRow(Icons.Default.FormatSize, "Size", "${config.fontSizeSp.roundToInt()}", config.fontSizeSp, 12f..120f) {
            onUpdate(config.copy(fontSizeSp = it))
        }
        TextSliderRow(Icons.AutoMirrored.Filled.FormatListBulleted, "Line", "${((config.lineSpacing - 1.0f) * 100f).roundToInt()}", config.lineSpacing, 0.7f..2.5f) {
            onUpdate(config.copy(lineSpacing = it))
        }
        TextSliderRow(Icons.Default.SwapHoriz, "Spacing", "${config.letterSpacing.roundToInt()}", config.letterSpacing, -4f..16f) {
            onUpdate(config.copy(letterSpacing = it))
        }
    }
}

@Composable
private fun TextSliderRow(
    icon: ImageVector,
    desc: String,
    valStr: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(20.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF424754)),
            modifier = Modifier.weight(1f)
        )
        Text(valStr, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
    }
}
