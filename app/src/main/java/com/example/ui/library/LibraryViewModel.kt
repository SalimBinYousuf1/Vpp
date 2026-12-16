package com.example.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.PreferencesRepository
import com.example.library.FolderGroup
import com.example.library.LibraryRepository
import com.example.library.LibraryViewMode
import com.example.library.PlaylistInfo
import com.example.library.ScanProgress
import com.example.library.SearchHelper
import com.example.library.SortDirection
import com.example.library.SortField
import com.example.library.VideoItem
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryTabFilter {
    VIDEOS, FOLDERS, PLAYLISTS
}

data class LibraryUiState(
    val selectedFilter: LibraryTabFilter = LibraryTabFilter.VIDEOS,
    val selectedFolder: FolderGroup? = null,
    val searchActive: Boolean = false,
    val rawQuery: String = "",
    val debouncedQuery: String = "",
    val videos: List<VideoItem> = emptyList(),
    val folders: List<FolderGroup> = emptyList(),
    val playlists: List<PlaylistInfo> = emptyList(),
    val filteredVideos: List<VideoItem> = emptyList(),
    val filteredFolders: List<FolderGroup> = emptyList(),
    val filteredPlaylists: List<PlaylistInfo> = emptyList(),
    val sortField: SortField = SortField.DATE_ADDED,
    val sortDirection: SortDirection = SortDirection.DESC,
    val viewMode: LibraryViewMode = LibraryViewMode.LIST,
    val scanProgress: ScanProgress = ScanProgress(),
    val hasMediaPermission: Boolean = true,
    val thumbnailCacheLimitMb: Int = 300
)

@OptIn(FlowPreview::class)
class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(LibraryTabFilter.VIDEOS)
    private val _selectedFolderPath = MutableStateFlow<String?>(null)
    private val _searchActive = MutableStateFlow(false)
    private val _rawQuery = MutableStateFlow("")
    private val _debouncedQuery = _rawQuery.debounce(150L)

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryRepository.videosFlow,
        libraryRepository.foldersFlow,
        libraryRepository.playlistsFlow,
        libraryRepository.mediaScanner.scanProgress,
        preferencesRepository.preferences,
        _selectedFilter,
        _selectedFolderPath,
        _searchActive,
        _rawQuery,
        _debouncedQuery
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val allVideos = arr[0] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val allFolders = arr[1] as List<FolderGroup>
        @Suppress("UNCHECKED_CAST")
        val allPlaylists = arr[2] as List<PlaylistInfo>
        val scan = arr[3] as ScanProgress
        val prefs = arr[4] as com.example.data.prefs.PheranPreferences
        val filter = arr[5] as LibraryTabFilter
        val folderPath = arr[6] as String?
        val searchActive = arr[7] as Boolean
        val rawQ = arr[8] as String
        val debouncedQ = arr[9] as String

        val sorted = libraryRepository.sortVideos(allVideos, prefs.sortField, prefs.sortDirection)
        val selectedFolder = folderPath?.let { p -> allFolders.firstOrNull { it.path == p } }
        val baseVideos = if (selectedFolder != null) {
            sorted.filter { it.folderPath == selectedFolder.path }
        } else {
            sorted
        }

        val matchingVideos = if (debouncedQ.isBlank()) baseVideos else {
            baseVideos.filter { SearchHelper.matchesInOrder(it.title, debouncedQ) }
        }
        val matchingFolders = if (debouncedQ.isBlank()) allFolders else {
            allFolders.filter { SearchHelper.matchesInOrder(it.name, debouncedQ) }
        }
        val matchingPlaylists = if (debouncedQ.isBlank()) allPlaylists else {
            allPlaylists.filter { SearchHelper.matchesInOrder(it.name, debouncedQ) }
        }

        LibraryUiState(
            selectedFilter = filter,
            selectedFolder = selectedFolder,
            searchActive = searchActive,
            rawQuery = rawQ,
            debouncedQuery = debouncedQ,
            videos = sorted,
            folders = allFolders,
            playlists = allPlaylists,
            filteredVideos = matchingVideos,
            filteredFolders = matchingFolders,
            filteredPlaylists = matchingPlaylists,
            sortField = prefs.sortField,
            sortDirection = prefs.sortDirection,
            viewMode = prefs.libraryViewMode,
            scanProgress = scan,
            hasMediaPermission = libraryRepository.mediaScanner.hasMediaPermission(),
            thumbnailCacheLimitMb = prefs.thumbnailCacheLimitMb
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    fun selectFilter(filter: LibraryTabFilter) {
        _selectedFilter.value = filter
        if (filter != LibraryTabFilter.FOLDERS) {
            _selectedFolderPath.value = null
        }
    }

    fun openFolder(folder: FolderGroup?) {
        _selectedFolderPath.value = folder?.path
    }

    fun setSearchActive(active: Boolean) {
        _searchActive.value = active
        if (!active) _rawQuery.value = ""
    }

    fun onQueryChange(query: String) {
        _rawQuery.value = query
    }

    fun setSort(field: SortField, direction: SortDirection) {
        viewModelScope.launch {
            preferencesRepository.setSort(field, direction)
        }
    }

    fun setViewMode(mode: LibraryViewMode) {
        viewModelScope.launch {
            preferencesRepository.setLibraryViewMode(mode)
        }
    }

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

    fun createPlaylist(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            onCreated(id)
        }
    }

    class Factory(
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(libraryRepository, preferencesRepository) as T
        }
    }
}
