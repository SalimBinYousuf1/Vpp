package com.example.ui.home

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.library.LibraryRepository
import com.example.library.MetadataHelper
import com.example.library.VideoItem
import com.example.ui.components.ConfirmSheetDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.SettingsDivider
import com.example.ui.components.SettingsGroup
import com.example.ui.components.SettingsGroupRow
import com.example.ui.components.VideoCard
import com.example.ui.components.VideoItemActionHost
import com.example.ui.components.VideoTile
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.components.openAppSettings
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    libraryRepository: LibraryRepository,
    bottomInsetPadding: Dp,
    onOpenSearch: () -> Unit,
    onOpenLibraryAll: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onToast: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    val context = LocalContext.current
    val imageLoader = remember(state.thumbnailCacheLimitMb) {
        libraryRepository.thumbnailManager.getImageLoader(state.thumbnailCacheLimitMb)
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var actionTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) viewModel.addSafFolder(uri)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val isTablet = screenWidth >= 600.dp
        val margin = if (screenWidth < 360.dp) 16.dp else 20.dp
        val heroHeight = (screenHeight * 0.30f).coerceIn(220.dp, 280.dp)

        LazyColumn(
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomInsetPadding + 20.dp
            ),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header row
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = margin, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = typo.largeTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    GlassRoundButton(
                        icon = PheranIcons.Search,
                        contentDescription = stringResource(R.string.search),
                        onClick = onOpenSearch,
                        testTag = "home_search_button"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    GlassRoundButton(
                        icon = PheranIcons.MoreVert,
                        contentDescription = stringResource(R.string.more),
                        onClick = { showMoreMenu = true },
                        testTag = "home_more_button"
                    )
                }
            }

            // Hero card or Empty state
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.padding(horizontal = margin)) {
                    val hero = state.heroVideo
                    if (hero != null) {
                        VideoCard(
                            video = hero,
                            imageLoader = imageLoader,
                            hasStartedWatching = state.hasStartedHero,
                            heroHeight = heroHeight,
                            onPlayClick = { onPlayVideo(hero, state.allVideos) },
                            onExpandClick = { onPlayVideo(hero, state.allVideos) },
                            modifier = if (isTablet) Modifier.widthIn(max = 400.dp) else Modifier
                        )
                    } else {
                        val body = if (!state.hasMediaPermission) {
                            stringResource(R.string.permission_denied_note)
                        } else {
                            stringResource(R.string.empty_library_body)
                        }
                        EmptyState(
                            icon = PheranIcons.PlayOutline,
                            title = stringResource(R.string.empty_library_title),
                            body = body,
                            primaryActionLabel = if (!state.hasMediaPermission) {
                                stringResource(R.string.open_system_settings)
                            } else {
                                stringResource(R.string.scan_again)
                            },
                            onPrimaryAction = {
                                if (!state.hasMediaPermission) {
                                    openAppSettings(context)
                                } else {
                                    viewModel.scanAgain()
                                }
                            },
                            secondaryActionLabel = stringResource(R.string.choose_folder),
                            onSecondaryAction = { folderPicker.launch(null) }
                        )
                    }
                }
            }

            // My Videos section
            if (state.myVideos.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = margin)
                    ) {
                        Text(
                            text = stringResource(R.string.home_my_videos),
                            style = typo.title2,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_see_all_button")
                                .clickable(role = Role.Button, onClick = onOpenLibraryAll)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.see_all),
                                style = typo.headline,
                                color = colors.accentText
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = PheranIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isTablet) {
                        val cols = (screenWidth / 150.dp).toInt().coerceIn(3, 5)
                        val rows = state.myVideos.chunked(cols)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = margin)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowItems.forEach { video ->
                                        VideoTile(
                                            video = video,
                                            imageLoader = imageLoader,
                                            onClick = { onPlayVideo(video, state.allVideos) },
                                            onLongPress = { actionTargetVideo = video },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(cols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = margin),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.myVideos, key = { it.id }) { video ->
                                VideoTile(
                                    video = video,
                                    imageLoader = imageLoader,
                                    onClick = { onPlayVideo(video, state.allVideos) },
                                    onLongPress = { actionTargetVideo = video }
                                )
                            }
                        }
                    }
                }
            }

            // Browse glass group
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Box(modifier = Modifier.padding(horizontal = margin)) {
                    SettingsGroup {
                        SettingsGroupRow(
                            title = stringResource(R.string.home_folders_title),
                            subtitle = stringResource(R.string.home_folders_subtitle),
                            leadingIcon = PheranIcons.Folder,
                            iconBadge = true,
                            onClick = onOpenFolders,
                            testTag = "home_browse_folders"
                        )
                        SettingsDivider()
                        SettingsGroupRow(
                            title = stringResource(R.string.home_history_title),
                            subtitle = stringResource(R.string.home_history_subtitle),
                            leadingIcon = PheranIcons.History,
                            iconBadge = true,
                            onClick = onOpenHistory,
                            testTag = "home_browse_history"
                        )
                        SettingsDivider()
                        SettingsGroupRow(
                            title = stringResource(R.string.home_bookmarks_title),
                            subtitle = stringResource(R.string.home_bookmarks_subtitle),
                            leadingIcon = PheranIcons.Bookmark,
                            iconBadge = true,
                            onClick = onOpenBookmarks,
                            testTag = "home_browse_bookmarks"
                        )
                    }
                }
            }
        }
    }

    if (showMoreMenu) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showMoreMenu = false }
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
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.scan_again),
                        leadingIcon = PheranIcons.ScanCheck,
                        onClick = {
                            showMoreMenu = false
                            viewModel.scanAgain()
                        }
                    )
                    SettingsGroupRow(
                        title = stringResource(R.string.choose_folder),
                        leadingIcon = PheranIcons.Folder,
                        onClick = {
                            showMoreMenu = false
                            folderPicker.launch(null)
                        }
                    )
                    SettingsGroupRow(
                        title = stringResource(R.string.settings_title),
                        leadingIcon = PheranIcons.Settings,
                        onClick = {
                            showMoreMenu = false
                            onOpenSettings()
                        }
                    )
                    SettingsGroupRow(
                        title = stringResource(R.string.about_title),
                        leadingIcon = PheranIcons.Info,
                        onClick = {
                            showMoreMenu = false
                            onOpenAbout()
                        }
                    )
                }
            }
        }
    }

    VideoItemActionHost(
        targetVideo = actionTargetVideo,
        playlists = state.playlists,
        libraryRepository = libraryRepository,
        onDismiss = { actionTargetVideo = null },
        onPlay = { video -> onPlayVideo(video, state.allVideos) },
        onToast = onToast
    )
}

