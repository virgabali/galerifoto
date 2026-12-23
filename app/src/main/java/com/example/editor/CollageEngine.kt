package com.example.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CollageLayout(val labelEn: String, val labelId: String) {
    CLASSIC_GRID("Grid", "Kotak"),
    SPLIT_VERTICAL("Columns", "Kolom"),
    SPLIT_HORIZONTAL("Rows", "Baris"),
    HERO_TOP("Hero Top", "Utama Atas"),
    HERO_LEFT("Hero Left", "Utama Kiri"),
    MAGAZINE("Magazine", "Majalah"),
    FILM_STRIP("Film Strip", "Strip Film"),
}

enum class CollageTheme(
    val labelEn: String,
    val labelId: String,
    val bgStartArgb: Int,
    val bgEndArgb: Int,
    val accentArgb: Int,
    val frameStrokeArgb: Int? = null,
    val hasFilmSprockets: Boolean = false,
    val hasMinimalDots: Boolean = false,
) {
    MINIMAL_WHITE(
        labelEn = "Pure Minimal",
        labelId = "Minimalis",
        bgStartArgb = Color.rgb(252, 251, 249),
        bgEndArgb = Color.rgb(240, 238, 234),
        accentArgb = Color.rgb(233, 84, 32),
        frameStrokeArgb = Color.rgb(225, 222, 218),
    ),
    ROYAL_NAVY(
        labelEn = "Royal Navy",
        labelId = "Navy & Emas",
        bgStartArgb = Color.rgb(23, 39, 56),
        bgEndArgb = Color.rgb(46, 71, 96),
        accentArgb = Color.rgb(242, 184, 75),
        frameStrokeArgb = Color.rgb(246, 236, 213),
        hasMinimalDots = true,
    ),
    MIDNIGHT_GOLD(
        labelEn = "Midnight Gold",
        labelId = "Malam Emas",
        bgStartArgb = Color.rgb(16, 16, 20),
        bgEndArgb = Color.rgb(30, 28, 36),
        accentArgb = Color.rgb(235, 191, 98),
        frameStrokeArgb = Color.rgb(235, 191, 98),
    ),
    PASTEL_DREAM(
        labelEn = "Pastel Dream",
        labelId = "Pastel",
        bgStartArgb = Color.rgb(228, 234, 255),
        bgEndArgb = Color.rgb(252, 230, 243),
        accentArgb = Color.rgb(139, 92, 246),
        frameStrokeArgb = Color.WHITE,
    ),
    WARM_TERRACOTTA(
        labelEn = "Terracotta",
        labelId = "Terakota",
        bgStartArgb = Color.rgb(247, 229, 216),
        bgEndArgb = Color.rgb(230, 198, 176),
        accentArgb = Color.rgb(186, 74, 32),
        frameStrokeArgb = Color.rgb(255, 249, 244),
    ),
    RETRO_FILM(
        labelEn = "Retro Film",
        labelId = "Film Klasik",
        bgStartArgb = Color.rgb(20, 19, 18),
        bgEndArgb = Color.rgb(34, 31, 29),
        accentArgb = Color.rgb(245, 158, 11),
        frameStrokeArgb = Color.rgb(218, 210, 198),
        hasFilmSprockets = true,
    ),
    SAKURA_BLUSH(
        labelEn = "Sakura",
        labelId = "Sakura",
        bgStartArgb = Color.rgb(255, 240, 246),
        bgEndArgb = Color.rgb(255, 214, 231),
        accentArgb = Color.rgb(236, 72, 153),
        frameStrokeArgb = Color.WHITE,
    ),
    NEON_CYBER(
        labelEn = "Cyber Neon",
        labelId = "Neon Siber",
        bgStartArgb = Color.rgb(14, 10, 38),
        bgEndArgb = Color.rgb(32, 14, 62),
        accentArgb = Color.rgb(0, 240, 255),
        frameStrokeArgb = Color.rgb(0, 240, 255),
    ),
}

