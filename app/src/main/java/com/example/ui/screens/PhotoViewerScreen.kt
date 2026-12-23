package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LocalAppStrings
import com.example.data.PhotoItem
import com.example.ui.components.RawBadgePill
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewerScreen(
    photos: List<PhotoItem>,
    initialIndex: Int,
    onBack: () -> Unit,
    onEdit: (PhotoItem) -> Unit,
    onShare: (PhotoItem) -> Unit,
    onCopy: (PhotoItem) -> Unit,
    onMove: (PhotoItem) -> Unit,
    onShowInfo: (PhotoItem) -> Unit,
    onDelete: (PhotoItem) -> Unit,
    onPageChanged: (Int) -> Unit = {},
) {
    val s = LocalAppStrings.current
    BackHandler(onBack = onBack)

    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    var showChrome by remember { mutableStateOf(true) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var isVerticalDragging by remember { mutableStateOf(false) }
    var backdropAlpha by remember { mutableFloatStateOf(1f) }
    var isDismissing by remember { mutableStateOf(false) }

    val activePhoto = photos.getOrElse(pagerState.currentPage) { photos.first() }

    LaunchedEffect(photos) {
        if (pagerState.currentPage != safeInitial) {
            pagerState.scrollToPage(safeInitial)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        currentZoom = 1f
        backdropAlpha = 1f
        isVerticalDragging = false
        onPageChanged(pagerState.currentPage)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A).copy(alpha = backdropAlpha)),
    ) {
        val isWideScreen = maxWidth >= 600.dp

        HorizontalPager(
            state = pagerState,
            key = { page -> photos.getOrNull(page)?.id ?: page },
            userScrollEnabled = currentZoom <= 1.04f && !isVerticalDragging && !isDismissing,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val photo = photos.getOrNull(page) ?: return@HorizontalPager
            ZoomablePhotoPage(
                photo = photo,
                isActivePage = page == pagerState.currentPage,
                onTap = { if (!isDismissing) showChrome = !showChrome },
                onSwipeUpInfo = { if (!isDismissing) onShowInfo(photo) },
                onSwipeDownStart = {
                    isDismissing = true
                    showChrome = false
                },
                onSwipeDownClose = onBack,
                onVerticalDragStateChanged = { dragging ->
                    if (page == pagerState.currentPage) {
                        isVerticalDragging = dragging
                    }
                },
                onBackdropAlphaChanged = { alpha ->
                    if (page == pagerState.currentPage) {
                        backdropAlpha = alpha
                    }
                },
                onZoomChanged = { zoom ->
                    if (page == pagerState.currentPage) {
                        currentZoom = zoom
                    }
                },
            )
        }

        AnimatedVisibility(
            visible = showChrome && !isDismissing && backdropAlpha > 0.88f,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = if (isWideScreen) 24.dp else 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("viewer_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePhoto.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${activePhoto.bucketName} • ${pagerState.currentPage + 1}/${photos.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                    if (activePhoto.isRaw) {
                        RawBadgePill(
                            label = activePhoto.rawExtension ?: "RAW",
                            modifier = Modifier.padding(end = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = { onShowInfo(activePhoto) },
                        modifier = Modifier.testTag("viewer_info_top_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = s.info,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showChrome && !isDismissing && backdropAlpha > 0.88f,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = if (isWideScreen) 28.dp else 12.dp, vertical = if (isWideScreen) 20.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 8.dp else 6.dp),
                ) {
                    // Minimal frosted drag-handle cue for swipe-up photo info
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.5.dp)
                            .background(
                                color = Color.White.copy(alpha = 0.34f),
                                shape = RoundedCornerShape(999.dp),
                            )
                    )

                    val pillShape = RoundedCornerShape(999.dp)
                    Surface(
                        shape = pillShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.08f),
                                )
                            ),
                        ),
                        shadowElevation = 18.dp,
                        tonalElevation = 0.dp,
                        modifier = if (isWideScreen) {
                            Modifier.widthIn(min = 520.dp, max = 720.dp)
                        } else {
                            Modifier.fillMaxWidth().widthIn(max = 420.dp)
                        },
                    ) {
                        Box(
                            modifier = Modifier.background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xEB1E2229),
                                        Color(0xE8121419),
                                    )
                                ),
                                shape = pillShape,
                            )
                        ) {
                            val showMoveOrDelete = activePhoto.bucketId != -1L
                            val dangerTint = Color(0xFFFF6B6B)

                            if (isWideScreen) {
                                // Tablet / Wide-Screen Studio Dock: sleek horizontal pill buttons with subtle dividers
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Button(
                                        onClick = { onEdit(activePhoto) },
                                        shape = pillShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(
                                            defaultElevation = 4.dp,
                                            pressedElevation = 1.dp,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("viewer_edit_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = s.edit,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }

                                    PillDivider()

                                    TabletPillAction(
                                        icon = Icons.Filled.Share,
                                        label = s.share,
                                        onClick = { onShare(activePhoto) },
                                        modifier = Modifier.testTag("viewer_share_button"),
                                    )
                                    TabletPillAction(
                                        icon = Icons.Filled.ContentCopy,
                                        label = s.copyFolder,
                                        onClick = { onCopy(activePhoto) },
                                        modifier = Modifier.testTag("viewer_copy_button"),
                                    )
                                    if (showMoveOrDelete) {
                                        TabletPillAction(
                                            icon = Icons.Filled.DriveFileMove,
                                            label = s.moveFolder,
                                            onClick = { onMove(activePhoto) },
                                            modifier = Modifier.testTag("viewer_move_button"),
                                        )
                                    }
                                    TabletPillAction(
                                        icon = Icons.Filled.Info,
                                        label = s.info,
                                        onClick = { onShowInfo(activePhoto) },
                                        modifier = Modifier.testTag("viewer_info_button"),
                                    )

                                    if (showMoveOrDelete) {
                                        PillDivider()
                                        Surface(
                                            onClick = { onDelete(activePhoto) },
                                            shape = pillShape,
                                            color = dangerTint.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("viewer_delete_button"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = s.delete,
                                                    tint = dangerTint,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Text(
                                                    text = s.delete,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dangerTint,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Phone Compact Dock: balanced single-row pill with zero clipping
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Button(
                                        onClick = { onEdit(activePhoto) },
                                        shape = pillShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("viewer_edit_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = s.edit,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }

                                    PillDivider(modifier = Modifier.padding(horizontal = 2.dp))

                                    ViewerActionIcon(
                                        icon = Icons.Filled.Share,
                                        label = s.share,
                                        onClick = { onShare(activePhoto) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("viewer_share_button"),
                                    )
                                    ViewerActionIcon(
                                        icon = Icons.Filled.ContentCopy,
                                        label = s.copyFolder,
                                        onClick = { onCopy(activePhoto) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("viewer_copy_button"),
                                    )
                                    if (showMoveOrDelete) {
                                        ViewerActionIcon(
                                            icon = Icons.Filled.DriveFileMove,
                                            label = s.moveFolder,
                                            onClick = { onMove(activePhoto) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("viewer_move_button"),
                                        )
                                        ViewerActionIcon(
                                            icon = Icons.Filled.DeleteOutline,
                                            label = s.delete,
                                            tint = dangerTint,
                                            onClick = { onDelete(activePhoto) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("viewer_delete_button"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.14f))
    )
}

@Composable
private fun TabletPillAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint.copy(alpha = 0.94f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = tint.copy(alpha = 0.92f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ViewerActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(48.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint.copy(alpha = 0.95f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                color = tint.copy(alpha = 0.84f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    photo: PhotoItem,
    isActivePage: Boolean,
    onTap: () -> Unit,
    onSwipeUpInfo: () -> Unit,
    onSwipeDownStart: () -> Unit,
    onSwipeDownClose: () -> Unit,
    onVerticalDragStateChanged: (Boolean) -> Unit,
    onBackdropAlphaChanged: (Float) -> Unit,
    onZoomChanged: (Float) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scaleAnim = remember(photo.id) { Animatable(1f) }
    var panOffset by remember(photo.id) { mutableStateOf(Offset.Zero) }
    val dragOffsetY = remember(photo.id) { Animatable(0f) }
    val dragOffsetX = remember(photo.id) { Animatable(0f) }
    val photoAlpha = remember(photo.id) { Animatable(1f) }
    val backdropAnim = remember(photo.id) { Animatable(1f) }

    val latestOnSwipeUp by rememberUpdatedState(onSwipeUpInfo)
    val latestOnSwipeDownStart by rememberUpdatedState(onSwipeDownStart)
    val latestOnSwipeDown by rememberUpdatedState(onSwipeDownClose)
    val latestOnDragState by rememberUpdatedState(onVerticalDragStateChanged)
    val latestOnBackdrop by rememberUpdatedState(onBackdropAlphaChanged)

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            scaleAnim.snapTo(1f)
            panOffset = Offset.Zero
            dragOffsetY.snapTo(0f)
            dragOffsetX.snapTo(0f)
            photoAlpha.snapTo(1f)
            backdropAnim.snapTo(1f)
            latestOnDragState(false)
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(600f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(photo.id) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onDoubleTap = {
                            scope.launch {
                                val resetSpec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                )
                                if (scaleAnim.value > 1.15f) {
                                    val startPan = panOffset
                                    val startScale = scaleAnim.value
                                    onZoomChanged(1f)
                                    scaleAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = resetSpec,
                                    ) {
                                        val frac = if (startScale > 1.001f) {
                                            ((value - 1f) / (startScale - 1f)).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        panOffset = Offset(startPan.x * frac, startPan.y * frac)
                                    }
                                    panOffset = Offset.Zero
                                    onZoomChanged(1f)
                                } else {
                                    onZoomChanged(2.5f)
                                    scaleAnim.animateTo(
                                        targetValue = 2.5f,
                                        animationSpec = resetSpec,
                                    )
                                    onZoomChanged(scaleAnim.value)
                                }
                            }
                        },
                    )
                }
                .pointerInput(photo.id, containerHeightPx) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            velocityTracker.resetTracking()
                            if (scaleAnim.value <= 1.04f) {
                                latestOnDragState(true)
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (scaleAnim.value <= 1.04f) {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val delta = change.position - change.previousPosition
                                val rawNextY = dragOffsetY.value + dragAmount
                                val boundedY = if (rawNextY < 0f) {
                                    rawNextY.coerceAtLeast(-containerHeightPx * 0.22f)
                                } else {
                                    rawNextY.coerceAtMost(containerHeightPx * 0.85f)
                                }
                                val nextX = dragOffsetX.value + (delta.x * 0.45f)
                                val dismissFraction = if (boundedY > 0f) {
                                    (boundedY / (containerHeightPx * 0.38f)).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                val nextBackdrop = (1f - dismissFraction * 0.85f).coerceIn(0.15f, 1f)
                                scope.launch {
                                    dragOffsetY.snapTo(boundedY)
                                    if (boundedY > 0f) dragOffsetX.snapTo(nextX)
                                    backdropAnim.snapTo(nextBackdrop)
                                    latestOnBackdrop(nextBackdrop)
                                }
                            }
                        },
                        onDragEnd = {
                            if (scaleAnim.value <= 1.04f) {
                                val currentY = dragOffsetY.value
                                val vy = velocityTracker.calculateVelocity().y
                                val shouldDismiss = (currentY > containerHeightPx * 0.13f && vy > -250f) ||
                                    (currentY > 28f && vy > 850f)
                                val shouldShowInfo = currentY < -containerHeightPx * 0.08f ||
                                    (currentY < -24f && vy < -850f)

                                when {
                                    shouldDismiss -> {
                                        latestOnSwipeDownStart()
                                        scope.launch {
                                            val exitEasing = CubicBezierEasing(0.2f, 0f, 0.2f, 1f)
                                            coroutineScope {
                                                launch {
                                                    dragOffsetY.animateTo(
                                                        targetValue = (currentY + containerHeightPx * 0.55f)
                                                            .coerceAtMost(containerHeightPx * 0.95f),
                                                        animationSpec = tween(220, easing = exitEasing),
                                                    )
                                                }
                                                launch {
                                                    photoAlpha.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = tween(195, easing = exitEasing),
                                                    )
                                                }
                                                launch {
                                                    backdropAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = tween(195, easing = exitEasing),
                                                    ) {
                                                        latestOnBackdrop(value)
                                                    }
                                                }
                                            }
                                            latestOnDragState(false)
                                            latestOnSwipeDown()
                                        }
                                    }
                                    shouldShowInfo -> {
                                        latestOnDragState(false)
                                        scope.launch {
                                            coroutineScope {
                                                launch {
                                                    dragOffsetY.animateTo(
                                                        0f,
                                                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium),
                                                    )
                                                }
                                                launch {
                                                    dragOffsetX.animateTo(
                                                        0f,
                                                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium),
                                                    )
                                                }
                                                launch {
                                                    backdropAnim.animateTo(1f, tween(160)) {
                                                        latestOnBackdrop(value)
                                                    }
                                                }
                                            }
                                        }
                                        latestOnSwipeUp()
                                    }
                                    else -> {
                                        latestOnDragState(false)
                                        scope.launch {
                                            val snapSpec = spring<Float>(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium,
                                            )
                                            coroutineScope {
                                                launch { dragOffsetY.animateTo(0f, snapSpec) }
                                                launch { dragOffsetX.animateTo(0f, snapSpec) }
                                                launch {
                                                    backdropAnim.animateTo(1f, tween(180)) {
                                                        latestOnBackdrop(value)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                latestOnDragState(false)
                            }
                        },
                        onDragCancel = {
                            latestOnDragState(false)
                            scope.launch {
                                val snapSpec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                )
                                coroutineScope {
                                    launch { dragOffsetY.animateTo(0f, snapSpec) }
                                    launch { dragOffsetX.animateTo(0f, snapSpec) }
                                    launch {
                                        backdropAnim.animateTo(1f, tween(160)) {
                                            latestOnBackdrop(value)
                                        }
                                    }
                                }
                            }
                        },
                    )
                }
                .pointerInput(photo.id) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        var isPanningOrZooming = false
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            val pointerCount = pressed.size

                            if (pointerCount >= 2) {
                                isPanningOrZooming = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val newScale = (scaleAnim.value * zoomChange).coerceIn(1f, 5f)
                                scope.launch { scaleAnim.snapTo(newScale) }
                                if (newScale > 1.02f) {
                                    val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                    val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                    panOffset = Offset(
                                        x = (panOffset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                        y = (panOffset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY),
                                    )
                                } else {
                                    panOffset = Offset.Zero
                                }
                                onZoomChanged(newScale)
                                event.changes.forEach { it.consume() }
                            } else if (scaleAnim.value > 1.04f) {
                                val firstChange = pressed.first()
                                val moved = (firstChange.position - startPos).getDistance()
                                if (!isPanningOrZooming && moved >= touchSlop) {
                                    isPanningOrZooming = true
                                }
                                if (isPanningOrZooming) {
                                    val panChange = event.calculatePan()
                                    val curScale = scaleAnim.value
                                    val maxOffsetX = (size.width * (curScale - 1f)) / 2f
                                    val maxOffsetY = (size.height * (curScale - 1f)) / 2f
                                    panOffset = Offset(
                                        x = (panOffset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                        y = (panOffset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY),
                                    )
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val dragProgress = if (dragOffsetY.value > 0f) {
                (dragOffsetY.value / (containerHeightPx * 0.6f)).coerceIn(0f, 1f)
            } else {
                0f
            }
            val dragScale = (1f - dragProgress * 0.28f).coerceIn(0.68f, 1f)
            val cornerFraction = (dragProgress * 22f).coerceIn(0f, 20f)
            val shape = if (abs(dragOffsetY.value) > 4f) RoundedCornerShape(cornerFraction.dp) else RoundedCornerShape(0.dp)

            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photo)
                    .size(1920)
                    .build(),
                contentDescription = photo.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val effectiveScale = scaleAnim.value * dragScale
                        scaleX = effectiveScale
                        scaleY = effectiveScale
                        translationX = panOffset.x + dragOffsetX.value
                        translationY = panOffset.y + dragOffsetY.value
                        alpha = photoAlpha.value
                        this.shape = shape
                        clip = dragProgress > 0.01f
                    },
            )
        }
    }
}
