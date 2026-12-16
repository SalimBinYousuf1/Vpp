package com.example.library

import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.media.MediaCodecList
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class SnapshotResult {
    data class Saved(val uri: Uri, val displayPath: String) : SnapshotResult()
    data object DrmBlocked : SnapshotResult()
    data object Failed : SnapshotResult()
}

sealed class MediaOperationIntent {
    data class NeedsSystemConfirm(val intentSender: IntentSender) : MediaOperationIntent()
    data object Completed : MediaOperationIntent()
    data object NeedsFolderAccess : MediaOperationIntent()
    data class Failed(val reason: String? = null) : MediaOperationIntent()
}

data class StorageStats(
    val thumbnailCount: Int = 0,
    val thumbnailBytes: Long = 0L,
    val snapshotCount: Int = 0,
    val snapshotBytes: Long = 0L,
    val subtitleCount: Int = 0,
    val subtitleBytes: Long = 0L
) {
    val totalBytes: Long get() = thumbnailBytes + snapshotBytes + subtitleBytes
}

class FileActions(
    private val context: Context,
    private val thumbnailManager: ThumbnailManager
) {
    fun subtitlesStorageDir(): File = File(context.filesDir, "subtitles").apply { mkdirs() }

    fun createShareIntent(video: VideoItem): Intent {
        val uri = Uri.parse(video.uri)
        return Intent(Intent.ACTION_SEND).apply {
            type = video.mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createOpenInAnotherAppIntent(video: VideoItem): Intent {
        val uri = Uri.parse(video.uri)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, video.mimeType.ifBlank { "video/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun readDetailedInfo(video: VideoItem): VideoDetailedInfo {
        val mime = if (video.codec.isNotBlank()) "video/${video.codec.lowercase()}" else video.mimeType
        val isHw = isHardwareDecoderAvailable(mime)
        val resText = if (video.width > 0 && video.height > 0) {
            val label = MetadataHelper.resolutionLabel(video.width, video.height)
            if (label.isNotEmpty()) "${video.width} × ${video.height} ($label)" else "${video.width} × ${video.height}"
        } else "—"
        val fpsText = if (video.fps > 0f) String.format(java.util.Locale.getDefault(), "%.1f fps", video.fps) else "—"
        return VideoDetailedInfo(
            fileName = video.displayName,
            sizeFormatted = MetadataHelper.formatFileSize(video.sizeBytes),
            resolution = resText,
            frameRate = fpsText,
            codec = video.codec.ifBlank { video.mimeType.removePrefix("video/").uppercase() },
            isHardwareDecoder = isHw,
            durationFormatted = MetadataHelper.formatDurationClock(video.durationMs),
            bitrateFormatted = MetadataHelper.formatBitrate(video.bitrate),
            path = video.folderPath
        )
    }

    fun isHardwareDecoderAvailable(mimeType: String): Boolean {
        if (mimeType.isBlank()) return true
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                !info.isEncoder &&
                    info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) } &&
                    isHardwareAcceleratedCodec(info)
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun isHardwareAcceleratedCodec(info: android.media.MediaCodecInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            info.isHardwareAccelerated
        } else {
            val name = info.name.lowercase()
            !name.startsWith("omx.google.") && !name.startsWith("c2.android.")
        }
    }

    suspend fun requestDelete(video: VideoItem): MediaOperationIntent = withContext(Dispatchers.IO) {
        val uri = Uri.parse(video.uri)
        if (video.isSaf) {
            val doc = DocumentFile.fromSingleUri(context, uri)
            return@withContext if (doc != null && runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)) {
                MediaOperationIntent.Completed
            } else {
                MediaOperationIntent.Failed()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext try {
                val pendingIntent: PendingIntent = MediaStore.createDeleteRequest(
                    context.contentResolver,
                    listOf(uri)
                )
                MediaOperationIntent.NeedsSystemConfirm(pendingIntent.intentSender)
            } catch (_: Exception) {
                MediaOperationIntent.Failed()
            }
        }
        return@withContext try {
            val deleted = context.contentResolver.delete(uri, null, null)
            if (deleted > 0) MediaOperationIntent.Completed else MediaOperationIntent.Failed()
        } catch (se: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && se is android.app.RecoverableSecurityException) {
                MediaOperationIntent.NeedsSystemConfirm(se.userAction.actionIntent.intentSender)
            } else {
                MediaOperationIntent.NeedsFolderAccess
            }
        } catch (_: Exception) {
            MediaOperationIntent.Failed()
        }
    }

    suspend fun requestRenameWritePermission(video: VideoItem): MediaOperationIntent = withContext(Dispatchers.IO) {
        if (video.isSaf) return@withContext MediaOperationIntent.Completed
        val uri = Uri.parse(video.uri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext try {
                val pending = MediaStore.createWriteRequest(
                    context.contentResolver,
                    listOf(uri)
                )
                MediaOperationIntent.NeedsSystemConfirm(pending.intentSender)
            } catch (_: Exception) {
                MediaOperationIntent.Failed()
            }
        }
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            return@withContext try {
                context.contentResolver.openFileDescriptor(uri, "rw")?.close()
                MediaOperationIntent.Completed
            } catch (se: SecurityException) {
                if (se is android.app.RecoverableSecurityException) {
                    MediaOperationIntent.NeedsSystemConfirm(se.userAction.actionIntent.intentSender)
                } else {
                    MediaOperationIntent.NeedsFolderAccess
                }
            } catch (_: Exception) {
                MediaOperationIntent.NeedsFolderAccess
            }
        }
        MediaOperationIntent.Completed
    }

    suspend fun performRename(video: VideoItem, newBaseName: String): Boolean = withContext(Dispatchers.IO) {
        val sanitized = newBaseName.trim().replace('/', '_').replace('\\', '_')
        if (sanitized.isEmpty()) return@withContext false
        val ext = video.displayName.substringAfterLast('.', "")
        val newDisplayName = if (ext.isNotEmpty() && !sanitized.endsWith(".$ext", ignoreCase = true)) {
            "$sanitized.$ext"
        } else sanitized

        val uri = Uri.parse(video.uri)
        if (video.isSaf) {
            val doc = DocumentFile.fromSingleUri(context, uri) ?: return@withContext false
            return@withContext runCatching { doc.renameTo(newDisplayName) }.getOrDefault(false)
        }
        return@withContext try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, newDisplayName)
                put(MediaStore.Video.Media.TITLE, sanitized)
            }
            context.contentResolver.update(uri, values, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    suspend fun saveSnapshot(
        bitmap: Bitmap,
        videoTitle: String,
        format: SnapshotFormat
    ): SnapshotResult = withContext(Dispatchers.IO) {
        if (isBitmapProtectedBlack(bitmap)) {
            return@withContext SnapshotResult.DrmBlocked
        }
        val safeTitle = videoTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32).ifBlank { "snapshot" }
        val fileName = "Pheran_${safeTitle}_${System.currentTimeMillis()}.${format.extension}"
        val compressFormat = if (format == SnapshotFormat.PNG) {
            Bitmap.CompressFormat.PNG
        } else {
            Bitmap.CompressFormat.JPEG
        }
        val quality = if (format == SnapshotFormat.PNG) 100 else 95

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Pheran")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext SnapshotResult.Failed
                val compressed = try {
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(compressFormat, quality, out)
                    } ?: false
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }
                if (!compressed) {
                    runCatching { resolver.delete(uri, null, null) }
                    return@withContext SnapshotResult.Failed
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                SnapshotResult.Saved(uri, "Pictures/Pheran")
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Pheran"
                ).apply { mkdirs() }
                val file = File(dir, fileName)
                val compressed = FileOutputStream(file).use { out ->
                    bitmap.compress(compressFormat, quality, out)
                }
                if (!compressed) {
                    runCatching { file.delete() }
                    return@withContext SnapshotResult.Failed
                }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(format.mimeType), null)
                SnapshotResult.Saved(Uri.fromFile(file), "Pictures/Pheran")
            }
        } catch (_: Exception) {
            SnapshotResult.Failed
        }
    }

    private fun isBitmapProtectedBlack(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return true
        val stepX = (w / 10).coerceAtLeast(1)
        val stepY = (h / 10).coerceAtLeast(1)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                if (r > 3 || g > 3 || b > 3) return false
                x += stepX
            }
            y += stepY
        }
        return true
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val thumbFiles = thumbnailManager.cacheDir.walkTopDown().filter { it.isFile }.toList()
        val thumbCount = thumbFiles.size
        val thumbBytes = thumbFiles.sumOf { it.length() }

        val subFiles = subtitlesStorageDir().walkTopDown().filter { it.isFile }.toList()
        val subCount = subFiles.size
        val subBytes = subFiles.sumOf { it.length() }

        val (snapCount, snapBytes) = queryPheranSnapshots()

        StorageStats(
            thumbnailCount = thumbCount,
            thumbnailBytes = thumbBytes,
            snapshotCount = snapCount,
            snapshotBytes = snapBytes,
            subtitleCount = subCount,
            subtitleBytes = subBytes
        )
    }

    private fun queryPheranSnapshots(): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.SIZE)
            val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            val args = arrayOf("%Pictures/Pheran%")
            runCatching {
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { c ->
                    val sizeCol = c.getColumnIndex(MediaStore.Images.Media.SIZE)
                    while (c.moveToNext()) {
                        count++
                        if (sizeCol >= 0) bytes += c.getLong(sizeCol).coerceAtLeast(0L)
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Pheran"
            )
            if (dir.exists()) {
                val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
                count = files.size
                bytes = files.sumOf { it.length() }
            }
        }
        return count to bytes
    }

    suspend fun clearCopiedSubtitles() = withContext(Dispatchers.IO) {
        subtitlesStorageDir().listFiles()?.forEach { it.deleteRecursively() }
    }

    suspend fun buildDeleteSnapshotsIntentSender(): MediaOperationIntent = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uris = mutableListOf<Uri>()
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            val args = arrayOf("%Pictures/Pheran%")
            runCatching {
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { c ->
                    val idCol = c.getColumnIndex(MediaStore.Images.Media._ID)
                    if (idCol >= 0) {
                        while (c.moveToNext()) {
                            uris.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(idCol)))
                        }
                    }
                }
            }
            if (uris.isEmpty()) return@withContext MediaOperationIntent.Completed
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return@withContext runCatching {
                    val pending = MediaStore.createDeleteRequest(context.contentResolver, uris)
                    MediaOperationIntent.NeedsSystemConfirm(pending.intentSender)
                }.getOrElse { MediaOperationIntent.Failed() }
            } else {
                uris.forEach { runCatching { context.contentResolver.delete(it, null, null) } }
                return@withContext MediaOperationIntent.Completed
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Pheran"
            )
            dir.listFiles()?.forEach { it.delete() }
            return@withContext MediaOperationIntent.Completed
        }
    }
}
