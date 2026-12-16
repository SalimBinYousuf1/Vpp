package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.library.MetadataHelper
import com.example.library.SnapshotFormat
import com.example.library.SubtitleBgMode
import com.example.library.SubtitleEncoding
import com.example.library.formatSpeedLabel
import com.example.ui.components.ConfirmSheetDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PheranSlider
import com.example.ui.components.SettingsDivider
import com.example.ui.components.SettingsGroup
import com.example.ui.components.SettingsGroupRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.openAppSettings
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens
import com.example.ui.theme.ShadowLevel
import com.example.ui.theme.ThemeDimensions
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.darkThemeTokens
import com.example.ui.theme.lightThemeTokens
import com.example.ui.theme.neumorphicThemeTokens
import com.example.ui.theme.pheranFocusRing
import com.example.ui.theme.themeSurfaceShadow
import kotlin.math.roundToInt

@Composable
fun SettingsSubScreenHost(
    category: SettingsCategory,
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onOpenPatternSetup: () -> Unit,
    onShowSwipeTip: () -> Unit
) {
    BackHandler(onBack = onBack)
    when (category) {
        SettingsCategory.APPEARANCE -> AppearanceSettingsScreen(viewModel, bottomInsetPadding, onBack)
        SettingsCategory.PLAYBACK -> PlaybackSettingsScreen(viewModel, bottomInsetPadding, onBack, onShowSwipeTip)
        SettingsCategory.SUBTITLE -> SubtitleSettingsScreen(viewModel, bottomInsetPadding, onBack)
        SettingsCategory.AUDIO -> AudioSettingsScreen(viewModel, bottomInsetPadding, onBack)
        SettingsCategory.DOWNLOADS -> DownloadsSettingsScreen(viewModel, bottomInsetPadding, onBack)
        SettingsCategory.PRIVACY -> PrivacySecuritySettingsScreen(viewModel, bottomInsetPadding, onBack, onOpenPatternSetup)
        SettingsCategory.ABOUT -> Unit // Handled by AboutScreen route
    }
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val colors = PheranThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            GlassRoundButton(
                icon = PheranIcons.BackChevron,
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                testTag = "settings_sub_back_button"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = PheranThemeTokens.typography.title1,
                color = colors.textPrimary
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = bottomInsetPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
            content = content
        )
    }
}

