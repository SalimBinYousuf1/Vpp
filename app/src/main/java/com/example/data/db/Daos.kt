package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos WHERE isHiddenFromLibrary = 0 ORDER BY dateAddedSec DESC")
    fun observeVisibleVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isHiddenFromLibrary = 0")
    suspend fun getAllVisibleVideosOnce(): List<VideoEntity>

    @Query("SELECT * FROM videos")
    suspend fun getAllVideosIncludingHiddenOnce(): List<VideoEntity>

    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VideoEntity?

    @Query("SELECT * FROM videos WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<VideoEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(videos: List<VideoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(video: VideoEntity)

    @Query("UPDATE videos SET lastPositionMs = :positionMs, lastPlayedAtMs = :playedAtMs WHERE id = :videoId")
    suspend fun updateResume(videoId: Long, positionMs: Long, playedAtMs: Long)

    @Query("UPDATE videos SET isHiddenFromLibrary = 1 WHERE id = :videoId")
    suspend fun hideFromLibrary(videoId: Long)

    @Query("UPDATE videos SET isHiddenFromLibrary = 0")
    suspend fun unhideAll()

    @Query("DELETE FROM videos WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE videos SET lastPositionMs = 0, lastPlayedAtMs = 0 WHERE lastPlayedAtMs > 0 AND lastPlayedAtMs < :cutoffMs")
    suspend fun expireOldResumePositions(cutoffMs: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY playedAtMs DESC LIMIT 200")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE videoId = :videoId")
    suspend fun deleteForVideo(videoId: Long)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY playedAtMs DESC LIMIT 200)")
    suspend fun trimTo200()

    @Query("DELETE FROM history")
    suspend fun clearAll()

    @Transaction
    suspend fun recordPlay(videoId: Long, playedAtMs: Long, positionMs: Long, durationMs: Long) {
        deleteForVideo(videoId)
        insert(
            HistoryEntity(
                videoId = videoId,
                playedAtMs = playedAtMs,
                positionMs = positionMs,
                durationMs = durationMs
            )
        )
        trimTo200()
    }
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE videoId = :videoId ORDER BY positionMs ASC")
    fun observeForVideo(videoId: Long): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY position ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeItemsForPlaylist(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<PlaylistItemEntity>)

    @Query("DELETE FROM playlist_items WHERE id = :entryId")
    suspend fun deleteItem(entryId: Long)

    @Query("UPDATE playlist_items SET position = :position WHERE id = :entryId")
    suspend fun updateItemPosition(entryId: Long, position: Int)

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()
}

@Dao
interface SafFolderDao {
    @Query("SELECT * FROM saf_folders ORDER BY addedAtMs DESC")
    fun observeFolders(): Flow<List<SafFolderEntity>>

    @Query("SELECT * FROM saf_folders")
    suspend fun getAllOnce(): List<SafFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: SafFolderEntity)

    @Query("DELETE FROM saf_folders WHERE treeUri = :treeUri")
    suspend fun delete(treeUri: String)
}

@Dao
interface VideoSubtitlePrefDao {
    @Query("SELECT * FROM video_subtitle_prefs WHERE videoId = :videoId LIMIT 1")
    suspend fun getForVideo(videoId: Long): VideoSubtitlePrefEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pref: VideoSubtitlePrefEntity)
}
