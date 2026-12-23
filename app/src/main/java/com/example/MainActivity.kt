package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppStrings
import com.example.data.LocalAppStrings
import com.example.data.PhotoItem
import com.example.ui.AppScreen
import com.example.ui.GalleryEvent
import com.example.ui.GalleryViewModel
import com.example.ui.components.DeleteConfirmationDialog
import com.example.ui.components.PhotoCopyOrMoveDialog
import com.example.ui.components.PhotoInfoSheet
import com.example.ui.components.ThemePickerSheet
import com.example.ui.screens.AlbumFolderPagerScreen
import com.example.ui.screens.CollageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.AppPhotoTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val forceDarkBars = uiState.currentScreen is AppScreen.Viewer ||
                uiState.currentScreen is AppScreen.Editor ||
                uiState.currentScreen is AppScreen.Collage ||
                uiState.currentScreen is AppScreen.VideoPlayer
            val appStrings = remember(uiState.languageMode) {
                AppStrings.forMode(uiState.languageMode)
            }

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                AppPhotoTheme(
                    themeMode = uiState.themeMode,
                    forceDarkSystemBars = forceDarkBars,
                ) {
                    PhotoAppRoot(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_VIEW || action == Intent.ACTION_EDIT) {
            val uri: Uri? = intent.data
            if (uri != null) {
                viewModel.openExternalUri(uri, openDirectlyInEditor = action == Intent.ACTION_EDIT)
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PhotoAppRoot(viewModel: GalleryViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showThemePicker by remember { mutableStateOf(false) }
    var viewerCopyMoveRequest by remember { mutableStateOf<Pair<PhotoItem, Boolean>?>(null) }

    var hasPromptedMissingVideo by rememberSaveable { mutableStateOf(false) }

    fun evaluateAndSyncPermissions(fromResume: Boolean = false) {
        val status = checkMediaPermissions(context)
        viewModel.onPermissionsUpdated(
            hasFullOrPartial = status.hasAccess,
            isPartial = status.isPartial,
            fromResume = fromResume,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        evaluateAndSyncPermissions(fromResume = false)
    }

    fun launchPermissionRequest() {
        val perms = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
            )
            // Android 9 ke bawah: izin tulis wajib diminta agar bisa menyimpan/menyalin
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            )
        }
        permissionLauncher.launch(perms)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.openExternalUri(uri)
        }
    }

    val collagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.size >= 2) {
            viewModel.openExternalCollageUris(uris)
        } else if (uris.size == 1) {
            val needMsg = AppStrings.forMode(uiState.languageMode).collageNeedPhotos
            coroutineScope.launch { snackbarHostState.showSnackbar(needMsg) }
        }
    }

    val rawDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.openExternalUri(uri)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.openExternalUri(uri)
        }
    }

    val deleteConfirmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeleteConfirmedResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(Unit) {
        val status = checkMediaPermissions(context)
        if (!status.hasAccess) {
            // Jangan langsung memanggil dialog sistem: tampilkan layar izin aplikasi dulu.
            // Dialog Android baru muncul setelah pengguna menekan tombol "Izinkan".
            evaluateAndSyncPermissions(fromResume = false)
        } else {
            evaluateAndSyncPermissions(fromResume = false)
            if ((status.needsVideoPermission || status.needsWritePermission) && !hasPromptedMissingVideo) {
                hasPromptedMissingVideo = true
                launchPermissionRequest()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                evaluateAndSyncPermissions(fromResume = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GalleryEvent.LaunchDeleteConfirmation -> {
                    val launched = runCatching {
                        deleteConfirmLauncher.launch(
                            IntentSenderRequest.Builder(event.intentSender).build()
                        )
                    }
                    if (launched.isFailure) {
                        viewModel.onDeleteConfirmedResult(false)
                        snackbarHostState.showSnackbar(
                            launched.exceptionOrNull()?.localizedMessage ?: "Failed to open delete confirmation"
                        )
                    }
                }
                is GalleryEvent.SharePhotos -> {
                    val shareIntent = if (event.uris.size == 1) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = event.mimeType
                            putExtra(Intent.EXTRA_STREAM, event.uris.first())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "image/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(event.uris))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share photo"))
                    }
                }
                is GalleryEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val topScreen = uiState.currentScreen
    val baseScreen = remember(uiState.backStack) {
        uiState.backStack.lastOrNull { it is AppScreen.Home || it is AppScreen.AlbumPager } ?: AppScreen.Home
    }
    val modalScreen = remember(topScreen) {
        when (topScreen) {
            is AppScreen.Viewer, is AppScreen.Editor, is AppScreen.Collage, is AppScreen.VideoPlayer -> topScreen
            else -> null
        }
    }
    val expressiveEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        val snackbarBottomPadding by animateDpAsState(
            targetValue = when (topScreen) {
                is AppScreen.Viewer -> if (isWideScreen) 108.dp else 94.dp
                is AppScreen.Home -> 84.dp
                else -> 16.dp
            },
            animationSpec = tween(durationMillis = 180),
            label = "snackbar_bottom_offset",
        )
        // Persistent gallery base layer (keeps scroll position & stays visible behind translucent swipe-to-dismiss!)
        AnimatedContent(
            targetState = baseScreen,
            transitionSpec = {
                when {
                    targetState is AppScreen.AlbumPager && initialState is AppScreen.Home -> {
                        (slideInHorizontally(tween(260, easing = expressiveEasing)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(240)) { -it / 6 } + fadeOut(tween(180)))
                    }
                    targetState is AppScreen.Home && initialState is AppScreen.AlbumPager -> {
                        (slideInHorizontally(tween(260, easing = expressiveEasing)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)))
                    }
                    else -> fadeIn(tween(180)) togetherWith fadeOut(tween(160))
                }
            },
            label = "base_navigation",
            contentKey = { it::class },
            modifier = Modifier.fillMaxSize(),
        ) { screen ->
            when (screen) {
                is AppScreen.Home -> HomeScreen(
                    uiState = uiState,
                    onRequestGalleryPermission = ::launchPermissionRequest,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickVideo = {
                        videoPickerLauncher.launch(
                            arrayOf("video/*", "video/x-matroska", "application/x-matroska", "application/octet-stream")
                        )
                    },
                    onOpenRawDocument = {
                        rawDocumentLauncher.launch(
                            arrayOf("image/*", "application/octet-stream")
                        )
                    },
                    onRefresh = viewModel::refreshLibrary,
                    onToggleRawFilter = viewModel::toggleRawFilter,
                    onCycleGridColumns = viewModel::cycleGridColumns,
                    onOpenThemePicker = { showThemePicker = true },
                    onOpenAlbumAt = viewModel::openAlbumAt,
                    onToggleAlbumSelection = viewModel::toggleAlbumSelection,
                    onClearAlbumSelection = viewModel::clearAlbumSelection,
                    onDeleteSelectedAlbums = viewModel::deleteSelectedAlbums,
                    onCreateFolderInPictures = { name ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        viewModel.createNewFolderInPictures(name, strings.folderCreated(name))
                    },
                    onHideSelectedAlbums = viewModel::hideSelectedAlbums,
                    onUnhideSelectedAlbums = viewModel::unhideSelectedAlbums,
                    onSetShowHiddenAlbums = viewModel::setShowHiddenAlbums,
                    onCopySelectedAlbums = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        viewModel.copySelectedAlbumsToPictures(targetFolder, strings.copyCompleteMessage)
                    },
                    onMoveSelectedAlbums = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        viewModel.moveSelectedAlbumsToPictures(targetFolder, strings.moveCompleteMessage)
                    },
                    onOpenPhoto = viewModel::openViewer,
                    onToggleSelection = viewModel::toggleSelection,
                    onAddSelection = viewModel::addSelection,
                    onToggleSelectAll = viewModel::toggleSelectAll,
                    onCreateCollage = viewModel::openCollageFromSelected,
                    onCreateCollageFromMenu = {
                        collagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCopySelectedPhotos = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        val selected = uiState.allPhotos.filter { it.id in uiState.selectedIds }
                        viewModel.copyPhotosToPictures(selected, targetFolder, strings.copyCompleteMessage)
                    },
                    onMoveSelectedPhotos = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        val selected = uiState.allPhotos.filter { it.id in uiState.selectedIds }
                        viewModel.movePhotosToPictures(selected, targetFolder, strings.moveCompleteMessage)
                    },
                    onClearSelection = viewModel::clearSelection,
                    onShareSelected = viewModel::shareSelected,
                    onDeleteSelected = viewModel::deleteSelected,
                    onSetFolderSortField = viewModel::setFolderSortField,
                    onToggleFolderSortDirection = viewModel::toggleFolderSortDirection,
                    onHomeTabChanged = viewModel::setHomeTabPage,
                )

                is AppScreen.AlbumPager -> AlbumFolderPagerScreen(
                    albums = uiState.albums,
                    initialAlbumIndex = screen.initialIndex,
                    gridColumns = uiState.gridColumns,
                    selectedIds = uiState.selectedIds,
                    onBack = viewModel::navigateBack,
                    onOpenPhoto = viewModel::openViewer,
                    onToggleSelection = viewModel::toggleSelection,
                    onAddSelection = viewModel::addSelection,
                    onToggleSelectAll = viewModel::toggleSelectAll,
                    onCreateCollage = viewModel::openCollageFromSelected,
                    onCopySelectedPhotos = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        val selected = uiState.allPhotos.filter { it.id in uiState.selectedIds }
                        viewModel.copyPhotosToPictures(selected, targetFolder, strings.copyCompleteMessage)
                    },
                    onMoveSelectedPhotos = { targetFolder ->
                        val strings = AppStrings.forMode(uiState.languageMode)
                        val selected = uiState.allPhotos.filter { it.id in uiState.selectedIds }
                        viewModel.movePhotosToPictures(selected, targetFolder, strings.moveCompleteMessage)
                    },
                    onClearSelection = viewModel::clearSelection,
                    onShareSelected = viewModel::shareSelected,
                    onDeleteSelected = viewModel::deleteSelected,
                    folderSortField = uiState.folderSortField,
                    folderSortAscending = uiState.folderSortAscending,
                    onSetFolderSortField = viewModel::setFolderSortField,
                    onToggleFolderSortDirection = viewModel::toggleFolderSortDirection,
                    onAlbumPageChanged = viewModel::updateCurrentAlbumPage,
                )

                else -> Unit
            }
        }

        // Overlay stack for Viewer, Editor, and Collage over persistent gallery grid
        AnimatedVisibility(
            visible = modalScreen != null,
            enter = fadeIn(tween(240, easing = expressiveEasing)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(260, easing = expressiveEasing)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)),
            label = "modal_overlay_visibility",
            modifier = Modifier.fillMaxSize(),
        ) {
            if (modalScreen != null) {
                AnimatedContent(
                    targetState = modalScreen,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = expressiveEasing)) +
                            scaleIn(initialScale = 0.95f, animationSpec = tween(220, easing = expressiveEasing))) togetherWith
                            fadeOut(tween(160))
                    },
                    label = "modal_screen_transition",
                    contentKey = { it::class },
                    modifier = Modifier.fillMaxSize(),
                ) { screen ->
                    when (screen) {
                        is AppScreen.Viewer -> PhotoViewerScreen(
                            photos = screen.photos,
                            initialIndex = screen.initialIndex,
                            onBack = viewModel::navigateBack,
                            onEdit = viewModel::openEditor,
                            onShare = { photo -> viewModel.sharePhotos(listOf(photo)) },
                            onCopy = { photo -> viewerCopyMoveRequest = photo to false },
                            onMove = { photo -> viewerCopyMoveRequest = photo to true },
                            onShowInfo = viewModel::showPhotoInfo,
                            onDelete = { photo -> viewModel.deletePhotos(listOf(photo)) },
                            onPageChanged = viewModel::updateViewerPage,
                        )

                        is AppScreen.Editor -> PhotoEditorScreen(
                            photo = screen.photo,
                            favoriteFilters = uiState.favoriteFilters,
                            jpegQuality = uiState.jpegQuality,
                            onToggleFavoriteFilter = viewModel::toggleFavoriteFilter,
                            onBack = viewModel::navigateBack,
                            onSaved = viewModel::onPhotoSavedFromEditor,
                            onMessage = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )

                        is AppScreen.Collage -> CollageScreen(
                            photos = screen.photos,
                            jpegQuality = uiState.jpegQuality,
                            onBack = viewModel::navigateBack,
                            onSaved = viewModel::onPhotoSavedFromEditor,
                            onMessage = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )

                        is AppScreen.VideoPlayer -> VideoPlayerScreen(
                            photo = screen.photo,
                            onBack = viewModel::navigateBack,
                        )

                        else -> Unit
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = snackbarBottomPadding)
                .widthIn(max = 420.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary,
            )
        }

        val pendingDelete = uiState.deleteConfirmation
        if (pendingDelete != null) {
            DeleteConfirmationDialog(
                request = pendingDelete,
                onConfirm = viewModel::confirmDeleteRequest,
                onDismiss = viewModel::dismissDeleteConfirmation,
            )
        }
    }

    if (showThemePicker) {
        ThemePickerSheet(
            currentMode = uiState.themeMode,
            currentLanguage = uiState.languageMode,
            currentJpegQuality = uiState.jpegQuality,
            onSelectMode = viewModel::setThemeMode,
            onSelectLanguage = viewModel::setLanguageMode,
            onSelectJpegQuality = viewModel::setJpegQuality,
            onDismiss = { showThemePicker = false },
        )
    }

    val infoPhoto = uiState.infoPhoto
    if (infoPhoto != null) {
        PhotoInfoSheet(
            photo = infoPhoto,
            metadata = uiState.infoMetadata,
            onDismiss = viewModel::dismissPhotoInfo,
        )
    }

    val pendingViewerCopyMove = viewerCopyMoveRequest
    if (pendingViewerCopyMove != null) {
        val (targetPhoto, isMove) = pendingViewerCopyMove
        PhotoCopyOrMoveDialog(
            photoCount = 1,
            isMove = isMove,
            existingAlbums = uiState.albums,
            excludedBucketIds = if (targetPhoto.bucketId != -1L) setOf(targetPhoto.bucketId) else emptySet(),
            onConfirm = { targetFolder ->
                viewerCopyMoveRequest = null
                val strings = AppStrings.forMode(uiState.languageMode)
                if (isMove) {
                    viewModel.movePhotosToPictures(listOf(targetPhoto), targetFolder, strings.moveCompleteMessage)
                } else {
                    viewModel.copyPhotosToPictures(listOf(targetPhoto), targetFolder, strings.copyCompleteMessage)
                }
            },
            onDismiss = { viewerCopyMoveRequest = null },
        )
    }
}

private data class MediaPermissionStatus(
    val hasAccess: Boolean,
    val isPartial: Boolean,
    val needsVideoPermission: Boolean,
    val needsWritePermission: Boolean = false,
)

private fun checkMediaPermissions(context: android.content.Context): MediaPermissionStatus {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val fullImages = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            val fullVideo = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            val partial = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED
            val anyFull = fullImages || fullVideo
            MediaPermissionStatus(
                hasAccess = anyFull || partial,
                isPartial = !anyFull && partial,
                needsVideoPermission = fullImages && !fullVideo,
            )
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val fullImages = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            val fullVideo = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            MediaPermissionStatus(
                hasAccess = fullImages || fullVideo,
                isPartial = false,
                needsVideoPermission = fullImages && !fullVideo,
            )
        }
        else -> {
            val legacy = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            MediaPermissionStatus(
                hasAccess = legacy,
                isPartial = false,
                needsVideoPermission = false,
                needsWritePermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED,
            )
        }
    }
}
