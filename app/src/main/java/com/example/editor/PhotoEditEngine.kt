package com.example.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.PhotoFrame
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class EditorCategory(val labelEn: String, val labelId: String) {
    RAW("RAW", "RAW"),
    CROP("Crop", "Potong"),
    ADJUST("Adjust", "Sesuaikan"),
    FILTERS("Filters", "Filter"),
    MARKUP("Markup", "Coret"),
}


enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", -1f),
    SQUARE("1:1", 1f),
    R_4_3("4:3", 4f / 3f),
    R_3_2("3:2", 3f / 2f),
    R_16_9("16:9", 16f / 9f),
    R_9_16("9:16", 9f / 16f),
    R_4_5("4:5", 4f / 5f),
}

enum class AdjustTool(
    val labelEn: String,
    val labelId: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float = 0f,
) {
    BRIGHTNESS("Brightness", "Kecerahan", -100f, 100f),
    CONTRAST("Contrast", "Kontras", -100f, 100f),
    EXPOSURE("Exposure", "Eksposur", -100f, 100f),
    HIGHLIGHTS("Highlights", "Sorotan", -100f, 100f),
    SHADOWS("Shadows", "Bayangan", -100f, 100f),
    SATURATION("Saturation", "Saturasi", -100f, 100f),
    SKIN_TONE("Skin Tone", "Warna Kulit", -100f, 100f),
    WARMTH("Warmth", "Kehangatan", -100f, 100f),
    TINT("Tint", "Rona", -100f, 100f),
    BLACK_POINT("Black Pt", "Titik Hitam", -100f, 100f),
    FADE("Fade", "Pudar", 0f, 100f),
    VIGNETTE("Vignette", "Vinyet", 0f, 100f),
    SHARPNESS("Sharpness", "Ketajaman", 0f, 100f),
    NOISE("Noise", "Noise", -100f, 100f),
}

enum class FilterGroup(val labelEn: String, val labelId: String) {
    ALL("All", "Semua"),
    FAVORITES("Favorites", "Favorit"),
    FILM("Fuji & Leica", "Fuji & Leica"),
    AESTHETIC("Aesthetic", "Estetik"),
}

enum class PhotoFilter(
    val labelEn: String,
    val labelId: String,
    val isFilmLook: Boolean = false,
    val isAestheticLook: Boolean = false,
) {
    ORIGINAL("Original", "Asli"),
    // Fujifilm Simulations
    FUJI_CLASSIC_CHROME("Fuji Chrome", "Fuji Chrome", isFilmLook = true),
    FUJI_VELVIA("Fuji Velvia", "Fuji Velvia", isFilmLook = true),
    FUJI_PRO_400H("Fuji 400H", "Fuji 400H", isFilmLook = true),
    FUJI_ETERNA("Fuji Eterna", "Fuji Eterna", isFilmLook = true),
    // Leica Looks
    LEICA_CLASSIC("Leica Classic", "Leica Klasik", isFilmLook = true),
    LEICA_MONOCHROM("Leica Mono", "Leica Mono", isFilmLook = true),
    LEICA_VIVID("Leica Vivid", "Leica Vivid", isFilmLook = true),
    // Aesthetic & Film Looks
    KODAK_PORTRA("Portra 400", "Portra 400", isFilmLook = true, isAestheticLook = true),
    CINESTILL_800T("CineStill 800T", "CineStill 800T", isFilmLook = true, isAestheticLook = true),
    DREAMY_PASTEL("Dreamy Pastel", "Pastel Lembut", isAestheticLook = true),
    MOCHA_FILM("Mocha Film", "Mocha Estetik", isAestheticLook = true),
    PORTRAIT_SOFT("Portrait", "Potret", isAestheticLook = true),
    STUDIO_GLOW("Studio", "Studio", isAestheticLook = true),
    LANDSCAPE_ALPINE("Landscape", "Lanskap", isAestheticLook = true),
    GOLDEN_HOUR("Golden", "Senja", isAestheticLook = true),
    FOOD_DELISH("Food", "Kuliner"),
    CAFE_WARM("Latte", "Kafe", isAestheticLook = true),
    CITY_NEON("Cyber City", "Kota Neon", isAestheticLook = true),
    STREET_GRIT("Street", "Jalanan"),
    TEAL_ORANGE("Cine Street", "Sinema", isAestheticLook = true),
    ANIME_SKY("Anime", "Anime", isAestheticLook = true),
    POSTER_POP("Poster", "Poster"),
    VAPORWAVE("Vapor", "Vapor", isAestheticLook = true),
    BW_NOIR("Noir", "Noir"),
    AMBER_SLATE("Amber Slate", "Krem Emas"),
}

enum class OverlayFont(val label: String, val fontResId: Int) {
    MODERN("Modern", R.font.space_grotesk),
    BUNGEE("Bungee", R.font.bungee),
    LOBSTER("Lobster", R.font.lobster),
    CAVEAT("Handwrite", R.font.caveat),
    RIGHTEOUS("Rounded", R.font.righteous),
    CINZEL("Classic", R.font.cinzel),
    SILKSCREEN("Pixel", R.font.silkscreen),
    POSTER("Poster", R.font.bebas_neue),
    SCRIPT("Script", R.font.pacifico),
    SERIF("Editorial", R.font.playfair_display),
    MARKER("Marker", R.font.permanent_marker),
    MONO("Mono", R.font.ubuntu_mono),
}

data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    val isDefault: Boolean
        get() = left <= 0.002f && top <= 0.002f && right >= 0.998f && bottom >= 0.998f
}

data class MarkupPoint(val x: Float, val y: Float)

data class MarkupStroke(
    val points: List<MarkupPoint>,
    val colorArgb: Int,
    val strokeFraction: Float,
    val isHighlighter: Boolean,
)

enum class CensorStyle {
    BLUR,
    PIXELATE,
}

data class CensorStroke(
    val points: List<MarkupPoint>,
    val strokeFraction: Float,
    val style: CensorStyle = CensorStyle.BLUR,
)

data class StickerOverlay(
    val id: Long,
    val sticker: VectorStickerType,
    val flagIsoCode: String? = null,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
)

data class StickerBoxMetrics(
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val handleXCanvas: Float,
    val handleYCanvas: Float,
)

data class TextOverlay(
    val id: Long,
    val text: String,
    val xFraction: Float,
    val yFraction: Float,
    val colorArgb: Int,
    val scale: Float = 1f,
    val font: OverlayFont = OverlayFont.MODERN,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val hasShadow: Boolean = true,
    val shadowColorArgb: Int = Color.argb(200, 0, 0, 0),
    val hasOutline: Boolean = false,
    val outlineColorArgb: Int = Color.BLACK,
    val hasBackdropPill: Boolean = false,
    val backdropColorArgb: Int = Color.argb(195, 18, 18, 18),
    val rotationDegrees: Float = 0f,
    val curveAmount: Float = 0f,
)

enum class TextAnchorHandle {
    NONE,
    MOVE,
    RESIZE,
    ROTATE,
    CURVE,
}

data class TextBoxMetrics(
    val centerX: Float,
    val centerY: Float,
    val localBox: RectF,
    val handleXCanvas: Float,
    val handleYCanvas: Float,
    val moveHandleX: Float,
    val moveHandleY: Float,
    val rotateHandleX: Float,
    val rotateHandleY: Float,
    val curveHandleX: Float,
    val curveHandleY: Float,
)

data class PhotoEditState(
    val cropRect: NormalizedCropRect = NormalizedCropRect(),
    val aspectPreset: AspectRatioPreset = AspectRatioPreset.FREE,
    val cornerRadiusFraction: Float = 0f,
    val rotationQuarterTurns: Int = 0,
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val filter: PhotoFilter = PhotoFilter.ORIGINAL,
    val filterIntensity: Float = 1f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val exposure: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val skinTone: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val blackPoint: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val sharpness: Float = 0f,
    val noise: Float = 0f,
    val strokes: List<MarkupStroke> = emptyList(),
    val censorStrokes: List<CensorStroke> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickerOverlays: List<StickerOverlay> = emptyList(),
    val frame: PhotoFrame = PhotoFrame.NONE,
    val ultraHdrEnabled: Boolean = false,
    val ultraHdrStrength: Float = 80f,
    val ultraHdrShadow: Float = 65f,
    val ultraHdrBlackLevel: Float = 0f,
    val superPixelEnabled: Boolean = false,
    val superPixelStrength: Float = 70f,
    val superPixelDetail: Float = 65f,
    val superPixelMode: SuperPixelMode = SuperPixelMode.AUTO,
    val rawDevelop: RawDevelopParams = RawDevelopParams(),
) {
    fun getAdjustValue(tool: AdjustTool): Float = when (tool) {
        AdjustTool.BRIGHTNESS -> brightness
        AdjustTool.CONTRAST -> contrast
        AdjustTool.EXPOSURE -> exposure
        AdjustTool.HIGHLIGHTS -> highlights
        AdjustTool.SHADOWS -> shadows
        AdjustTool.SATURATION -> saturation
        AdjustTool.SKIN_TONE -> skinTone
        AdjustTool.WARMTH -> warmth
        AdjustTool.TINT -> tint
        AdjustTool.BLACK_POINT -> blackPoint
        AdjustTool.FADE -> fade
        AdjustTool.VIGNETTE -> vignette
        AdjustTool.SHARPNESS -> sharpness
        AdjustTool.NOISE -> noise
    }

    fun withAdjustValue(tool: AdjustTool, value: Float): PhotoEditState {
        val clamped = value.coerceIn(tool.min, tool.max)
        return when (tool) {
            AdjustTool.BRIGHTNESS -> copy(brightness = clamped)
            AdjustTool.CONTRAST -> copy(contrast = clamped)
            AdjustTool.EXPOSURE -> copy(exposure = clamped)
            AdjustTool.HIGHLIGHTS -> copy(highlights = clamped)
            AdjustTool.SHADOWS -> copy(shadows = clamped)
            AdjustTool.SATURATION -> copy(saturation = clamped)
            AdjustTool.SKIN_TONE -> copy(skinTone = clamped)
            AdjustTool.WARMTH -> copy(warmth = clamped)
            AdjustTool.TINT -> copy(tint = clamped)
            AdjustTool.BLACK_POINT -> copy(blackPoint = clamped)
            AdjustTool.FADE -> copy(fade = clamped)
            AdjustTool.VIGNETTE -> copy(vignette = clamped)
            AdjustTool.SHARPNESS -> copy(sharpness = clamped)
            AdjustTool.NOISE -> copy(noise = clamped)
        }
    }

    val hasAnyEdits: Boolean
        get() = !cropRect.isDefault ||
            cornerRadiusFraction > 0.005f ||
            rotationQuarterTurns % 4 != 0 ||
            abs(straightenDegrees) > 0.1f ||
            flipHorizontal ||
            flipVertical ||
            filter != PhotoFilter.ORIGINAL ||
            brightness != 0f ||
            contrast != 0f ||
            exposure != 0f ||
            highlights != 0f ||
            shadows != 0f ||
            saturation != 0f ||
            skinTone != 0f ||
            warmth != 0f ||
            tint != 0f ||
            blackPoint != 0f ||
            fade != 0f ||
            vignette != 0f ||
            sharpness != 0f ||
            noise != 0f ||
            strokes.isNotEmpty() ||
            censorStrokes.isNotEmpty() ||
            textOverlays.isNotEmpty() ||
            stickerOverlays.isNotEmpty() ||
            frame != PhotoFrame.NONE ||
            ultraHdrEnabled ||
            superPixelEnabled ||
            rawDevelop.isActive
}

