package com.example.library

import java.util.Locale

data class VideoItem(
    val id: Long,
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
    val lastPlayedAtMs: Long = 0L
) {
    val resolutionLabel: String
        get() = MetadataHelper.resolutionLabel(width, height)

    val fpsLabel: String
        get() = MetadataHelper.fpsLabel(fps)

    val durationBadge: String
        get() = MetadataHelper.formatDurationClock(durationMs)

    val metadataSummary: String
        get() = MetadataHelper.buildMetadataLine(width, height, fps, durationMs, sizeBytes = null)

    val metadataWithSize: String
        get() = MetadataHelper.buildMetadataLine(width, height, fps, durationMs, sizeBytes = sizeBytes)

    val progressFraction: Float
        get() = if (durationMs > 0L && lastPositionMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isWatched: Boolean
        get() = durationMs > 0L && lastPositionMs >= (durationMs * 0.95).toLong()
}

data class FolderGroup(
    val path: String,
    val name: String,
    val videoCount: Int,
    val latestModifiedSec: Long
)

data class PlaylistInfo(
    val id: Long,
    val name: String,
    val videoCount: Int,
    val createdAtMs: Long
)

data class PlaylistEntryItem(
    val entryId: Long,
    val playlistId: Long,
    val videoId: Long,
    val position: Int,
    val video: VideoItem?
)

data class HistoryEntry(
    val id: Long,
    val videoId: Long,
    val playedAtMs: Long,
    val positionMs: Long,
    val durationMs: Long,
    val video: VideoItem?
)

data class BookmarkEntry(
    val id: Long,
    val videoId: Long,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long,
    val video: VideoItem?
)

enum class SortField {
    NAME, DATE_ADDED, DURATION, SIZE
}

enum class SortDirection {
    ASC, DESC
}

enum class LibraryViewMode {
    LIST, GRID
}

enum class LoopMode {
    OFF, REPEAT_ONE, REPEAT_ALL
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    CROP_2X("2× Crop"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

data class VideoDetailedInfo(
    val fileName: String,
    val sizeFormatted: String,
    val resolution: String,
    val frameRate: String,
    val codec: String,
    val isHardwareDecoder: Boolean,
    val durationFormatted: String,
    val bitrateFormatted: String,
    val path: String
)

data class SubtitleTrackInfo(
    val id: String,
    val label: String,
    val language: String?,
    val isExternal: Boolean,
    val uri: String? = null,
    val isSupported: Boolean = true,
    val isSelected: Boolean = false
)

data class AudioTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val channelCount: Int,
    val isSelected: Boolean
)

enum class SubtitleBgMode(val label: String) {
    NONE("None"),
    TRANSLUCENT("Translucent"),
    SOLID("Solid")
}

enum class SubtitleEncoding(val label: String, val charsetName: String?) {
    AUTO("Auto-detect", null),
    UTF8("UTF-8", "UTF-8"),
    UTF16("UTF-16", "UTF-16"),
    WINDOWS_1252("Windows-1252", "windows-1252")
}

data class SubtitleStyleConfig(
    val defaultEnabled: Boolean = false,
    val preferredLanguage: String = "en",
    val textSizeSp: Float = 18f,
    val textColorArgb: Long = 0xFFFFFFFF,
    val bgMode: SubtitleBgMode = SubtitleBgMode.TRANSLUCENT,
    val outline: Boolean = true,
    val positionTop: Boolean = false,
    val encoding: SubtitleEncoding = SubtitleEncoding.AUTO,
    val delayMs: Long = 0L
)

enum class SnapshotFormat(val extension: String, val mimeType: String, val label: String) {
    JPEG("jpg", "image/jpeg", "JPEG"),
    PNG("png", "image/png", "PNG")
}

data class EqualizerState(
    val isAvailable: Boolean = false,
    val enabled: Boolean = false,
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = 0,
    val bandCount: Int = 0,
    val bandMinLevelMb: Short = -1500,
    val bandMaxLevelMb: Short = 1500,
    val bandCenterFreqHz: List<Int> = emptyList(),
    val bandLevelsMb: List<Short> = emptyList()
)

fun formatSpeedLabel(speed: Float): String {
    return if (speed == 1f) "1×"
    else if (speed == 2f) "2×"
    else String.format(Locale.US, "%.2f×", speed).trimEnd('0').trimEnd('.')
}