enum class CollageAspectRatio(val label: String, val widthRatio: Float, val heightRatio: Float) {
    SQUARE("1:1", 1f, 1f),
    PORTRAIT("4:5", 4f, 5f),
    THREE_FOUR("3:4", 3f, 4f),
    TWO_THREE("2:3", 2f, 3f),
    STORY("9:16", 9f, 16f),
    FIVE_FOUR("5:4", 5f, 4f),
    FOUR_THREE("4:3", 4f, 3f),
    THREE_TWO("3:2", 3f, 2f),
    LANDSCAPE("16:9", 16f, 9f);

    val isVertical: Boolean get() = heightRatio > widthRatio
    val isHorizontal: Boolean get() = widthRatio > heightRatio
}

/**
 * Resolution presets for collage export, from HD 720p up to 12 MP.
 * Dimensions are computed to match the target total pixel count while preserving aspect ratio.
 */
enum class CollageExportResolution(
    val label: String,
    val detailEn: String,
    val detailId: String,
    val targetPixels: Long,
) {
    HD_720P(
        label = "HD 720p",
        detailEn = "Fast & lightweight",
        detailId = "Cepat & hemat ruang",
        targetPixels = 1280L * 720L,
    ),
    FHD_1080P(
        label = "FHD 1080p",
        detailEn = "Crisp for social & screen",
        detailId = "Tajam untuk sosmed & layar",
        targetPixels = 1920L * 1080L,
    ),
    MP_2(
        label = "2 MP",
        detailEn = "Standard HD quality",
        detailId = "Kualitas HD standar",
        targetPixels = 2_000_000L,
    ),
    MP_5(
        label = "5 MP",
        detailEn = "High detail & small print",
        detailId = "Detail tinggi & cetak kecil",
        targetPixels = 5_000_000L,
    ),
    MP_8(
        label = "8 MP",
        detailEn = "4K class ultra sharp",
        detailId = "Setara 4K sangat tajam",
        targetPixels = 8_000_000L,
    ),
    MP_12(
        label = "12 MP",
        detailEn = "Maximum print hi-res",
        detailId = "Resolusi maksimal siap cetak",
        targetPixels = 12_000_000L,
    );

    fun computeDimensions(aspectRatio: CollageAspectRatio): Pair<Int, Int> {
        val ar = (aspectRatio.widthRatio / aspectRatio.heightRatio).coerceIn(0.25f, 4f)
        val rawH = sqrt(targetPixels.toDouble() / ar.toDouble())
        val rawW = rawH * ar.toDouble()
        val w = ((rawW / 2.0).roundToInt() * 2).coerceAtLeast(256)
        val h = ((rawH / 2.0).roundToInt() * 2).coerceAtLeast(256)
        return w to h
    }
}

/**
 * Resolution-independent per-photo crop framing inside a collage slot.
 *
 * [zoom] in [1f..4f] multiplies the center-crop fill scale.
 * [panX] and [panY] in [-1f..1f] represent the normalized offset across the available
 * image overflow (`maxPanX` / `maxPanY`), guaranteeing edge-to-edge coverage with no gaps
 * and identical framing between preview and 12 MP export.
 */
data class CollageSlotTransform(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    val isDefault: Boolean
        get() = zoom <= 1.005f && kotlin.math.abs(panX) <= 0.005f && kotlin.math.abs(panY) <= 0.005f

    fun clamped(): CollageSlotTransform = copy(
        zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM),
        panX = panX.coerceIn(-1f, 1f),
        panY = panY.coerceIn(-1f, 1f),
    )

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
        val DEFAULT = CollageSlotTransform()
    }
}

object CollageEngine {

