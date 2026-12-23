package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.CropSquare
import com.example.data.ExportFormat
import com.example.data.FrameCategory
import com.example.data.LocalAppStrings
import com.example.data.MediaStoreRepository
import com.example.data.PhotoFrame
import com.example.data.PhotoItem
import com.example.editor.AdjustTool
import com.example.editor.AspectRatioPreset
import com.example.editor.CensorStroke
import com.example.editor.CensorStyle
import com.example.editor.EditorCategory
import com.example.editor.FilterGroup
import com.example.editor.LiveToneAgslShader
import com.example.editor.MarkupPoint
import com.example.editor.MarkupStroke
import com.example.editor.NormalizedCropRect
import com.example.editor.OverlayFont
import com.example.editor.PhotoEditEngine
import com.example.editor.PhotoEditState
import com.example.editor.PhotoFilter
import com.example.editor.RawDevelopParams
import com.example.editor.DetectedBlurType
import com.example.editor.StickerOverlay
import com.example.editor.SuperPixelBlurParams
import com.example.editor.SuperPixelEngine
import com.example.editor.SuperPixelMode
import com.example.editor.TextAnchorHandle
import com.example.editor.TextOverlay
import com.example.editor.UltraHdrParams
import com.example.editor.UltraHdrPipeline
import com.example.media.RawSupport
import com.example.ui.components.RawBadgePill
import com.example.ui.components.RawDevelopPanel
import com.example.ui.components.StickerPickerSheet
import com.example.ui.theme.EditorDarkCanvas
import com.example.ui.theme.RawBadgeGold
import com.example.ui.theme.AmberGoldOnPrimary
import com.example.ui.theme.EditorAccentGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val MARKUP_PALETTE = listOf(
    Color(0xFFE95420),
    Color(0xFFFFFFFF),
    Color(0xFF181818),
    Color(0xFFF9CA24),
    Color(0xFF2ECC71),
    Color(0xFF3498DB),
    Color(0xFF9B59B6),
    Color(0xFFE74C3C),
)

private val TEXT_COLOR_PALETTE = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF121212),
    Color(0xFF4A4A4A),
    Color(0xFFE95420),
    Color(0xFFE74C3C),
    Color(0xFFFF6B9D),
    Color(0xFFF5A623),
    Color(0xFFF9CA24),
    Color(0xFF2ECC71),
    Color(0xFF1ABC9C),
    Color(0xFF3498DB),
    Color(0xFF1E40AF),
    Color(0xFF9B59B6),
    Color(0xFF795548),
)

private enum class MarkupBrushMode {
    PEN,
    MARKER,
    CENSOR_BLUR,
    CENSOR_PIXELATE,
}

private enum class CanvasGestureMode {
    NONE,
    CROP,
    MOVE_TEXT,
    STRETCH_TEXT,
    ROTATE_TEXT,
    CURVE_TEXT,
    MOVE_STICKER,
    STRETCH_STICKER,
    PINCH_ACTIVE_ITEM,
    DRAW_STROKE,
    DRAW_CENSOR,
}

private enum class EditorDockPlacement {
    BOTTOM,
    LEFT,
    RIGHT,
}

