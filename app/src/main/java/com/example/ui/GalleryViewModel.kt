package com.example.ui

import android.app.Application
import android.content.IntentSender
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import coil.request.ImageRequest
import com.example.data.AlbumFolder
import com.example.data.DeleteResult
import com.example.data.FolderSortField
import com.example.data.LanguageMode
import com.example.data.MediaStoreRepository
import com.example.data.PhotoExifMetadata
import com.example.data.PhotoGroup
import com.example.data.PhotoItem
import com.example.data.SettingsRepository
import com.example.data.ThemeMode
import com.example.media.RawSupport
import com.example.ui.components.DeleteConfirmationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppScreen {
    data object Home : AppScreen
    data class AlbumPager(val initialIndex: Int, val bucketId: Long? = null) : AppScreen
    data class Viewer(val photos: List<PhotoItem>, val initialIndex: Int) : AppScreen
    data class Editor(val photo: PhotoItem) : AppScreen
    data class Collage(val photos: List<PhotoItem>) : AppScreen
    data class VideoPlayer(val photo: PhotoItem) : AppScreen
}

sealed interface GalleryEvent {
    data class LaunchDeleteConfirmation(val intentSender: IntentSender) : GalleryEvent
    data class SharePhotos(val uris: List<Uri>, val mimeType: String) : GalleryEvent
    data class ShowMessage(val message: String) : GalleryEvent
}