object PhotoEditEngine {

    fun loadOverlayTypeface(context: Context, font: OverlayFont, bold: Boolean, italic: Boolean): Typeface {
        val base = runCatching {
            ResourcesCompat.getFont(context, font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    fun computeTextBoxMetrics(
        context: Context,
        ov: TextOverlay,
        canvasWidth: Float,
        canvasHeight: Float,
    ): TextBoxMetrics {
        val minDim = min(canvasWidth, canvasHeight)
        val baseSize = minDim * 0.062f
        val typeface = loadOverlayTypeface(context, ov.font, ov.isBold, ov.isItalic)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = baseSize * ov.scale
            this.typeface = typeface
        }
        val textWidth = paint.measureText(ov.text)
        val fm = paint.fontMetrics
        val pad = paint.textSize * 0.38f
        val extraCurvePadTop = if (ov.curveAmount > 0.02f) {
            (ov.curveAmount * max(textWidth * 0.32f, paint.textSize * 0.9f))
        } else 0f
        val extraCurvePadBottom = if (ov.curveAmount < -0.02f) {
            (-ov.curveAmount * max(textWidth * 0.32f, paint.textSize * 0.9f))
        } else 0f
        val localBox = RectF(
            -textWidth / 2f - pad,
            fm.ascent - pad * 0.65f - extraCurvePadTop,
            textWidth / 2f + pad,
            fm.descent + pad * 0.65f + extraCurvePadBottom,
        )
        val cx = ov.xFraction * canvasWidth
        val cy = ov.yFraction * canvasHeight
        val rad = Math.toRadians(ov.rotationDegrees.toDouble())
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()

        fun toCanvas(lx: Float, ly: Float): Pair<Float, Float> {
            return (cx + lx * cosR - ly * sinR) to (cy + lx * sinR + ly * cosR)
        }

        val (resizeX, resizeY) = toCanvas(localBox.right, localBox.bottom)
        val (moveX, moveY) = toCanvas(localBox.left, localBox.top)
        val (rotateX, rotateY) = toCanvas(localBox.right, localBox.top)
        val curveStem = max(32f, minDim * 0.055f)
        val (curveX, curveY) = toCanvas(0f, localBox.bottom + curveStem)

        return TextBoxMetrics(
            centerX = cx,
            centerY = cy,
            localBox = localBox,
            handleXCanvas = resizeX,
            handleYCanvas = resizeY,
            moveHandleX = moveX,
            moveHandleY = moveY,
            rotateHandleX = rotateX,
            rotateHandleY = rotateY,
            curveHandleX = curveX,
            curveHandleY = curveY,
        )
    }

    fun hitTextAnchorHandle(
        context: Context,
        overlay: TextOverlay,
        touchX: Float,
        touchY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        hitRadiusPx: Float = 56f,
    ): TextAnchorHandle {
        val m = computeTextBoxMetrics(context, overlay, canvasWidth, canvasHeight)
        val candidates = listOf(
            TextAnchorHandle.MOVE to hypot(touchX - m.moveHandleX, touchY - m.moveHandleY),
            TextAnchorHandle.ROTATE to hypot(touchX - m.rotateHandleX, touchY - m.rotateHandleY),
            TextAnchorHandle.RESIZE to hypot(touchX - m.handleXCanvas, touchY - m.handleYCanvas),
            TextAnchorHandle.CURVE to hypot(touchX - m.curveHandleX, touchY - m.curveHandleY),
        )
        val nearest = candidates.minByOrNull { it.second }
        return if (nearest != null && nearest.second <= hitRadiusPx) {
            nearest.first
        } else {
            TextAnchorHandle.NONE
        }
    }

    fun hitTextResizeHandle(
        context: Context,
        overlay: TextOverlay,
        touchX: Float,
        touchY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        hitRadiusPx: Float = 52f,
    ): Boolean {
        val m = computeTextBoxMetrics(context, overlay, canvasWidth, canvasHeight)
        return hypot(touchX - m.handleXCanvas, touchY - m.handleYCanvas) <= hitRadiusPx
    }

    fun hitTestTextOverlay(
        context: Context,
        overlays: List<TextOverlay>,
        touchX: Float,
        touchY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        extraPadPx: Float = 24f,
    ): TextOverlay? {
        for (i in overlays.indices.reversed()) {
            val ov = overlays[i]
            val m = computeTextBoxMetrics(context, ov, canvasWidth, canvasHeight)
            val dx = touchX - m.centerX
            val dy = touchY - m.centerY
            val rad = Math.toRadians((-ov.rotationDegrees).toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val lx = dx * cosR - dy * sinR
            val ly = dx * sinR + dy * cosR
            if (lx >= m.localBox.left - extraPadPx &&
                lx <= m.localBox.right + extraPadPx &&
                ly >= m.localBox.top - extraPadPx &&
                ly <= m.localBox.bottom + extraPadPx
            ) {
                return ov
            }
        }
        return null
    }

    fun computeStickerBoxMetrics(
        ov: StickerOverlay,
        canvasWidth: Float,
        canvasHeight: Float,
    ): StickerBoxMetrics {
        val minDim = min(canvasWidth, canvasHeight)
        val radius = minDim * 0.115f * ov.scale
        val cx = ov.xFraction * canvasWidth
        val cy = ov.yFraction * canvasHeight
        val rad = Math.toRadians(ov.rotationDegrees.toDouble())
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        val handleX = cx + radius * cosR - radius * sinR
        val handleY = cy + radius * sinR + radius * cosR
        return StickerBoxMetrics(cx, cy, radius, handleX, handleY)
    }

    fun hitStickerResizeHandle(
        overlay: StickerOverlay,
        touchX: Float,
        touchY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        hitRadiusPx: Float = 54f,
    ): Boolean {
        val m = computeStickerBoxMetrics(overlay, canvasWidth, canvasHeight)
        return hypot(touchX - m.handleXCanvas, touchY - m.handleYCanvas) <= hitRadiusPx
    }

    fun hitTestStickerOverlay(
        overlays: List<StickerOverlay>,
        touchX: Float,
        touchY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        extraPadPx: Float = 20f,
    ): StickerOverlay? {
        for (i in overlays.indices.reversed()) {
            val ov = overlays[i]
            val m = computeStickerBoxMetrics(ov, canvasWidth, canvasHeight)
            val dx = touchX - m.centerX
            val dy = touchY - m.centerY
            val rad = Math.toRadians((-ov.rotationDegrees).toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val lx = dx * cosR - dy * sinR
            val ly = dx * sinR + dy * cosR
            val limit = m.radius + extraPadPx
            if (abs(lx) <= limit && abs(ly) <= limit) {
                return ov
            }
        }
        return null
    }

    fun buildColorMatrix(state: PhotoEditState): ColorMatrix {
        val combined = ColorMatrix()

        if (state.filter != PhotoFilter.ORIGINAL && state.filterIntensity > 0.01f) {
            val preset = filterMatrix(state.filter)
            val t = state.filterIntensity.coerceIn(0f, 1f)
            if (t < 0.999f) {
                val arr = preset.array
                val identity = floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
                for (i in 0 until 20) {
                    arr[i] = identity[i] + (arr[i] - identity[i]) * t
                }
                preset.set(arr)
            }
            combined.postConcat(preset)
        }

        if (state.exposure != 0f) {
            val gain = 2f.pow(state.exposure / 100f * 1.1f)
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        gain, 0f, 0f, 0f, 0f,
                        0f, gain, 0f, 0f, 0f,
                        0f, 0f, gain, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        val brightnessShift = state.brightness * 1.15f
        val blackShift = -state.blackPoint * 0.45f
        val blackScale = if (state.blackPoint > 0f) 1f + state.blackPoint / 280f else 1f + state.blackPoint / 360f
        if (brightnessShift != 0f || state.blackPoint != 0f) {
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        blackScale, 0f, 0f, 0f, brightnessShift + blackShift,
                        0f, blackScale, 0f, 0f, brightnessShift + blackShift,
                        0f, 0f, blackScale, 0f, brightnessShift + blackShift,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        if (state.contrast != 0f || state.fade != 0f) {
            val c = (1f + state.contrast / 100f * 0.85f).coerceAtLeast(0.15f)
            val fadeFactor = 1f - (state.fade / 100f) * 0.28f
            val finalScale = c * fadeFactor
            val translate = 128f * (1f - finalScale) + (state.fade / 100f) * 28f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        finalScale, 0f, 0f, 0f, translate,
                        0f, finalScale, 0f, 0f, translate,
                        0f, 0f, finalScale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        if (state.saturation != 0f) {
            val sat = (1f + state.saturation / 100f).coerceIn(0f, 2.2f)
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            combined.postConcat(satMatrix)
        }

        if (state.warmth != 0f || state.tint != 0f) {
            val w = state.warmth / 100f
            val ti = state.tint / 100f
            val rScale = (1f + w * 0.14f).coerceIn(0.6f, 1.4f)
            val bScale = (1f - w * 0.14f).coerceIn(0.6f, 1.4f)
            val gScale = (1f - ti * 0.14f).coerceIn(0.6f, 1.4f)
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        rScale, 0f, 0f, 0f, w * 10f,
                        0f, gScale, 0f, 0f, -ti * 8f,
                        0f, 0f, bScale, 0f, -w * 10f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        return combined
    }

    private fun filterMatrix(filter: PhotoFilter): ColorMatrix {
        return when (filter) {
            PhotoFilter.ORIGINAL -> ColorMatrix()
            // Fujifilm Classic Chrome: documentary muted greens/blues, deep shadow contrast, rich earth/skin tones
            PhotoFilter.FUJI_CLASSIC_CHROME -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.04f, -0.04f, 0f, -6f,
                    0.02f, 1.04f, 0.02f, 0f, -8f,
                    -0.04f, 0.06f, 0.96f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Fujifilm Velvia: vivid landscape punch, rich greens, deep blues & warm highlights
            PhotoFilter.FUJI_VELVIA -> ColorMatrix(
                floatArrayOf(
                    1.34f, -0.10f, -0.06f, 0f, -10f,
                    -0.06f, 1.30f, -0.06f, 0f, -8f,
                    -0.08f, -0.04f, 1.34f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Fujifilm Pro 400H: airy luminous highlights, subtle cyan-mint shadow tint, gentle pastel skin
            PhotoFilter.FUJI_PRO_400H -> ColorMatrix(
                floatArrayOf(
                    1.02f, 0.05f, 0.02f, 0f, 12f,
                    0.02f, 1.08f, 0.04f, 0f, 14f,
                    0.01f, 0.06f, 1.08f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Fujifilm Eterna: soft cinematic low-contrast matte look with lifted shadows
            PhotoFilter.FUJI_ETERNA -> ColorMatrix(
                floatArrayOf(
                    0.92f, 0.06f, 0.04f, 0f, 14f,
                    0.02f, 0.94f, 0.04f, 0f, 14f,
                    0.02f, 0.04f, 0.98f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Leica Classic Look: signature Leica micro-contrast, luminous reds, cool deep blacks
            PhotoFilter.LEICA_CLASSIC -> ColorMatrix(
                floatArrayOf(
                    1.26f, 0.02f, -0.06f, 0f, -12f,
                    -0.02f, 1.14f, 0.02f, 0f, -10f,
                    -0.06f, 0.04f, 1.18f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Leica Monochrom: crisp silver-halide high-acutance B&W
            PhotoFilter.LEICA_MONOCHROM -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.28f, 0f, 0f, 0f, -24f,
                            0f, 1.28f, 0f, 0f, -24f,
                            0f, 0f, 1.28f, 0f, -24f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
            // Leica Vivid: crisp modern editorial color pop
            PhotoFilter.LEICA_VIVID -> ColorMatrix(
                floatArrayOf(
                    1.28f, -0.04f, -0.04f, 0f, -4f,
                    -0.02f, 1.22f, -0.02f, 0f, -2f,
                    -0.04f, 0.02f, 1.26f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Kodak Portra 400: creamy golden warmth & dreamy portrait skin tones
            PhotoFilter.KODAK_PORTRA -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.08f, 0.0f, 0f, 10f,
                    0.04f, 1.06f, 0.02f, 0f, 8f,
                    -0.02f, 0.04f, 0.94f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // CineStill 800T: cool tungsten cyan-blue midtones & warm crimson highlights
            PhotoFilter.CINESTILL_800T -> ColorMatrix(
                floatArrayOf(
                    1.12f, -0.04f, 0.08f, 0f, -4f,
                    -0.02f, 1.04f, 0.12f, 0f, -4f,
                    0.04f, 0.12f, 1.24f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Dreamy Pastel: lifted blacks & soft sakura lavender sheen
            PhotoFilter.DREAMY_PASTEL -> ColorMatrix(
                floatArrayOf(
                    0.96f, 0.06f, 0.06f, 0f, 22f,
                    0.04f, 0.94f, 0.06f, 0f, 18f,
                    0.06f, 0.04f, 1.02f, 0f, 26f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            // Mocha Film: warm editorial espresso-taupe aesthetic
            PhotoFilter.MOCHA_FILM -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0.10f, 0.02f, 0f, 6f,
                    0.06f, 0.98f, 0.02f, 0f, 2f,
                    0.02f, 0.04f, 0.82f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.PORTRAIT_SOFT -> ColorMatrix(
                floatArrayOf(
                    1.06f, 0.04f, 0.02f, 0f, 10f,
                    0.02f, 1.03f, 0.02f, 0f, 8f,
                    0.01f, 0.03f, 1.02f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.STUDIO_GLOW -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.05f, 0.0f, 0f, 6f,
                    0.03f, 1.08f, 0.02f, 0f, 4f,
                    -0.02f, 0.02f, 1.02f, 0f, 2f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.LANDSCAPE_ALPINE -> ColorMatrix(
                floatArrayOf(
                    1.08f, -0.02f, -0.02f, 0f, -4f,
                    0.02f, 1.18f, 0.02f, 0f, 2f,
                    -0.04f, 0.04f, 1.24f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.GOLDEN_HOUR -> ColorMatrix(
                floatArrayOf(
                    1.20f, 0.08f, -0.04f, 0f, 14f,
                    0.04f, 1.06f, -0.02f, 0f, 6f,
                    -0.08f, 0.0f, 0.82f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.FOOD_DELISH -> ColorMatrix(
                floatArrayOf(
                    1.24f, 0.04f, -0.06f, 0f, 8f,
                    0.02f, 1.16f, -0.04f, 0f, 4f,
                    -0.08f, -0.02f, 1.04f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.CAFE_WARM -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0.08f, 0.02f, 0f, 8f,
                    0.04f, 1.02f, 0.02f, 0f, 4f,
                    0.0f, 0.04f, 0.86f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.CITY_NEON -> ColorMatrix(
                floatArrayOf(
                    1.12f, -0.06f, 0.16f, 0f, -6f,
                    -0.04f, 1.10f, 0.10f, 0f, -4f,
                    0.10f, 0.08f, 1.28f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.STREET_GRIT -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.04f, 0.02f, 0f, -14f,
                    0.02f, 1.12f, 0.02f, 0f, -12f,
                    0.0f, 0.04f, 1.18f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.TEAL_ORANGE -> ColorMatrix(
                floatArrayOf(
                    1.22f, 0.02f, -0.10f, 0f, 4f,
                    -0.04f, 1.06f, 0.06f, 0f, -2f,
                    -0.12f, 0.10f, 1.20f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.ANIME_SKY -> ColorMatrix(
                floatArrayOf(
                    1.24f, 0.06f, 0.04f, 0f, 12f,
                    0.02f, 1.22f, 0.06f, 0f, 10f,
                    0.04f, 0.08f, 1.32f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.POSTER_POP -> ColorMatrix(
                floatArrayOf(
                    1.42f, -0.10f, -0.10f, 0f, -24f,
                    -0.10f, 1.42f, -0.10f, 0f, -24f,
                    -0.10f, -0.10f, 1.42f, 0f, -24f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.VAPORWAVE -> ColorMatrix(
                floatArrayOf(
                    1.16f, -0.02f, 0.14f, 0f, 10f,
                    0.02f, 0.94f, 0.10f, 0f, 4f,
                    0.12f, 0.06f, 1.26f, 0f, 18f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            PhotoFilter.BW_NOIR -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.36f, 0f, 0f, 0f, -38f,
                            0f, 1.36f, 0f, 0f, -38f,
                            0f, 0f, 1.36f, 0f, -38f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
            PhotoFilter.AMBER_SLATE -> ColorMatrix(
                floatArrayOf(
                    1.16f, 0.06f, -0.02f, 0f, 10f,
                    0.01f, 0.98f, 0.02f, 0f, -2f,
                    0.06f, -0.04f, 1.04f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        }
    }

    fun applyToneAndSharpness(
        source: Bitmap,
        state: PhotoEditState,
        skipUltraHdr: Boolean = false,
        skipSuperPixel: Boolean = false,
        skipToneAndSharp: Boolean = false,
        context: Context? = null,
    ): Bitmap {
        val afterHdr = if (!skipUltraHdr && state.ultraHdrEnabled && state.ultraHdrStrength > 0.5f) {
            applyUltraHdr(
                source = source,
                strengthPercent = state.ultraHdrStrength,
                shadowPercent = state.ultraHdrShadow,
                blackLevelPercent = state.ultraHdrBlackLevel,
            )
        } else {
            source
        }

        val workingSource = if (!skipSuperPixel && state.superPixelEnabled && state.superPixelStrength > 0.5f) {
            val sp = SuperPixelEngine.processBitmapGpuOrTiled(
                source = afterHdr,
                strengthPercent = state.superPixelStrength,
                detailPercent = state.superPixelDetail,
                mode = state.superPixelMode,
            )
            if (afterHdr !== source && sp !== afterHdr) {
                afterHdr.recycle()
            }
            sp
        } else {
            afterHdr
        }

        val afterRaw = if (state.rawDevelop.isActive) {
            val rawOut = RawDevelopEngine.applyRawDevelop(workingSource, state.rawDevelop)
            if (workingSource !== source && rawOut !== workingSource) {
                workingSource.recycle()
            }
            rawOut
        } else {
            workingSource
        }

        val needLut = !skipToneAndSharp && (abs(state.highlights) > 0.5f || abs(state.shadows) > 0.5f)
        val needSkin = !skipToneAndSharp && abs(state.skinTone) > 0.5f
        val needDenoise = state.noise < -1f
        val needGrain = !skipToneAndSharp && state.noise > 1f
        val needSharp = !skipToneAndSharp && state.sharpness > 1f
        if (!needLut && !needSkin && !needDenoise && !needGrain && !needSharp) return afterRaw

        val w = afterRaw.width
        val h = afterRaw.height
        val totalPx = w * h
        val pixels = IntArray(totalPx)
        afterRaw.getPixels(pixels, 0, w, 0, 0, w, h)

        val lut = if (needLut) {
            val sh = state.shadows / 100f
            val hi = state.highlights / 100f
            IntArray(256) { i ->
                val x = i / 255f
                val shadowWeight = (1f - x).pow(2.2f)
                val highlightWeight = x.pow(2.2f)
                val delta = sh * 0.38f * shadowWeight + hi * 0.35f * highlightWeight
                ((x + delta).coerceIn(0f, 1f) * 255f).roundToInt()
            }
        } else {
            null
        }

        val skinStrength = state.skinTone / 100f
        val fuseGrainHere = needGrain && !needDenoise && !needSharp
        val grainAmp = (state.noise / 100f) * 34f

        // Single fused parallel pass for Highlights/Shadows LUT + Skin Tone (+ Grain if no spatial pass follows)
        if (needLut || needSkin || fuseGrainHere) {
            ParallelPixels.parallelRange(0, h) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    for (x in 0 until w) {
                        val idx = row + x
                        val c = pixels[idx]
                        val a = c and 0xFF000000.toInt()
                        var r = (c ushr 16) and 0xFF
                        var g = (c ushr 8) and 0xFF
                        var b = c and 0xFF

                        if (lut != null) {
                            r = lut[r]
                            g = lut[g]
                            b = lut[b]
                        }

                        if (needSkin && r > g && g >= b && (r - b) > 12) {
                            val diffRB = r - b
                            val rgRatio = (r - g).toFloat() / diffRB.toFloat()
                            val hueWeight = (1f - abs(rgRatio - 0.45f) * 2.2f).coerceIn(0f, 1f)
                            val satWeight = (diffRB * (1f / 90f)).coerceIn(0f, 1f)
                            val weight = hueWeight * satWeight
                            if (weight > 0.04f) {
                                r = (r + skinStrength * 22f * weight).toInt().coerceIn(0, 255)
                                g = (g + skinStrength * 12f * weight).toInt().coerceIn(0, 255)
                                b = (b - skinStrength * 10f * weight).toInt().coerceIn(0, 255)
                            }
                        }

                        if (fuseGrainHere) {
                            val hash = ((x * 374761393) xor (y * 668265263)) * 1274126177
                            val delta = ((((hash ushr 16) and 0xFF) * (1f / 127.5f) - 1f) * grainAmp).toInt()
                            r = (r + delta).coerceIn(0, 255)
                            g = (g + delta).coerceIn(0, 255)
                            b = (b + delta).coerceIn(0, 255)
                        }

                        pixels[idx] = a or (r shl 16) or (g shl 8) or b
                    }
                }
            }
        }

        var scratch: IntArray? = null

        // Parallel edge-preserving spatial denoise (fast integer inner loop)
        if (needDenoise && w > 2 && h > 2) {
            val strength = (-state.noise / 100f).coerceIn(0f, 1f)
            val strengthQ8 = (strength * 256f).roundToInt()
            val threshold = (18 + strength * 42).roundToInt()
            val srcCopy = pixels.copyOf()
            scratch = srcCopy

            ParallelPixels.parallelRange(1, h - 1) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    val rowUp = row - w
                    val rowDn = row + w
                    for (x in 1 until w - 1) {
                        val i = row + x
                        val c = srcCopy[i]
                        val a = c and 0xFF000000.toInt()
                        val rC = (c ushr 16) and 0xFF
                        val gC = (c ushr 8) and 0xFF
                        val bC = c and 0xFF
                        val lumC = (rC + (gC shl 1) + bC) shr 2

                        var rSum = rC
                        var gSum = gC
                        var bSum = bC
                        var count = 1

                        var nc = srcCopy[rowUp + x - 1]
                        var nr = (nc ushr 16) and 0xFF; var ng = (nc ushr 8) and 0xFF; var nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[rowUp + x]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[rowUp + x + 1]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[i - 1]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[i + 1]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[rowDn + x - 1]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[rowDn + x]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        nc = srcCopy[rowDn + x + 1]
                        nr = (nc ushr 16) and 0xFF; ng = (nc ushr 8) and 0xFF; nb = nc and 0xFF
                        if (abs(((nr + (ng shl 1) + nb) shr 2) - lumC) <= threshold) { rSum += nr; gSum += ng; bSum += nb; count++ }

                        val rOut = (rC + (((rSum / count - rC) * strengthQ8) shr 8)).coerceIn(0, 255)
                        val gOut = (gC + (((gSum / count - gC) * strengthQ8) shr 8)).coerceIn(0, 255)
                        val bOut = (bC + (((bSum / count - bC) * strengthQ8) shr 8)).coerceIn(0, 255)
                        pixels[i] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        // Parallel 4-neighbor unsharp masking (reusing scratch buffer)
        if (needSharp && w > 2 && h > 2) {
            val amountQ8 = (((state.sharpness / 100f) * 0.9f) * 256f).roundToInt()
            val srcCopy = if (scratch != null) {
                System.arraycopy(pixels, 0, scratch, 0, totalPx)
                scratch
            } else {
                pixels.copyOf()
            }

            ParallelPixels.parallelRange(1, h - 1) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val i = row + x
                        val c = srcCopy[i]
                        val top = srcCopy[i - w]
                        val bot = srcCopy[i + w]
                        val left = srcCopy[i - 1]
                        val right = srcCopy[i + 1]

                        val a = c and 0xFF000000.toInt()
                        val rC = (c ushr 16) and 0xFF
                        val gC = (c ushr 8) and 0xFF
                        val bC = c and 0xFF

                        val rAvg = (((top ushr 16) and 0xFF) + ((bot ushr 16) and 0xFF) +
                            ((left ushr 16) and 0xFF) + ((right ushr 16) and 0xFF)) shr 2
                        val gAvg = (((top ushr 8) and 0xFF) + ((bot ushr 8) and 0xFF) +
                            ((left ushr 8) and 0xFF) + ((right ushr 8) and 0xFF)) shr 2
                        val bAvg = ((top and 0xFF) + (bot and 0xFF) + (left and 0xFF) + (right and 0xFF)) shr 2

                        val rOut = (rC + (((rC - rAvg) * amountQ8) shr 8)).coerceIn(0, 255)
                        val gOut = (gC + (((gC - gAvg) * amountQ8) shr 8)).coerceIn(0, 255)
                        val bOut = (bC + (((bC - bAvg) * amountQ8) shr 8)).coerceIn(0, 255)
                        pixels[i] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        if (needGrain && !fuseGrainHere) {
            ParallelPixels.parallelRange(0, h) { startY, endY ->
                for (y in startY until endY) {
                    val row = y * w
                    for (x in 0 until w) {
                        val idx = row + x
                        val c = pixels[idx]
                        val hash = ((x * 374761393) xor (y * 668265263)) * 1274126177
                        val delta = ((((hash ushr 16) and 0xFF) * (1f / 127.5f) - 1f) * grainAmp).toInt()
                        val a = c and 0xFF000000.toInt()
                        val rOut = (((c ushr 16) and 0xFF) + delta).coerceIn(0, 255)
                        val gOut = (((c ushr 8) and 0xFF) + delta).coerceIn(0, 255)
                        val bOut = ((c and 0xFF) + delta).coerceIn(0, 255)
                        pixels[idx] = a or (rOut shl 16) or (gOut shl 8) or bOut
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (afterRaw !== source) afterRaw.recycle()
        return out
    }

    /**
     * Delegates to [UltraHdrPipeline.processBitmapTiled] for < 5ms downsampled histogram analysis
     * and seam-free 512×512 overlapping tile-based processing.
     */
    fun applyUltraHdr(
        source: Bitmap,
        strengthPercent: Float,
        shadowPercent: Float = 65f,
        blackLevelPercent: Float = 0f,
    ): Bitmap {
        return UltraHdrPipeline.processBitmapTiled(
            source = source,
            strengthPercent = strengthPercent,
            shadowPercent = shadowPercent,
            blackLevelPercent = blackLevelPercent,
        )
    }

    fun renderEditedBitmap(context: Context, source: Bitmap, state: PhotoEditState): Bitmap {
        val oriented = applyOrientationAndStraighten(source, state)

        val cropL = (state.cropRect.left * oriented.width).roundToInt().coerceIn(0, oriented.width - 1)
        val cropT = (state.cropRect.top * oriented.height).roundToInt().coerceIn(0, oriented.height - 1)
        val cropW = (state.cropRect.width * oriented.width).roundToInt().coerceIn(1, oriented.width - cropL)
        val cropH = (state.cropRect.height * oriented.height).roundToInt().coerceIn(1, oriented.height - cropT)

        val cropped = if (state.cropRect.isDefault) {
            oriented
        } else {
            Bitmap.createBitmap(oriented, cropL, cropT, cropW, cropH)
        }

        val toned = applyToneAndSharpness(cropped, state, context = context)

        val result = Bitmap.createBitmap(toned.width, toned.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val saveCount = canvas.save()
        if (state.cornerRadiusFraction > 0.005f) {
            val maxR = min(result.width, result.height) / 2f
            val r = maxR * state.cornerRadiusFraction.coerceIn(0f, 1f)
            val clipPath = Path().apply {
                addRoundRect(
                    RectF(0f, 0f, result.width.toFloat(), result.height.toFloat()),
                    r,
                    r,
                    Path.Direction.CW,
                )
            }
            canvas.clipPath(clipPath)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(state))
        }

        canvas.drawBitmap(toned, 0f, 0f, paint)


        if (state.vignette > 0.5f) {
            drawVignette(canvas, result.width.toFloat(), result.height.toFloat(), state.vignette)
        }

        if (state.censorStrokes.isNotEmpty()) {
            val (blurred, pixelated) = createCensoredBitmaps(toned)
            drawCensorStrokes(
                canvas = canvas,
                width = result.width.toFloat(),
                height = result.height.toFloat(),
                strokes = state.censorStrokes,
                blurredBitmap = blurred,
                pixelatedBitmap = pixelated,
                colorFilter = paint.colorFilter,
            )
            if (blurred !== toned) blurred.recycle()
            if (pixelated !== toned) pixelated.recycle()
        }

        if (state.strokes.isNotEmpty()) {
            val minDim = min(result.width, result.height).toFloat()
            for (stroke in state.strokes) {
                if (stroke.points.isEmpty()) continue
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorArgb
                    alpha = if (stroke.isHighlighter) 110 else 255
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(2f, stroke.strokeFraction * minDim)
                }
                val path = Path()
                val first = stroke.points.first()
                path.moveTo(first.x * result.width, first.y * result.height)
                for (i in 1 until stroke.points.size) {
                    val p = stroke.points[i]
                    path.lineTo(p.x * result.width, p.y * result.height)
                }
                if (stroke.points.size == 1) {
                    canvas.drawPoint(first.x * result.width, first.y * result.height, strokePaint)
                } else {
                    canvas.drawPath(path, strokePaint)
                }
            }
        }

        if (state.stickerOverlays.isNotEmpty()) {
            drawStickerOverlays(
                canvas = canvas,
                width = result.width.toFloat(),
                height = result.height.toFloat(),
                overlays = state.stickerOverlays,
            )
        }

        if (state.textOverlays.isNotEmpty()) {
            drawTextOverlays(
                context = context,
                canvas = canvas,
                width = result.width.toFloat(),
                height = result.height.toFloat(),
                overlays = state.textOverlays,
            )
        }
        if (state.frame != PhotoFrame.NONE) {
            drawPhotoFrame(canvas, result.width.toFloat(), result.height.toFloat(), state.frame)
        }

        canvas.restoreToCount(saveCount)

        if (state.ultraHdrEnabled &&
            state.ultraHdrStrength > 5f &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            UltraHdrPipeline.attachUltraHdrGainmap(result, state.ultraHdrStrength)
        }

        if (oriented !== source && oriented !== cropped) oriented.recycle()
        if (cropped !== source && cropped !== oriented && cropped !== toned) cropped.recycle()
        if (toned !== cropped && toned !== source) toned.recycle()

        return result
    }

    fun createCensoredBitmaps(source: Bitmap): Pair<Bitmap, Bitmap> {
        val w = max(1, source.width)
        val h = max(1, source.height)
        // Soft smooth blur via multi-step bilinear downscale + upscale
        val tinyBlurW = max(8, w / 28)
        val tinyBlurH = max(8, h / 28)
        val step1 = Bitmap.createScaledBitmap(source, max(16, w / 10), max(16, h / 10), true)
        val step2 = Bitmap.createScaledBitmap(step1, tinyBlurW, tinyBlurH, true)
        val blurred = Bitmap.createScaledBitmap(step2, w, h, true)
        if (step1 !== source) step1.recycle()
        if (step2 !== step1) step2.recycle()

        // Crisp blocky mosaic pixelation
        val mosaicW = max(10, w / 36)
        val mosaicH = max(10, h / 36)
        val tinyPixel = Bitmap.createScaledBitmap(source, mosaicW, mosaicH, true)
        val pixelated = Bitmap.createScaledBitmap(tinyPixel, w, h, false)
        if (tinyPixel !== source) tinyPixel.recycle()

        return blurred to pixelated
    }

    fun drawCensorStrokes(
        canvas: Canvas,
        width: Float,
        height: Float,
        strokes: List<CensorStroke>,
        blurredBitmap: Bitmap?,
        pixelatedBitmap: Bitmap?,
        colorFilter: android.graphics.ColorFilter? = null,
    ) {
        if (strokes.isEmpty()) return
        val minDim = min(width, height)
        val blurShader = blurredBitmap?.let { bmp ->
            BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                val m = Matrix()
                m.setScale(width / max(1, bmp.width).toFloat(), height / max(1, bmp.height).toFloat())
                setLocalMatrix(m)
            }
        }
        val pixelShader = pixelatedBitmap?.let { bmp ->
            BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                val m = Matrix()
                m.setScale(width / max(1, bmp.width).toFloat(), height / max(1, bmp.height).toFloat())
                setLocalMatrix(m)
            }
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val shader = if (stroke.style == CensorStyle.BLUR) blurShader else pixelShader
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                if (shader != null) {
                    this.shader = shader
                    this.colorFilter = colorFilter
                } else {
                    color = Color.argb(200, 32, 32, 32)
                }
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = max(12f, stroke.strokeFraction * minDim * 2.2f)
            }
            val path = Path()
            val first = stroke.points.first()
            path.moveTo(first.x * width, first.y * height)
            for (i in 1 until stroke.points.size) {
                val p = stroke.points[i]
                path.lineTo(p.x * width, p.y * height)
            }
            if (stroke.points.size == 1) {
                canvas.drawPoint(first.x * width, first.y * height, strokePaint)
            } else {
                canvas.drawPath(path, strokePaint)
            }
        }
    }

    fun drawStickerOverlays(
        canvas: Canvas,
        width: Float,
        height: Float,
        overlays: List<StickerOverlay>,
        selectedStickerId: Long? = null,
    ) {
        val minDim = min(width, height)
        for (ov in overlays) {
            val radius = minDim * 0.115f * ov.scale
            val cx = ov.xFraction * width
            val cy = ov.yFraction * height
            val save = canvas.save()
            canvas.translate(cx, cy)
            if (abs(ov.rotationDegrees) > 0.2f) {
                canvas.rotate(ov.rotationDegrees)
            }
            StickerCatalog.drawSticker(canvas, ov.sticker, radius, ov.flagIsoCode)

            if (selectedStickerId == ov.id) {
                val boxRect = RectF(-radius, -radius, radius, radius)
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.rgb(233, 84, 32)
                }
                canvas.drawRoundRect(boxRect, 14f, 14f, boxPaint)

                val handleRadius = max(13f, minDim * 0.018f)
                val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val handleRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(233, 84, 32)
                    style = Paint.Style.STROKE
                    strokeWidth = 4.5f
                }
                val handleDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(233, 84, 32) }
                canvas.drawCircle(boxRect.right, boxRect.bottom, handleRadius, handleFill)
                canvas.drawCircle(boxRect.right, boxRect.bottom, handleRadius, handleRing)
                canvas.drawCircle(boxRect.right, boxRect.bottom, handleRadius * 0.35f, handleDot)
            }
            canvas.restoreToCount(save)
        }
    }

    fun drawTextOverlays(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        overlays: List<TextOverlay>,
        selectedTextId: Long? = null,
        showAnchorsForTextId: Long? = null,
        baseScaleOverride: Float? = null,
    ) {
        val minDim = min(width, height)
        val baseSize = baseScaleOverride ?: (minDim * 0.062f)
        for (ov in overlays) {
            val typeface = loadOverlayTypeface(context, ov.font, ov.isBold, ov.isItalic)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ov.colorArgb
                textSize = baseSize * ov.scale
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
                isUnderlineText = ov.isUnderline
                if (ov.hasShadow) {
                    setShadowLayer(baseSize * 0.18f, 0f, baseSize * 0.07f, ov.shadowColorArgb)
                }
            }
            val cx = ov.xFraction * width
            val cy = ov.yFraction * height
            val textWidth = textPaint.measureText(ov.text)
            val fm = textPaint.fontMetrics
            val textHeight = fm.descent - fm.ascent
            val isCurved = abs(ov.curveAmount) > 0.02f

            val curvePath = if (isCurved) {
                val halfSpan = max(textWidth * 0.58f, textPaint.textSize * 0.9f)
                val bendPx = ov.curveAmount * max(textWidth * 0.52f, textPaint.textSize * 1.35f)
                Path().apply {
                    moveTo(-halfSpan, bendPx * 0.3f)
                    quadTo(0f, -bendPx, halfSpan, bendPx * 0.3f)
                }
            } else {
                null
            }

            val save = canvas.save()
            canvas.translate(cx, cy)
            if (abs(ov.rotationDegrees) > 0.2f) {
                canvas.rotate(ov.rotationDegrees)
            }

            if (ov.hasBackdropPill) {
                val padX = textPaint.textSize * 0.42f
                val padY = textPaint.textSize * 0.22f
                if (curvePath != null) {
                    val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ov.backdropColorArgb
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        strokeWidth = textHeight + padY * 2f
                    }
                    // Shift path vertically to match text baseline midpoint
                    val midY = (fm.ascent + fm.descent) / 2f
                    val bgPath = Path(curvePath).apply { offset(0f, midY) }
                    canvas.drawPath(bgPath, pillStroke)
                } else {
                    val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ov.backdropColorArgb
                    }
                    val rect = RectF(
                        -textWidth / 2f - padX,
                        fm.ascent - padY,
                        textWidth / 2f + padX,
                        fm.descent + padY,
                    )
                    canvas.drawRoundRect(rect, textHeight * 0.36f, textHeight * 0.36f, pillBg)
                }
            }

            if (ov.hasOutline) {
                val outlinePaint = Paint(textPaint).apply {
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = max(2.5f, textPaint.textSize * 0.11f)
                    color = ov.outlineColorArgb
                    clearShadowLayer()
                }
                if (curvePath != null) {
                    canvas.drawTextOnPath(ov.text, curvePath, 0f, 0f, outlinePaint)
                } else {
                    canvas.drawText(ov.text, 0f, 0f, outlinePaint)
                }
            }

            if (curvePath != null) {
                canvas.drawTextOnPath(ov.text, curvePath, 0f, 0f, textPaint)
            } else {
                canvas.drawText(ov.text, 0f, 0f, textPaint)
            }

            val isSelected = selectedTextId == ov.id
            val showAnchors = showAnchorsForTextId == ov.id
            if (isSelected || showAnchors) {
                val pad = textPaint.textSize * 0.38f
                val extraCurvePadTop = if (ov.curveAmount > 0.02f) {
                    ov.curveAmount * max(textWidth * 0.32f, textPaint.textSize * 0.9f)
                } else 0f
                val extraCurvePadBottom = if (ov.curveAmount < -0.02f) {
                    -ov.curveAmount * max(textWidth * 0.32f, textPaint.textSize * 0.9f)
                } else 0f
                val boxRect = RectF(
                    -textWidth / 2f - pad,
                    fm.ascent - pad * 0.65f - extraCurvePadTop,
                    textWidth / 2f + pad,
                    fm.descent + pad * 0.65f + extraCurvePadBottom,
                )
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (showAnchors) 3.2f else 2f
                    color = if (showAnchors) Color.rgb(245, 185, 66) else Color.argb(180, 255, 255, 255)
                }
                canvas.drawRoundRect(boxRect, 12f, 12f, boxPaint)

                if (showAnchors) {
                    val r = max(18f, minDim * 0.026f)
                    val curveStem = max(32f, minDim * 0.055f)
                    val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(245, 185, 66)
                        strokeWidth = 3f
                        style = Paint.Style.STROKE
                    }
                    canvas.drawLine(0f, boxRect.bottom, 0f, boxRect.bottom + curveStem, stemPaint)

                    val shadowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(100, 0, 0, 0)
                        style = Paint.Style.FILL
                    }
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        style = Paint.Style.FILL
                    }
                    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = max(2.6f, r * 0.14f)
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }

                    fun drawHandleCircle(x: Float, y: Float, ringColor: Int) {
                        canvas.drawCircle(x, y, r + 3.5f, shadowBg)
                        canvas.drawCircle(x, y, r, fillPaint)
                        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ringColor
                            style = Paint.Style.STROKE
                            strokeWidth = max(3f, r * 0.16f)
                        }
                        canvas.drawCircle(x, y, r, ring)
                    }

                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = max(18f, r * 0.72f)
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        setShadowLayer(4f, 0f, 1.5f, Color.BLACK)
                    }

                    // 1) MOVE (Top-Left) — teal badge with 4-way crosshair arrows
                    val moveColor = Color.rgb(38, 166, 154)
                    drawHandleCircle(boxRect.left, boxRect.top, moveColor)
                    iconPaint.color = moveColor
                    val d = r * 0.48f
                    canvas.drawLine(boxRect.left - d, boxRect.top, boxRect.left + d, boxRect.top, iconPaint)
                    canvas.drawLine(boxRect.left, boxRect.top - d, boxRect.left, boxRect.top + d, iconPaint)
                    canvas.drawText("Move", boxRect.left, boxRect.top - r - 8f, labelPaint)

                    // 2) ANGLE / ROTATE (Top-Right) — amber badge with curved rotate arc
                    val rotColor = Color.rgb(245, 166, 35)
                    drawHandleCircle(boxRect.right, boxRect.top, rotColor)
                    iconPaint.color = rotColor
                    val rr = r * 0.45f
                    val arcRect = RectF(boxRect.right - rr, boxRect.top - rr, boxRect.right + rr, boxRect.top + rr)
                    canvas.drawArc(arcRect, -135f, 255f, false, iconPaint)
                    canvas.drawText("Angle", boxRect.right, boxRect.top - r - 8f, labelPaint)

                    // 3) RESIZE (Bottom-Right) — orange badge with diagonal expand line
                    val resizeColor = Color.rgb(233, 84, 32)
                    drawHandleCircle(boxRect.right, boxRect.bottom, resizeColor)
                    iconPaint.color = resizeColor
                    val s = r * 0.42f
                    canvas.drawLine(boxRect.right - s, boxRect.bottom - s, boxRect.right + s, boxRect.bottom + s, iconPaint)
                    canvas.drawLine(boxRect.right - s, boxRect.bottom - s, boxRect.right - s + s * 0.55f, boxRect.bottom - s, iconPaint)
                    canvas.drawLine(boxRect.right - s, boxRect.bottom - s, boxRect.right - s, boxRect.bottom - s + s * 0.55f, iconPaint)
                    canvas.drawLine(boxRect.right + s, boxRect.bottom + s, boxRect.right + s - s * 0.55f, boxRect.bottom + s, iconPaint)
                    canvas.drawLine(boxRect.right + s, boxRect.bottom + s, boxRect.right + s, boxRect.bottom + s - s * 0.55f, iconPaint)
                    canvas.drawText("Resize", boxRect.right, boxRect.bottom + r + labelPaint.textSize + 4f, labelPaint)

                    // 4) CURVE (Bottom-Center) — purple/gold badge with arc curve icon
                    val curveX = 0f
                    val curveY = boxRect.bottom + curveStem
                    val curveColor = Color.rgb(155, 89, 182)
                    drawHandleCircle(curveX, curveY, curveColor)
                    iconPaint.color = curveColor
                    val cw = r * 0.52f
                    val curveIconPath = Path().apply {
                        moveTo(curveX - cw, curveY + r * 0.16f)
                        quadTo(curveX, curveY - r * 0.48f, curveX + cw, curveY + r * 0.16f)
                    }
                    canvas.drawPath(curveIconPath, iconPaint)
                    canvas.drawText("Curva", curveX, curveY + r + labelPaint.textSize + 4f, labelPaint)
                }
            }
            canvas.restoreToCount(save)
        }
    }

    fun applyOrientationAndStraighten(source: Bitmap, state: PhotoEditState): Bitmap {
        val quarters = ((state.rotationQuarterTurns % 4) + 4) % 4
        val hasSimple = quarters != 0 || state.flipHorizontal || state.flipVertical
        val hasStraighten = abs(state.straightenDegrees) > 0.1f
        if (!hasSimple && !hasStraighten) return source

        val matrix = Matrix()
        if (state.flipHorizontal) matrix.postScale(-1f, 1f)
        if (state.flipVertical) matrix.postScale(1f, -1f)
        if (quarters != 0) matrix.postRotate(quarters * 90f)

        val step1 = if (hasSimple) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        if (!hasStraighten) return step1

        val rad = Math.toRadians(abs(state.straightenDegrees).toDouble())
        val w = step1.width.toFloat()
        val h = step1.height.toFloat()
        val sinA = sin(rad).toFloat()
        val cosA = cos(rad).toFloat()
        val scale = max(
            (w * cosA + h * sinA) / w,
            (w * sinA + h * cosA) / h
        )
        val out = Bitmap.createBitmap(step1.width, step1.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val straightenMatrix = Matrix().apply {
            postTranslate(-w / 2f, -h / 2f)
            postRotate(state.straightenDegrees)
            postScale(scale, scale)
            postTranslate(w / 2f, h / 2f)
        }
        canvas.drawBitmap(step1, straightenMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (step1 !== source) step1.recycle()
        return out
    }

    fun drawVignette(canvas: Canvas, width: Float, height: Float, amount: Float) {
        if (amount <= 0.5f) return
        val strength = (amount / 100f).coerceIn(0f, 1f)
        val cx = width / 2f
        val cy = height / 2f
        val radius = max(width, height) * 0.72f
        val edgeAlpha = (strength * 205).roundToInt().coerceIn(0, 220)
        val midAlpha = (strength * 55).roundToInt().coerceIn(0, 90)
        val shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(Color.TRANSPARENT, Color.argb(midAlpha, 0, 0, 0), Color.argb(edgeAlpha, 0, 0, 0)),
            floatArrayOf(0.45f, 0.76f, 1f),
            Shader.TileMode.CLAMP,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width, height, paint)
    }

    fun computeAutoEnhance(source: Bitmap, current: PhotoEditState): PhotoEditState {
        val stepX = max(1, source.width / 64)
        val stepY = max(1, source.height / 64)
        var sumLum = 0.0
        var minLum = 255f
        var maxLum = 0f
        var sumSat = 0.0
        var count = 0

        var y = 0
        while (y < source.height) {
            var x = 0
            while (x < source.width) {
                val c = source.getPixel(x, y)
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                sumLum += lum
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                if (maxC > 0) {
                    sumSat += (maxC - minC).toFloat() / maxC.toFloat()
                }
                count++
                x += stepX
            }
            y += stepY
        }

        if (count == 0) return current
        val avgLum = (sumLum / count).toFloat()
        val avgSat = (sumSat / count).toFloat()
        val dynamicRange = (maxLum - minLum).coerceAtLeast(1f)

        val targetExposure = ((126f - avgLum) * 0.35f).coerceIn(-25f, 28f)
        val targetContrast = if (dynamicRange < 195f) ((215f - dynamicRange) * 0.28f).coerceIn(8f, 26f) else 10f
        val targetShadows = if (avgLum < 115f) 18f else 8f
        val targetHighlights = if (maxLum > 240f) -18f else -6f
        val targetSaturation = if (avgSat < 0.35f) 16f else 8f

        return current.copy(
            exposure = targetExposure,
            contrast = targetContrast,
            shadows = targetShadows,
            highlights = targetHighlights,
            saturation = targetSaturation,
        )
    }

    fun drawPhotoFrame(canvas: Canvas, width: Float, height: Float, frame: PhotoFrame) {
        if (frame == PhotoFrame.NONE) return
        val minDim = min(width, height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (frame) {
            PhotoFrame.NONE -> Unit

            PhotoFrame.CLASSIC_WOOD -> {
                val b = minDim * 0.048f
                // Walnut base
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(62, 39, 35) // Deep walnut
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                // Outer dark bevel
                paint.strokeWidth = max(2f, b * 0.08f)
                paint.color = Color.rgb(38, 24, 21)
                canvas.drawRect(b * 0.04f, b * 0.04f, width - b * 0.04f, height - b * 0.04f, paint)

                // Inner gold fillet
                paint.strokeWidth = max(2.5f, b * 0.12f)
                paint.color = Color.rgb(212, 175, 55) // Gold
                canvas.drawRect(b, b, width - b, height - b, paint)
            }

            PhotoFrame.LUXURY_GOLD -> {
                val b = minDim * 0.042f
                // Outer gold band
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(3f, b * 0.28f)
                paint.color = Color.rgb(218, 165, 32)
                canvas.drawRect(b * 0.4f, b * 0.4f, width - b * 0.4f, height - b * 0.4f, paint)

                // Main gold border
                paint.strokeWidth = b * 0.45f
                paint.color = Color.rgb(255, 215, 0)
                canvas.drawRect(b * 0.75f, b * 0.75f, width - b * 0.75f, height - b * 0.75f, paint)

                // Fine inner accent line
                paint.strokeWidth = max(1.5f, b * 0.08f)
                paint.color = Color.rgb(245, 230, 171)
                canvas.drawRect(b * 1.15f, b * 1.15f, width - b * 1.15f, height - b * 1.15f, paint)

                // Corner florets
                val cornerSize = b * 1.6f
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 215, 0)
                val corners = listOf(
                    PointF(b * 0.8f, b * 0.8f),
                    PointF(width - b * 0.8f, b * 0.8f),
                    PointF(b * 0.8f, height - b * 0.8f),
                    PointF(width - b * 0.8f, height - b * 0.8f),
                )
                for (c in corners) {
                    canvas.drawCircle(c.x, c.y, cornerSize * 0.35f, paint)
                }
            }

            PhotoFrame.PASSEPARTOUT -> {
                val mat = minDim * 0.075f
                // Cream museum mat
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = mat
                paint.color = Color.rgb(247, 246, 242)
                canvas.drawRect(mat / 2f, mat / 2f, width - mat / 2f, height - mat / 2f, paint)

                // Slim outer gallery black frame
                paint.strokeWidth = max(3f, mat * 0.12f)
                paint.color = Color.rgb(26, 26, 26)
                canvas.drawRect(0f, 0f, width, height, paint)

                // Inner bevel line
                paint.strokeWidth = max(1.5f, mat * 0.05f)
                paint.color = Color.rgb(200, 197, 189)
                canvas.drawRect(mat, mat, width - mat, height - mat, paint)
            }

            PhotoFrame.MINIMAL_STUDIO -> {
                val offset = minDim * 0.035f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(2f, minDim * 0.005f)
                paint.color = Color.WHITE
                canvas.drawRect(offset, offset, width - offset, height - offset, paint)

                // Secondary inner precision line
                paint.strokeWidth = max(1f, minDim * 0.0025f)
                paint.color = Color.argb(180, 255, 255, 255)
                val innerOffset = offset + minDim * 0.015f
                canvas.drawRect(innerOffset, innerOffset, width - innerOffset, height - innerOffset, paint)
            }

            PhotoFrame.CERTIFICATE -> {
                val b = minDim * 0.055f
                // Deep navy mat
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(13, 27, 42)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                // Dual gold filigree borders
                paint.strokeWidth = max(2f, b * 0.08f)
                paint.color = Color.rgb(197, 160, 89)
                canvas.drawRect(b * 0.18f, b * 0.18f, width - b * 0.18f, height - b * 0.18f, paint)
                canvas.drawRect(b * 0.92f, b * 0.92f, width - b * 0.92f, height - b * 0.92f, paint)

                // Corner square brackets
                val sq = b * 0.85f
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(197, 160, 89)
                canvas.drawRect(b * 0.15f, b * 0.15f, b * 0.15f + sq, b * 0.15f + sq, paint)
                canvas.drawRect(width - b * 0.15f - sq, b * 0.15f, width - b * 0.15f, b * 0.15f + sq, paint)
                canvas.drawRect(b * 0.15f, height - b * 0.15f - sq, b * 0.15f + sq, height - b * 0.15f, paint)
                canvas.drawRect(width - b * 0.15f - sq, height - b * 0.15f - sq, width - b * 0.15f, height - b * 0.15f, paint)
            }

            PhotoFrame.POLAROID -> {
                val side = minDim * 0.05f
                val top = side
                val bottom = max(height * 0.14f, side * 3f)

                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(253, 253, 253) // Crisp white
                // Top, Left, Right, Bottom rectangles
                canvas.drawRect(0f, 0f, width, top, paint)
                canvas.drawRect(0f, 0f, side, height, paint)
                canvas.drawRect(width - side, 0f, width, height, paint)
                canvas.drawRect(0f, height - bottom, width, height, paint)

                // Subtle bottom note guideline
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1f, minDim * 0.003f)
                paint.color = Color.rgb(228, 228, 228)
                val lineY = height - bottom * 0.38f
                canvas.drawLine(width * 0.15f, lineY, width * 0.85f, lineY, paint)
            }

            PhotoFrame.FILM_35MM -> {
                val barH = max(height * 0.075f, minDim * 0.08f)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(13, 13, 13)
                // Top and bottom black film tracks
                canvas.drawRect(0f, 0f, width, barH, paint)
                canvas.drawRect(0f, height - barH, width, height, paint)

                // Perforation holes
                paint.color = Color.rgb(250, 250, 250)
                val holeW = barH * 0.42f
                val holeH = barH * 0.52f
                val step = holeW * 2.2f
                val holeR = holeW * 0.22f
                var x = step * 0.5f
                while (x + holeW < width) {
                    val topHole = RectF(x, (barH - holeH) / 2f, x + holeW, (barH + holeH) / 2f)
                    val botHole = RectF(x, height - barH + (barH - holeH) / 2f, x + holeW, height - (barH - holeH) / 2f)
                    canvas.drawRoundRect(topHole, holeR, holeR, paint)
                    canvas.drawRoundRect(botHole, holeR, holeR, paint)
                    x += step
                }
            }

            PhotoFrame.PASTEL_DOODLE -> {
                val b = minDim * 0.05f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(234, 221, 255) // Pastel lavender
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                // Mint dashed inner accent
                paint.strokeWidth = max(2.5f, b * 0.18f)
                paint.color = Color.rgb(166, 227, 184)
                paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(b * 0.6f, b * 0.4f), 0f)
                canvas.drawRect(b * 1.1f, b * 1.1f, width - b * 1.1f, height - b * 1.1f, paint)
                paint.pathEffect = null
            }

            PhotoFrame.SAKURA_SPRING -> {
                val b = minDim * 0.045f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(255, 230, 236) // Sakura pink
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                // Deep rose accent
                paint.strokeWidth = max(2f, b * 0.12f)
                paint.color = Color.rgb(255, 133, 162)
                canvas.drawRect(b * 1.05f, b * 1.05f, width - b * 1.05f, height - b * 1.05f, paint)

                // Cherry blossom petal dots in 4 corners
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 133, 162)
                val r = b * 0.42f
                val pts = listOf(
                    Pair(b * 1.6f, b * 1.6f),
                    Pair(width - b * 1.6f, b * 1.6f),
                    Pair(b * 1.6f, height - b * 1.6f),
                    Pair(width - b * 1.6f, height - b * 1.6f),
                )
                for ((px, py) in pts) {
                    for (angle in 0 until 5) {
                        val rad = Math.toRadians((angle * 72.0))
                        val petalX = (px + cos(rad) * r).toFloat()
                        val petalY = (py + sin(rad) * r).toFloat()
                        canvas.drawCircle(petalX, petalY, r * 0.45f, paint)
                    }
                    paint.color = Color.rgb(255, 240, 150)
                    canvas.drawCircle(px, py, r * 0.35f, paint)
                    paint.color = Color.rgb(255, 133, 162)
                }
            }

            PhotoFrame.COMIC_POP -> {
                val b = minDim * 0.045f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(255, 214, 0) // Comic yellow
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                // Bold black ink inner & outer borders
                paint.strokeWidth = max(3f, b * 0.22f)
                paint.color = Color.BLACK
                canvas.drawRect(b, b, width - b, height - b, paint)
                canvas.drawRect(0f, 0f, width, height, paint)
            }

            PhotoFrame.NEON_CYBER -> {
                val b = minDim * 0.035f
                paint.style = Paint.Style.STROKE
                // Outer cyan glow
                paint.strokeWidth = max(3f, b * 0.25f)
                paint.color = Color.rgb(0, 240, 255)
                canvas.drawRect(b * 0.5f, b * 0.5f, width - b * 0.5f, height - b * 0.5f, paint)

                // Inner magenta laser
                paint.strokeWidth = max(2f, b * 0.18f)
                paint.color = Color.rgb(255, 0, 127)
                canvas.drawRect(b * 1.25f, b * 1.25f, width - b * 1.25f, height - b * 1.25f, paint)
            }

            PhotoFrame.SWEET_HEARTS -> {
                val b = minDim * 0.048f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(255, 240, 243)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(2f, b * 0.1f)
                paint.color = Color.rgb(255, 77, 109)
                canvas.drawRect(b, b, width - b, height - b, paint)
            }

            PhotoFrame.STAMP_POSTAL -> {
                val b = minDim * 0.045f
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(253, 251, 247)
                canvas.drawRect(0f, 0f, width, b, paint)
                canvas.drawRect(0f, 0f, b, height, paint)
                canvas.drawRect(width - b, 0f, width, height, paint)
                canvas.drawRect(0f, height - b, width, height, paint)

                paint.color = Color.TRANSPARENT
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                val notchR = b * 0.42f
                val step = notchR * 2.8f
                var x = step * 0.5f
                while (x < width) {
                    canvas.drawCircle(x, 0f, notchR, paint)
                    canvas.drawCircle(x, height, notchR, paint)
                    x += step
                }
                var y = step * 0.5f
                while (y < height) {
                    canvas.drawCircle(0f, y, notchR, paint)
                    canvas.drawCircle(width, y, notchR, paint)
                    y += step
                }
                paint.xfermode = null
            }

            PhotoFrame.BIRTHDAY_PARTY -> {
                val b = minDim * 0.056f
                // Warm cream party frame + coral inner trim
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(255, 248, 236)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)
                paint.strokeWidth = max(2.5f, b * 0.14f)
                paint.color = Color.rgb(255, 107, 107)
                canvas.drawRect(b, b, width - b, height - b, paint)

                // Colorful party bunting flags along top edge
                val flagColors = intArrayOf(
                    Color.rgb(255, 99, 132),
                    Color.rgb(54, 162, 235),
                    Color.rgb(255, 206, 86),
                    Color.rgb(75, 192, 192),
                    Color.rgb(153, 102, 255),
                )
                val flagW = max(b * 1.15f, (width - b * 2f) / 9f)
                val flagH = b * 1.25f
                var fx = b * 1.05f
                var idx = 0
                paint.style = Paint.Style.FILL
                while (fx + flagW * 0.7f < width - b) {
                    val path = Path().apply {
                        moveTo(fx, b * 0.15f)
                        lineTo(fx + flagW * 0.9f, b * 0.15f)
                        lineTo(fx + flagW * 0.45f, b * 0.15f + flagH)
                        close()
                    }
                    paint.color = flagColors[idx % flagColors.size]
                    canvas.drawPath(path, paint)
                    fx += flagW
                    idx++
                }

                // Confetti dots along left, right, bottom borders
                val dotR = max(2.5f, b * 0.17f)
                var pos = b * 1.4f
                var cIdx = 0
                while (pos < max(width, height) - b) {
                    paint.color = flagColors[cIdx % flagColors.size]
                    if (pos < width - b) {
                        canvas.drawCircle(pos, height - b * 0.5f, dotR, paint)
                    }
                    if (pos < height - b * 1.5f) {
                        canvas.drawCircle(b * 0.5f, pos, dotR, paint)
                        canvas.drawCircle(width - b * 0.5f, pos, dotR, paint)
                    }
                    pos += b * 1.15f
                    cIdx++
                }

                // Bottom corner party balloons
                val balloonR = b * 0.85f
                val balloonPositions = listOf(
                    Triple(b * 1.55f, height - b * 1.85f, Color.rgb(255, 99, 132)),
                    Triple(b * 2.55f, height - b * 1.55f, Color.rgb(54, 162, 235)),
                    Triple(width - b * 1.55f, height - b * 1.85f, Color.rgb(255, 206, 86)),
                    Triple(width - b * 2.55f, height - b * 1.55f, Color.rgb(153, 102, 255)),
                )
                for ((bx, by, col) in balloonPositions) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = max(1.5f, b * 0.08f)
                    paint.color = Color.argb(190, 110, 95, 90)
                    canvas.drawLine(bx, by + balloonR, bx + b * 0.12f, height - b * 0.25f, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = col
                    canvas.drawOval(
                        RectF(bx - balloonR * 0.82f, by - balloonR, bx + balloonR * 0.82f, by + balloonR),
                        paint,
                    )
                    paint.color = Color.argb(130, 255, 255, 255)
                    canvas.drawCircle(bx - balloonR * 0.28f, by - balloonR * 0.35f, balloonR * 0.18f, paint)
                }
            }

            PhotoFrame.BIRTHDAY_GOLD -> {
                val b = minDim * 0.052f
                // Pearl ivory mat with champagne gold sparkle double trim
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(252, 245, 232)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(3f, b * 0.18f)
                paint.color = Color.rgb(212, 175, 55)
                canvas.drawRect(b * 0.88f, b * 0.88f, width - b * 0.88f, height - b * 0.88f, paint)
                paint.strokeWidth = max(1.5f, b * 0.08f)
                canvas.drawRect(b * 0.22f, b * 0.22f, width - b * 0.22f, height - b * 0.22f, paint)

                // Golden celebration sparkles at 4 corners & top center star
                paint.style = Paint.Style.FILL
                val starR = b * 0.62f
                val starSpots = listOf(
                    PointF(width * 0.5f, b * 0.54f),
                    PointF(b * 0.58f, b * 0.58f),
                    PointF(width - b * 0.58f, b * 0.58f),
                    PointF(b * 0.58f, height - b * 0.58f),
                    PointF(width - b * 0.58f, height - b * 0.58f),
                )
                for (pt in starSpots) {
                    paint.color = Color.rgb(245, 194, 66)
                    drawStarShape(canvas, pt.x, pt.y, starR, starR * 0.44f, 5, paint)
                }
                // Champagne confetti dots around edges
                var sPos = b * 1.6f
                while (sPos < width - b * 1.5f) {
                    paint.color = if (((sPos / b).toInt() % 2) == 0) Color.rgb(228, 185, 78) else Color.rgb(242, 159, 176)
                    canvas.drawCircle(sPos, b * 0.55f, b * 0.13f, paint)
                    canvas.drawCircle(sPos, height - b * 0.55f, b * 0.13f, paint)
                    sPos += b * 1.1f
                }
            }

            PhotoFrame.CHRISTMAS_HOLIDAY -> {
                val b = minDim * 0.058f
                // Deep pine-green outer frame + crimson velvet inner band + gold trim
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(22, 82, 46)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(3f, b * 0.28f)
                paint.color = Color.rgb(184, 28, 36)
                canvas.drawRect(b * 0.78f, b * 0.78f, width - b * 0.78f, height - b * 0.78f, paint)

                paint.strokeWidth = max(2f, b * 0.1f)
                paint.color = Color.rgb(242, 201, 76)
                canvas.drawRect(b * 1.02f, b * 1.02f, width - b * 1.02f, height - b * 1.02f, paint)

                // Snowflakes along border
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(230, 255, 255, 255)
                val snowStep = b * 2.1f
                var sx = b * 2.1f
                while (sx < width - b * 1.8f) {
                    drawSnowflake(canvas, sx, b * 0.42f, b * 0.24f, paint)
                    drawSnowflake(canvas, sx, height - b * 0.42f, b * 0.24f, paint)
                    sx += snowStep
                }
                var sy = b * 2.1f
                while (sy < height - b * 1.8f) {
                    drawSnowflake(canvas, b * 0.42f, sy, b * 0.24f, paint)
                    drawSnowflake(canvas, width - b * 0.42f, sy, b * 0.24f, paint)
                    sy += snowStep
                }

                // Festive holly leaves + berry trios in corners
                val corners = listOf(
                    PointF(b * 0.85f, b * 0.85f),
                    PointF(width - b * 0.85f, b * 0.85f),
                    PointF(b * 0.85f, height - b * 0.85f),
                    PointF(width - b * 0.85f, height - b * 0.85f),
                )
                for (c in corners) {
                    paint.style = Paint.Style.FILL
                    paint.color = Color.rgb(46, 139, 87)
                    canvas.drawCircle(c.x - b * 0.28f, c.y, b * 0.34f, paint)
                    canvas.drawCircle(c.x + b * 0.28f, c.y, b * 0.34f, paint)
                    paint.color = Color.rgb(220, 38, 38)
                    val br = b * 0.2f
                    canvas.drawCircle(c.x, c.y - br * 0.45f, br, paint)
                    canvas.drawCircle(c.x - br * 0.65f, c.y + br * 0.45f, br, paint)
                    canvas.drawCircle(c.x + br * 0.65f, c.y + br * 0.45f, br, paint)
                }

                // Top center golden Christmas star
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 215, 64)
                drawStarShape(canvas, width / 2f, b * 0.52f, b * 0.58f, b * 0.26f, 5, paint)
            }

            PhotoFrame.NEW_YEAR_FIREWORKS -> {
                val b = minDim * 0.052f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(12, 20, 42)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(2f, b * 0.12f)
                paint.color = Color.rgb(245, 198, 66)
                canvas.drawRect(b, b, width - b, height - b, paint)

                // Golden starburst fireworks in corners & glowing sparkles along borders
                val bursts = listOf(
                    PointF(b * 0.9f, b * 0.9f),
                    PointF(width - b * 0.9f, b * 0.9f),
                    PointF(b * 0.9f, height - b * 0.9f),
                    PointF(width - b * 0.9f, height - b * 0.9f),
                )
                for (pt in bursts) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = max(1.8f, b * 0.08f)
                    for (ray in 0 until 12) {
                        val ang = Math.toRadians(ray * 30.0)
                        val rOut = if (ray % 2 == 0) b * 1.15f else b * 0.72f
                        paint.color = if (ray % 2 == 0) Color.rgb(255, 215, 80) else Color.rgb(255, 140, 200)
                        canvas.drawLine(
                            pt.x,
                            pt.y,
                            pt.x + (cos(ang) * rOut).toFloat(),
                            pt.y + (sin(ang) * rOut).toFloat(),
                            paint,
                        )
                    }
                    paint.style = Paint.Style.FILL
                    paint.color = Color.WHITE
                    canvas.drawCircle(pt.x, pt.y, b * 0.18f, paint)
                }
            }

            PhotoFrame.RAMADAN_EID -> {
                val b = minDim * 0.055f
                // Deep emerald green frame + antique gold geometric filigree
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(11, 74, 54)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(2.5f, b * 0.15f)
                paint.color = Color.rgb(218, 178, 72)
                canvas.drawRect(b * 0.92f, b * 0.92f, width - b * 0.92f, height - b * 0.92f, paint)
                paint.strokeWidth = max(1.5f, b * 0.07f)
                canvas.drawRect(b * 0.25f, b * 0.25f, width - b * 0.25f, height - b * 0.25f, paint)

                // Ornamental 8-point Eid star in 4 corners + glowing crescent moon top center
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(245, 208, 96)
                val corners = listOf(
                    PointF(b * 0.6f, b * 0.6f),
                    PointF(width - b * 0.6f, b * 0.6f),
                    PointF(b * 0.6f, height - b * 0.6f),
                    PointF(width - b * 0.6f, height - b * 0.6f),
                )
                for (c in corners) {
                    drawStarShape(canvas, c.x, c.y, b * 0.45f, b * 0.24f, 8, paint)
                }
                // Crescent moon top center
                val mx = width / 2f
                val my = b * 0.54f
                val mr = b * 0.46f
                paint.color = Color.rgb(255, 224, 118)
                canvas.drawCircle(mx, my, mr, paint)
                paint.color = Color.rgb(11, 74, 54)
                canvas.drawCircle(mx + mr * 0.36f, my - mr * 0.12f, mr * 0.84f, paint)
                paint.color = Color.rgb(255, 224, 118)
                drawStarShape(canvas, mx + mr * 0.65f, my - mr * 0.15f, mr * 0.38f, mr * 0.16f, 5, paint)
            }

            PhotoFrame.WEDDING_FLORAL -> {
                val b = minDim * 0.056f
                // Soft ivory satin mat with champagne thin filigree
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(250, 246, 242)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(2f, b * 0.09f)
                paint.color = Color.rgb(205, 175, 130)
                canvas.drawRect(b * 0.92f, b * 0.92f, width - b * 0.92f, height - b * 0.92f, paint)

                // Blush rose clusters & sage leaves in top-left & bottom-right corners
                val clusters = listOf(PointF(b * 1.05f, b * 1.05f), PointF(width - b * 1.05f, height - b * 1.05f))
                for (pt in clusters) {
                    paint.style = Paint.Style.FILL
                    paint.color = Color.rgb(138, 170, 132)
                    canvas.drawCircle(pt.x - b * 0.45f, pt.y + b * 0.25f, b * 0.36f, paint)
                    canvas.drawCircle(pt.x + b * 0.45f, pt.y - b * 0.25f, b * 0.36f, paint)

                    paint.color = Color.rgb(244, 172, 183)
                    canvas.drawCircle(pt.x, pt.y, b * 0.56f, paint)
                    paint.color = Color.rgb(255, 205, 214)
                    canvas.drawCircle(pt.x - b * 0.38f, pt.y - b * 0.12f, b * 0.36f, paint)
                    canvas.drawCircle(pt.x + b * 0.35f, pt.y + b * 0.2f, b * 0.32f, paint)
                    paint.color = Color.rgb(229, 128, 147)
                    canvas.drawCircle(pt.x, pt.y, b * 0.22f, paint)
                }
            }

            PhotoFrame.GRADUATION -> {
                val b = minDim * 0.055f
                // Academic navy & gold honor border
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(19, 34, 68)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(3f, b * 0.2f)
                paint.color = Color.rgb(218, 175, 58)
                canvas.drawRect(b * 0.85f, b * 0.85f, width - b * 0.85f, height - b * 0.85f, paint)

                // Corner crimson & gold honor ribbons + top center star seal
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(176, 36, 48)
                val r = b * 0.72f
                val cornerPts = listOf(
                    PointF(b * 0.65f, b * 0.65f),
                    PointF(width - b * 0.65f, b * 0.65f),
                    PointF(b * 0.65f, height - b * 0.65f),
                    PointF(width - b * 0.65f, height - b * 0.65f),
                )
                for (c in cornerPts) {
                    canvas.drawCircle(c.x, c.y, r * 0.45f, paint)
                }
                paint.color = Color.rgb(245, 200, 75)
                drawStarShape(canvas, width / 2f, b * 0.5f, b * 0.52f, b * 0.23f, 5, paint)
            }

            PhotoFrame.HALLOWEEN_SPOOKY -> {
                val b = minDim * 0.052f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(44, 22, 68)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.strokeWidth = max(2.5f, b * 0.16f)
                paint.color = Color.rgb(255, 118, 26)
                canvas.drawRect(b * 0.92f, b * 0.92f, width - b * 0.92f, height - b * 0.92f, paint)

                // Corner cobweb lines + orange pumpkin glow accents
                paint.strokeWidth = max(1.5f, b * 0.07f)
                paint.color = Color.argb(180, 235, 225, 255)
                val webLen = b * 1.9f
                for (angDeg in listOf(18.0, 45.0, 72.0)) {
                    val rad = Math.toRadians(angDeg)
                    val dx = (cos(rad) * webLen).toFloat()
                    val dy = (sin(rad) * webLen).toFloat()
                    canvas.drawLine(0f, 0f, dx, dy, paint)
                    canvas.drawLine(width, 0f, width - dx, dy, paint)
                }
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 145, 36)
                canvas.drawCircle(b * 0.55f, height - b * 0.55f, b * 0.34f, paint)
                canvas.drawCircle(width - b * 0.55f, height - b * 0.55f, b * 0.34f, paint)
            }

            PhotoFrame.SUMMER_BEACH -> {
                val b = minDim * 0.054f
                // Turquoise ocean top/left & sunlit sandy cream bottom
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(38, 198, 218)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(255, 236, 179)
                canvas.drawRect(0f, height - b, width, height, paint)

                // Warm golden sun in top-right corner
                paint.color = Color.rgb(255, 193, 7)
                canvas.drawCircle(width - b * 0.65f, b * 0.65f, b * 0.62f, paint)
            }

            PhotoFrame.KIDS_RAINBOW -> {
                val b = minDim * 0.055f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = b
                paint.color = Color.rgb(236, 248, 255)
                canvas.drawRect(b / 2f, b / 2f, width - b / 2f, height - b / 2f, paint)

                val rainbowColors = intArrayOf(
                    Color.rgb(255, 89, 94),
                    Color.rgb(255, 202, 58),
                    Color.rgb(138, 201, 38),
                    Color.rgb(25, 130, 196),
                )
                // Multi-color rainbow arcs in top-left & polka dots
                paint.style = Paint.Style.STROKE
                for (k in rainbowColors.indices) {
                    paint.color = rainbowColors[k]
                    paint.strokeWidth = max(2f, b * 0.16f)
                    val rr = b * (1.8f - k * 0.25f)
                    canvas.drawArc(RectF(-rr, -rr, rr, rr), 0f, 90f, false, paint)
                }
                paint.style = Paint.Style.FILL
                var px = b * 2.1f
                var idx = 0
                while (px < width - b) {
                    paint.color = rainbowColors[idx % rainbowColors.size]
                    canvas.drawCircle(px, b * 0.5f, b * 0.18f, paint)
                    canvas.drawCircle(px, height - b * 0.5f, b * 0.18f, paint)
                    px += b * 1.15f
                    idx++
                }
            }
        }
    }

    private fun drawStarShape(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        points: Int,
        paint: Paint,
    ) {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val ang = Math.toRadians((i * 360.0 / total) - 90.0)
            val px = cx + (cos(ang) * r).toFloat()
            val py = cy + (sin(ang) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawSnowflake(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val stroke = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, r * 0.26f)
            strokeCap = Paint.Cap.ROUND
        }
        for (k in 0 until 3) {
            val ang = Math.toRadians(k * 60.0)
            val dx = (cos(ang) * r).toFloat()
            val dy = (sin(ang) * r).toFloat()
            canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, stroke)
        }
    }
}

