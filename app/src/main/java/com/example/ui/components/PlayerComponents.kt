package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.library.MetadataHelper
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val density = LocalDensity.current

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val fraction = if (isDragging) {
        dragFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val previewMs = (fraction * durationMs).roundToLong()

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(48.dp) // 48 dp touch area
            .testTag("player_seek_bar")
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { target ->
                    if (durationMs > 0L) {
                        onSeek((target.coerceIn(0f, 1f) * durationMs).roundToLong())
                        true
                    } else false
                }
            }
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    if (durationMs > 0L) {
                        val f = (offset.x / widthPx).coerceIn(0f, 1f)
                        onSeek((f * durationMs).roundToLong())
                    }
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        isDragging = true
                        dragFraction = (start.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        if (durationMs > 0L) {
                            onSeek((dragFraction * durationMs).roundToLong())
                        }
                        isDragging = false
                    },
                    onDragCancel = { isDragging = false }
                ) { change, _ ->
                    change.consume()
                    dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                }
            }
    ) {
        // Preview bubble while scrubbing
        if (isDragging && durationMs > 0L) {
            val bubbleOffsetX = (fraction * widthPx).roundToInt() - with(density) { 28.dp.roundToPx() }
            GlassSurface(
                level = GlassLevel.CONTROL,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .offset { IntOffset(bubbleOffsetX.coerceIn(0, (widthPx - 60f).toInt().coerceAtLeast(0)), -with(density) { 36.dp.roundToPx() }) }
            ) {
                Text(
                    text = MetadataHelper.formatDurationClock(previewMs),
                    style = PheranThemeTokens.typography.timecode,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // 4 dp track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.progressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(colors.accent)
            )
        }

        // 16 dp visible thumb
        val thumbRadiusPx = with(density) { 8.dp.toPx() }
        val thumbOffsetX = (fraction * (widthPx - thumbRadiusPx * 2f)).coerceAtLeast(0f).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(16.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(colors.accent)
                .border(2.dp, Color.White, CircleShape)
        )
    }
}

/**
 * Vertical Brightness / Volume slider (Section 4.4: 4 dp track, 22 dp thumb, 120 dp long).
 */
@Composable
fun VerticalGestureSlider(
    value: Float,
    icon: ImageVector,
    labelDescription: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = PheranThemeTokens.colors
    val density = LocalDensity.current
    val clamped = value.coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                contentDescription = labelDescription
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassSurface(
            level = GlassLevel.CONTROL,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .width(48.dp) // 48 dp touch width
                .height(136.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    ) { change, _ ->
                        change.consume()
                        val trackHeight = size.height.toFloat().coerceAtLeast(1f)
                        val normalized = 1f - (change.position.y / trackHeight)
                        onValueChange(normalized.coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp)
            ) {
                val trackHeightDp = 120.dp
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(trackHeightDp)
                        .clip(CircleShape)
                        .background(colors.progressTrack)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(4.dp)
                            .fillMaxHeight(clamped)
                            .background(Color.White)
                    )
                }

                val travelPx = with(density) { (trackHeightDp - 22.dp).toPx() }
                val thumbOffsetY = -(clamped * travelPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, thumbOffsetY) }
                        .size(22.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        if (isDragging) {
            Spacer(modifier = Modifier.height(6.dp))
            GlassSurface(level = GlassLevel.CONTROL, shape = RoundedCornerShape(50)) {
                Text(
                    text = "${(clamped * 100).roundToInt()}%",
                    style = PheranThemeTokens.typography.caption,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun PlayerControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        GlassRoundButton(
            icon = PheranIcons.Previous,
            contentDescription = stringResource(R.string.previous_video),
            onClick = onPrevious,
            visualSize = 56.dp,
            iconSize = 24.dp,
            level = GlassLevel.CONTROL,
            enabled = hasPrevious,
            tint = Color.White,
            testTag = "player_prev_button"
        )
        GlassRoundButton(
            icon = if (isPlaying) PheranIcons.Pause else PheranIcons.Play,
            contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
            onClick = onTogglePlayPause,
            visualSize = 80.dp,
            iconSize = 36.dp,
            level = GlassLevel.CONTROL,
            tint = Color.White,
            testTag = "player_play_pause_button"
        )
        GlassRoundButton(
            icon = PheranIcons.Next,
            contentDescription = stringResource(R.string.next_video),
            onClick = onNext,
            visualSize = 56.dp,
            iconSize = 24.dp,
            level = GlassLevel.CONTROL,
            enabled = hasNext,
            tint = Color.White,
            testTag = "player_next_button"
        )
    }
}

data class PlayerBottomAction(
    val icon: ImageVector,
    val contentDescription: String,
    val active: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun PlayerBottomBar(
    actions: List<PlayerBottomAction>,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    GlassSurface(
        level = GlassLevel.CONTROL,
        shape = RoundedCornerShape(32.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .height(64.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            actions.take(5).forEach { action ->
                GlassRoundButton(
                    icon = action.icon,
                    contentDescription = action.contentDescription,
                    onClick = action.onClick,
                    visualSize = 44.dp,
                    iconSize = 20.dp,
                    level = if (action.active) GlassLevel.HIGH else GlassLevel.MID,
                    tint = if (action.active) colors.accent else Color.White,
                    testTag = action.testTag
                )
            }
        }
    }
}
