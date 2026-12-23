package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExportFormat
import com.example.data.LocalAppStrings
import com.example.editor.CollageAspectRatio
import com.example.editor.CollageExportResolution
import com.example.ui.theme.AmberGoldOnPrimary
import com.example.ui.theme.EditorAccentGold

@Composable
fun CollageSaveDialog(
    aspectRatio: CollageAspectRatio,
    selectedResolution: CollageExportResolution,
    selectedFormat: ExportFormat,
    onSelectResolution: (CollageExportResolution) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onDismiss: () -> Unit,
    onConfirmSave: () -> Unit,
) {
    val s = LocalAppStrings.current
    val (selW, selH) = selectedResolution.computeDimensions(aspectRatio)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1F1E1C),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoSizeSelectLarge,
                    contentDescription = null,
                    tint = EditorAccentGold,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = s.collageSaveDialogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${aspectRatio.label} • ${selW}×${selH} px",
                        style = MaterialTheme.typography.bodySmall,
                        color = EditorAccentGold,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = s.collageResolutionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                )

                CollageExportResolution.entries.forEach { res ->
                    val isSelected = res == selectedResolution
                    val (w, h) = res.computeDimensions(aspectRatio)
                    val detail = if (s.isIndonesian) res.detailId else res.detailEn
                    val approxMp = (w.toLong() * h.toLong()) / 1_000_000.0
                    val mpBadge = if (res == CollageExportResolution.HD_720P) {
                        "~0.9 MP"
                    } else {
                        String.format("%.1f MP", approxMp)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            EditorAccentGold.copy(alpha = 0.16f)
                        } else {
                            Color.White.copy(alpha = 0.06f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.12f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectResolution(res) }
                            .testTag("collage_res_${res.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isSelected) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = res.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) EditorAccentGold else Color.White,
                                    )
                                    Surface(
                                        color = if (isSelected) {
                                            EditorAccentGold.copy(alpha = 0.25f)
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = mpBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.78f),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${w}×${h} px • $detail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = s.collageFormatLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExportFormat.entries.forEach { fmt ->
                        val selected = fmt == selectedFormat
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFormat(fmt) },
                            label = {
                                Text(
                                    text = if (fmt == ExportFormat.JPEG) "JPEG" else "PNG",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorAccentGold,
                                selectedLabelColor = AmberGoldOnPrimary,
                                labelColor = Color.White.copy(alpha = 0.82f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_format_${fmt.extension}"),
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("collage_save_cancel_button"),
            ) {
                Text(s.cancel, color = Color.White.copy(alpha = 0.78f))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorAccentGold,
                    contentColor = AmberGoldOnPrimary,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("collage_save_confirm_button"),
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
    )
}
