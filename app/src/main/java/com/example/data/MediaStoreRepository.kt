package com.example.data

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.example.media.RawSupport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaStoreRepository(private val context: Context) {

    private val timelineComparator = Comparator<PhotoItem> { a, b ->
        val tCmp = b.dateTakenMs.compareTo(a.dateTakenMs)
        if (tCmp != 0) return@Comparator tCmp
        val mCmp = b.dateModifiedSec.compareTo(a.dateModifiedSec)
        if (mCmp != 0) return@Comparator mCmp
        b.id.compareTo(a.id)
    }

    private fun newDateHeaderFmt(): SimpleDateFormat =
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    /**
     * Streams photos sorted deterministically newest-first so the Home gallery
     * never renders an unsorted early batch or anchors scroll position to older items.
     */
    fun streamAllPhotos(): Flow<List<PhotoItem>> = flow {
        val byId = LinkedHashMap<Long, PhotoItem>(256)
        val dateFmt = newDateHeaderFmt()
        val nowMs = System.currentTimeMillis()

        queryImages(byId = byId, dateFmt = dateFmt, nowMs = nowMs)
        queryVideos(byId = byId, dateFmt = dateFmt, nowMs = nowMs)
        emit(byId.values.sortedWith(timelineComparator))

        // Merge any RAW or unindexed video files (such as .mkv) in MediaStore.Files
        val addedExtra = queryExtraFromFiles(byId = byId, dateFmt = dateFmt, nowMs = nowMs)
        if (addedExtra > 0) {
            emit(byId.values.sortedWith(timelineComparator))
        }
    }.flowOn(Dispatchers.IO)


    private fun queryImages(
        byId: MutableMap<Long, PhotoItem>,
        dateFmt: SimpleDateFormat,
        nowMs: Long,
    ) {
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.MIME_TYPE)
            add(MediaStore.Images.Media.DATE_TAKEN)
            add(MediaStore.Images.Media.DATE_MODIFIED)
            add(MediaStore.Images.Media.SIZE)
            add(MediaStore.Images.Media.WIDTH)
            add(MediaStore.Images.Media.HEIGHT)
            add(MediaStore.Images.Media.BUCKET_ID)
            add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Images.Media.RELATIVE_PATH)
            add(MediaStore.Images.Media.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.IS_PENDING)
            }
        }.toTypedArray()
        val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC, ${MediaStore.Images.Media._ID} DESC"

        runCatching {
            context.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val colDateAdded = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val colPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.IS_PENDING)
                } else -1
                while (cursor.moveToNext()) {
                    if (colPending >= 0 && !cursor.isNull(colPending) && cursor.getInt(colPending) != 0) {
                        continue
                    }
                    val item = readCursorRow(
                        cursor = cursor,
                        baseUri = uri,
                        dateFmt = dateFmt,
                        nowMs = nowMs,
                        dateAddedColIdx = colDateAdded,
                    ) ?: continue
                    byId[item.id] = item
                }
            }
        }
    }

    private fun isVideoFile(name: String?, mime: String?): Boolean {
        val m = mime?.lowercase().orEmpty()
        if (m.startsWith("video/") || m.contains("matroska")) return true
        val n = name?.lowercase().orEmpty()
        return n.endsWith(".mp4") ||
            n.endsWith(".mkv") ||
            n.endsWith(".webm") ||
            n.endsWith(".mov") ||
            n.endsWith(".avi") ||
            n.endsWith(".m4v") ||
            n.endsWith(".3gp") ||
            n.endsWith(".ts") ||
            n.endsWith(".flv") ||
            n.endsWith(".wmv")
    }

    private fun queryExtraFromFiles(
        byId: MutableMap<Long, PhotoItem>,
        dateFmt: SimpleDateFormat,
        nowMs: Long,
    ): Int {
        val filesUri = MediaStore.Files.getContentUri("external")
        val projection = buildList {
            add(MediaStore.Files.FileColumns._ID)
            add(MediaStore.Files.FileColumns.DISPLAY_NAME)
            add(MediaStore.Files.FileColumns.MIME_TYPE)
            add(MediaStore.Files.FileColumns.DATE_TAKEN)
            add(MediaStore.Files.FileColumns.DATE_MODIFIED)
            add(MediaStore.Files.FileColumns.SIZE)
            add(MediaStore.Files.FileColumns.WIDTH)
            add(MediaStore.Files.FileColumns.HEIGHT)
            add(MediaStore.Files.FileColumns.BUCKET_ID)
            add(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
            add(MediaStore.Files.FileColumns.RELATIVE_PATH)
            add(MediaStore.Files.FileColumns.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Files.FileColumns.IS_PENDING)
            }
        }.toTypedArray()
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC, ${MediaStore.Files.FileColumns._ID} DESC"
        var added = 0
        runCatching {
            context.contentResolver.query(filesUri, projection, null, null, sortOrder)?.use { cursor ->
                val colId = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val colName = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val colMime = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val colDateAdded = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_ADDED)
                val colPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.IS_PENDING)
                } else -1
                while (cursor.moveToNext()) {
                    if (colPending >= 0 && !cursor.isNull(colPending) && cursor.getInt(colPending) != 0) {
                        continue
                    }
                    val name = if (colName >= 0 && !cursor.isNull(colName)) cursor.getString(colName) else null
                    val mime = if (colMime >= 0 && !cursor.isNull(colMime)) cursor.getString(colMime) else null
                    val isVid = isVideoFile(name, mime)
                    val isRaw = !isVid && RawSupport.isRawFile(name, mime)
                    if (!isVid && !isRaw) continue

                    val id = if (colId >= 0) cursor.getLong(colId) else cursor.getLong(0)
                    if (id in byId) continue
                    val targetUri = if (isVid) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else filesUri
                    val item = readCursorRow(
                        cursor = cursor,
                        baseUri = if (isVid && mime?.contains("matroska") == true) filesUri else targetUri,
                        dateFmt = dateFmt,
                        nowMs = nowMs,
                        dateAddedColIdx = colDateAdded,
                        isVideo = isVid,
                        durationMs = 0L,
                    ) ?: continue
                    byId[id] = item
                    added++
                }
            }
        }
        return added
    }

    private fun queryVideos(
        byId: MutableMap<Long, PhotoItem>,
        dateFmt: SimpleDateFormat,
        nowMs: Long,
    ) {
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.DATE_TAKEN)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.Media.RELATIVE_PATH)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.DURATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.IS_PENDING)
            }
        }.toTypedArray()
        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC, ${MediaStore.Video.Media._ID} DESC"
        runCatching {
            context.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val colDur = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val colDateAdded = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val colPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.IS_PENDING)
                } else -1
                while (cursor.moveToNext()) {
                    if (colPending >= 0 && !cursor.isNull(colPending) && cursor.getInt(colPending) != 0) {
                        continue
                    }
                    val duration = if (colDur >= 0 && !cursor.isNull(colDur)) cursor.getLong(colDur) else 0L
                    val item = readCursorRow(
                        cursor = cursor,
                        baseUri = uri,
                        dateFmt = dateFmt,
                        nowMs = nowMs,
                        dateAddedColIdx = colDateAdded,
                        isVideo = true,
                        durationMs = duration,
                    ) ?: continue
                    byId[item.id] = item
                }
            }
        }
    }

    private fun readCursorRow(
        cursor: Cursor,
        baseUri: Uri,
        dateFmt: SimpleDateFormat,
        nowMs: Long,
        dateAddedColIdx: Int = -1,
        isVideo: Boolean = false,
        durationMs: Long = 0L,
    ): PhotoItem? {
        val id = cursor.getLong(0)
        val name = if (!cursor.isNull(1)) cursor.getString(1) else (if (isVideo) "VID_$id" else "IMG_$id")
        val mime = if (!cursor.isNull(2)) cursor.getString(2) else (if (isVideo) "video/mp4" else "image/*")
        val rawDateTaken = if (!cursor.isNull(3)) cursor.getLong(3) else 0L
        val rawDateMod = if (!cursor.isNull(4)) cursor.getLong(4) else 0L
        val rawDateAdded = if (dateAddedColIdx >= 0 && !cursor.isNull(dateAddedColIdx)) cursor.getLong(dateAddedColIdx) else 0L
        val size = if (!cursor.isNull(5)) cursor.getLong(5) else 0L
        val width = if (!cursor.isNull(6)) cursor.getInt(6) else 0
        val height = if (!cursor.isNull(7)) cursor.getInt(7) else 0
        val bucketId = if (!cursor.isNull(8)) cursor.getLong(8) else if (isVideo) -2L else 0L
        val bucketName = if (!cursor.isNull(9)) cursor.getString(9) else if (isVideo) "Videos" else "Camera"
        val relPath = if (!cursor.isNull(10)) cursor.getString(10) else null

        val maxReasonableMs = nowMs + 86_400_000L
        val normDateTakenMs = when {
            rawDateTaken <= 0L -> 0L
            rawDateTaken < 100_000_000_000L -> rawDateTaken * 1000L
            else -> rawDateTaken
        }.takeIf { it in 1L..maxReasonableMs } ?: 0L

        val normDateModSec = when {
            rawDateMod <= 0L -> 0L
            rawDateMod > 100_000_000_000L -> rawDateMod / 1000L
            else -> rawDateMod
        }.takeIf { it > 0L && it * 1000L <= maxReasonableMs } ?: 0L

        val normDateAddedSec = when {
            rawDateAdded <= 0L -> 0L
            rawDateAdded > 100_000_000_000L -> rawDateAdded / 1000L
            else -> rawDateAdded
        }.takeIf { it > 0L && it * 1000L <= maxReasonableMs } ?: 0L

        val effectiveDateMs = when {
            normDateTakenMs > 0L -> normDateTakenMs
            normDateModSec > 0L -> normDateModSec * 1000L
            normDateAddedSec > 0L -> normDateAddedSec * 1000L
            else -> 0L
        }
        val effectiveModSec = when {
            normDateModSec > 0L -> normDateModSec
            normDateAddedSec > 0L -> normDateAddedSec
            else -> effectiveDateMs / 1000L
        }

        val rawExt = if (isVideo) null else RawSupport.extractRawExtension(name, mime)
        val isRaw = rawExt != null
        val contentUri = ContentUris.withAppendedId(baseUri, id)

        return PhotoItem(
            id = id,
            uri = contentUri,
            displayName = name,
            mimeType = mime,
            dateTakenMs = effectiveDateMs,
            dateModifiedSec = effectiveModSec,
            sizeBytes = size,
            width = width,
            height = height,
            bucketId = bucketId,
            bucketName = bucketName,
            relativePath = relPath,
            isRaw = isRaw,
            rawExtension = rawExt,
            dateGroupLabel = if (effectiveDateMs > 0L) dateFmt.format(Date(effectiveDateMs)) else "Other",
            isVideo = isVideo,
            durationMs = durationMs,
        )
    }


    fun syntheticBucketId(folderName: String): Long {
        val norm = sanitizeFolderName(folderName).lowercase()
        return -((norm.hashCode().toLong() and 0x7FFFFFFFL) + 1000L)
    }

    suspend fun createPicturesFolder(folderName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeFolderName(folderName)
            require(safeName.isNotEmpty()) { "Folder name cannot be empty" }
            runCatching {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, safeName)
                if (!targetDir.exists()) targetDir.mkdirs()
            }
            safeName
        }
    }

    suspend fun copyMediaToPicturesFolder(
        items: List<PhotoItem>,
        targetFolderName: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeFolderName(targetFolderName)
            require(safeName.isNotEmpty()) { "Destination folder name cannot be empty" }
            runCatching {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, safeName)
                if (!targetDir.exists()) targetDir.mkdirs()
            }

            val resolver = context.contentResolver
            var copiedCount = 0
            val relPath = "${Environment.DIRECTORY_PICTURES}/$safeName"

            for (item in items) {
                val cleanName = item.displayName.ifBlank {
                    if (item.isVideo) "VID_${item.id}.mp4" else "IMG_${item.id}.jpg"
                }
                val isVid = item.isVideo
                val collectionUri = if (isVid) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                    put(
                        MediaStore.MediaColumns.MIME_TYPE,
                        item.mimeType.ifBlank { if (isVid) "video/mp4" else "image/jpeg" }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    } else {
                        val targetDir = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                            safeName,
                        )
                        if (!targetDir.exists()) targetDir.mkdirs()
                        var outFile = File(targetDir, cleanName)
                        if (outFile.exists()) {
                            val base = cleanName.substringBeforeLast('.')
                            val ext = cleanName.substringAfterLast('.', "")
                            val suffix = "_${System.currentTimeMillis() % 10000}"
                            outFile = File(targetDir, if (ext.isNotEmpty()) "$base$suffix.$ext" else "$base$suffix")
                        }
                        put(MediaStore.MediaColumns.DATA, outFile.absolutePath)
                    }
                }

                val inserted = resolver.insert(collectionUri, values) ?: continue
                var writeOk = false
                try {
                    resolver.openInputStream(item.uri)?.use { input ->
                        resolver.openOutputStream(inserted)?.use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                            writeOk = true
                        }
                    }
                    if (writeOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val clearPending = ContentValues().apply {
                            put(MediaStore.MediaColumns.IS_PENDING, 0)
                        }
                        resolver.update(inserted, clearPending, null, null)
                    }
                    if (writeOk) {
                        copiedCount++
                    } else {
                        runCatching { resolver.delete(inserted, null, null) }
                    }
                } catch (e: Throwable) {
                    runCatching { resolver.delete(inserted, null, null) }
                    throw e
                }
            }
            copiedCount
        }
    }

    fun buildAlbumFolders(
        photos: List<PhotoItem>,
        createdFolderNames: Set<String> = emptySet(),
        hiddenBucketIds: Set<Long> = emptySet(),
        showHidden: Boolean = false,
        sortField: FolderSortField = FolderSortField.DATE_TAKEN,
        sortAscending: Boolean = false,
    ): List<AlbumFolder> {
        val grouped = photos.groupBy { it.bucketId }
            .map { (bucketId, list) ->
                val sortedList = sortFolderPhotos(list, sortField, sortAscending)
                AlbumFolder(
                    bucketId = bucketId,
                    name = sortedList.first().bucketName,
                    photos = sortedList,
                    isHidden = bucketId in hiddenBucketIds,
                    isUserCreated = false,
                )
            }
            .sortedByDescending { album ->
                album.photos.maxOfOrNull { it.dateTakenMs } ?: 0L
            }
            .toMutableList()

        val existingNamesLower = grouped.map { it.name.lowercase() }.toSet()
        val emptyCreated = createdFolderNames
            .map { sanitizeFolderName(it) }
            .filter { it.isNotEmpty() && it.lowercase() !in existingNamesLower }
            .sortedBy { it.lowercase() }
            .map { folderName ->
                val synId = syntheticBucketId(folderName)
                AlbumFolder(
                    bucketId = synId,
                    name = folderName,
                    photos = emptyList(),
                    isHidden = synId in hiddenBucketIds,
                    isUserCreated = true,
                )
            }

        val combined = emptyCreated + grouped
        return if (showHidden) combined else combined.filterNot { it.isHidden }
    }

    private fun sortFolderPhotos(
        photos: List<PhotoItem>,
        field: FolderSortField,
        ascending: Boolean,
    ): List<PhotoItem> {
        if (photos.size <= 1) return photos
        val comparator = Comparator<PhotoItem> { a, b ->
            val cmp = when (field) {
                FolderSortField.DATE_TAKEN -> {
                    val ta = if (a.dateTakenMs > 0L) a.dateTakenMs else a.dateModifiedSec * 1000L
                    val tb = if (b.dateTakenMs > 0L) b.dateTakenMs else b.dateModifiedSec * 1000L
                    ta.compareTo(tb)
                }
                FolderSortField.DATE_MODIFIED -> {
                    val ma = if (a.dateModifiedSec > 0L) a.dateModifiedSec else a.dateTakenMs / 1000L
                    val mb = if (b.dateModifiedSec > 0L) b.dateModifiedSec else b.dateTakenMs / 1000L
                    ma.compareTo(mb)
                }
                FolderSortField.NAME -> compareNaturalIgnoreCase(a.displayName, b.displayName)
            }
            val directed = if (ascending) cmp else -cmp
            if (directed != 0) directed else {
                val nameFallback = compareNaturalIgnoreCase(a.displayName, b.displayName)
                if (nameFallback != 0) nameFallback else a.id.compareTo(b.id)
            }
        }
        return photos.sortedWith(comparator)
    }

    private fun compareNaturalIgnoreCase(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val la = a.length
        val lb = b.length
        while (ia < la && ib < lb) {
            val ca = a[ia]
            val cb = b[ib]
            if (ca.isDigit() && cb.isDigit()) {
                var ea = ia
                while (ea < la && a[ea].isDigit()) ea++
                var eb = ib
                while (eb < lb && b[eb].isDigit()) eb++
                val segA = a.substring(ia, ea).trimStart('0').ifEmpty { "0" }
                val segB = b.substring(ib, eb).trimStart('0').ifEmpty { "0" }
                val lenCmp = segA.length.compareTo(segB.length)
                if (lenCmp != 0) return lenCmp
                val valCmp = segA.compareTo(segB)
                if (valCmp != 0) return valCmp
                val rawLenCmp = (ea - ia).compareTo(eb - ib)
                if (rawLenCmp != 0) return rawLenCmp
                ia = ea
                ib = eb
            } else {
                val charCmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (charCmp != 0) return charCmp
                ia++
                ib++
            }
        }
        return la.compareTo(lb)
    }

    fun buildPhotoItemFromExternalUri(uri: Uri): PhotoItem {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "External Media"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx)
                }
            }
        }
        val mime = context.contentResolver.getType(uri) ?: "image/*"
        val isVideo = mime.startsWith("video/") ||
            displayName.endsWith(".mkv", ignoreCase = true) ||
            displayName.endsWith(".mp4", ignoreCase = true) ||
            displayName.endsWith(".webm", ignoreCase = true) ||
            displayName.endsWith(".mov", ignoreCase = true) ||
            displayName.endsWith(".avi", ignoreCase = true)
        val rawExt = if (isVideo) null else RawSupport.extractRawExtension(displayName, mime)
        val now = System.currentTimeMillis()
        return PhotoItem(
            id = uri.toString().hashCode().toLong(),
            uri = uri,
            displayName = displayName,
            mimeType = mime,
            dateTakenMs = now,
            dateModifiedSec = now / 1000L,
            sizeBytes = sizeBytes,
            width = 0,
            height = 0,
            bucketId = -1L,
            bucketName = "External",
            relativePath = null,
            isRaw = rawExt != null,
            rawExtension = rawExt,
            dateGroupLabel = newDateHeaderFmt().format(Date(now)),
            isVideo = isVideo,
            durationMs = 0L,
        )
    }

    /**
     * Queries MediaStore directly for a single image URI (e.g. immediately after saving an edited copy)
     * so we get its real _ID, bucketId, dimensions, relativePath, and timestamps without waiting for a full rescan.
     */
    fun queryPhotoByUri(uri: Uri): PhotoItem? {
        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.MIME_TYPE)
            add(MediaStore.Images.Media.DATE_TAKEN)
            add(MediaStore.Images.Media.DATE_MODIFIED)
            add(MediaStore.Images.Media.SIZE)
            add(MediaStore.Images.Media.WIDTH)
            add(MediaStore.Images.Media.HEIGHT)
            add(MediaStore.Images.Media.BUCKET_ID)
            add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.RELATIVE_PATH)
            }
            add(MediaStore.Images.Media.DATE_ADDED)
        }.toTypedArray()

        return runCatching {
            val nowMs = System.currentTimeMillis()
            val dateFmt = newDateHeaderFmt()
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val colId = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                val colName = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val colMime = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                val colDateTaken = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                val colDateMod = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                val colDateAdded = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val colSize = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val colWidth = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
                val colHeight = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
                val colBucketId = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
                val colBucketName = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val colRelPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else -1

                val id = if (colId >= 0 && !cursor.isNull(colId)) {
                    cursor.getLong(colId)
                } else {
                    uri.lastPathSegment?.toLongOrNull() ?: uri.toString().hashCode().toLong()
                }
                val name = if (colName >= 0 && !cursor.isNull(colName)) cursor.getString(colName) else "IMG_$id"
                val mime = if (colMime >= 0 && !cursor.isNull(colMime)) cursor.getString(colMime) else "image/*"
                val rawDateTaken = if (colDateTaken >= 0 && !cursor.isNull(colDateTaken)) cursor.getLong(colDateTaken) else 0L
                val rawDateMod = if (colDateMod >= 0 && !cursor.isNull(colDateMod)) cursor.getLong(colDateMod) else 0L
                val rawDateAdded = if (colDateAdded >= 0 && !cursor.isNull(colDateAdded)) cursor.getLong(colDateAdded) else 0L
                val size = if (colSize >= 0 && !cursor.isNull(colSize)) cursor.getLong(colSize) else 0L
                val width = if (colWidth >= 0 && !cursor.isNull(colWidth)) cursor.getInt(colWidth) else 0
                val height = if (colHeight >= 0 && !cursor.isNull(colHeight)) cursor.getInt(colHeight) else 0
                val bucketId = if (colBucketId >= 0 && !cursor.isNull(colBucketId)) cursor.getLong(colBucketId) else 0L
                val bucketName = if (colBucketName >= 0 && !cursor.isNull(colBucketName)) cursor.getString(colBucketName) else "Photo"
                val relPath = if (colRelPath >= 0 && !cursor.isNull(colRelPath)) cursor.getString(colRelPath) else null

                val effectiveMs = when {
                    rawDateTaken > 100_000_000_000L -> rawDateTaken
                    rawDateTaken > 0L -> rawDateTaken * 1000L
                    rawDateMod > 0L -> if (rawDateMod > 100_000_000_000L) rawDateMod else rawDateMod * 1000L
                    rawDateAdded > 0L -> if (rawDateAdded > 100_000_000_000L) rawDateAdded else rawDateAdded * 1000L
                    else -> nowMs
                }
                val effectiveModSec = when {
                    rawDateMod > 100_000_000_000L -> rawDateMod / 1000L
                    rawDateMod > 0L -> rawDateMod
                    else -> effectiveMs / 1000L
                }
                val rawExt = RawSupport.extractRawExtension(name, mime)
                PhotoItem(
                    id = id,
                    uri = uri,
                    displayName = name,
                    mimeType = mime,
                    dateTakenMs = effectiveMs,
                    dateModifiedSec = effectiveModSec,
                    sizeBytes = size,
                    width = width,
                    height = height,
                    bucketId = bucketId,
                    bucketName = bucketName,
                    relativePath = relPath,
                    isRaw = rawExt != null,
                    rawExtension = rawExt,
                    dateGroupLabel = dateFmt.format(Date(effectiveMs)),
                    isVideo = false,
                    durationMs = 0L,
                )
            }
        }.getOrNull()
    }

    fun canManageMediaSilently(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && MediaStore.canManageMedia(context)

    private fun areAllOwnedByApp(uris: List<Uri>): Boolean {
        val pkg = context.packageName
        val projection = arrayOf(MediaStore.MediaColumns.OWNER_PACKAGE_NAME)
        return uris.all { uri ->
            val owner = runCatching {
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()
            owner == pkg
        }
    }

    fun needsSystemDeleteConfirmation(uris: List<Uri>): Boolean {
        if (uris.isEmpty()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        if (canManageMediaSilently()) return false
        return !areAllOwnedByApp(uris)
    }

    suspend fun deletePhotos(uris: List<Uri>): DeleteResult = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext DeleteResult.Deleted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !areAllOwnedByApp(uris)) {
            // Per Android 12+ MediaProvider docs, MANAGE_MEDIA suppresses the confirmation dialog
            // on MediaStore.createDeleteRequest(), whereas ContentResolver.delete() still throws
            // RecoverableSecurityException for files owned by other apps.
            return@withContext runCatching {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, uris)
                DeleteResult.RequiresConfirmation(pi.intentSender)
            }.getOrElse { err ->
                DeleteResult.Error(err.localizedMessage ?: "Delete request failed")
            }
        }
        try {
            var deleted = 0
            for (u in uris) {
                deleted += context.contentResolver.delete(u, null, null)
            }
            if (deleted > 0) DeleteResult.Deleted
            else DeleteResult.Error("Could not delete selected files")
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                DeleteResult.RequiresConfirmation(sec.userAction.actionIntent.intentSender)
            } else {
                DeleteResult.Error(sec.localizedMessage ?: "Permission denied")
            }
        } catch (t: Throwable) {
            DeleteResult.Error(t.localizedMessage ?: "Delete failed")
        }
    }

    data class SavedPhotoResult(
        val uri: Uri,
        val folderLabel: String,
    )

    suspend fun saveBitmapToGallery(
        bitmap: Bitmap,
        sourceName: String,
        format: ExportFormat,
        jpegQuality: Int = 95,
    ): Result<Uri> = saveBitmapToFolder(
        bitmap = bitmap,
        sourceName = sourceName,
        format = format,
        sourceRelativePath = null,
        sourceBucketName = null,
        sourceUri = null,
        jpegQuality = jpegQuality,
    ).map { it.uri }

    suspend fun saveBitmapToFolder(
        bitmap: Bitmap,
        sourceName: String,
        format: ExportFormat,
        sourceRelativePath: String?,
        sourceBucketName: String?,
        sourceUri: Uri?,
        jpegQuality: Int = 95,
    ): Result<SavedPhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseName = sourceName.substringBeforeLast('.').ifBlank { "Photo" }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "${baseName}_edit_${stamp}.${format.extension}"
            val resolver = context.contentResolver
            val defaultRel = "${Environment.DIRECTORY_PICTURES}/Photo/"

            val compressFmt = when (format) {
                ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ExportFormat.PNG_LOSSLESS -> Bitmap.CompressFormat.PNG
            }
            val quality = if (format == ExportFormat.JPEG) jpegQuality.coerceIn(85, 100) else 100

            // Ensure explicit sRGB color space for consistent cross-device rendering
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.colorSpace == null) {
                runCatching { bitmap.setColorSpace(ColorSpace.get(ColorSpace.Named.SRGB)) }
            }

            // Preserve Ultra HDR GainMap on API 34+ (never let ExifInterface rewrite strip MPF GainMap trailer)
            val hasGainmap = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                runCatching { bitmap.hasGainmap() }.getOrDefault(false)

            var tempJpegFile: File? = null
            try {
                val useTempExifFile = format == ExportFormat.JPEG && !hasGainmap
                if (useTempExifFile) {
                    tempJpegFile = runCatching {
                        val tmp = File.createTempFile("export_", ".jpg", context.cacheDir)
                        BufferedOutputStream(FileOutputStream(tmp), 64 * 1024).use { bos ->
                            check(bitmap.compress(compressFmt, quality, bos)) { "Bitmap compression failed" }
                            bos.flush()
                        }
                        preserveExifToJpeg(
                            sourceUri = sourceUri,
                            targetJpeg = tmp,
                            width = bitmap.width,
                            height = bitmap.height,
                        )
                        tmp
                    }.getOrNull()
                }

                val writeToOutput: (java.io.OutputStream) -> Unit = { rawOut ->
                    val tmp = tempJpegFile
                    if (tmp != null && tmp.exists() && tmp.length() > 0L) {
                        FileInputStream(tmp).use { fis ->
                            BufferedOutputStream(rawOut, 64 * 1024).use { bos ->
                                fis.copyTo(bos, bufferSize = 64 * 1024)
                                bos.flush()
                            }
                        }
                    } else {
                        BufferedOutputStream(rawOut, 64 * 1024).use { bos ->
                            check(bitmap.compress(compressFmt, quality, bos)) { "Bitmap compression failed" }
                            bos.flush()
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolvedRel = resolveRelativePathQ(sourceRelativePath, sourceUri)
                    val candidates = buildList {
                        if (!resolvedRel.isNullOrBlank()) add(resolvedRel)
                        val safeBucket = sourceBucketName?.let(::sanitizeFolderName).orEmpty()
                        if (safeBucket.isNotEmpty() && !safeBucket.equals("Photo", ignoreCase = true)) {
                            val bucketRel = "${Environment.DIRECTORY_PICTURES}/$safeBucket/"
                            if (bucketRel != resolvedRel) add(bucketRel)
                        }
                        if (defaultRel != resolvedRel) add(defaultRel)
                    }.distinct()

                    var inserted: Uri? = null
                    var usedRel = defaultRel
                    var lastError: Throwable? = null
                    val nowMs = System.currentTimeMillis()
                    val nowSec = nowMs / 1000L
                    for (candidate in candidates) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                            put(MediaStore.Images.Media.RELATIVE_PATH, candidate)
                            put(MediaStore.Images.Media.DATE_TAKEN, nowMs)
                            put(MediaStore.Images.Media.DATE_MODIFIED, nowSec)
                            put(MediaStore.Images.Media.DATE_ADDED, nowSec)
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val attempt = runCatching {
                            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        }
                        val uri = attempt.getOrNull()
                        if (uri != null) {
                            inserted = uri
                            usedRel = candidate
                            break
                        } else {
                            lastError = attempt.exceptionOrNull()
                        }
                    }

                    val targetUri = inserted ?: throw (lastError ?: IllegalStateException("Failed to create MediaStore entry"))
                    try {
                        resolver.openOutputStream(targetUri)?.use(writeToOutput)
                            ?: error("Cannot open output stream")

                        val finalizeNowMs = System.currentTimeMillis()
                        val clearPending = ContentValues().apply {
                            put(MediaStore.Images.Media.IS_PENDING, 0)
                            put(MediaStore.Images.Media.DATE_TAKEN, finalizeNowMs)
                            put(MediaStore.Images.Media.DATE_MODIFIED, finalizeNowMs / 1000L)
                        }
                        resolver.update(targetUri, clearPending, null, null)
                        runCatching { resolver.notifyChange(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null) }
                    } catch (t: Throwable) {
                        runCatching { resolver.delete(targetUri, null, null) }
                        throw t
                    }
                    SavedPhotoResult(
                        uri = targetUri,
                        folderLabel = usedRel.trimEnd('/'),
                    )
                } else {
                    val origDir = resolveLegacyDir(sourceUri)
                    val targetDir = if (origDir != null && (origDir.exists() || origDir.mkdirs()) && origDir.canWrite()) {
                        origDir
                    } else {
                        File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                            "Photo"
                        ).apply { if (!exists()) mkdirs() }
                    }
                    val outFile = File(targetDir, fileName)
                    val nowMs = System.currentTimeMillis()
                    val nowSec = nowMs / 1000L
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                        put(MediaStore.Images.Media.DATA, outFile.absolutePath)
                        put(MediaStore.Images.Media.DATE_TAKEN, nowMs)
                        put(MediaStore.Images.Media.DATE_MODIFIED, nowSec)
                        put(MediaStore.Images.Media.DATE_ADDED, nowSec)
                    }
                    val inserted = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Failed to create MediaStore entry")
                    resolver.openOutputStream(inserted)?.use(writeToOutput)
                        ?: error("Cannot open output stream")
                    runCatching {
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(outFile.absolutePath),
                            arrayOf(format.mimeType),
                            null,
                        )
                    }
                    runCatching { resolver.notifyChange(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, null) }

                    val rootPath = Environment.getExternalStorageDirectory().absolutePath
                    val label = targetDir.absolutePath
                        .removePrefix(rootPath)
                        .trimStart('/')
                        .ifBlank { "${Environment.DIRECTORY_PICTURES}/Photo" }
                    SavedPhotoResult(uri = inserted, folderLabel = label)
                }
            } finally {
                runCatching { tempJpegFile?.delete() }
            }
        }
    }

    private fun preserveExifToJpeg(
        sourceUri: Uri?,
        targetJpeg: File,
        width: Int,
        height: Int,
    ) {
        runCatching {
            val destExif = ExifInterface(targetJpeg.absolutePath)
            // Always stamp upright orientation and exact output dimensions + sRGB color space
            destExif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString(),
            )
            destExif.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
            destExif.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
            destExif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
            destExif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
            destExif.setAttribute(ExifInterface.TAG_COLOR_SPACE, "1") // sRGB

            val exifNow = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date())
            destExif.setAttribute(ExifInterface.TAG_DATETIME, exifNow)

            if (sourceUri != null) {
                val srcExif = runCatching {
                    context.contentResolver.openInputStream(sourceUri)?.use { ExifInterface(it) }
                }.getOrNull()
                if (srcExif != null) {
                    val tagsToCopy = listOf(
                        ExifInterface.TAG_MAKE,
                        ExifInterface.TAG_MODEL,
                        ExifInterface.TAG_LENS_MAKE,
                        ExifInterface.TAG_LENS_MODEL,
                        ExifInterface.TAG_FOCAL_LENGTH,
                        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
                        ExifInterface.TAG_F_NUMBER,
                        ExifInterface.TAG_EXPOSURE_TIME,
                        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                        ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
                        ExifInterface.TAG_EXPOSURE_MODE,
                        ExifInterface.TAG_EXPOSURE_PROGRAM,
                        ExifInterface.TAG_WHITE_BALANCE,
                        ExifInterface.TAG_FLASH,
                        ExifInterface.TAG_METERING_MODE,
                        ExifInterface.TAG_GPS_LATITUDE,
                        ExifInterface.TAG_GPS_LATITUDE_REF,
                        ExifInterface.TAG_GPS_LONGITUDE,
                        ExifInterface.TAG_GPS_LONGITUDE_REF,
                        ExifInterface.TAG_GPS_ALTITUDE,
                        ExifInterface.TAG_GPS_ALTITUDE_REF,
                        ExifInterface.TAG_ARTIST,
                        ExifInterface.TAG_COPYRIGHT,
                    )
                    for (tag in tagsToCopy) {
                        val value = srcExif.getAttribute(tag)
                        if (!value.isNullOrBlank()) {
                            destExif.setAttribute(tag, value)
                        }
                    }
                }
            }
            destExif.saveAttributes()
        }
    }

    private fun resolveRelativePathQ(sourceRelativePath: String?, sourceUri: Uri?): String? {
        val cleaned = sourceRelativePath
            ?.replace('\\', '/')
            ?.trim()
            ?.trimStart('/')
            ?.takeIf { it.isNotEmpty() }
            ?.let { if (it.endsWith("/")) it else "$it/" }
        if (cleaned != null) return cleaned

        if (sourceUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.contentResolver.query(
                    sourceUri,
                    arrayOf(MediaStore.Images.Media.RELATIVE_PATH),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) {
                        val rel = cursor.getString(0)
                            ?.replace('\\', '/')
                            ?.trim()
                            ?.trimStart('/')
                            ?.takeIf { it.isNotEmpty() }
                        if (rel != null) return if (rel.endsWith("/")) rel else "$rel/"
                    }
                }
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun resolveLegacyDir(sourceUri: Uri?): File? {
        if (sourceUri == null) return null
        return runCatching {
            context.contentResolver.query(
                sourceUri,
                arrayOf(MediaStore.Images.Media.DATA),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    val path = cursor.getString(0)
                    if (!path.isNullOrBlank()) File(path).parentFile else null
                } else null
            }
        }.getOrNull()
    }

    companion object {
        fun sanitizeFolderName(raw: String): String {
            return raw.trim()
                .replace("/", "_")
                .replace("\\", "_")
                .replace("..", "_")
                .trim()
        }
    }
}
