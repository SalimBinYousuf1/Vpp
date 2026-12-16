package com.example.ui.library

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.library.LibraryRepository
import com.example.library.LibraryViewMode
import com.example.library.PlaylistInfo
import com.example.library.SortDirection
import com.example.library.SortField
import com.example.library.VideoItem
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PheranTextField
import com.example.ui.components.SettingsGroupRow
import com.example.ui.components.VideoItemActionHost
import com.example.ui.components.VideoRow
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.components.openAppSettings
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    libraryRepository: LibraryRepository,
    nowPlayingVideoId: Long?,
    isPlaying: Boolean,
    bottomInsetPadding: Dp,
    onTogglePlayPause: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onOpenPlaylist: (PlaylistInfo) -> Unit,
    onToast: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    val context = LocalContext.current
    val imageLoader = remember(state.thumbnailCacheLimitMb) {
        libraryRepository.thumbnailManager.getImageLoader(state.thumbnailCacheLimitMb)
    }

    var showSortSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var actionTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) viewModel.addSafFolder(uri)
    }

    if (state.selectedFolder != null) {
        BackHandler { viewModel.openFolder(null) }
    } else if (state.searchActive) {
        BackHandler { viewModel.setSearchActive(false) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val margin = if (maxWidth < 360.dp) 16.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header or Search Field
            if (state.searchActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = margin, vertical = 10.dp)
                ) {
                    GlassRoundButton(
                        icon = PheranIcons.BackChevron,
                        contentDescription = stringResource(R.string.back),
                        onClick = { viewModel.setSearchActive(false) },
                        testTag = "library_search_back"
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PheranTextField(
                        value = state.rawQuery,
                        onValueChange = viewModel::onQueryChange,
                        label = stringResource(R.string.search),
                        placeholder = stringResource(R.string.search_videos_hint),
                        modifier = Modifier.weight(1f),
                        testTag = "library_search_input"
                    )
                    if (state.rawQuery.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassRoundButton(
                            icon = PheranIcons.Close,
                            contentDescription = stringResource(R.string.clear_search),
                            onClick = { viewModel.onQueryChange("") },
                            visualSize = 38.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = margin, vertical = 10.dp)
                ) {
                    if (state.selectedFolder != null) {
                        GlassRoundButton(
                            icon = PheranIcons.BackChevron,
                            contentDescription = stringResource(R.string.back),
                            onClick = { viewModel.openFolder(null) },
                            testTag = "library_folder_back"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = state.selectedFolder?.name ?: stringResource(R.string.app_name),
                        style = if (state.selectedFolder != null) typo.title1 else typo.largeTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    GlassRoundButton(
                        icon = PheranIcons.Search,
                        contentDescription = stringResource(R.string.search),
                        onClick = { viewModel.setSearchActive(true) },
                        testTag = "library_search_button"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    GlassRoundButton(
                        icon = PheranIcons.MoreVert,
                        contentDescription = stringResource(R.string.more),
                        onClick = { showSortSheet = true },
                        testTag = "library_more_button"
                    )
                }
            }

            // Non-blocking scan progress line (Section 8.1)
            if (state.scanProgress.isScanning) {
                Text(
                    text = stringResource(R.string.scanning_videos_count, state.scanProgress.scannedCount),
                    style = typo.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = margin, vertical = 2.dp)
                )
            }

            // Filter Pills row
            if (state.selectedFolder == null && !state.searchActive) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = margin, vertical = 6.dp)
                ) {
                    GlassPill(
                        label = stringResource(R.string.filter_videos),
                        selected = state.selectedFilter == LibraryTabFilter.VIDEOS,
                        onClick = { viewModel.selectFilter(LibraryTabFilter.VIDEOS) },
                        leadingIcon = PheranIcons.Play,
                        iconTint = if (state.selectedFilter == LibraryTabFilter.VIDEOS) colors.onAccent else colors.accentText,
                        testTag = "library_pill_videos"
                    )
                    GlassPill(
                        label = stringResource(R.string.filter_folders),
                        selected = state.selectedFilter == LibraryTabFilter.FOLDERS,
                        onClick = { viewModel.selectFilter(LibraryTabFilter.FOLDERS) },
                        leadingIcon = PheranIcons.Folder,
                        testTag = "library_pill_folders"
                    )
                    GlassPill(
                        label = stringResource(R.string.filter_playlists),
                        selected = state.selectedFilter == LibraryTabFilter.PLAYLISTS,
                        onClick = { viewModel.selectFilter(LibraryTabFilter.PLAYLISTS) },
                        leadingIcon = PheranIcons.Playlist,
                        testTag = "library_pill_playlists"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main content area
            when {
                state.searchActive && state.debouncedQuery.isNotBlank() -> {
                    val noResults = state.filteredVideos.isEmpty() &&
                        state.filteredFolders.isEmpty() &&
                        state.filteredPlaylists.isEmpty()
                    if (noResults) {
                        Box(modifier = Modifier.padding(horizontal = margin, vertical = 16.dp)) {
                            EmptyState(
                                icon = PheranIcons.Search,
                                title = stringResource(R.string.search_no_matches, state.debouncedQuery),
                                body = stringResource(R.string.search_videos_hint),
                                primaryActionLabel = stringResource(R.string.clear_search),
                                onPrimaryAction = { viewModel.onQueryChange("") }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = margin,
                                end = margin,
                                top = 4.dp,
                                bottom = bottomInsetPadding + 20.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.filteredVideos.isNotEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.filter_videos),
                                        style = typo.headline,
                                        color = colors.textSecondary
                                    )
                                }
                                items(state.filteredVideos, key = { "v_${it.id}" }) { video ->
                                    VideoRow(
                                        video = video,
                                        imageLoader = imageLoader,
                                        isNowPlaying = video.id == nowPlayingVideoId,
                                        isPlaying = isPlaying,
                                        onClick = { onPlayVideo(video, state.filteredVideos) },
                                        onTogglePlayPause = onTogglePlayPause,
                                        onMoreClick = { actionTargetVideo = video }
                                    )
                                }
                            }
                            if (state.filteredFolders.isNotEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.filter_folders),
                                        style = typo.headline,
                                        color = colors.textSecondary
                                    )
                                }
                                items(state.filteredFolders, key = { "f_${it.path}" }) { folder ->
                                    FolderRowCard(
                                        name = folder.name,
                                        count = folder.videoCount,
                                        path = folder.path,
                                        selected = false,
                                        onClick = {
                                            viewModel.setSearchActive(false)
                                            viewModel.selectFilter(LibraryTabFilter.FOLDERS)
                                            viewModel.openFolder(folder)
                                        }
                                    )
                                }
                            }
                            if (state.filteredPlaylists.isNotEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.filter_playlists),
                                        style = typo.headline,
                                        color = colors.textSecondary
                                    )
                                }
                                items(state.filteredPlaylists, key = { "p_${it.id}" }) { pl ->
                                    PlaylistRowCard(
                                        playlist = pl,
                                        onClick = { onOpenPlaylist(pl) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Tablet two-pane Folders layout (>= 600 dp)
                isTablet && state.selectedFilter == LibraryTabFilter.FOLDERS -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = margin),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomInsetPadding + 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight()
                        ) {
                            items(state.folders, key = { it.path }) { folder ->
                                FolderRowCard(
                                    name = folder.name,
                                    count = folder.videoCount,
                                    path = folder.path,
                                    selected = folder.path == state.selectedFolder?.path,
                                    onClick = { viewModel.openFolder(folder) }
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            val listToShow = if (state.selectedFolder != null) state.filteredVideos else state.videos
                            VideosCollectionView(
                                videos = listToShow,
                                viewMode = state.viewMode,
                                imageLoader = imageLoader,
                                nowPlayingVideoId = nowPlayingVideoId,
                                isPlaying = isPlaying,
                                bottomInsetPadding = bottomInsetPadding,
                                horizontalPadding = 0.dp,
                                onTogglePlayPause = onTogglePlayPause,
                                onPlayVideo = { v -> onPlayVideo(v, listToShow) },
                                onMoreClick = { v -> actionTargetVideo = v }
                            )
                        }
                    }
                }

                state.selectedFilter == LibraryTabFilter.FOLDERS && state.selectedFolder == null -> {
                    if (state.folders.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = margin, vertical = 12.dp)) {
                            LibraryEmptyBox(
                                hasPermission = state.hasMediaPermission,
                                onOpenSettings = { openAppSettings(context) },
                                onScan = { viewModel.scanAgain() },
                                onChooseFolder = { folderPicker.launch(null) }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = margin,
                                end = margin,
                                top = 4.dp,
                                bottom = bottomInsetPadding + 20.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.folders, key = { it.path }) { folder ->
                                FolderRowCard(
                                    name = folder.name,
                                    count = folder.videoCount,
                                    path = folder.path,
                                    selected = false,
                                    onClick = { viewModel.openFolder(folder) }
                                )
                            }
                        }
                    }
                }

                state.selectedFilter == LibraryTabFilter.PLAYLISTS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = margin,
                            end = margin,
                            top = 4.dp,
                            bottom = bottomInsetPadding + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            GlassSurface(
                                level = GlassLevel.MID,
                                shape = RoundedCornerShape(20.dp),
                                accentTint = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_new_playlist_row")
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(role = Role.Button) { showCreatePlaylist = true }
                            ) {
                                SettingsGroupRow(
                                    title = stringResource(R.string.new_playlist),
                                    leadingIcon = PheranIcons.Plus,
                                    iconBadge = true
                                )
                            }
                        }
                        items(state.playlists, key = { it.id }) { pl ->
                            PlaylistRowCard(
                                playlist = pl,
                                onClick = { onOpenPlaylist(pl) }
                            )
                        }
                    }
                }

                else -> {
                    if (state.filteredVideos.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = margin, vertical = 12.dp)) {
                            LibraryEmptyBox(
                                hasPermission = state.hasMediaPermission,
                                onOpenSettings = { openAppSettings(context) },
                                onScan = { viewModel.scanAgain() },
                                onChooseFolder = { folderPicker.launch(null) }
                            )
                        }
                    } else {
                        VideosCollectionView(
                            videos = state.filteredVideos,
                            viewMode = state.viewMode,
                            imageLoader = imageLoader,
                            nowPlayingVideoId = nowPlayingVideoId,
                            isPlaying = isPlaying,
                            bottomInsetPadding = bottomInsetPadding,
                            horizontalPadding = margin,
                            onTogglePlayPause = onTogglePlayPause,
                            onPlayVideo = { v -> onPlayVideo(v, state.filteredVideos) },
                            onMoreClick = { v -> actionTargetVideo = v }
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortAndViewSheet(
            currentField = state.sortField,
            currentDirection = state.sortDirection,
            currentViewMode = state.viewMode,
            onSelectSort = { f, d -> viewModel.setSort(f, d) },
            onSelectViewMode = { m -> viewModel.setViewMode(m) },
            onScanAgain = {
                showSortSheet = false
                viewModel.scanAgain()
            },
            onChooseFolder = {
                showSortSheet = false
                folderPicker.launch(null)
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name ->
                showCreatePlaylist = false
                viewModel.createPlaylist(name)
            }
        )
    }

    VideoItemActionHost(
        targetVideo = actionTargetVideo,
        playlists = state.playlists,
        libraryRepository = libraryRepository,
        onDismiss = { actionTargetVideo = null },
        onPlay = { v -> onPlayVideo(v, state.filteredVideos) },
        onToast = onToast
    )
}

