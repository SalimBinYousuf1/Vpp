package com.example.ui.player

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.R
import com.example.library.AspectRatioMode
import com.example.library.AudioTrackInfo
import com.example.library.EqualizerState
import com.example.library.LoopMode
import com.example.library.SubtitleBgMode
import com.example.library.SubtitleStyleConfig
import com.example.library.SubtitleTrackInfo
import com.example.library.VideoItem
import com.example.library.formatSpeedLabel
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PheranSlider
import com.example.ui.components.SettingsDivider
import com.example.ui.components.SettingsGroupRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens
import com.example.ui.theme.pheranFocusRing
import kotlin.math.roundToInt

enum class PlayerActiveSheet {
    NONE,
    QUEUE,
    SUBTITLES,
    SUBTITLE_STYLE,
    MORE_MENU,
    AUDIO_TRACK,
    SPEED,
    LOOP,
    ASPECT_RATIO,
    EQUALIZER
}

@Composable
fun QueueSheet(
    queue: List<VideoItem>,
    currentIndex: Int,
    imageLoader: ImageLoader,
    onSelectVideo: (VideoItem) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.queue),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (queue.size > 1) {
                    GlassPill(
                        label = stringResource(R.string.clear_queue),
                        selected = false,
                        onClick = onClearQueue,
                        testTag = "queue_clear_button"
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                itemsIndexed(queue, key = { index, v -> "${v.id}_$index" }) { index, item ->
                    val isCurrent = index == currentIndex
                    GlassSurface(
                        level = if (isCurrent) GlassLevel.HIGH else GlassLevel.LOW,
                        accentTint = isCurrent,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) {
                                onSelectVideo(item)
                                onDismiss()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            VideoThumbnailBox(
                                video = item,
                                imageLoader = imageLoader,
                                cornerRadius = 10.dp,
                                modifier = Modifier.size(width = 64.dp, height = 38.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = PheranThemeTokens.typography.subhead,
                                    color = if (isCurrent) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.metadataSummary,
                                    style = PheranThemeTokens.typography.caption,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                            if (index > 0) {
                                GlassRoundButton(
                                    icon = PheranIcons.DragHandle,
                                    contentDescription = stringResource(R.string.queue),
                                    onClick = { onMoveItem(index, index - 1) },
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
}

@Composable
fun SubtitlesSheet(
    tracks: List<SubtitleTrackInfo>,
    selectedTrackId: String?,
    delayMs: Long,
    onSelectTrack: (String?) -> Unit,
    onImportSubtitle: (Uri) -> Unit,
    onOpenStyle: () -> Unit,
    onChangeDelayMs: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val subPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportSubtitle(uri)
    }

    SheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.subtitles),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                GlassPill(
                    label = stringResource(R.string.subtitle_style),
                    selected = false,
                    onClick = onOpenStyle,
                    testTag = "subtitle_style_button"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            // Off option
            SettingsGroupRow(
                title = stringResource(R.string.subtitles_off),
                onClick = {
                    onSelectTrack(null)
                    onDismiss()
                },
                trailing = if (selectedTrackId == null) {
                    {
                        Icon(
                            imageVector = PheranIcons.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else null,
                testTag = "subtitle_off_option"
            )

            if (tracks.isEmpty()) {
                Text(
                    text = stringResource(R.string.subtitles_none_found),
                    style = PheranThemeTokens.typography.subhead,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            } else {
                tracks.forEach { track ->
                    SettingsDivider()
                    val subLabel = when {
                        !track.isSupported -> stringResource(R.string.subtitle_not_supported_yet)
                        track.isExternal -> track.language?.uppercase() ?: "External"
                        else -> track.language?.uppercase() ?: "Embedded"
                    }
                    SettingsGroupRow(
                        title = track.label,
                        subtitle = subLabel,
                        onClick = if (track.isSupported) {
                            {
                                onSelectTrack(track.id)
                                onDismiss()
                            }
                        } else null,
                        trailing = if (track.id == selectedTrackId) {
                            {
                                Icon(
                                    imageVector = PheranIcons.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            GlassPrimaryButton(
                label = stringResource(R.string.add_subtitle_file),
                leadingIcon = PheranIcons.Plus,
                onClick = { subPicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*")) },
                filledAccent = false,
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_subtitle_file_button"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.subtitle_delay),
                    style = PheranThemeTokens.typography.headline,
                    color = colors.textPrimary
                )
                val sec = delayMs / 1000f
                Text(
                    text = String.format(java.util.Locale.US, "%+.1fs", sec),
                    style = PheranThemeTokens.typography.timecode,
                    color = colors.accentText
                )
            }
            PheranSlider(
                value = delayMs.toFloat(),
                onValueChange = { onChangeDelayMs(it.toLong()) },
                valueRange = -5000f..5000f,
                contentDescriptionText = stringResource(R.string.subtitle_delay)
            )
        }
    }
}

@Composable
fun SubtitleStyleSheet(
    style: SubtitleStyleConfig,
    onUpdateStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
    onBack: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                GlassRoundButton(
                    icon = PheranIcons.BackChevron,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack,
                    visualSize = 40.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.subtitle_style),
                    style = PheranThemeTokens.typography.title2,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Text size 14..28 sp
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.subtitle_size), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                Text("${style.textSizeSp.roundToInt()} sp", style = PheranThemeTokens.typography.subhead, color = colors.accentText)
            }
            PheranSlider(
                value = style.textSizeSp,
                onValueChange = { sz -> onUpdateStyle { it.copy(textSizeSp = sz) } },
                valueRange = 14f..28f,
                contentDescriptionText = stringResource(R.string.subtitle_size)
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(R.string.subtitle_text_color), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val palette = listOf(0xFFFFFFFFL, 0xFFFFE066L, 0xFF7DD3FCL, 0xFF86EFACL)
                palette.forEach { argb ->
                    val selected = style.textColorArgb == argb
                    val swatchInteraction = remember { MutableInteractionSource() }
                    val isFocused by swatchInteraction.collectIsFocusedAsState()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .pheranFocusRing(CircleShape, isFocused)
                            .clip(CircleShape)
                            .background(Color(argb.toInt()))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) colors.accent else colors.divider,
                                shape = CircleShape
                            )
                            .focusable(interactionSource = swatchInteraction)
                            .clickable(
                                interactionSource = swatchInteraction,
                                indication = null,
                                role = Role.RadioButton
                            ) {
                                onUpdateStyle { it.copy(textColorArgb = argb) }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.subtitle_background), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubtitleBgMode.entries.forEach { mode ->
                    GlassPill(
                        label = mode.label,
                        selected = style.bgMode == mode,
                        onClick = { onUpdateStyle { it.copy(bgMode = mode) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SettingsSwitchRow(
                title = stringResource(R.string.subtitle_outline),
                checked = style.outline,
                onCheckedChange = { out -> onUpdateStyle { it.copy(outline = out) } }
            )
            SettingsSwitchRow(
                title = stringResource(R.string.subtitle_position),
                subtitle = if (style.positionTop) "Top" else "Bottom",
                checked = style.positionTop,
                onCheckedChange = { top -> onUpdateStyle { it.copy(positionTop = top) } }
            )
        }
    }
}

@Composable
fun PlayerMoreMenuSheet(
    speed: Float,
    loopMode: LoopMode,
    aspectMode: AspectRatioMode,
    isPipSupported: Boolean,
    hasAudioTracks: Boolean,
    onSelectAudioTrack: () -> Unit,
    onSelectSpeed: () -> Unit,
    onSelectLoop: () -> Unit,
    onSelectAspect: () -> Unit,
    onSelectEqualizer: () -> Unit,
    onBookmarkMoment: () -> Unit,
    onEnterPip: () -> Unit,
    onShowVideoInfo: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            SettingsGroupRow(
                title = stringResource(R.string.audio_track),
                leadingIcon = PheranIcons.Speaker,
                subtitle = if (!hasAudioTracks) stringResource(R.string.not_available_on_device) else null,
                onClick = { onSelectAudioTrack() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.playback_speed),
                value = formatSpeedLabel(speed),
                leadingIcon = PheranIcons.Speed,
                onClick = { onSelectSpeed() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.loop_mode),
                value = when (loopMode) {
                    LoopMode.OFF -> stringResource(R.string.loop_off)
                    LoopMode.REPEAT_ONE -> stringResource(R.string.loop_one)
                    LoopMode.REPEAT_ALL -> stringResource(R.string.loop_all)
                },
                leadingIcon = PheranIcons.History,
                onClick = { onSelectLoop() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.aspect_mode),
                value = aspectMode.label,
                leadingIcon = PheranIcons.Expand,
                onClick = { onSelectAspect() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.equalizer),
                leadingIcon = PheranIcons.Speaker,
                onClick = { onSelectEqualizer() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.bookmark_this_moment),
                leadingIcon = PheranIcons.Bookmark,
                onClick = {
                    onBookmarkMoment()
                    onDismiss()
                },
                testTag = "player_bookmark_action"
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.picture_in_picture),
                subtitle = if (!isPipSupported) stringResource(R.string.not_available_on_device) else null,
                leadingIcon = PheranIcons.Pip,
                onClick = if (isPipSupported) {
                    {
                        onDismiss()
                        onEnterPip()
                    }
                } else null
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.video_info),
                leadingIcon = PheranIcons.Info,
                onClick = { onShowVideoInfo() }
            )
            SettingsDivider()
            SettingsGroupRow(
                title = stringResource(R.string.share),
                leadingIcon = PheranIcons.Share,
                onClick = {
                    onShare()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
fun SpeedPickerSheet(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    SheetContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.playback_speed),
                style = PheranThemeTokens.typography.title2,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                speeds.take(3).forEach { sp ->
                    GlassPill(
                        label = formatSpeedLabel(sp),
                        selected = kotlin.math.abs(currentSpeed - sp) < 0.02f,
                        onClick = { onSelectSpeed(sp); onDismiss() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                speeds.drop(3).forEach { sp ->
                    GlassPill(
                        label = formatSpeedLabel(sp),
                        selected = kotlin.math.abs(currentSpeed - sp) < 0.02f,
                        onClick = { onSelectSpeed(sp); onDismiss() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun LoopPickerSheet(
    currentMode: LoopMode,
    onSelectMode: (LoopMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.loop_mode),
                style = PheranThemeTokens.typography.title2,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            listOf(
                LoopMode.OFF to stringResource(R.string.loop_off),
                LoopMode.REPEAT_ONE to stringResource(R.string.loop_one),
                LoopMode.REPEAT_ALL to stringResource(R.string.loop_all)
            ).forEachIndexed { idx, (mode, label) ->
                if (idx > 0) SettingsDivider()
                SettingsGroupRow(
                    title = label,
                    onClick = { onSelectMode(mode); onDismiss() },
                    trailing = if (currentMode == mode) {
                        {
                            Icon(
                                imageVector = PheranIcons.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun AspectRatioSheet(
    currentMode: AspectRatioMode,
    onSelectMode: (AspectRatioMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.aspect_mode),
                style = PheranThemeTokens.typography.title2,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            AspectRatioMode.entries.forEachIndexed { idx, mode ->
                if (idx > 0) SettingsDivider()
                SettingsGroupRow(
                    title = mode.label,
                    onClick = { onSelectMode(mode); onDismiss() },
                    trailing = if (currentMode == mode) {
                        {
                            Icon(
                                imageVector = PheranIcons.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun AudioTrackSheet(
    tracks: List<AudioTrackInfo>,
    onSelectTrack: (AudioTrackInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.audio_track),
                style = PheranThemeTokens.typography.title2,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (tracks.isEmpty()) {
                Text(
                    text = stringResource(R.string.not_available_on_device),
                    style = PheranThemeTokens.typography.subhead,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                tracks.forEachIndexed { idx, track ->
                    if (idx > 0) SettingsDivider()
                    SettingsGroupRow(
                        title = track.label,
                        subtitle = if (track.channelCount > 0) "${track.channelCount}ch" else null,
                        onClick = { onSelectTrack(track); onDismiss() },
                        trailing = if (track.isSelected) {
                            {
                                Icon(
                                    imageVector = PheranIcons.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
fun EqualizerSheet(
    state: EqualizerState,
    volumeBoostEnabled: Boolean,
    onSelectPreset: (Int) -> Unit,
    onBandLevelChange: (Int, Short) -> Unit,
    onVolumeBoostChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    SheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.equalizer),
                style = PheranThemeTokens.typography.title2,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (!state.isAvailable) {
                Text(
                    text = stringResource(R.string.not_available_on_device),
                    style = PheranThemeTokens.typography.body,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.audio_equalizer_preset),
                    style = PheranThemeTokens.typography.headline,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    state.presets.take(4).forEachIndexed { idx, name ->
                        GlassPill(
                            label = name,
                            selected = idx == state.selectedPresetIndex,
                            onClick = { onSelectPreset(idx) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                for (band in 0 until state.bandCount) {
                    val freq = state.bandCenterFreqHz.getOrElse(band) { 0 }
                    val level = state.bandLevelsMb.getOrElse(band) { 0 }
                    val freqLabel = if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = freqLabel,
                            style = PheranThemeTokens.typography.caption,
                            color = colors.textSecondary,
                            modifier = Modifier.width(64.dp)
                        )
                        PheranSlider(
                            value = level.toFloat(),
                            onValueChange = { onBandLevelChange(band, it.roundToInt().toShort()) },
                            valueRange = state.bandMinLevelMb.toFloat()..state.bandMaxLevelMb.toFloat(),
                            contentDescriptionText = freqLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SettingsSwitchRow(
                title = stringResource(R.string.audio_volume_boost),
                subtitle = stringResource(R.string.audio_volume_boost_warning),
                checked = volumeBoostEnabled,
                onCheckedChange = onVolumeBoostChange
            )
        }
    }
}

@Composable
private fun SheetContainer(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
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
                .widthIn(max = 540.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            content()
        }
    }
}