@Composable
fun HistoryScreen(
    viewModel: HomeViewModel,
    libraryRepository: LibraryRepository,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onPlayVideo: (VideoItem, Long?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    val imageLoader = remember(state.thumbnailCacheLimitMb) {
        libraryRepository.thumbnailManager.getImageLoader(state.thumbnailCacheLimitMb)
    }
    var showClearConfirm by remember { mutableStateOf(false) }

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
                testTag = "history_back_button"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.home_history_title),
                style = typo.title1,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (state.history.isNotEmpty()) {
                GlassRoundButton(
                    icon = PheranIcons.Trash,
                    contentDescription = stringResource(R.string.clear_history),
                    onClick = { showClearConfirm = true },
                    testTag = "history_clear_button"
                )
            }
        }

        if (state.history.isEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            EmptyState(
                icon = PheranIcons.History,
                title = stringResource(R.string.history_empty_title),
                body = stringResource(R.string.history_empty_body)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 8.dp, bottom = bottomInsetPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.history, key = { it.id }) { entry ->
                    val video = entry.video
                    GlassSurface(
                        level = GlassLevel.MID,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = video != null, role = Role.Button) {
                                if (video != null) onPlayVideo(video, entry.positionMs)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (video != null) {
                                VideoThumbnailBox(
                                    video = video,
                                    imageLoader = imageLoader,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(96.dp, 56.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video?.title ?: stringResource(R.string.video_unavailable),
                                    style = typo.headline,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${MetadataHelper.formatDurationClock(entry.positionMs)} / ${MetadataHelper.formatDurationClock(entry.durationMs)}",
                                    style = typo.subhead,
                                    color = colors.textSecondary
                                )
                            }
                            GlassRoundButton(
                                icon = PheranIcons.Close,
                                contentDescription = stringResource(R.string.remove_unavailable),
                                onClick = { viewModel.removeHistoryItem(entry.id) },
                                visualSize = 36.dp,
                                iconSize = 16.dp,
                                level = GlassLevel.LOW
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmSheetDialog(
            title = stringResource(R.string.clear_history),
            body = stringResource(R.string.history_empty_body),
            primaryLabel = stringResource(R.string.confirm),
            onPrimary = {
                showClearConfirm = false
                viewModel.clearHistory()
            },
            secondaryLabel = stringResource(R.string.cancel),
            onDismiss = { showClearConfirm = false },
            isDanger = true
        )
    }
}

@Composable
fun BookmarksScreen(
    viewModel: HomeViewModel,
    libraryRepository: LibraryRepository,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onPlayVideoAt: (VideoItem, Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography
    val imageLoader = remember(state.thumbnailCacheLimitMb) {
        libraryRepository.thumbnailManager.getImageLoader(state.thumbnailCacheLimitMb)
    }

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
                testTag = "bookmarks_back_button"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.home_bookmarks_title),
                style = typo.title1,
                color = colors.textPrimary
            )
        }

        if (state.bookmarks.isEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            EmptyState(
                icon = PheranIcons.Bookmark,
                title = stringResource(R.string.bookmarks_empty_title),
                body = stringResource(R.string.bookmarks_empty_body)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 8.dp, bottom = bottomInsetPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.bookmarks, key = { it.id }) { bm ->
                    val video = bm.video
                    GlassSurface(
                        level = GlassLevel.MID,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = video != null, role = Role.Button) {
                                if (video != null) onPlayVideoAt(video, bm.positionMs)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (video != null) {
                                VideoThumbnailBox(
                                    video = video,
                                    imageLoader = imageLoader,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(96.dp, 56.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video?.title ?: stringResource(R.string.video_unavailable),
                                    style = typo.headline,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = bm.label,
                                    style = typo.subhead,
                                    color = colors.accentText
                                )
                            }
                            GlassRoundButton(
                                icon = PheranIcons.Trash,
                                contentDescription = stringResource(R.string.delete),
                                onClick = { viewModel.deleteBookmark(bm.id) },
                                visualSize = 36.dp,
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
