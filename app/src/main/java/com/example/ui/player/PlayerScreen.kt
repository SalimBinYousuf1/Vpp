package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.library.AspectRatioMode
import com.example.library.MetadataHelper
import com.example.library.SubtitleBgMode
import com.example.library.VideoDetailedInfo
import com.example.playback.GestureMath
import com.example.playback.PipHelper
import com.example.playback.PlayerPlaybackError
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PlayerBottomAction
import com.example.ui.components.PlayerBottomBar
import com.example.ui.components.PlayerControls
import com.example.ui.components.ProgressRing
import com.example.ui.components.SeekBar
import com.example.ui.components.TipOverlay
import com.example.ui.components.VerticalGestureSlider
import com.example.ui.components.VideoInfoSheet
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PheranThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    isInPipMode: Boolean,
    isTabletopHalfOpen: Boolean,
    onEnterPip: (width: Int, height: Int) -> Unit,
    onBack: () -> Unit,
    onToast: (String, String?, (() -> Unit)?) -> Unit
) {
    val colors = PheranThemeTokens.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val eqState by viewModel.equalizerState.collectAsStateWithLifecycle()

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionPulse by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf(PlayerActiveSheet.NONE) }
    var detailedInfo by remember { mutableStateOf<VideoDetailedInfo?>(null) }
    var videoSurfaceView by remember { mutableStateOf<SurfaceView?>(null) }

    // Brightness & Volume normalized 0f..1f
    var brightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.55f
        )
    }
    var volume by remember {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        mutableFloatStateOf(curVol.toFloat() / maxVol.toFloat())
    }

    // Gesture feedback indicators
    var seekPreviewMs by remember { mutableStateOf<Long?>(null) }
    var doubleTapAccumSeconds by remember { mutableIntStateOf(0) }
    var doubleTapSideRight by remember { mutableStateOf(true) }
    var lastDoubleTapAtMs by remember { mutableLongStateOf(0L) }
    var slowHwBannerDismissed by remember(uiState.currentVideo?.id) { mutableStateOf(false) }

    // Toast listener from ViewModel
    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { event ->
            when (event) {
                is PlayerToastEvent.Plain -> onToast(event.message, null, null)
                is PlayerToastEvent.SnapshotSaved -> {
                    val msg = context.getString(R.string.snapshot_saved)
                    val action = context.getString(R.string.view)
                    onToast(msg, action) {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(event.uri, "image/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                }
            }
        }
    }

    // Auto-hide controls after 3s while playing
    LaunchedEffect(controlsVisible, uiState.isPlaying, activeSheet, detailedInfo, uiState.controlsLocked, interactionPulse) {
        if (controlsVisible && uiState.isPlaying && activeSheet == PlayerActiveSheet.NONE &&
            detailedInfo == null && !uiState.controlsLocked
        ) {
            delay(3000L)
            controlsVisible = false
        }
    }

    // Clear double-tap ripple pill after 900ms
    LaunchedEffect(lastDoubleTapAtMs, doubleTapAccumSeconds) {
        if (doubleTapAccumSeconds != 0) {
            delay(900L)
            doubleTapAccumSeconds = 0
        }
    }

    // Restore brightness and orientation on leaving PlayerScreen
    DisposableEffect(activity) {
        val window = activity?.window
        val initialBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = initialBrightness
                w.attributes = lp
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Apply keep screen on flag
    LaunchedEffect(prefs.keepScreenOn, uiState.isPlaying, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (prefs.keepScreenOn && uiState.isPlaying) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Apply orientation lock
    LaunchedEffect(uiState.orientationLocked, activity) {
        activity ?: return@LaunchedEffect
        activity.requestedOrientation = if (uiState.orientationLocked) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun applyBrightness(norm: Float) {
        val clamped = norm.coerceIn(0.02f, 1f)
        brightness = clamped
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = clamped
            w.attributes = lp
        }
    }

    fun applyVolume(norm: Float) {
        val clamped = norm.coerceIn(0f, 1f)
        volume = clamped
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * maxVol).roundToInt().coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun bumpControls() {
        controlsVisible = true
        interactionPulse++
    }

    BackHandler {
        when {
            detailedInfo != null -> detailedInfo = null
            activeSheet != PlayerActiveSheet.NONE -> activeSheet = PlayerActiveSheet.NONE
            !prefs.swipeTipShown -> viewModel.markSwipeTipShown()
            uiState.controlsLocked -> viewModel.setControlsLocked(false)
            else -> {
                viewModel.onLeaveScreen()
                onBack()
            }
        }
    }

    val exoPlayer = viewModel.playerController.activeExoPlayer()

    val videoSurfaceComposable: @Composable (Modifier) -> Unit = { surfaceMod ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = surfaceMod.background(Color(0xFF0E1013))
        ) {
            val aspectBoxModifier = when (uiState.aspectMode) {
                AspectRatioMode.RATIO_16_9 -> Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                AspectRatioMode.RATIO_4_3 -> Modifier
                    .fillMaxHeight()
                    .aspectRatio(4f / 3f)
                AspectRatioMode.CROP_2X -> Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = 2f, scaleY = 2f)
                else -> Modifier.fillMaxSize()
            }

            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            player = exoPlayer
                        }
                    },
                    update = { pv ->
                        if (pv.player !== exoPlayer) pv.player = exoPlayer
                        pv.resizeMode = when (uiState.aspectMode) {
                            AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioMode.FILL, AspectRatioMode.CROP_2X -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                        val sv = pv.videoSurfaceView as? SurfaceView
                        if (sv != null && videoSurfaceView !== sv) {
                            videoSurfaceView = sv
                        }
                    },
                    modifier = aspectBoxModifier
                )
            }

            // Custom styled subtitle cue overlay
            if (uiState.activeSubtitleText.isNotBlank()) {
                val style = prefs.subtitleStyle
                val align = if (style.positionTop) Alignment.TopCenter else Alignment.BottomCenter
                val topPad = if (style.positionTop) 72.dp else 0.dp
                val bottomPad = when {
                    style.positionTop -> 0.dp
                    isInPipMode -> 10.dp
                    controlsVisible -> 196.dp
                    else -> 42.dp
                }
                val bgColor = when (style.bgMode) {
                    SubtitleBgMode.NONE -> Color.Transparent
                    SubtitleBgMode.TRANSLUCENT -> Color.Black.copy(alpha = 0.56f)
                    SubtitleBgMode.SOLID -> Color.Black.copy(alpha = 0.90f)
                }
                Box(
                    modifier = Modifier
                        .align(align)
                        .padding(start = 24.dp, end = 24.dp, top = topPad, bottom = bottomPad)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = uiState.activeSubtitleText,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = style.textSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(style.textColorArgb.toInt()),
                            textAlign = TextAlign.Center,
                            shadow = if (style.outline) {
                                Shadow(color = Color.Black, offset = Offset(1.5f, 1.5f), blurRadius = 4f)
                            } else null
                        )
                    )
                }
            }
        }
    }

    val controlsOverlayComposable: @Composable (Modifier) -> Unit = { overlayMod ->
        Box(modifier = overlayMod) {
            // Subtle video scrim
            AnimatedVisibility(
                visible = controlsVisible && !uiState.controlsLocked,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.videoScrimBrush)
                )
            }

            // 4K slow hardware decoding notice
            if (uiState.showSlowHardwareWarning && !slowHwBannerDismissed && !uiState.controlsLocked) {
                GlassSurface(
                    level = GlassLevel.CONTROL,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                        .clickable { slowHwBannerDismissed = true }
                ) {
                    Text(
                        text = stringResource(R.string.hardware_decoding_slow_warning),
                        style = PheranThemeTokens.typography.caption,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Buffering indicator
            if (uiState.isBuffering && uiState.error == null) {
                ProgressRing(
                    size = 32.dp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Double-tap seek feedback pill
            if (doubleTapAccumSeconds != 0) {
                val label = if (doubleTapAccumSeconds > 0) {
                    "+${doubleTapAccumSeconds}s"
                } else {
                    "${doubleTapAccumSeconds}s"
                }
                GlassSurface(
                    level = GlassLevel.CONTROL,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(if (doubleTapSideRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 36.dp)
                ) {
                    Text(
                        text = label,
                        style = PheranThemeTokens.typography.headline,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Horizontal drag seek preview pill
            seekPreviewMs?.let { preview ->
                GlassSurface(
                    level = GlassLevel.CONTROL,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "${MetadataHelper.formatDurationClock(preview)} / ${MetadataHelper.formatDurationClock(uiState.durationMs)}",
                        style = PheranThemeTokens.typography.title2,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Controls locked state: only show unlock button
            if (uiState.controlsLocked) {
                GlassRoundButton(
                    icon = PheranIcons.Lock,
                    contentDescription = stringResource(R.string.unlock_controls),
                    onClick = {
                        viewModel.setControlsLocked(false)
                        bumpControls()
                    },
                    visualSize = 52.dp,
                    iconSize = 24.dp,
                    level = GlassLevel.CONTROL,
                    tint = colors.accent,
                    testTag = "player_unlock_button",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp)
                )
            }

            // Main HUD Controls
            AnimatedVisibility(
                visible = controlsVisible && !uiState.controlsLocked && uiState.error == null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    // Top Bar: Back on left, CC + More on right (No Cast per D4)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                    ) {
                        GlassRoundButton(
                            icon = PheranIcons.BackChevron,
                            contentDescription = stringResource(R.string.back),
                            onClick = {
                                viewModel.onLeaveScreen()
                                onBack()
                            },
                            level = GlassLevel.CONTROL,
                            tint = Color.White,
                            testTag = "player_back_button"
                        )

                        GlassSurface(
                            level = GlassLevel.CONTROL,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                GlassRoundButton(
                                    icon = PheranIcons.Subtitles,
                                    contentDescription = stringResource(R.string.subtitles),
                                    onClick = {
                                        bumpControls()
                                        activeSheet = PlayerActiveSheet.SUBTITLES
                                    },
                                    visualSize = 40.dp,
                                    iconSize = 20.dp,
                                    level = GlassLevel.LOW,
                                    tint = if (uiState.selectedSubtitleId != null) colors.accent else Color.White,
                                    testTag = "player_cc_button"
                                )
                                GlassRoundButton(
                                    icon = PheranIcons.MoreVert,
                                    contentDescription = stringResource(R.string.more),
                                    onClick = {
                                        bumpControls()
                                        activeSheet = PlayerActiveSheet.MORE_MENU
                                    },
                                    visualSize = 40.dp,
                                    iconSize = 20.dp,
                                    level = GlassLevel.LOW,
                                    tint = Color.White,
                                    testTag = "player_top_more_button"
                                )
                            }
                        }
                    }

                    // Edge Brightness & Volume sliders + Center Transport Controls
                    val leftIsVolume = prefs.swapBrightnessVolume
                    VerticalGestureSlider(
                        value = if (leftIsVolume) volume else brightness,
                        icon = if (leftIsVolume) PheranIcons.Speaker else PheranIcons.BrightnessSun,
                        labelDescription = stringResource(if (leftIsVolume) R.string.volume else R.string.brightness),
                        onValueChange = { v ->
                            bumpControls()
                            if (leftIsVolume) applyVolume(v) else applyBrightness(v)
                        },
                        testTag = if (leftIsVolume) "player_volume_slider" else "player_brightness_slider",
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    PlayerControls(
                        isPlaying = uiState.isPlaying,
                        hasPrevious = uiState.hasPrevious,
                        hasNext = uiState.hasNext,
                        onPrevious = {
                            bumpControls()
                            viewModel.skipPrevious()
                        },
                        onTogglePlayPause = {
                            bumpControls()
                            viewModel.togglePlayPause()
                        },
                        onNext = {
                            bumpControls()
                            viewModel.skipNext()
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )

                    VerticalGestureSlider(
                        value = if (leftIsVolume) brightness else volume,
                        icon = if (leftIsVolume) PheranIcons.BrightnessSun else PheranIcons.Speaker,
                        labelDescription = stringResource(if (leftIsVolume) R.string.brightness else R.string.volume),
                        onValueChange = { v ->
                            bumpControls()
                            if (leftIsVolume) applyBrightness(v) else applyVolume(v)
                        },
                        testTag = if (leftIsVolume) "player_brightness_slider" else "player_volume_slider",
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )

                    // Bottom Stack: Seek bar -> Now playing card -> Action bar
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                    ) {
                        // Seek bar row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = MetadataHelper.formatDurationClock(uiState.positionMs),
                                style = PheranThemeTokens.typography.timecode,
                                color = Color.White
                            )
                            SeekBar(
                                positionMs = uiState.positionMs,
                                durationMs = uiState.durationMs,
                                onSeek = { pos ->
                                    bumpControls()
                                    viewModel.seekTo(pos)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = MetadataHelper.formatDurationClock(uiState.durationMs),
                                style = PheranThemeTokens.typography.timecode,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            GlassRoundButton(
                                icon = PheranIcons.Expand,
                                contentDescription = stringResource(R.string.aspect_mode),
                                onClick = {
                                    bumpControls()
                                    val modes = AspectRatioMode.entries
                                    val next = modes[(modes.indexOf(uiState.aspectMode) + 1) % modes.size]
                                    viewModel.setAspectMode(next)
                                    viewModel.onShowToast(next.label)
                                },
                                visualSize = 36.dp,
                                iconSize = 18.dp,
                                level = GlassLevel.CONTROL,
                                tint = Color.White,
                                testTag = "player_aspect_button"
                            )
                        }

                        // Now playing info card (64 dp)
                        uiState.currentVideo?.let { video ->
                            val imgLoader = viewModel.libraryRepository.thumbnailManager.getCurrentImageLoader()
                            GlassSurface(
                                level = GlassLevel.CONTROL,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp)
                                ) {
                                    VideoThumbnailBox(
                                        video = video,
                                        imageLoader = imgLoader,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.size(width = 80.dp, height = 46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            style = PheranThemeTokens.typography.headline,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = video.metadataSummary,
                                            style = PheranThemeTokens.typography.subhead,
                                            color = Color.White.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (video.resolutionLabel.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        GlassSurface(
                                            level = GlassLevel.HIGH,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = video.resolutionLabel,
                                                style = PheranThemeTokens.typography.caption,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom action bar (64 dp)
                        val drmMsg = stringResource(R.string.snapshot_drm_blocked)
                        val failMsg = stringResource(R.string.snapshot_failed)
                        PlayerBottomBar(
                            actions = listOf(
                                PlayerBottomAction(
                                    icon = PheranIcons.Lock,
                                    contentDescription = stringResource(R.string.lock_controls),
                                    active = uiState.controlsLocked,
                                    testTag = "player_lock_action",
                                    onClick = { viewModel.setControlsLocked(true) }
                                ),
                                PlayerBottomAction(
                                    icon = PheranIcons.ScreenRotate,
                                    contentDescription = stringResource(R.string.rotate_lock),
                                    active = uiState.orientationLocked,
                                    testTag = "player_rotate_action",
                                    onClick = {
                                        bumpControls()
                                        viewModel.setOrientationLocked(!uiState.orientationLocked)
                                    }
                                ),
                                PlayerBottomAction(
                                    icon = PheranIcons.Snapshot,
                                    contentDescription = stringResource(R.string.snapshot),
                                    active = false,
                                    testTag = "player_snapshot_action",
                                    onClick = {
                                        bumpControls()
                                        viewModel.captureSnapshot(videoSurfaceView, drmMsg, failMsg)
                                    }
                                ),
                                PlayerBottomAction(
                                    icon = PheranIcons.Playlist,
                                    contentDescription = stringResource(R.string.queue),
                                    active = activeSheet == PlayerActiveSheet.QUEUE,
                                    testTag = "player_queue_action",
                                    onClick = {
                                        bumpControls()
                                        activeSheet = PlayerActiveSheet.QUEUE
                                    }
                                ),
                                PlayerBottomAction(
                                    icon = PheranIcons.MoreHoriz,
                                    contentDescription = stringResource(R.string.more),
                                    active = activeSheet == PlayerActiveSheet.MORE_MENU,
                                    testTag = "player_more_action",
                                    onClick = {
                                        bumpControls()
                                        activeSheet = PlayerActiveSheet.MORE_MENU
                                    }
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    // Gesture surface attaching tap, double-tap, horizontal drag, vertical brightness/volume, and pinch
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1013))
    ) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val gesturedModifier = if (!isInPipMode && !uiState.controlsLocked && uiState.error == null) {
            Modifier
                .pointerInput(prefs.gestureDoubleTap, prefs.seekStepSeconds) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                            if (controlsVisible) interactionPulse++
                        },
                        onDoubleTap = { offset ->
                            val third = containerW / 3f
                            when {
                                offset.x < third && prefs.gestureDoubleTap -> {
                                    val stepSec = prefs.seekStepSeconds
                                    viewModel.seekBy(-stepSec * 1000L)
                                    val now = System.currentTimeMillis()
                                    doubleTapAccumSeconds = if (now - lastDoubleTapAtMs < 900L && !doubleTapSideRight) {
                                        doubleTapAccumSeconds - stepSec
                                    } else {
                                        -stepSec
                                    }
                                    doubleTapSideRight = false
                                    lastDoubleTapAtMs = now
                                }
                                offset.x > third * 2f && prefs.gestureDoubleTap -> {
                                    val stepSec = prefs.seekStepSeconds
                                    viewModel.seekBy(stepSec * 1000L)
                                    val now = System.currentTimeMillis()
                                    doubleTapAccumSeconds = if (now - lastDoubleTapAtMs < 900L && doubleTapSideRight) {
                                        doubleTapAccumSeconds + stepSec
                                    } else {
                                        stepSec
                                    }
                                    doubleTapSideRight = true
                                    lastDoubleTapAtMs = now
                                }
                                else -> {
                                    viewModel.togglePlayPause()
                                }
                            }
                        }
                    )
                }
                .pointerInput(
                    prefs.gestureHorizontalSeek,
                    prefs.gestureBrightness,
                    prefs.gestureVolume,
                    prefs.swapBrightnessVolume,
                    uiState.durationMs
                ) {
                    var dragMode = 0 // 0=undecided, 1=horiz, 2=vert-left, 3=vert-right
                    var horizTotalDx = 0f
                    var startPosMs = 0L
                    detectDragGestures(
                        onDragStart = { start ->
                            dragMode = 0
                            horizTotalDx = 0f
                            startPosMs = uiState.positionMs
                        },
                        onDragEnd = {
                            if (dragMode == 1 && seekPreviewMs != null) {
                                viewModel.seekTo(seekPreviewMs!!)
                            }
                            seekPreviewMs = null
                            dragMode = 0
                        },
                        onDragCancel = {
                            seekPreviewMs = null
                            dragMode = 0
                        }
                    ) { change, dragAmount ->
                        if (dragMode == 0 && (abs(dragAmount.x) > 4f || abs(dragAmount.y) > 4f)) {
                            dragMode = if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                if (prefs.gestureHorizontalSeek) 1 else -1
                            } else {
                                val isRight = change.position.x > containerW / 2f
                                if (isRight) 3 else 2
                            }
                        }
                        when (dragMode) {
                            1 -> {
                                change.consume()
                                horizTotalDx += dragAmount.x
                                val delta = GestureMath.calculateSeekDeltaMs(horizTotalDx, containerW, uiState.durationMs)
                                seekPreviewMs = GestureMath.clampTargetPositionMs(startPosMs, delta, uiState.durationMs)
                            }
                            2 -> {
                                val useVolume = prefs.swapBrightnessVolume
                                val enabled = if (useVolume) prefs.gestureVolume else prefs.gestureBrightness
                                if (enabled) {
                                    change.consume()
                                    if (useVolume) {
                                        applyVolume(GestureMath.calculateVerticalAdjustment(volume, dragAmount.y, containerH))
                                    } else {
                                        applyBrightness(GestureMath.calculateVerticalAdjustment(brightness, dragAmount.y, containerH))
                                    }
                                }
                            }
                            3 -> {
                                val useBrightness = prefs.swapBrightnessVolume
                                val enabled = if (useBrightness) prefs.gestureBrightness else prefs.gestureVolume
                                if (enabled) {
                                    change.consume()
                                    if (useBrightness) {
                                        applyBrightness(GestureMath.calculateVerticalAdjustment(brightness, dragAmount.y, containerH))
                                    } else {
                                        applyVolume(GestureMath.calculateVerticalAdjustment(volume, dragAmount.y, containerH))
                                    }
                                }
                            }
                        }
                    }
                }
                .pointerInput(uiState.aspectMode) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom > 1.08f || zoom < 0.92f) {
                            val next = GestureMath.nextAspectModeOnPinch(uiState.aspectMode, zoom)
                            if (next != uiState.aspectMode) {
                                viewModel.setAspectMode(next)
                            }
                        }
                    }
                }
        } else Modifier

        if (isTabletopHalfOpen && !isInPipMode) {
            // Foldable half-open posture (Section 7): video in upper half, controls in lower half
            Column(modifier = Modifier.fillMaxSize()) {
                videoSurfaceComposable(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(gesturedModifier)
                )
                controlsOverlayComposable(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                videoSurfaceComposable(Modifier.fillMaxSize().then(gesturedModifier))
                if (!isInPipMode) {
                    controlsOverlayComposable(Modifier.fillMaxSize())
                }
            }
        }

        // Error Cards (Section 6.3.1)
        uiState.error?.let { err ->
            val currentVideo = uiState.currentVideo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(24.dp)
            ) {
                when (err) {
                    is PlayerPlaybackError.Unsupported -> EmptyState(
                        icon = PheranIcons.PlayOutline,
                        title = stringResource(R.string.player_unsupported_title),
                        body = stringResource(R.string.player_unsupported_codec, err.codecName),
                        primaryActionLabel = stringResource(R.string.open_in_another_app),
                        onPrimaryAction = {
                            currentVideo?.let { v ->
                                val intent = viewModel.libraryRepository.fileActions.createOpenInAnotherAppIntent(v)
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        secondaryActionLabel = stringResource(R.string.back),
                        onSecondaryAction = onBack,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                    is PlayerPlaybackError.Corrupted -> EmptyState(
                        icon = PheranIcons.Info,
                        title = stringResource(R.string.player_corrupted_title),
                        body = stringResource(R.string.player_unsupported_codec, err.codecName),
                        primaryActionLabel = stringResource(R.string.open_in_another_app),
                        onPrimaryAction = {
                            currentVideo?.let { v ->
                                val intent = viewModel.libraryRepository.fileActions.createOpenInAnotherAppIntent(v)
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        secondaryActionLabel = stringResource(R.string.back),
                        onSecondaryAction = onBack,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                    PlayerPlaybackError.MissingFile -> EmptyState(
                        icon = PheranIcons.Trash,
                        title = stringResource(R.string.player_missing_title),
                        body = currentVideo?.displayName ?: "",
                        primaryActionLabel = stringResource(R.string.remove_from_library),
                        onPrimaryAction = {
                            viewModel.removeCurrentMissingFromLibrary()
                            onBack()
                        },
                        secondaryActionLabel = stringResource(R.string.back),
                        onSecondaryAction = onBack,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
            }
        }

        // Player Sheets
        if (!isInPipMode) {
            when (activeSheet) {
                PlayerActiveSheet.QUEUE -> QueueSheet(
                    queue = uiState.queue,
                    currentIndex = uiState.currentIndex,
                    imageLoader = viewModel.libraryRepository.thumbnailManager.getCurrentImageLoader(),
                    onSelectVideo = { viewModel.playQueueItem(it) },
                    onMoveItem = { from, to ->
                        val mutable = uiState.queue.toMutableList()
                        if (from in mutable.indices && to in mutable.indices) {
                            val item = mutable.removeAt(from)
                            mutable.add(to, item)
                            viewModel.updateQueue(mutable)
                        }
                    },
                    onClearQueue = { viewModel.clearQueueKeepingCurrent() },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.SUBTITLES -> SubtitlesSheet(
                    tracks = uiState.subtitleTracks,
                    selectedTrackId = uiState.selectedSubtitleId,
                    delayMs = uiState.subtitleDelayMs,
                    onSelectTrack = { viewModel.selectSubtitleTrack(it) },
                    onImportSubtitle = { viewModel.importSubtitle(it) },
                    onOpenStyle = { activeSheet = PlayerActiveSheet.SUBTITLE_STYLE },
                    onChangeDelayMs = { viewModel.setSubtitleDelayMs(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.SUBTITLE_STYLE -> SubtitleStyleSheet(
                    style = prefs.subtitleStyle,
                    onUpdateStyle = { viewModel.updateSubtitleStyle(it) },
                    onBack = { activeSheet = PlayerActiveSheet.SUBTITLES }
                )

                PlayerActiveSheet.MORE_MENU -> PlayerMoreMenuSheet(
                    speed = uiState.speed,
                    loopMode = uiState.loopMode,
                    aspectMode = uiState.aspectMode,
                    isPipSupported = PipHelper.isPipSupported(context),
                    hasAudioTracks = uiState.audioTracks.isNotEmpty(),
                    onSelectAudioTrack = { activeSheet = PlayerActiveSheet.AUDIO_TRACK },
                    onSelectSpeed = { activeSheet = PlayerActiveSheet.SPEED },
                    onSelectLoop = { activeSheet = PlayerActiveSheet.LOOP },
                    onSelectAspect = { activeSheet = PlayerActiveSheet.ASPECT_RATIO },
                    onSelectEqualizer = { activeSheet = PlayerActiveSheet.EQUALIZER },
                    onBookmarkMoment = {
                        val timeStr = MetadataHelper.formatDurationClock(uiState.positionMs)
                        viewModel.addBookmark(context.getString(R.string.bookmark_at_label, timeStr))
                        onToast(context.getString(R.string.bookmark_saved), null, null)
                    },
                    onEnterPip = {
                        onEnterPip(uiState.videoWidth, uiState.videoHeight)
                    },
                    onShowVideoInfo = {
                        activeSheet = PlayerActiveSheet.NONE
                        detailedInfo = viewModel.readDetailedInfo()
                    },
                    onShare = {
                        uiState.currentVideo?.let { v ->
                            val shareIntent = viewModel.libraryRepository.fileActions.createShareIntent(v)
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, v.title))
                            }
                        }
                    },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.SPEED -> SpeedPickerSheet(
                    currentSpeed = uiState.speed,
                    onSelectSpeed = { viewModel.setSpeed(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.LOOP -> LoopPickerSheet(
                    currentMode = uiState.loopMode,
                    onSelectMode = { viewModel.setLoopMode(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.ASPECT_RATIO -> AspectRatioSheet(
                    currentMode = uiState.aspectMode,
                    onSelectMode = { viewModel.setAspectMode(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.AUDIO_TRACK -> AudioTrackSheet(
                    tracks = uiState.audioTracks,
                    onSelectTrack = { viewModel.selectAudioTrack(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.EQUALIZER -> EqualizerSheet(
                    state = eqState,
                    volumeBoostEnabled = prefs.volumeBoost,
                    onSelectPreset = { viewModel.selectEqualizerPreset(it) },
                    onBandLevelChange = { band, lvl -> viewModel.setEqualizerBandLevel(band, lvl) },
                    onVolumeBoostChange = { viewModel.setVolumeBoost(it) },
                    onDismiss = { activeSheet = PlayerActiveSheet.NONE }
                )

                PlayerActiveSheet.NONE -> {}
            }

            detailedInfo?.let { info ->
                VideoInfoSheet(
                    info = info,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText(info.fileName, "${info.fileName} (${info.resolution})"))
                        onToast(context.getString(R.string.info_copied), null, null)
                    },
                    onDismiss = { detailedInfo = null }
                )
            }

            // First-run "Swipe to Seek" TipOverlay (Section 6.9.2)
            if (!prefs.swipeTipShown && uiState.error == null) {
                TipOverlay(onGotIt = { viewModel.markSwipeTipShown() })
            }
        }
    }
}
