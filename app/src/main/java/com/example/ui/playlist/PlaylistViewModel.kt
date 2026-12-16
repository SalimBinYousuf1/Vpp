package com.example.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.PreferencesRepository
import com.example.library.FolderGroup
import com.example.library.LibraryRepository
import com.example.library.PlaylistEntryItem
import com.example.library.PlaylistInfo
import com.example.library.SearchHelper
import com.example.library.VideoItem
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlaylistTabFilter {
    ALL, VIDEOS, FOLDERS, PLAYLISTS
}

data class PlaylistScreenUiState(
    val selectedFilter: PlaylistTabFilter = PlaylistTabFilter.ALL,
    val searchActive: Boolean = false,
    val rawQuery: String = "",
    val videos: List<VideoItem> = emptyList(),
    val folders: List<FolderGroup> = emptyList(),
    val playlists: List<PlaylistInfo> = emptyList(),
    val thumbnailCacheLimitMb: Int = 300
)

@OptIn(FlowPreview::class)
class PlaylistViewModel(
    private val libraryRepository: LibraryRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(PlaylistTabFilter.ALL)
    private val _searchActive = MutableStateFlow(false)
    private val _rawQuery = MutableStateFlow("")
    private val _debouncedQuery = _rawQuery.debounce(150L)

    val uiState: StateFlow<PlaylistScreenUiState> = combine(
        libraryRepository.videosFlow,
        libraryRepository.foldersFlow,
        libraryRepository.playlistsFlow,
        preferencesRepository.preferences,
        _selectedFilter,
        _searchActive,
        _rawQuery,
        _debouncedQuery
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val videos = arr[0] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val folders = arr[1] as List<FolderGroup>
        @Suppress("UNCHECKED_CAST")
        val playlists = arr[2] as List<PlaylistInfo>
        val prefs = arr[3] as com.example.data.prefs.PheranPreferences
        val filter = arr[4] as PlaylistTabFilter
        val searchActive = arr[5] as Boolean
        val rawQ = arr[6] as String
        val q = arr[7] as String

        val sorted = libraryRepository.sortVideos(videos, prefs.sortField, prefs.sortDirection)
        val filteredV = if (q.isBlank()) sorted else sorted.filter { SearchHelper.matchesInOrder(it.title, q) }
        val filteredF = if (q.isBlank()) folders else folders.filter { SearchHelper.matchesInOrder(it.name, q) }
        val filteredP = if (q.isBlank()) playlists else playlists.filter { SearchHelper.matchesInOrder(it.name, q) }

        PlaylistScreenUiState(
            selectedFilter = filter,
            searchActive = searchActive,
            rawQuery = rawQ,
            videos = filteredV,
            folders = filteredF,
            playlists = filteredP,
            thumbnailCacheLimitMb = prefs.thumbnailCacheLimitMb
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlaylistScreenUiState()
    )

    fun selectFilter(filter: PlaylistTabFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchActive(active: Boolean) {
        _searchActive.value = active
        if (!active) _rawQuery.value = ""
    }

    fun onQueryChange(q: String) {
        _rawQuery.value = q
    }

    fun observePlaylistEntries(playlistId: Long): Flow<List<PlaylistEntryItem>> =
        libraryRepository.observePlaylistEntries(playlistId)

    fun createPlaylist(name: String) {
        viewModelScope.launch { libraryRepository.createPlaylist(name) }
    }

    fun addVideosToPlaylist(playlistId: Long, videoIds: List<Long>) {
        viewModelScope.launch { libraryRepository.addVideosToPlaylist(playlistId, videoIds) }
    }

    fun removeEntry(entryId: Long) {
        viewModelScope.launch { libraryRepository.removePlaylistEntry(entryId) }
    }

    fun moveEntry(entries: List<PlaylistEntryItem>, fromIdx: Int, toIdx: Int) {
        viewModelScope.launch { libraryRepository.movePlaylistEntry(entries, fromIdx, toIdx) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    }

    class Factory(
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlaylistViewModel(libraryRepository, preferencesRepository) as T
        }
    }
}