    /**
     * Computes normalized [0f..1f] slot rectangles for [count] (2..9) photos.
     */
    fun computeSlots(
        layout: CollageLayout,
        count: Int,
        spacingFraction: Float,
        hasFilmSprockets: Boolean = false,
    ): List<RectF> {
        val safeCount = count.coerceIn(2, 9)
        val gap = spacingFraction.coerceIn(0f, 0.05f)
        val outerX = if (hasFilmSprockets) max(0.075f, gap * 1.4f + 0.03f) else max(0.02f, gap * 1.3f)
        val outerY = max(0.02f, gap * 1.3f)
        val area = RectF(outerX, outerY, 1f - outerX, 1f - outerY)

        return when (layout) {
            CollageLayout.SPLIT_VERTICAL -> buildColumns(area, safeCount, gap)
            CollageLayout.SPLIT_HORIZONTAL -> buildRows(area, safeCount, gap)
            CollageLayout.FILM_STRIP -> buildFilmStrip(area, safeCount, gap)
            CollageLayout.HERO_TOP -> buildHeroTop(area, safeCount, gap)
            CollageLayout.HERO_LEFT -> buildHeroLeft(area, safeCount, gap)
            CollageLayout.MAGAZINE -> buildMagazine(area, safeCount, gap)
            CollageLayout.CLASSIC_GRID -> buildBalancedGrid(area, safeCount, gap)
        }
    }

    private fun buildColumns(area: RectF, count: Int, gap: Float): List<RectF> {
        val totalGap = gap * (count - 1)
        val colW = (area.width() - totalGap) / count
        return List(count) { i ->
            val l = area.left + i * (colW + gap)
            RectF(l, area.top, l + colW, area.bottom)
        }
    }

    private fun buildRows(area: RectF, count: Int, gap: Float): List<RectF> {
        val totalGap = gap * (count - 1)
        val rowH = (area.height() - totalGap) / count
        return List(count) { i ->
            val t = area.top + i * (rowH + gap)
            RectF(area.left, t, area.right, t + rowH)
        }
    }

    private fun buildFilmStrip(area: RectF, count: Int, gap: Float): List<RectF> {
        val effectiveGap = max(gap, 0.016f)
        return if (count <= 4) {
            buildRows(area, count, effectiveGap)
        } else {
            buildBalancedGrid(area, count, effectiveGap)
        }
    }

    private fun buildHeroTop(area: RectF, count: Int, gap: Float): List<RectF> {
        if (count == 2) {
            val topH = (area.height() - gap) * 0.62f
            return listOf(
                RectF(area.left, area.top, area.right, area.top + topH),
                RectF(area.left, area.top + topH + gap, area.right, area.bottom),
            )
        }
        val heroFrac = if (count <= 4) 0.56f else 0.48f
        val heroH = (area.height() - gap) * heroFrac
        val restRect = RectF(area.left, area.top + heroH + gap, area.right, area.bottom)
        val restSlots = if (count - 1 <= 4) {
            buildColumns(restRect, count - 1, gap)
        } else {
            buildBalancedGrid(restRect, count - 1, gap)
        }
        return listOf(RectF(area.left, area.top, area.right, area.top + heroH)) + restSlots
    }

    private fun buildHeroLeft(area: RectF, count: Int, gap: Float): List<RectF> {
        if (count == 2) {
            val leftW = (area.width() - gap) * 0.60f
            return listOf(
                RectF(area.left, area.top, area.left + leftW, area.bottom),
                RectF(area.left + leftW + gap, area.top, area.right, area.bottom),
            )
        }
        val heroFrac = if (count <= 4) 0.56f else 0.48f
        val heroW = (area.width() - gap) * heroFrac
        val rightRect = RectF(area.left + heroW + gap, area.top, area.right, area.bottom)
        val restSlots = if (count - 1 <= 3) {
            buildRows(rightRect, count - 1, gap)
        } else {
            buildBalancedGrid(rightRect, count - 1, gap)
        }
        return listOf(RectF(area.left, area.top, area.left + heroW, area.bottom)) + restSlots
    }

