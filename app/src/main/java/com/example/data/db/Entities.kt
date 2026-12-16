package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: Long,
    val uri: String,
    val displayName: String,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val fps: Float,
    val codec: String,
    val bitrate: Long,
    val luminanceBand: Int = 1,
    val isSaf: Boolean = false,
    val lastPositionMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val isHiddenFromLibrary: Boolean = false
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val videoId: Long,
    val playedAtMs: Long,
    val positionMs: Long,
    val durationMs: Long
)

@Entity(tableName = "bookmarks", indices = [Index("videoId")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val videoId: Long,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long
)

@Entity(
    tableName = "playlist_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("videoId")]
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val videoId: Long,
    val position: Int
)

@Entity(tableName = "saf_folders")
data class SafFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAtMs: Long
)

@Entity(tableName = "video_subtitle_prefs")
data class VideoSubtitlePrefEntity(
    @PrimaryKey val videoId: Long,
    val subtitleUri: String?,
    val delayMs: Long = 0L
)
