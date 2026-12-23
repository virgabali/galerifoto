package com.example

import android.app.Application
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.disk.DiskCache
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.memory.MemoryCache
import coil.request.Options
import coil.size.Dimension
import com.example.data.PhotoItem
import com.example.media.RawSupport
import kotlin.math.max

class PhotoApp : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("photo_thumb_cache"))
                    .maxSizeBytes(96L * 1024L * 1024L)
                    .build()
            }
            .components {
                add(PhotoItemFetcher.Factory(this@PhotoApp))
            }
            .build()
    }
}

private class PhotoItemFetcher(
    private val context: Context,
    private val item: PhotoItem,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val targetMax = max(
            (options.size.width as? Dimension.Pixels)?.px ?: 1280,
            (options.size.height as? Dimension.Pixels)?.px ?: 1280,
        ).coerceIn(256, 2048)

        val bmp = if (item.isVideo) {
            decodeVideoThumbnail(context, item.uri, targetMax)
        } else {
            RawSupport.decodeBitmap(
                context = context,
                uri = item.uri,
                maxDimension = targetMax,
                isSoftwareMutable = false,
                isRawHint = item.isRaw,
            )
        } ?: error("Unable to decode media: ${item.uri}")

        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bmp),
            isSampled = true,
            dataSource = DataSource.DISK,
        )
    }

    private fun decodeVideoThumbnail(
        context: Context,
        uri: android.net.Uri,
        maxDimension: Int,
    ): android.graphics.Bitmap {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val loaded = runCatching {
                context.contentResolver.loadThumbnail(
                    uri,
                    android.util.Size(maxDimension.coerceAtMost(512), maxDimension.coerceAtMost(512)),
                    null,
                )
            }.getOrNull()
            if (loaded != null) return loaded
        }
        val retriever = android.media.MediaMetadataRetriever()
        val retrieved = try {
            runCatching { retriever.setDataSource(context, uri) }.getOrNull() ?: runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    retriever.setDataSource(pfd.fileDescriptor)
                }
            }.getOrNull()
            retriever.getFrameAtTime(1_000_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        return retrieved ?: createFallbackVideoThumbnail()
    }

    private fun createFallbackVideoThumbnail(): android.graphics.Bitmap {
        val size = 256
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                android.graphics.Color.rgb(24, 34, 48),
                android.graphics.Color.rgb(12, 18, 28),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val circlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(140, 255, 255, 255)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 5f
        }
        val cx = size / 2f
        val cy = size / 2f
        canvas.drawCircle(cx, cy, 38f, circlePaint)

        val playPath = android.graphics.Path().apply {
            moveTo(cx - 12f, cy - 20f)
            lineTo(cx + 22f, cy)
            lineTo(cx - 12f, cy + 20f)
            close()
        }
        val playPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(220, 255, 255, 255)
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawPath(playPath, playPaint)
        return bmp
    }

    class Factory(private val context: Context) : Fetcher.Factory<PhotoItem> {
        override fun create(data: PhotoItem, options: Options, imageLoader: ImageLoader): Fetcher {
            return PhotoItemFetcher(context, data, options)
        }
    }
}