    private fun buildMagazine(area: RectF, count: Int, gap: Float): List<RectF> {
        if (count <= 2) return buildHeroTop(area, count, gap)
        if (count == 3) {
            val leftW = (area.width() - gap) * 0.58f
            val rightL = area.left + leftW + gap
            val topH = (area.height() - gap) * 0.44f
            return listOf(
                RectF(area.left, area.top, area.left + leftW, area.bottom),
                RectF(rightL, area.top, area.right, area.top + topH),
                RectF(rightL, area.top + topH + gap, area.right, area.bottom),
            )
        }
        val topH = (area.height() - gap) * 0.52f
        val topRect = RectF(area.left, area.top, area.right, area.top + topH)
        val botRect = RectF(area.left, area.top + topH + gap, area.right, area.bottom)
        val topCount = min(2, count - 2)
        val topSlots = buildHeroLeft(topRect, topCount, gap)
        val botCount = count - topCount
        val botSlots = buildBalancedGrid(botRect, botCount, gap)
        return topSlots + botSlots
    }

    private fun buildBalancedGrid(area: RectF, count: Int, gap: Float): List<RectF> {
        val cols = when (count) {
            2 -> 2
            3 -> 3
            4 -> 2
            5, 6 -> 3
            else -> ceil(sqrt(count.toDouble())).toInt()
        }
        val rows = ceil(count.toDouble() / cols).toInt()
        val rowH = (area.height() - gap * (rows - 1)) / rows
        val result = ArrayList<RectF>(count)
        var idx = 0
        for (r in 0 until rows) {
            val remaining = count - idx
            val itemsInRow = if (r == rows - 1) remaining else min(cols, remaining)
            val colW = (area.width() - gap * (itemsInRow - 1)) / itemsInRow
            val top = area.top + r * (rowH + gap)
            for (c in 0 until itemsInRow) {
                val left = area.left + c * (colW + gap)
                result.add(RectF(left, top, left + colW, top + rowH))
                idx++
            }
        }
        return result
    }

    /**
     * Computes maximum pan travel in pixels for a bitmap of size [bmpW]×[bmpH] drawn inside
     * a slot of size [slotW]×[slotH] at [zoom].
     */
    fun computeMaxPanPx(
        bmpW: Float,
        bmpH: Float,
        slotW: Float,
        slotH: Float,
        zoom: Float,
    ): Pair<Float, Float> {
        if (bmpW <= 0f || bmpH <= 0f || slotW <= 0f || slotH <= 0f) return 0f to 0f
        val safeZoom = zoom.coerceIn(CollageSlotTransform.MIN_ZOOM, CollageSlotTransform.MAX_ZOOM)
        val baseScale = max(slotW / bmpW, slotH / bmpH)
        val totalScale = baseScale * safeZoom
        val maxPanX = max(0f, (bmpW * totalScale - slotW) / 2f)
        val maxPanY = max(0f, (bmpH * totalScale - slotH) / 2f)
        return maxPanX to maxPanY
    }

