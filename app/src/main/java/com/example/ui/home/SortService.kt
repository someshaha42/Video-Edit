package com.example.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SortOption

/**
 * SortService.kt (Page 10)
 * Reusable sorting sheet shared across HomeScreen (Projects) and MusicImportService (Audio tracks).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortServiceSheet(
    selected: SortOption,
    onSelect: (SortOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = androidx.compose.ui.graphics.Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Sort by",
                style = MaterialTheme.typography.titleMedium,
                color = androidx.compose.ui.graphics.Color(0xFF6B7280),
                modifier = Modifier.padding(bottom = 12.dp)
            )
            SortOption.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sort_option_${option.name.lowercase()}")
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = androidx.compose.ui.graphics.Color(0xFF141824),
                        modifier = Modifier.weight(1f)
                    )
                    RadioButton(
                        selected = option == selected,
                        onClick = {
                            onSelect(option)
                            onDismiss()
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = androidx.compose.ui.graphics.Color(0xFF141824),
                            unselectedColor = androidx.compose.ui.graphics.Color(0xFF9CA3AF)
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
