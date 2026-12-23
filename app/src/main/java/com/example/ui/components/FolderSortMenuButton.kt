package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FolderSortField
import com.example.data.LocalAppStrings

/**
 * Reusable Material 3 dropdown menu button for choosing the global folder sort order
 * (File name, Last edited, Date taken) and sort direction (Ascending / Descending).
 * Changes apply immediately and persist across all folder views.
 */
@Composable
fun FolderSortMenuButton(
    currentField: FolderSortField,
    ascending: Boolean,
    tint: Color,
    onSelectField: (FolderSortField) -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "folder_sort_menu_button",
) {
    val s = LocalAppStrings.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = s.sortFoldersTitle,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Text(
                text = s.sortFoldersTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            FolderSortField.entries.forEach { field ->
                val selected = field == currentField
                val label = if (s.isIndonesian) field.labelId else field.labelEn
                val leadingIcon = when (field) {
                    FolderSortField.DATE_TAKEN -> Icons.Filled.CalendarToday
                    FolderSortField.DATE_MODIFIED -> Icons.Filled.EditCalendar
                    FolderSortField.NAME -> Icons.Filled.SortByAlpha
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelectField(field)
                    },
                    modifier = Modifier.testTag("folder_sort_option_${field.name.lowercase()}"),
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            val directionLabel = when (currentField) {
                FolderSortField.NAME -> if (ascending) s.sortAscendingAlpha else s.sortDescendingAlpha
                else -> if (ascending) s.sortOldestFirst else s.sortNewestFirst
            }
            DropdownMenuItem(
                text = { Text(directionLabel) },
                leadingIcon = {
                    Icon(
                        imageVector = if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    expanded = false
                    onToggleDirection()
                },
                modifier = Modifier.testTag("folder_sort_direction_toggle"),
            )
        }
    }
}
