package com.example.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import coil.ImageLoader
import coil.decode.DataSource
import coil.disk.DiskCache
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VideoThumbnailRequest(
    val uri: String,
    val durationMs: Long
)

class VideoThumbnailFetcher(
    private val context: Context,
    private val data: VideoThumbnailRequest
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(data.uri)
        val bitmap = loadViaContentResolver(uri) ?: loadViaRetriever(uri)
        bitmap?.let {
            DrawableResult(
                drawable = BitmapDrawable(context.resources, it),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }
    }

    private fun loadViaContentResolver(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            context.contentResolver.loadThumbnail(uri, Size(480, 270), null)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadViaRetriever(uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durMs = if (data.durationMs > 0L) {
                data.durationMs
            } else {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
            // 10% into the video, or 2 seconds for short clips
            val targetMs = if (durMs in 1L..20_000L) minOf(2000L, durMs / 2L) else (durMs * 0.10).toLong()
            val targetUs = targetMs.coerceAtLeast(0L) * 1000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    targetUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    480,
                    270
                )
            } else {
                retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    class Factory(private val context: Context) : Fetcher.Factory<VideoThumbnailRequest> {
        override fun create(
            data: VideoThumbnailRequest,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = VideoThumbnailFetcher(context, data)
    }
}

class ThumbnailManager(private val context: Context) {

    val cacheDir: File
        get() = File(context.cacheDir, "thumbnails").apply { mkdirs() }

    @Volatile
    private var currentLimitMb: Int = 300

    @Volatile
    private var imageLoader: ImageLoader = buildLoader(300)

    fun getCurrentImageLoader(): ImageLoader = imageLoader

    @Synchronized
    fun getImageLoader(limitMb: Int): ImageLoader {
        if (limitMb != currentLimitMb) {
            currentLimitMb = limitMb
            imageLoader = buildLoader(limitMb)
        }
        return imageLoader
    }

    @Synchronized
    fun enforceCacheLimit(limitMb: Int) {
        currentLimitMb = limitMb
        imageLoader = buildLoader(limitMb)
        val maxBytes = limitMb.toLong() * 1024L * 1024L
        if (maxBytes <= 0L) {
            clearCache()
            return
        }
        val files = cacheDir.walkTopDown().filter { it.isFile }.sortedBy { it.lastModified() }.toList()
        var total = files.sumOf { it.length() }
        for (file in files) {
            if (total <= maxBytes) break
            val len = file.length()
            if (file.delete()) {
                total -= len
            }
        }
    }

    private fun buildLoader(limitMb: Int): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(VideoThumbnailFetcher.Factory(context))
            }
            .apply {
                if (limitMb > 0) {
                    diskCache {
                        DiskCache.Builder()
                            .directory(cacheDir)
                            .maxSizeBytes(limitMb.toLong() * 1024L * 1024L)
                            .build()
                    }
                } else {
                    diskCache(null)
                }
            }
            .crossfade(true)
            .build()
    }

    fun cacheUsageBytes(): Long {
        return cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        runCatching { imageLoader.memoryCache?.clear() }
    }
}
