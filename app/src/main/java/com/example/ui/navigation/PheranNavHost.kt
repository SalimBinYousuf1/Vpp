package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppContainer
import com.example.R
import com.example.library.VideoItem
import com.example.playback.PlaybackServiceBridge
import com.example.ui.about.AboutScreen
import com.example.ui.about.OpenSourceLicencesScreen
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSurface
import com.example.ui.components.MiniPlayer
import com.example.ui.components.PheranToast
import com.example.ui.components.TabBarFloating
import com.example.ui.components.TabBarItem
import com.example.ui.components.TipOverlay
import com.example.ui.home.BookmarksScreen
import com.example.ui.home.HistoryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.icons.PheranIcons
import com.example.ui.library.LibraryScreen
import com.example.ui.library.LibraryTabFilter
import com.example.ui.library.LibraryViewModel
import com.example.ui.lock.AppLockMode
import com.example.ui.lock.AppLockScreen
import com.example.ui.lock.AppLockViewModel
import com.example.ui.player.PlayerScreen
import com.example.ui.player.PlayerViewModel
import com.example.ui.playlist.PlaylistScreen
import com.example.ui.playlist.PlaylistViewModel
import com.example.ui.settings.SettingsCategory
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsSubScreenHost
import com.example.ui.settings.SettingsViewModel
import com.example.ui.splash.PermissionOnboardingScreen
import com.example.ui.splash.SplashScreen
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import com.example.ui.theme.PheranBackgroundArt
import com.example.ui.theme.PheranThemeTokens
import com.example.ui.theme.ShadowLevel
import com.example.ui.theme.ThemeDimensions
import com.example.ui.theme.pheranFocusRing
import com.example.ui.theme.themeSurfaceShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class LibraryRoute(
    val initialFilter: String? = null,
    val openSearch: Boolean = false
)

@Serializable
data class PlaylistRoute(
    val initialPlaylistId: Long? = null
)

@Serializable
object HistoryRoute

@Serializable
object BookmarksRoute

@Serializable
object SettingsRoute

@Serializable
data class SettingsCategoryRoute(val categoryName: String)

@Serializable
object AboutRoute

@Serializable
object LicencesRoute

@Serializable
object PatternSetupRoute

@Serializable
object PlayerRoute

