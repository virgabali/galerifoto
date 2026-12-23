package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.LocalAppStrings
import com.example.data.PhotoItem
import com.example.ui.theme.LocalThemeStyle
import java.util.Locale

data class DeleteConfirmationRequest(
    val photos: List<PhotoItem>,
    val albumNames: List<String> = emptyList(),
    val isAlbumDelete: Boolean = false,
    val isDeleting: Boolean = false,
) {
    val totalBytes: Long
        get() = photos.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    val itemCount: Int
        get() = photos.size
}

/**
 * Single-layer in-app modal overlay (avoids a separate Android Dialog Window,
 * offset duplicate shadow rectangles, and window-level overlap/flicker).
 */
@Composable
fun DeleteConfirmationDialog(
    request: DeleteConfirmationRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val themeStyle = LocalThemeStyle.current

    BackHandler(enabled = true) {
        if (!request.isDeleting) onDismiss()
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val cardScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "delete_dialog_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "delete_dialog_alpha",
    )

    val cornerDp = if (themeStyle.isCartoonAnime) 22.dp else 26.dp
    val cardShape = RoundedCornerShape(cornerDp)
    val borderStroke = when {
        themeStyle.isCartoonAnime -> BorderStroke(2.dp, themeStyle.cardOutlineColor)
        themeStyle.isDark -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
    }

    val title = when {
        request.isAlbumDelete -> s.deleteAlbumTitle(request.albumNames.size.coerceAtLeast(1))
        request.itemCount == 1 -> {
            if (request.photos.first().isVideo) {
                if (s.isIndonesian) "Hapus video ini?" else "Delete this video?"
            } else {
                if (s.isIndonesian) "Hapus foto ini?" else "Delete this photo?"
            }
        }
        else -> if (s.isIndonesian) "Hapus ${request.itemCount} item?" else "Delete ${request.itemCount} items?"
    }

    val subtitle = when {
        request.isAlbumDelete -> {
            if (s.isIndonesian) {
                "${request.itemCount} media di dalam ${request.albumNames.size.coerceAtLeast(1)} album terpilih akan dihapus dari perangkat."
            } else {
                "${request.itemCount} item(s) inside ${request.albumNames.size.coerceAtLeast(1)} selected album(s) will be removed from device storage."
            }
        }
        else -> {
            if (s.isIndonesian) {
                "Item yang dihapus akan dikeluarkan dari perangkat dan tidak dapat dipulihkan dari aplikasi."
            } else {
                "Deleted items will be removed from your device and cannot be recovered in this app."
            }
        }
    }

    val sizeLabel = remember(request.totalBytes) { formatDeleteBytes(request.totalBytes) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * contentAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!request.isDeleting) onDismiss() },
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = cardShape,
            color = cs.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = if (themeStyle.isCartoonAnime) 0.dp else 12.dp,
            border = borderStroke,
            modifier = Modifier
                .widthIn(min = 280.dp, max = 380.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = contentAlpha
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag("delete_confirm_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Danger Hero Icon Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(cs.error.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (request.isAlbumDelete) {
                            Icons.Rounded.FolderDelete
                        } else {
                            Icons.Rounded.DeleteOutline
                        },
                        contentDescription = null,
                        tint = cs.error,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Subtle inline preview strip (no heavy nested border box)
                if (request.photos.isNotEmpty()) {
                    if (request.itemCount == 1 && !request.isAlbumDelete) {
                        SingleItemPreviewRow(
                            photo = request.photos.first(),
                            sizeLabel = sizeLabel,
                        )
                    } else {
                        MultiItemPreviewStrip(
                            photos = request.photos,
                            albumNames = request.albumNames,
                            isAlbumDelete = request.isAlbumDelete,
                            sizeLabel = sizeLabel,
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                } else if (request.albumNames.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceContainerHigh.copy(alpha = 0.65f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = request.albumNames.joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Ergonomic dual-button footer (50.dp height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !request.isDeleting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = cs.onSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("cancel_delete_button"),
                    ) {
                        Text(
                            text = s.cancel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Button(
                        onClick = onConfirm,
                        enabled = !request.isDeleting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.error,
                            contentColor = cs.onError,
                            disabledContainerColor = cs.error.copy(alpha = 0.65f),
                            disabledContentColor = cs.onError,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("confirm_delete_button"),
                    ) {
                        if (request.isDeleting) {
                            CircularProgressIndicator(
                                color = cs.onError,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.delete,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleItemPreviewRow(
    photo: PhotoItem,
    sizeLabel: String,
) {
    val cs = MaterialTheme.colorScheme
    val typeBadge = when {
        photo.isVideo -> "VIDEO"
        photo.isRaw -> photo.rawExtension?.uppercase(Locale.US)?.takeIf { it.isNotBlank() } ?: "RAW"
        photo.mimeType.contains("png", ignoreCase = true) -> "PNG"
        photo.mimeType.contains("webp", ignoreCase = true) -> "WEBP"
        else -> "JPG"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceContainerHigh.copy(alpha = 0.55f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(cs.surfaceContainer),
        ) {
            AsyncImage(
                model = photo,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (photo.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = photo.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (photo.isRaw) cs.primaryContainer else cs.secondaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = typeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (photo.isRaw) cs.onPrimaryContainer else cs.onSecondaryContainer,
                    )
                }
                if (sizeLabel.isNotBlank()) {
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (photo.bucketName.isNotBlank() && photo.bucketId != -1L) {
                    Text(
                        text = "• ${photo.bucketName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiItemPreviewStrip(
    photos: List<PhotoItem>,
    albumNames: List<String>,
    isAlbumDelete: Boolean,
    sizeLabel: String,
) {
    val s = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val previewItems = remember(photos) { photos.take(3) }
    val extraCount = (photos.size - previewItems.size).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceContainerHigh.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val stackWidth = when (previewItems.size) {
            1 -> 52.dp
            2 -> 84.dp
            else -> 116.dp
        }
        Box(
            modifier = Modifier
                .width(stackWidth)
                .height(52.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            previewItems.forEachIndexed { index, item ->
                val offsetX = (index * 30).dp
                val tilt = when {
                    previewItems.size == 1 -> 0f
                    index == 0 -> -5f
                    index == previewItems.lastIndex -> 5f
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .rotate(tilt)
                        .size(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .border(2.dp, cs.surfaceContainerLow, RoundedCornerShape(11.dp))
                        .background(cs.surfaceContainer),
                ) {
                    AsyncImage(
                        model = item,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (index == previewItems.lastIndex && extraCount > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.56f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+$extraCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        if (isAlbumDelete && albumNames.isNotEmpty()) {
            Text(
                text = albumNames.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val summaryText = buildString {
            if (isAlbumDelete && albumNames.isNotEmpty()) {
                append("${albumNames.size} album • ")
            }
            append(if (s.isIndonesian) "${photos.size} media" else "${photos.size} item(s)")
            if (sizeLabel.isNotBlank()) {
                append(" • $sizeLabel")
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(cs.error.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.error,
            )
        }
    }
}

private fun formatDeleteBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
