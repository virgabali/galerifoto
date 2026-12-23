package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.exifinterface.media.ExifInterface
import com.example.data.PhotoExifMetadata
import com.example.data.PhotoItem
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object RawSupport {

    val RAW_EXTENSIONS = setOf(
        "dng", "cr2", "cr3", "nef", "nrw", "arw", "sr2", "srf",
        "orf", "rw2", "raf", "pef", "srw", "x3f", "3fr", "iiq", "rwl"
    )

    val RAW_MIME_SUBSTRINGS = listOf(
        "x-adobe-dng",
        "x-canon-cr2",
        "x-canon-cr3",
        "x-nikon-nef",
        "x-sony-arw",
        "x-olympus-orf",
        "x-panasonic-rw2",
        "x-fuji-raf",
        "x-pentax-pef",
        "raw",
    )

    fun extractRawExtension(displayName: String?, mimeType: String?): String? {
        val ext = displayName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
        if (ext != null && ext in RAW_EXTENSIONS) return ext.uppercase()
        val mime = mimeType?.lowercase().orEmpty()
        if (RAW_MIME_SUBSTRINGS.any { it in mime }) {
            return ext?.uppercase() ?: "RAW"
        }
        return null
    }

    fun isRawFile(displayName: String?, mimeType: String?): Boolean {
        return extractRawExtension(displayName, mimeType) != null
    }

    fun decodeBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1600,
        isSoftwareMutable: Boolean = false,
        isRawHint: Boolean = false,
        forceSoftware: Boolean = false,
        rawExtensionHint: String? = null,
    ): Bitmap? {
        val requireSoftware = isSoftwareMutable || forceSoftware
        val resolvedExt = rawExtensionHint?.lowercase()?.takeIf { it.isNotBlank() }
            ?: detectExtensionFromUri(context, uri)
        val isRaw = isRawHint || (resolvedExt != null && resolvedExt in RAW_EXTENSIONS)

        if (isRaw) {
            val nativeDngBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                (resolvedExt == "dng" || resolvedExt == null)
            ) {
                decodeWithImageDecoder(context, uri, maxDimension, requireSoftware, isSoftwareMutable)
            } else {
                null
            }

            val containerBmp = extractEmbeddedRawPreview(
                context = context,
                uri = uri,
                maxDimension = maxDimension,
                isSoftwareMutable = isSoftwareMutable,
                rawExtension = resolvedExt,
            )

            // Prefer whichever decoded image offers higher native resolution (embedded preview often wins over tiny thumbs)
            val bestRaw = when {
                nativeDngBmp != null && containerBmp != null -> {
                    val nativeArea = nativeDngBmp.width.toLong() * nativeDngBmp.height.toLong()
                    val containerArea = containerBmp.width.toLong() * containerBmp.height.toLong()
                    if (containerArea > nativeArea * 1.25) {
                        nativeDngBmp.recycle()
                        containerBmp
                    } else {
                        containerBmp.recycle()
                        nativeDngBmp
                    }
                }
                nativeDngBmp != null -> nativeDngBmp
                containerBmp != null -> containerBmp
                else -> null
            }
            if (bestRaw != null) return bestRaw

            // Last-chance direct BitmapFactory decode for RAWs readable by platform decoder (e.g. DNG)
            return try {
                decodeSampledBitmapFactory(context, uri, maxDimension, isSoftwareMutable)
            } catch (_: Throwable) {
                null
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = decodeWithImageDecoder(context, uri, maxDimension, requireSoftware, isSoftwareMutable)
            if (decoded != null) return decoded
        }

        val sampled = try {
            decodeSampledBitmapFactory(context, uri, maxDimension, isSoftwareMutable)
        } catch (_: Throwable) {
            null
        }
        if (sampled != null) return sampled

        return try {
            extractEmbeddedRawPreview(context, uri, maxDimension, isSoftwareMutable, resolvedExt)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeWithImageDecoder(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        requireSoftware: Boolean,
        isSoftwareMutable: Boolean,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                if (requireSoftware) {
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                if (isSoftwareMutable) {
                    decoder.isMutableRequired = true
                }
                val maxOrig = max(info.size.width, info.size.height)
                if (maxOrig > maxDimension && maxOrig > 0) {
                    val scale = maxDimension.toFloat() / maxOrig.toFloat()
                    decoder.setTargetSize(
                        max(1, (info.size.width * scale).roundToInt()),
                        max(1, (info.size.height * scale).roundToInt()),
                    )
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectExtensionFromUri(context: Context, uri: Uri): String? {
        val segExt = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
        if (segExt != null && segExt in RAW_EXTENSIONS) return segExt
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase().orEmpty()
        return when {
            "x-fuji-raf" in mime -> "raf"
            "x-nikon-nef" in mime -> "nef"
            "x-sony-arw" in mime -> "arw"
            "x-canon-cr3" in mime -> "cr3"
            "x-canon-cr2" in mime -> "cr2"
            "x-olympus-orf" in mime -> "orf"
            "x-adobe-dng" in mime -> "dng"
            "x-panasonic-rw2" in mime -> "rw2"
            "x-pentax-pef" in mime -> "pef"
            else -> segExt
        }
    }

    private fun decodeSampledBitmapFactory(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        isSoftwareMutable: Boolean,
    ): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSampleSize = 1
        val maxOrig = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while ((maxOrig / inSampleSize) > maxDimension * 1.4f) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inMutable = isSoftwareMutable
            this.inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBmp = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Throwable) {
            null
        } ?: return null

        val orientation = readExifOrientation(context, uri)
        val oriented = try {
            applyExifOrientation(rawBmp, orientation)
        } catch (_: Throwable) {
            rawBmp
        }
        if (isSoftwareMutable && !oriented.isMutable) {
            val copy = oriented.copy(Bitmap.Config.ARGB_8888, true)
            oriented.recycle()
            return copy
        }
        return oriented
    }

    private fun extractEmbeddedRawPreview(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        isSoftwareMutable: Boolean,
        rawExtension: String? = null,
    ): Bitmap? {
        // 1. Primary path: full-resolution container preview parser (.RAF, .CR3, .NEF, .ARW, .CR2, .ORF)
        val parsed = try {
            RawContainerParser.extractBestPreviewJpeg(context, uri, rawExtension)
        } catch (_: Throwable) {
            null
        }
        if (parsed != null && parsed.jpegBytes.isNotEmpty()) {
            val decoded = decodePreviewJpegBytes(
                context = context,
                uri = uri,
                jpegBytes = parsed.jpegBytes,
                maxDimension = maxDimension,
                isSoftwareMutable = isSoftwareMutable,
            )
            if (decoded != null) return decoded
        }

        // 2. Fallback: EXIF embedded thumbnail (small, only used if container preview was unavailable)
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val thumbBytes = exif.thumbnailBytes
                if (thumbBytes != null && thumbBytes.isNotEmpty()) {
                    decodePreviewJpegBytes(
                        context = context,
                        uri = uri,
                        jpegBytes = thumbBytes,
                        maxDimension = maxDimension,
                        isSoftwareMutable = isSoftwareMutable,
                        orientationOverride = exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        ),
                    )
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun decodePreviewJpegBytes(
        context: Context,
        uri: Uri,
        jpegBytes: ByteArray,
        maxDimension: Int,
        isSoftwareMutable: Boolean,
        orientationOverride: Int? = null,
    ): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSampleSize = 1
        val maxOrig = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while ((maxOrig / inSampleSize) > maxDimension * 1.4f) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inMutable = isSoftwareMutable
            this.inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = try {
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        } ?: return null

        val orientation = orientationOverride
            ?: runCatching {
                ExifInterface(jpegBytes.inputStream()).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED,
                )
            }.getOrNull()?.takeIf { it != ExifInterface.ORIENTATION_UNDEFINED && it != ExifInterface.ORIENTATION_NORMAL }
            ?: readExifOrientation(context, uri)

        val oriented = try {
            applyExifOrientation(bmp, orientation)
        } catch (_: Throwable) {
            bmp
        }
        val maxSide = max(oriented.width, oriented.height)
        val sized = if (maxSide > maxDimension && maxDimension != Int.MAX_VALUE) {
            val ratio = maxDimension.toFloat() / maxSide
            val scaled = Bitmap.createScaledBitmap(
                oriented,
                max(1, (oriented.width * ratio).roundToInt()),
                max(1, (oriented.height * ratio).roundToInt()),
                true,
            )
            if (scaled !== oriented) oriented.recycle()
            scaled
        } else {
            oriented
        }
        if (isSoftwareMutable && !sized.isMutable) {
            val copy = sized.copy(Bitmap.Config.ARGB_8888, true)
            sized.recycle()
            return copy
        }
        return sized
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.postRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.postRotate(270f)
                m.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    fun readExifMetadata(context: Context, photo: PhotoItem): PhotoExifMetadata {
        val exif = runCatching {
            context.contentResolver.openInputStream(photo.uri)?.use { ExifInterface(it) }
        }.getOrNull()

        val w = exif?.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)?.takeIf { it > 0 } ?: photo.width
        val h = exif?.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)?.takeIf { it > 0 } ?: photo.height
        val dims = if (w > 0 && h > 0) "$w × $h px" else "Unknown"
        val aspect = if (w > 0 && h > 0) {
            val mp = (w.toLong() * h.toLong()) / 1_000_000.0
            String.format("%.1f MP", mp)
        } else null

        val make = exif?.getAttribute(ExifInterface.TAG_MAKE)?.trim()
        val model = exif?.getAttribute(ExifInterface.TAG_MODEL)?.trim()
        val cameraModel = when {
            !make.isNullOrBlank() && !model.isNullOrBlank() ->
                if (model.startsWith(make, ignoreCase = true)) model else "$make $model"
            !model.isNullOrBlank() -> model
            !make.isNullOrBlank() -> make
            else -> null
        }

        val lensModel = exif?.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()?.takeIf { it.isNotBlank() }
        val focal = exif?.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0)?.takeIf { it > 0 }
            ?.let { "${String.format("%.1f", it).removeSuffix(".0")} mm" }
        val aperture = exif?.getAttributeDouble(ExifInterface.TAG_F_NUMBER, -1.0)?.takeIf { it > 0 }
            ?.let { "f/${String.format("%.1f", it).removeSuffix(".0")}" }
        val shutter = exif?.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, -1.0)?.takeIf { it > 0 }
            ?.let { sec ->
                if (sec < 1.0) "1/${max(1, (1.0 / sec).roundToInt())}s"
                else "${String.format("%.1f", sec)}s"
            }
        val iso = exif?.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            ?.trim()?.takeIf { it.isNotBlank() }?.let { "ISO $it" }
        val ev = exif?.getAttributeDouble(ExifInterface.TAG_EXPOSURE_BIAS_VALUE, Double.NaN)
            ?.takeIf { !it.isNaN() }?.let { bias ->
                val sign = if (bias > 0) "+" else ""
                "$sign${String.format("%.1f", bias)} EV"
            }

        val wb = exif?.getAttributeInt(ExifInterface.TAG_WHITE_BALANCE, -1)?.let {
            when (it) {
                ExifInterface.WHITE_BALANCE_AUTO.toInt() -> "Auto WB"
                ExifInterface.WHITE_BALANCE_MANUAL.toInt() -> "Manual WB"
                else -> null
            }
        }
        val flash = exif?.getAttributeInt(ExifInterface.TAG_FLASH, -1)?.takeIf { it >= 0 }?.let { fl ->
            if ((fl and 0x1) != 0) "Flash Fired" else "No Flash"
        }
        val metering = exif?.getAttributeInt(ExifInterface.TAG_METERING_MODE, -1)?.let { m ->
            when (m) {
                1 -> "Average"
                2 -> "Center-weighted"
                3 -> "Spot"
                5 -> "Pattern"
                else -> null
            }
        }
        val colorSpace = exif?.getAttributeInt(ExifInterface.TAG_COLOR_SPACE, -1)?.let { cs ->
            when (cs) {
                1 -> "sRGB"
                2 -> "Adobe RGB"
                else -> null
            }
        }

        val latLon = exif?.latLong
        val gpsCoords = latLon?.let {
            val latDir = if (it[0] >= 0) "N" else "S"
            val lonDir = if (it[1] >= 0) "E" else "W"
            String.format("%.5f°%s, %.5f°%s", abs(it[0]), latDir, abs(it[1]), lonDir)
        }
        val alt = exif?.getAltitude(Double.NaN)?.takeIf { !it.isNaN() && it != 0.0 }
            ?.let { "${it.roundToInt()} m" }

        val dateFmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        val takenStr = if (photo.dateTakenMs > 0) dateFmt.format(Date(photo.dateTakenMs)) else "—"
        val modStr = if (photo.dateModifiedSec > 0) dateFmt.format(Date(photo.dateModifiedSec * 1000L)) else "—"

        val badge = photo.rawExtension ?: photo.mimeType.substringAfter('/').uppercase()
        val sizeFmt = if (photo.sizeBytes > 0) Formatter.formatFileSize(context, photo.sizeBytes) else "—"
        val exactBytes = if (photo.sizeBytes > 0) "${photo.sizeBytes} B" else "—"
        val pathLabel = photo.relativePath?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: photo.bucketName

        return PhotoExifMetadata(
            dimensions = dims,
            aspectRatio = aspect,
            formatBadge = badge,
            mimeType = photo.mimeType,
            fileSizeFormatted = sizeFmt,
            exactBytes = exactBytes,
            dateFormatted = takenStr,
            dateModifiedFormatted = modStr,
            pathLabel = pathLabel,
            cameraModel = cameraModel,
            lensModel = lensModel,
            focalLength = focal,
            aperture = aperture,
            shutterSpeed = shutter,
            iso = iso,
            exposureBias = ev,
            whiteBalance = wb,
            flashStatus = flash,
            meteringMode = metering,
            colorSpace = colorSpace,
            gpsCoordinates = gpsCoords,
            altitude = alt,
        )
    }
}
