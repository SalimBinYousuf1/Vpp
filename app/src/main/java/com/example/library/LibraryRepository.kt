package com.example.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.BookmarkDao
import com.example.data.db.BookmarkEntity
import com.example.data.db.HistoryDao
import com.example.data.db.PlaylistDao
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistItemEntity
import com.example.data.db.SafFolderDao
import com.example.data.db.SafFolderEntity
import com.example.data.db.VideoDao
import com.example.data.db.VideoEntity
import com.example.data.db.VideoSubtitlePrefDao
import com.example.data.db.VideoSubtitlePrefEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val context: Context,
    private val videoDao: VideoDao,
    private val historyDao: HistoryDao,
    private val bookmarkDao: BookmarkDao,
    private val playlistDao: PlaylistDao,
    private val safFolderDao: SafFolderDao,
    private val videoSubtitlePrefDao: VideoSubtitlePrefDao,
    val mediaScanner: MediaScanner,
    val thumbnailManager: ThumbnailManager,
    val fileActions: FileActions
) {
    companion object {
        const val RESUME_EXPIRY_MS = 90L * 24L * 60L * 60L * 1000L
    }

    val videosFlow: Flow<List<VideoItem>> = videoDao.observeVisibleVideos().map { entities ->
        entities.map { it.toDomain() }
    }

    val foldersFlow: Flow<List<FolderGroup>> = videosFlow.map { videos ->
        videos.groupBy { it.folderPath }.map { (path, list) ->
            FolderGroup(
                path = path,
                name = list.firstOrNull()?.folderName ?: "Folder",
                videoCount = list.size,
                latestModifiedSec = list.maxOfOrNull { it.dateModifiedSec } ?: 0L
            )
        }.sortedByDescending { it.latestModifiedSec }
    }

    val playlistsFlow: Flow<List<PlaylistInfo>> = combine(
        playlistDao.observePlaylists(),
        playlistDao.observeAllPlaylistItems()
    ) { playlists, items ->
        val counts = items.groupingBy { it.playlistId }.eachCount()
        playlists.map { p ->
            PlaylistInfo(
                id = p.id,
                name = p.name,
                videoCount = counts[p.id] ?: 0,
                createdAtMs = p.createdAtMs
            )
        }
    }

    val historyFlow: Flow<List<HistoryEntry>> = combine(
        historyDao.observeHistory(),
        videosFlow
    ) { history, videos ->
        val videoMap = videos.associateBy { it.id }
        history.map { h ->
            HistoryEntry(
                id = h.id,
                videoId = h.videoId,
                playedAtMs = h.playedAtMs,
                positionMs = h.positionMs,
                durationMs = h.durationMs,
                video = videoMap[h.videoId]
            )
        }
    }

    val bookmarksFlow: Flow<List<BookmarkEntry>> = combine(
        bookmarkDao.observeAll(),
        videosFlow
    ) { bookmarks, videos ->
        val videoMap = videos.associateBy { it.id }
        bookmarks.map { b ->
            BookmarkEntry(
                id = b.id,
                videoId = b.videoId,
                positionMs = b.positionMs,
                label = b.label,
                createdAtMs = b.createdAtMs,
                video = videoMap[b.videoId]
            )
        }
    }

    fun observePlaylistEntries(playlistId: Long): Flow<List<PlaylistEntryItem>> {
        return combine(
            playlistDao.observeItemsForPlaylist(playlistId),
            videosFlow
        ) { items, videos ->
            val videoMap = videos.associateBy { it.id }
            items.map { item ->
                PlaylistEntryItem(
                    entryId = item.id,
                    playlistId = item.playlistId,
                    videoId = item.videoId,
                    position = item.position,
                    video = videoMap[item.videoId]
                )
            }
        }
    }

    suspend fun getVideoById(id: Long): VideoItem? = videoDao.getById(id)?.toDomain()

    suspend fun addSafFolder(treeUri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val displayName = doc?.name ?: treeUri.lastPathSegment ?: "Folder"
        safFolderDao.upsert(
            SafFolderEntity(
                treeUri = treeUri.toString(),
                displayName = displayName,
                addedAtMs = System.currentTimeMillis()
            )
        )
        mediaScanner.scanNow()
    }

    suspend fun expireOldResumePositions(nowMs: Long = System.currentTimeMillis()) {
        videoDao.expireOldResumePositions(nowMs - RESUME_EXPIRY_MS)
    }

    suspend fun saveResumePosition(videoId: Long, positionMs: Long, durationMs: Long, nowMs: Long = System.currentTimeMillis()) {
        val effectivePos = if (durationMs > 0L && positionMs >= (durationMs * 0.95).toLong()) {
            durationMs // marked watched (95%+ rule)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        videoDao.updateResume(videoId, effectivePos, nowMs)
    }

    suspend fun recordPlayHistory(video: VideoItem, positionMs: Long, nowMs: Long = System.currentTimeMillis()) {
        historyDao.recordPlay(
            videoId = video.id,
            playedAtMs = nowMs,
            positionMs = positionMs,
            durationMs = video.durationMs
        )
    }

    suspend fun removeHistoryItem(historyId: Long) = historyDao.deleteById(historyId)
    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun addBookmark(videoId: Long, positionMs: Long, label: String): Long {
        return bookmarkDao.insert(
            BookmarkEntity(
                videoId = videoId,
                positionMs = positionMs,
                label = label,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)
    suspend fun clearBookmarks() = bookmarkDao.clearAll()

    suspend fun createPlaylist(name: String): Long {
        return playlistDao.insertPlaylist(
            PlaylistEntity(name = name.trim(), createdAtMs = System.currentTimeMillis())
        )
    }

    suspend fun addVideosToPlaylist(playlistId: Long, videoIds: List<Long>) {
        if (videoIds.isEmpty()) return
        var pos = playlistDao.getMaxPosition(playlistId) + 1
        val items = videoIds.map { vid ->
            PlaylistItemEntity(playlistId = playlistId, videoId = vid, position = pos++)
        }
        playlistDao.insertItems(items)
    }

    suspend fun removePlaylistEntry(entryId: Long) = playlistDao.deleteItem(entryId)
    suspend fun movePlaylistEntry(entries: List<PlaylistEntryItem>, fromIdx: Int, toIdx: Int) {
        if (fromIdx !in entries.indices || toIdx !in entries.indices) return
        val mutable = entries.toMutableList()
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        mutable.forEachIndexed { idx, entry ->
            playlistDao.updateItemPosition(entry.entryId, idx)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylist(playlistId)
    suspend fun clearPlaylists() = playlistDao.clearAllPlaylists()

    suspend fun hideFromLibrary(videoId: Long) = videoDao.hideFromLibrary(videoId)
    suspend fun deleteVideoRecord(videoId: Long) = videoDao.deleteById(videoId)

    suspend fun getSubtitlePref(videoId: Long): VideoSubtitlePrefEntity? =
        videoSubtitlePrefDao.getForVideo(videoId)

    suspend fun saveSubtitlePref(videoId: Long, subtitleUri: String?, delayMs: Long) {
        videoSubtitlePrefDao.upsert(
            VideoSubtitlePrefEntity(videoId = videoId, subtitleUri = subtitleUri, delayMs = delayMs)
        )
    }

    suspend fun resolveExternalVideoUri(uri: Uri): VideoItem = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val uriStr = uri.toString()
        val existing = videoDao.getByUri(uriStr)
        if (existing != null) return@withContext existing.toDomain()

        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = c.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = c.getLong(sizeIdx)
                }
            }
        }
        val title = displayName.substringBeforeLast('.').ifBlank { displayName }
        val mime = context.contentResolver.getType(uri) ?: "video/*"
        VideoItem(
            id = -kotlin.math.abs(uriStr.hashCode().toLong()).coerceAtLeast(1L),
            uri = uriStr,
            displayName = displayName,
            title = title,
            durationMs = 0L,
            sizeBytes = sizeBytes,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            dateModifiedSec = System.currentTimeMillis() / 1000L,
            folderPath = "",
            folderName = "External",
            mimeType = mime,
            width = 0,
            height = 0,
            fps = 0f,
            codec = "",
            bitrate = 0L,
            isSaf = true
        )
    }

    fun sortVideos(videos: List<VideoItem>, field: SortField, direction: SortDirection): List<VideoItem> {
        val comparator = when (field) {
            SortField.NAME -> compareBy<VideoItem> { it.title.lowercase() }
            SortField.DATE_ADDED -> compareBy { it.dateAddedSec }
            SortField.DURATION -> compareBy { it.durationMs }
            SortField.SIZE -> compareBy { it.sizeBytes }
        }
        return if (direction == SortDirection.ASC) {
            videos.sortedWith(comparator)
        } else {
            videos.sortedWith(comparator.reversed())
        }
    }

    private fun VideoEntity.toDomain() = VideoItem(
        id = id,
        uri = uri,
        displayName = displayName,
        title = title,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateModifiedSec,
        folderPath = folderPath,
        folderName = folderName,
        mimeType = mimeType,
        width = width,
        height = height,
        fps = fps,
        codec = codec,
        bitrate = bitrate,
        luminanceBand = luminanceBand,
        isSaf = isSaf,
        lastPositionMs = lastPositionMs,
        lastPlayedAtMs = lastPlayedAtMs
    )
}