@Composable
private fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit
) {
    val tokens = PheranThemeTokens.tokens
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val light = remember { lightThemeTokens() }
    val dark = remember { darkThemeTokens() }
    val neu = remember { neumorphicThemeTokens() }

    SettingsSubScaffold(
        title = stringResource(R.string.settings_appearance),
        bottomInsetPadding = bottomInsetPadding,
        onBack = onBack
    ) {
        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.theme_label),
                        style = PheranThemeTokens.typography.headline,
                        color = tokens.text
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val options = listOf(
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                        ThemeMode.NEUMORPHIC to stringResource(R.string.theme_neumorphic),
                        ThemeMode.AUTO to stringResource(R.string.theme_auto)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        options.forEach { (mode, label) ->
                            val selected = prefs.themeMode == mode
                            SettingsGroupRow(
                                title = label,
                                selected = selected,
                                onClick = { viewModel.setThemeMode(mode) },
                                testTag = "theme_option_${mode.storageKey}",
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ThemePreviewSwatch(
                                            mode = mode,
                                            light = light,
                                            dark = dark,
                                            neu = neu,
                                            selected = selected
                                        )
                                        if (selected) {
                                            androidx.compose.material3.Icon(
                                                imageVector = PheranIcons.Check,
                                                contentDescription = null,
                                                tint = tokens.accentText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewSwatch(
    mode: ThemeMode,
    light: com.example.ui.theme.ThemeTokens,
    dark: com.example.ui.theme.ThemeTokens,
    neu: com.example.ui.theme.ThemeTokens,
    selected: Boolean
) {
    val tokens = PheranThemeTokens.tokens
    val swatchShape = RoundedCornerShape(ThemeDimensions.RadiusSm)
    val borderColor = if (selected) tokens.focus else tokens.divider

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 52.dp, height = 34.dp)
            .clip(swatchShape)
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = swatchShape)
    ) {
        when (mode) {
            ThemeMode.AUTO -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(light.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(light.accent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(dark.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dark.accent)
                        )
                    }
                }
            }
            else -> {
                val preview = when (mode) {
                    ThemeMode.LIGHT -> light
                    ThemeMode.DARK -> dark
                    ThemeMode.NEUMORPHIC -> neu
                    ThemeMode.AUTO -> light
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(preview.bg)
                        .padding(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .themeSurfaceShadow(
                                shape = RoundedCornerShape(6.dp),
                                shadowLevel = ShadowLevel.RAISED_SM,
                                backgroundColor = preview.surface,
                                borderColor = preview.border,
                                borderWidth = preview.borderWidthDp.dp
                            )
                            .padding(horizontal = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(preview.accent)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(preview.text.copy(alpha = 0.72f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onShowSwipeTip: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    SettingsSubScaffold(
        title = stringResource(R.string.settings_playback),
        bottomInsetPadding = bottomInsetPadding,
        onBack = onBack
    ) {
        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.default_speed),
                        style = PheranThemeTokens.typography.headline,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                            GlassPill(
                                label = formatSpeedLabel(sp),
                                selected = kotlin.math.abs(prefs.defaultSpeed - sp) < 0.02f,
                                onClick = { viewModel.setDefaultSpeed(sp) }
                            )
                        }
                    }
                }
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.seek_step),
                        style = PheranThemeTokens.typography.headline,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            GlassPill(
                                label = "${sec}s",
                                selected = prefs.seekStepSeconds == sec,
                                onClick = { viewModel.setSeekStepSeconds(sec) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.gesture_double_tap),
                    checked = prefs.gestureDoubleTap,
                    onCheckedChange = { viewModel.setGestureDoubleTap(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.gesture_horizontal_seek),
                    checked = prefs.gestureHorizontalSeek,
                    onCheckedChange = { viewModel.setGestureHorizontalSeek(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.gesture_brightness),
                    checked = prefs.gestureBrightness,
                    onCheckedChange = { viewModel.setGestureBrightness(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.gesture_volume),
                    checked = prefs.gestureVolume,
                    onCheckedChange = { viewModel.setGestureVolume(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.gesture_swap_sides),
                    checked = prefs.swapBrightnessVolume,
                    onCheckedChange = { viewModel.setSwapBrightnessVolume(it) }
                )
            }
        }

        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.auto_play_next),
                    checked = prefs.autoPlayNext,
                    onCheckedChange = { viewModel.setAutoPlayNext(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.resume_playback),
                    checked = prefs.resumePlayback,
                    onCheckedChange = { viewModel.setResumePlayback(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.keep_screen_on),
                    checked = prefs.keepScreenOn,
                    onCheckedChange = { viewModel.setKeepScreenOn(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.keep_playing_window),
                    subtitle = stringResource(R.string.keep_playing_window_sub),
                    checked = prefs.keepPlayingInWindow,
                    onCheckedChange = { viewModel.setKeepPlayingInWindow(it) }
                )
                SettingsDivider()
                SettingsGroupRow(
                    title = stringResource(R.string.show_tips_again),
                    onClick = {
                        viewModel.showTipsAgain()
                        onShowSwipeTip()
                    },
                    testTag = "show_tips_again_row"
                )
            }
        }
    }
}

@Composable
private fun SubtitleSettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val style = prefs.subtitleStyle

    SettingsSubScaffold(
        title = stringResource(R.string.settings_subtitle),
        bottomInsetPadding = bottomInsetPadding,
        onBack = onBack
    ) {
        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.subtitle_default_on),
                    checked = style.defaultEnabled,
                    onCheckedChange = { en -> viewModel.updateSubtitleStyle { it.copy(defaultEnabled = en) } }
                )
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.subtitle_preferred_language),
                        style = PheranThemeTokens.typography.headline,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "ar" to "العربية", "es" to "Español", "ja" to "日本語").forEach { (code, label) ->
                            GlassPill(
                                label = label,
                                selected = style.preferredLanguage == code,
                                onClick = { viewModel.updateSubtitleStyle { it.copy(preferredLanguage = code) } }
                            )
                        }
                    }
                }
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.subtitle_size), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                        Text("${style.textSizeSp.roundToInt()} sp", style = PheranThemeTokens.typography.subhead, color = colors.accentText)
                    }
                    PheranSlider(
                        value = style.textSizeSp,
                        onValueChange = { sz -> viewModel.updateSubtitleStyle { it.copy(textSizeSp = sz) } },
                        valueRange = 14f..28f,
                        contentDescriptionText = stringResource(R.string.subtitle_size)
                    )
                }
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.subtitle_text_color), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(0xFFFFFFFFL, 0xFFFFE066L, 0xFF7DD3FCL, 0xFF86EFACL).forEach { argb ->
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
                                        viewModel.updateSubtitleStyle { it.copy(textColorArgb = argb) }
                                    }
                            )
                        }
                    }
                }
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.subtitle_background), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleBgMode.entries.forEach { mode ->
                            GlassPill(
                                label = mode.label,
                                selected = style.bgMode == mode,
                                onClick = { viewModel.updateSubtitleStyle { it.copy(bgMode = mode) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.subtitle_outline),
                    checked = style.outline,
                    onCheckedChange = { out -> viewModel.updateSubtitleStyle { it.copy(outline = out) } }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.subtitle_position),
                    subtitle = if (style.positionTop) "Top" else "Bottom",
                    checked = style.positionTop,
                    onCheckedChange = { top -> viewModel.updateSubtitleStyle { it.copy(positionTop = top) } }
                )
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.subtitle_encoding), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleEncoding.entries.forEach { enc ->
                            GlassPill(
                                label = enc.label,
                                selected = style.encoding == enc,
                                onClick = { viewModel.updateSubtitleStyle { it.copy(encoding = enc) } }
                            )
                        }
                    }
                }
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.subtitle_delay), style = PheranThemeTokens.typography.headline, color = colors.textPrimary)
                        Text(
                            text = String.format(java.util.Locale.US, "%+.1fs", style.delayMs / 1000f),
                            style = PheranThemeTokens.typography.timecode,
                            color = colors.accentText
                        )
                    }
                    PheranSlider(
                        value = style.delayMs.toFloat(),
                        onValueChange = { d -> viewModel.updateSubtitleStyle { it.copy(delayMs = d.toLong()) } },
                        valueRange = -5000f..5000f,
                        contentDescriptionText = stringResource(R.string.subtitle_delay)
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioSettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val eqState by viewModel.equalizerState.collectAsStateWithLifecycle()

    SettingsSubScaffold(
        title = stringResource(R.string.settings_audio),
        bottomInsetPadding = bottomInsetPadding,
        onBack = onBack
    ) {
        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.audio_preferred_language),
                        style = PheranThemeTokens.typography.headline,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "ar" to "العربية", "es" to "Español", "ja" to "日本語").forEach { (code, label) ->
                            GlassPill(
                                label = label,
                                selected = prefs.preferredAudioLanguage == code,
                                onClick = { viewModel.setPreferredAudioLanguage(code) }
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.audio_pitch_correction),
                    checked = prefs.pitchCorrection,
                    onCheckedChange = { viewModel.setPitchCorrection(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.audio_volume_boost),
                    subtitle = stringResource(R.string.audio_volume_boost_warning),
                    checked = prefs.volumeBoost,
                    onCheckedChange = { viewModel.setVolumeBoost(it) }
                )
            }
        }

        item {
            SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.equalizer),
                        style = PheranThemeTokens.typography.headline,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!eqState.isAvailable) {
                        Text(
                            text = stringResource(R.string.not_available_on_device),
                            style = PheranThemeTokens.typography.subhead,
                            color = colors.textSecondary
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            eqState.presets.take(4).forEachIndexed { idx, name ->
                                GlassPill(
                                    label = name,
                                    selected = idx == eqState.selectedPresetIndex,
                                    onClick = { viewModel.selectEqualizerPreset(idx) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        for (band in 0 until eqState.bandCount) {
                            val freq = eqState.bandCenterFreqHz.getOrElse(band) { 0 }
                            val lvl = eqState.bandLevelsMb.getOrElse(band) { 0 }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz",
                                    style = PheranThemeTokens.typography.caption,
                                    color = colors.textSecondary,
                                    modifier = Modifier.width(64.dp)
                                )
                                PheranSlider(
                                    value = lvl.toFloat(),
                                    onValueChange = { viewModel.setEqualizerBandLevel(band, it.roundToInt().toShort()) },
                                    valueRange = eqState.bandMinLevelMb.toFloat()..eqState.bandMaxLevelMb.toFloat(),
                                    contentDescriptionText = if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz",
                                    modifier = Modifier.weight(1f)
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
private fun DownloadsSettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.storageStats.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshStorageStats() }

    var pendingClearType by remember { mutableStateOf<String?>(null) }

    val snapshotDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        viewModel.refreshStorageStats()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsSubScaffold(
            title = stringResource(R.string.settings_downloads),
            bottomInsetPadding = bottomInsetPadding,
            onBack = onBack
        ) {
            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.storage_snapshot_location),
                        value = stringResource(R.string.storage_snapshot_path)
                    )
                    SettingsDivider()
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.storage_snapshot_format),
                            style = PheranThemeTokens.typography.headline,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SnapshotFormat.entries.forEach { fmt ->
                                GlassPill(
                                    label = fmt.label,
                                    selected = prefs.snapshotFormat == fmt,
                                    onClick = { viewModel.setSnapshotFormat(fmt) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    SettingsDivider()
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.storage_cache_limit),
                            style = PheranThemeTokens.typography.headline,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(100 to "100 MB", 300 to "300 MB", 1024 to "1 GB", 0 to "None").forEach { (mb, label) ->
                                GlassPill(
                                    label = label,
                                    selected = prefs.thumbnailCacheLimitMb == mb,
                                    onClick = { viewModel.setThumbnailCacheLimitMb(mb) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.storage_clear_thumbnails),
                        value = "${stats.thumbnailCount} • ${MetadataHelper.formatFileSize(stats.thumbnailBytes)}",
                        onClick = { if (stats.thumbnailCount > 0) pendingClearType = "thumbs" }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.storage_clear_snapshots),
                        value = "${stats.snapshotCount} • ${MetadataHelper.formatFileSize(stats.snapshotBytes)}",
                        onClick = { if (stats.snapshotCount > 0) pendingClearType = "snapshots" }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.storage_clear_subtitles),
                        value = "${stats.subtitleCount} • ${MetadataHelper.formatFileSize(stats.subtitleBytes)}",
                        onClick = { if (stats.subtitleCount > 0) pendingClearType = "subs" }
                    )
                }
            }
        }

        pendingClearType?.let { type ->
            val (count, bytes, titleRes) = when (type) {
                "thumbs" -> Triple(stats.thumbnailCount, stats.thumbnailBytes, R.string.storage_clear_thumbnails)
                "snapshots" -> Triple(stats.snapshotCount, stats.snapshotBytes, R.string.storage_clear_snapshots)
                else -> Triple(stats.subtitleCount, stats.subtitleBytes, R.string.storage_clear_subtitles)
            }
            ConfirmSheetDialog(
                title = stringResource(titleRes),
                body = stringResource(
                    R.string.storage_clear_confirm_body,
                    count,
                    MetadataHelper.formatFileSize(bytes)
                ),
                primaryLabel = stringResource(R.string.delete),
                onPrimary = {
                    pendingClearType = null
                    when (type) {
                        "thumbs" -> viewModel.clearThumbnails()
                        "snapshots" -> viewModel.clearSnapshots { sender ->
                            snapshotDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        }
                        "subs" -> viewModel.clearCopiedSubtitles()
                    }
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { pendingClearType = null },
                isDanger = true
            )
        }
    }
}

