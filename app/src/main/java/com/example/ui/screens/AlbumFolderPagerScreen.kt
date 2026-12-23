package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.material3.HorizontalDivider
import com.example.data.AlbumFolder
import com.example.data.FolderSortField
import com.example.data.LocalAppStrings
import com.example.data.PhotoItem
import com.example.data.ThemeMode
import com.example.ui.components.FolderSortMenuButton
import com.example.ui.components.PhotoCopyOrMoveDialog
import com.example.ui.components.PhotoGridCell
import com.example.ui.components.SelectionTopBar
import com.example.ui.components.photoDragSelect
import com.example.ui.theme.AnimeInkBlack
import com.example.ui.theme.AnimeSakuraPink
import com.example.ui.theme.AnimeSkyCyan
import com.example.ui.theme.AnimeSunnyYellow
import com.example.ui.theme.LocalThemeStyle
import com.example.ui.theme.SlateNavySecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumFolderPagerScreen(
    albums: List<AlbumFolder>,
    initialAlbumIndex: Int,
    gridColumns: Int,
    selectedIds: Set<Long>,
    onBack: () -> Unit,
    onOpenPhoto: (List<PhotoItem>, Int) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onAddSelection: (Collection<Long>) -> Unit,
    onToggleSelectAll: (List<Long>) -> Unit,
    onCreateCollage: () -> Unit,
    onCopySelectedPhotos: (String) -> Unit,
    onMoveSelectedPhotos: (String) -> Unit,
    onClearSelection: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    folderSortField: FolderSortField,
    folderSortAscending: Boolean,
    onSetFolderSortField: (FolderSortField) -> Unit,
    onToggleFolderSortDirection: () -> Unit,
    onAlbumPageChanged: (Int, Long) -> Unit = { _, _ -> },
) {
    val s = LocalAppStrings.current
    BackHandler(onBack = onBack)

    if (albums.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val safeInitial = initialAlbumIndex.coerceIn(0, albums.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { albums.size })
    val folderStripState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var sweepModeActive by remember { mutableStateOf(false) }
    var showPhotoCopyOrMoveMode by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(pagerState.currentPage, albums.size) {
        val safePage = pagerState.currentPage.coerceIn(0, albums.lastIndex)
        folderStripState.animateScrollToItem(safePage)
        onAlbumPageChanged(safePage, albums[safePage].bucketId)
    }

    val activeAlbum = albums.getOrElse(pagerState.currentPage) { albums.first() }
    val activeAlbumIds = remember(activeAlbum) { activeAlbum.photos.map { it.id } }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelectedInAlbum = activeAlbumIds.isNotEmpty() && activeAlbumIds.all { it in selectedIds }

    LaunchedEffect(isSelectionMode) {
        if (!isSelectionMode) sweepModeActive = false
    }

    val themeStyle = LocalThemeStyle.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeStyle.topBarContainerColor)
                    .statusBarsPadding()
            ) {
                if (isSelectionMode) {
                    SelectionTopBar(
                        selectedCount = selectedIds.size,
                        allSelected = allSelectedInAlbum,
                        sweepModeActive = sweepModeActive,
                        onToggleSweepMode = { sweepModeActive = !sweepModeActive },
                        onToggleSelectAll = { onToggleSelectAll(activeAlbumIds) },
                        onCreateCollage = onCreateCollage,
                        onCopy = { showPhotoCopyOrMoveMode = false },
                        onMove = { showPhotoCopyOrMoveMode = true },
                        onClear = onClearSelection,
                        onShare = onShareSelected,
                        onDelete = onDeleteSelected,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("album_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = themeStyle.topBarContentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAlbum.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = themeStyle.topBarContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = buildString {
                                append("${activeAlbum.photoCount} ${s.itemsLabel}")
                                if (activeAlbum.rawCount > 0) append(" • ${activeAlbum.rawCount} RAW")
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = themeStyle.topBarSubContentColor,
                            )
                        }
                        FolderSortMenuButton(
                            currentField = folderSortField,
                            ascending = folderSortAscending,
                            tint = themeStyle.topBarContentColor,
                            onSelectField = onSetFolderSortField,
                            onToggleDirection = onToggleFolderSortDirection,
                            testTag = "album_folder_sort_button",
                        )
                        if (albums.size > 1) {
                            val badgeShape = RoundedCornerShape(999.dp)
                            Surface(
                                shape = badgeShape,
                                color = if (themeStyle.useNavyTopBar) SlateNavySecondary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = if (themeStyle.isCartoonAnime) {
                                    Modifier.border(2.dp, themeStyle.cardOutlineColor, badgeShape)
                                } else Modifier,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Swipe,
                                        contentDescription = null,
                                        tint = if (themeStyle.useNavyTopBar) themeStyle.topBarAccentDotColor else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${pagerState.currentPage + 1}/${albums.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (themeStyle.useNavyTopBar) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(
                    state = folderStripState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = albums,
                        key = { _, folder -> folder.bucketId },
                    ) { index, folder ->
                        val selected = index == pagerState.currentPage
                        val pillShape = RoundedCornerShape(themeStyle.pillCornerDp)
                        val pillBg = when {
                            themeStyle.isCartoonAnime -> {
                                if (selected) AnimeSakuraPink
                                else if (index % 2 == 0) AnimeSunnyYellow else AnimeSkyCyan
                            }
                            themeStyle.useNavyTopBar -> {
                                if (selected) MaterialTheme.colorScheme.primary else SlateNavySecondary
                            }
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val pillFg = when {
                            themeStyle.isCartoonAnime -> {
                                if (selected) Color.White else AnimeInkBlack
                            }
                            themeStyle.useNavyTopBar -> {
                                if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
                            }
                            selected -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            shape = pillShape,
                            color = pillBg,
                            modifier = Modifier
                                .height(48.dp)
                                .then(
                                    if (themeStyle.isCartoonAnime) {
                                        Modifier.border(2.dp, themeStyle.cardOutlineColor, pillShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("folder_tab_${folder.bucketId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = if (selected) pillFg else if (themeStyle.useNavyTopBar) themeStyle.topBarAccentDotColor else pillFg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected || themeStyle.isCartoonAnime) FontWeight.Bold else FontWeight.Medium,
                                    color = pillFg,
                                )
                            }
                        }
                    }
                }

                if (themeStyle.isCartoonAnime) {
                    HorizontalDivider(thickness = 2.5.dp, color = themeStyle.topBarBorderColor)
                } else if (themeStyle.useNavyTopBar) {
                    HorizontalDivider(thickness = 1.5.dp, color = themeStyle.topBarBorderColor)
                } else if (themeStyle.themeMode == ThemeMode.IOS) {
                    HorizontalDivider(thickness = 0.5.dp, color = themeStyle.topBarBorderColor)
                }
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
        ) {
            val adaptiveColumns = if (maxWidth >= 700.dp) gridColumns + 2 else gridColumns
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !sweepModeActive,
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val folder = albums[pageIndex]
                val folderPhotoIds = remember(folder) { folder.photos.map { it.id } }
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(adaptiveColumns),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(themeStyle.photoGridSpacingDp),
                    verticalArrangement = Arrangement.spacedBy(themeStyle.photoGridSpacingDp),
                    modifier = Modifier
                        .fillMaxSize()
                        .photoDragSelect(
                            gridState = gridState,
                            orderedPhotoIds = folderPhotoIds,
                            sweepModeActive = sweepModeActive,
                            onSelectIds = onAddSelection,
                        ),
                ) {
                    itemsIndexed(
                        items = folder.photos,
                        key = { _, item -> item.id },
                    ) { idx, photo ->
                        val isSelected = photo.id in selectedIds
                        PhotoGridCell(
                            photo = photo,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelection(photo.id)
                                } else {
                                    onOpenPhoto(folder.photos, idx)
                                }
                            },
                            onLongClick = { onToggleSelection(photo.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    val photoCopyOrMoveIsMove = showPhotoCopyOrMoveMode
    if (photoCopyOrMoveIsMove != null) {
        PhotoCopyOrMoveDialog(
            photoCount = selectedIds.size.coerceAtLeast(1),
            isMove = photoCopyOrMoveIsMove,
            existingAlbums = albums,
            excludedBucketIds = setOf(activeAlbum.bucketId),
            onConfirm = { safeTarget ->
                showPhotoCopyOrMoveMode = null
                if (photoCopyOrMoveIsMove) onMoveSelectedPhotos(safeTarget)
                else onCopySelectedPhotos(safeTarget)
            },
            onDismiss = { showPhotoCopyOrMoveMode = null },
        )
    }
}