private data class ToastState(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Composable
fun PheranAppRoot(
    container: AppContainer,
    isLocked: Boolean,
    isInPipMode: Boolean,
    isTabletopHalfOpen: Boolean,
    pendingExternalVideo: VideoItem?,
    onConsumeExternalVideo: () -> Unit,
    onUnlocked: () -> Unit,
    onEnterPip: (width: Int, height: Int) -> Unit,
    onPlayerScreenStateChanged: (isOnPlayer: Boolean, isPlaying: Boolean, width: Int, height: Int) -> Unit,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialMode = remember(container) { container.preferencesRepository.readThemeModeSync() }
    val prefs by container.preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = com.example.data.prefs.PheranPreferences(themeMode = initialMode)
    )
    val playerState by container.playerController.uiState.collectAsStateWithLifecycle()
    val floatingVisible by container.playerController.floatingPlayerVisible.collectAsStateWithLifecycle()

    var splashFinished by remember { mutableStateOf(false) }
    var notificationAskedThisSession by remember { mutableStateOf(false) }
    var manualShowSwipeTip by remember { mutableStateOf(false) }
    var toastState by remember { mutableStateOf<ToastState?>(null) }

    LaunchedEffect(toastState) {
        if (toastState != null) {
            delay(3200L)
            toastState = null
        }
    }

    fun showToast(msg: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        toastState = ToastState(msg, actionLabel, onAction)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isOnPlayerRoute = currentDestination?.hasRoute<PlayerRoute>() == true
    val isTopTabRoute = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<LibraryRoute>() ||
            dest.hasRoute<PlaylistRoute>() ||
            dest.hasRoute<SettingsRoute>() ||
            dest.hasRoute<HistoryRoute>() ||
            dest.hasRoute<BookmarksRoute>()
    } ?: true

    LaunchedEffect(isOnPlayerRoute, playerState.isPlaying, playerState.videoWidth, playerState.videoHeight) {
        onPlayerScreenStateChanged(
            isOnPlayerRoute,
            playerState.isPlaying,
            playerState.videoWidth,
            playerState.videoHeight
        )
    }

    fun playVideoAndOpenPlayer(video: VideoItem, queue: List<VideoItem> = listOf(video), overridePosMs: Long? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAskedThisSession) {
            notificationAskedThisSession = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        container.playerController.playVideo(video, queue, overridePosMs)
        if (!isOnPlayerRoute) {
            navController.navigate(PlayerRoute) {
                launchSingleTop = true
            }
        }
    }

    // Consume external ACTION_VIEW video launches once splash finishes and app is unlocked
    LaunchedEffect(pendingExternalVideo, splashFinished, isLocked) {
        val ext = pendingExternalVideo
        if (ext != null && splashFinished && !isLocked) {
            onConsumeExternalVideo()
            playVideoAndOpenPlayer(ext, listOf(ext))
        }
    }

    // Gate 1: Splash Screen
    if (!splashFinished) {
        SplashScreen(
            onInitialize = {
                container.playerController.connect()
                container.mediaScanner.registerObserverIfPermitted()
                if (container.mediaScanner.hasMediaPermission()) {
                    container.mediaScanner.triggerScan()
                }
            },
            onFinished = { splashFinished = true }
        )
        return
    }

    // Gate 2: App Lock Screen
    if (isLocked) {
        val lockVm: AppLockViewModel = viewModel(
            key = "unlock_lock_vm",
            factory = AppLockViewModel.Factory(container.appLockManager, AppLockMode.UNLOCK)
        )
        Box(modifier = Modifier.fillMaxSize()) {
            PheranBackgroundArt()
            AppLockScreen(
                viewModel = lockVm,
                canNavigateBack = false,
                onBack = {},
                onUnlocked = onUnlocked,
                onPatternSaved = onUnlocked,
                onToast = { showToast(it) }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp)
            ) {
                PheranToast(
                    message = toastState?.message,
                    actionLabel = toastState?.actionLabel,
                    onAction = {
                        toastState?.onAction?.invoke()
                        toastState = null
                    }
                )
            }
        }
        return
    }

    // Gate 3: Permission Onboarding (skipped if external video launched or onboarding already completed or permission granted)
    val needsPermissionOnboarding = !prefs.onboardingCompleted &&
        !container.mediaScanner.hasMediaPermission() &&
        pendingExternalVideo == null

    if (needsPermissionOnboarding) {
        PermissionOnboardingScreen(
            onPermissionResult = { granted ->
                scope.launch {
                    container.preferencesRepository.setOnboardingCompleted(true)
                    if (granted) {
                        container.mediaScanner.registerObserverIfPermitted()
                        container.mediaScanner.scanNow()
                    }
                }
            },
            onFolderSelected = { uri ->
                scope.launch {
                    container.libraryRepository.addSafFolder(uri)
                    container.preferencesRepository.setOnboardingCompleted(true)
                }
            }
        )
        return
    }

    // Main Application Shell
    val homeVm: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(container.libraryRepository, container.preferencesRepository)
    )
    val libraryVm: LibraryViewModel = viewModel(
        factory = LibraryViewModel.Factory(container.libraryRepository, container.preferencesRepository)
    )
    val playlistVm: PlaylistViewModel = viewModel(
        factory = PlaylistViewModel.Factory(container.libraryRepository, container.preferencesRepository)
    )
    val playerVm: PlayerViewModel = viewModel(
        factory = PlayerViewModel.Factory(
            container.playerController,
            container.libraryRepository,
            container.preferencesRepository,
            container.equalizerManager
        )
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            container.preferencesRepository,
            container.libraryRepository,
            container.appLockManager,
            container.equalizerManager,
            container.playerController
        )
    )

    val selectedTabId = when {
        currentDestination?.hasRoute<LibraryRoute>() == true -> "library"
        currentDestination?.hasRoute<PlaylistRoute>() == true -> "playlist"
        currentDestination?.hasRoute<SettingsRoute>() == true ||
            currentDestination?.hasRoute<SettingsCategoryRoute>() == true ||
            currentDestination?.hasRoute<AboutRoute>() == true ||
            currentDestination?.hasRoute<LicencesRoute>() == true -> "settings"
        else -> "home"
    }

    val tabItems = listOf(
        TabBarItem("home", stringResource(R.string.nav_home), PheranIcons.Home, "tab_home"),
        TabBarItem("library", stringResource(R.string.nav_library), PheranIcons.Folder, "tab_library"),
        TabBarItem("playlist", stringResource(R.string.nav_playlist), PheranIcons.Playlist, "tab_playlist"),
        TabBarItem("settings", stringResource(R.string.nav_settings), PheranIcons.Settings, "tab_settings")
    )

    fun navigateToTab(id: String) {
        val route: Any = when (id) {
            "library" -> LibraryRoute()
            "playlist" -> PlaylistRoute()
            "settings" -> SettingsRoute
            else -> HomeRoute
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp && !isOnPlayerRoute
        val showBottomTabBar = !useNavRail && isTopTabRoute
        val showMiniPlayerBar = !isOnPlayerRoute && playerState.hasActiveSession && !floatingVisible

        val bottomInsetPadding = when {
            showBottomTabBar && showMiniPlayerBar -> 164.dp
            showBottomTabBar -> 96.dp
            showMiniPlayerBar -> 84.dp
            else -> 20.dp
        }

        if (!isOnPlayerRoute) {
            PheranBackgroundArt()
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                PheranNavigationRail(
                    items = tabItems,
                    selectedId = selectedTabId,
                    onSelect = ::navigateToTab
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            viewModel = homeVm,
                            libraryRepository = container.libraryRepository,
                            bottomInsetPadding = bottomInsetPadding,
                            onOpenSearch = {
                                navController.navigate(LibraryRoute(openSearch = true))
                            },
                            onOpenLibraryAll = {
                                navController.navigate(LibraryRoute(initialFilter = LibraryTabFilter.VIDEOS.name))
                            },
                            onOpenFolders = {
                                navController.navigate(LibraryRoute(initialFilter = LibraryTabFilter.FOLDERS.name))
                            },
                            onOpenHistory = { navController.navigate(HistoryRoute) },
                            onOpenBookmarks = { navController.navigate(BookmarksRoute) },
                            onOpenSettings = { navigateToTab("settings") },
                            onOpenAbout = { navController.navigate(AboutRoute) },
                            onPlayVideo = { video, queue -> playVideoAndOpenPlayer(video, queue) },
                            onToast = { showToast(it) }
                        )
                    }

                    composable<LibraryRoute> { entry ->
                        val args = entry.toRoute<LibraryRoute>()
                        LaunchedEffect(args.initialFilter, args.openSearch) {
                            args.initialFilter?.let { raw ->
                                runCatching { LibraryTabFilter.valueOf(raw) }.getOrNull()?.let {
                                    libraryVm.selectFilter(it)
                                }
                            }
                            if (args.openSearch) {
                                libraryVm.setSearchActive(true)
                            }
                        }
                        LibraryScreen(
                            viewModel = libraryVm,
                            libraryRepository = container.libraryRepository,
                            nowPlayingVideoId = playerState.currentVideo?.id,
                            isPlaying = playerState.isPlaying,
                            bottomInsetPadding = bottomInsetPadding,
                            onTogglePlayPause = { container.playerController.togglePlayPause() },
                            onPlayVideo = { video, queue -> playVideoAndOpenPlayer(video, queue) },
                            onOpenPlaylist = { playlist ->
                                navController.navigate(PlaylistRoute(initialPlaylistId = playlist.id))
                            },
                            onToast = { showToast(it) }
                        )
                    }

                    composable<PlaylistRoute> { entry ->
                        val args = entry.toRoute<PlaylistRoute>()
                        PlaylistScreen(
                            viewModel = playlistVm,
                            libraryRepository = container.libraryRepository,
                            nowPlayingVideoId = playerState.currentVideo?.id,
                            isPlaying = playerState.isPlaying,
                            bottomInsetPadding = bottomInsetPadding,
                            initialPlaylistId = args.initialPlaylistId,
                            onBack = { navController.popBackStack() },
                            onTogglePlayPause = { container.playerController.togglePlayPause() },
                            onPlayVideo = { video, queue -> playVideoAndOpenPlayer(video, queue) },
                            onToast = { showToast(it) }
                        )
                    }

                    composable<HistoryRoute> {
                        HistoryScreen(
                            viewModel = homeVm,
                            libraryRepository = container.libraryRepository,
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = { navController.popBackStack() },
                            onPlayVideo = { video, posMs ->
                                playVideoAndOpenPlayer(video, listOf(video), overridePosMs = posMs)
                            }
                        )
                    }

                    composable<BookmarksRoute> {
                        BookmarksScreen(
                            viewModel = homeVm,
                            libraryRepository = container.libraryRepository,
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = { navController.popBackStack() },
                            onPlayVideoAt = { video, posMs ->
                                playVideoAndOpenPlayer(video, listOf(video), overridePosMs = posMs)
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            viewModel = settingsVm,
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navigateToTab("home")
                                }
                            },
                            onOpenCategory = { cat ->
                                if (cat == SettingsCategory.ABOUT) {
                                    navController.navigate(AboutRoute)
                                } else {
                                    navController.navigate(SettingsCategoryRoute(cat.name))
                                }
                            },
                            onExitApp = onExitApp
                        )
                    }

                    composable<SettingsCategoryRoute> { entry ->
                        val args = entry.toRoute<SettingsCategoryRoute>()
                        val category = runCatching { SettingsCategory.valueOf(args.categoryName) }
                            .getOrDefault(SettingsCategory.APPEARANCE)
                        SettingsSubScreenHost(
                            category = category,
                            viewModel = settingsVm,
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = { navController.popBackStack() },
                            onOpenPatternSetup = { navController.navigate(PatternSetupRoute) },
                            onShowSwipeTip = { manualShowSwipeTip = true }
                        )
                    }

                    composable<AboutRoute> {
                        AboutScreen(
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = { navController.popBackStack() },
                            onCheckLibrary = {
                                settingsVm.rescanLibrary { count ->
                                    showToast(context.getString(R.string.scan_complete_count, count))
                                }
                            },
                            onOpenLicences = { navController.navigate(LicencesRoute) }
                        )
                    }

                    composable<LicencesRoute> {
                        OpenSourceLicencesScreen(
                            bottomInsetPadding = bottomInsetPadding,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<PatternSetupRoute> {
                        val setupVm: AppLockViewModel = viewModel(
                            key = "setup_lock_vm_${System.identityHashCode(it)}",
                            factory = AppLockViewModel.Factory(container.appLockManager, AppLockMode.SETUP_NEW)
                        )
                        AppLockScreen(
                            viewModel = setupVm,
                            canNavigateBack = true,
                            onBack = { navController.popBackStack() },
                            onUnlocked = { navController.popBackStack() },
                            onPatternSaved = { navController.popBackStack() },
                            onToast = { showToast(it) }
                        )
                    }

                    composable<PlayerRoute> {
                        PlayerScreen(
                            viewModel = playerVm,
                            isInPipMode = isInPipMode,
                            isTabletopHalfOpen = isTabletopHalfOpen,
                            onEnterPip = onEnterPip,
                            onBack = { navController.popBackStack() },
                            onToast = ::showToast
                        )
                    }
                }

                // Bottom chrome stack (MiniPlayer + Floating TabBar)
                if (!isOnPlayerRoute) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        if (showMiniPlayerBar) {
                            playerState.currentVideo?.let { current ->
                                MiniPlayer(
                                    video = current,
                                    imageLoader = container.thumbnailManager.getImageLoader(prefs.thumbnailCacheLimitMb),
                                    isPlaying = playerState.isPlaying,
                                    positionMs = playerState.positionMs,
                                    durationMs = playerState.durationMs,
                                    onTogglePlayPause = { container.playerController.togglePlayPause() },
                                    onClose = { container.playerController.stopAndDismissSession() },
                                    onOpenPlayer = {
                                        navController.navigate(PlayerRoute) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }

                        if (showBottomTabBar) {
                            TabBarFloating(
                                items = tabItems,
                                selectedId = selectedTabId,
                                onSelect = ::navigateToTab
                            )
                        } else if (showMiniPlayerBar) {
                            Spacer(modifier = Modifier.navigationBarsPadding().height(12.dp))
                        }
                    }

                    // Draggable Floating Mini Player when Keep Playing in Window is enabled
                    if (playerState.hasActiveSession && floatingVisible) {
                        val frac = if (playerState.durationMs > 0L) {
                            playerState.positionMs.toFloat() / playerState.durationMs.toFloat()
                        } else 0f
                        FloatingMiniPlayer(
                            player = PlaybackServiceBridge.activePlayer,
                            isPlaying = playerState.isPlaying,
                            progressFraction = frac,
                            onTogglePlayPause = { container.playerController.togglePlayPause() },
                            onClose = { container.playerController.dismissFloatingPlayerAndStop() },
                            onExpandToFullPlayer = {
                                container.playerController.hideFloatingPlayer()
                                navController.navigate(PlayerRoute) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                // Toast host
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 16.dp)
                ) {
                    PheranToast(
                        message = toastState?.message,
                        actionLabel = toastState?.actionLabel,
                        onAction = {
                            toastState?.onAction?.invoke()
                            toastState = null
                        }
                    )
                }

                // Manual tip replay from Settings > Playback > Show tips again
                if (manualShowSwipeTip) {
                    TipOverlay(
                        onGotIt = {
                            manualShowSwipeTip = false
                            scope.launch { container.preferencesRepository.setSwipeTipShown(true) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PheranNavigationRail(
    items: List<TabBarItem>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val tokens = PheranThemeTokens.tokens
    GlassSurface(
        level = GlassLevel.HIGH,
        shape = RoundedCornerShape(ThemeDimensions.RadiusLg),
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
            .width(84.dp)
            .fillMaxHeight()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp, horizontal = 6.dp)
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                val color = if (isSelected) tokens.accentText else tokens.muted
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val itemShape = RoundedCornerShape(ThemeDimensions.RadiusMd)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                        .testTag(item.testTag)
                        .pheranFocusRing(itemShape, isFocused)
                        .then(
                            if (isSelected) {
                                Modifier.themeSurfaceShadow(
                                    shape = itemShape,
                                    shadowLevel = ShadowLevel.PRESSED,
                                    backgroundColor = tokens.surface2,
                                    borderColor = Color.Transparent,
                                    borderWidth = 0.dp
                                )
                            } else Modifier
                        )
                        .clip(itemShape)
                        .focusable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Tab
                        ) { onSelect(item.id) }
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                            contentDescription = item.label
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = PheranThemeTokens.typography.caption,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                    }
                }
            }
        }
    }
}
