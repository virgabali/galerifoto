package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExportFormat
import com.example.data.LocalAppStrings
import com.example.data.MediaStoreRepository
import com.example.data.PhotoItem
import com.example.editor.CollageAspectRatio
import com.example.editor.CollageEngine
import com.example.editor.CollageExportResolution
import com.example.editor.CollageLayout
import com.example.editor.CollageSlotTransform
import com.example.editor.CollageTheme
import com.example.media.RawSupport
import com.example.ui.components.CollageSaveDialog
import com.example.ui.theme.AmberGoldOnPrimary
import com.example.ui.theme.EditorAccentGold
import com.example.ui.theme.EditorDarkCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private data class CollageEntry(
    val id: Long,
    val uri: Uri,
    val bitmap: Bitmap?,
    val isRaw: Boolean = false,
    val rawExtension: String? = null,
    val transform: CollageSlotTransform = CollageSlotTransform.DEFAULT,
)

private enum class CollageRatioOrientation {
    VERTICAL,
    HORIZONTAL,
}

private val VERTICAL_COLLAGE_RATIOS = listOf(
    CollageAspectRatio.PORTRAIT,
    CollageAspectRatio.THREE_FOUR,
    CollageAspectRatio.TWO_THREE,
    CollageAspectRatio.STORY,
)

private val HORIZONTAL_COLLAGE_RATIOS = listOf(
    CollageAspectRatio.FIVE_FOUR,
    CollageAspectRatio.FOUR_THREE,
    CollageAspectRatio.THREE_TWO,
    CollageAspectRatio.LANDSCAPE,
)