data class GalleryUiState(
    val allPhotos: List<PhotoItem> = emptyList(),
    val photoGroups: List<PhotoGroup> = emptyList(),
    val albums: List<AlbumFolder> = emptyList(),
    val rawCount: Int = 0,
    val rawOnlyFilter: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val languageMode: LanguageMode = LanguageMode.SYSTEM,
    val gridColumns: Int = 3,
    val favoriteFilters: Set<String> = emptySet(),
    val hiddenAlbumIds: Set<Long> = emptySet(),
    val showHiddenAlbums: Boolean = false,
    val createdAlbumNames: Set<String> = emptySet(),
    val folderSortField: FolderSortField = FolderSortField.DATE_TAKEN,
    val folderSortAscending: Boolean = false,
    val jpegQuality: Int = 95,
    val isSyncingInBackground: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val hasMediaAccess: Boolean = false,
    val isPartialAccess: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val selectedAlbumIds: Set<Long> = emptySet(),
    val backStack: List<AppScreen> = listOf(AppScreen.Home),
    val homeTabPage: Int = 0,
    val infoPhoto: PhotoItem? = null,
    val infoMetadata: PhotoExifMetadata? = null,
    val deleteConfirmation: DeleteConfirmationRequest? = null,
) {
    val currentScreen: AppScreen get() = backStack.lastOrNull() ?: AppScreen.Home
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val isAlbumSelectionMode: Boolean get() = selectedAlbumIds.isNotEmpty()
    val hiddenAlbumCount: Int get() = hiddenAlbumIds.size
}

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaRepo = MediaStoreRepository(application)
    private val settingsRepo = SettingsRepository(application)

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GalleryEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<GalleryEvent> = _events.asSharedFlow()

    private var refreshJob: Job? = null
    private var pendingRefresh: Boolean = false
    private var mediaObserverJob: Job? = null
    private var mediaObserverRegistered: Boolean = false
    private var lastSyncTimestampMs: Long = 0L

    private val mediaContentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            if (!_uiState.value.hasMediaAccess) return
            mediaObserverJob?.cancel()
            mediaObserverJob = viewModelScope.launch {
                delay(350L)
                refreshLibrary()
            }
        }
    }

    init {
        viewModelScope.launch {
            settingsRepo.themeModeFlow.collectLatest { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            settingsRepo.languageModeFlow.collectLatest { lang ->
                _uiState.update { it.copy(languageMode = lang) }
            }
        }
        viewModelScope.launch {
            settingsRepo.gridColumnsFlow.collectLatest { cols ->
                _uiState.update { it.copy(gridColumns = cols) }
            }
        }
        viewModelScope.launch {
            settingsRepo.favoriteFiltersFlow.collectLatest { favs ->
                _uiState.update { it.copy(favoriteFilters = favs) }
            }
        }
        viewModelScope.launch {
            settingsRepo.hiddenAlbumIdsFlow.collectLatest { hiddenIds ->
                _uiState.update { state ->
                    recomputeDerivedCollections(state.copy(hiddenAlbumIds = hiddenIds))
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.createdAlbumsFlow.collectLatest { created ->
                _uiState.update { state ->
                    recomputeDerivedCollections(state.copy(createdAlbumNames = created))
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.folderSortFieldFlow.collectLatest { field ->
                _uiState.update { state ->
                    recomputeDerivedCollections(state.copy(folderSortField = field))
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.folderSortAscendingFlow.collectLatest { asc ->
                _uiState.update { state ->
                    recomputeDerivedCollections(state.copy(folderSortAscending = asc))
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.jpegQualityFlow.collectLatest { quality ->
                _uiState.update { it.copy(jpegQuality = quality) }
            }
        }
    }

    private fun registerMediaObserverIfNeeded() {
        if (mediaObserverRegistered) return
        val resolver = getApplication<Application>().contentResolver
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaContentObserver,
            )
            resolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaContentObserver,
            )
            resolver.registerContentObserver(
                MediaStore.Files.getContentUri("external"),
                true,
                mediaContentObserver,
            )
            mediaObserverRegistered = true
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (mediaObserverRegistered) {
            runCatching {
                getApplication<Application>().contentResolver.unregisterContentObserver(mediaContentObserver)
            }
            mediaObserverRegistered = false
        }
    }

    fun onPermissionsUpdated(hasFullOrPartial: Boolean, isPartial: Boolean, fromResume: Boolean = false) {
        val prevAccess = _uiState.value.hasMediaAccess
        val prevIsPartial = _uiState.value.isPartialAccess
        _uiState.update {
            it.copy(
                hasMediaAccess = hasFullOrPartial,
                isPartialAccess = isPartial,
            )
        }
        if (hasFullOrPartial) {
            registerMediaObserverIfNeeded()
            val now = System.currentTimeMillis()
            val shouldSync = !prevAccess ||
                prevIsPartial != isPartial ||
                !_uiState.value.hasLoadedOnce ||
                (fromResume && now - lastSyncTimestampMs > 350L)
            if (shouldSync) {
                refreshLibrary()
            }
        }
    }

    fun refreshLibrary() {
        if (!_uiState.value.hasMediaAccess) return
        // Non-starving conflated refresh: let an active scan finish, then run one catch-up scan if needed
        if (refreshJob?.isActive == true) {
            pendingRefresh = true
            return
        }
        refreshJob = viewModelScope.launch {
            do {
                pendingRefresh = false
                lastSyncTimestampMs = System.currentTimeMillis()
                _uiState.update { it.copy(isSyncingInBackground = true) }
                mediaRepo.streamAllPhotos().collect { photos ->
                    _uiState.update { state ->
                        recomputeDerivedCollections(
                            state.copy(
                                allPhotos = photos,
                                hasLoadedOnce = true,
                            )
                        )
                    }
                    val current = _uiState.value
                    val coverItems = current.albums.take(12).mapNotNull { it.photos.firstOrNull() }
                    prewarmVisibleThumbnails(photos.take(24) + coverItems)
                }
            } while (pendingRefresh)
            _uiState.update { it.copy(isSyncingInBackground = false, hasLoadedOnce = true) }
        }
    }

    private fun prewarmVisibleThumbnails(items: List<PhotoItem>) {
        if (items.isEmpty()) return
        val app = getApplication<Application>()
        val loader = app.imageLoader
        for (item in items.distinctBy { it.id }) {
            loader.enqueue(
                ImageRequest.Builder(app)
                    .data(item)
                    .size(360)
                    .build()
            )
        }
    }

    fun toggleRawFilter() {
        _uiState.update { state ->
            recomputeDerivedCollections(
                state.copy(
                    rawOnlyFilter = !state.rawOnlyFilter,
                    selectedIds = emptySet(),
                )
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch { settingsRepo.setLanguageMode(mode) }
    }

    fun toggleFavoriteFilter(filterName: String) {
        viewModelScope.launch { settingsRepo.toggleFavoriteFilter(filterName) }
    }

    fun setFolderSortField(field: FolderSortField) {
        val current = _uiState.value
        val nextAsc = if (current.folderSortField == field) {
            !current.folderSortAscending
        } else {
            field == FolderSortField.NAME
        }
        viewModelScope.launch {
            settingsRepo.setFolderSortField(field)
            settingsRepo.setFolderSortAscending(nextAsc)
        }
    }

    fun toggleFolderSortDirection() {
        val nextAsc = !_uiState.value.folderSortAscending
        viewModelScope.launch {
            settingsRepo.setFolderSortAscending(nextAsc)
        }
    }

    fun setJpegQuality(qualityPercent: Int) {
        viewModelScope.launch {
            settingsRepo.setJpegQuality(qualityPercent)
        }
    }

    fun cycleGridColumns() {
        val next = when (_uiState.value.gridColumns) {
            2 -> 3
            3 -> 4
            4 -> 5
            else -> 2
        }
        viewModelScope.launch { settingsRepo.setGridColumns(next) }
    }

    fun toggleSelection(id: Long) {
        _uiState.update { state ->
            val next = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(selectedIds = next)
        }
    }

    fun addSelection(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        _uiState.update { state ->
            state.copy(selectedIds = state.selectedIds + ids)
        }
    }

    fun toggleSelectAll(scopeIds: List<Long>) {
        if (scopeIds.isEmpty()) return
        _uiState.update { state ->
            val allSelected = scopeIds.all { it in state.selectedIds }
            val next = if (allSelected) {
                state.selectedIds - scopeIds.toSet()
            } else {
                state.selectedIds + scopeIds
            }
            state.copy(selectedIds = next)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    fun toggleAlbumSelection(bucketId: Long) {
        _uiState.update { state ->
            val next = if (bucketId in state.selectedAlbumIds) {
                state.selectedAlbumIds - bucketId
            } else {
                state.selectedAlbumIds + bucketId
            }
            state.copy(selectedAlbumIds = next)
        }
    }

    fun clearAlbumSelection() {
        _uiState.update { it.copy(selectedAlbumIds = emptySet()) }
    }

    fun deleteSelectedAlbums() {
        val selectedAlbums = _uiState.value.albums.filter { it.bucketId in _uiState.value.selectedAlbumIds }
        if (selectedAlbums.isEmpty()) return
        val photosToDelete = selectedAlbums.flatMap { it.photos }.distinctBy { it.id }
        val albumNames = selectedAlbums.map { it.name }
        val userCreatedNames = selectedAlbums.filter { it.isUserCreated }.map { it.name }
        launchDeleteFlow(
            photos = photosToDelete,
            albumNames = albumNames,
            userCreatedAlbumNames = userCreatedNames,
            isAlbumDelete = true,
        )
    }

    fun createNewFolderInPictures(rawName: String, createdMessage: String) {
        viewModelScope.launch {
            mediaRepo.createPicturesFolder(rawName)
                .onSuccess { safeName ->
                    settingsRepo.addCreatedAlbum(safeName)
                    _events.tryEmit(GalleryEvent.ShowMessage(createdMessage))
                }
                .onFailure { err ->
                    _events.tryEmit(GalleryEvent.ShowMessage(err.localizedMessage ?: "Failed to create folder"))
                }
        }
    }

    fun hideSelectedAlbums() {
        val ids = _uiState.value.selectedAlbumIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            settingsRepo.hideAlbums(ids)
            clearAlbumSelection()
        }
    }

    fun unhideSelectedAlbums() {
        val ids = _uiState.value.selectedAlbumIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            settingsRepo.unhideAlbums(ids)
            clearAlbumSelection()
        }
    }

    fun setShowHiddenAlbums(show: Boolean) {
        _uiState.update { state ->
            recomputeDerivedCollections(
                state.copy(
                    showHiddenAlbums = show,
                    selectedAlbumIds = emptySet(),
                )
            )
        }
    }

    fun copySelectedAlbumsToPictures(targetFolderName: String, doneMessage: (Int, String) -> String) {
        val selectedAlbums = _uiState.value.albums.filter { it.bucketId in _uiState.value.selectedAlbumIds }
        if (selectedAlbums.isEmpty()) return
        val items = selectedAlbums.flatMap { it.photos }
        viewModelScope.launch {
            val safeName = mediaRepo.createPicturesFolder(targetFolderName).getOrNull()
            if (safeName == null) {
                _events.tryEmit(GalleryEvent.ShowMessage("Invalid folder name"))
                return@launch
            }
            settingsRepo.addCreatedAlbum(safeName)
            if (items.isEmpty()) {
                clearAlbumSelection()
                _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(0, safeName)))
                return@launch
            }
            mediaRepo.copyMediaToPicturesFolder(items, safeName)
                .onSuccess { copied ->
                    clearAlbumSelection()
                    refreshLibrary()
                    _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                }
                .onFailure { err ->
                    _events.tryEmit(GalleryEvent.ShowMessage(err.localizedMessage ?: "Copy failed"))
                }
        }
    }

    fun moveSelectedAlbumsToPictures(targetFolderName: String, doneMessage: (Int, String) -> String) {
        val selectedAlbums = _uiState.value.albums.filter { it.bucketId in _uiState.value.selectedAlbumIds }
        if (selectedAlbums.isEmpty()) return
        val items = selectedAlbums.flatMap { it.photos }
        val emptyCreatedNames = selectedAlbums.filter { it.isUserCreated || it.photos.isEmpty() }.map { it.name }
        viewModelScope.launch {
            val safeName = mediaRepo.createPicturesFolder(targetFolderName).getOrNull()
            if (safeName == null) {
                _events.tryEmit(GalleryEvent.ShowMessage("Invalid folder name"))
                return@launch
            }
            settingsRepo.addCreatedAlbum(safeName)
            if (emptyCreatedNames.isNotEmpty()) {
                settingsRepo.removeCreatedAlbums(emptyCreatedNames.filter { !it.equals(safeName, ignoreCase = true) })
            }
            if (items.isEmpty()) {
                clearAlbumSelection()
                _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(0, safeName)))
                return@launch
            }
            val copyResult = mediaRepo.copyMediaToPicturesFolder(items, safeName)
            copyResult.onSuccess { copied ->
                when (val delRes = mediaRepo.deletePhotos(items.map { it.uri }.also { retryDeleteUris = it })) {
                    is DeleteResult.Deleted -> {
                        clearAlbumSelection()
                        refreshLibrary()
                        _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                    }
                    is DeleteResult.RequiresConfirmation -> {
                        _events.tryEmit(GalleryEvent.LaunchDeleteConfirmation(delRes.intentSender))
                    }
                    is DeleteResult.Error -> {
                        clearAlbumSelection()
                        refreshLibrary()
                        _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                    }
                }
            }.onFailure { err ->
                _events.tryEmit(GalleryEvent.ShowMessage(err.localizedMessage ?: "Move failed"))
            }
        }
    }

    fun copyPhotosToPictures(
        photos: List<PhotoItem>,
        targetFolderName: String,
        doneMessage: (Int, String) -> String,
    ) {
        if (photos.isEmpty()) return
        viewModelScope.launch {
            val safeName = mediaRepo.createPicturesFolder(targetFolderName).getOrNull()
            if (safeName == null) {
                _events.tryEmit(GalleryEvent.ShowMessage("Invalid folder name"))
                return@launch
            }
            settingsRepo.addCreatedAlbum(safeName)
            mediaRepo.copyMediaToPicturesFolder(photos, safeName)
                .onSuccess { copied ->
                    clearSelection()
                    refreshLibrary()
                    _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                }
                .onFailure { err ->
                    _events.tryEmit(GalleryEvent.ShowMessage(err.localizedMessage ?: "Copy failed"))
                }
        }
    }

    fun movePhotosToPictures(
        photos: List<PhotoItem>,
        targetFolderName: String,
        doneMessage: (Int, String) -> String,
    ) {
        if (photos.isEmpty()) return
        viewModelScope.launch {
            val safeName = mediaRepo.createPicturesFolder(targetFolderName).getOrNull()
            if (safeName == null) {
                _events.tryEmit(GalleryEvent.ShowMessage("Invalid folder name"))
                return@launch
            }
            settingsRepo.addCreatedAlbum(safeName)
            val copyResult = mediaRepo.copyMediaToPicturesFolder(photos, safeName)
            copyResult.onSuccess { copied ->
                val deletableUris = photos.filter { it.bucketId != -1L }.map { it.uri }
                if (deletableUris.isEmpty()) {
                    clearSelection()
                    refreshLibrary()
                    _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                    return@onSuccess
                }
                when (val delRes = mediaRepo.deletePhotos(deletableUris.also { retryDeleteUris = it })) {
                    is DeleteResult.Deleted -> {
                        clearSelection()
                        refreshLibrary()
                        _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                    }
                    is DeleteResult.RequiresConfirmation -> {
                        refreshLibrary()
                        _events.tryEmit(GalleryEvent.LaunchDeleteConfirmation(delRes.intentSender))
                    }
                    is DeleteResult.Error -> {
                        clearSelection()
                        refreshLibrary()
                        _events.tryEmit(GalleryEvent.ShowMessage(doneMessage(copied, safeName)))
                    }
                }
            }.onFailure { err ->
                _events.tryEmit(GalleryEvent.ShowMessage(err.localizedMessage ?: "Move failed"))
            }
        }
    }

    fun setHomeTabPage(page: Int) {
        val safePage = page.coerceIn(0, 1)
        if (_uiState.value.homeTabPage == safePage) return
        _uiState.update { it.copy(homeTabPage = safePage) }
    }

    fun openAlbumAt(index: Int) {
        val albums = _uiState.value.albums
        if (albums.isEmpty()) return
        val safeIdx = index.coerceIn(0, albums.lastIndex)
        val bucketId = albums[safeIdx].bucketId
        _uiState.update { state ->
            state.copy(
                homeTabPage = 1,
                selectedIds = emptySet(),
                selectedAlbumIds = emptySet(),
                backStack = state.backStack + AppScreen.AlbumPager(safeIdx, bucketId),
            )
        }
    }

    fun updateCurrentAlbumPage(index: Int, bucketId: Long) {
        _uiState.update { state ->
            val lastAlbumPos = state.backStack.indexOfLast { it is AppScreen.AlbumPager }
            if (lastAlbumPos < 0) return@update state
            val current = state.backStack[lastAlbumPos] as AppScreen.AlbumPager
            if (current.initialIndex == index && current.bucketId == bucketId) return@update state
            val mutable = state.backStack.toMutableList()
            mutable[lastAlbumPos] = AppScreen.AlbumPager(index, bucketId)
            state.copy(backStack = mutable)
        }
    }

    fun openViewer(photos: List<PhotoItem>, index: Int) {
        if (photos.isEmpty()) return
        val safeIdx = index.coerceIn(0, photos.lastIndex)
        val selected = photos[safeIdx]
        if (selected.isVideo) {
            openVideoPlayer(selected)
            return
        }
        lastViewerPage = safeIdx
        _uiState.update { state ->
            state.copy(
                selectedIds = emptySet(),
                backStack = state.backStack + AppScreen.Viewer(photos, safeIdx),
            )
        }
    }

    fun openVideoPlayer(photo: PhotoItem) {
        _uiState.update { state ->
            state.copy(
                selectedIds = emptySet(),
                backStack = state.backStack + AppScreen.VideoPlayer(photo),
            )
        }
    }

    fun openExternalUri(uri: Uri, openDirectlyInEditor: Boolean = false) {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) {
                mediaRepo.buildPhotoItemFromExternalUri(uri)
            }
            _uiState.update { state ->
                val target = when {
                    item.isVideo -> AppScreen.VideoPlayer(item)
                    openDirectlyInEditor -> AppScreen.Editor(item)
                    else -> AppScreen.Viewer(listOf(item), 0)
                }
                state.copy(backStack = state.backStack + target)
            }
        }
    }

    fun openExternalCollageUris(uris: List<Uri>) {
        if (uris.size < 2) return
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                uris.take(9).map { mediaRepo.buildPhotoItemFromExternalUri(it) }
            }
            _uiState.update { state ->
                state.copy(
                    selectedIds = emptySet(),
                    backStack = state.backStack + AppScreen.Collage(items),
                )
            }
        }
    }

    fun openCollageFromSelected() {
        val selected = _uiState.value.allPhotos.filter { it.id in _uiState.value.selectedIds && !it.isVideo }
        if (selected.size < 2) return
        _uiState.update { state ->
            state.copy(
                selectedIds = emptySet(),
                backStack = state.backStack + AppScreen.Collage(selected.take(9)),
            )
        }
    }

    private var lastViewerPage: Int = 0

    fun openEditor(photo: PhotoItem) {
        if (photo.isVideo) {
            openVideoPlayer(photo)
            return
        }
        _uiState.update { state ->
            val syncedStack = if (state.backStack.lastOrNull() is AppScreen.Viewer) {
                val viewer = state.backStack.last() as AppScreen.Viewer
                val exactIdx = viewer.photos.indexOfFirst { it.id == photo.id || it.uri == photo.uri }
                val safeIdx = when {
                    exactIdx >= 0 -> exactIdx
                    viewer.photos.isNotEmpty() -> lastViewerPage.coerceIn(0, viewer.photos.lastIndex)
                    else -> 0
                }
                if (safeIdx != viewer.initialIndex) {
                    state.backStack.dropLast(1) + viewer.copy(initialIndex = safeIdx)
                } else {
                    state.backStack
                }
            } else {
                state.backStack
            }
            state.copy(backStack = syncedStack + AppScreen.Editor(photo))
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            if (state.infoPhoto != null) {
                state.copy(infoPhoto = null, infoMetadata = null)
            } else if (state.selectedIds.isNotEmpty()) {
                state.copy(selectedIds = emptySet())
            } else if (state.selectedAlbumIds.isNotEmpty()) {
                state.copy(selectedAlbumIds = emptySet())
            } else if (state.backStack.size > 1) {
                state.copy(backStack = state.backStack.dropLast(1))
            } else {
                state
            }
        }
    }

    fun updateViewerPage(index: Int) {
        lastViewerPage = index
    }

    fun onPhotoSavedFromEditor(message: String, savedUri: Uri? = null) {
        if (savedUri == null) {
            refreshLibrary()
            viewModelScope.launch {
                delay(500L)
                refreshLibrary()
            }
            _uiState.update { state ->
                val trimmed = if (
                    (state.backStack.lastOrNull() is AppScreen.Editor || state.backStack.lastOrNull() is AppScreen.Collage) &&
                    state.backStack.size > 1
                ) {
                    state.backStack.dropLast(1)
                } else {
                    state.backStack
                }
                state.copy(backStack = trimmed)
            }
            _events.tryEmit(GalleryEvent.ShowMessage(message))
            return
        }

        viewModelScope.launch {
            val savedItem = withContext(Dispatchers.IO) {
                mediaRepo.queryPhotoByUri(savedUri) ?: mediaRepo.buildPhotoItemFromExternalUri(savedUri)
            }
            _uiState.update { state ->
                val top = state.backStack.lastOrNull()
                val editedPhoto = (top as? AppScreen.Editor)?.photo
                val trimmed = if (
                    (top is AppScreen.Editor || top is AppScreen.Collage) &&
                    state.backStack.size > 1
                ) {
                    state.backStack.dropLast(1)
                } else {
                    state.backStack
                }

                // Immediately insert the newly saved item into the gallery list so Home/Folders stay fresh
                val updatedAll = (listOf(savedItem) + state.allPhotos.filterNot {
                    it.id == savedItem.id || it.uri == savedItem.uri
                })

                // Navigate directly to the newly saved edited photo / collage in the Viewer
                val newStack = if (top is AppScreen.Collage) {
                    lastViewerPage = 0
                    trimmed + AppScreen.Viewer(listOf(savedItem), 0)
                } else {
                    val under = trimmed.lastOrNull()
                    if (under is AppScreen.Viewer && under.photos.isNotEmpty()) {
                        val cleaned = under.photos.filterNot {
                            it.id == savedItem.id || it.uri == savedItem.uri
                        }
                        val origIdx = editedPhoto?.let { orig ->
                            cleaned.indexOfFirst { it.id == orig.id || it.uri == orig.uri }
                        } ?: -1
                        val insertAt = when {
                            origIdx >= 0 -> origIdx
                            else -> 0
                        }
                        val updatedViewerPhotos = cleaned.toMutableList().apply {
                            add(insertAt, savedItem)
                        }
                        lastViewerPage = insertAt
                        trimmed.dropLast(1) + AppScreen.Viewer(updatedViewerPhotos, insertAt)
                    } else {
                        lastViewerPage = 0
                        trimmed + AppScreen.Viewer(listOf(savedItem), 0)
                    }
                }

                recomputeDerivedCollections(
                    state.copy(
                        allPhotos = updatedAll,
                        backStack = newStack,
                    )
                )
            }
            _events.tryEmit(GalleryEvent.ShowMessage(message))
            refreshLibrary()
            delay(500L)
            refreshLibrary()
        }
    }

    fun showPhotoInfo(photo: PhotoItem) {
        _uiState.update { it.copy(infoPhoto = photo, infoMetadata = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val meta = RawSupport.readExifMetadata(getApplication(), photo)
            _uiState.update { state ->
                if (state.infoPhoto?.id == photo.id) {
                    state.copy(infoMetadata = meta)
                } else {
                    state
                }
            }
        }
    }

    fun dismissPhotoInfo() {
        _uiState.update { it.copy(infoPhoto = null, infoMetadata = null) }
    }

    fun shareSelected() {
        val selected = _uiState.value.allPhotos.filter { it.id in _uiState.value.selectedIds }
        if (selected.isEmpty()) return
        sharePhotos(selected)
        clearSelection()
    }

    fun sharePhotos(photos: List<PhotoItem>) {
        if (photos.isEmpty()) return
        val mime = if (photos.size == 1) photos.first().mimeType else "image/*"
        _events.tryEmit(GalleryEvent.SharePhotos(photos.map { it.uri }, mime))
    }

    private var pendingDeletePhotos: List<PhotoItem> = emptyList()
    private var pendingDeleteAlbumNames: List<String> = emptyList()
    private var isDeleteDispatchActive: Boolean = false
    // Android 10: URI yang harus dihapus ulang setelah pengguna memberi izin
    private var retryDeleteUris: List<Uri> = emptyList()

    fun deleteSelected() {
        val selected = _uiState.value.allPhotos.filter { it.id in _uiState.value.selectedIds }
        if (selected.isEmpty()) return
        deletePhotos(selected)
    }

    fun deletePhotos(photos: List<PhotoItem>) {
        if (photos.isEmpty()) return
        launchDeleteFlow(
            photos = photos.distinctBy { it.id },
            albumNames = emptyList(),
            userCreatedAlbumNames = emptyList(),
            isAlbumDelete = false,
        )
    }

    private fun launchDeleteFlow(
        photos: List<PhotoItem>,
        albumNames: List<String>,
        userCreatedAlbumNames: List<String>,
        isAlbumDelete: Boolean,
    ) {
        if (isDeleteDispatchActive) return
        if (photos.isEmpty()) {
            pendingDeleteAlbumNames = userCreatedAlbumNames
            _uiState.update { state ->
                state.copy(
                    deleteConfirmation = DeleteConfirmationRequest(
                        photos = emptyList(),
                        albumNames = albumNames,
                        isAlbumDelete = isAlbumDelete,
                        isDeleting = false,
                    )
                )
            }
            return
        }

        isDeleteDispatchActive = true
        viewModelScope.launch {
            val needsSystemPrompt = withContext(Dispatchers.IO) {
                mediaRepo.needsSystemDeleteConfirmation(photos.map { it.uri })
            }
            if (needsSystemPrompt) {
                pendingDeletePhotos = photos
                pendingDeleteAlbumNames = userCreatedAlbumNames
                when (val res = mediaRepo.deletePhotos(photos.map { it.uri }.also { retryDeleteUris = it })) {
                    is DeleteResult.RequiresConfirmation -> {
                        _uiState.update { it.copy(deleteConfirmation = null) }
                        _events.tryEmit(GalleryEvent.LaunchDeleteConfirmation(res.intentSender))
                    }
                    is DeleteResult.Deleted -> {
                        if (userCreatedAlbumNames.isNotEmpty()) {
                            settingsRepo.removeCreatedAlbums(userCreatedAlbumNames)
                        }
                        applyDeletedPhotosState(photos)
                        isDeleteDispatchActive = false
                        pendingDeletePhotos = emptyList()
                        pendingDeleteAlbumNames = emptyList()
                        refreshLibrary()
                        val msg = if (isIndonesianMode()) {
                            "${photos.size} item dihapus"
                        } else {
                            "Deleted ${photos.size} item(s)"
                        }
                        _events.tryEmit(GalleryEvent.ShowMessage(msg))
                    }
                    is DeleteResult.Error -> {
                        isDeleteDispatchActive = false
                        pendingDeletePhotos = emptyList()
                        pendingDeleteAlbumNames = emptyList()
                        _uiState.update { it.copy(deleteConfirmation = null) }
                        _events.tryEmit(GalleryEvent.ShowMessage(res.message))
                    }
                }
            } else {
                isDeleteDispatchActive = false
                pendingDeleteAlbumNames = userCreatedAlbumNames
                _uiState.update { state ->
                    state.copy(
                        deleteConfirmation = DeleteConfirmationRequest(
                            photos = photos,
                            albumNames = albumNames,
                            isAlbumDelete = isAlbumDelete,
                            isDeleting = false,
                        )
                    )
                }
            }
        }
    }

    fun dismissDeleteConfirmation() {
        val current = _uiState.value.deleteConfirmation ?: return
        if (current.isDeleting || isDeleteDispatchActive) return
        pendingDeletePhotos = emptyList()
        pendingDeleteAlbumNames = emptyList()
        _uiState.update { it.copy(deleteConfirmation = null) }
    }

    fun confirmDeleteRequest() {
        val req = _uiState.value.deleteConfirmation ?: return
        if (req.isDeleting || isDeleteDispatchActive) return
        isDeleteDispatchActive = true

        val userAlbumNames = pendingDeleteAlbumNames
        val photosToDelete = req.photos
        pendingDeletePhotos = photosToDelete

        if (photosToDelete.isEmpty()) {
            // Empty user-created album removal
            viewModelScope.launch {
                if (userAlbumNames.isNotEmpty()) {
                    settingsRepo.removeCreatedAlbums(userAlbumNames)
                }
                isDeleteDispatchActive = false
                pendingDeletePhotos = emptyList()
                pendingDeleteAlbumNames = emptyList()
                _uiState.update { it.copy(deleteConfirmation = null, selectedAlbumIds = emptySet()) }
                refreshLibrary()
                _events.tryEmit(
                    GalleryEvent.ShowMessage(
                        if (isIndonesianMode()) "Album dihapus" else "Album deleted"
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(deleteConfirmation = req.copy(isDeleting = true))
        }

        viewModelScope.launch {
            when (val res = mediaRepo.deletePhotos(photosToDelete.map { it.uri }.also { retryDeleteUris = it })) {
                is DeleteResult.Deleted -> {
                    if (userAlbumNames.isNotEmpty()) {
                        settingsRepo.removeCreatedAlbums(userAlbumNames)
                    }
                    applyDeletedPhotosState(photosToDelete)
                    isDeleteDispatchActive = false
                    pendingDeletePhotos = emptyList()
                    pendingDeleteAlbumNames = emptyList()
                    refreshLibrary()
                    val msg = if (isIndonesianMode()) {
                        "${photosToDelete.size} item dihapus"
                    } else {
                        "Deleted ${photosToDelete.size} item(s)"
                    }
                    _events.tryEmit(GalleryEvent.ShowMessage(msg))
                }
                is DeleteResult.RequiresConfirmation -> {
                    // Dismiss in-app overlay first and let the frame settle before invoking
                    // Android's OS permission prompt so two panels never overlap.
                    _uiState.update { it.copy(deleteConfirmation = null) }
                    kotlinx.coroutines.delay(60L)
                    _events.tryEmit(GalleryEvent.LaunchDeleteConfirmation(res.intentSender))
                }
                is DeleteResult.Error -> {
                    isDeleteDispatchActive = false
                    pendingDeletePhotos = emptyList()
                    pendingDeleteAlbumNames = emptyList()
                    _uiState.update { it.copy(deleteConfirmation = null) }
                    _events.tryEmit(GalleryEvent.ShowMessage(res.message))
                }
            }
        }
    }

    fun onDeleteConfirmedResult(ok: Boolean) {
        val uris = retryDeleteUris
        // Android 10 hanya memberi izin; penghapusan harus dijalankan lagi (bisa per file)
        if (ok && android.os.Build.VERSION.SDK_INT == android.os.Build.VERSION_CODES.Q && uris.isNotEmpty()) {
            viewModelScope.launch {
                when (val res = mediaRepo.deletePhotos(uris)) {
                    is DeleteResult.RequiresConfirmation ->
                        _events.tryEmit(GalleryEvent.LaunchDeleteConfirmation(res.intentSender))
                    is DeleteResult.Deleted -> finishDeleteConfirmation(true)
                    is DeleteResult.Error -> {
                        finishDeleteConfirmation(false)
                        _events.tryEmit(GalleryEvent.ShowMessage(res.message))
                    }
                }
            }
            return
        }
        finishDeleteConfirmation(ok)
    }

    private fun finishDeleteConfirmation(ok: Boolean) {
        retryDeleteUris = emptyList()
        val photos = pendingDeletePhotos
        val albumNames = pendingDeleteAlbumNames
        isDeleteDispatchActive = false
        pendingDeletePhotos = emptyList()
        pendingDeleteAlbumNames = emptyList()
        _uiState.update { it.copy(deleteConfirmation = null) }

        if (ok) {
            if (albumNames.isNotEmpty()) {
                viewModelScope.launch { settingsRepo.removeCreatedAlbums(albumNames) }
            }
            if (photos.isNotEmpty()) {
                applyDeletedPhotosState(photos)
            } else {
                clearSelection()
                clearAlbumSelection()
            }
            refreshLibrary()
            val msg = if (isIndonesianMode()) {
                if (photos.size > 1) "${photos.size} item dihapus" else "Terhapus"
            } else {
                if (photos.size > 1) "Deleted ${photos.size} item(s)" else "Deleted"
            }
            _events.tryEmit(GalleryEvent.ShowMessage(msg))
        } else {
            // Sebagian file mungkin sudah terhapus sebelum dibatalkan/gagal
            refreshLibrary()
        }
    }

    private fun applyDeletedPhotosState(deletedPhotos: List<PhotoItem>) {
        val deletedIds = deletedPhotos.map { it.id }.toSet()
        val deletedUris = deletedPhotos.map { it.uri }.toSet()
        _uiState.update { state ->
            val remainingAll = state.allPhotos.filterNot { it.id in deletedIds || it.uri in deletedUris }
            val updatedStack = state.backStack.mapNotNull { screen ->
                when (screen) {
                    is AppScreen.Viewer -> {
                        val remainingViewer = screen.photos.filterNot {
                            it.id in deletedIds || it.uri in deletedUris
                        }
                        if (remainingViewer.isEmpty()) {
                            lastViewerPage = 0
                            null
                        } else {
                            val currentIdx = lastViewerPage.coerceIn(0, screen.photos.lastIndex)
                            val deletedBefore = screen.photos.take(currentIdx).count {
                                it.id in deletedIds || it.uri in deletedUris
                            }
                            val nextIdx = (currentIdx - deletedBefore).coerceIn(0, remainingViewer.lastIndex)
                            lastViewerPage = nextIdx
                            screen.copy(photos = remainingViewer, initialIndex = nextIdx)
                        }
                    }
                    else -> screen
                }
            }.ifEmpty { listOf(AppScreen.Home) }

            recomputeDerivedCollections(
                state.copy(
                    allPhotos = remainingAll,
                    selectedIds = state.selectedIds - deletedIds,
                    selectedAlbumIds = emptySet(),
                    backStack = updatedStack,
                    deleteConfirmation = null,
                )
            )
        }
    }

    private fun isIndonesianMode(): Boolean {
        return when (_uiState.value.languageMode) {
            LanguageMode.INDONESIAN -> true
            LanguageMode.ENGLISH -> false
            LanguageMode.SYSTEM -> java.util.Locale.getDefault().language == "in" ||
                java.util.Locale.getDefault().language == "id"
        }
    }

    private fun recomputeDerivedCollections(state: GalleryUiState): GalleryUiState {
        val visiblePhotos = if (state.showHiddenAlbums) {
            state.allPhotos
        } else {
            state.allPhotos.filterNot { it.bucketId in state.hiddenAlbumIds }
        }
        val filtered = if (state.rawOnlyFilter) visiblePhotos.filter { it.isRaw } else visiblePhotos
        val groups = buildGroups(filtered)
        val albums = mediaRepo.buildAlbumFolders(
            photos = state.allPhotos,
            createdFolderNames = state.createdAlbumNames,
            hiddenBucketIds = state.hiddenAlbumIds,
            showHidden = state.showHiddenAlbums,
            sortField = state.folderSortField,
            sortAscending = state.folderSortAscending,
        )
        val rawCount = visiblePhotos.count { it.isRaw }
        val updatedStack = reconcileBackStack(state.backStack, visiblePhotos, albums)
        return state.copy(
            photoGroups = groups,
            albums = albums,
            rawCount = rawCount,
            backStack = updatedStack,
        )
    }

    private fun buildGroups(photos: List<PhotoItem>): List<PhotoGroup> {
        if (photos.isEmpty()) return emptyList()
        return photos.groupBy { it.dateGroupLabel }
            .map { (label, items) -> PhotoGroup(label, items) }
    }

    private fun reconcileBackStack(
        stack: List<AppScreen>,
        latestPhotos: List<PhotoItem>,
        latestAlbums: List<AlbumFolder>,
    ): List<AppScreen> {
        if (stack.size <= 1) return stack
        val photoMap = latestPhotos.associateBy { it.id }
        return stack.mapNotNull { screen ->
            when (screen) {
                AppScreen.Home -> AppScreen.Home
                is AppScreen.AlbumPager -> {
                    if (latestAlbums.isEmpty()) {
                        null
                    } else {
                        val matchedIdx = screen.bucketId?.let { id ->
                            latestAlbums.indexOfFirst { it.bucketId == id }.takeIf { it >= 0 }
                        } ?: screen.initialIndex.coerceIn(0, latestAlbums.lastIndex)
                        AppScreen.AlbumPager(matchedIdx, latestAlbums[matchedIdx].bucketId)
                    }
                }
                is AppScreen.Viewer -> {
                    val updated = screen.photos.mapNotNull { old ->
                        if (old.bucketId == -1L) old else photoMap[old.id]
                    }
                    if (updated.isEmpty()) null
                    else AppScreen.Viewer(updated, screen.initialIndex.coerceIn(0, updated.lastIndex))
                }
                is AppScreen.Editor -> screen
                is AppScreen.Collage -> screen
                is AppScreen.VideoPlayer -> screen
            }
        }.ifEmpty { listOf(AppScreen.Home) }
    }
}