@Composable
private fun PrivacySecuritySettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onOpenPatternSetup: () -> Unit
) {
    val context = LocalContext.current
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val lockEnabled by viewModel.isAppLockEnabled.collectAsStateWithLifecycle()

    val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val hasMedia = ContextCompat.checkSelfPermission(context, mediaPerm) == PackageManager.PERMISSION_GRANTED
    val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    var confirmAction by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsSubScaffold(
            title = stringResource(R.string.settings_privacy),
            bottomInsetPadding = bottomInsetPadding,
            onBack = onBack
        ) {
            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.permission_media_access),
                        value = stringResource(if (hasMedia) R.string.permission_granted else R.string.permission_not_granted),
                        onClick = { openAppSettings(context) }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        SettingsDivider()
                        SettingsGroupRow(
                            title = stringResource(R.string.permission_notifications),
                            value = stringResource(if (hasNotif) R.string.permission_granted else R.string.permission_not_granted),
                            onClick = { openAppSettings(context) }
                        )
                    }
                }
            }

            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.app_lock),
                        checked = lockEnabled,
                        onCheckedChange = { turnOn ->
                            if (turnOn) onOpenPatternSetup()
                            else viewModel.removeAppLock()
                        },
                        testTag = "privacy_app_lock_switch"
                    )
                    if (lockEnabled) {
                        SettingsDivider()
                        SettingsGroupRow(
                            title = stringResource(R.string.app_lock_change_pattern),
                            onClick = onOpenPatternSetup
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.app_lock_timeout),
                                style = PheranThemeTokens.typography.headline,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    0 to stringResource(R.string.timeout_immediately),
                                    60 to stringResource(R.string.timeout_1_min),
                                    300 to stringResource(R.string.timeout_5_min)
                                ).forEach { (sec, label) ->
                                    GlassPill(
                                        label = label,
                                        selected = prefs.lockTimeoutSeconds == sec,
                                        onClick = { viewModel.setLockTimeoutSeconds(sec) }
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = stringResource(R.string.app_lock_screen_off),
                            checked = prefs.lockOnScreenOff,
                            onCheckedChange = { viewModel.setLockOnScreenOff(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.clear_history),
                        onClick = { confirmAction = "history" }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.clear_bookmarks),
                        onClick = { confirmAction = "bookmarks" }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.clear_playlists),
                        onClick = { confirmAction = "playlists" }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.reset_settings),
                        onClick = { confirmAction = "reset" }
                    )
                }
            }

            item {
                GlassSurface(
                    level = GlassLevel.LOW,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_offline_guarantee),
                        style = PheranThemeTokens.typography.subhead,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        confirmAction?.let { action ->
            val titleRes = when (action) {
                "history" -> R.string.clear_history
                "bookmarks" -> R.string.clear_bookmarks
                "playlists" -> R.string.clear_playlists
                else -> R.string.reset_settings
            }
            ConfirmSheetDialog(
                title = stringResource(titleRes),
                body = stringResource(titleRes),
                primaryLabel = stringResource(R.string.confirm),
                onPrimary = {
                    confirmAction = null
                    when (action) {
                        "history" -> viewModel.clearHistory()
                        "bookmarks" -> viewModel.clearBookmarks()
                        "playlists" -> viewModel.clearPlaylists()
                        "reset" -> viewModel.resetAllSettings()
                    }
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { confirmAction = null },
                isDanger = true
            )
        }
    }
}
