package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.example.data.prefs.PheranPreferences
import com.example.library.VideoItem
import com.example.playback.PipHelper
import com.example.ui.navigation.PheranAppRoot
import com.example.ui.theme.PheranTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val appContainer: AppContainer
        get() = (application as PheranApplication).container

    private var isLocked by mutableStateOf(false)
    private var isInPipMode by mutableStateOf(false)
    private var isTabletopHalfOpen by mutableStateOf(false)
    private var pendingExternalVideo by mutableStateOf<VideoItem?>(null)

    private var lastBackgroundedElapsedMs: Long = 0L
    private var isCurrentlyOnPlayer: Boolean = false
    private var isCurrentlyPlaying: Boolean = false
    private var currentVideoWidth: Int = 0
    private var currentVideoHeight: Int = 0

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                lifecycleScope.launch {
                    val prefs = appContainer.preferencesRepository.preferences.first()
                    if (appContainer.appLockManager.isLockConfigured() && prefs.lockOnScreenOff) {
                        isLocked = true
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialThemeMode = appContainer.preferencesRepository.readThemeModeSync()
        val systemDarkInit = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialResolved = com.example.ui.theme.resolveThemeMode(initialThemeMode, systemDarkInit)
        val initialTokens = com.example.ui.theme.tokensFor(initialResolved)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.argb(
            (initialTokens.bg.alpha * 255).toInt(),
            (initialTokens.bg.red * 255).toInt(),
            (initialTokens.bg.green * 255).toInt(),
            (initialTokens.bg.blue * 255).toInt()
        )))

        isLocked = appContainer.appLockManager.isLockConfigured()
        handleIncomingIntent(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        }

        // Observe foldable half-open (tabletop) posture
        lifecycleScope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity)
                .windowLayoutInfo(this@MainActivity)
                .collect { layoutInfo ->
                    val fold = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                    isTabletopHalfOpen = fold != null &&
                        fold.state == FoldingFeature.State.HALF_OPENED &&
                        fold.orientation == FoldingFeature.Orientation.HORIZONTAL
                }
        }

        setContent {
            val prefs by appContainer.preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = PheranPreferences(themeMode = initialThemeMode)
            )
            val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val resolved = com.example.ui.theme.resolveThemeMode(prefs.themeMode, isSystemDark)
            val useDarkSystemIcons = resolved != com.example.ui.theme.ResolvedTheme.DARK
            androidx.compose.runtime.SideEffect {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = useDarkSystemIcons
                controller.isAppearanceLightNavigationBars = useDarkSystemIcons
            }
            PheranTheme(
                themeMode = prefs.themeMode,
                accentOption = prefs.accentOption,
                reduceTransparency = prefs.reduceTransparency
            ) {
                PheranAppRoot(
                    container = appContainer,
                    isLocked = isLocked,
                    isInPipMode = isInPipMode,
                    isTabletopHalfOpen = isTabletopHalfOpen,
                    pendingExternalVideo = pendingExternalVideo,
                    onConsumeExternalVideo = { pendingExternalVideo = null },
                    onUnlocked = { isLocked = false },
                    onEnterPip = { w, h ->
                        PipHelper.enterPip(this@MainActivity, w, h)
                    },
                    onPlayerScreenStateChanged = { onPlayer, playing, w, h ->
                        isCurrentlyOnPlayer = onPlayer
                        isCurrentlyPlaying = playing
                        currentVideoWidth = w
                        currentVideoHeight = h
                        PipHelper.updateAutoEnterPip(
                            activity = this@MainActivity,
                            shouldAutoEnter = onPlayer && playing,
                            width = w,
                            height = h
                        )
                    },
                    onExitApp = {
                        appContainer.playerController.exitAppCompletely()
                        finishAndRemoveTask()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            lifecycleScope.launch {
                pendingExternalVideo = appContainer.libraryRepository.resolveExternalVideoUri(uri)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (lastBackgroundedElapsedMs > 0L && appContainer.appLockManager.isLockConfigured()) {
            lifecycleScope.launch {
                val prefs = appContainer.preferencesRepository.preferences.first()
                val elapsedMs = SystemClock.elapsedRealtime() - lastBackgroundedElapsedMs
                if (elapsedMs >= prefs.lockTimeoutSeconds * 1000L) {
                    isLocked = true
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            lastBackgroundedElapsedMs = SystemClock.elapsedRealtime()
            appContainer.playerController.persistCurrentResume(force = true)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && isCurrentlyOnPlayer && isCurrentlyPlaying) {
            PipHelper.enterPip(this, currentVideoWidth, currentVideoHeight)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
    }
}