@Composable
private fun VideosCollectionView(
    videos: List<VideoItem>,
    viewMode: LibraryViewMode,
    imageLoader: coil.ImageLoader,
    nowPlayingVideoId: Long?,
    isPlaying: Boolean,
    bottomInsetPadding: Dp,
    horizontalPadding: Dp,
    onTogglePlayPause: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onMoreClick: (VideoItem) -> Unit
) {
    val colors = PheranThemeTokens.colors
    if (viewMode == LibraryViewMode.LIST) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 4.dp,
                bottom = bottomInsetPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                VideoRow(
                    video = video,
                    imageLoader = imageLoader,
                    isNowPlaying = video.id == nowPlayingVideoId,
                    isPlaying = isPlaying,
                    onClick = { onPlayVideo(video) },
                    onTogglePlayPause = onTogglePlayPause,
                    onMoreClick = { onMoreClick(video) }
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 4.dp,
                bottom = bottomInsetPadding + 20.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                GlassSurface(
                    level = GlassLevel.MID,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onPlayVideo(video) }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        VideoThumbnailBox(
                            video = video,
                            imageLoader = imageLoader,
                            cornerRadius = 12.dp,
                            showDurationBadge = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    style = PheranThemeTokens.typography.subhead,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = video.metadataSummary,
                                    style = PheranThemeTokens.typography.caption,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            GlassRoundButton(
                                icon = PheranIcons.MoreVert,
                                contentDescription = stringResource(R.string.more),
                                onClick = { onMoreClick(video) },
                                visualSize = 32.dp,
                                iconSize = 16.dp,
                                level = GlassLevel.LOW
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FolderRowCard(
    name: String,
    count: Int,
    path: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    GlassSurface(
        level = if (selected) GlassLevel.MID else GlassLevel.LOW,
        shape = RoundedCornerShape(20.dp),
        accentTint = selected,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            GlassSurface(
                level = GlassLevel.HIGH,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    androidx.compose.material3.Icon(
                        imageVector = PheranIcons.Folder,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = PheranThemeTokens.typography.headline,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = pluralStringResource(R.plurals.video_count, count, count),
                    style = PheranThemeTokens.typography.subhead,
                    color = colors.textSecondary
                )
                Text(
                    text = path,
                    style = PheranThemeTokens.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1
                )
            }
            androidx.compose.material3.Icon(
                imageVector = PheranIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PlaylistRowCard(
    playlist: PlaylistInfo,
    onClick: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    GlassSurface(
        level = GlassLevel.LOW,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        SettingsGroupRow(
            title = playlist.name,
            subtitle = pluralStringResource(R.plurals.video_count, playlist.videoCount, playlist.videoCount),
            leadingIcon = PheranIcons.Playlist,
            iconBadge = true
        )
    }
}

@Composable
private fun LibraryEmptyBox(
    hasPermission: Boolean,
    onOpenSettings: () -> Unit,
    onScan: () -> Unit,
    onChooseFolder: () -> Unit
) {
    EmptyState(
        icon = PheranIcons.PlayOutline,
        title = stringResource(R.string.empty_library_title),
        body = if (!hasPermission) stringResource(R.string.permission_denied_note) else stringResource(R.string.empty_library_body),
        primaryActionLabel = if (!hasPermission) stringResource(R.string.open_system_settings) else stringResource(R.string.scan_again),
        onPrimaryAction = if (!hasPermission) onOpenSettings else onScan,
        secondaryActionLabel = stringResource(R.string.choose_folder),
        onSecondaryAction = onChooseFolder
    )
}

@Composable
private fun SortAndViewSheet(
    currentField: SortField,
    currentDirection: SortDirection,
    currentViewMode: LibraryViewMode,
    onSelectSort: (SortField, SortDirection) -> Unit,
    onSelectViewMode: (LibraryViewMode) -> Unit,
    onScanAgain: () -> Unit,
    onChooseFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.sort_by),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        SortField.NAME to R.string.sort_name,
                        SortField.DATE_ADDED to R.string.sort_date,
                        SortField.DURATION to R.string.sort_duration,
                        SortField.SIZE to R.string.sort_size
                    ).forEach { (field, res) ->
                        GlassPill(
                            label = stringResource(res),
                            selected = currentField == field,
                            onClick = { onSelectSort(field, currentDirection) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        label = stringResource(R.string.sort_ascending),
                        selected = currentDirection == SortDirection.ASC,
                        onClick = { onSelectSort(currentField, SortDirection.ASC) }
                    )
                    GlassPill(
                        label = stringResource(R.string.sort_descending),
                        selected = currentDirection == SortDirection.DESC,
                        onClick = { onSelectSort(currentField, SortDirection.DESC) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        label = stringResource(R.string.view_list),
                        selected = currentViewMode == LibraryViewMode.LIST,
                        onClick = { onSelectViewMode(LibraryViewMode.LIST) }
                    )
                    GlassPill(
                        label = stringResource(R.string.view_grid),
                        selected = currentViewMode == LibraryViewMode.GRID,
                        onClick = { onSelectViewMode(LibraryViewMode.GRID) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                SettingsGroupRow(
                    title = stringResource(R.string.scan_again),
                    leadingIcon = PheranIcons.ScanCheck,
                    onClick = onScanAgain
                )
                SettingsGroupRow(
                    title = stringResource(R.string.choose_folder),
                    leadingIcon = PheranIcons.Folder,
                    onClick = onChooseFolder
                )
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val colors = PheranThemeTokens.colors
    var name by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.new_playlist),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                PheranTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.playlist_name_hint),
                    placeholder = stringResource(R.string.playlist_name_hint),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "create_playlist_input"
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassPrimaryButton(
                        label = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        filledAccent = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPrimaryButton(
                        label = stringResource(R.string.create),
                        onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        testTag = "create_playlist_confirm"
                    )
                }
            }
        }
    }
}
