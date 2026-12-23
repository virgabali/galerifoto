package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AlbumFolder
import com.example.data.FolderSortField
import com.example.data.LocalAppStrings
import com.example.data.MediaStoreRepository
import com.example.data.PhotoItem
import com.example.data.ThemeMode
import com.example.ui.GalleryUiState
import com.example.ui.components.FolderSortMenuButton
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.PhotoCopyOrMoveDialog
import com.example.ui.components.PhotoGridCell
import com.example.ui.components.RawBadgePill
import com.example.ui.components.SelectionTopBar
import com.example.ui.components.photoDragSelect
import com.example.ui.theme.AnimeComicCardColorsDark
import com.example.ui.theme.AnimeComicCardColorsLight
import com.example.ui.theme.AnimeInkBlack
import com.example.ui.theme.AnimeLavenderPop
import com.example.ui.theme.AnimeMintPop
import com.example.ui.theme.AnimeSakuraPink
import com.example.ui.theme.AnimeSkyCyan
import com.example.ui.theme.AnimeSunnyYellow
import com.example.ui.theme.LocalThemeStyle
import com.example.ui.theme.SlateNavySecondary
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: GalleryUiState,
    onRequestGalleryPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onOpenRawDocument: () -> Unit,
    onRefresh: () -> Unit,
    onToggleRawFilter: () -> Unit,
    onCycleGridColumns: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenAlbumAt: (Int) -> Unit,
    onToggleAlbumSelection: (Long) -> Unit,
    onClearAlbumSelection: () -> Unit,
    onDeleteSelectedAlbums: () -> Unit,
    onCreateFolderInPictures: (String) -> Unit,
    onHideSelectedAlbums: () -> Unit,
    onUnhideSelectedAlbums: () -> Unit,
    onSetShowHiddenAlbums: (Boolean) -> Unit,
    onCopySelectedAlbums: (String) -> Unit,
    onMoveSelectedAlbums: (String) -> Unit,
    onOpenPhoto: (List<PhotoItem>, Int) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onAddSelection: (Collection<Long>) -> Unit,
    onToggleSelectAll: (List<Long>) -> Unit,
    onCreateCollage: () -> Unit,
    onCreateCollageFromMenu: () -> Unit,
    onCopySelectedPhotos: (String) -> Unit,
    onMoveSelectedPhotos: (String) -> Unit,
    onClearSelection: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onSetFolderSortField: (FolderSortField) -> Unit,
    onToggleFolderSortDirection: () -> Unit,
    onHomeTabChanged: (Int) -> Unit = {},
) {
    val s = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    var showOpenMenu by remember { mutableStateOf(false) }
    var sweepModeActive by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showHideAlbumConfirm by remember { mutableStateOf(false) }
    var showCopyOrMoveMode by remember { mutableStateOf<Boolean?>(null) }
    var showPhotoCopyOrMoveMode by remember { mutableStateOf<Boolean?>(null) }
    var showTwoFingerHiddenDialog by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = uiState.homeTabPage.coerceIn(0, 1),
        pageCount = { 2 },
    )

    LaunchedEffect(pagerState.currentPage) {
        onHomeTabChanged(pagerState.currentPage)
    }

    val filteredFlatIds = remember(uiState.photoGroups) {
        uiState.photoGroups.flatMap { it.photos }.map { it.id }
    }

    LaunchedEffect(uiState.isSelectionMode) {
        if (!uiState.isSelectionMode) sweepModeActive = false
    }

    LaunchedEffect(uiState.hiddenAlbumCount) {
        if (uiState.showHiddenAlbums && uiState.hiddenAlbumCount == 0) {
            onSetShowHiddenAlbums(false)
        }
    }

    BackHandler(enabled = uiState.isSelectionMode || uiState.isAlbumSelectionMode || pagerState.currentPage == 1) {
        when {
            uiState.isSelectionMode -> onClearSelection()
            uiState.isAlbumSelectionMode -> onClearAlbumSelection()
            pagerState.currentPage == 1 -> coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = 0,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    val themeStyle = LocalThemeStyle.current
    val configuration = LocalConfiguration.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = configuration.smallestScreenWidthDp >= 600 || maxWidth >= 680.dp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeStyle.topBarContainerColor)
                    .statusBarsPadding()
            ) {
                if (uiState.isSelectionMode && pagerState.currentPage == 0) {
                    val allSelected = filteredFlatIds.isNotEmpty() && filteredFlatIds.all { it in uiState.selectedIds }
                    SelectionTopBar(
                        selectedCount = uiState.selectedIds.size,
                        allSelected = allSelected,
                        sweepModeActive = sweepModeActive,
                        onToggleSweepMode = { sweepModeActive = !sweepModeActive },
                        onToggleSelectAll = { onToggleSelectAll(filteredFlatIds) },
                        onCreateCollage = onCreateCollage,
                        onCopy = { showPhotoCopyOrMoveMode = false },
                        onMove = { showPhotoCopyOrMoveMode = true },
                        onClear = onClearSelection,
                        onShare = onShareSelected,
                        onDelete = onDeleteSelected,
                    )
                } else if (uiState.isAlbumSelectionMode && pagerState.currentPage == 1) {
                    val selectedAlbums = uiState.albums.filter { it.bucketId in uiState.selectedAlbumIds }
                    val anySelectedHidden = selectedAlbums.any { it.isHidden }
                    AlbumSelectionTopBar(
                        selectedCount = uiState.selectedAlbumIds.size,
                        anySelectedHidden = anySelectedHidden,
                        onClear = onClearAlbumSelection,
                        onHideOrUnhide = { showHideAlbumConfirm = true },
                        onCopy = { showCopyOrMoveMode = false },
                        onMove = { showCopyOrMoveMode = true },
                        onDelete = onDeleteSelectedAlbums,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (themeStyle.isCartoonAnime) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(AnimeSakuraPink, AnimeSkyCyan, AnimeSunnyYellow).forEach { dotColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.8.dp, themeStyle.cardOutlineColor, CircleShape)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(themeStyle.topBarAccentDotColor)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(if (pagerState.currentPage == 0) 1 else 0)
                                    }
                                }
                                .padding(vertical = 2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (pagerState.currentPage == 1) s.albumsTab else s.appTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = themeStyle.topBarContentColor,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(2) { pageIdx ->
                                        val active = pagerState.currentPage == pageIdx
                                        Box(
                                            modifier = Modifier
                                                .width(if (active) 14.dp else 6.dp)
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) themeStyle.topBarAccentDotColor
                                                    else themeStyle.topBarSubContentColor.copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                            }
                            val subtitle = when {
                                !uiState.hasMediaAccess -> s.offlineStudioSubtitle
                                uiState.rawCount > 0 -> "${uiState.allPhotos.size} ${s.itemsLabel} • ${uiState.rawCount} RAW • ${uiState.albums.size} ${s.albumsLabel}"
                                else -> "${uiState.allPhotos.size} ${s.itemsLabel} • ${uiState.albums.size} ${s.albumsLabel}"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = themeStyle.topBarSubContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (pagerState.currentPage == 1 && uiState.hasMediaAccess) {
                            FolderSortMenuButton(
                                currentField = uiState.folderSortField,
                                ascending = uiState.folderSortAscending,
                                tint = themeStyle.topBarContentColor,
                                onSelectField = onSetFolderSortField,
                                onToggleDirection = onToggleFolderSortDirection,
                                testTag = "home_folder_sort_button",
                            )
                            IconButton(
                                onClick = { showCreateFolderDialog = true },
                                modifier = Modifier.testTag("top_create_folder_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CreateNewFolder,
                                    contentDescription = s.createNewFolder,
                                    tint = themeStyle.topBarContentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showOpenMenu = true },
                                modifier = Modifier.testTag("open_external_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = s.openPhotoPicker,
                                    tint = themeStyle.topBarContentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showOpenMenu,
                                onDismissRequest = { showOpenMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(s.createCollage) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DashboardCustomize, contentDescription = null)
                                    },
                                    onClick = {
                                        showOpenMenu = false
                                        onCreateCollageFromMenu()
                                    },
                                )
                                if (uiState.hasMediaAccess) {
                                    DropdownMenuItem(
                                        text = { Text(s.refreshLibrary) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Refresh, contentDescription = null)
                                        },
                                        onClick = {
                                            showOpenMenu = false
                                            onRefresh()
                                        },
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onCycleGridColumns,
                            modifier = Modifier.testTag("grid_density_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = "Grid (${uiState.gridColumns})",
                                tint = themeStyle.topBarContentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        IconButton(
                            onClick = onOpenThemePicker,
                            modifier = Modifier.testTag("theme_picker_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = s.themeAndLanguageTitle,
                                tint = if (themeStyle.useNavyTopBar) themeStyle.topBarAccentDotColor else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
        ) {
            AnimatedVisibility(visible = uiState.isSyncingInBackground && uiState.hasMediaAccess) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent,
                )
            }

            AnimatedVisibility(visible = uiState.isPartialAccess) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = s.partialAccessBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRequestGalleryPermission) {
                            Text(s.manage)
                        }
                    }
                }
            }

            val pagerFlingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                snapPositionalThreshold = 0.22f,
            )

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                flingBehavior = pagerFlingBehavior,
                userScrollEnabled = !sweepModeActive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("home_horizontal_pager"),
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                .coerceIn(-1f, 1f)
                            val absOffset = abs(pageOffset)
                            alpha = 1f - absOffset * 0.18f
                            val scale = 1f - absOffset * 0.03f
                            scaleX = scale
                            scaleY = scale
                            translationX = -pageOffset * size.width * 0.035f
                        },
                ) {
                    when (page) {
                        0 -> AllPhotosPage(
                            uiState = uiState,
                            sweepModeActive = sweepModeActive,
                            onRequestGalleryPermission = onRequestGalleryPermission,
                            onPickPhoto = onPickPhoto,
                            onOpenRawDocument = onOpenRawDocument,
                            onToggleRawFilter = onToggleRawFilter,
                            onOpenAlbumAt = onOpenAlbumAt,
                            onOpenPhoto = onOpenPhoto,
                            onToggleSelection = onToggleSelection,
                            onAddSelection = onAddSelection,
                        )
                        else -> AlbumsGridPage(
                            uiState = uiState,
                            onRequestGalleryPermission = onRequestGalleryPermission,
                            onPickPhoto = onPickPhoto,
                            onOpenRawDocument = onOpenRawDocument,
                            onOpenAlbumAt = onOpenAlbumAt,
                            onToggleAlbumSelection = onToggleAlbumSelection,
                            onCreateNewFolderClick = { showCreateFolderDialog = true },
                            onTwoFingerHiddenGesture = { showTwoFingerHiddenDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onConfirm = { safeName ->
                showCreateFolderDialog = false
                onCreateFolderInPictures(safeName)
            },
            onDismiss = { showCreateFolderDialog = false },
        )
    }
    }

    if (showHideAlbumConfirm) {
        val selectedAlbums = uiState.albums.filter { it.bucketId in uiState.selectedAlbumIds }
        val anyHidden = selectedAlbums.any { it.isHidden }
        AlertDialog(
            onDismissRequest = { showHideAlbumConfirm = false },
            title = {
                Text(
                    if (anyHidden) s.unhideAlbumTitle(selectedAlbums.size)
                    else s.hideAlbumTitle(selectedAlbums.size)
                )
            },
            text = {
                if (!anyHidden) {
                    Text(s.hideAlbumMessage(selectedAlbums.size))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHideAlbumConfirm = false
                        if (anyHidden) onUnhideSelectedAlbums() else onHideSelectedAlbums()
                    },
                    modifier = Modifier.testTag("confirm_hide_album_button"),
                ) {
                    Text(if (anyHidden) s.unhideFolder else s.hideFolder)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHideAlbumConfirm = false }) {
                    Text(s.cancel)
                }
            },
        )
    }

    val copyOrMoveIsMove = showCopyOrMoveMode
    if (copyOrMoveIsMove != null) {
        val selectedAlbums = uiState.albums.filter { it.bucketId in uiState.selectedAlbumIds }
        val defaultName = remember(copyOrMoveIsMove, selectedAlbums) {
            val base = selectedAlbums.firstOrNull()?.name.orEmpty()
            if (copyOrMoveIsMove) "" else if (base.isNotBlank()) "${base}_Copy" else ""
        }
        var targetInput by remember(copyOrMoveIsMove) { mutableStateOf(defaultName) }
        val safeTarget = MediaStoreRepository.sanitizeFolderName(targetInput)
        val existingChoices = remember(uiState.albums, uiState.selectedAlbumIds) {
            uiState.albums.filter { it.bucketId !in uiState.selectedAlbumIds }.take(10)
        }
        AlertDialog(
            onDismissRequest = { showCopyOrMoveMode = null },
            title = { Text(if (copyOrMoveIsMove) s.moveFolderTitle else s.copyFolderTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        singleLine = true,
                        label = { Text(s.targetFolderLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_move_target_input"),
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
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = safeTarget.isNotBlank(),
                    onClick = {
                        showCopyOrMoveMode = null
                        if (copyOrMoveIsMove) onMoveSelectedAlbums(safeTarget)
                        else onCopySelectedAlbums(safeTarget)
                    },
                    modifier = Modifier.testTag("confirm_copy_move_button"),
                ) {
                    Text(if (copyOrMoveIsMove) s.moveFolder else s.copyFolder)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCopyOrMoveMode = null }) {
                    Text(s.cancel)
                }
            },
        )
    }

    if (showTwoFingerHiddenDialog) {
        val isRevealing = !uiState.showHiddenAlbums
        val hasHidden = uiState.hiddenAlbumCount > 0
        AlertDialog(
            onDismissRequest = { showTwoFingerHiddenDialog = false },
            title = {
                Text(if (isRevealing) s.revealHiddenTitle else s.rehideHiddenTitle)
            },
            text = {
                Text(
                    when {
                        !isRevealing -> s.rehideHiddenMessage
                        hasHidden -> s.revealHiddenMessage(uiState.hiddenAlbumCount)
                        else -> s.noHiddenFoldersYet
                    }
                )
            },
            confirmButton = {
                if (!isRevealing || hasHidden) {
                    TextButton(
                        onClick = {
                            showTwoFingerHiddenDialog = false
                            onSetShowHiddenAlbums(isRevealing)
                        },
                        modifier = Modifier.testTag("confirm_two_finger_hidden_button"),
                    ) {
                        Text(if (isRevealing) s.unhideFolder else s.hideFolder)
                    }
                } else {
                    TextButton(onClick = { showTwoFingerHiddenDialog = false }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (!isRevealing || hasHidden) {
                    TextButton(onClick = { showTwoFingerHiddenDialog = false }) {
                        Text(s.cancel)
                    }
                }
            },
        )
    }

    val photoCopyOrMoveIsMove = showPhotoCopyOrMoveMode
    if (photoCopyOrMoveIsMove != null) {
        PhotoCopyOrMoveDialog(
            photoCount = uiState.selectedIds.size.coerceAtLeast(1),
            isMove = photoCopyOrMoveIsMove,
            existingAlbums = uiState.albums,
            onConfirm = { safeTarget ->
                showPhotoCopyOrMoveMode = null
                if (photoCopyOrMoveIsMove) onMoveSelectedPhotos(safeTarget)
                else onCopySelectedPhotos(safeTarget)
            },
            onDismiss = { showPhotoCopyOrMoveMode = null },
        )
    }
}

@Composable
private fun AlbumSelectionTopBar(
    selectedCount: Int,
    anySelectedHidden: Boolean,
    onClear: () -> Unit,
    onHideOrUnhide: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag("clear_album_selection_button"),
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
                    .padding(start = 6.dp),
            )
            IconButton(
                onClick = onHideOrUnhide,
                modifier = Modifier.testTag(
                    if (anySelectedHidden) "unhide_selected_albums_button" else "hide_selected_albums_button"
                ),
            ) {
                Icon(
                    imageVector = if (anySelectedHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (anySelectedHidden) s.unhideFolder else s.hideFolder,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("copy_selected_albums_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = s.copyFolder,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onMove,
                modifier = Modifier.testTag("move_selected_albums_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DriveFileMove,
                    contentDescription = s.moveFolder,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_selected_albums_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = s.delete,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tabIndex: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeStyle = LocalThemeStyle.current
    val pillShape = RoundedCornerShape(themeStyle.pillCornerDp)
    val bgColor = when {
        themeStyle.isCartoonAnime -> {
            when {
                selected && tabIndex == 0 -> AnimeSakuraPink
                selected -> AnimeSkyCyan
                else -> Color.White.let {
                    if (themeStyle.isDark) Color(0xFF2B204A) else Color(0xFFFFF5CC)
                }
            }
        }
        themeStyle.useNavyTopBar -> {
            if (selected) MaterialTheme.colorScheme.primary else SlateNavySecondary
        }
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fgColor = when {
        themeStyle.isCartoonAnime -> {
            if (selected) Color.White else themeStyle.cardOutlineColor
        }
        themeStyle.useNavyTopBar -> {
            if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
        }
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(modifier = modifier) {
        if (themeStyle.isCartoonAnime) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 3.dp)
                    .clip(pillShape)
                    .background(themeStyle.cardOutlineColor)
            )
        }
        Surface(
            onClick = onClick,
            shape = pillShape,
            color = bgColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .then(
                    if (themeStyle.isCartoonAnime) {
                        Modifier.border(2.2.dp, themeStyle.cardOutlineColor, pillShape)
                    } else if (themeStyle.useNavyTopBar) {
                        Modifier.border(
                            width = 1.dp,
                            color = if (selected) Color(0xFFB5801D) else Color(0xFF476480),
                            shape = pillShape,
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected || themeStyle.isCartoonAnime) FontWeight.Bold else FontWeight.Medium,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AllPhotosPage(
    uiState: GalleryUiState,
    sweepModeActive: Boolean,
    onRequestGalleryPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenRawDocument: () -> Unit,
    onToggleRawFilter: () -> Unit,
    onOpenAlbumAt: (Int) -> Unit,
    onOpenPhoto: (List<PhotoItem>, Int) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onAddSelection: (Collection<Long>) -> Unit,
) {
    val s = LocalAppStrings.current
    if (!uiState.hasMediaAccess) {
        EmptyGalleryState(
            title = s.emptyTitle,
            description = s.emptyDesc,
            primaryLabel = s.allowGalleryAccess,
            onPrimary = onRequestGalleryPermission,
            onPickPhoto = onPickPhoto,
            onOpenRawDocument = onOpenRawDocument,
        )
        return
    }

    if (uiState.allPhotos.isEmpty()) {
        if (uiState.isSyncingInBackground || !uiState.hasLoadedOnce) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(uiState.gridColumns),
                contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(18) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
            }
        } else {
            EmptyGalleryState(
                title = s.noPhotosTitle,
                description = s.noPhotosDesc,
                primaryLabel = s.openPhotoPicker,
                onPrimary = onPickPhoto,
                onPickPhoto = null,
                onOpenRawDocument = onOpenRawDocument,
            )
        }
        return
    }

    val flatFiltered = remember(uiState.photoGroups) {
        uiState.photoGroups.flatMap { it.photos }
    }
    val orderedIds = remember(flatFiltered) { flatFiltered.map { it.id } }
    val gridState = rememberLazyGridState()
    val themeStyle = LocalThemeStyle.current

    // Keep Home timeline pinned to newest photos when fresh items insert above index 0
    val topPhotoId = flatFiltered.firstOrNull()?.id
    var previousTopPhotoId by remember { mutableStateOf<Long?>(null) }
    var wasNearTop by remember { mutableStateOf(true) }

    LaunchedEffect(gridState) {
        snapshotFlow {
            gridState.firstVisibleItemIndex <= 1 && gridState.firstVisibleItemScrollOffset < 120
        }.collect { atTop ->
            wasNearTop = atTop
        }
    }

    LaunchedEffect(topPhotoId) {
        if (topPhotoId != null && previousTopPhotoId != null && topPhotoId != previousTopPhotoId && wasNearTop) {
            gridState.scrollToItem(0)
        }
        previousTopPhotoId = topPhotoId
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val adaptiveColumns = if (maxWidth >= 700.dp) uiState.gridColumns + 2 else uiState.gridColumns
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.rawCount > 0 || uiState.rawOnlyFilter) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "raw_filter") {
                        FilterChip(
                            selected = uiState.rawOnlyFilter,
                            onClick = onToggleRawFilter,
                            shape = RoundedCornerShape(themeStyle.pillCornerDp),
                            border = if (themeStyle.isCartoonAnime) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = uiState.rawOnlyFilter,
                                    borderColor = themeStyle.cardOutlineColor,
                                    selectedBorderColor = themeStyle.cardOutlineColor,
                                    borderWidth = 2.dp,
                                    selectedBorderWidth = 2.dp,
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = uiState.rawOnlyFilter)
                            },
                            label = { Text("RAW (${uiState.rawCount})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.RawOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = if (themeStyle.isCartoonAnime) AnimeSunnyYellow else Color.Unspecified,
                                labelColor = if (themeStyle.isCartoonAnime) AnimeInkBlack else Color.Unspecified,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("raw_filter_chip"),
                        )
                    }
                }
            }

            if (flatFiltered.isEmpty() && uiState.rawOnlyFilter) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = s.noRawFound, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = onToggleRawFilter) {
                            Text(s.showAllPhotos)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(adaptiveColumns),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(themeStyle.photoGridSpacingDp),
                    verticalArrangement = Arrangement.spacedBy(themeStyle.photoGridSpacingDp),
                    modifier = Modifier
                        .fillMaxSize()
                        .photoDragSelect(
                            gridState = gridState,
                            orderedPhotoIds = orderedIds,
                            sweepModeActive = sweepModeActive,
                            onSelectIds = onAddSelection,
                        ),
                ) {
                    var runningIndex = 0
                    for (group in uiState.photoGroups) {
                        val groupStartIndex = runningIndex
                        item(
                            key = "header_${group.label}",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(
                                    start = 10.dp,
                                    end = 10.dp,
                                    top = 12.dp,
                                    bottom = 6.dp,
                                ),
                            )
                        }
                        itemsIndexed(
                            items = group.photos,
                            key = { _, item -> item.id },
                        ) { localIdx, photo ->
                            val globalIdx = groupStartIndex + localIdx
                            val isSelected = photo.id in uiState.selectedIds
                            PhotoGridCell(
                                photo = photo,
                                isSelected = isSelected,
                                isSelectionMode = uiState.isSelectionMode,
                                onClick = {
                                    if (uiState.isSelectionMode) {
                                        onToggleSelection(photo.id)
                                    } else {
                                        onOpenPhoto(flatFiltered, globalIdx)
                                    }
                                },
                                onLongClick = { onToggleSelection(photo.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        runningIndex += group.photos.size
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsGridPage(
    uiState: GalleryUiState,
    onRequestGalleryPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenRawDocument: () -> Unit,
    onOpenAlbumAt: (Int) -> Unit,
    onToggleAlbumSelection: (Long) -> Unit,
    onCreateNewFolderClick: () -> Unit,
    onTwoFingerHiddenGesture: () -> Unit,
) {
    val s = LocalAppStrings.current
    val themeStyle = LocalThemeStyle.current
    val latestTwoFinger by rememberUpdatedState(onTwoFingerHiddenGesture)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    var sawTwoFingers = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            sawTwoFingers = true
                            event.changes.forEach { it.consume() }
                        } else if (pressed == 0) {
                            if (sawTwoFingers) {
                                latestTwoFinger()
                            }
                            break
                        }
                    }
                }
            },
    ) {
        when {
            !uiState.hasMediaAccess -> {
                EmptyGalleryState(
                    title = s.albumsTab,
                    description = s.emptyDesc,
                    primaryLabel = s.allowGalleryAccess,
                    onPrimary = onRequestGalleryPermission,
                    onPickPhoto = onPickPhoto,
                    onOpenRawDocument = onOpenRawDocument,
                )
            }

            uiState.albums.isEmpty() -> {
                if (uiState.isSyncingInBackground || !uiState.hasLoadedOnce) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(6) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.95f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    }
                } else {
                    EmptyGalleryState(
                        title = s.noAlbumsTitle,
                        description = s.noAlbumsDesc,
                        primaryLabel = s.openPhotoPicker,
                        onPrimary = onPickPhoto,
                        onPickPhoto = null,
                        onOpenRawDocument = onOpenRawDocument,
                    )
                }
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val cols = when {
                        maxWidth >= 840.dp -> 4
                        maxWidth >= 600.dp -> 3
                        else -> 2
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(visible = uiState.showHiddenAlbums) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                onClick = onTwoFingerHiddenGesture,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("hidden_folders_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Visibility,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = s.hiddenBannerText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }

                        val hintShape = RoundedCornerShape(
                            if (themeStyle.themeMode == ThemeMode.IOS) 20.dp
                            else if (themeStyle.isCartoonAnime) 16.dp
                            else 12.dp
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = hintShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .then(
                                    if (themeStyle.cardBorderWidthDp > 0.dp) {
                                        Modifier.border(themeStyle.cardBorderWidthDp, themeStyle.cardOutlineColor, hintShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Swipe,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${s.swipeFoldersHint} • ${s.holdAlbumToDeleteHint} • ${s.twoFingerHiddenHint}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (themeStyle.isCartoonAnime) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val cardSpacing = if (themeStyle.themeMode == ThemeMode.IOS || themeStyle.isCartoonAnime) 16.dp else 12.dp
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cols),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 88.dp),
                            horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                            verticalArrangement = Arrangement.spacedBy(cardSpacing + 2.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = uiState.albums,
                                key = { _, album -> album.bucketId },
                            ) { index, album ->
                                val isSelected = album.bucketId in uiState.selectedAlbumIds
                                AlbumFolderCard(
                                    album = album,
                                    cardIndex = index,
                                    isSelected = isSelected,
                                    isSelectionMode = uiState.isAlbumSelectionMode,
                                    onClick = {
                                        if (uiState.isAlbumSelectionMode) {
                                            onToggleAlbumSelection(album.bucketId)
                                        } else {
                                            onOpenAlbumAt(index)
                                        }
                                    },
                                    onLongClick = { onToggleAlbumSelection(album.bucketId) },
                                    modifier = Modifier
                                        .animateItem()
                                        .testTag("album_card_${album.bucketId}"),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.hasMediaAccess) {
            val fabShape = RoundedCornerShape(themeStyle.pillCornerDp)
            FloatingActionButton(
                onClick = onCreateNewFolderClick,
                shape = fabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .then(
                        if (themeStyle.isCartoonAnime) {
                            Modifier.border(2.5.dp, themeStyle.cardOutlineColor, fabShape)
                        } else {
                            Modifier
                        }
                    )
                    .testTag("create_folder_fab"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = s.createNewFolder,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumFolderCard(
    album: AlbumFolder,
    cardIndex: Int,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val themeStyle = LocalThemeStyle.current
    val coverItem = album.photos.firstOrNull()
    val cardShape = RoundedCornerShape(themeStyle.albumCardCornerDp)
    val isIos = themeStyle.themeMode == ThemeMode.IOS
    val isAnime = themeStyle.isCartoonAnime

    val animePalette = if (themeStyle.isDark) AnimeComicCardColorsDark else AnimeComicCardColorsLight
    val animeAccentList = listOf(AnimeSakuraPink, AnimeSkyCyan, AnimeSunnyYellow, AnimeMintPop, AnimeLavenderPop)
    val cardBgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isAnime -> animePalette[cardIndex % animePalette.size]
        themeStyle.useNavyTopBar -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val folderIconTint = when {
        isAnime -> animeAccentList[cardIndex % animeAccentList.size]
        themeStyle.useNavyTopBar -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (isAnime) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = themeStyle.comicShadowOffsetDp, y = themeStyle.comicShadowOffsetDp)
                    .clip(cardShape)
                    .background(themeStyle.cardOutlineColor)
            )
        }
        Surface(
            shape = cardShape,
            color = cardBgColor,
            tonalElevation = if (isAnime) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(
                    when {
                        isSelected -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, cardShape)
                        isAnime -> Modifier.border(themeStyle.cardBorderWidthDp, themeStyle.cardOutlineColor, cardShape)
                        themeStyle.cardBorderWidthDp > 0.dp -> Modifier.border(
                            themeStyle.cardBorderWidthDp,
                            themeStyle.cardOutlineColor,
                            cardShape,
                        )
                        else -> Modifier
                    }
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
        ) {
            Column {
                val imageBoxModifier = if (isIos) {
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                        .aspectRatio(1.12f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                }
                Box(modifier = imageBoxModifier) {
                    if (coverItem != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(coverItem)
                                .size(480)
                                .build(),
                            contentDescription = album.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = album.name,
                                tint = folderIconTint.copy(alpha = 0.72f),
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }
                    if (album.isHidden) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = s.hiddenBadge,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = s.hiddenBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                    if (album.rawCount > 0) {
                        RawBadgePill(
                            label = "${album.rawCount} RAW",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        )
                    }
                    if (isSelectionMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Black.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = if (isAnime) 2.dp else 1.5.dp,
                                    color = if (isAnime) themeStyle.cardOutlineColor else Color.White,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected album",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                if (isAnime) {
                    HorizontalDivider(thickness = 2.dp, color = themeStyle.cardOutlineColor)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isIos) 14.dp else 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = folderIconTint,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isAnime) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${album.photoCount} ${s.itemsLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGalleryState(
    title: String,
    description: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onPickPhoto: (() -> Unit)?,
    onOpenRawDocument: () -> Unit,
) {
    val s = LocalAppStrings.current
    val themeStyle = LocalThemeStyle.current
    val cardShape = RoundedCornerShape(
        when {
            themeStyle.themeMode == ThemeMode.IOS -> 28.dp
            themeStyle.isCartoonAnime -> 22.dp
            else -> 20.dp
        }
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.widthIn(max = 460.dp)) {
            if (themeStyle.isCartoonAnime) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(cardShape)
                        .background(themeStyle.cardOutlineColor)
                )
            }
            Surface(
                shape = cardShape,
                color = if (themeStyle.useNavyTopBar) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = if (themeStyle.isCartoonAnime) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (themeStyle.cardBorderWidthDp > 0.dp) {
                            Modifier.border(themeStyle.cardBorderWidthDp, themeStyle.cardOutlineColor, cardShape)
                        } else {
                            Modifier
                        }
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(64.dp)
                            .then(
                                if (themeStyle.isCartoonAnime) {
                                    Modifier.border(2.5.dp, themeStyle.cardOutlineColor, CircleShape)
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onPrimary,
                        shape = RoundedCornerShape(themeStyle.pillCornerDp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .then(
                                if (themeStyle.isCartoonAnime) {
                                    Modifier.border(2.dp, themeStyle.cardOutlineColor, RoundedCornerShape(themeStyle.pillCornerDp))
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("empty_primary_button"),
                    ) {
                        Text(primaryLabel, fontWeight = FontWeight.SemiBold)
                    }
                    if (onPickPhoto != null) {
                        OutlinedButton(
                            onClick = onPickPhoto,
                            shape = RoundedCornerShape(themeStyle.pillCornerDp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("empty_pick_photo_button"),
                        ) {
                            Text(s.pickPhotoNoPerm)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenRawDocument,
                        shape = RoundedCornerShape(themeStyle.pillCornerDp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("empty_open_raw_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RawOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.openRawButton)
                    }
                }
            }
        }
    }
}