@Composable
fun CollageScreen(
    photos: List<PhotoItem>,
    jpegQuality: Int = 95,
    onBack: () -> Unit,
    onSaved: (String, Uri?) -> Unit,
    onMessage: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val mediaRepo = remember(context) { MediaStoreRepository(context) }

    val safePhotos = remember(photos) { photos.take(9) }
    val entries = remember(safePhotos) { mutableStateListOf<CollageEntry>() }
    var nextEntryId by remember(safePhotos) { mutableLongStateOf(0L) }
    var isLoading by remember(safePhotos) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var savingProgressText by remember { mutableStateOf<String?>(null) }

    var selectedLayout by remember { mutableStateOf(CollageLayout.CLASSIC_GRID) }
    var selectedTheme by remember { mutableStateOf(CollageTheme.ROYAL_NAVY) }
    var selectedAspect by remember { mutableStateOf(CollageAspectRatio.PORTRAIT) }
    var spacingFraction by remember { mutableFloatStateOf(0.018f) }
    var cornerRadiusFraction by remember { mutableFloatStateOf(0.24f) }

    var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }
    var swapSourceSlotIndex by remember { mutableStateOf<Int?>(null) }
    var slotMenuIndex by remember { mutableStateOf<Int?>(null) }
    var slotMenuAnchorPx by remember { mutableStateOf(Offset.Zero) }
    var pendingReplaceSlot by remember { mutableStateOf<Int?>(null) }

    // 0: Layout, 1: Ratio, 2: Theme, 3: Frame
    var activeControlTab by rememberSaveable { mutableIntStateOf(0) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var selectedResolution by remember { mutableStateOf(CollageExportResolution.FHD_1080P) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPEG) }

    BackHandler {
        when {
            slotMenuIndex != null -> slotMenuIndex = null
            swapSourceSlotIndex != null -> swapSourceSlotIndex = null
            else -> onBack()
        }
    }

    // Zero-permission Android Photo Picker for replacing an individual collage slot
    val replacePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        val targetIdx = pendingReplaceSlot
        pendingReplaceSlot = null
        if (pickedUri == null || targetIdx == null || targetIdx !in entries.indices) {
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val previewMaxDim = when {
                entries.size <= 4 -> 960
                entries.size <= 6 -> 760
                else -> 640
            }
            val newBmp = withContext(Dispatchers.IO) {
                try {
                    RawSupport.decodeBitmap(
                        context = context,
                        uri = pickedUri,
                        maxDimension = previewMaxDim,
                        isSoftwareMutable = false,
                        isRawHint = false,
                        forceSoftware = true,
                        rawExtensionHint = null,
                    )
                } catch (_: Throwable) {
                    null
                }
            }
            if (newBmp != null && targetIdx in entries.indices) {
                val id = nextEntryId++
                entries[targetIdx] = CollageEntry(
                    id = id,
                    uri = pickedUri,
                    bitmap = newBmp,
                    isRaw = false,
                    rawExtension = null,
                    transform = CollageSlotTransform.DEFAULT,
                )
                selectedSlotIndex = targetIdx
                onMessage(if (s.isIndonesian) "Foto berhasil diganti" else "Photo replaced")
            } else {
                onMessage(if (s.isIndonesian) "Gagal memuat foto baru" else "Failed to load new photo")
            }
        }
    }

    // Safe initial preview decode using software allocator
    LaunchedEffect(safePhotos) {
        isLoading = true
        entries.clear()
        selectedSlotIndex = null
        swapSourceSlotIndex = null
        slotMenuIndex = null
        val previewMaxDim = when {
            safePhotos.size <= 4 -> 960
            safePhotos.size <= 6 -> 760
            else -> 640
        }
        val loaded = withContext(Dispatchers.IO) {
            safePhotos.mapIndexed { idx, item ->
                val bmp = try {
                    RawSupport.decodeBitmap(
                        context = context,
                        uri = item.uri,
                        maxDimension = previewMaxDim,
                        isSoftwareMutable = false,
                        isRawHint = item.isRaw,
                        forceSoftware = true,
                        rawExtensionHint = item.rawExtension,
                    )
                } catch (_: Throwable) {
                    null
                }
                CollageEntry(
                    id = idx.toLong(),
                    uri = item.uri,
                    bitmap = bmp,
                    isRaw = item.isRaw,
                    rawExtension = item.rawExtension,
                    transform = CollageSlotTransform.DEFAULT,
                )
            }
        }
        entries.addAll(loaded)
        nextEntryId = loaded.size.toLong()
        isLoading = false
    }

    fun updateSlotTransform(slotIdx: Int, transform: CollageSlotTransform) {
        if (slotIdx !in entries.indices) return
        entries[slotIdx] = entries[slotIdx].copy(transform = transform.clamped())
    }

    fun removeSlot(slotIdx: Int) {
        if (slotIdx !in entries.indices) return
        if (entries.size <= 2) {
            onMessage(if (s.isIndonesian) "Kolase minimal membutuhkan 2 foto" else "Collage requires at least 2 photos")
            return
        }
        entries.removeAt(slotIdx)
        selectedSlotIndex = null
        swapSourceSlotIndex = null
        slotMenuIndex = null
        onMessage(if (s.isIndonesian) "Foto dihapus dari kolase" else "Photo removed from collage")
    }

    fun exportCollage(resolution: CollageExportResolution, format: ExportFormat) {
        val snapshot = entries.toList()
        if (isSaving || snapshot.size < 2) return
        isSaving = true
        val transformsSnapshot = snapshot.map { it.transform }
        val (outW, outH) = resolution.computeDimensions(selectedAspect)
        savingProgressText = s.collageSavingProgress(resolution.label, 0, snapshot.size)

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                var rendered: Bitmap? = null
                try {
                    rendered = CollageEngine.renderHighResCollageStreaming(
                        slotCount = snapshot.size,
                        layout = selectedLayout,
                        theme = selectedTheme,
                        aspectRatio = selectedAspect,
                        spacingFraction = spacingFraction,
                        cornerRadiusFraction = cornerRadiusFraction,
                        resolution = resolution,
                        slotTransforms = transformsSnapshot,
                        decodeSlotBitmap = { slotIdx, requiredMaxDim ->
                            val entry = snapshot.getOrNull(slotIdx) ?: return@renderHighResCollageStreaming null
                            try {
                                RawSupport.decodeBitmap(
                                    context = context,
                                    uri = entry.uri,
                                    maxDimension = requiredMaxDim,
                                    isSoftwareMutable = false,
                                    isRawHint = entry.isRaw,
                                    forceSoftware = true,
                                    rawExtensionHint = entry.rawExtension,
                                )
                            } catch (_: Throwable) {
                                null
                            }
                        },
                        onProgress = { cur, total ->
                            scope.launch(Dispatchers.Main) {
                                savingProgressText = s.collageSavingProgress(resolution.label, cur, total)
                            }
                        },
                    )
                    mediaRepo.saveBitmapToGallery(
                        bitmap = rendered,
                        sourceName = "Collage",
                        format = format,
                        jpegQuality = jpegQuality,
                    )
                } catch (oom: OutOfMemoryError) {
                    System.gc()
                    Result.failure(
                        IllegalStateException(
                            if (s.isIndonesian) {
                                "Memori tidak cukup untuk resolusi ${resolution.label}. Coba resolusi lebih kecil."
                            } else {
                                "Not enough memory for ${resolution.label}. Try a smaller resolution."
                            },
                            oom,
                        )
                    )
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    if (rendered != null && !rendered.isRecycled) {
                        rendered.recycle()
                    }
                }
            }
            isSaving = false
            savingProgressText = null
            result.onSuccess { savedUri ->
                onSaved(s.collageSavedWithRes(resolution.label, outW, outH), savedUri)
            }.onFailure { err ->
                onMessage(
                    err.localizedMessage ?: if (s.isIndonesian) {
                        "Gagal menyimpan kolase"
                    } else {
                        "Failed to save collage"
                    }
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Only use side dock on wide landscape screens; portrait (phone & tablet) always places menu below photo
        val isSideDock = maxWidth >= 720.dp && maxWidth > maxHeight

        val renderCanvasViewport: @Composable (Modifier) -> Unit = { viewportMod ->
            Box(
                modifier = viewportMod.padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    entries.size < 2 && !isLoading -> {
                        Text(
                            text = s.collageNeedPhotos,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                    isLoading -> {
                        CircularProgressIndicator(color = EditorAccentGold)
                    }
                    else -> {
                        val orderedBitmaps = entries.map { it.bitmap }
                        val orderedTransforms = entries.map { it.transform }

                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val density = LocalDensity.current
                            val maxW = with(density) { maxWidth.toPx() }
                            val maxH = with(density) { maxHeight.toPx() }
                            if (maxW <= 4f || maxH <= 4f) return@BoxWithConstraints

                            val targetRatio = (selectedAspect.widthRatio / selectedAspect.heightRatio)
                                .coerceIn(0.25f, 4f)
                            val boxRatio = maxW / max(1f, maxH)

                            val drawW: Float
                            val drawH: Float
                            if (targetRatio > boxRatio) {
                                drawW = maxW
                                drawH = maxW / targetRatio
                            } else {
                                drawH = maxH
                                drawW = maxH * targetRatio
                            }

                            val drawWdp = with(density) { drawW.toDp() }
                            val drawHdp = with(density) { drawH.toDp() }

                            val latestLayout by rememberUpdatedState(selectedLayout)
                            val latestTheme by rememberUpdatedState(selectedTheme)
                            val latestSpacing by rememberUpdatedState(spacingFraction)
                            val latestDrawW by rememberUpdatedState(drawW)
                            val latestDrawH by rememberUpdatedState(drawH)
                            val latestSwapSource by rememberUpdatedState(swapSourceSlotIndex)

                            var lastTapMs by remember { mutableLongStateOf(0L) }
                            var lastTapSlot by remember { mutableIntStateOf(-1) }

                            Box(
                                modifier = Modifier.size(drawWdp, drawHdp),
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val w = latestDrawW
                                                val h = latestDrawH
                                                if (w <= 1f || h <= 1f || entries.size < 2) return@awaitEachGesture

                                                val useSprockets = latestTheme.hasFilmSprockets ||
                                                    latestLayout == CollageLayout.FILM_STRIP
                                                val slots = CollageEngine.computeSlots(
                                                    layout = latestLayout,
                                                    count = entries.size,
                                                    spacingFraction = latestSpacing,
                                                    hasFilmSprockets = useSprockets,
                                                )

                                                val nx = (down.position.x / w).coerceIn(0f, 1f)
                                                val ny = (down.position.y / h).coerceIn(0f, 1f)
                                                val touchedSlot = slots.indexOfFirst { r ->
                                                    nx in r.left..r.right && ny in r.top..r.bottom
                                                }
                                                if (touchedSlot !in entries.indices) {
                                                    selectedSlotIndex = null
                                                    swapSourceSlotIndex = null
                                                    slotMenuIndex = null
                                                    return@awaitEachGesture
                                                }

                                                var totalDrag = 0f
                                                var hadMultiTouch = false
                                                var longPressFired = false
                                                val touchSlop = viewConfiguration.touchSlop
                                                val activeSlot = touchedSlot
                                                val startPos = down.position

                                                // Detect long press on stationary single finger to open Replace / Swap / Remove menu
                                                val longPressJob: Job = scope.launch {
                                                    delay(viewConfiguration.longPressTimeoutMillis)
                                                    if (!hadMultiTouch && totalDrag <= touchSlop && activeSlot in entries.indices) {
                                                        longPressFired = true
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        selectedSlotIndex = activeSlot
                                                        slotMenuAnchorPx = startPos
                                                        slotMenuIndex = activeSlot
                                                    }
                                                }

                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val pressed = event.changes.filter { it.pressed }
                                                        if (pressed.isEmpty()) break

                                                        if (longPressFired) {
                                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                            continue
                                                        }

                                                        if (pressed.size >= 2) {
                                                            hadMultiTouch = true
                                                            longPressJob.cancel()
                                                            selectedSlotIndex = activeSlot
                                                            swapSourceSlotIndex = null
                                                            slotMenuIndex = null

                                                            val zoomChange = event.calculateZoom()
                                                            val panChange = event.calculatePan()

                                                            val slotRect = slots.getOrNull(activeSlot)
                                                            val entry = entries.getOrNull(activeSlot)
                                                            val bmp = entry?.bitmap
                                                            if (slotRect != null && entry != null && bmp != null && !bmp.isRecycled) {
                                                                val current = entry.transform
                                                                val nextZoom = (current.zoom * zoomChange)
                                                                    .coerceIn(CollageSlotTransform.MIN_ZOOM, CollageSlotTransform.MAX_ZOOM)
                                                                val (maxPanX, maxPanY) = CollageEngine.computeMaxPanPx(
                                                                    bmpW = bmp.width.toFloat(),
                                                                    bmpH = bmp.height.toFloat(),
                                                                    slotW = slotRect.width() * w,
                                                                    slotH = slotRect.height() * h,
                                                                    zoom = nextZoom,
                                                                )
                                                                val nextPanX = if (maxPanX > 0.5f) {
                                                                    (current.panX + panChange.x / maxPanX).coerceIn(-1f, 1f)
                                                                } else 0f
                                                                val nextPanY = if (maxPanY > 0.5f) {
                                                                    (current.panY + panChange.y / maxPanY).coerceIn(-1f, 1f)
                                                                } else 0f
                                                                updateSlotTransform(
                                                                    activeSlot,
                                                                    CollageSlotTransform(nextZoom, nextPanX, nextPanY),
                                                                )
                                                            }
                                                            event.changes.forEach {
                                                                if (it.positionChanged()) it.consume()
                                                            }
                                                        } else if (!hadMultiTouch) {
                                                            val panChange = event.calculatePan()
                                                            val dist = hypot(panChange.x, panChange.y)
                                                            totalDrag += dist
                                                            if (totalDrag > touchSlop) {
                                                                longPressJob.cancel()
                                                                selectedSlotIndex = activeSlot
                                                                swapSourceSlotIndex = null
                                                                slotMenuIndex = null
                                                                val slotRect = slots.getOrNull(activeSlot)
                                                                val entry = entries.getOrNull(activeSlot)
                                                                val bmp = entry?.bitmap
                                                                if (slotRect != null && entry != null && bmp != null && !bmp.isRecycled) {
                                                                    val current = entry.transform
                                                                    val (maxPanX, maxPanY) = CollageEngine.computeMaxPanPx(
                                                                        bmpW = bmp.width.toFloat(),
                                                                        bmpH = bmp.height.toFloat(),
                                                                        slotW = slotRect.width() * w,
                                                                        slotH = slotRect.height() * h,
                                                                        zoom = current.zoom,
                                                                    )
                                                                    val nextPanX = if (maxPanX > 0.5f) {
                                                                        (current.panX + panChange.x / maxPanX).coerceIn(-1f, 1f)
                                                                    } else current.panX
                                                                    val nextPanY = if (maxPanY > 0.5f) {
                                                                        (current.panY + panChange.y / maxPanY).coerceIn(-1f, 1f)
                                                                    } else current.panY
                                                                    updateSlotTransform(
                                                                        activeSlot,
                                                                        current.copy(panX = nextPanX, panY = nextPanY),
                                                                    )
                                                                }
                                                                event.changes.forEach {
                                                                    if (it.positionChanged()) it.consume()
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    longPressJob.cancel()
                                                }

                                                // Handle tap / double-tap only if not dragged, pinched, or long-pressed
                                                if (!longPressFired && !hadMultiTouch && totalDrag <= touchSlop) {
                                                    val swapSrc = latestSwapSource
                                                    if (swapSrc != null && swapSrc in entries.indices) {
                                                        if (swapSrc == activeSlot) {
                                                            swapSourceSlotIndex = null
                                                        } else {
                                                            val tmp = entries[swapSrc]
                                                            entries[swapSrc] = entries[activeSlot]
                                                            entries[activeSlot] = tmp
                                                            swapSourceSlotIndex = null
                                                            selectedSlotIndex = activeSlot
                                                            onMessage(if (s.isIndonesian) "Posisi foto ditukar" else "Photos swapped")
                                                        }
                                                    } else {
                                                        val now = System.currentTimeMillis()
                                                        if (lastTapSlot == activeSlot && (now - lastTapMs) < 300L) {
                                                            val cur = entries.getOrNull(activeSlot)?.transform
                                                                ?: CollageSlotTransform.DEFAULT
                                                            val next = if (cur.zoom > 1.25f) {
                                                                CollageSlotTransform.DEFAULT
                                                            } else {
                                                                cur.copy(zoom = 2f)
                                                            }
                                                            updateSlotTransform(activeSlot, next)
                                                            selectedSlotIndex = activeSlot
                                                            lastTapMs = 0L
                                                            lastTapSlot = -1
                                                        } else {
                                                            selectedSlotIndex = activeSlot
                                                            lastTapMs = now
                                                            lastTapSlot = activeSlot
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("collage_canvas"),
                                ) {
                                    drawIntoCanvas { canvas ->
                                        CollageEngine.drawCollageToCanvas(
                                            canvas = canvas.nativeCanvas,
                                            width = size.width,
                                            height = size.height,
                                            bitmaps = orderedBitmaps,
                                            layout = selectedLayout,
                                            theme = selectedTheme,
                                            spacingFraction = spacingFraction,
                                            cornerRadiusFraction = cornerRadiusFraction,
                                            slotTransforms = orderedTransforms,
                                            selectedSlotIndex = if (swapSourceSlotIndex == null) selectedSlotIndex else null,
                                            selectedSwapIndex = swapSourceSlotIndex,
                                        )
                                    }
                                }

                                // Context menu anchored right on the photo when long-pressed
                                val menuIdx = slotMenuIndex
                                if (menuIdx != null && menuIdx in entries.indices) {
                                    Box(
                                        modifier = Modifier.offset {
                                            IntOffset(
                                                x = slotMenuAnchorPx.x.roundToInt().coerceIn(0, drawW.roundToInt()),
                                                y = slotMenuAnchorPx.y.roundToInt().coerceIn(0, drawH.roundToInt()),
                                            )
                                        },
                                    ) {
                                        DropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { slotMenuIndex = null },
                                            containerColor = Color(0xFF262422),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                            modifier = Modifier.testTag("collage_slot_long_press_menu"),
                                        ) {
                                            Text(
                                                text = if (s.isIndonesian) "Foto #${menuIdx + 1}" else "Photo #${menuIdx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EditorAccentGold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                            )
                                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (s.isIndonesian) "Ganti Foto" else "Replace Photo",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = EditorAccentGold,
                                                    )
                                                },
                                                onClick = {
                                                    val idx = menuIdx
                                                    slotMenuIndex = null
                                                    pendingReplaceSlot = idx
                                                    replacePhotoLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                colors = MenuDefaults.itemColors(textColor = Color.White),
                                                modifier = Modifier.testTag("collage_menu_replace"),
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (s.isIndonesian) "Tukar Posisi (Swap)" else "Swap Position",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.SwapHoriz,
                                                        contentDescription = null,
                                                        tint = EditorAccentGold,
                                                    )
                                                },
                                                onClick = {
                                                    swapSourceSlotIndex = menuIdx
                                                    selectedSlotIndex = menuIdx
                                                    slotMenuIndex = null
                                                },
                                                colors = MenuDefaults.itemColors(textColor = Color.White),
                                                modifier = Modifier.testTag("collage_menu_swap"),
                                            )
                                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                            val canRemove = entries.size > 2
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (canRemove) {
                                                            if (s.isIndonesian) "Hapus Foto" else "Remove Photo"
                                                        } else {
                                                            if (s.isIndonesian) "Hapus (Min. 2 foto)" else "Remove (Min. 2)"
                                                        },
                                                        color = if (canRemove) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.38f),
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = if (canRemove) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.35f),
                                                    )
                                                },
                                                enabled = canRemove,
                                                onClick = {
                                                    val idx = menuIdx
                                                    slotMenuIndex = null
                                                    removeSlot(idx)
                                                },
                                                modifier = Modifier.testTag("collage_menu_remove"),
                                            )
                                        }
                                    }
                                }
                            }

                            // Active swap destination banner (only visible while awaiting swap target tap)
                            if (swapSourceSlotIndex != null) {
                                Surface(
                                    color = Color(0xE61A1816),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE95420)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 6.dp)
                                        .testTag("collage_swap_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = Color(0xFFE95420),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = s.collageSwapHint,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { swapSourceSlotIndex = null },
                                            modifier = Modifier.testTag("collage_swap_cancel_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = s.cancel,
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Saving progress overlay
                            if (isSaving && savingProgressText != null) {
                                Surface(
                                    color = Color(0xE6141312),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, EditorAccentGold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 12.dp)
                                        .testTag("collage_saving_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = EditorAccentGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = savingProgressText.orEmpty(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isSideDock) 16.dp else 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("collage_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = s.cancel,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.collageStudioTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            swapSourceSlotIndex != null -> s.collageSwapHint
                            s.isIndonesian -> "${entries.size} foto • Tahan foto untuk ganti, tukar, atau hapus"
                            else -> "${entries.size} photos • Hold photo to replace, swap, or remove"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (swapSourceSlotIndex != null) {
                            EditorAccentGold
                        } else {
                            Color.White.copy(alpha = 0.68f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = { showSaveDialog = true },
                    enabled = !isLoading && !isSaving && entries.size >= 2,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorAccentGold,
                        contentColor = AmberGoldOnPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(vertical = 4.dp)
                        .testTag("collage_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = AmberGoldOnPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.save, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isSideDock) {
                // Wide landscape tablet: canvas on left, tidy inspector pane on right
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    renderCanvasViewport(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    Surface(
                        color = Color(0xFF1D1C1B),
                        shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .width(332.dp)
                            .fillMaxHeight()
                            .padding(end = 10.dp, bottom = 8.dp),
                    ) {
                        CollageControlsPanel(
                            activeControlTab = activeControlTab,
                            selectedAspect = selectedAspect,
                            selectedLayout = selectedLayout,
                            selectedTheme = selectedTheme,
                            spacingFraction = spacingFraction,
                            cornerRadiusFraction = cornerRadiusFraction,
                            isSideDock = true,
                            onSelectTab = { activeControlTab = it },
                            onSelectAspect = { selectedAspect = it },
                            onSelectLayout = { selectedLayout = it },
                            onSelectTheme = { selectedTheme = it },
                            onSpacingChange = { spacingFraction = it },
                            onCornerChange = { cornerRadiusFraction = it },
                        )
                    }
                }
            } else {
                // Portrait (both phone and tablet portrait): photo on top, tidy control dock at bottom
                renderCanvasViewport(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                Surface(
                    color = Color(0xFF1D1C1B),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collage_bottom_panel"),
                ) {
                    CollageControlsPanel(
                        activeControlTab = activeControlTab,
                        selectedAspect = selectedAspect,
                        selectedLayout = selectedLayout,
                        selectedTheme = selectedTheme,
                        spacingFraction = spacingFraction,
                        cornerRadiusFraction = cornerRadiusFraction,
                        isSideDock = false,
                        onSelectTab = { activeControlTab = it },
                        onSelectAspect = { selectedAspect = it },
                        onSelectLayout = { selectedLayout = it },
                        onSelectTheme = { selectedTheme = it },
                        onSpacingChange = { spacingFraction = it },
                        onCornerChange = { cornerRadiusFraction = it },
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        CollageSaveDialog(
            aspectRatio = selectedAspect,
            selectedResolution = selectedResolution,
            selectedFormat = selectedFormat,
            onSelectResolution = { selectedResolution = it },
            onSelectFormat = { selectedFormat = it },
            onDismiss = { showSaveDialog = false },
            onConfirmSave = {
                showSaveDialog = false
                exportCollage(selectedResolution, selectedFormat)
            },
        )
    }
}

private data class CollageTabMeta(
    val index: Int,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollageControlsPanel(
    activeControlTab: Int,
    selectedAspect: CollageAspectRatio,
    selectedLayout: CollageLayout,
    selectedTheme: CollageTheme,
    spacingFraction: Float,
    cornerRadiusFraction: Float,
    isSideDock: Boolean,
    onSelectTab: (Int) -> Unit,
    onSelectAspect: (CollageAspectRatio) -> Unit,
    onSelectLayout: (CollageLayout) -> Unit,
    onSelectTheme: (CollageTheme) -> Unit,
    onSpacingChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
) {
    val s = LocalAppStrings.current
    var ratioOrientation by rememberSaveable {
        mutableStateOf(
            when {
                selectedAspect.isVertical -> CollageRatioOrientation.VERTICAL
                selectedAspect.isHorizontal -> CollageRatioOrientation.HORIZONTAL
                else -> null
            }
        )
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = EditorAccentGold,
        selectedLabelColor = AmberGoldOnPrimary,
        selectedLeadingIconColor = AmberGoldOnPrimary,
        selectedTrailingIconColor = AmberGoldOnPrimary,
        containerColor = Color.White.copy(alpha = 0.06f),
        labelColor = Color.White.copy(alpha = 0.88f),
        iconColor = Color.White.copy(alpha = 0.78f),
    )

    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.24f),
    )

    val tabs = listOf(
        CollageTabMeta(0, s.collageLayoutLabel, Icons.Filled.GridView),
        CollageTabMeta(1, if (s.isIndonesian) "Rasio" else "Ratio", Icons.Filled.AspectRatio),
        CollageTabMeta(2, s.collageThemeLabel, Icons.Filled.Palette),
        CollageTabMeta(3, if (s.isIndonesian) "Bingkai" else "Frame", Icons.Filled.Tune),
    )

    val contentBlock: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeControlTab) {
                0 -> {
                    val layoutChip: @Composable (CollageLayout) -> Unit = { layout ->
                        val selected = layout == selectedLayout
                        val label = if (s.isIndonesian) layout.labelId else layout.labelEn
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectLayout(layout) },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.White.copy(alpha = 0.14f),
                                selectedBorderColor = EditorAccentGold,
                            ),
                        )
                    }
                    if (isSideDock) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CollageLayout.entries.forEach { layoutChip(it) }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(CollageLayout.entries) { layout ->
                                layoutChip(layout)
                            }
                        }
                    }
                }

                1 -> {
                    // Orientation selector (Vertical / Horizontal) + quick 1:1 square
                    val verticalLabel = if (s.isIndonesian) "Vertikal" else "Vertical"
                    val horizontalLabel = "Horizontal"
                    val orientationButtons: @Composable () -> Unit = {
                        FilterChip(
                            selected = ratioOrientation == CollageRatioOrientation.VERTICAL,
                            onClick = {
                                ratioOrientation = if (ratioOrientation == CollageRatioOrientation.VERTICAL) {
                                    null
                                } else {
                                    CollageRatioOrientation.VERTICAL
                                }
                            },
                            label = { Text(verticalLabel, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(Icons.Filled.CropPortrait, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = if (ratioOrientation == CollageRatioOrientation.VERTICAL) {
                                        Icons.Filled.ExpandLess
                                    } else {
                                        Icons.Filled.ExpandMore
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = ratioOrientation == CollageRatioOrientation.VERTICAL || selectedAspect.isVertical,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = EditorAccentGold,
                            ),
                            modifier = Modifier.testTag("collage_ratio_vertical"),
                        )
                        FilterChip(
                            selected = ratioOrientation == CollageRatioOrientation.HORIZONTAL,
                            onClick = {
                                ratioOrientation = if (ratioOrientation == CollageRatioOrientation.HORIZONTAL) {
                                    null
                                } else {
                                    CollageRatioOrientation.HORIZONTAL
                                }
                            },
                            label = { Text(horizontalLabel, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(Icons.Filled.CropLandscape, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = if (ratioOrientation == CollageRatioOrientation.HORIZONTAL) {
                                        Icons.Filled.ExpandLess
                                    } else {
                                        Icons.Filled.ExpandMore
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = ratioOrientation == CollageRatioOrientation.HORIZONTAL || selectedAspect.isHorizontal,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = EditorAccentGold,
                            ),
                            modifier = Modifier.testTag("collage_ratio_horizontal"),
                        )
                        FilterChip(
                            selected = selectedAspect == CollageAspectRatio.SQUARE,
                            onClick = { onSelectAspect(CollageAspectRatio.SQUARE) },
                            label = { Text("1:1", maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(Icons.Filled.CropSquare, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedAspect == CollageAspectRatio.SQUARE,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                selectedBorderColor = EditorAccentGold,
                            ),
                            modifier = Modifier.testTag("collage_ratio_square"),
                        )
                    }

                    if (isSideDock) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            orientationButtons()
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "collage_orientation_row") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    orientationButtons()
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = ratioOrientation != null,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
                    ) {
                        val activeOrientation = ratioOrientation ?: return@AnimatedVisibility
                        val ratios = if (activeOrientation == CollageRatioOrientation.VERTICAL) {
                            VERTICAL_COLLAGE_RATIOS
                        } else {
                            HORIZONTAL_COLLAGE_RATIOS
                        }
                        val submenuTitle = if (activeOrientation == CollageRatioOrientation.VERTICAL) {
                            if (s.isIndonesian) "Rasio Vertikal" else "Vertical Ratios"
                        } else {
                            if (s.isIndonesian) "Rasio Horizontal" else "Horizontal Ratios"
                        }

                        Surface(
                            color = Color(0xFF262422),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EditorAccentGold.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .testTag("collage_ratio_submenu"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = submenuTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EditorAccentGold,
                                    )
                                    Surface(
                                        color = EditorAccentGold.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = selectedAspect.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EditorAccentGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (isSideDock) {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ratios.forEach { ar ->
                                            val selected = ar == selectedAspect
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onSelectAspect(ar) },
                                                label = { Text(ar.label, maxLines = 1, softWrap = false) },
                                                colors = chipColors,
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = selected,
                                                    borderColor = Color.White.copy(alpha = 0.14f),
                                                    selectedBorderColor = EditorAccentGold,
                                                ),
                                            )
                                        }
                                    }
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(ratios, key = { it.name }) { ar ->
                                            val selected = ar == selectedAspect
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onSelectAspect(ar) },
                                                label = { Text(ar.label, maxLines = 1, softWrap = false) },
                                                colors = chipColors,
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = selected,
                                                    borderColor = Color.White.copy(alpha = 0.14f),
                                                    selectedBorderColor = EditorAccentGold,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(CollageTheme.entries) { theme ->
                            val selected = theme == selectedTheme
                            val label = if (s.isIndonesian) theme.labelId else theme.labelEn
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTheme(theme) }
                                    .padding(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(theme.bgStartArgb), Color(theme.bgEndArgb))
                                            )
                                        )
                                        .border(
                                            width = if (selected) 3.dp else 1.5.dp,
                                            color = if (selected) EditorAccentGold else Color(theme.accentArgb),
                                            shape = CircleShape,
                                        ),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.8f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = Color(0xFF262422),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = s.collageSpacingLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${(spacingFraction * 1000).roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EditorAccentGold,
                                    )
                                }
                                Slider(
                                    value = spacingFraction,
                                    onValueChange = onSpacingChange,
                                    valueRange = 0f..0.045f,
                                    colors = sliderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Surface(
                            color = Color(0xFF262422),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = s.collageCornersLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${(cornerRadiusFraction * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EditorAccentGold,
                                    )
                                }
                                Slider(
                                    value = cornerRadiusFraction,
                                    onValueChange = onCornerChange,
                                    valueRange = 0f..1f,
                                    colors = sliderColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val tabBar: @Composable () -> Unit = {
        Surface(
            color = Color(0xFF141312),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab.index == activeControlTab
                    Surface(
                        onClick = { onSelectTab(tab.index) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) EditorAccentGold.copy(alpha = 0.2f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .padding(horizontal = 2.dp)
                            .testTag("collage_tab_${tab.index}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.74f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (isSideDock) {
        Column(modifier = Modifier.fillMaxSize()) {
            contentBlock(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
            tabBar()
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                contentBlock(Modifier.padding(bottom = 2.dp))
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
            tabBar()
        }
    }
}
