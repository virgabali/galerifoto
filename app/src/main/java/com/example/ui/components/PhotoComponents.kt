package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AlbumFolder
import com.example.data.LanguageMode
import com.example.data.LocalAppStrings
import com.example.data.MediaStoreRepository
import com.example.data.PhotoExifMetadata
import com.example.data.PhotoItem
import com.example.data.ThemeMode
import com.example.util.CapabilityStatus
import com.example.data.JpegQuality
import com.example.util.DeviceCapabilities
import com.example.util.DeviceCapabilityReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.theme.AnimeInkBlack
import com.example.ui.theme.AnimeSakuraPink
import com.example.ui.theme.AnimeSkyCyan
import com.example.ui.theme.AnimeSunnyYellow
import com.example.ui.theme.LocalThemeStyle
import com.example.ui.theme.RawBadgeGold
import kotlin.math.max
import kotlin.math.min

fun Modifier.photoDragSelect(
    gridState: LazyGridState,
    orderedPhotoIds: List<Long>,
    sweepModeActive: Boolean,
    onSelectIds: (Collection<Long>) -> Unit,
): Modifier = composed {
    val latestIds by rememberUpdatedState(orderedPhotoIds)
    val latestOnSelect by rememberUpdatedState(onSelectIds)
    val latestSweep by rememberUpdatedState(sweepModeActive)

    fun hitPhotoIndex(pos: Offset): Int? {
        val visible = gridState.layoutInfo.visibleItemsInfo
        val hit = visible.firstOrNull { info ->
            val key = info.key
            key is Long &&
                pos.x >= info.offset.x &&
                pos.x <= info.offset.x + info.size.width &&
                pos.y >= info.offset.y &&
                pos.y <= info.offset.y + info.size.height
        } ?: return null
        val id = hit.key as? Long ?: return null
        return latestIds.indexOf(id).takeIf { it >= 0 }
    }

    var anchorIdx by remember { mutableStateOf<Int?>(null) }

    this.pointerInput(latestSweep) {
        if (latestSweep) {
            detectDragGestures(
                onDragStart = { start ->
                    val idx = hitPhotoIndex(start)
                    anchorIdx = idx
                    if (idx != null) {
                        latestOnSelect(listOf(latestIds[idx]))
                    }
                },
                onDrag = { change, _ ->
                    change.consume()
                    val curIdx = hitPhotoIndex(change.position) ?: return@detectDragGestures
                    val startIdx = anchorIdx ?: curIdx.also { anchorIdx = it }
                    val lo = min(startIdx, curIdx)
                    val hi = max(startIdx, curIdx)
                    if (lo in latestIds.indices && hi in latestIds.indices) {
                        latestOnSelect(latestIds.subList(lo, hi + 1))
                    }
                },
                onDragEnd = { anchorIdx = null },
                onDragCancel = { anchorIdx = null },
            )
        } else {
            detectDragGesturesAfterLongPress(
                onDragStart = { start ->
                    val idx = hitPhotoIndex(start)
                    anchorIdx = idx
                    if (idx != null) {
                        latestOnSelect(listOf(latestIds[idx]))
                    }
                },
                onDrag = { change, _ ->
                    change.consume()
                    val curIdx = hitPhotoIndex(change.position) ?: return@detectDragGesturesAfterLongPress
                    val startIdx = anchorIdx ?: curIdx.also { anchorIdx = it }
                    val lo = min(startIdx, curIdx)
                    val hi = max(startIdx, curIdx)
                    if (lo in latestIds.indices && hi in latestIds.indices) {
                        latestOnSelect(latestIds.subList(lo, hi + 1))
                    }
                },
                onDragEnd = { anchorIdx = null },
                onDragCancel = { anchorIdx = null },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGridCell(
    photo: PhotoItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val themeStyle = LocalThemeStyle.current
    val cellCorner = themeStyle.photoCellCornerDp
    val selectedCorner = if (cellCorner >= 14.dp) cellCorner + 2.dp else cellCorner + 4.dp
    val imagePadding by animateDpAsState(
        targetValue = if (isSelected) 6.dp else 0.dp,
        animationSpec = spring(),
        label = "cell_padding",
    )
    val cellShape = RoundedCornerShape(cellCorner)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(cellShape)
            .background(
                if (isSelected && themeStyle.isCartoonAnime) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            )
            .then(
                if (themeStyle.photoBorderWidthDp > 0.dp) {
                    Modifier.border(
                        width = themeStyle.photoBorderWidthDp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else themeStyle.cardOutlineColor,
                        shape = cellShape,
                    )
                } else if (themeStyle.themeMode == ThemeMode.IOS) {
                    Modifier.border(
                        width = 0.5.dp,
                        color = themeStyle.cardOutlineColor.copy(alpha = 0.55f),
                        shape = cellShape,
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("photo_cell_${photo.id}"),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(photo)
                .size(360)
                .build(),
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(imagePadding)
                .clip(RoundedCornerShape(if (isSelected) selectedCorner else cellCorner)),
        )

        if (photo.isRaw) {
            RawBadgePill(
                label = photo.rawExtension ?: "RAW",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
        }

        if (photo.isVideo) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    if (photo.durationMs > 0) {
                        val sec = (photo.durationMs / 1000) % 60
                        val min = (photo.durationMs / 1000) / 60
                        Text(
                            text = String.format("%d:%02d", min, sec),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }


        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else Color.Black.copy(alpha = 0.45f)
                    )
                    .border(
                        width = if (themeStyle.isCartoonAnime) 2.dp else 1.5.dp,
                        color = if (themeStyle.isCartoonAnime) themeStyle.cardOutlineColor else Color.White,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RawBadgePill(
    label: String,
    modifier: Modifier = Modifier,
) {
    val themeStyle = LocalThemeStyle.current
    val pillShape = RoundedCornerShape(if (themeStyle.themeMode == ThemeMode.IOS) 999.dp else 6.dp)
    Surface(
        modifier = modifier.then(
            if (themeStyle.isCartoonAnime) {
                Modifier.border(1.5.dp, AnimeInkBlack, pillShape)
            } else {
                Modifier
            }
        ),
        shape = pillShape,
        color = if (themeStyle.isCartoonAnime) AnimeSunnyYellow else Color(0xCC1E1E1E),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (themeStyle.isCartoonAnime) FontWeight.Bold else FontWeight.Medium,
            color = if (themeStyle.isCartoonAnime) AnimeInkBlack else RawBadgeGold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    sweepModeActive: Boolean,
    onToggleSweepMode: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onCreateCollage: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_selection_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = s.cancel,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = s.selectedCount(selectedCount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("copy_selected_photos_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = s.copyFolder,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onMove,
                    modifier = Modifier.testTag("move_selected_photos_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DriveFileMove,
                        contentDescription = s.moveFolder,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_selected_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = s.share,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_selected_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = allSelected,
                    onClick = onToggleSelectAll,
                    label = { Text(if (allSelected) s.deselectAll else s.selectAll) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (allSelected) Icons.Filled.Deselect else Icons.Filled.SelectAll,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("select_all_toggle_button"),
                )
                FilterChip(
                    selected = sweepModeActive,
                    onClick = onToggleSweepMode,
                    label = {
                        Text(if (sweepModeActive) "${s.sweepSelectMode}: ON" else s.sweepSelectMode)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Gesture,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_sweep_select_button"),
                )
                if (selectedCount in 2..9) {
                    AssistChip(
                        onClick = onCreateCollage,
                        label = { Text(s.createCollage) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.DashboardCustomize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("collage_selected_button"),
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoCopyOrMoveDialog(
    photoCount: Int,
    isMove: Boolean,
    existingAlbums: List<AlbumFolder>,
    excludedBucketIds: Set<Long> = emptySet(),
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val existingChoices = remember(existingAlbums, excludedBucketIds) {
        existingAlbums.filter { it.bucketId !in excludedBucketIds }.take(12)
    }
    var targetInput by remember(isMove, existingChoices) {
        mutableStateOf(existingChoices.firstOrNull()?.name ?: if (isMove) "" else "Photo_Copy")
    }
    val safeTarget = MediaStoreRepository.sanitizeFolderName(targetInput)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isMove) s.movePhotosTitle(photoCount) else s.copyPhotosTitle(photoCount)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { targetInput = it },
                    singleLine = true,
                    label = { Text(s.targetFolderLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_move_photo_target_input"),
                )
                if (safeTarget.isNotBlank()) {
                    Text(
                        text = "Pictures/$safeTarget",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (existingChoices.isNotEmpty()) {
                    Text(
                        text = s.orChooseExistingFolder,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        existingChoices.forEach { destAlbum ->
                            AssistChip(
                                onClick = { targetInput = destAlbum.name },
                                label = { Text(destAlbum.name) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = safeTarget.isNotBlank(),
                onClick = { onConfirm(safeTarget) },
                modifier = Modifier.testTag("confirm_copy_move_photo_button"),
            ) {
                Text(if (isMove) s.moveFolder else s.copyFolder)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentMode: ThemeMode,
    currentLanguage: LanguageMode,
    currentJpegQuality: Int,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectLanguage: (LanguageMode) -> Unit,
    onSelectJpegQuality: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = s.themeAndLanguageTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = s.themeSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val themeStyle = LocalThemeStyle.current
            ThemeMode.entries.forEach { mode ->
                val icon = when (mode) {
                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                    ThemeMode.DARK -> Icons.Filled.DarkMode
                    ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                    ThemeMode.ANDROID_17 -> Icons.Filled.Android
                    ThemeMode.IOS -> Icons.Filled.PhoneIphone
                    ThemeMode.ANIME_2D -> Icons.Filled.AutoAwesome
                }
                val swatchTriple = when (mode) {
                    ThemeMode.LIGHT -> Triple(Color(0xFF233B52), Color(0xFFF6ECD5), Color(0xFFF2B84B))
                    ThemeMode.DARK -> Triple(Color(0xFF1A2B3C), Color(0xFF111D29), Color(0xFFF7C96A))
                    ThemeMode.SYSTEM -> Triple(Color(0xFF233B52), Color(0xFFF2B84B), Color(0xFFD63535))
                    ThemeMode.ANDROID_17 -> Triple(Color(0xFF00875A), Color(0xFF4C5BFF), Color(0xFFB9F6DC))
                    ThemeMode.IOS -> Triple(Color(0xFF007AFF), Color(0xFF30B0C7), Color(0xFFF2F2F7))
                    ThemeMode.ANIME_2D -> Triple(AnimeSakuraPink, AnimeSkyCyan, AnimeSunnyYellow)
                }
                val selected = mode == currentMode
                val itemShape = RoundedCornerShape(
                    when {
                        mode == ThemeMode.IOS -> 22.dp
                        themeStyle.isCartoonAnime -> 16.dp
                        else -> 14.dp
                    }
                )
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = itemShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (themeStyle.isCartoonAnime) {
                                Modifier.border(
                                    width = if (selected) 2.5.dp else 2.dp,
                                    color = themeStyle.cardOutlineColor,
                                    shape = itemShape,
                                )
                            } else if (themeStyle.cardBorderWidthDp > 0.dp) {
                                Modifier.border(
                                    width = themeStyle.cardBorderWidthDp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else themeStyle.cardOutlineColor,
                                    shape = itemShape,
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag("theme_option_${mode.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                swatchTriple.first
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (s.isIndonesian) mode.labelId else mode.labelEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected || themeStyle.isCartoonAnime) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        listOf(swatchTriple.first, swatchTriple.second, swatchTriple.third).forEachIndexed { idx, col ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (mode == ThemeMode.ANIME_2D) 1.5.dp else 0.75.dp,
                                        color = if (mode == ThemeMode.ANIME_2D) AnimeInkBlack else Color.Black.copy(alpha = 0.22f),
                                        shape = CircleShape,
                                    )
                            )
                            if (idx < 2) Spacer(modifier = Modifier.width(4.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        RadioButton(selected = selected, onClick = null)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = s.languageSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            LanguageMode.entries.forEach { lang ->
                val selected = lang == currentLanguage
                Surface(
                    onClick = { onSelectLanguage(lang) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lang_option_${lang.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        RadioButton(selected = selected, onClick = null)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.HighQuality,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.jpegQualitySectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = s.jpegQualitySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JpegQuality.entries.forEach { q ->
                    val selected = q.percent == currentJpegQuality
                    Surface(
                        onClick = { onSelectJpegQuality(q.percent) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(12.dp),
                            )
                            .testTag("jpeg_quality_${q.percent}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${q.percent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            val activeJpegDetail = JpegQuality.fromPercent(currentJpegQuality)
            Text(
                text = if (s.isIndonesian) activeJpegDetail.detailId else activeJpegDetail.detailEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 2.dp),
            )

            val ctx = LocalContext.current

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val lifecycleOwner = LocalLifecycleOwner.current
                var canManageMedia by remember { mutableStateOf(MediaStore.canManageMedia(ctx)) }
                DisposableEffect(lifecycleOwner, ctx) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            canManageMedia = MediaStore.canManageMedia(ctx)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (canManageMedia) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (themeStyle.isCartoonAnime) 2.dp else 1.dp,
                            color = if (themeStyle.isCartoonAnime) {
                                themeStyle.cardOutlineColor
                            } else if (canManageMedia) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            },
                            shape = RoundedCornerShape(16.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (canManageMedia) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.DeleteOutline
                                },
                                contentDescription = null,
                                tint = if (canManageMedia) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.directDeleteSectionTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.directDeleteSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (canManageMedia) {
                                    Color(0xFF1B8A5A).copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ) {
                                Text(
                                    text = if (canManageMedia) s.directDeleteActive else s.directDeleteInactive,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canManageMedia) {
                                        Color(0xFF1B8A5A)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val pkgUri = Uri.parse("package:${ctx.packageName}")
                                    val launched = runCatching {
                                        ctx.startActivity(
                                            Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, pkgUri)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.isSuccess || runCatching {
                                        ctx.startActivity(
                                            Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("manage_media_settings_button"),
                            ) {
                                Text(
                                    text = if (canManageMedia) {
                                        s.directDeleteManageButton
                                    } else {
                                        s.directDeleteEnableButton
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(4.dp))

            var refreshTick by remember { mutableIntStateOf(0) }
            var report by remember { mutableStateOf<DeviceCapabilityReport?>(null) }
            var isChecking by remember { mutableStateOf(true) }

            LaunchedEffect(refreshTick) {
                isChecking = true
                report = withContext(Dispatchers.Default) {
                    DeviceCapabilities.inspect(ctx, forceRefresh = refreshTick > 0)
                }
                isChecking = false
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.compatibilitySectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = s.compatibilitySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { refreshTick++ },
                    enabled = !isChecking,
                    modifier = Modifier.testTag("settings_recheck_capabilities"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = s.compatibilityRecheck,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.compatibilityRecheck)
                }
            }

            if (isChecking && report == null) {
                Text(
                    text = s.compatibilityChecking,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            report?.let { rep ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = rep.deviceSummary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${rep.androidSummary} • ${rep.ramSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "GPU: ${rep.gpuSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                rep.features.forEach { feat ->
                    val statusColor = when (feat.status) {
                        CapabilityStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                        CapabilityStatus.LIMITED -> MaterialTheme.colorScheme.tertiary
                        CapabilityStatus.UNSUPPORTED -> MaterialTheme.colorScheme.error
                    }
                    val statusLabel = when (feat.status) {
                        CapabilityStatus.ACTIVE -> s.compatibilityActive
                        CapabilityStatus.LIMITED -> s.compatibilityLimited
                        CapabilityStatus.UNSUPPORTED -> s.compatibilityUnsupported
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .testTag("cap_item_${feat.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (s.isIndonesian) feat.titleId else feat.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = statusColor.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "$statusLabel • ${feat.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (s.isIndonesian) feat.detailId else feat.detailEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoInfoSheet(
    photo: PhotoItem,
    metadata: PhotoExifMetadata?,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.photoDetailsTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = photo.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (photo.isRaw) {
                    RawBadgePill(label = photo.rawExtension ?: "RAW")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (metadata != null) {
                SectionHeader(s.fileSection)
                InfoRow(
                    icon = Icons.Filled.PhotoSizeSelectLarge,
                    title = "${s.resolutionLabel}: ${metadata.dimensions}",
                    subtitle = buildString {
                        append("${metadata.formatBadge} (${metadata.mimeType})")
                        if (metadata.aspectRatio != null) append(" • ${metadata.aspectRatio}")
                        append("\n${s.sizeLabel}: ${metadata.fileSizeFormatted} (${metadata.exactBytes})")
                    },
                )
                InfoRow(
                    icon = Icons.Filled.FolderOpen,
                    title = "${s.folderPathLabel}: ${metadata.pathLabel}",
                    subtitle = "${s.dateTakenLabel}: ${metadata.dateFormatted}\n${s.dateModifiedLabel}: ${metadata.dateModifiedFormatted}",
                )

                val hasCamera = metadata.cameraModel != null || metadata.lensModel != null || metadata.focalLength != null
                val hasExposure = metadata.aperture != null || metadata.shutterSpeed != null ||
                    metadata.iso != null || metadata.exposureBias != null ||
                    metadata.whiteBalance != null || metadata.flashStatus != null ||
                    metadata.meteringMode != null || metadata.colorSpace != null

                if (hasCamera) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SectionHeader(s.cameraSection)
                    val title = metadata.cameraModel ?: s.cameraLabel
                    val sub = listOfNotNull(
                        metadata.lensModel?.let { "${s.lensLabel}: $it" },
                        metadata.focalLength?.let { "${s.focalLengthLabel}: $it" },
                    ).joinToString("\n").ifBlank { metadata.formatBadge }
                    InfoRow(
                        icon = Icons.Filled.CameraAlt,
                        title = title,
                        subtitle = sub,
                    )
                }

                if (hasExposure) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SectionHeader(s.exposureSection)
                    val line1 = listOfNotNull(
                        metadata.aperture,
                        metadata.shutterSpeed,
                        metadata.iso,
                        metadata.exposureBias,
                    ).joinToString("  •  ").ifBlank { s.exposureSection }
                    val line2 = listOfNotNull(
                        metadata.whiteBalance,
                        metadata.flashStatus,
                        metadata.meteringMode,
                        metadata.colorSpace,
                    ).joinToString("  •  ")
                    InfoRow(
                        icon = Icons.Filled.ShutterSpeed,
                        title = line1,
                        subtitle = line2.ifBlank { metadata.formatBadge },
                    )
                }

                if (metadata.gpsCoordinates != null || metadata.altitude != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SectionHeader(s.locationSection)
                    InfoRow(
                        icon = Icons.Filled.LocationOn,
                        title = metadata.gpsCoordinates ?: s.coordinatesLabel,
                        subtitle = metadata.altitude?.let { "${s.altitudeLabel}: $it" } ?: "EXIF GPS",
                    )
                }

                if (photo.isRaw) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RawOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = s.rawNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = s.readingDetails,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