@Composable
fun PhotoEditorScreen(
    photo: PhotoItem,
    favoriteFilters: Set<String>,
    jpegQuality: Int = 95,
    onToggleFavoriteFilter: (String) -> Unit,
    onBack: () -> Unit,
    onSaved: (String, android.net.Uri?) -> Unit,
    onMessage: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mediaRepo = remember(context) { MediaStoreRepository(context) }

    var workingBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var filterThumbBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var isLoadingBitmap by remember(photo.id) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var editState by remember(photo.id) { mutableStateOf(PhotoEditState()) }
    val undoStack = remember(photo.id) { mutableStateListOf<PhotoEditState>() }
    val redoStack = remember(photo.id) { mutableStateListOf<PhotoEditState>() }

    var activeCategory by remember(photo.id) {
        mutableStateOf(if (photo.isRaw) EditorCategory.RAW else EditorCategory.ADJUST)
    }
    var activeAdjustTool by remember { mutableStateOf(AdjustTool.BRIGHTNESS) }
    var activeFilterGroup by remember { mutableStateOf(FilterGroup.ALL) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    var selectedInkColor by remember { mutableStateOf(MARKUP_PALETTE.first()) }
    var brushMode by remember { mutableStateOf(MarkupBrushMode.PEN) }
    var brushSizeFraction by remember { mutableFloatStateOf(0.016f) }

    var selectedTextId by remember { mutableStateOf<Long?>(null) }
    var textAnchorsVisibleForId by remember { mutableStateOf<Long?>(null) }
    var selectedStickerId by remember { mutableStateOf<Long?>(null) }
    var editingTextOverlay by remember { mutableStateOf<TextOverlay?>(null) }
    var showRichTextDialog by remember { mutableStateOf(false) }
    var showStickerPicker by remember { mutableStateOf(false) }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var editorOnLeft by rememberSaveable { mutableStateOf(false) }
    var previewZoom by remember(photo.id) { mutableFloatStateOf(1f) }
    var previewPan by remember(photo.id) { mutableStateOf(Offset.Zero) }
    var isInspectZoomMode by remember(photo.id) { mutableStateOf(false) }

    fun pushState(next: PhotoEditState, recordUndo: Boolean = true) {
        if (next == editState) return
        if (recordUndo) {
            undoStack.add(editState)
            if (undoStack.size > 30) undoStack.removeAt(0)
            redoStack.clear()
        }
        editState = next
    }

    fun handleBack() {
        if (isSaving) return // jangan keluar editor saat ekspor masih berjalan
        if (editState.hasAnyEdits) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = ::handleBack)

    val previewMaxDim = if (LocalConfiguration.current.smallestScreenWidthDp >= 600) 1440 else 1280

    LaunchedEffect(photo.uri, previewMaxDim) {
        isLoadingBitmap = true
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                RawSupport.decodeBitmap(
                    context = context,
                    uri = photo.uri,
                    maxDimension = previewMaxDim,
                    isSoftwareMutable = true,
                    isRawHint = photo.isRaw,
                    rawExtensionHint = photo.rawExtension,
                )
            }.getOrNull()
        }
        workingBitmap = decoded
        filterThumbBitmap = decoded?.let { bmp ->
            withContext(Dispatchers.Default) {
                val scale = 128f / max(bmp.width, bmp.height).toFloat()
                if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        bmp,
                        max(1, (bmp.width * scale).roundToInt()),
                        max(1, (bmp.height * scale).roundToInt()),
                        true,
                    )
                } else {
                    bmp
                }
            }
        }
        isLoadingBitmap = false
    }

    var processedPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var censoredBitmaps by remember { mutableStateOf<Pair<Bitmap, Bitmap>?>(null) }
    val supportsAgslGpu = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU }
    var ultraHdrParams by remember(photo.id) { mutableStateOf<UltraHdrParams?>(null) }
    var superPixelBlurParams by remember(photo.id) { mutableStateOf<SuperPixelBlurParams?>(null) }

    // Fast (< 5ms) downsampled 256×256 histogram analysis for GPU AGSL shader uniforms.
    // Only re-runs when the source bitmap changes or Ultra HDR is enabled (NOT on crop/rotate/straighten).
    LaunchedEffect(workingBitmap, editState.ultraHdrEnabled) {
        val base = workingBitmap ?: return@LaunchedEffect
        if (!editState.ultraHdrEnabled && ultraHdrParams != null) return@LaunchedEffect
        ultraHdrParams = withContext(Dispatchers.Default) {
            runCatching { UltraHdrPipeline.analyzeImage(base) }.getOrNull()
        }
    }

    // Fast (< 5ms) on-device Structure Tensor blur detector for Super Pixel Photo Unblur.
    // Runs directly on base bitmap (no full-resolution rotated copy allocation).
    LaunchedEffect(workingBitmap, editState.superPixelEnabled) {
        val base = workingBitmap ?: return@LaunchedEffect
        if (!editState.superPixelEnabled && superPixelBlurParams != null) return@LaunchedEffect
        superPixelBlurParams = withContext(Dispatchers.Default) {
            runCatching { SuperPixelEngine.analyzeBlur(base) }.getOrNull()
        }
    }

    val needsDenoiseCpu = editState.noise < -1f
    val needsCensorBitmaps = editState.censorStrokes.isNotEmpty() ||
        (activeCategory == EditorCategory.MARKUP &&
            (brushMode == MarkupBrushMode.CENSOR_BLUR || brushMode == MarkupBrushMode.CENSOR_PIXELATE))

    LaunchedEffect(
        workingBitmap,
        activeCategory == EditorCategory.CROP,
        editState.rotationQuarterTurns,
        editState.flipHorizontal,
        editState.flipVertical,
        editState.straightenDegrees,
        editState.cropRect,
        // On API 33+, Highlights/Shadows/Skin Tone/Sharpness/Grain run on the GPU via AGSL shader!
        if (supportsAgslGpu) 0f else editState.highlights,
        if (supportsAgslGpu) 0f else editState.shadows,
        if (supportsAgslGpu) 0f else editState.skinTone,
        if (supportsAgslGpu) needsDenoiseCpu else (abs(editState.noise) > 1f),
        if (supportsAgslGpu && needsDenoiseCpu) editState.noise else if (!supportsAgslGpu) editState.noise else 0f,
        if (supportsAgslGpu) 0f else editState.sharpness,
        editState.rawDevelop,
        if (supportsAgslGpu) false else editState.ultraHdrEnabled,
        if (supportsAgslGpu) 0f else editState.ultraHdrStrength,
        if (supportsAgslGpu) 65f else editState.ultraHdrShadow,
        if (supportsAgslGpu) 0f else editState.ultraHdrBlackLevel,
        if (supportsAgslGpu) false else editState.superPixelEnabled,
        if (supportsAgslGpu) 0f else editState.superPixelStrength,
        if (supportsAgslGpu) 65f else editState.superPixelDetail,
        if (supportsAgslGpu) SuperPixelMode.AUTO else editState.superPixelMode,
    ) {
        val base = workingBitmap ?: return@LaunchedEffect
        val cpuUltraHdr = !supportsAgslGpu && editState.ultraHdrEnabled
        val gpuTiledSuperPixel = !supportsAgslGpu && editState.superPixelEnabled
        val cpuToneOrSharp = !supportsAgslGpu && (
            abs(editState.highlights) > 0.5f ||
                abs(editState.shadows) > 0.5f ||
                abs(editState.skinTone) > 0.5f ||
                editState.noise > 1f ||
                editState.sharpness > 1f
            )
        val heavyPixelPass = cpuToneOrSharp ||
            needsDenoiseCpu ||
            editState.rawDevelop.isActive ||
            cpuUltraHdr ||
            gpuTiledSuperPixel
        if (heavyPixelPass) {
            delay(if (cpuUltraHdr || gpuTiledSuperPixel || editState.rawDevelop.isActive) 24L else 16L)
        }
        val computed = withContext(Dispatchers.Default) {
            runCatching {
                val oriented = PhotoEditEngine.applyOrientationAndStraighten(base, editState)
                val cropped = if (activeCategory == EditorCategory.CROP || editState.cropRect.isDefault) {
                    oriented
                } else {
                    val l = (editState.cropRect.left * oriented.width).roundToInt().coerceIn(0, oriented.width - 1)
                    val t = (editState.cropRect.top * oriented.height).roundToInt().coerceIn(0, oriented.height - 1)
                    val w = (editState.cropRect.width * oriented.width).roundToInt().coerceIn(1, oriented.width - l)
                    val h = (editState.cropRect.height * oriented.height).roundToInt().coerceIn(1, oriented.height - t)
                    Bitmap.createBitmap(oriented, l, t, w, h)
                }
                PhotoEditEngine.applyToneAndSharpness(
                    source = cropped,
                    state = editState,
                    skipUltraHdr = supportsAgslGpu,
                    skipSuperPixel = supportsAgslGpu,
                    skipToneAndSharp = supportsAgslGpu,
                    context = null,
                )
            }.getOrDefault(base)
        }
        processedPreviewBitmap = computed
    }

    // Generate blurred/pixelated censor helper bitmaps lazily ONLY when censor strokes exist or censor brush is active!
    LaunchedEffect(processedPreviewBitmap, needsCensorBitmaps) {
        if (!needsCensorBitmaps) {
            censoredBitmaps = null
            return@LaunchedEffect
        }
        val src = processedPreviewBitmap ?: return@LaunchedEffect
        censoredBitmaps = withContext(Dispatchers.Default) {
            runCatching { PhotoEditEngine.createCensoredBitmaps(src) }.getOrNull()
        }
    }


    fun exportAndSave(format: ExportFormat) {
        if (isSaving) return
        isSaving = true
        scope.launch {
            var reducedSize: String? = null
            val result = withContext(Dispatchers.IO) {
                // Coba resolusi penuh dulu; turunkan jika decode ATAU render kehabisan memori
                var outcome: Result<com.example.data.MediaStoreRepository.SavedPhotoResult>? = null
                for (limit in intArrayOf(Int.MAX_VALUE, 6144, 4096)) {
                    var fullRes: Bitmap? = null
                    var rendered: Bitmap? = null
                    try {
                        val decoded = RawSupport.decodeBitmap(
                            context = context,
                            uri = photo.uri,
                            maxDimension = limit,
                            isSoftwareMutable = true,
                            isRawHint = photo.isRaw,
                            rawExtensionHint = photo.rawExtension,
                        )
                        val source = decoded ?: workingBitmap ?: error("Cannot decode image for export")
                        fullRes = source
                        val output = PhotoEditEngine.renderEditedBitmap(context, source, editState)
                        rendered = output
                        if (limit != Int.MAX_VALUE || decoded == null) {
                            reducedSize = "${output.width}×${output.height}"
                        }
                        outcome = mediaRepo.saveBitmapToFolder(
                            bitmap = output,
                            sourceName = photo.displayName,
                            format = format,
                            sourceRelativePath = photo.relativePath,
                            sourceBucketName = photo.bucketName,
                            sourceUri = photo.uri,
                            jpegQuality = jpegQuality,
                        )
                    } catch (e: OutOfMemoryError) {
                        outcome = Result.failure(IllegalStateException("Out of memory", e))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        outcome = Result.failure(e)
                    } finally {
                        if (rendered !== fullRes && rendered !== workingBitmap) rendered?.recycle()
                        if (fullRes !== workingBitmap) fullRes?.recycle()
                    }
                    // saveBitmapToFolder membungkus error (termasuk OOM) di dalam Result
                    val error = outcome?.exceptionOrNull()
                    if (error !is OutOfMemoryError && error?.cause !is OutOfMemoryError) break
                    System.gc()
                }
                outcome!!
            }
            isSaving = false
            result.onSuccess { saved ->
                val note = reducedSize?.let { " ($it)" }.orEmpty()
                onSaved(s.savedToFolder(saved.folderLabel) + note, saved.uri)
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Failed to save copy")
            }
        }
    }

    // Dynamic orientation of photo (Portrait => Filters on right; Landscape/Square => Filters below)
    val baseW = workingBitmap?.width?.toFloat() ?: 1f
    val baseH = workingBitmap?.height?.toFloat() ?: 1f
    val rotOdd = (editState.rotationQuarterTurns % 2) != 0
    val orientedW = if (rotOdd) baseH else baseW
    val orientedH = if (rotOdd) baseW else baseH
    val effectiveW = orientedW * editState.cropRect.width
    val effectiveH = orientedH * editState.cropRect.height
    val isPortraitPhoto = effectiveW < effectiveH * 0.98f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val configuration = LocalConfiguration.current
        val isTabletDevice = configuration.smallestScreenWidthDp >= 600
        val isScreenLandscape = maxWidth > maxHeight
        val canFlipPanelSide = false
        val dockPlacement = when {
            isTabletDevice -> EditorDockPlacement.BOTTOM
            isScreenLandscape -> EditorDockPlacement.RIGHT
            else -> EditorDockPlacement.BOTTOM
        }
        val isSideDock = dockPlacement != EditorDockPlacement.BOTTOM
        val sidePanelWidth = if (isTabletDevice) {
            min(maxWidth.value * 0.37f, 360f).coerceAtLeast(312f).dp
        } else {
            min(maxWidth.value * 0.43f, 304f).coerceAtLeast(248f).dp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Editor Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTabletDevice) 16.dp else 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = ::handleBack,
                    modifier = Modifier.testTag("editor_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = s.cancel,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }

                if (photo.isRaw && this@BoxWithConstraints.maxWidth >= 400.dp) {
                    RawBadgePill(label = photo.rawExtension ?: "RAW")
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canFlipPanelSide) {
                        IconButton(
                            onClick = { editorOnLeft = !editorOnLeft },
                            modifier = Modifier.testTag("editor_flip_side_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = if (editorOnLeft) s.movePanelRight else s.movePanelLeft,
                                tint = if (editorOnLeft) EditorAccentGold else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(editState)
                                editState = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.testTag("editor_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(editState)
                                editState = redoStack.removeAt(redoStack.lastIndex)
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier.testTag("editor_redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (redoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val enable = !editState.ultraHdrEnabled
                            pushState(editState.copy(ultraHdrEnabled = enable))
                            onMessage(if (enable) s.ultraHdrApplied else s.ultraHdrOff)
                        },
                        enabled = workingBitmap != null,
                        modifier = Modifier.testTag("editor_ultra_hdr_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = s.ultraHdrTitle,
                                tint = if (editState.ultraHdrEnabled) EditorAccentGold else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                            if (editState.ultraHdrEnabled) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(EditorAccentGold)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { isComparingOriginal = !isComparingOriginal },
                        modifier = Modifier.testTag("editor_compare_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Compare,
                            contentDescription = s.original,
                            tint = if (isComparingOriginal) EditorAccentGold else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Box {
                        Button(
                            onClick = { showSaveMenu = true },
                            enabled = workingBitmap != null && !isSaving,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorAccentGold,
                                contentColor = AmberGoldOnPrimary,
                            ),
                            contentPadding = PaddingValues(
                                horizontal = if (isTabletDevice) 14.dp else 10.dp,
                                vertical = 6.dp,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("editor_save_button"),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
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
                                Text(
                                    text = s.save,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSaveMenu,
                            onDismissRequest = { showSaveMenu = false },
                        ) {
                            if (editState.cornerRadiusFraction > 0.01f) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = s.roundedPngHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EditorAccentGold,
                                        )
                                    },
                                    onClick = {
                                        showSaveMenu = false
                                        exportAndSave(ExportFormat.PNG_LOSSLESS)
                                    },
                                )
                            }
                            ExportFormat.entries.forEach { format ->
                                DropdownMenuItem(
                                    text = { Text(s.saveCopyFormat(format.label)) },
                                    onClick = {
                                        showSaveMenu = false
                                        exportAndSave(format)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            val renderCanvasViewport: @Composable (Modifier) -> Unit = { viewportModifier ->
                Box(
                    modifier = viewportModifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoadingBitmap || workingBitmap == null) {
                        CircularProgressIndicator(color = EditorAccentGold)
                    } else {
                        val displayBitmap = if (isComparingOriginal) {
                            workingBitmap!!
                        } else {
                            processedPreviewBitmap ?: workingBitmap!!
                        }
                        val androidColorMatrix = remember(
                            editState.filter,
                            editState.filterIntensity,
                            editState.exposure,
                            editState.brightness,
                            editState.blackPoint,
                            editState.contrast,
                            editState.fade,
                            editState.saturation,
                            editState.warmth,
                            editState.tint,
                        ) {
                            PhotoEditEngine.buildColorMatrix(editState)
                        }
                        val colorFilter = remember(androidColorMatrix, isComparingOriginal) {
                            if (isComparingOriginal) null else {
                                ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(androidColorMatrix.array))
                            }
                        }
                        val nativeColorFilter = remember(androidColorMatrix, isComparingOriginal) {
                            if (isComparingOriginal) null else {
                                ColorMatrixColorFilter(androidColorMatrix)
                            }
                        }

                        EditorPreviewCanvas(
                            bitmap = displayBitmap,
                            censoredBitmaps = censoredBitmaps,
                            editState = editState,
                            colorFilter = colorFilter,
                            nativeColorFilter = nativeColorFilter,
                            isComparingOriginal = isComparingOriginal,
                            activeCategory = activeCategory,
                            selectedInkColor = selectedInkColor,
                            brushMode = brushMode,
                            brushSizeFraction = brushSizeFraction,
                            selectedTextId = selectedTextId,
                            showTextAnchorsForId = textAnchorsVisibleForId,
                            selectedStickerId = selectedStickerId,
                            zoomScale = previewZoom,
                            panOffset = previewPan,
                            isInspectZoomMode = isInspectZoomMode,
                            ultraHdrParams = if (supportsAgslGpu) ultraHdrParams else null,
                            superPixelBlurParams = superPixelBlurParams,
                            onZoomPanChanged = { newZoom, newPan ->
                                previewZoom = newZoom
                                previewPan = newPan
                            },
                            onSelectText = { id ->
                                selectedTextId = id
                                if (id == null || id != textAnchorsVisibleForId) {
                                    textAnchorsVisibleForId = null
                                }
                                if (id != null) selectedStickerId = null
                            },
                            onSetTextAnchorsForId = { id ->
                                textAnchorsVisibleForId = id
                                if (id != null) {
                                    selectedTextId = id
                                    selectedStickerId = null
                                }
                            },
                            onSelectSticker = { id ->
                                selectedStickerId = id
                                if (id != null) {
                                    selectedTextId = null
                                    textAnchorsVisibleForId = null
                                }
                            },
                            onEditText = { overlay ->
                                editingTextOverlay = overlay
                                showRichTextDialog = true
                            },
                            onUpdateCrop = { newRect ->
                                editState = editState.copy(cropRect = newRect)
                            },
                            onAddStroke = { stroke ->
                                pushState(editState.copy(strokes = editState.strokes + stroke))
                            },
                            onAddCensorStroke = { censor ->
                                pushState(editState.copy(censorStrokes = editState.censorStrokes + censor))
                            },
                            onTransformTextOverlay = { id, newX, newY, newScale, newRotation, newCurve ->
                                val updated = editState.textOverlays.map {
                                    if (it.id == id) {
                                        it.copy(
                                            xFraction = newX.coerceIn(0.05f, 0.95f),
                                            yFraction = newY.coerceIn(0.05f, 0.95f),
                                            scale = newScale.coerceIn(0.45f, 3.2f),
                                            rotationDegrees = newRotation.coerceIn(-180f, 180f),
                                            curveAmount = newCurve.coerceIn(-1f, 1f),
                                        )
                                    } else it
                                }
                                editState = editState.copy(textOverlays = updated)
                            },
                            onTransformStickerOverlay = { id, newX, newY, newScale, newRotation ->
                                val updated = editState.stickerOverlays.map {
                                    if (it.id == id) {
                                        it.copy(
                                            xFraction = newX.coerceIn(0.05f, 0.95f),
                                            yFraction = newY.coerceIn(0.05f, 0.95f),
                                            scale = newScale.coerceIn(0.35f, 3.5f),
                                            rotationDegrees = newRotation.coerceIn(-180f, 180f),
                                        )
                                    } else it
                                }
                                editState = editState.copy(stickerOverlays = updated)
                            },
                        )

                        // Floating compact zoom pill for inspecting noise, sharpness & fine detail
                        Surface(
                            color = Color(0xCC141413),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 6.dp)
                                .testTag("editor_zoom_pill"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                if (activeCategory == EditorCategory.MARKUP || activeCategory == EditorCategory.CROP) {
                                    IconButton(
                                        onClick = { isInspectZoomMode = !isInspectZoomMode },
                                        modifier = Modifier.testTag("editor_inspect_zoom_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomIn,
                                            contentDescription = s.editorZoomInspect,
                                            tint = if (isInspectZoomMode) EditorAccentGold else Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                if (isTabletDevice && previewZoom > 1.05f) {
                                    IconButton(
                                        onClick = {
                                            val next = (previewZoom - 0.75f).coerceAtLeast(1f)
                                            previewZoom = next
                                            if (next <= 1.02f) previewPan = Offset.Zero
                                        },
                                        modifier = Modifier.testTag("editor_zoom_out_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomOut,
                                            contentDescription = "Zoom out",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (previewZoom > 1.05f) {
                                            previewZoom = 1f
                                            previewPan = Offset.Zero
                                        } else {
                                            previewZoom = 2.5f
                                        }
                                    },
                                    color = if (previewZoom > 1.05f) EditorAccentGold.copy(alpha = 0.22f) else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("editor_zoom_level_button"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                    ) {
                                        val zoomPct = (previewZoom * 100f).roundToInt()
                                        Text(
                                            text = if (previewZoom > 1.05f) "${zoomPct}% • ${s.editorZoomReset}" else "100%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (previewZoom > 1.05f) EditorAccentGold else Color.White.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (isTabletDevice) {
                                    IconButton(
                                        onClick = {
                                            previewZoom = (previewZoom + 0.75f).coerceAtMost(6f)
                                        },
                                        modifier = Modifier.testTag("editor_zoom_in_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomIn,
                                            contentDescription = "Zoom in",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (isComparingOriginal) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 8.dp),
                            ) {
                                Text(
                                    text = s.original,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        } else if (activeCategory == EditorCategory.MARKUP &&
                            (editState.textOverlays.isNotEmpty() || editState.stickerOverlays.isNotEmpty())
                        ) {
                            val hintText = if (selectedStickerId != null && selectedTextId == null) {
                                s.tapStickerHint
                            } else {
                                s.tapTextToEditHint
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 4.dp),
                            ) {
                                Text(
                                    text = hintText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            val renderSidePanel: @Composable (Boolean) -> Unit = { onLeft ->
                val panelShape = if (isTabletDevice) {
                    RoundedCornerShape(22.dp)
                } else if (onLeft) {
                    RoundedCornerShape(topEnd = 20.dp)
                } else {
                    RoundedCornerShape(topStart = 20.dp)
                }
                val activeCategoryIcon = when (activeCategory) {
                    EditorCategory.RAW -> Icons.Filled.Camera
                    EditorCategory.CROP -> Icons.Filled.Crop
                    EditorCategory.ADJUST -> Icons.Filled.Tune
                    EditorCategory.FILTERS -> Icons.Filled.PhotoFilter
                    EditorCategory.MARKUP -> Icons.Filled.Brush
                }
                val activeCategoryLabel = if (s.isIndonesian) activeCategory.labelId else activeCategory.labelEn

                Surface(
                    color = Color(0xFF1A1918),
                    shape = panelShape,
                    border = if (isTabletDevice) BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)) else null,
                    modifier = Modifier
                        .width(sidePanelWidth)
                        .fillMaxHeight()
                        .padding(
                            start = if (isTabletDevice && onLeft) 12.dp else if (isTabletDevice) 4.dp else 0.dp,
                            end = if (isTabletDevice && !onLeft) 12.dp else if (isTabletDevice) 4.dp else 0.dp,
                            top = if (isTabletDevice) 4.dp else 0.dp,
                            bottom = if (isTabletDevice) 10.dp else 0.dp,
                        )
                        .testTag("editor_side_panel"),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (isTabletDevice) {
                            // Clean Studio Inspector Header for Tablet vertical photo editing
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1F1E1C))
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = EditorAccentGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = activeCategoryIcon,
                                            contentDescription = activeCategoryLabel,
                                            tint = EditorAccentGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeCategoryLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val dimLabel = buildString {
                                        append(if (isPortraitPhoto) s.editorPortraitBadge else s.editorLandscapeBadge)
                                        val w = effectiveW.roundToInt()
                                        val h = effectiveH.roundToInt()
                                        if (w > 1 && h > 1) append(" • ${w}×${h}")
                                    }
                                    Text(
                                        text = dimLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.56f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (canFlipPanelSide) {
                                    IconButton(
                                        onClick = { editorOnLeft = !editorOnLeft },
                                        modifier = Modifier.testTag("editor_side_flip_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = if (editorOnLeft) s.movePanelRight else s.movePanelLeft,
                                            tint = if (editorOnLeft) EditorAccentGold else Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                        }

                        if (activeCategory == EditorCategory.FILTERS) {
                            VerticalFiltersSidebar(
                                thumbBitmap = filterThumbBitmap,
                                selectedFilter = editState.filter,
                                intensity = editState.filterIntensity,
                                favoriteFilters = favoriteFilters,
                                activeGroup = activeFilterGroup,
                                showIntensitySlider = true,
                                onSelectGroup = { activeFilterGroup = it },
                                onSelectFilter = { filter -> pushState(editState.copy(filter = filter)) },
                                onToggleFavorite = { filter -> onToggleFavoriteFilter(filter.name) },
                                onIntensityChange = { value -> editState = editState.copy(filterIntensity = value) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = if (isTabletDevice) 12.dp else 8.dp),
                            ) {
                                ActiveEditorControls(
                                    activeCategory = activeCategory,
                                    editState = editState,
                                    isRawPhoto = photo.isRaw,
                                    rawExtension = photo.rawExtension,
                                    workingBitmap = workingBitmap,
                                    filterThumbBitmap = filterThumbBitmap,
                                    activeAdjustTool = activeAdjustTool,
                                    activeFilterGroup = activeFilterGroup,
                                    favoriteFilters = favoriteFilters,
                                    selectedInkColor = selectedInkColor,
                                    brushMode = brushMode,
                                    brushSizeFraction = brushSizeFraction,
                                    selectedTextId = selectedTextId,
                                    selectedStickerId = selectedStickerId,
                                    isSideDock = true,
                                    superPixelBlurParams = superPixelBlurParams,
                                    canAutoEnhance = workingBitmap != null,
                                    onAutoEnhance = {
                                        val bmp = workingBitmap ?: return@ActiveEditorControls
                                        pushState(PhotoEditEngine.computeAutoEnhance(bmp, editState))
                                        onMessage(s.autoEnhanceApplied)
                                    },
                                    onSelectAdjustTool = { activeAdjustTool = it },
                                    onSelectFilterGroup = { activeFilterGroup = it },
                                    onToggleFavoriteFilter = onToggleFavoriteFilter,
                                    onPushState = ::pushState,
                                    onLiveState = { editState = it },
                                    onCommitAdjustStart = {
                                        undoStack.add(editState)
                                        if (undoStack.size > 30) undoStack.removeAt(0)
                                        redoStack.clear()
                                    },
                                    onSelectInkColor = { selectedInkColor = it },
                                    onSelectBrushMode = { brushMode = it },
                                    onBrushSizeChange = { brushSizeFraction = it },
                                    onOpenRichText = { overlay ->
                                        editingTextOverlay = overlay
                                        showRichTextDialog = true
                                    },
                                    onOpenStickerPicker = { showStickerPicker = true },
                                    onDeleteSelectedText = {
                                        val id = selectedTextId ?: return@ActiveEditorControls
                                        pushState(editState.copy(textOverlays = editState.textOverlays.filterNot { it.id == id }))
                                        selectedTextId = null
                                        textAnchorsVisibleForId = null
                                    },
                                    onDeleteSelectedSticker = {
                                        val id = selectedStickerId ?: return@ActiveEditorControls
                                        pushState(editState.copy(stickerOverlays = editState.stickerOverlays.filterNot { it.id == id }))
                                        selectedStickerId = null
                                    },
                                    onClearMarkup = {
                                        selectedTextId = null
                                        textAnchorsVisibleForId = null
                                        selectedStickerId = null
                                        pushState(
                                            editState.copy(
                                                strokes = emptyList(),
                                                censorStrokes = emptyList(),
                                                textOverlays = emptyList(),
                                                stickerOverlays = emptyList(),
                                            )
                                        )
                                    },
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                        Surface(
                            color = Color(0xFF141312),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp)) {
                                EditorCategoryBar(
                                    activeCategory = activeCategory,
                                    isRawPhoto = photo.isRaw,
                                    compact = true,
                                    onSelectCategory = { cat ->
                                        activeCategory = cat
                                        if (cat != EditorCategory.MARKUP && cat != EditorCategory.CROP) {
                                            isInspectZoomMode = false
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (isSideDock) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (dockPlacement == EditorDockPlacement.LEFT) {
                        renderSidePanel(true)
                        renderCanvasViewport(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    } else {
                        renderCanvasViewport(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        renderSidePanel(false)
                    }
                }
            } else {
                renderCanvasViewport(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = Color(0xFF1D1C1B),
                        shape = if (isTabletDevice) {
                            RoundedCornerShape(24.dp)
                        } else {
                            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        },
                        border = if (isTabletDevice) {
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        } else null,
                        modifier = if (isTabletDevice) {
                            Modifier
                                .widthIn(max = 880.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("editor_bottom_panel")
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .testTag("editor_bottom_panel")
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (activeCategory != EditorCategory.FILTERS) {
                                            Modifier
                                                .heightIn(max = if (isTabletDevice) 340.dp else 255.dp)
                                                .verticalScroll(rememberScrollState())
                                        } else {
                                            Modifier
                                        }
                                    ),
                            ) {
                                ActiveEditorControls(
                                    activeCategory = activeCategory,
                                    editState = editState,
                                    isRawPhoto = photo.isRaw,
                                    rawExtension = photo.rawExtension,
                                    workingBitmap = workingBitmap,
                                    filterThumbBitmap = filterThumbBitmap,
                                    activeAdjustTool = activeAdjustTool,
                                    activeFilterGroup = activeFilterGroup,
                                    favoriteFilters = favoriteFilters,
                                    selectedInkColor = selectedInkColor,
                                    brushMode = brushMode,
                                    brushSizeFraction = brushSizeFraction,
                                    selectedTextId = selectedTextId,
                                    selectedStickerId = selectedStickerId,
                                    isSideDock = false,
                                    superPixelBlurParams = superPixelBlurParams,
                                    canAutoEnhance = workingBitmap != null,
                                    onAutoEnhance = {
                                        val bmp = workingBitmap ?: return@ActiveEditorControls
                                        pushState(PhotoEditEngine.computeAutoEnhance(bmp, editState))
                                        onMessage(s.autoEnhanceApplied)
                                    },
                                    onSelectAdjustTool = { activeAdjustTool = it },
                                    onSelectFilterGroup = { activeFilterGroup = it },
                                    onToggleFavoriteFilter = onToggleFavoriteFilter,
                                    onPushState = ::pushState,
                                    onLiveState = { editState = it },
                                    onCommitAdjustStart = {
                                        undoStack.add(editState)
                                        if (undoStack.size > 30) undoStack.removeAt(0)
                                        redoStack.clear()
                                    },
                                    onSelectInkColor = { selectedInkColor = it },
                                    onSelectBrushMode = { brushMode = it },
                                    onBrushSizeChange = { brushSizeFraction = it },
                                    onOpenRichText = { overlay ->
                                        editingTextOverlay = overlay
                                        showRichTextDialog = true
                                    },
                                    onOpenStickerPicker = { showStickerPicker = true },
                                    onDeleteSelectedText = {
                                        val id = selectedTextId ?: return@ActiveEditorControls
                                        pushState(editState.copy(textOverlays = editState.textOverlays.filterNot { it.id == id }))
                                        selectedTextId = null
                                        textAnchorsVisibleForId = null
                                    },
                                    onDeleteSelectedSticker = {
                                        val id = selectedStickerId ?: return@ActiveEditorControls
                                        pushState(editState.copy(stickerOverlays = editState.stickerOverlays.filterNot { it.id == id }))
                                        selectedStickerId = null
                                    },
                                    onClearMarkup = {
                                        selectedTextId = null
                                        textAnchorsVisibleForId = null
                                        selectedStickerId = null
                                        pushState(
                                            editState.copy(
                                                strokes = emptyList(),
                                                censorStrokes = emptyList(),
                                                textOverlays = emptyList(),
                                                stickerOverlays = emptyList(),
                                            )
                                        )
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isTabletDevice) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.07f), thickness = 1.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            EditorCategoryBar(
                                activeCategory = activeCategory,
                                isRawPhoto = photo.isRaw,
                                compact = false,
                                onSelectCategory = { cat ->
                                    activeCategory = cat
                                    if (cat != EditorCategory.MARKUP && cat != EditorCategory.CROP) {
                                        isInspectZoomMode = false
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(s.discardTitle) },
            text = { Text(s.discardMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(s.discard, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(s.keepEditing)
                }
            },
        )
    }

    if (showRichTextDialog) {
        RichTextOverlayDialog(
            initial = editingTextOverlay,
            defaultColorArgb = selectedInkColor.toArgb(),
            onDismiss = {
                showRichTextDialog = false
                editingTextOverlay = null
            },
            onConfirm = { overlay ->
                val exists = editState.textOverlays.any { it.id == overlay.id }
                val nextOverlays = if (exists) {
                    editState.textOverlays.map { if (it.id == overlay.id) overlay else it }
                } else {
                    editState.textOverlays + overlay
                }
                pushState(editState.copy(textOverlays = nextOverlays))
                selectedTextId = overlay.id
                selectedStickerId = null
                showRichTextDialog = false
                editingTextOverlay = null
            },
        )
    }

    if (showStickerPicker) {
        StickerPickerSheet(
            onSelectSticker = { stickerType, flagIso ->
                val newOverlay = StickerOverlay(
                    id = System.currentTimeMillis(),
                    sticker = stickerType,
                    flagIsoCode = flagIso,
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    scale = 1.15f,
                )
                pushState(editState.copy(stickerOverlays = editState.stickerOverlays + newOverlay))
                selectedStickerId = newOverlay.id
                selectedTextId = null
                showStickerPicker = false
            },
            onDismiss = { showStickerPicker = false },
        )
    }
}

@Composable
private fun ActiveEditorControls(
    activeCategory: EditorCategory,
    editState: PhotoEditState,
    isRawPhoto: Boolean,
    rawExtension: String?,
    workingBitmap: Bitmap?,
    filterThumbBitmap: Bitmap?,
    activeAdjustTool: AdjustTool,
    activeFilterGroup: FilterGroup,
    favoriteFilters: Set<String>,
    selectedInkColor: Color,
    brushMode: MarkupBrushMode,
    brushSizeFraction: Float,
    selectedTextId: Long?,
    selectedStickerId: Long?,
    isSideDock: Boolean,
    superPixelBlurParams: SuperPixelBlurParams?,
    canAutoEnhance: Boolean,
    onAutoEnhance: () -> Unit,
    onSelectAdjustTool: (AdjustTool) -> Unit,
    onSelectFilterGroup: (FilterGroup) -> Unit,
    onToggleFavoriteFilter: (String) -> Unit,
    onPushState: (PhotoEditState) -> Unit,
    onLiveState: (PhotoEditState) -> Unit,
    onCommitAdjustStart: () -> Unit,
    onSelectInkColor: (Color) -> Unit,
    onSelectBrushMode: (MarkupBrushMode) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onOpenRichText: (TextOverlay?) -> Unit,
    onOpenStickerPicker: () -> Unit,
    onDeleteSelectedText: () -> Unit,
    onDeleteSelectedSticker: () -> Unit,
    onClearMarkup: () -> Unit,
) {
    when (activeCategory) {
        EditorCategory.RAW -> RawDevelopPanel(
            rawExtension = rawExtension,
            params = editState.rawDevelop,
            isSideDock = isSideDock,
            onLiveChange = { next -> onLiveState(editState.copy(rawDevelop = next)) },
            onPushChange = { next -> onPushState(editState.copy(rawDevelop = next)) },
            onCommitStart = onCommitAdjustStart,
            onReset = { onPushState(editState.copy(rawDevelop = RawDevelopParams())) },
        )

        EditorCategory.CROP -> CropControlPanel(
            editState = editState,
            imageAspectRatio = workingBitmap?.let {
                if ((editState.rotationQuarterTurns % 2) != 0) {
                    it.height.toFloat() / max(1, it.width)
                } else {
                    it.width.toFloat() / max(1, it.height)
                }
            } ?: 1f,
            isSideDock = isSideDock,
            onUpdateState = onPushState,
            onLiveStraighten = { deg -> onLiveState(editState.copy(straightenDegrees = deg)) },
            onLiveCornerRadius = { frac -> onLiveState(editState.copy(cornerRadiusFraction = frac)) },
        )

        EditorCategory.ADJUST -> AdjustControlPanel(
            editState = editState,
            activeTool = activeAdjustTool,
            isSideDock = isSideDock,
            superPixelBlurParams = superPixelBlurParams,
            canAutoEnhance = canAutoEnhance,
            onAutoEnhance = onAutoEnhance,
            onSelectTool = onSelectAdjustTool,
            onLiveValueChange = { valFloat ->
                onLiveState(editState.withAdjustValue(activeAdjustTool, valFloat))
            },
            onToggleUltraHdr = { enabled ->
                onPushState(editState.copy(ultraHdrEnabled = enabled))
            },
            onLiveUltraHdrStrength = { strength ->
                onLiveState(editState.copy(ultraHdrStrength = strength))
            },
            onLiveUltraHdrShadow = { shadowVal ->
                onLiveState(editState.copy(ultraHdrShadow = shadowVal))
            },
            onLiveUltraHdrBlackLevel = { blackVal ->
                onLiveState(editState.copy(ultraHdrBlackLevel = blackVal))
            },
            onToggleSuperPixel = { enabled ->
                onPushState(editState.copy(superPixelEnabled = enabled))
            },
            onLiveSuperPixelStrength = { strength ->
                onLiveState(editState.copy(superPixelStrength = strength))
            },
            onLiveSuperPixelDetail = { detail ->
                onLiveState(editState.copy(superPixelDetail = detail))
            },
            onSelectSuperPixelMode = { mode ->
                onPushState(editState.copy(superPixelMode = mode))
            },
            onCommitStart = onCommitAdjustStart,
            onResetAll = {
                onPushState(
                    editState.copy(
                        ultraHdrEnabled = false,
                        ultraHdrStrength = 80f,
                        ultraHdrShadow = 65f,
                        ultraHdrBlackLevel = 0f,
                        superPixelEnabled = false,
                        superPixelStrength = 70f,
                        superPixelDetail = 65f,
                        superPixelMode = SuperPixelMode.AUTO,
                        brightness = 0f,
                        contrast = 0f,
                        exposure = 0f,
                        highlights = 0f,
                        shadows = 0f,
                        saturation = 0f,
                        skinTone = 0f,
                        warmth = 0f,
                        tint = 0f,
                        blackPoint = 0f,
                        fade = 0f,
                        vignette = 0f,
                        sharpness = 0f,
                        noise = 0f,
                    )
                )
            },
        )

        EditorCategory.FILTERS -> HorizontalFiltersControlPanel(
            thumbBitmap = filterThumbBitmap,
            selectedFilter = editState.filter,
            intensity = editState.filterIntensity,
            favoriteFilters = favoriteFilters,
            activeGroup = activeFilterGroup,
            onSelectGroup = onSelectFilterGroup,
            onSelectFilter = { filter -> onPushState(editState.copy(filter = filter)) },
            onToggleFavorite = { filter -> onToggleFavoriteFilter(filter.name) },
            onIntensityChange = { value -> onLiveState(editState.copy(filterIntensity = value)) },
        )

        EditorCategory.MARKUP -> {
            val selectedOverlay = editState.textOverlays.firstOrNull { it.id == selectedTextId }
            val hasSelectedSticker = editState.stickerOverlays.any { it.id == selectedStickerId }
            val hasMarkup = editState.strokes.isNotEmpty() ||
                editState.censorStrokes.isNotEmpty() ||
                editState.textOverlays.isNotEmpty() ||
                editState.stickerOverlays.isNotEmpty()
            MarkupControlPanel(
                selectedColor = selectedInkColor,
                brushMode = brushMode,
                brushSizeFraction = brushSizeFraction,
                hasMarkup = hasMarkup,
                selectedText = selectedOverlay,
                hasSelectedSticker = hasSelectedSticker,
                isSideDock = isSideDock,
                onSelectColor = onSelectInkColor,
                onSelectBrushMode = onSelectBrushMode,
                onBrushSizeChange = onBrushSizeChange,
                onAddOrEditTextClick = { onOpenRichText(selectedOverlay) },
                onOpenStickerPicker = onOpenStickerPicker,
                onDeleteSelectedText = onDeleteSelectedText,
                onDeleteSelectedSticker = onDeleteSelectedSticker,
                onClearMarkup = onClearMarkup,
                currentFrame = editState.frame,
                onSelectFrame = { f -> onPushState(editState.copy(frame = f)) },
            )
        }
    }
}

@Composable
private fun EditorCategoryBar(
    activeCategory: EditorCategory,
    isRawPhoto: Boolean,
    compact: Boolean,
    onSelectCategory: (EditorCategory) -> Unit,
) {
    val s = LocalAppStrings.current
    val visibleCategories = remember(isRawPhoto) {
        if (isRawPhoto) EditorCategory.entries else EditorCategory.entries.filterNot { it == EditorCategory.RAW }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useStackedLayout = compact || maxWidth < 560.dp
        val needsScroll = maxWidth < 310.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = if (useStackedLayout) 6.dp else 10.dp),
            horizontalArrangement = if (useStackedLayout) Arrangement.spacedBy(4.dp) else Arrangement.SpaceEvenly,
        ) {
            visibleCategories.forEach { category ->
                val selected = category == activeCategory
                val icon = when (category) {
                    EditorCategory.RAW -> Icons.Filled.Camera
                    EditorCategory.CROP -> Icons.Filled.Crop
                    EditorCategory.ADJUST -> Icons.Filled.Tune
                    EditorCategory.FILTERS -> Icons.Filled.PhotoFilter
                    EditorCategory.MARKUP -> Icons.Filled.Brush
                }
                val label = if (s.isIndonesian) category.labelId else category.labelEn

                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) EditorAccentGold.copy(alpha = 0.22f) else Color.Transparent,
                    modifier = when {
                        useStackedLayout && needsScroll -> Modifier
                            .width(62.dp)
                            .height(54.dp)
                            .testTag("editor_tab_${category.name.lowercase()}")
                        useStackedLayout -> Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("editor_tab_${category.name.lowercase()}")
                        else -> Modifier
                            .height(48.dp)
                            .testTag("editor_tab_${category.name.lowercase()}")
                    },
                ) {
                    if (useStackedLayout) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.74f),
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.82f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.74f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.82f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
private fun EditorPreviewCanvas(
    bitmap: Bitmap,
    censoredBitmaps: Pair<Bitmap, Bitmap>?,
    editState: PhotoEditState,
    colorFilter: ColorFilter?,
    nativeColorFilter: android.graphics.ColorFilter?,
    isComparingOriginal: Boolean,
    activeCategory: EditorCategory,
    selectedInkColor: Color,
    brushMode: MarkupBrushMode,
    brushSizeFraction: Float,
    selectedTextId: Long?,
    showTextAnchorsForId: Long?,
    selectedStickerId: Long?,
    zoomScale: Float,
    panOffset: Offset,
    isInspectZoomMode: Boolean,
    ultraHdrParams: UltraHdrParams?,
    superPixelBlurParams: SuperPixelBlurParams?,
    onZoomPanChanged: (Float, Offset) -> Unit,
    onSelectText: (Long?) -> Unit,
    onSetTextAnchorsForId: (Long?) -> Unit,
    onSelectSticker: (Long?) -> Unit,
    onEditText: (TextOverlay) -> Unit,
    onUpdateCrop: (NormalizedCropRect) -> Unit,
    onAddStroke: (MarkupStroke) -> Unit,
    onAddCensorStroke: (CensorStroke) -> Unit,
    onTransformTextOverlay: (Long, Float, Float, Float, Float, Float) -> Unit,
    onTransformStickerOverlay: (Long, Float, Float, Float, Float) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val gestureScope = rememberCoroutineScope()
    var activeStrokePoints by remember { mutableStateOf<List<MarkupPoint>>(emptyList()) }
    var activeCensorPoints by remember { mutableStateOf<List<MarkupPoint>>(emptyList()) }

    val latestEditState by rememberUpdatedState(editState)
    val latestCategory by rememberUpdatedState(activeCategory)
    val latestComparing by rememberUpdatedState(isComparingOriginal)
    val latestSelectedTextId by rememberUpdatedState(selectedTextId)
    val latestShowTextAnchorsForId by rememberUpdatedState(showTextAnchorsForId)
    val latestSelectedStickerId by rememberUpdatedState(selectedStickerId)
    val latestInkColor by rememberUpdatedState(selectedInkColor)
    val latestBrushMode by rememberUpdatedState(brushMode)
    val latestBrushFraction by rememberUpdatedState(brushSizeFraction)
    val latestZoom by rememberUpdatedState(zoomScale)
    val latestPan by rememberUpdatedState(panOffset)
    val latestInspectMode by rememberUpdatedState(isInspectZoomMode)
    val latestOnZoomPan by rememberUpdatedState(onZoomPanChanged)
    val latestOnSelectText by rememberUpdatedState(onSelectText)
    val latestOnSetTextAnchorsForId by rememberUpdatedState(onSetTextAnchorsForId)
    val latestOnSelectSticker by rememberUpdatedState(onSelectSticker)
    val latestOnEditText by rememberUpdatedState(onEditText)
    val latestOnUpdateCrop by rememberUpdatedState(onUpdateCrop)
    val latestOnAddStroke by rememberUpdatedState(onAddStroke)
    val latestOnAddCensorStroke by rememberUpdatedState(onAddCensorStroke)
    val latestOnTransformText by rememberUpdatedState(onTransformTextOverlay)
    val latestOnTransformSticker by rememberUpdatedState(onTransformStickerOverlay)

    val outerZoomActive = isInspectZoomMode ||
        (activeCategory != EditorCategory.CROP && activeCategory != EditorCategory.MARKUP)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(outerZoomActive, isComparingOriginal) {
                if (!outerZoomActive) return@pointerInput
                detectTapGestures(
                    onDoubleTap = {
                        if (latestZoom > 1.12f) {
                            latestOnZoomPan(1f, Offset.Zero)
                        } else {
                            latestOnZoomPan(2.5f, Offset.Zero)
                        }
                    }
                )
            }
            .pointerInput(outerZoomActive) {
                if (!outerZoomActive) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var gestureActive = false
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        val curZoom = latestZoom
                        val curPan = latestPan
                        if (pressed.size >= 2) {
                            gestureActive = true
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextZoom = (curZoom * zoomChange).coerceIn(1f, 6f)
                            val nextPan = if (nextZoom > 1.02f) {
                                val maxX = (size.width * (nextZoom - 1f)) / 2f
                                val maxY = (size.height * (nextZoom - 1f)) / 2f
                                Offset(
                                    x = (curPan.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (curPan.y + panChange.y).coerceIn(-maxY, maxY),
                                )
                            } else {
                                Offset.Zero
                            }
                            latestOnZoomPan(nextZoom, nextPan)
                            event.changes.forEach { it.consume() }
                        } else if (curZoom > 1.03f) {
                            val first = pressed.first()
                            if (!gestureActive && (first.position - startPos).getDistance() >= touchSlop) {
                                gestureActive = true
                            }
                            if (gestureActive) {
                                val panChange = event.calculatePan()
                                val maxX = (size.width * (curZoom - 1f)) / 2f
                                val maxY = (size.height * (curZoom - 1f)) / 2f
                                latestOnZoomPan(
                                    curZoom,
                                    Offset(
                                        x = (curPan.x + panChange.x).coerceIn(-maxX, maxX),
                                        y = (curPan.y + panChange.y).coerceIn(-maxY, maxY),
                                    ),
                                )
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val bmpRatio = bitmap.width.toFloat() / max(1, bitmap.height).toFloat()
        val boxRatio = maxW / max(1f, maxH)

        val drawW: Float
        val drawH: Float
        if (bmpRatio > boxRatio) {
            drawW = maxW
            drawH = maxW / bmpRatio
        } else {
            drawH = maxH
            drawW = maxH * bmpRatio
        }

        val drawWdp = with(density) { drawW.toDp() }
        val drawHdp = with(density) { drawH.toDp() }
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

        Box(
            modifier = Modifier
                .size(drawWdp, drawHdp)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
                .pointerInput(drawW, drawH, outerZoomActive) {
                    if (outerZoomActive) return@pointerInput
                    detectTapGestures(
                        onTap = { tap ->
                            if (latestCategory == EditorCategory.MARKUP && !latestComparing) {
                                val anchoredText = latestEditState.textOverlays.firstOrNull {
                                    it.id == latestShowTextAnchorsForId
                                }
                                if (anchoredText != null && PhotoEditEngine.hitTextAnchorHandle(
                                        context = context,
                                        overlay = anchoredText,
                                        touchX = tap.x,
                                        touchY = tap.y,
                                        canvasWidth = drawW,
                                        canvasHeight = drawH,
                                    ) != TextAnchorHandle.NONE
                                ) {
                                    return@detectTapGestures
                                }
                                val hitText = PhotoEditEngine.hitTestTextOverlay(
                                    context = context,
                                    overlays = latestEditState.textOverlays,
                                    touchX = tap.x,
                                    touchY = tap.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                )
                                if (hitText != null) {
                                    latestOnSelectText(hitText.id)
                                    return@detectTapGestures
                                }
                                val hitSticker = PhotoEditEngine.hitTestStickerOverlay(
                                    overlays = latestEditState.stickerOverlays,
                                    touchX = tap.x,
                                    touchY = tap.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                )
                                if (hitSticker != null) {
                                    latestOnSelectSticker(hitSticker.id)
                                } else {
                                    latestOnSelectText(null)
                                    latestOnSetTextAnchorsForId(null)
                                    latestOnSelectSticker(null)
                                }
                            }
                        },
                        onDoubleTap = { tap ->
                            if (latestCategory == EditorCategory.MARKUP && !latestComparing) {
                                val hit = PhotoEditEngine.hitTestTextOverlay(
                                    context = context,
                                    overlays = latestEditState.textOverlays,
                                    touchX = tap.x,
                                    touchY = tap.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                )
                                if (hit != null) {
                                    latestOnSelectText(hit.id)
                                    latestOnEditText(hit)
                                }
                            }
                        },
                    )
                }
                .pointerInput(drawW, drawH, outerZoomActive) {
                    if (outerZoomActive) return@pointerInput
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestComparing) return@awaitEachGesture

                        var mode = CanvasGestureMode.NONE
                        var activeCropCorner = -1
                        var activeItemId: Long? = null
                        var stretchStartDist = 1f
                        var stretchStartScale = 1f
                        var stretchStartAngle = 0f
                        var stretchStartRotation = 0f
                        var curveStartAmount = 0f
                        var longPressTextId: Long? = null
                        var longPressFired = false
                        var dragStarted = false
                        val startPos = down.position
                        var prevSinglePos = down.position

                        if (latestCategory == EditorCategory.CROP) {
                            val r = latestEditState.cropRect
                            val lPx = r.left * drawW
                            val tPx = r.top * drawH
                            val rPx = r.right * drawW
                            val bPx = r.bottom * drawH
                            val sx = startPos.x
                            val sy = startPos.y
                            val boxMinPx = min(rPx - lPx, bPx - tPx)
                            val cornerHitPx = max(
                                with(density) { 28.dp.toPx() },
                                min(with(density) { 42.dp.toPx() }, boxMinPx * 0.45f),
                            )
                            val edgeHitPx = with(density) { 24.dp.toPx() }

                            // 0=TL, 1=TR, 2=BL, 3=BR — pick closest corner inside generous hit radius
                            val cornerDists = listOf(
                                0 to hypot(sx - lPx, sy - tPx),
                                1 to hypot(sx - rPx, sy - tPx),
                                2 to hypot(sx - lPx, sy - bPx),
                                3 to hypot(sx - rPx, sy - bPx),
                            )
                            val nearestCorner = cornerDists.minByOrNull { it.second }
                            activeCropCorner = if (nearestCorner != null && nearestCorner.second <= cornerHitPx) {
                                nearestCorner.first
                            } else {
                                // 5=Left, 6=Top, 7=Right, 8=Bottom edge drag
                                val edgeCandidates = buildList {
                                    if (sy in (tPx - edgeHitPx)..(bPx + edgeHitPx)) {
                                        add(5 to abs(sx - lPx))
                                        add(7 to abs(sx - rPx))
                                    }
                                    if (sx in (lPx - edgeHitPx)..(rPx + edgeHitPx)) {
                                        add(6 to abs(sy - tPx))
                                        add(8 to abs(sy - bPx))
                                    }
                                }
                                val nearestEdge = edgeCandidates.minByOrNull { it.second }
                                if (nearestEdge != null && nearestEdge.second <= edgeHitPx) {
                                    nearestEdge.first
                                } else if (sx in lPx..rPx && sy in tPx..bPx) {
                                    4
                                } else {
                                    -1
                                }
                            }
                            if (activeCropCorner >= 0) mode = CanvasGestureMode.CROP
                        } else if (latestCategory == EditorCategory.MARKUP) {
                            val textOverlays = latestEditState.textOverlays
                            val stickerOverlays = latestEditState.stickerOverlays
                            val anchoredText = textOverlays.firstOrNull { it.id == latestShowTextAnchorsForId }
                            val selectedSticker = stickerOverlays.firstOrNull { it.id == latestSelectedStickerId }
                            val hitAnchor = if (anchoredText != null) {
                                PhotoEditEngine.hitTextAnchorHandle(
                                    context = context,
                                    overlay = anchoredText,
                                    touchX = startPos.x,
                                    touchY = startPos.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                    hitRadiusPx = with(density) { 30.dp.toPx() },
                                )
                            } else {
                                TextAnchorHandle.NONE
                            }

                            if (anchoredText != null && hitAnchor != TextAnchorHandle.NONE) {
                                activeItemId = anchoredText.id
                                val cx = anchoredText.xFraction * drawW
                                val cy = anchoredText.yFraction * drawH
                                stretchStartDist = max(24f, hypot(startPos.x - cx, startPos.y - cy))
                                stretchStartScale = anchoredText.scale
                                stretchStartAngle = Math.toDegrees(atan2((startPos.y - cy).toDouble(), (startPos.x - cx).toDouble())).toFloat()
                                stretchStartRotation = anchoredText.rotationDegrees
                                curveStartAmount = anchoredText.curveAmount
                                mode = when (hitAnchor) {
                                    TextAnchorHandle.MOVE -> CanvasGestureMode.MOVE_TEXT
                                    TextAnchorHandle.RESIZE -> CanvasGestureMode.STRETCH_TEXT
                                    TextAnchorHandle.ROTATE -> CanvasGestureMode.ROTATE_TEXT
                                    TextAnchorHandle.CURVE -> CanvasGestureMode.CURVE_TEXT
                                    TextAnchorHandle.NONE -> CanvasGestureMode.NONE
                                }
                            } else if (selectedSticker != null && PhotoEditEngine.hitStickerResizeHandle(
                                    overlay = selectedSticker,
                                    touchX = startPos.x,
                                    touchY = startPos.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                )
                            ) {
                                mode = CanvasGestureMode.STRETCH_STICKER
                                activeItemId = selectedSticker.id
                                val cx = selectedSticker.xFraction * drawW
                                val cy = selectedSticker.yFraction * drawH
                                stretchStartDist = max(24f, hypot(startPos.x - cx, startPos.y - cy))
                                stretchStartScale = selectedSticker.scale
                                stretchStartAngle = Math.toDegrees(atan2((startPos.y - cy).toDouble(), (startPos.x - cx).toDouble())).toFloat()
                                stretchStartRotation = selectedSticker.rotationDegrees
                            } else {
                                val hitText = PhotoEditEngine.hitTestTextOverlay(
                                    context = context,
                                    overlays = textOverlays,
                                    touchX = startPos.x,
                                    touchY = startPos.y,
                                    canvasWidth = drawW,
                                    canvasHeight = drawH,
                                )
                                val hitSticker = if (hitText == null) {
                                    PhotoEditEngine.hitTestStickerOverlay(
                                        overlays = stickerOverlays,
                                        touchX = startPos.x,
                                        touchY = startPos.y,
                                        canvasWidth = drawW,
                                        canvasHeight = drawH,
                                    )
                                } else null

                                when {
                                    hitText != null -> {
                                        mode = CanvasGestureMode.MOVE_TEXT
                                        activeItemId = hitText.id
                                        longPressTextId = hitText.id
                                        latestOnSelectText(hitText.id)
                                    }
                                    hitSticker != null -> {
                                        mode = CanvasGestureMode.MOVE_STICKER
                                        activeItemId = hitSticker.id
                                        latestOnSetTextAnchorsForId(null)
                                        latestOnSelectSticker(hitSticker.id)
                                    }
                                    latestBrushMode == MarkupBrushMode.CENSOR_BLUR ||
                                        latestBrushMode == MarkupBrushMode.CENSOR_PIXELATE -> {
                                        mode = CanvasGestureMode.DRAW_CENSOR
                                    }
                                    else -> {
                                        mode = CanvasGestureMode.DRAW_STROKE
                                    }
                                }
                            }
                        }

                        // Long-press on text reveals Move, Resize, Angle, and Curve anchors
                        val longPressJob: Job? = if (longPressTextId != null) {
                            val targetId = longPressTextId
                            gestureScope.launch {
                                delay(viewConfiguration.longPressTimeoutMillis)
                                if (!dragStarted && mode == CanvasGestureMode.MOVE_TEXT) {
                                    longPressFired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestOnSetTextAnchorsForId(targetId)
                                }
                            }
                        } else {
                            null
                        }

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                if (longPressFired) {
                                    event.changes.forEach { it.consume() }
                                    continue
                                }

                                // Two-finger pinch/stretch/rotate active Sticker or Text overlay
                                if (pressed.size >= 2 && latestCategory == EditorCategory.MARKUP) {
                                    longPressJob?.cancel()
                                    val targetSticker = latestEditState.stickerOverlays.firstOrNull {
                                        it.id == (activeItemId ?: latestSelectedStickerId)
                                    }
                                    val targetText = if (targetSticker == null) {
                                        latestEditState.textOverlays.firstOrNull {
                                            it.id == (activeItemId ?: latestSelectedTextId)
                                        } ?: latestEditState.textOverlays.lastOrNull()
                                    } else null

                                    if (targetSticker != null) {
                                        mode = CanvasGestureMode.PINCH_ACTIVE_ITEM
                                        activeItemId = targetSticker.id
                                        activeStrokePoints = emptyList()
                                        activeCensorPoints = emptyList()
                                        latestOnSelectSticker(targetSticker.id)

                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val rot = event.calculateRotation()
                                        latestOnTransformSticker(
                                            targetSticker.id,
                                            targetSticker.xFraction + pan.x / drawW,
                                            targetSticker.yFraction + pan.y / drawH,
                                            targetSticker.scale * zoom,
                                            targetSticker.rotationDegrees + rot,
                                        )
                                        event.changes.forEach { it.consume() }
                                    } else if (targetText != null) {
                                        mode = CanvasGestureMode.PINCH_ACTIVE_ITEM
                                        activeItemId = targetText.id
                                        activeStrokePoints = emptyList()
                                        activeCensorPoints = emptyList()
                                        latestOnSelectText(targetText.id)

                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val rot = event.calculateRotation()
                                        latestOnTransformText(
                                            targetText.id,
                                            targetText.xFraction + pan.x / drawW,
                                            targetText.yFraction + pan.y / drawH,
                                            targetText.scale * zoom,
                                            targetText.rotationDegrees + rot,
                                            targetText.curveAmount,
                                        )
                                        event.changes.forEach { it.consume() }
                                    }
                                    continue
                                }

                                if (mode == CanvasGestureMode.PINCH_ACTIVE_ITEM) continue

                                val change = pressed.first()
                                val curPos = change.position
                                if (!dragStarted) {
                                    val distMoved = hypot(curPos.x - startPos.x, curPos.y - startPos.y)
                                    if (distMoved >= touchSlop) {
                                        dragStarted = true
                                        longPressJob?.cancel()
                                        val initialPts = listOf(
                                            MarkupPoint((startPos.x / drawW).coerceIn(0f, 1f), (startPos.y / drawH).coerceIn(0f, 1f)),
                                            MarkupPoint((curPos.x / drawW).coerceIn(0f, 1f), (curPos.y / drawH).coerceIn(0f, 1f)),
                                        )
                                        if (mode == CanvasGestureMode.DRAW_STROKE) {
                                            latestOnSelectText(null)
                                            latestOnSetTextAnchorsForId(null)
                                            latestOnSelectSticker(null)
                                            activeStrokePoints = initialPts
                                        } else if (mode == CanvasGestureMode.DRAW_CENSOR) {
                                            latestOnSelectText(null)
                                            latestOnSetTextAnchorsForId(null)
                                            latestOnSelectSticker(null)
                                            activeCensorPoints = initialPts
                                        }
                                        prevSinglePos = curPos
                                        change.consume()
                                    }
                                } else {
                                    val dxPx = curPos.x - prevSinglePos.x
                                    val dyPx = curPos.y - prevSinglePos.y
                                    val dx = dxPx / drawW
                                    val dy = dyPx / drawH
                                    prevSinglePos = curPos
                                    change.consume()

                                    when (mode) {
                                        CanvasGestureMode.CROP -> if (activeCropCorner >= 0) {
                                            val r = latestEditState.cropRect
                                            val minSpan = 0.14f
                                            val updated = when (activeCropCorner) {
                                                0 -> r.copy(
                                                    left = (r.left + dx).coerceIn(0f, r.right - minSpan),
                                                    top = (r.top + dy).coerceIn(0f, r.bottom - minSpan),
                                                )
                                                1 -> r.copy(
                                                    right = (r.right + dx).coerceIn(r.left + minSpan, 1f),
                                                    top = (r.top + dy).coerceIn(0f, r.bottom - minSpan),
                                                )
                                                2 -> r.copy(
                                                    left = (r.left + dx).coerceIn(0f, r.right - minSpan),
                                                    bottom = (r.bottom + dy).coerceIn(r.top + minSpan, 1f),
                                                )
                                                3 -> r.copy(
                                                    right = (r.right + dx).coerceIn(r.left + minSpan, 1f),
                                                    bottom = (r.bottom + dy).coerceIn(r.top + minSpan, 1f),
                                                )
                                                4 -> {
                                                    val w = r.width
                                                    val h = r.height
                                                    val newL = (r.left + dx).coerceIn(0f, 1f - w)
                                                    val newT = (r.top + dy).coerceIn(0f, 1f - h)
                                                    NormalizedCropRect(newL, newT, newL + w, newT + h)
                                                }
                                                5 -> r.copy(left = (r.left + dx).coerceIn(0f, r.right - minSpan))
                                                6 -> r.copy(top = (r.top + dy).coerceIn(0f, r.bottom - minSpan))
                                                7 -> r.copy(right = (r.right + dx).coerceIn(r.left + minSpan, 1f))
                                                8 -> r.copy(bottom = (r.bottom + dy).coerceIn(r.top + minSpan, 1f))
                                                else -> r
                                            }
                                            latestOnUpdateCrop(updated)
                                        }
                                        CanvasGestureMode.MOVE_TEXT -> {
                                            val ov = latestEditState.textOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                latestOnTransformText(
                                                    ov.id,
                                                    ov.xFraction + dx,
                                                    ov.yFraction + dy,
                                                    ov.scale,
                                                    ov.rotationDegrees,
                                                    ov.curveAmount,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.STRETCH_TEXT -> {
                                            val ov = latestEditState.textOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                val cx = ov.xFraction * drawW
                                                val cy = ov.yFraction * drawH
                                                val distNow = max(18f, hypot(curPos.x - cx, curPos.y - cy))
                                                val newScale = stretchStartScale * (distNow / stretchStartDist)
                                                latestOnTransformText(
                                                    ov.id,
                                                    ov.xFraction,
                                                    ov.yFraction,
                                                    newScale,
                                                    stretchStartRotation,
                                                    ov.curveAmount,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.ROTATE_TEXT -> {
                                            val ov = latestEditState.textOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                val cx = ov.xFraction * drawW
                                                val cy = ov.yFraction * drawH
                                                val curAngle = Math.toDegrees(atan2((curPos.y - cy).toDouble(), (curPos.x - cx).toDouble())).toFloat()
                                                val deltaAngle = curAngle - stretchStartAngle
                                                latestOnTransformText(
                                                    ov.id,
                                                    ov.xFraction,
                                                    ov.yFraction,
                                                    stretchStartScale,
                                                    stretchStartRotation + deltaAngle,
                                                    ov.curveAmount,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.CURVE_TEXT -> {
                                            val ov = latestEditState.textOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                val rad = Math.toRadians((-ov.rotationDegrees).toDouble())
                                                val deltaX = curPos.x - startPos.x
                                                val deltaY = curPos.y - startPos.y
                                                val localDy = (deltaX * kotlin.math.sin(rad) + deltaY * kotlin.math.cos(rad)).toFloat()
                                                val sensitivity = max(120f, min(drawW, drawH) * 0.24f)
                                                // Dragging UP yields positive arch (rainbow), dragging DOWN yields negative arch (smile)
                                                val nextCurve = (curveStartAmount - localDy / sensitivity).coerceIn(-1f, 1f)
                                                latestOnTransformText(
                                                    ov.id,
                                                    ov.xFraction,
                                                    ov.yFraction,
                                                    ov.scale,
                                                    ov.rotationDegrees,
                                                    nextCurve,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.MOVE_STICKER -> {
                                            val ov = latestEditState.stickerOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                latestOnTransformSticker(
                                                    ov.id,
                                                    ov.xFraction + dx,
                                                    ov.yFraction + dy,
                                                    ov.scale,
                                                    ov.rotationDegrees,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.STRETCH_STICKER -> {
                                            val ov = latestEditState.stickerOverlays.firstOrNull { it.id == activeItemId }
                                            if (ov != null) {
                                                val cx = ov.xFraction * drawW
                                                val cy = ov.yFraction * drawH
                                                val distNow = max(18f, hypot(curPos.x - cx, curPos.y - cy))
                                                val newScale = stretchStartScale * (distNow / stretchStartDist)
                                                val curAngle = Math.toDegrees(atan2((curPos.y - cy).toDouble(), (curPos.x - cx).toDouble())).toFloat()
                                                val deltaAngle = curAngle - stretchStartAngle
                                                latestOnTransformSticker(
                                                    ov.id,
                                                    ov.xFraction,
                                                    ov.yFraction,
                                                    newScale,
                                                    stretchStartRotation + deltaAngle,
                                                )
                                            }
                                        }
                                        CanvasGestureMode.DRAW_STROKE -> {
                                            activeStrokePoints = activeStrokePoints + MarkupPoint(
                                                (curPos.x / drawW).coerceIn(0f, 1f),
                                                (curPos.y / drawH).coerceIn(0f, 1f),
                                            )
                                        }
                                        CanvasGestureMode.DRAW_CENSOR -> {
                                            activeCensorPoints = activeCensorPoints + MarkupPoint(
                                                (curPos.x / drawW).coerceIn(0f, 1f),
                                                (curPos.y / drawH).coerceIn(0f, 1f),
                                            )
                                        }
                                        else -> Unit
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            longPressJob?.cancel()
                        }

                        if (activeStrokePoints.size >= 2) {
                            val isHi = latestBrushMode == MarkupBrushMode.MARKER
                            latestOnAddStroke(
                                MarkupStroke(
                                    points = activeStrokePoints,
                                    colorArgb = latestInkColor.toArgb(),
                                    strokeFraction = if (isHi) latestBrushFraction * 2.2f else latestBrushFraction,
                                    isHighlighter = isHi,
                                )
                            )
                        }
                        if (activeCensorPoints.size >= 2) {
                            val style = if (latestBrushMode == MarkupBrushMode.CENSOR_PIXELATE) {
                                CensorStyle.PIXELATE
                            } else {
                                CensorStyle.BLUR
                            }
                            latestOnAddCensorStroke(
                                CensorStroke(
                                    points = activeCensorPoints,
                                    strokeFraction = latestBrushFraction,
                                    style = style,
                                )
                            )
                        }
                        activeStrokePoints = emptyList()
                        activeCensorPoints = emptyList()
                    }
                },
        ) {
            // Compile each AGSL RuntimeShader ONCE and reuse across frames — slider drags only update uniforms!
            val cachedToneShader = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    LiveToneAgslShader.createShader()
                } else null
            }
            val cachedHdrShader = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    UltraHdrPipeline.createAgslShader()
                } else null
            }
            val cachedSpShaders = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    SuperPixelEngine.createAgslShaders()
                } else Pair(null, null)
            }

            val gpuRenderEffect = if (
                !isComparingOriginal &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                val wantHdr = editState.ultraHdrEnabled &&
                    editState.ultraHdrStrength > 0.5f &&
                    ultraHdrParams != null
                val wantSp = editState.superPixelEnabled &&
                    editState.superPixelStrength > 0.5f
                val wantTone = LiveToneAgslShader.needsShader(editState)
                if (wantHdr || wantSp || wantTone) {
                    remember(
                        wantHdr,
                        wantSp,
                        wantTone,
                        ultraHdrParams,
                        editState.ultraHdrStrength,
                        editState.ultraHdrShadow,
                        editState.ultraHdrBlackLevel,
                        editState.superPixelStrength,
                        editState.superPixelDetail,
                        editState.superPixelMode,
                        superPixelBlurParams,
                        editState.highlights,
                        editState.shadows,
                        editState.skinTone,
                        editState.sharpness,
                        editState.noise,
                        drawW,
                        drawH,
                    ) {
                        val hdrFx = if (wantHdr) {
                            UltraHdrPipeline.createAgslRenderEffect(
                                params = ultraHdrParams!!,
                                strengthPercent = editState.ultraHdrStrength,
                                viewportWidth = drawW,
                                viewportHeight = drawH,
                                shadowPercent = editState.ultraHdrShadow,
                                blackLevelPercent = editState.ultraHdrBlackLevel,
                                cachedShader = cachedHdrShader,
                            )
                        } else null
                        val spFx = if (wantSp) {
                            SuperPixelEngine.createAgslRenderEffect(
                                strengthPercent = editState.superPixelStrength,
                                detailPercent = editState.superPixelDetail,
                                viewportWidth = drawW,
                                viewportHeight = drawH,
                                blurParams = superPixelBlurParams ?: SuperPixelBlurParams(),
                                mode = editState.superPixelMode,
                                cachedDeblurShader = cachedSpShaders.first,
                                cachedPolishShader = cachedSpShaders.second,
                            )
                        } else null
                        val toneFx = if (wantTone && cachedToneShader != null) {
                            LiveToneAgslShader.updateRenderEffect(
                                shader = cachedToneShader,
                                state = editState,
                                viewportWidth = drawW,
                                viewportHeight = drawH,
                            )
                        } else null

                        // Chain effects: HDR -> Super Pixel -> Live Tone/Sharp/Grain (all on GPU!)
                        var combined: android.graphics.RenderEffect? = hdrFx
                        if (spFx != null) {
                            combined = if (combined != null) {
                                android.graphics.RenderEffect.createChainEffect(spFx, combined)
                            } else spFx
                        }
                        if (toneFx != null) {
                            combined = if (combined != null) {
                                android.graphics.RenderEffect.createChainEffect(toneFx, combined)
                            } else toneFx
                        }
                        combined?.asComposeRenderEffect()
                    }
                } else {
                    null
                }
            } else {
                null
            }

            // Dedicated GPU-accelerated photo layer (AGSL RuntimeShader runs at 60–120 FPS!)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = gpuRenderEffect
                    },
            ) {
                val radiusFrac = if (!isComparingOriginal) editState.cornerRadiusFraction else 0f
                val shouldClipPreview = activeCategory != EditorCategory.CROP && radiusFrac > 0.005f
                val drawPhoto: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                    drawImage(
                        image = imageBitmap,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        colorFilter = colorFilter,
                    )
                }
                if (shouldClipPreview) {
                    val rPx = (min(size.width, size.height) / 2f) * radiusFrac.coerceIn(0f, 1f)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(rPx, rPx)))
                    }
                    clipPath(path) { drawPhoto() }
                } else {
                    drawPhoto()
                }
            }

            // Crisp overlay layer (vignette, censors, markup, stickers, text, frame, crop mask)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radiusFrac = if (!isComparingOriginal) editState.cornerRadiusFraction else 0f
                val shouldClipPreview = activeCategory != EditorCategory.CROP && radiusFrac > 0.005f

                val drawContentBlock: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                    if (!isComparingOriginal) {
                        if (editState.vignette > 0.5f) {
                            drawIntoCanvas { canvas ->
                                PhotoEditEngine.drawVignette(
                                    canvas.nativeCanvas,
                                    size.width,
                                    size.height,
                                    editState.vignette,
                                )
                            }
                        }

                        val allCensors = if (activeCensorPoints.isNotEmpty()) {
                            val style = if (brushMode == MarkupBrushMode.CENSOR_PIXELATE) {
                                CensorStyle.PIXELATE
                            } else {
                                CensorStyle.BLUR
                            }
                            editState.censorStrokes + CensorStroke(
                                points = activeCensorPoints,
                                strokeFraction = brushSizeFraction,
                                style = style,
                            )
                        } else {
                            editState.censorStrokes
                        }

                        if (allCensors.isNotEmpty()) {
                            drawIntoCanvas { canvas ->
                                PhotoEditEngine.drawCensorStrokes(
                                    canvas = canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    strokes = allCensors,
                                    blurredBitmap = censoredBitmaps?.first,
                                    pixelatedBitmap = censoredBitmaps?.second,
                                    colorFilter = nativeColorFilter,
                                )
                            }
                        }

                        val isHi = brushMode == MarkupBrushMode.MARKER
                        val allStrokes = if (activeStrokePoints.isNotEmpty()) {
                            editState.strokes + MarkupStroke(
                                points = activeStrokePoints,
                                colorArgb = selectedInkColor.toArgb(),
                                strokeFraction = if (isHi) brushSizeFraction * 2.2f else brushSizeFraction,
                                isHighlighter = isHi,
                            )
                        } else {
                            editState.strokes
                        }

                        if (allStrokes.isNotEmpty() || editState.stickerOverlays.isNotEmpty() || editState.textOverlays.isNotEmpty()) {
                            drawIntoCanvas { canvas ->
                                val nc = canvas.nativeCanvas
                                val minDim = min(size.width, size.height)
                                for (stroke in allStrokes) {
                                    if (stroke.points.isEmpty()) continue
                                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = stroke.colorArgb
                                        alpha = if (stroke.isHighlighter) 110 else 255
                                        style = Paint.Style.STROKE
                                        strokeCap = Paint.Cap.ROUND
                                        strokeJoin = Paint.Join.ROUND
                                        strokeWidth = max(2f, stroke.strokeFraction * minDim)
                                    }
                                    val path = Path()
                                    val first = stroke.points.first()
                                    path.moveTo(first.x * size.width, first.y * size.height)
                                    for (i in 1 until stroke.points.size) {
                                        val pt = stroke.points[i]
                                        path.lineTo(pt.x * size.width, pt.y * size.height)
                                    }
                                    nc.drawPath(path, p)
                                }

                                if (editState.stickerOverlays.isNotEmpty()) {
                                    PhotoEditEngine.drawStickerOverlays(
                                        canvas = nc,
                                        width = size.width,
                                        height = size.height,
                                        overlays = editState.stickerOverlays,
                                        selectedStickerId = if (activeCategory == EditorCategory.MARKUP) selectedStickerId else null,
                                    )
                                }

                                if (editState.textOverlays.isNotEmpty()) {
                                    PhotoEditEngine.drawTextOverlays(
                                        context = context,
                                        canvas = nc,
                                        width = size.width,
                                        height = size.height,
                                        overlays = editState.textOverlays,
                                        selectedTextId = if (activeCategory == EditorCategory.MARKUP) selectedTextId else null,
                                        showAnchorsForTextId = if (activeCategory == EditorCategory.MARKUP) showTextAnchorsForId else null,
                                    )
                                }
                            }
                        }

                        if (editState.frame != PhotoFrame.NONE) {
                            drawIntoCanvas { canvas ->
                                PhotoEditEngine.drawPhotoFrame(
                                    canvas.nativeCanvas,
                                    size.width,
                                    size.height,
                                    editState.frame,
                                )
                            }
                        }
                    }
                }


                if (shouldClipPreview) {
                    val rPx = (min(size.width, size.height) / 2f) * radiusFrac.coerceIn(0f, 1f)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(Offset.Zero, size),
                                cornerRadius = CornerRadius(rPx, rPx),
                            )
                        )
                    }
                    clipPath(path) { drawContentBlock() }
                } else {
                    drawContentBlock()
                }

                if (!isComparingOriginal && activeCategory == EditorCategory.CROP) {
                    val r = editState.cropRect
                    val l = r.left * size.width
                    val t = r.top * size.height
                    val ri = r.right * size.width
                    val b = r.bottom * size.height
                    val w = ri - l
                    val h = b - t
                    val cornerPx = (min(w, h) / 2f) * editState.cornerRadiusFraction.coerceIn(0f, 1f)

                    val holePath = androidx.compose.ui.graphics.Path().apply {
                        addRect(Rect(Offset.Zero, size))
                        addRoundRect(
                            RoundRect(
                                rect = Rect(l, t, ri, b),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                            )
                        )
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                    }
                    drawPath(holePath, Color.Black.copy(alpha = 0.58f))

                    val gridColor = Color.White.copy(alpha = 0.42f)
                    drawLine(gridColor, Offset(l + w / 3f, t), Offset(l + w / 3f, b), 1.5f)
                    drawLine(gridColor, Offset(l + 2f * w / 3f, t), Offset(l + 2f * w / 3f, b), 1.5f)
                    drawLine(gridColor, Offset(l, t + h / 3f), Offset(ri, t + h / 3f), 1.5f)
                    drawLine(gridColor, Offset(l, t + 2f * h / 3f), Offset(ri, t + 2f * h / 3f), 1.5f)

                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(l, t),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )

                    // Subtle midpoint grab bars on all 4 edges for easier edge dragging
                    val edgeBarStroke = 4.dp.toPx()
                    val edgeShadowStroke = 6.5.dp.toPx()
                    val hBarHalf = min(14.dp.toPx(), w * 0.16f)
                    val vBarHalf = min(14.dp.toPx(), h * 0.16f)
                    val midX = (l + ri) / 2f
                    val midY = (t + b) / 2f
                    val edgeSegments = listOf(
                        Offset(midX - hBarHalf, t) to Offset(midX + hBarHalf, t),
                        Offset(midX - hBarHalf, b) to Offset(midX + hBarHalf, b),
                        Offset(l, midY - vBarHalf) to Offset(l, midY + vBarHalf),
                        Offset(ri, midY - vBarHalf) to Offset(ri, midY + vBarHalf),
                    )
                    edgeSegments.forEach { (p1, p2) ->
                        drawLine(Color.Black.copy(alpha = 0.45f), p1, p2, edgeShadowStroke, cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.95f), p1, p2, edgeBarStroke, cap = StrokeCap.Round)
                    }

                    // Large, high-contrast L-bracket corner handles
                    val armLen = min(28.dp.toPx(), min(w, h) * 0.28f)
                    val bracketOuter = 7.dp.toPx()
                    val bracketInner = 4.2.dp.toPx()
                    if (editState.cornerRadiusFraction < 0.85f) {
                        val bracketLines = listOf(
                            Offset(l, t) to Offset(l + armLen, t),
                            Offset(l, t) to Offset(l, t + armLen),
                            Offset(ri, t) to Offset(ri - armLen, t),
                            Offset(ri, t) to Offset(ri, t + armLen),
                            Offset(l, b) to Offset(l + armLen, b),
                            Offset(l, b) to Offset(l, b - armLen),
                            Offset(ri, b) to Offset(ri - armLen, b),
                            Offset(ri, b) to Offset(ri, b - armLen),
                        )
                        bracketLines.forEach { (p1, p2) ->
                            drawLine(Color.Black.copy(alpha = 0.5f), p1, p2, bracketOuter, cap = StrokeCap.Round)
                        }
                        bracketLines.forEach { (p1, p2) ->
                            drawLine(EditorAccentGold, p1, p2, bracketInner, cap = StrokeCap.Round)
                        }
                    }

                    // Generous circular corner anchor dots with dark halo + white ring
                    val haloRadius = 11.dp.toPx()
                    val dotRadius = 8.dp.toPx()
                    val ringStroke = 2.dp.toPx()
                    val corners = listOf(Offset(l, t), Offset(ri, t), Offset(l, b), Offset(ri, b))
                    corners.forEach { c ->
                        drawCircle(Color.Black.copy(alpha = 0.35f), haloRadius, c)
                        drawCircle(EditorAccentGold, dotRadius, c)
                        drawCircle(Color.White, dotRadius, c, style = Stroke(width = ringStroke))
                    }
                }
            }
        }
    }
}

private enum class CropOrientation {
    VERTICAL,
    HORIZONTAL,
}

private data class CropRatioOption(
    val label: String,
    val preset: AspectRatioPreset,
    val targetRatio: Float?,
)

private val VERTICAL_CROP_RATIOS = listOf(
    CropRatioOption("Free", AspectRatioPreset.FREE, null),
    CropRatioOption("Original", AspectRatioPreset.ORIGINAL, -1f),
    CropRatioOption("1:1", AspectRatioPreset.SQUARE, 1f),
    CropRatioOption("4:5", AspectRatioPreset.R_4_5, 4f / 5f),
    CropRatioOption("3:4", AspectRatioPreset.FREE, 3f / 4f),
    CropRatioOption("2:3", AspectRatioPreset.FREE, 2f / 3f),
    CropRatioOption("9:16", AspectRatioPreset.R_9_16, 9f / 16f),
)

private val HORIZONTAL_CROP_RATIOS = listOf(
    CropRatioOption("Free", AspectRatioPreset.FREE, null),
    CropRatioOption("Original", AspectRatioPreset.ORIGINAL, -1f),
    CropRatioOption("1:1", AspectRatioPreset.SQUARE, 1f),
    CropRatioOption("5:4", AspectRatioPreset.FREE, 5f / 4f),
    CropRatioOption("4:3", AspectRatioPreset.R_4_3, 4f / 3f),
    CropRatioOption("3:2", AspectRatioPreset.R_3_2, 3f / 2f),
    CropRatioOption("16:9", AspectRatioPreset.R_16_9, 16f / 9f),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CropControlPanel(
    editState: PhotoEditState,
    imageAspectRatio: Float,
    isSideDock: Boolean,
    onUpdateState: (PhotoEditState) -> Unit,
    onLiveStraighten: (Float) -> Unit,
    onLiveCornerRadius: (Float) -> Unit,
) {
    val s = LocalAppStrings.current
    var selectedOrientation by rememberSaveable { mutableStateOf<CropOrientation?>(null) }
    var selectedRatioLabel by rememberSaveable { mutableStateOf<String?>(null) }
    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.26f),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isSideDock) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = "${s.straighten} ${editState.straightenDegrees.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Slider(
                    value = editState.straightenDegrees,
                    onValueChange = onLiveStraighten,
                    valueRange = -45f..45f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.RoundedCorner,
                        contentDescription = null,
                        tint = EditorAccentGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${s.roundedCorner} ${(editState.cornerRadiusFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Slider(
                    value = editState.cornerRadiusFraction,
                    onValueChange = onLiveCornerRadius,
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${s.straighten} ${editState.straightenDegrees.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.width(108.dp),
                )
                Slider(
                    value = editState.straightenDegrees,
                    onValueChange = onLiveStraighten,
                    valueRange = -45f..45f,
                    colors = sliderColors,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.RoundedCorner,
                    contentDescription = null,
                    tint = EditorAccentGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${s.roundedCorner} ${(editState.cornerRadiusFraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.width(104.dp),
                )
                Slider(
                    value = editState.cornerRadiusFraction,
                    onValueChange = onLiveCornerRadius,
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val actionButtons: @Composable () -> Unit = {
            OutlinedButton(
                onClick = {
                    onUpdateState(editState.copy(rotationQuarterTurns = (editState.rotationQuarterTurns + 3) % 4))
                },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate left", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("-90°", color = Color.White)
            }
            OutlinedButton(
                onClick = {
                    onUpdateState(editState.copy(rotationQuarterTurns = (editState.rotationQuarterTurns + 1) % 4))
                },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate right", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+90°", color = Color.White)
            }
            OutlinedButton(
                onClick = { onUpdateState(editState.copy(flipHorizontal = !editState.flipHorizontal)) },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Filled.Flip, contentDescription = s.flip, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(s.flip, color = Color.White)
            }
            OutlinedButton(
                onClick = {
                    selectedRatioLabel = "Free"
                    onUpdateState(
                        editState.copy(
                            cropRect = NormalizedCropRect(),
                            aspectPreset = AspectRatioPreset.FREE,
                            cornerRadiusFraction = 0f,
                            rotationQuarterTurns = 0,
                            straightenDegrees = 0f,
                            flipHorizontal = false,
                            flipVertical = false,
                        )
                    )
                },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset crop", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        if (isSideDock) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actionButtons()
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { actionButtons() }
            }
        }

        val isCircle = editState.aspectPreset == AspectRatioPreset.SQUARE && editState.cornerRadiusFraction >= 0.98f
        val verticalLabel = if (s.isIndonesian) "Vertikal" else "Vertical"
        val horizontalLabel = if (s.isIndonesian) "Horizontal" else "Horizontal"
        val freeLabel = if (s.isIndonesian) "Bebas" else "Free"
        val chipColors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EditorAccentGold,
            selectedLabelColor = AmberGoldOnPrimary,
            selectedLeadingIconColor = AmberGoldOnPrimary,
            selectedTrailingIconColor = AmberGoldOnPrimary,
            containerColor = Color.White.copy(alpha = 0.06f),
            labelColor = Color.White.copy(alpha = 0.88f),
            iconColor = Color.White.copy(alpha = 0.78f),
        )
        val orientationChips: @Composable () -> Unit = {
            FilterChip(
                selected = selectedOrientation == CropOrientation.VERTICAL,
                onClick = {
                    selectedOrientation = if (selectedOrientation == CropOrientation.VERTICAL) null else CropOrientation.VERTICAL
                },
                label = { Text(verticalLabel, maxLines = 1, softWrap = false) },
                leadingIcon = {
                    Icon(Icons.Filled.CropPortrait, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    Icon(
                        imageVector = if (selectedOrientation == CropOrientation.VERTICAL) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedOrientation == CropOrientation.VERTICAL,
                    borderColor = Color.White.copy(alpha = 0.16f),
                    selectedBorderColor = EditorAccentGold,
                ),
                modifier = Modifier.testTag("crop_orientation_vertical"),
            )
            FilterChip(
                selected = selectedOrientation == CropOrientation.HORIZONTAL,
                onClick = {
                    selectedOrientation = if (selectedOrientation == CropOrientation.HORIZONTAL) null else CropOrientation.HORIZONTAL
                },
                label = { Text(horizontalLabel, maxLines = 1, softWrap = false) },
                leadingIcon = {
                    Icon(Icons.Filled.CropLandscape, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    Icon(
                        imageVector = if (selectedOrientation == CropOrientation.HORIZONTAL) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedOrientation == CropOrientation.HORIZONTAL,
                    borderColor = Color.White.copy(alpha = 0.16f),
                    selectedBorderColor = EditorAccentGold,
                ),
                modifier = Modifier.testTag("crop_orientation_horizontal"),
            )
            FilterChip(
                selected = isCircle,
                onClick = {
                    selectedRatioLabel = "Circle"
                    val rect = computeCropRectForAspect(AspectRatioPreset.SQUARE, imageAspectRatio)
                    onUpdateState(
                        editState.copy(
                            aspectPreset = AspectRatioPreset.SQUARE,
                            cropRect = rect,
                            cornerRadiusFraction = 1f,
                        )
                    )
                },
                label = { Text("Circle", maxLines = 1, softWrap = false) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isCircle,
                    borderColor = Color.White.copy(alpha = 0.16f),
                    selectedBorderColor = EditorAccentGold,
                ),
                modifier = Modifier.testTag("crop_preset_circle"),
            )
            FilterChip(
                selected = !isCircle && (selectedRatioLabel == "Free" || (selectedRatioLabel == null && editState.aspectPreset == AspectRatioPreset.FREE)),
                onClick = {
                    selectedRatioLabel = "Free"
                    onUpdateState(
                        editState.copy(
                            aspectPreset = AspectRatioPreset.FREE,
                            cropRect = NormalizedCropRect(),
                            cornerRadiusFraction = if (isCircle) 0f else editState.cornerRadiusFraction,
                        )
                    )
                },
                label = { Text(freeLabel, maxLines = 1, softWrap = false) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = !isCircle && (selectedRatioLabel == "Free" || (selectedRatioLabel == null && editState.aspectPreset == AspectRatioPreset.FREE)),
                    borderColor = Color.White.copy(alpha = 0.16f),
                    selectedBorderColor = EditorAccentGold,
                ),
                modifier = Modifier.testTag("crop_preset_free"),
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
                orientationChips()
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "crop_orientation_row") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        orientationChips()
                    }
                }
            }
        }

        // Expandable ratio submenu for selected orientation (Vertical or Horizontal)
        AnimatedVisibility(
            visible = selectedOrientation != null,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            val activeOrientation = selectedOrientation ?: return@AnimatedVisibility
            val ratios = if (activeOrientation == CropOrientation.VERTICAL) VERTICAL_CROP_RATIOS else HORIZONTAL_CROP_RATIOS
            val submenuTitle = if (activeOrientation == CropOrientation.VERTICAL) {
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
                    .testTag("crop_ratio_submenu"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = submenuTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = EditorAccentGold,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    val ratioChipItem: @Composable (CropRatioOption) -> Unit = { option ->
                        val isOptionSelected = !isCircle && (
                            selectedRatioLabel == option.label ||
                                (selectedRatioLabel == null && editState.aspectPreset == option.preset && option.preset != AspectRatioPreset.FREE)
                            )
                        val optionLabel = if (option.label == "Free" && s.isIndonesian) "Bebas" else option.label
                        FilterChip(
                            selected = isOptionSelected,
                            onClick = {
                                selectedRatioLabel = option.label
                                val rect = computeCropRectForRatioOption(option, imageAspectRatio)
                                onUpdateState(
                                    editState.copy(
                                        aspectPreset = option.preset,
                                        cropRect = rect,
                                        cornerRadiusFraction = if (isCircle) 0f else editState.cornerRadiusFraction,
                                    )
                                )
                            },
                            label = { Text(optionLabel, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isOptionSelected,
                                borderColor = Color.White.copy(alpha = 0.14f),
                                selectedBorderColor = EditorAccentGold,
                            ),
                        )
                    }
                    if (isSideDock) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ratios.forEach { ratioChipItem(it) }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ratios, key = { "${activeOrientation.name}_${it.label}" }) { option ->
                                ratioChipItem(option)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeCropRectForRatioOption(option: CropRatioOption, imageAspect: Float): NormalizedCropRect {
    val targetRatio = when (option.targetRatio) {
        null -> return NormalizedCropRect()
        -1f -> imageAspect
        else -> option.targetRatio
    }
    return computeCropRectForRatio(targetRatio, imageAspect)
}

private fun computeCropRectForAspect(preset: AspectRatioPreset, imageAspect: Float): NormalizedCropRect {
    val targetRatio = when (preset) {
        AspectRatioPreset.FREE -> return NormalizedCropRect()
        AspectRatioPreset.ORIGINAL -> imageAspect
        else -> preset.ratio ?: return NormalizedCropRect()
    }
    return computeCropRectForRatio(targetRatio, imageAspect)
}

private fun computeCropRectForRatio(targetRatio: Float, imageAspect: Float): NormalizedCropRect {
    val safeTarget = targetRatio.coerceAtLeast(0.1f)
    val safeAspect = imageAspect.coerceAtLeast(0.1f)
    return if (safeTarget > safeAspect) {
        val normH = (safeAspect / safeTarget).coerceIn(0.2f, 1f)
        val top = (1f - normH) / 2f
        NormalizedCropRect(0f, top, 1f, top + normH)
    } else {
        val normW = (safeTarget / safeAspect).coerceIn(0.2f, 1f)
        val left = (1f - normW) / 2f
        NormalizedCropRect(left, 0f, left + normW, 1f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdjustControlPanel(
    editState: PhotoEditState,
    activeTool: AdjustTool,
    isSideDock: Boolean,
    superPixelBlurParams: SuperPixelBlurParams?,
    canAutoEnhance: Boolean,
    onAutoEnhance: () -> Unit,
    onSelectTool: (AdjustTool) -> Unit,
    onLiveValueChange: (Float) -> Unit,
    onToggleUltraHdr: (Boolean) -> Unit,
    onLiveUltraHdrStrength: (Float) -> Unit,
    onLiveUltraHdrShadow: (Float) -> Unit,
    onLiveUltraHdrBlackLevel: (Float) -> Unit,
    onToggleSuperPixel: (Boolean) -> Unit,
    onLiveSuperPixelStrength: (Float) -> Unit,
    onLiveSuperPixelDetail: (Float) -> Unit,
    onSelectSuperPixelMode: (SuperPixelMode) -> Unit,
    onCommitStart: () -> Unit,
    onResetAll: () -> Unit,
) {
    val s = LocalAppStrings.current
    val value = editState.getAdjustValue(activeTool)
    var committedThisDrag by remember { mutableStateOf(false) }
    var committedHdrDrag by remember { mutableStateOf(false) }
    var committedHdrShadowDrag by remember { mutableStateOf(false) }
    var committedHdrBlackDrag by remember { mutableStateOf(false) }
    var committedSpStrengthDrag by remember { mutableStateOf(false) }
    var committedSpDetailDrag by remember { mutableStateOf(false) }

    val activeToolLabel = if (s.isIndonesian) activeTool.labelId else activeTool.labelEn
    val noiseDetailSuffix = if (activeTool == AdjustTool.NOISE) {
        when {
            value < -2f -> if (s.isIndonesian) " (Haluskan)" else " (Denoise)"
            value > 2f -> " (Grain)"
            else -> ""
        }
    } else ""

    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.24f),
    )

    val cardShape = RoundedCornerShape(16.dp)
    val cardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))
    val cardColor = Color(0xFF242321)

    @Composable
    fun UltraHdrCard(modifier: Modifier = Modifier) {
        Surface(
            color = if (editState.ultraHdrEnabled) Color(0xFF2B251B) else cardColor,
            shape = cardShape,
            border = BorderStroke(
                width = 1.dp,
                color = if (editState.ultraHdrEnabled) EditorAccentGold.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.07f),
            ),
            modifier = modifier
                .fillMaxWidth()
                .testTag("editor_ultra_hdr_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (editState.ultraHdrEnabled) EditorAccentGold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = s.ultraHdrTitle,
                                tint = if (editState.ultraHdrEnabled) EditorAccentGold else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.ultraHdrTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (editState.ultraHdrEnabled) EditorAccentGold else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val accelLabel = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> "GPU • GainMap"
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "GPU • SDR"
                            else -> "Tiled • SDR"
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = if (editState.ultraHdrEnabled) EditorAccentGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = accelLabel,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (editState.ultraHdrEnabled) EditorAccentGold else Color.White.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = s.ultraHdrSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.62f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Switch(
                        checked = editState.ultraHdrEnabled,
                        onCheckedChange = onToggleUltraHdr,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EditorAccentGold,
                            uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.testTag("editor_ultra_hdr_switch"),
                    )
                }
                if (editState.ultraHdrEnabled) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${s.ultraHdrStrengthLabel} ${editState.ultraHdrStrength.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isSideDock) 108.dp else 118.dp),
                        )
                        Slider(
                            value = editState.ultraHdrStrength,
                            onValueChange = { next ->
                                if (!committedHdrDrag) {
                                    onCommitStart()
                                    committedHdrDrag = true
                                }
                                onLiveUltraHdrStrength(next)
                            },
                            onValueChangeFinished = { committedHdrDrag = false },
                            valueRange = 0f..100f,
                            colors = sliderColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_ultra_hdr_slider"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${s.ultraHdrShadowLabel} ${editState.ultraHdrShadow.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isSideDock) 108.dp else 118.dp),
                        )
                        Slider(
                            value = editState.ultraHdrShadow,
                            onValueChange = { next ->
                                if (!committedHdrShadowDrag) {
                                    onCommitStart()
                                    committedHdrShadowDrag = true
                                }
                                onLiveUltraHdrShadow(next)
                            },
                            onValueChangeFinished = { committedHdrShadowDrag = false },
                            valueRange = 0f..100f,
                            colors = sliderColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_ultra_hdr_shadow_slider"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val blackInt = editState.ultraHdrBlackLevel.roundToInt()
                        val blackFormatted = if (blackInt > 0) "+$blackInt" else "$blackInt"
                        Text(
                            text = "${s.ultraHdrBlackLevelLabel} $blackFormatted",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isSideDock) 108.dp else 118.dp),
                        )
                        Slider(
                            value = editState.ultraHdrBlackLevel,
                            onValueChange = { next ->
                                if (!committedHdrBlackDrag) {
                                    onCommitStart()
                                    committedHdrBlackDrag = true
                                }
                                onLiveUltraHdrBlackLevel(next)
                            },
                            onValueChangeFinished = { committedHdrBlackDrag = false },
                            valueRange = -100f..100f,
                            colors = sliderColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_ultra_hdr_black_slider"),
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun SuperPixelCard(modifier: Modifier = Modifier) {
        Surface(
            color = if (editState.superPixelEnabled) Color(0xFF2B251B) else cardColor,
            shape = cardShape,
            border = BorderStroke(
                width = 1.dp,
                color = if (editState.superPixelEnabled) EditorAccentGold.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.07f),
            ),
            modifier = modifier
                .fillMaxWidth()
                .testTag("editor_super_pixel_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (editState.superPixelEnabled) EditorAccentGold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.HighQuality,
                                contentDescription = s.superPixelTitle,
                                tint = if (editState.superPixelEnabled) EditorAccentGold else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = s.superPixelTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (editState.superPixelEnabled) EditorAccentGold else Color.White,
                            )
                            val engineBadge = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "AGSL • GPU"
                            } else {
                                "GLES • GPU"
                            }
                            Surface(
                                color = if (editState.superPixelEnabled) EditorAccentGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = engineBadge,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (editState.superPixelEnabled) EditorAccentGold else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = s.superPixelSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = editState.superPixelEnabled,
                        onCheckedChange = onToggleSuperPixel,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EditorAccentGold,
                            uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.testTag("editor_super_pixel_switch"),
                    )
                }
                if (editState.superPixelEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val detectedText = when (superPixelBlurParams?.type) {
                        DetectedBlurType.MOTION -> {
                            val deg = superPixelBlurParams.angleDegrees
                            if (s.isIndonesian) "Terdeteksi: Goyang ($deg°)" else "Detected: Shake ($deg°)"
                        }
                        DetectedBlurType.DEFOCUS ->
                            if (s.isIndonesian) "Terdeteksi: Fokus lembut" else "Detected: Soft focus"
                        DetectedBlurType.SHARP ->
                            if (s.isIndonesian) "Terdeteksi: Tajam • Mikro" else "Detected: Crisp • Micro"
                        null ->
                            if (s.isIndonesian) "Menganalisis blur…" else "Analyzing blur…"
                    }
                    Surface(
                        color = EditorAccentGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("editor_super_pixel_detection_pill"),
                    ) {
                        Text(
                            text = detectedText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = EditorAccentGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SuperPixelMode.entries.forEach { mode ->
                            val selected = editState.superPixelMode == mode
                            val label = if (s.isIndonesian) mode.labelId else mode.labelEn
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSuperPixelMode(mode) },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EditorAccentGold,
                                    selectedLabelColor = AmberGoldOnPrimary,
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = Color.White.copy(alpha = 0.14f),
                                    selectedBorderColor = EditorAccentGold,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_super_pixel_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${s.superPixelStrengthLabel} ${editState.superPixelStrength.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isSideDock) 108.dp else 118.dp),
                        )
                        Slider(
                            value = editState.superPixelStrength,
                            onValueChange = { next ->
                                if (!committedSpStrengthDrag) {
                                    onCommitStart()
                                    committedSpStrengthDrag = true
                                }
                                onLiveSuperPixelStrength(next)
                            },
                            onValueChangeFinished = { committedSpStrengthDrag = false },
                            valueRange = 0f..100f,
                            colors = sliderColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_super_pixel_slider"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${s.superPixelDetailLabel} ${editState.superPixelDetail.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isSideDock) 108.dp else 118.dp),
                        )
                        Slider(
                            value = editState.superPixelDetail,
                            onValueChange = { next ->
                                if (!committedSpDetailDrag) {
                                    onCommitStart()
                                    committedSpDetailDrag = true
                                }
                                onLiveSuperPixelDetail(next)
                            },
                            onValueChangeFinished = { committedSpDetailDrag = false },
                            valueRange = 0f..100f,
                            colors = sliderColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_super_pixel_detail_slider"),
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun AutoEnhanceActionCard(modifier: Modifier = Modifier) {
        Surface(
            color = if (canAutoEnhance) Color(0xFF2B251B) else cardColor,
            shape = cardShape,
            border = BorderStroke(
                width = 1.dp,
                color = if (canAutoEnhance) EditorAccentGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.07f),
            ),
            modifier = modifier
                .heightIn(min = 66.dp)
                .clip(cardShape)
                .clickable(enabled = canAutoEnhance, onClick = onAutoEnhance)
                .testTag("editor_auto_enhance_button"),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    color = EditorAccentGold.copy(alpha = if (canAutoEnhance) 0.22f else 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = "Auto enhance",
                            tint = if (canAutoEnhance) EditorAccentGold else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (s.isIndonesian) "Auto\nEnhance" else "Auto\nEnhance",
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canAutoEnhance) EditorAccentGold else Color.White.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isSideDock) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                AutoEnhanceActionCard(modifier = Modifier.width(74.dp))
                UltraHdrCard(modifier = Modifier.weight(1f))
            }
            SuperPixelCard(modifier = Modifier.padding(horizontal = 12.dp))

            // Active adjustment slider card
            Surface(
                color = cardColor,
                shape = cardShape,
                border = cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeToolLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = "${value.roundToInt()}$noiseDetailSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (abs(value) > 0.5f) EditorAccentGold else Color.White.copy(alpha = 0.55f),
                            )
                        }
                        IconButton(onClick = onResetAll) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "Reset adjustments",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Slider(
                        value = value,
                        onValueChange = { next ->
                            if (!committedThisDrag) {
                                onCommitStart()
                                committedThisDrag = true
                            }
                            onLiveValueChange(next)
                        },
                        onValueChangeFinished = { committedThisDrag = false },
                        valueRange = activeTool.min..activeTool.max,
                        colors = sliderColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                    )
                }
            }

            // Tool selector chips card
            Surface(
                color = cardColor,
                shape = cardShape,
                border = cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AdjustTool.entries.forEach { tool ->
                        val selected = tool == activeTool
                        val modified = abs(editState.getAdjustValue(tool)) > 0.5f
                        val toolLabel = if (s.isIndonesian) tool.labelId else tool.labelEn
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTool(tool) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = toolLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (modified) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) Color.White else EditorAccentGold)
                                        )
                                    }
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorAccentGold,
                                selectedLabelColor = AmberGoldOnPrimary,
                                containerColor = Color.White.copy(alpha = 0.05f),
                                labelColor = Color.White.copy(alpha = 0.85f),
                            ),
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
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                if (maxWidth >= 600.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        AutoEnhanceActionCard(modifier = Modifier.width(86.dp))
                        UltraHdrCard(modifier = Modifier.weight(1f))
                        SuperPixelCard(modifier = Modifier.weight(1f))
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            AutoEnhanceActionCard(modifier = Modifier.width(80.dp))
                            UltraHdrCard(modifier = Modifier.weight(1f))
                        }
                        SuperPixelCard(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$activeToolLabel ${value.roundToInt()}$noiseDetailSuffix",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.width(136.dp),
                )
                Slider(
                    value = value,
                    onValueChange = { next ->
                        if (!committedThisDrag) {
                            onCommitStart()
                            committedThisDrag = true
                        }
                        onLiveValueChange(next)
                    },
                    onValueChangeFinished = { committedThisDrag = false },
                    valueRange = activeTool.min..activeTool.max,
                    colors = sliderColors,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onResetAll) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset adjustments",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AdjustTool.entries) { tool ->
                    val selected = tool == activeTool
                    val modified = abs(editState.getAdjustValue(tool)) > 0.5f
                    val toolLabel = if (s.isIndonesian) tool.labelId else tool.labelEn
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTool(tool) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(toolLabel)
                                if (modified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White else EditorAccentGold)
                                    )
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EditorAccentGold,
                            selectedLabelColor = AmberGoldOnPrimary,
                            labelColor = Color.White.copy(alpha = 0.8f),
                        ),
                    )
                }
            }
        }
    }
}

private fun filterListForGroup(group: FilterGroup, favorites: Set<String>): List<PhotoFilter> {
    return when (group) {
        FilterGroup.ALL -> PhotoFilter.entries
        FilterGroup.FAVORITES -> PhotoFilter.entries.filter { it.name in favorites }
        FilterGroup.FILM -> PhotoFilter.entries.filter { it == PhotoFilter.ORIGINAL || it.isFilmLook }
        FilterGroup.AESTHETIC -> PhotoFilter.entries.filter { it == PhotoFilter.ORIGINAL || it.isAestheticLook }
    }
}

@Composable
private fun FilterIntensityBar(
    selectedFilter: PhotoFilter,
    intensity: Float,
    isFavorite: Boolean,
    isCompact: Boolean = false,
    onToggleFavorite: () -> Unit,
    onIntensityChange: (Float) -> Unit,
) {
    val s = LocalAppStrings.current
    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.26f),
    )

    if (isCompact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${s.intensity} ${(intensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f),
                )
                if (selectedFilter != PhotoFilter.ORIGINAL) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("toggle_active_filter_favorite"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                            contentDescription = s.favoriteFilterButton,
                            tint = if (isFavorite) RawBadgeGold else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0f..1f,
                colors = sliderColors,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${s.intensity} ${(intensity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.width(106.dp),
            )
            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0f..1f,
                colors = sliderColors,
                modifier = Modifier.weight(1f),
            )
            if (selectedFilter != PhotoFilter.ORIGINAL) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("toggle_active_filter_favorite"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                        contentDescription = s.favoriteFilterButton,
                        tint = if (isFavorite) RawBadgeGold else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterGroupChipsRow(
    activeGroup: FilterGroup,
    favoriteCount: Int,
    onSelectGroup: (FilterGroup) -> Unit,
) {
    val s = LocalAppStrings.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(FilterGroup.entries) { group ->
            val baseLabel = if (s.isIndonesian) group.labelId else group.labelEn
            val label = if (group == FilterGroup.FAVORITES && favoriteCount > 0) {
                "$baseLabel ($favoriteCount)"
            } else baseLabel
            FilterChip(
                selected = group == activeGroup,
                onClick = { onSelectGroup(group) },
                leadingIcon = if (group == FilterGroup.FAVORITES) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (group == activeGroup) Color.White else RawBadgeGold,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                } else null,
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EditorAccentGold,
                    selectedLabelColor = AmberGoldOnPrimary,
                    labelColor = Color.White.copy(alpha = 0.8f),
                ),
                modifier = Modifier.testTag("filter_group_${group.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun HorizontalFiltersControlPanel(
    thumbBitmap: Bitmap?,
    selectedFilter: PhotoFilter,
    intensity: Float,
    favoriteFilters: Set<String>,
    activeGroup: FilterGroup,
    onSelectGroup: (FilterGroup) -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onToggleFavorite: (PhotoFilter) -> Unit,
    onIntensityChange: (Float) -> Unit,
) {
    val s = LocalAppStrings.current
    val thumbImage = remember(thumbBitmap) { thumbBitmap?.asImageBitmap() }
    val filters = remember(activeGroup, favoriteFilters) {
        filterListForGroup(activeGroup, favoriteFilters)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selectedFilter != PhotoFilter.ORIGINAL) {
            FilterIntensityBar(
                selectedFilter = selectedFilter,
                intensity = intensity,
                isFavorite = selectedFilter.name in favoriteFilters,
                onToggleFavorite = { onToggleFavorite(selectedFilter) },
                onIntensityChange = onIntensityChange,
            )
        }

        FilterGroupChipsRow(
            activeGroup = activeGroup,
            favoriteCount = favoriteFilters.size,
            onSelectGroup = onSelectGroup,
        )

        if (filters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = s.noFavoriteFiltersHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filters, key = { it.name }) { filter ->
                    FilterThumbnailTile(
                        filter = filter,
                        thumbImage = thumbImage,
                        isSelected = filter == selectedFilter,
                        isFavorite = filter.name in favoriteFilters,
                        onSelect = { onSelectFilter(filter) },
                        onToggleFavorite = { onToggleFavorite(filter) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalFiltersSidebar(
    thumbBitmap: Bitmap?,
    selectedFilter: PhotoFilter,
    intensity: Float,
    favoriteFilters: Set<String>,
    activeGroup: FilterGroup,
    showIntensitySlider: Boolean,
    onSelectGroup: (FilterGroup) -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onToggleFavorite: (PhotoFilter) -> Unit,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val thumbImage = remember(thumbBitmap) { thumbBitmap?.asImageBitmap() }
    val filters = remember(activeGroup, favoriteFilters) {
        filterListForGroup(activeGroup, favoriteFilters)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilterGroupChipsRow(
            activeGroup = activeGroup,
            favoriteCount = favoriteFilters.size,
            onSelectGroup = onSelectGroup,
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (showIntensitySlider && selectedFilter != PhotoFilter.ORIGINAL) {
            FilterIntensityBar(
                selectedFilter = selectedFilter,
                intensity = intensity,
                isFavorite = selectedFilter.name in favoriteFilters,
                isCompact = true,
                onToggleFavorite = { onToggleFavorite(selectedFilter) },
                onIntensityChange = onIntensityChange,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (filters.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = s.noFavoriteFiltersHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 76.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                gridItems(filters, key = { it.name }) { filter ->
                    FilterThumbnailTile(
                        filter = filter,
                        thumbImage = thumbImage,
                        isSelected = filter == selectedFilter,
                        isFavorite = filter.name in favoriteFilters,
                        onSelect = { onSelectFilter(filter) },
                        onToggleFavorite = { onToggleFavorite(filter) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterThumbnailTile(
    filter: PhotoFilter,
    thumbImage: ImageBitmap?,
    isSelected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val s = LocalAppStrings.current
    val filterMatrix = remember(filter) {
        PhotoEditEngine.buildColorMatrix(PhotoEditState(filter = filter, filterIntensity = 1f))
    }
    val label = if (s.isIndonesian) filter.labelId else filter.labelEn
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelect() }
            .padding(2.dp)
            .testTag("filter_tile_${filter.name.lowercase()}"),
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(10.dp),
                )
                .background(Color(0xFF2B2A29)),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbImage != null) {
                androidx.compose.foundation.Image(
                    bitmap = thumbImage,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(
                        androidx.compose.ui.graphics.ColorMatrix(filterMatrix.array)
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (filter != PhotoFilter.ORIGINAL) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clickable { onToggleFavorite() }
                        .padding(3.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                        contentDescription = s.favoriteFilterButton,
                        tint = if (isFavorite) RawBadgeGold else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.84f),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkupControlPanel(
    selectedColor: Color,
    brushMode: MarkupBrushMode,
    brushSizeFraction: Float,
    hasMarkup: Boolean,
    selectedText: TextOverlay?,
    hasSelectedSticker: Boolean,
    isSideDock: Boolean,
    onSelectColor: (Color) -> Unit,
    onSelectBrushMode: (MarkupBrushMode) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onAddOrEditTextClick: () -> Unit,
    onOpenStickerPicker: () -> Unit,
    onDeleteSelectedText: () -> Unit,
    onDeleteSelectedSticker: () -> Unit,
    onClearMarkup: () -> Unit,
    currentFrame: PhotoFrame = PhotoFrame.NONE,
    onSelectFrame: (PhotoFrame) -> Unit = {},
) {
    val s = LocalAppStrings.current
    var showFrameSelector by remember { mutableStateOf(currentFrame != PhotoFrame.NONE) }
    val isCensorMode = brushMode == MarkupBrushMode.CENSOR_BLUR || brushMode == MarkupBrushMode.CENSOR_PIXELATE
    val sliderColors = SliderDefaults.colors(
        thumbColor = EditorAccentGold,
        activeTrackColor = EditorAccentGold,
        inactiveTrackColor = Color.White.copy(alpha = 0.26f),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val toolButtons: @Composable () -> Unit = {
            FilterChip(
                selected = brushMode == MarkupBrushMode.PEN,
                onClick = { onSelectBrushMode(MarkupBrushMode.PEN) },
                label = { Text(s.pen) },
                leadingIcon = {
                    Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EditorAccentGold,
                    selectedLabelColor = AmberGoldOnPrimary,
                    labelColor = Color.White.copy(alpha = 0.8f),
                ),
            )
            FilterChip(
                selected = brushMode == MarkupBrushMode.MARKER,
                onClick = { onSelectBrushMode(MarkupBrushMode.MARKER) },
                label = { Text(s.marker) },
                leadingIcon = {
                    Icon(Icons.Filled.Highlight, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EditorAccentGold,
                    selectedLabelColor = AmberGoldOnPrimary,
                    labelColor = Color.White.copy(alpha = 0.8f),
                ),
            )
            FilterChip(
                selected = isCensorMode,
                onClick = {
                    onSelectBrushMode(
                        if (brushMode == MarkupBrushMode.CENSOR_BLUR) {
                            MarkupBrushMode.CENSOR_PIXELATE
                        } else {
                            MarkupBrushMode.CENSOR_BLUR
                        }
                    )
                },
                label = { Text(s.blurCensor) },
                leadingIcon = {
                    Icon(Icons.Filled.BlurOn, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EditorAccentGold,
                    selectedLabelColor = AmberGoldOnPrimary,
                    labelColor = Color.White.copy(alpha = 0.8f),
                ),
                modifier = Modifier.testTag("markup_censor_chip"),
            )
            OutlinedButton(
                onClick = onAddOrEditTextClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("markup_text_button"),
            ) {
                Icon(
                    imageVector = if (selectedText != null) Icons.Filled.Edit else Icons.Filled.TextFields,
                    contentDescription = null,
                    tint = EditorAccentGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedText != null) s.editSelectedText else s.textButton,
                    color = Color.White,
                )
            }
            OutlinedButton(
                onClick = onOpenStickerPicker,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("markup_sticker_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEmotions,
                    contentDescription = null,
                    tint = EditorAccentGold,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = s.stickerButton,
                    color = Color.White,
                )
            }
            OutlinedButton(
                onClick = { showFrameSelector = !showFrameSelector },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("markup_frame_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.CropSquare,
                    contentDescription = null,
                    tint = if (currentFrame != PhotoFrame.NONE) EditorAccentGold else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (currentFrame != PhotoFrame.NONE) {
                        if (s.isIndonesian) currentFrame.labelId else currentFrame.labelEn
                    } else s.tabFrame,
                    color = Color.White,
                )
            }

            if (selectedText != null) {
                IconButton(onClick = onDeleteSelectedText) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (hasSelectedSticker) {
                IconButton(onClick = onDeleteSelectedSticker) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (hasMarkup) {
                IconButton(onClick = onClearMarkup) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear markup",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        if (isSideDock) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                toolButtons()
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item { toolButtons() }
            }
        }

        if (showFrameSelector) {
            var activeFrameCategory by remember { mutableStateOf(FrameCategory.ALL) }
            val filteredFrames = remember(activeFrameCategory) {
                if (activeFrameCategory == FrameCategory.ALL) {
                    PhotoFrame.entries
                } else {
                    listOf(PhotoFrame.NONE) + PhotoFrame.entries.filter { it.category == activeFrameCategory }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(FrameCategory.entries) { cat ->
                    val catSelected = activeFrameCategory == cat
                    FilterChip(
                        selected = catSelected,
                        onClick = { activeFrameCategory = cat },
                        label = { Text(if (s.isIndonesian) cat.labelId else cat.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EditorAccentGold,
                            selectedLabelColor = AmberGoldOnPrimary,
                            labelColor = Color.White.copy(alpha = 0.8f),
                        ),
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                items(filteredFrames, key = { it.name }) { frame ->
                    val isSelected = currentFrame == frame
                    val label = if (s.isIndonesian) frame.labelId else frame.labelEn
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectFrame(frame) }
                            .padding(3.dp)
                            .testTag("frame_tile_${frame.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF3A4454))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(8.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (frame == PhotoFrame.NONE) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = label,
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawIntoCanvas { canvas ->
                                        PhotoEditEngine.drawPhotoFrame(
                                            canvas = canvas.nativeCanvas,
                                            width = size.width,
                                            height = size.height,
                                            frame = frame,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) EditorAccentGold else Color.White.copy(alpha = 0.85f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(66.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        val brushSizeTitle = when (brushMode) {
            MarkupBrushMode.PEN -> if (s.isIndonesian) "Ukuran Pena" else "Pen Size"
            MarkupBrushMode.MARKER -> if (s.isIndonesian) "Ukuran Stabilo" else "Marker Size"
            MarkupBrushMode.CENSOR_BLUR -> if (s.isIndonesian) "Ukuran Blur" else "Blur Size"
            MarkupBrushMode.CENSOR_PIXELATE -> if (s.isIndonesian) "Ukuran Piksel" else "Pixel Size"
        }
        val sizeDisplayPx = (brushSizeFraction * 1000f).roundToInt().coerceIn(8, 48)
        val normalizedSize = ((brushSizeFraction - 0.008f) / (0.048f - 0.008f)).coerceIn(0f, 1f)
        val previewDotDp = (7f + normalizedSize * 17f).dp

        val brushSizeControl: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = Color(0xFF262422),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = mod.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.35f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (brushMode) {
                                    MarkupBrushMode.PEN -> Box(
                                        modifier = Modifier
                                            .size(previewDotDp)
                                            .clip(CircleShape)
                                            .background(selectedColor)
                                            .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                    )
                                    MarkupBrushMode.MARKER -> Box(
                                        modifier = Modifier
                                            .size(previewDotDp)
                                            .clip(CircleShape)
                                            .background(selectedColor.copy(alpha = 0.55f))
                                            .border(1.dp, selectedColor.copy(alpha = 0.9f), CircleShape)
                                    )
                                    MarkupBrushMode.CENSOR_BLUR -> Box(
                                        modifier = Modifier
                                            .size(previewDotDp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.32f))
                                            .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                    )
                                    MarkupBrushMode.CENSOR_PIXELATE -> Icon(
                                        imageVector = Icons.Filled.GridOn,
                                        contentDescription = null,
                                        tint = EditorAccentGold,
                                        modifier = Modifier.size(previewDotDp.coerceAtLeast(12.dp)),
                                    )
                                }
                            }
                        }
                        Text(
                            text = brushSizeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = EditorAccentGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "$sizeDisplayPx px",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EditorAccentGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Slider(
                        value = brushSizeFraction,
                        onValueChange = onBrushSizeChange,
                        valueRange = 0.008f..0.048f,
                        colors = sliderColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("markup_brush_size_slider"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (s.isIndonesian) "Kecil" else "Small",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                        )
                        Text(
                            text = if (s.isIndonesian) "Besar" else "Large",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }

        if (isSideDock) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isCensorMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = brushMode == MarkupBrushMode.CENSOR_BLUR,
                            onClick = { onSelectBrushMode(MarkupBrushMode.CENSOR_BLUR) },
                            label = { Text(s.blurModeLabel) },
                            leadingIcon = { Icon(Icons.Filled.BlurOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorAccentGold,
                                selectedLabelColor = AmberGoldOnPrimary,
                                labelColor = Color.White.copy(alpha = 0.8f),
                            ),
                        )
                        FilterChip(
                            selected = brushMode == MarkupBrushMode.CENSOR_PIXELATE,
                            onClick = { onSelectBrushMode(MarkupBrushMode.CENSOR_PIXELATE) },
                            label = { Text(s.pixelateModeLabel) },
                            leadingIcon = { Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorAccentGold,
                                selectedLabelColor = AmberGoldOnPrimary,
                                labelColor = Color.White.copy(alpha = 0.8f),
                            ),
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MARKUP_PALETTE.forEach { swatch ->
                            val selected = swatch == selectedColor
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectColor(swatch) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 28.dp else 22.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.6f),
                                            shape = CircleShape,
                                        )
                                )
                            }
                        }
                    }
                }

                brushSizeControl(Modifier)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isCensorMode) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilterChip(
                                selected = brushMode == MarkupBrushMode.CENSOR_BLUR,
                                onClick = { onSelectBrushMode(MarkupBrushMode.CENSOR_BLUR) },
                                label = { Text(s.blurModeLabel) },
                                leadingIcon = { Icon(Icons.Filled.BlurOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EditorAccentGold,
                                    selectedLabelColor = AmberGoldOnPrimary,
                                    labelColor = Color.White.copy(alpha = 0.8f),
                                ),
                            )
                            FilterChip(
                                selected = brushMode == MarkupBrushMode.CENSOR_PIXELATE,
                                onClick = { onSelectBrushMode(MarkupBrushMode.CENSOR_PIXELATE) },
                                label = { Text(s.pixelateModeLabel) },
                                leadingIcon = { Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EditorAccentGold,
                                    selectedLabelColor = AmberGoldOnPrimary,
                                    labelColor = Color.White.copy(alpha = 0.8f),
                                ),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.FormatColorFill,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(MARKUP_PALETTE) { swatch ->
                                val selected = swatch == selectedColor
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectColor(swatch) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 28.dp else 22.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) EditorAccentGold else Color.White.copy(alpha = 0.6f),
                                                shape = CircleShape,
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                brushSizeControl(Modifier)
            }
        }
    }
}

private enum class TextColorTarget {
    FONT,
    SHADOW,
    OUTLINE,
    BACKDROP,
}

@Composable
private fun RichTextOverlayDialog(
    initial: TextOverlay?,
    defaultColorArgb: Int,
    onDismiss: () -> Unit,
    onConfirm: (TextOverlay) -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var text by remember(initial) { mutableStateOf(initial?.text.orEmpty()) }
    var font by remember(initial) { mutableStateOf(initial?.font ?: OverlayFont.MODERN) }
    var isBold by remember(initial) { mutableStateOf(initial?.isBold ?: true) }
    var isItalic by remember(initial) { mutableStateOf(initial?.isItalic ?: false) }
    var isUnderline by remember(initial) { mutableStateOf(initial?.isUnderline ?: false) }
    var hasShadow by remember(initial) { mutableStateOf(initial?.hasShadow ?: true) }
    var shadowColorArgb by remember(initial) { mutableIntStateOf(initial?.shadowColorArgb ?: android.graphics.Color.argb(200, 0, 0, 0)) }
    var hasOutline by remember(initial) { mutableStateOf(initial?.hasOutline ?: false) }
    var outlineColorArgb by remember(initial) { mutableIntStateOf(initial?.outlineColorArgb ?: android.graphics.Color.BLACK) }
    var hasBackdropPill by remember(initial) { mutableStateOf(initial?.hasBackdropPill ?: false) }
    var backdropColorArgb by remember(initial) { mutableIntStateOf(initial?.backdropColorArgb ?: android.graphics.Color.argb(195, 18, 18, 18)) }
    var colorArgb by remember(initial) { mutableIntStateOf(initial?.colorArgb ?: defaultColorArgb) }

    var customPickerTarget by remember { mutableStateOf<TextColorTarget?>(null) }

    val preservedScale = initial?.scale ?: 1.15f
    val preservedRotation = initial?.rotationDegrees ?: 0f
    val preservedCurve = initial?.curveAmount ?: 0f

    val previewText = text.ifBlank { if (s.isIndonesian) "Contoh Teks" else "Sample Text" }
    val previewOverlay = TextOverlay(
        id = -1L,
        text = previewText,
        xFraction = 0.5f,
        yFraction = 0.56f,
        colorArgb = colorArgb,
        scale = preservedScale.coerceIn(0.6f, 1.5f),
        font = font,
        isBold = isBold,
        isItalic = isItalic,
        isUnderline = isUnderline,
        hasShadow = hasShadow,
        shadowColorArgb = shadowColorArgb,
        hasOutline = hasOutline,
        outlineColorArgb = outlineColorArgb,
        hasBackdropPill = hasBackdropPill,
        backdropColorArgb = backdropColorArgb,
        rotationDegrees = preservedRotation,
        curveAmount = preservedCurve,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) s.editTextTitle else s.addTextTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = s.livePreviewLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(colors = listOf(Color(0xFF2B2228), Color(0xFF1A1918))))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            PhotoEditEngine.drawTextOverlays(
                                context = context,
                                canvas = canvas.nativeCanvas,
                                width = size.width,
                                height = size.height,
                                overlays = listOf(previewOverlay),
                                selectedTextId = null,
                                showAnchorsForTextId = null,
                                baseScaleOverride = size.height * 0.25f,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(s.textPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rich_text_input"),
                )

                Text(
                    text = s.fontLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OverlayFont.entries) { f ->
                        FilterChip(
                            selected = font == f,
                            onClick = { font = f },
                            label = { Text(f.label) },
                        )
                    }
                }

                // Font Color directly below Font list, with full palette + custom color picker
                Text(
                    text = if (s.isIndonesian) "Warna Font" else "Font Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                ColorSwatchStrip(
                    selectedColorArgb = colorArgb,
                    preserveAlpha = null,
                    onSelectColor = { colorArgb = it },
                    onOpenCustomPicker = { customPickerTarget = TextColorTarget.FONT },
                    customTag = "text_font_custom_color_button",
                )

                Text(
                    text = s.styleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isBold,
                        onClick = { isBold = !isBold },
                        label = { Text(s.bold) },
                        leadingIcon = { Icon(Icons.Filled.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = isItalic,
                        onClick = { isItalic = !isItalic },
                        label = { Text(s.italic) },
                        leadingIcon = { Icon(Icons.Filled.FormatItalic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = isUnderline,
                        onClick = { isUnderline = !isUnderline },
                        label = { Text(s.underline) },
                        leadingIcon = { Icon(Icons.Filled.FormatUnderlined, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }

                // Shadow toggle + full color picker strip to its right
                EffectColorControlRow(
                    label = s.shadow,
                    enabled = hasShadow,
                    selectedColorArgb = shadowColorArgb,
                    swatchAlpha = 205,
                    onToggle = { hasShadow = !hasShadow },
                    onSelectColor = { argb ->
                        shadowColorArgb = argb
                        hasShadow = true
                    },
                    onOpenCustomPicker = { customPickerTarget = TextColorTarget.SHADOW },
                    customTag = "text_shadow_custom_color_button",
                )

                // Outline toggle + full color picker strip to its right
                EffectColorControlRow(
                    label = s.outline,
                    enabled = hasOutline,
                    selectedColorArgb = outlineColorArgb,
                    swatchAlpha = null,
                    onToggle = { hasOutline = !hasOutline },
                    onSelectColor = { argb ->
                        outlineColorArgb = argb
                        hasOutline = true
                    },
                    onOpenCustomPicker = { customPickerTarget = TextColorTarget.OUTLINE },
                    customTag = "text_outline_custom_color_button",
                )

                // Backdrop toggle + full color picker strip to its right
                EffectColorControlRow(
                    label = s.pillBg,
                    enabled = hasBackdropPill,
                    selectedColorArgb = backdropColorArgb,
                    swatchAlpha = 200,
                    onToggle = { hasBackdropPill = !hasBackdropPill },
                    onSelectColor = { argb ->
                        backdropColorArgb = argb
                        hasBackdropPill = true
                    },
                    onOpenCustomPicker = { customPickerTarget = TextColorTarget.BACKDROP },
                    customTag = "text_backdrop_custom_color_button",
                )

                Text(
                    text = if (s.isIndonesian) {
                        "Tahan teks di kanvas untuk memunculkan anchor Move, Resize, Angle, dan Curva."
                    } else {
                        "Hold text on canvas to reveal Move, Resize, Angle, and Curve anchors."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(
                            TextOverlay(
                                id = initial?.id ?: System.currentTimeMillis(),
                                text = trimmed,
                                xFraction = initial?.xFraction ?: 0.5f,
                                yFraction = initial?.yFraction ?: 0.5f,
                                colorArgb = colorArgb,
                                scale = preservedScale,
                                font = font,
                                isBold = isBold,
                                isItalic = isItalic,
                                isUnderline = isUnderline,
                                hasShadow = hasShadow,
                                shadowColorArgb = shadowColorArgb,
                                hasOutline = hasOutline,
                                outlineColorArgb = outlineColorArgb,
                                hasBackdropPill = hasBackdropPill,
                                backdropColorArgb = backdropColorArgb,
                                rotationDegrees = preservedRotation,
                                curveAmount = preservedCurve,
                            )
                        )
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("rich_text_confirm_button"),
            ) {
                Text(if (initial != null) s.apply else s.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )

    val pickerTarget = customPickerTarget
    if (pickerTarget != null) {
        val (pickerTitle, initialPickerColor, allowAlpha) = when (pickerTarget) {
            TextColorTarget.FONT -> Triple(
                if (s.isIndonesian) "Warna Font Kustom" else "Custom Font Color",
                colorArgb,
                false,
            )
            TextColorTarget.SHADOW -> Triple(
                if (s.isIndonesian) "Warna Shadow Kustom" else "Custom Shadow Color",
                shadowColorArgb,
                true,
            )
            TextColorTarget.OUTLINE -> Triple(
                if (s.isIndonesian) "Warna Outline Kustom" else "Custom Outline Color",
                outlineColorArgb,
                false,
            )
            TextColorTarget.BACKDROP -> Triple(
                if (s.isIndonesian) "Warna Backdrop Kustom" else "Custom Backdrop Color",
                backdropColorArgb,
                true,
            )
        }
        CustomColorPickerDialog(
            title = pickerTitle,
            initialColorArgb = initialPickerColor,
            allowAlpha = allowAlpha,
            onDismiss = { customPickerTarget = null },
            onConfirm = { pickedArgb ->
                when (pickerTarget) {
                    TextColorTarget.FONT -> colorArgb = pickedArgb
                    TextColorTarget.SHADOW -> {
                        shadowColorArgb = pickedArgb
                        hasShadow = true
                    }
                    TextColorTarget.OUTLINE -> {
                        outlineColorArgb = pickedArgb
                        hasOutline = true
                    }
                    TextColorTarget.BACKDROP -> {
                        backdropColorArgb = pickedArgb
                        hasBackdropPill = true
                    }
                }
                customPickerTarget = null
            },
        )
    }
}

@Composable
private fun EffectColorControlRow(
    label: String,
    enabled: Boolean,
    selectedColorArgb: Int,
    swatchAlpha: Int?,
    onToggle: () -> Unit,
    onSelectColor: (Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
    customTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = enabled,
            onClick = onToggle,
            label = { Text(label, maxLines = 1, softWrap = false) },
            modifier = Modifier.widthIn(min = 86.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            ColorSwatchStrip(
                selectedColorArgb = selectedColorArgb,
                preserveAlpha = swatchAlpha,
                onSelectColor = onSelectColor,
                onOpenCustomPicker = onOpenCustomPicker,
                customTag = customTag,
            )
        }
    }
}

@Composable
private fun ColorSwatchStrip(
    selectedColorArgb: Int,
    preserveAlpha: Int?,
    onSelectColor: (Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
    customTag: String,
) {
    val selectedRgb = selectedColorArgb and 0x00FFFFFF
    val matchesPreset = TEXT_COLOR_PALETTE.any { (it.toArgb() and 0x00FFFFFF) == selectedRgb }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "custom_color_btn") {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenCustomPicker)
                    .testTag(customTag),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (!matchesPreset) 30.dp else 26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red,
                                )
                            )
                        )
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(if (!matchesPreset) Color(selectedColorArgb or (0xFF shl 24)) else Color(0xFF1E1D1C)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Custom color",
                        tint = if (!matchesPreset) {
                            val lum = android.graphics.Color.red(selectedColorArgb) * 0.299f +
                                android.graphics.Color.green(selectedColorArgb) * 0.587f +
                                android.graphics.Color.blue(selectedColorArgb) * 0.114f
                            if (lum > 150f) Color.Black else Color.White
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        items(TEXT_COLOR_PALETTE) { swatch ->
            val rawArgb = swatch.toArgb()
            val targetArgb = if (preserveAlpha != null) {
                android.graphics.Color.argb(
                    preserveAlpha,
                    android.graphics.Color.red(rawArgb),
                    android.graphics.Color.green(rawArgb),
                    android.graphics.Color.blue(rawArgb),
                )
            } else {
                rawArgb
            }
            val selected = (rawArgb and 0x00FFFFFF) == selectedRgb
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelectColor(targetArgb) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 28.dp else 22.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.7f),
                            shape = CircleShape,
                        )
                )
            }
        }
    }
}

@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialColorArgb: Int,
    allowAlpha: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val s = LocalAppStrings.current
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColorArgb, it) }
    }
    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2]) }
    var alpha by remember(initialColorArgb) {
        mutableFloatStateOf(if (allowAlpha) android.graphics.Color.alpha(initialColorArgb) / 255f else 1f)
    }

    val currentArgb = remember(hue, sat, value, alpha, allowAlpha) {
        val a = if (allowAlpha) (alpha * 255f).roundToInt().coerceIn(20, 255) else 255
        android.graphics.Color.HSVToColor(a, floatArrayOf(hue, sat, value))
    }
    var hexInput by remember(initialColorArgb) {
        mutableStateOf(String.format("%06X", initialColorArgb and 0x00FFFFFF))
    }
    LaunchedEffect(hue, sat, value) {
        hexInput = String.format("%06X", currentArgb and 0x00FFFFFF)
    }

    val pureHueColor = remember(hue) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2B2A28))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(currentArgb)),
                    )
                }

                // Hue
                Column {
                    Text(
                        text = if (s.isIndonesian) "Hue (${hue.roundToInt()}°)" else "Hue (${hue.roundToInt()}°)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFF0000),
                                        Color(0xFFFFFF00),
                                        Color(0xFF00FF00),
                                        Color(0xFF00FFFF),
                                        Color(0xFF0000FF),
                                        Color(0xFFFF00FF),
                                        Color(0xFFFF0000),
                                    )
                                )
                            )
                    )
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        valueRange = 0f..360f,
                    )
                }

                // Saturation
                Column {
                    Text(
                        text = if (s.isIndonesian) "Saturasi (${(sat * 100).roundToInt()}%)" else "Saturation (${(sat * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, value))),
                                        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, value))),
                                    )
                                )
                            )
                    )
                    Slider(
                        value = sat,
                        onValueChange = { sat = it },
                        valueRange = 0f..1f,
                    )
                }

                // Brightness / Value
                Column {
                    Text(
                        text = if (s.isIndonesian) "Kecerahan (${(value * 100).roundToInt()}%)" else "Brightness (${(value * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Black, pureHueColor)
                                )
                            )
                    )
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..1f,
                    )
                }

                if (allowAlpha) {
                    Column {
                        Text(
                            text = if (s.isIndonesian) "Transparansi (${(alpha * 100).roundToInt()}%)" else "Opacity (${(alpha * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Slider(
                            value = alpha,
                            onValueChange = { alpha = it },
                            valueRange = 0.1f..1f,
                        )
                    }
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                        hexInput = cleaned
                        if (cleaned.length == 6) {
                            runCatching {
                                val parsed = android.graphics.Color.parseColor("#$cleaned")
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(parsed, hsv)
                                hue = hsv[0]
                                sat = hsv[1]
                                value = hsv[2]
                            }
                        }
                    },
                    prefix = { Text("#") },
                    label = { Text("Hex") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentArgb) }) {
                Text(s.apply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}
