package com.example.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.PreferencesRepository
import com.example.library.BookmarkEntry
import com.example.library.HistoryEntry
import com.example.library.LibraryRepository
import com.example.library.PlaylistInfo
import com.example.library.ScanProgress
import com.example.library.VideoItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val heroVideo: VideoItem? = null,
    val hasStartedHero: Boolean = false,
    val myVideos: List<VideoItem> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val playlists: List<PlaylistInfo> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val bookmarks: List<BookmarkEntry> = emptyList(),
    val scanProgress: ScanProgress = ScanProgress(),
    val hasMediaPermission: Boolean = true,
    val thumbnailCacheLimitMb: Int = 300
)

class HomeViewModel(
    private val libraryRepository: LibraryRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        libraryRepository.videosFlow,
        libraryRepository.playlistsFlow,
        libraryRepository.historyFlow,
        libraryRepository.bookmarksFlow,
        libraryRepository.mediaScanner.scanProgress,
        preferencesRepository.preferences
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val videos = arr[0] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val playlists = arr[1] as List<PlaylistInfo>
        @Suppress("UNCHECKED_CAST")
        val history = arr[2] as List<HistoryEntry>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = arr[3] as List<BookmarkEntry>
        val scan = arr[4] as ScanProgress
        val prefs = arr[5] as com.example.data.prefs.PheranPreferences

        // Hero video: most recently played unfinished video (<95% watched), else most recently added
        val resumed = videos
            .filter { it.lastPlayedAtMs > 0L && it.lastPositionMs > 0L && !it.isWatched }
            .maxByOrNull { it.lastPlayedAtMs }
        val hero = resumed ?: videos.firstOrNull()
        val hasStarted = resumed != null

        HomeUiState(
            heroVideo = hero,
            hasStartedHero = hasStarted,
            myVideos = videos.take(12),
            allVideos = videos,
            playlists = playlists,
            history = history,
            bookmarks = bookmarks,
            scanProgress = scan,
            hasMediaPermission = libraryRepository.mediaScanner.hasMediaPermission(),
            thumbnailCacheLimitMb = prefs.thumbnailCacheLimitMb
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun scanAgain() {
        viewModelScope.launch {
            libraryRepository.mediaScanner.scanNow()
        }
    }

    fun addSafFolder(uri: Uri) {
        viewModelScope.launch {
            libraryRepository.addSafFolder(uri)
        }
    }

    fun removeHistoryItem(id: Long) {
        viewModelScope.launch { libraryRepository.removeHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { libraryRepository.deleteBookmark(id) }
    }

    class Factory(
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(libraryRepository, preferencesRepository) as T
        }
    }
}
