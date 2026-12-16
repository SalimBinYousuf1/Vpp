package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.R
import com.example.library.MetadataHelper
import com.example.library.VideoItem
import com.example.library.VideoThumbnailRequest
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun VideoThumbnailBox(
    video: VideoItem,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    showDurationBadge: Boolean = false
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF1A1E24))
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(VideoThumbnailRequest(video.uri, video.durationMs))
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        ) {
            if (painter.state is AsyncImagePainter.State.Success) {
                SubcomposeAsyncImageContent()
            } else {
                // Glass placeholder tile with play glyph while thumbnail loads
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF282E38), Color(0xFF161920))
                            )
                        )
                ) {
                    Icon(
                        imageVector = PheranIcons.PlayOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (showDurationBadge && video.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = video.durationBadge,
                    style = PheranThemeTokens.typography.caption,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Hero video card on Home screen (Section 6.2).
 */
@Composable
fun VideoCard(
    video: VideoItem,
    imageLoader: ImageLoader,
    hasStartedWatching: Boolean,
    heroHeight: Dp,
    onPlayClick: () -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val shape = RoundedCornerShape(24.dp)

    GlassSurface(
        level = GlassLevel.MID,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .testTag("home_hero_card")
            .clip(shape)
            .clickable(role = Role.Button, onClick = onPlayClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            VideoThumbnailBox(
                video = video,
                imageLoader = imageLoader,
                cornerRadius = 24.dp,
                showDurationBadge = false,
                modifier = Modifier.fillMaxSize()
            )

            // Scrim tuned by luminanceBand (Section 4.6)
            val bottomAlpha = when (video.luminanceBand) {
                2 -> 0.84f
                0 -> 0.62f
                else -> 0.72f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.55f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = bottomAlpha)
                        )
                    )
            )

            // Duration badge top right
            if (video.durationMs > 0L) {
                GlassSurface(
                    level = GlassLevel.CONTROL,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                ) {
                    Text(
                        text = video.durationBadge,
                        style = PheranThemeTokens.typography.caption,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Centered 64 dp glass play button
            GlassRoundButton(
                icon = PheranIcons.Play,
                contentDescription = stringResource(R.string.play),
                onClick = onPlayClick,
                visualSize = 64.dp,
                iconSize = 28.dp,
                level = GlassLevel.CONTROL,
                tint = Color.White,
                testTag = "hero_play_button",
                modifier = Modifier.align(Alignment.Center)
            )

            // Bottom title + metadata + expand
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, bottom = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = PheranThemeTokens.typography.title2,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasStartedWatching) {
                            video.metadataSummary
                        } else {
                            "${stringResource(R.string.home_start_watching)} • ${video.metadataSummary}"
                        },
                        style = PheranThemeTokens.typography.subhead,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassRoundButton(
                    icon = PheranIcons.Expand,
                    contentDescription = stringResource(R.string.expand_fullscreen),
                    onClick = onExpandClick,
                    visualSize = 40.dp,
                    iconSize = 18.dp,
                    level = GlassLevel.CONTROL,
                    tint = Color.White,
                    testTag = "hero_expand_button"
                )
            }

            // 3 dp progress bar along bottom edge when resumed
            if (hasStartedWatching && video.progressFraction > 0f && !video.isWatched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(video.progressFraction)
                            .fillMaxHeight()
                            .background(colors.accent)
                    )
                }
            }
        }
    }
}

/**
 * Horizontal row tile in Home "My Videos" (Section 6.2).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoTile(
    video: VideoItem,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    Column(
        modifier = modifier
            .width(126.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(2.dp)
    ) {
        VideoThumbnailBox(
            video = video,
            imageLoader = imageLoader,
            cornerRadius = 14.dp,
            showDurationBadge = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = video.title,
            style = PheranThemeTokens.typography.subhead,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * VideoRow card for Library and Playlist screens (Sections 6.4, 6.5).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoRow(
    video: VideoItem,
    imageLoader: ImageLoader,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    showSizeInMetadata: Boolean = false,
    showDurationBadgeOnThumb: Boolean = false,
    onClick: () -> Unit,
    onTogglePlayPause: (() -> Unit)? = null,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val shape = RoundedCornerShape(20.dp)
    GlassSurface(
        level = if (isNowPlaying) GlassLevel.MID else GlassLevel.LOW,
        shape = shape,
        accentTint = isNowPlaying,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMoreClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            VideoThumbnailBox(
                video = video,
                imageLoader = imageLoader,
                cornerRadius = 14.dp,
                showDurationBadge = showDurationBadgeOnThumb,
                modifier = Modifier.size(width = 96.dp, height = 56.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = middleTruncate(video.title, 34),
                    style = PheranThemeTokens.typography.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (showSizeInMetadata) video.metadataWithSize else video.metadataSummary,
                    style = PheranThemeTokens.typography.subhead,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isNowPlaying && onTogglePlayPause != null) {
                Spacer(modifier = Modifier.width(8.dp))
                NowPlayingBars(isPlaying = isPlaying)
                Spacer(modifier = Modifier.width(8.dp))
                GlassRoundButton(
                    icon = if (isPlaying) PheranIcons.Pause else PheranIcons.Play,
                    contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                    onClick = onTogglePlayPause,
                    visualSize = 40.dp,
                    iconSize = 18.dp,
                    level = GlassLevel.HIGH,
                    testTag = "row_play_pause_button"
                )
            } else {
                Spacer(modifier = Modifier.width(4.dp))
                GlassRoundButton(
                    icon = PheranIcons.MoreVert,
                    contentDescription = stringResource(R.string.more),
                    onClick = onMoreClick,
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    level = GlassLevel.LOW,
                    testTag = "row_more_button"
                )
            }
        }
    }
}

private fun middleTruncate(text: String, maxChars: Int): String {
    if (text.length <= maxChars || maxChars < 10) return text
    val half = (maxChars - 1) / 2
    return text.take(half) + "…" + text.takeLast(maxChars - half - 1)
}

@Composable
fun NowPlayingBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val config = PheranThemeTokens.config
    val animate = isPlaying && !config.reduceMotion

    val transition = rememberInfiniteTransition(label = "eqBars")
    val bar1 by if (animate) {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b1"
        )
    } else remember { mutableFloatStateOf(0.55f) }

    val bar2 by if (animate) {
        transition.animateFloat(
            initialValue = 0.95f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b2"
        )
    } else remember { mutableFloatStateOf(0.85f) }

    val bar3 by if (animate) {
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b3"
        )
    } else remember { mutableFloatStateOf(0.45f) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(20.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp * frac)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

/**
 * Persistent mini player bar above the floating tab bar (Section 5, 6.4, 6.5).
 */
