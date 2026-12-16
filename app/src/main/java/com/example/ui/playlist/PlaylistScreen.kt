package com.example.ui.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.library.LibraryRepository
import com.example.library.PlaylistInfo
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
import com.example.ui.icons.PheranIcons
import com.example.ui.library.CreatePlaylistDialog
import com.example.ui.library.FolderRowCard
import com.example.ui.library.PlaylistRowCard
import com.example.ui.theme.PheranThemeTokens

@Composable
fun PlaylistScreen(
    viewModel: PlaylistViewModel,
    libraryRepository: LibraryRepository,
    nowPlayingVideoId: Long?,
    isPlaying: Boolean,
    bottomInsetPadding: Dp,
    initialPlaylistId: Long? = null,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onToast: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    val imageLoader = remember(state.thumbnailCacheLimitMb) {
        libraryRepository.thumbnailManager.getImageLoader(state.thumbnailCacheLimitMb)
    }

    var activePlaylist by remember(initialPlaylistId, state.playlists) {
        mutableStateOf(initialPlaylistId?.let { id -> state.playlists.firstOrNull { it.id == id } })
    }
    var selectedFolderPath by remember { mutableStateOf<String?>(null) }
    var actionTargetVideo by remember { mutableStateOf<VideoItem?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    if (activePlaylist != null) {
        BackHandler { activePlaylist = null }
        PlaylistDetailScreen(
            playlist = activePlaylist!!,
            viewModel = viewModel,
            allLibraryVideos = state.videos,
            imageLoader = imageLoader,
            nowPlayingVideoId = nowPlayingVideoId,
            isPlaying = isPlaying,
            bottomInsetPadding = bottomInsetPadding,
            onBack = { activePlaylist = null },
            onPlayVideo = onPlayVideo,
            onTogglePlayPause = onTogglePlayPause
        )
        return
    }

    if (selectedFolderPath != null) {
        BackHandler { selectedFolderPath = null }
    } else if (state.searchActive) {
        BackHandler { viewModel.setSearchActive(false) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Header matching Reference 3 right
        if (state.searchActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                GlassRoundButton(
                    icon = PheranIcons.BackChevron,
                    contentDescription = stringResource(R.string.back),
                    onClick = { viewModel.setSearchActive(false) }
                )
                Spacer(modifier = Modifier.width(10.dp))
                PheranTextField(
                    value = state.rawQuery,
                    onValueChange = viewModel::onQueryChange,
                    label = stringResource(R.string.search),
                    placeholder = stringResource(R.string.search_videos_hint),
                    modifier = Modifier.weight(1f),
                    testTag = "playlist_search_input"
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                GlassRoundButton(
                    icon = PheranIcons.BackChevron,
                    contentDescription = stringResource(R.string.back),
                    onClick = {
                        if (selectedFolderPath != null) selectedFolderPath = null else onBack()
                    },
                    testTag = "playlist_back_button"
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.nav_playlist),
                    style = typo.title1,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                GlassRoundButton(
                    icon = PheranIcons.Search,
                    contentDescription = stringResource(R.string.search),
                    onClick = { viewModel.setSearchActive(true) },
                    testTag = "playlist_search_button"
                )
                Spacer(modifier = Modifier.width(10.dp))
                GlassRoundButton(
                    icon = PheranIcons.MoreVert,
                    contentDescription = stringResource(R.string.new_playlist),
                    onClick = { showCreatePlaylist = true },
                    testTag = "playlist_more_button"
                )
            }
        }

        // Filter pills: All (soft accent style), Videos, Folders, Playlists
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            GlassPill(
                label = stringResource(R.string.filter_all),
                selected = state.selectedFilter == PlaylistTabFilter.ALL,
                onClick = {
                    selectedFolderPath = null
                    viewModel.selectFilter(PlaylistTabFilter.ALL)
                },
                softAccentStyle = true,
                testTag = "playlist_pill_all"
            )
            GlassPill(
                label = stringResource(R.string.filter_videos),
                selected = state.selectedFilter == PlaylistTabFilter.VIDEOS,
                onClick = {
                    selectedFolderPath = null
                    viewModel.selectFilter(PlaylistTabFilter.VIDEOS)
                },
                softAccentStyle = true,
                testTag = "playlist_pill_videos"
            )
            GlassPill(
                label = stringResource(R.string.filter_folders),
                selected = state.selectedFilter == PlaylistTabFilter.FOLDERS,
                onClick = {
                    selectedFolderPath = null
                    viewModel.selectFilter(PlaylistTabFilter.FOLDERS)
                },
                softAccentStyle = true,
                testTag = "playlist_pill_folders"
            )
            GlassPill(
                label = stringResource(R.string.filter_playlists),
                selected = state.selectedFilter == PlaylistTabFilter.PLAYLISTS,
                onClick = {
                    selectedFolderPath = null
                    viewModel.selectFilter(PlaylistTabFilter.PLAYLISTS)
                },
                softAccentStyle = true,
                testTag = "playlist_pill_playlists"
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            selectedFolderPath != null -> {
                val folderVideos = state.videos.filter { it.folderPath == selectedFolderPath }
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = bottomInsetPadding + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(folderVideos, key = { it.id }) { video ->
                        VideoRow(
                            video = video,
                            imageLoader = imageLoader,
                            isNowPlaying = video.id == nowPlayingVideoId,
                            isPlaying = isPlaying,
                            showSizeInMetadata = true,
                            showDurationBadgeOnThumb = true,
                            onClick = { onPlayVideo(video, folderVideos) },
                            onTogglePlayPause = onTogglePlayPause,
                            onMoreClick = { actionTargetVideo = video }
                        )
                    }
                }
            }

            state.selectedFilter == PlaylistTabFilter.FOLDERS -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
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
                            onClick = { selectedFolderPath = folder.path }
                        )
                    }
                }
            }

            state.selectedFilter == PlaylistTabFilter.PLAYLISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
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
                            onClick = { activePlaylist = pl }
                        )
                    }
                }
            }

            else -> {
                if (state.videos.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        EmptyState(
                            icon = PheranIcons.Playlist,
                            title = stringResource(R.string.empty_library_title),
                            body = stringResource(R.string.empty_library_body)
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = bottomInsetPadding + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.videos, key = { it.id }) { video ->
                            VideoRow(
                                video = video,
                                imageLoader = imageLoader,
                                isNowPlaying = video.id == nowPlayingVideoId,
                                isPlaying = isPlaying,
                                showSizeInMetadata = true,
                                showDurationBadgeOnThumb = true,
                                onClick = { onPlayVideo(video, state.videos) },
                                onTogglePlayPause = onTogglePlayPause,
                                onMoreClick = { actionTargetVideo = video }
                            )
                        }
                    }
                }
            }
        }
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
        onPlay = { v -> onPlayVideo(v, state.videos) },
        onToast = onToast
    )
}

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistInfo,
    viewModel: PlaylistViewModel,
    allLibraryVideos: List<VideoItem>,
    imageLoader: coil.ImageLoader,
    nowPlayingVideoId: Long?,
    isPlaying: Boolean,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val entries by remember(playlist.id) {
        viewModel.observePlaylistEntries(playlist.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    var showAddVideosSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            GlassRoundButton(
                icon = PheranIcons.BackChevron,
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                testTag = "playlist_detail_back"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = playlist.name,
                style = typo.title1,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            GlassRoundButton(
                icon = PheranIcons.Plus,
                contentDescription = stringResource(R.string.add_videos),
                onClick = { showAddVideosSheet = true },
                testTag = "playlist_add_videos_button"
            )
        }

        if (entries.isEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            EmptyState(
                icon = PheranIcons.Playlist,
                title = stringResource(R.string.empty_playlist_title),
                body = stringResource(R.string.empty_playlist_body),
                primaryActionLabel = stringResource(R.string.add_videos),
                onPrimaryAction = { showAddVideosSheet = true }
            )
        } else {
            val playableQueue = entries.mapNotNull { it.video }
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomInsetPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(entries, key = { _, item -> item.entryId }) { index, entry ->
                    val video = entry.video
                    if (video == null) {
                        GlassSurface(
                            level = GlassLevel.LOW,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.video_unavailable),
                                    style = typo.body,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                GlassPill(
                                    label = stringResource(R.string.remove_unavailable),
                                    selected = false,
                                    onClick = { viewModel.removeEntry(entry.entryId) }
                                )
                            }
                        }
                    } else {
                        GlassSurface(
                            level = if (video.id == nowPlayingVideoId) GlassLevel.HIGH else GlassLevel.MID,
                            shape = RoundedCornerShape(20.dp),
                            accentTint = video.id == nowPlayingVideoId,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(role = Role.Button) { onPlayVideo(video, playableQueue) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                VideoThumbnailBox(
                                    video = video,
                                    imageLoader = imageLoader,
                                    cornerRadius = 14.dp,
                                    showDurationBadge = true,
                                    modifier = Modifier.size(96.dp, 56.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = typo.headline,
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = video.metadataWithSize,
                                        style = typo.subhead,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                if (index > 0) {
                                    GlassRoundButton(
                                        icon = PheranIcons.DragHandle,
                                        contentDescription = stringResource(R.string.more),
                                        onClick = { viewModel.moveEntry(entries, index, index - 1) },
                                        visualSize = 34.dp,
                                        iconSize = 16.dp,
                                        level = GlassLevel.LOW
                                    )
                                }
                                GlassRoundButton(
                                    icon = PheranIcons.Close,
                                    contentDescription = stringResource(R.string.remove_unavailable),
                                    onClick = { viewModel.removeEntry(entry.entryId) },
                                    visualSize = 34.dp,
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

    if (showAddVideosSheet) {
        val selectedIds = remember { mutableStateListOf<Long>() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showAddVideosSheet = false }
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
                    .heightIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.add_videos),
                        style = typo.title2,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(allLibraryVideos, key = { it.id }) { v ->
                            val checked = v.id in selectedIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (checked) selectedIds.remove(v.id) else selectedIds.add(v.id)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) selectedIds.add(v.id) else selectedIds.remove(v.id)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accent,
                                        checkmarkColor = colors.onAccent,
                                        uncheckedColor = colors.textSecondary
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.title, style = typo.headline, color = colors.textPrimary, maxLines = 1)
                                    Text(v.metadataSummary, style = typo.caption, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassPrimaryButton(
                            label = stringResource(R.string.cancel),
                            onClick = { showAddVideosSheet = false },
                            filledAccent = false,
                            modifier = Modifier.weight(1f)
                        )
                        GlassPrimaryButton(
                            label = stringResource(R.string.add_videos),
                            onClick = {
                                viewModel.addVideosToPlaylist(playlist.id, selectedIds.toList())
                                showAddVideosSheet = false
                            },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