    private fun drawBackgroundAndOrnaments(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: CollageTheme,
        useSprockets: Boolean,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width,
                height,
                theme.bgStartArgb,
                theme.bgEndArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        if (useSprockets) {
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 248, 246, 240)
            }
            val stripMargin = width * 0.018f
            val holeW = width * 0.028f
            val holeH = height * 0.022f
            val holes = 14
            val stepY = height / holes
            for (i in 0 until holes) {
                val y = i * stepY + (stepY - holeH) / 2f
                canvas.drawRoundRect(
                    RectF(stripMargin, y, stripMargin + holeW, y + holeH),
                    holeW * 0.25f,
                    holeW * 0.25f,
                    holePaint,
                )
                canvas.drawRoundRect(
                    RectF(width - stripMargin - holeW, y, width - stripMargin, y + holeH),
                    holeW * 0.25f,
                    holeW * 0.25f,
                    holePaint,
                )
            }
        } else if (theme.hasMinimalDots) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 255, 255, 255)
            }
            val dotR = min(width, height) * 0.006f
            canvas.drawCircle(width * 0.04f, height * 0.016f, dotR, dotPaint)
            canvas.drawCircle(width * 0.065f, height * 0.016f, dotR, dotPaint)
            canvas.drawCircle(width * 0.09f, height * 0.016f, dotR, dotPaint)
        }
    }

    private fun drawSlot(
        canvas: Canvas,
        rect: RectF,
        bmp: Bitmap?,
        transform: CollageSlotTransform,
        cornerRadiusFraction: Float,
        minDim: Float,
        theme: CollageTheme,
        isSelected: Boolean,
        isSwapSource: Boolean,
        bitmapPaint: Paint,
        placeholderPaint: Paint,
    ) {
        if (rect.width() <= 0.5f || rect.height() <= 0.5f) return
        val maxSlotR = min(rect.width(), rect.height()) * 0.35f
        val cornerR = maxSlotR * cornerRadiusFraction.coerceIn(0f, 1f)

        val clipPath = Path().apply {
            addRoundRect(rect, cornerR, cornerR, Path.Direction.CW)
        }

        val save = canvas.save()
        canvas.clipPath(clipPath)
        if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
            val safeBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                bmp.config == Bitmap.Config.HARDWARE
            ) {
                runCatching { bmp.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            } else {
                bmp
            }
            if (safeBmp != null) {
                drawBitmapWithTransform(canvas, safeBmp, rect, transform, bitmapPaint)
                if (safeBmp !== bmp) safeBmp.recycle()
            } else {
                canvas.drawRect(rect, placeholderPaint)
            }
        } else {
            canvas.drawRect(rect, placeholderPaint)
        }
        canvas.restoreToCount(save)

        val strokeColor = theme.frameStrokeArgb
        if (strokeColor != null) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = strokeColor
                strokeWidth = max(2f, minDim * 0.0045f)
            }
            canvas.drawRoundRect(rect, cornerR, cornerR, borderPaint)
        }

        if (isSwapSource) {
            val swapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.rgb(233, 84, 32)
                strokeWidth = max(5f, minDim * 0.014f)
            }
            canvas.drawRoundRect(rect, cornerR, cornerR, swapPaint)
        } else if (isSelected) {
            val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.rgb(242, 184, 75)
                strokeWidth = max(4f, minDim * 0.010f)
            }
            canvas.drawRoundRect(rect, cornerR, cornerR, selPaint)
        }
    }

    /**
     * Draws the full collage onto an Android [Canvas] of [width] x [height] pixels.
     * Used for the live interactive preview!
     */
    fun drawCollageToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        bitmaps: List<Bitmap?>,
        layout: CollageLayout,
        theme: CollageTheme,
        spacingFraction: Float,
        cornerRadiusFraction: Float,
        slotTransforms: List<CollageSlotTransform> = emptyList(),
        selectedSlotIndex: Int? = null,
        selectedSwapIndex: Int? = null,
    ) {
        if (!width.isFinite() || !height.isFinite() || width <= 1f || height <= 1f) return
        if (bitmaps.size < 2) {
            val useSprockets = theme.hasFilmSprockets || layout == CollageLayout.FILM_STRIP
            drawBackgroundAndOrnaments(canvas, width, height, theme, useSprockets)
            return
        }
        val count = bitmaps.size.coerceIn(2, 9)
        val useSprockets = theme.hasFilmSprockets || layout == CollageLayout.FILM_STRIP
        val slots = computeSlots(layout, count, spacingFraction, hasFilmSprockets = useSprockets)

        drawBackgroundAndOrnaments(canvas, width, height, theme, useSprockets)

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 128, 128, 128)
        }
        val minDim = min(width, height)

        slots.forEachIndexed { index, normSlot ->
            val rect = RectF(
                normSlot.left * width,
                normSlot.top * height,
                normSlot.right * width,
                normSlot.bottom * height,
            )
            val transform = slotTransforms.getOrNull(index) ?: CollageSlotTransform.DEFAULT
            drawSlot(
                canvas = canvas,
                rect = rect,
                bmp = bitmaps.getOrNull(index),
                transform = transform,
                cornerRadiusFraction = cornerRadiusFraction,
                minDim = minDim,
                theme = theme,
                isSelected = selectedSlotIndex == index,
                isSwapSource = selectedSwapIndex == index,
                bitmapPaint = bitmapPaint,
                placeholderPaint = placeholderPaint,
            )
        }
    }

    private fun drawBitmapWithTransform(
        canvas: Canvas,
        bmp: Bitmap,
        dest: RectF,
        transform: CollageSlotTransform,
        paint: Paint,
    ) {
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val dw = dest.width()
        val dh = dest.height()
        if (bw <= 0f || bh <= 0f || dw <= 0f || dh <= 0f) return

        val t = transform.clamped()
        val baseScale = max(dw / bw, dh / bh)
        val totalScale = baseScale * t.zoom
        val scaledW = bw * totalScale
        val scaledH = bh * totalScale

        val maxPanX = max(0f, (scaledW - dw) / 2f)
        val maxPanY = max(0f, (scaledH - dh) / 2f)

        val dx = dest.centerX() - scaledW / 2f + t.panX * maxPanX
        val dy = dest.centerY() - scaledH / 2f + t.panY * maxPanY

        val matrix = Matrix().apply {
            setScale(totalScale, totalScale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(bmp, matrix, paint)
    }

    /**
     * Memory-safe streaming hi-res renderer supporting up to 12 MP without OOM.
     * Decodes, draws, and immediately recycles ONE photo per slot directly onto the output Canvas.
     */
    fun renderHighResCollageStreaming(
        slotCount: Int,
        layout: CollageLayout,
        theme: CollageTheme,
        aspectRatio: CollageAspectRatio,
        spacingFraction: Float,
        cornerRadiusFraction: Float,
        resolution: CollageExportResolution,
        slotTransforms: List<CollageSlotTransform>,
        decodeSlotBitmap: (slotIndex: Int, requiredMaxDim: Int) -> Bitmap?,
        onProgress: ((completed: Int, total: Int) -> Unit)? = null,
    ): Bitmap {
        val count = slotCount.coerceIn(2, 9)
        val (w, h) = resolution.computeDimensions(aspectRatio)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(out)
            val useSprockets = theme.hasFilmSprockets || layout == CollageLayout.FILM_STRIP
            val slots = computeSlots(layout, count, spacingFraction, hasFilmSprockets = useSprockets)

            drawBackgroundAndOrnaments(canvas, w.toFloat(), h.toFloat(), theme, useSprockets)

            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(45, 128, 128, 128)
            }
            val minDim = min(w.toFloat(), h.toFloat())
            var decodedCount = 0

            slots.forEachIndexed { index, normSlot ->
                val rect = RectF(
                    normSlot.left * w,
                    normSlot.top * h,
                    normSlot.right * w,
                    normSlot.bottom * h,
                )
                val transform = (slotTransforms.getOrNull(index) ?: CollageSlotTransform.DEFAULT).clamped()
                // Decode only enough pixels for this slot at its current zoom level (keeps RAM low!)
                val slotMaxSide = max(rect.width(), rect.height())
                val requiredMaxDim = (slotMaxSide * transform.zoom * 1.25f)
                    .roundToInt()
                    .coerceIn(720, 4096)

                val slotBmp = decodeSlotBitmap(index, requiredMaxDim)
                try {
                    if (slotBmp != null && !slotBmp.isRecycled) {
                        decodedCount++
                    }
                    drawSlot(
                        canvas = canvas,
                        rect = rect,
                        bmp = slotBmp,
                        transform = transform,
                        cornerRadiusFraction = cornerRadiusFraction,
                        minDim = minDim,
                        theme = theme,
                        isSelected = false,
                        isSwapSource = false,
                        bitmapPaint = bitmapPaint,
                        placeholderPaint = placeholderPaint,
                    )
                } finally {
                    if (slotBmp != null && !slotBmp.isRecycled) {
                        slotBmp.recycle()
                    }
                }
                onProgress?.invoke(index + 1, count)
            }

            if (decodedCount < 2) {
                error("Unable to decode photos for collage")
            }
            return out
        } catch (t: Throwable) {
            if (!out.isRecycled) out.recycle()
            throw t
        }
    }
}