@Composable
fun MiniPlayer(
    video: VideoItem,
    imageLoader: ImageLoader,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val shape = RoundedCornerShape(20.dp)
    GlassSurface(
        level = GlassLevel.HIGH,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 16.dp)
            .height(64.dp)
            .testTag("mini_player_bar")
            .clip(shape)
            .clickable(role = Role.Button, onClick = onOpenPlayer)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            VideoThumbnailBox(
                video = video,
                imageLoader = imageLoader,
                cornerRadius = 12.dp,
                modifier = Modifier.size(width = 64.dp, height = 42.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = PheranThemeTokens.typography.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = if (durationMs > 0L) {
                    "${MetadataHelper.formatDurationClock(positionMs)} / ${MetadataHelper.formatDurationClock(durationMs)}"
                } else {
                    video.metadataSummary
                }
                Text(
                    text = sub,
                    style = PheranThemeTokens.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
            GlassRoundButton(
                icon = if (isPlaying) PheranIcons.Pause else PheranIcons.Play,
                contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                onClick = onTogglePlayPause,
                visualSize = 40.dp,
                iconSize = 18.dp,
                level = GlassLevel.MID,
                testTag = "mini_player_toggle"
            )
            GlassRoundButton(
                icon = PheranIcons.Close,
                contentDescription = stringResource(R.string.close),
                onClick = onClose,
                visualSize = 36.dp,
                iconSize = 16.dp,
                level = GlassLevel.LOW,
                testTag = "mini_player_close"
            )
        }
    }
}

/**
 * In-app draggable floating mini player window (Section 6.9.1).
 * 200 dp wide, 16:9, snaps to nearest edge with 16 dp inset.
 */
@Composable
fun FloatingMiniPlayer(
    player: Player?,
    isPlaying: Boolean,
    progressFraction: Float,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    onExpandToFullPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val windowWidthDp = 200.dp
        val windowHeightDp = 113.dp
        val marginPx = with(density) { 16.dp.toPx() }
        val topMarginPx = with(density) { 80.dp.toPx() }
        val bottomMarginPx = with(density) { 112.dp.toPx() }
        val maxX = (with(density) { maxWidth.toPx() } - with(density) { windowWidthDp.toPx() } - marginPx)
            .coerceAtLeast(marginPx)
        val maxY = (with(density) { maxHeight.toPx() } - with(density) { windowHeightDp.toPx() } - bottomMarginPx)
            .coerceAtLeast(topMarginPx)

        val offsetX = remember { Animatable(maxX) }
        val offsetY = remember { Animatable(topMarginPx) }

        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .size(width = windowWidthDp, height = windowHeightDp)
                .shadow(14.dp, RoundedCornerShape(18.dp))
                .testTag("floating_mini_player")
                .pointerInput(maxX, maxY) {
                    detectDragGestures(
                        onDragEnd = {
                            val targetX = if (offsetX.value < maxX / 2f) marginPx else maxX
                            scope.launch {
                                offsetX.animateTo(targetX, spring(stiffness = 450f))
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(marginPx, maxX))
                            offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(topMarginPx, maxY))
                        }
                    }
                }
                .clickable(role = Role.Button, onClick = onExpandToFullPlayer)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (player != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                this.player = player
                            }
                        },
                        update = { pv ->
                            if (pv.player !== player) pv.player = player
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                GlassRoundButton(
                    icon = PheranIcons.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onClose,
                    visualSize = 28.dp,
                    iconSize = 14.dp,
                    level = GlassLevel.CONTROL,
                    modifier = Modifier.align(Alignment.TopEnd),
                    testTag = "floating_player_close"
                )

                GlassRoundButton(
                    icon = if (isPlaying) PheranIcons.Pause else PheranIcons.Play,
                    contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                    onClick = onTogglePlayPause,
                    visualSize = 40.dp,
                    iconSize = 18.dp,
                    level = GlassLevel.CONTROL,
                    modifier = Modifier.align(Alignment.Center),
                    testTag = "floating_player_toggle"
                )

                GlassRoundButton(
                    icon = PheranIcons.Expand,
                    contentDescription = stringResource(R.string.expand_fullscreen),
                    onClick = onExpandToFullPlayer,
                    visualSize = 28.dp,
                    iconSize = 14.dp,
                    level = GlassLevel.CONTROL,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 4.dp),
                    testTag = "floating_player_expand"
                )

                // Accent progress bar at bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(colors.accent)
                    )
                }
            }
        }
    }
}
