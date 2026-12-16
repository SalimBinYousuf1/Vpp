package com.example.library

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.SafFolderDao
import com.example.data.db.VideoDao
import com.example.data.db.VideoEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class ScanProgress(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0
)

class MediaScanner(
    private val context: Context,
    private val videoDao: VideoDao,
    private val safFolderDao: SafFolderDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var scanJob: Job? = null
    private var observerRegistered = false

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            triggerScan()
        }
    }

    fun hasMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun registerObserverIfPermitted() {
        if (!observerRegistered && hasMediaPermission()) {
            try {
                context.contentResolver.registerContentObserver(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    true,
                    contentObserver
                )
                observerRegistered = true
            } catch (_: SecurityException) {
            }
        }
    }

    fun unregisterObserver() {
        if (observerRegistered) {
            runCatching { context.contentResolver.unregisterContentObserver(contentObserver) }
            observerRegistered = false
        }
    }

    fun triggerScan() {
        scanJob?.cancel()
        scanJob = scope.launch {
            scanInternal()
        }
    }

    suspend fun scanNow(): Int = withContext(Dispatchers.IO) {
        scanInternal()
    }

    private suspend fun scanInternal(): Int {
        registerObserverIfPermitted()
        _scanProgress.value = ScanProgress(isScanning = true, scannedCount = 0)
        val existingMap = videoDao.getAllVideosIncludingHiddenOnce().associateBy { it.id }
        val discoveredIds = HashSet<Long>()
        var totalScanned = 0

        try {
            if (hasMediaPermission()) {
                totalScanned += scanMediaStore(existingMap, discoveredIds)
            }
            totalScanned += scanSafFolders(existingMap, discoveredIds)

            // Remove entries that no longer exist on the device
            val staleIds = existingMap.keys.filter { it !in discoveredIds }
            if (staleIds.isNotEmpty()) {
                staleIds.chunked(200).forEach { chunk ->
                    videoDao.deleteByIds(chunk)
                }
            }
        } finally {
            _scanProgress.value = ScanProgress(isScanning = false, scannedCount = totalScanned)
        }
        return totalScanned
    }

    private suspend fun scanMediaStore(
        existingMap: Map<Long, VideoEntity>,
        discoveredIds: MutableSet<Long>
    ): Int {
        val resolver = context.contentResolver
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val batch = ArrayList<VideoEntity>(200)
        var count = 0

        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                if (idCol < 0) return 0
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val addedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) ?: "Video" else "Video"
                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                    val title = rawTitle?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.')
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateAdded = if (addedCol >= 0) cursor.getLong(addedCol) else 0L
                    val dateModified = if (modCol >= 0) cursor.getLong(modCol) else 0L
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/*" else "video/*"
                    var width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                    var height = if (heightCol >= 0) cursor.getInt(heightCol) else 0

                    val (folderPath, folderName) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val rel = (if (relPathCol >= 0) cursor.getString(relPathCol) else null)
                            ?.trimEnd('/') ?: "Movies"
                        val bucket = (if (bucketCol >= 0) cursor.getString(bucketCol) else null)
                            ?: rel.substringAfterLast('/').ifBlank { "Device" }
                        rel to bucket
                    } else {
                        val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                        val parent = filePath?.let { File(it).parent } ?: "Movies"
                        val name = File(parent).name.ifBlank { "Device" }
                        parent to name
                    }

                    discoveredIds.add(id)
                    val cached = existingMap[id]
                    val entity = if (cached != null && cached.dateModifiedSec == dateModified && cached.width > 0) {
                        cached.copy(
                            uri = uri,
                            displayName = displayName,
                            title = title,
                            durationMs = if (durationMs > 0L) durationMs else cached.durationMs,
                            sizeBytes = sizeBytes,
                            folderPath = folderPath,
                            folderName = folderName,
                            mimeType = mimeType
                        )
                    } else {
                        val probed = probeMediaDetails(Uri.parse(uri), durationMs)
                        if (width <= 0) width = probed.width
                        if (height <= 0) height = probed.height
                        VideoEntity(
                            id = id,
                            uri = uri,
                            displayName = displayName,
                            title = title,
                            durationMs = if (durationMs > 0L) durationMs else probed.durationMs,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateAdded,
                            dateModifiedSec = dateModified,
                            folderPath = folderPath,
                            folderName = folderName,
                            mimeType = mimeType,
                            width = width,
                            height = height,
                            fps = probed.fps,
                            codec = probed.codec,
                            bitrate = probed.bitrate,
                            luminanceBand = probed.luminanceBand,
                            isSaf = false,
                            lastPositionMs = cached?.lastPositionMs ?: 0L,
                            lastPlayedAtMs = cached?.lastPlayedAtMs ?: 0L,
                            isHiddenFromLibrary = cached?.isHiddenFromLibrary ?: false
                        )
                    }

                    batch.add(entity)
                    count++
                    if (batch.size >= 200) {
                        videoDao.upsertAll(batch.toList())
                        batch.clear()
                        _scanProgress.value = ScanProgress(isScanning = true, scannedCount = count)
                    }
                }
                if (batch.isNotEmpty()) {
                    videoDao.upsertAll(batch.toList())
                    batch.clear()
                    _scanProgress.value = ScanProgress(isScanning = true, scannedCount = count)
                }
            }
        } catch (_: Exception) {
        }
        return count
    }

    private suspend fun scanSafFolders(
        existingMap: Map<Long, VideoEntity>,
        discoveredIds: MutableSet<Long>
    ): Int {
        val folders = safFolderDao.getAllOnce()
        if (folders.isEmpty()) return 0

        var count = 0
        val batch = ArrayList<VideoEntity>(100)
        for (folder in folders) {
            runCatching {
                val treeUri = Uri.parse(folder.treeUri)
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching
                if (!rootDoc.exists() || !rootDoc.canRead()) return@runCatching

                val files = collectVideoDocuments(rootDoc, maxDepth = 4)
                for (doc in files) {
                    val uriStr = doc.uri.toString()
                    val safId = -abs(uriStr.hashCode().toLong()).coerceAtLeast(1L)
                    val displayName = doc.name ?: "Video"
                    val title = displayName.substringBeforeLast('.')
                    val dateMod = doc.lastModified() / 1000L
                    val sizeBytes = doc.length()
                    val mimeType = doc.type ?: "video/*"

                    discoveredIds.add(safId)
                    val cached = existingMap[safId]
                    val entity = if (cached != null && cached.dateModifiedSec == dateMod && cached.width > 0) {
                        cached.copy(
                            displayName = displayName,
                            title = title,
                            sizeBytes = sizeBytes,
                            folderName = folder.displayName,
                            folderPath = folder.treeUri
                        )
                    } else {
                        val probed = probeMediaDetails(doc.uri, 0L)
                        VideoEntity(
                            id = safId,
                            uri = uriStr,
                            displayName = displayName,
                            title = title,
                            durationMs = probed.durationMs,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateMod,
                            dateModifiedSec = dateMod,
                            folderPath = folder.treeUri,
                            folderName = folder.displayName,
                            mimeType = mimeType,
                            width = probed.width,
                            height = probed.height,
                            fps = probed.fps,
                            codec = probed.codec,
                            bitrate = probed.bitrate,
                            luminanceBand = probed.luminanceBand,
                            isSaf = true,
                            lastPositionMs = cached?.lastPositionMs ?: 0L,
                            lastPlayedAtMs = cached?.lastPlayedAtMs ?: 0L,
                            isHiddenFromLibrary = cached?.isHiddenFromLibrary ?: false
                        )
                    }
                    batch.add(entity)
                    count++
                    if (batch.size >= 100) {
                        videoDao.upsertAll(batch.toList())
                        batch.clear()
                    }
                }
            }
        }
        if (batch.isNotEmpty()) {
            videoDao.upsertAll(batch.toList())
        }
        return count
    }

    private fun collectVideoDocuments(
        dir: DocumentFile,
        maxDepth: Int,
        visitedUris: MutableSet<String> = HashSet()
    ): List<DocumentFile> {
        if (maxDepth < 0) return emptyList()
        val dirKey = dir.uri.toString()
        if (!visitedUris.add(dirKey)) return emptyList()
        val result = mutableListOf<DocumentFile>()
        val children = runCatching { dir.listFiles() }.getOrElse { emptyArray() }
        for (child in children) {
            if (child.isDirectory) {
                result.addAll(collectVideoDocuments(child, maxDepth - 1, visitedUris))
            } else if (child.isFile) {
                val mime = child.type ?: ""
                val ext = child.name?.substringAfterLast('.', "")?.lowercase().orEmpty()
                if (mime.startsWith("video/") || ext in VIDEO_EXTENSIONS) {
                    result.add(child)
                }
            }
        }
        return result
    }

    private data class ProbedMedia(
        val width: Int = 0,
        val height: Int = 0,
        val durationMs: Long = 0L,
        val fps: Float = 0f,
        val codec: String = "",
        val bitrate: Long = 0L,
        val luminanceBand: Int = 1
    )

    private fun probeMediaDetails(uri: Uri, knownDurationMs: Long): ProbedMedia {
        var width = 0
        var height = 0
        var durationMs = knownDurationMs
        var fps = 0f
        var codec = ""
        var bitrate = 0L
        var luminanceBand = 1

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            if (durationMs <= 0L) {
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val frameCount = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toFloatOrNull()
                if (frameCount != null && durationMs > 0L) {
                    fps = (frameCount * 1000f) / durationMs.toFloat()
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val captureRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull()
                if (captureRate != null && captureRate > 0f && fps <= 0f) {
                    fps = captureRate
                }
            }

            // Sample luminance from first 5 seconds to calibrate scrim strength (Section 4.6)
            val sampleTimeUs = if (durationMs > 2000L) 2_000_000L else (durationMs * 500L)
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(sampleTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 64, 36)
            } else {
                retriever.getFrameAtTime(sampleTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
            if (frame != null) {
                luminanceBand = computeLuminanceBand(frame)
                frame.recycle()
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        // Read precise fps and MIME codec via MediaExtractor
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    codec = mime.removePrefix("video/").uppercase()
                    if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        val f = runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }
                            .getOrElse { runCatching { format.getFloat(MediaFormat.KEY_FRAME_RATE) }.getOrDefault(0f) }
                        if (f > 0f) fps = f
                    }
                    if (width <= 0 && format.containsKey(MediaFormat.KEY_WIDTH)) {
                        width = format.getInteger(MediaFormat.KEY_WIDTH)
                    }
                    if (height <= 0 && format.containsKey(MediaFormat.KEY_HEIGHT)) {
                        height = format.getInteger(MediaFormat.KEY_HEIGHT)
                    }
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { extractor.release() }
        }

        return ProbedMedia(
            width = width,
            height = height,
            durationMs = durationMs,
            fps = fps,
            codec = codec,
            bitrate = bitrate,
            luminanceBand = luminanceBand
        )
    }

    private fun computeLuminanceBand(bitmap: android.graphics.Bitmap): Int {
        var sum = 0.0
        var samples = 0
        val stepX = (bitmap.width / 8).coerceAtLeast(1)
        val stepY = (bitmap.height / 6).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
                samples++
                x += stepX
            }
            y += stepY
        }
        val avg = if (samples > 0) sum / samples else 0.5
        return when {
            avg < 0.30 -> 0 // Dark scene
            avg > 0.68 -> 2 // Bright scene -> stronger scrim
            else -> 1
        }
    }

    companion object {
        private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mov", "mkv", "webm", "3gp", "ts", "mpg", "mpeg", "avi")
    }
}
