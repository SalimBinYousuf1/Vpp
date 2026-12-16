package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.library.MetadataHelper
import com.example.ui.components.ConfirmSheetDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PheranTextField
import com.example.ui.components.SettingsRowCard
import com.example.ui.components.ThemeSwitch
import com.example.ui.icons.PheranIcons
import com.example.ui.icons.PheranOrangePlayMark
import com.example.ui.theme.PheranThemeTokens

enum class SettingsCategory {
    APPEARANCE, PLAYBACK, SUBTITLE, AUDIO, DOWNLOADS, PRIVACY, ABOUT
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onOpenCategory: (SettingsCategory) -> Unit,
    onExitApp: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.storageStats.collectAsStateWithLifecycle()

    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorageStats()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar matching Reference 3, left
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassRoundButton(
                    icon = PheranIcons.BackChevron,
                    contentDescription = stringResource(R.string.back),
                    onClick = {
                        if (searchActive) {
                            searchActive = false
                            searchQuery = ""
                        } else {
                            onBack()
                        }
                    },
                    testTag = "settings_back_button"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = PheranThemeTokens.typography.title1,
                        color = colors.textPrimary
                    )
                }
                GlassRoundButton(
                    icon = if (searchActive) PheranIcons.Close else PheranIcons.Search,
                    contentDescription = stringResource(R.string.search),
                    onClick = {
                        searchActive = !searchActive
                        if (!searchActive) searchQuery = ""
                    },
                    testTag = "settings_search_button"
                )
            }

            if (searchActive) {
                PheranTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = stringResource(R.string.search),
                    placeholder = stringResource(R.string.settings_search_hint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    testTag = "settings_search_input"
                )
            }

            val q = searchQuery.trim().lowercase()
            fun matches(vararg terms: String): Boolean {
                if (q.isEmpty()) return true
                return terms.any { it.lowercase().contains(q) }
            }

            val appearanceTitle = stringResource(R.string.settings_appearance)
            val appearanceSub = stringResource(R.string.settings_appearance_sub)
            val playbackTitle = stringResource(R.string.settings_playback)
            val playbackSub = stringResource(R.string.settings_playback_sub)
            val subtitleTitle = stringResource(R.string.settings_subtitle)
            val subtitleSub = stringResource(R.string.settings_subtitle_sub)
            val audioTitle = stringResource(R.string.settings_audio)
            val audioSub = stringResource(R.string.settings_audio_sub)
            val downloadsTitle = stringResource(R.string.settings_downloads)
            val downloadsSub = stringResource(R.string.settings_downloads_sub)
            val privacyTitle = stringResource(R.string.settings_privacy)
            val privacySub = stringResource(R.string.settings_privacy_sub)
            val aboutTitle = stringResource(R.string.settings_about)

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = bottomInsetPadding + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                if (q.isEmpty()) {
                    // Identity card (matching Reference 3 left)
                    item(key = "identity") {
                        GlassSurface(
                            level = GlassLevel.HIGH,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 20.dp)
                            ) {
                                PheranOrangePlayMark(size = 64.dp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = PheranThemeTokens.typography.title1,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.app_subtitle),
                                        style = PheranThemeTokens.typography.subhead,
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.about_tagline),
                                        style = PheranThemeTokens.typography.caption,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }
                }

                if (matches(appearanceTitle, appearanceSub, "theme", "dark", "light", "neumorphic", "auto")) {
                    item(key = "appearance") {
                        SettingsRowCard(
                            icon = PheranIcons.Palette,
                            title = stringResource(R.string.settings_appearance),
                            subtitle = stringResource(R.string.settings_appearance_sub),
                            onClick = { onOpenCategory(SettingsCategory.APPEARANCE) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ThemeSwitch(
                                        currentMode = prefs.themeMode,
                                        onSelectMode = { viewModel.setThemeMode(it) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = PheranIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_appearance_row"
                        )
                    }
                }

                if (matches(playbackTitle, playbackSub, "speed", "gesture", "seek", "resume", "window")) {
                    item(key = "playback") {
                        SettingsRowCard(
                            icon = PheranIcons.PlayOutline,
                            title = stringResource(R.string.settings_playback),
                            subtitle = stringResource(R.string.settings_playback_sub),
                            onClick = { onOpenCategory(SettingsCategory.PLAYBACK) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_playback_row"
                        )
                    }
                }

                if (matches(subtitleTitle, subtitleSub, "caption", "cc", "encoding", "delay", "font")) {
                    item(key = "subtitle") {
                        SettingsRowCard(
                            icon = PheranIcons.Subtitles,
                            title = stringResource(R.string.settings_subtitle),
                            subtitle = stringResource(R.string.settings_subtitle_sub),
                            onClick = { onOpenCategory(SettingsCategory.SUBTITLE) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_subtitle_row"
                        )
                    }
                }

                if (matches(audioTitle, audioSub, "equalizer", "equaliser", "boost", "pitch")) {
                    item(key = "audio") {
                        SettingsRowCard(
                            icon = PheranIcons.Speaker,
                            title = stringResource(R.string.settings_audio),
                            subtitle = stringResource(R.string.settings_audio_sub),
                            onClick = { onOpenCategory(SettingsCategory.AUDIO) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_audio_row"
                        )
                    }
                }

                if (matches(downloadsTitle, downloadsSub, "storage", "cache", "snapshot", "thumbnail")) {
                    item(key = "downloads") {
                        SettingsRowCard(
                            icon = PheranIcons.Download,
                            title = stringResource(R.string.settings_downloads),
                            subtitle = stringResource(R.string.settings_downloads_sub),
                            value = MetadataHelper.formatFileSize(stats.totalBytes),
                            onClick = { onOpenCategory(SettingsCategory.DOWNLOADS) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_downloads_row"
                        )
                    }
                }

                if (matches(privacyTitle, privacySub, "lock", "pattern", "permission", "history", "bookmarks", "offline")) {
                    item(key = "privacy") {
                        SettingsRowCard(
                            icon = PheranIcons.Lock,
                            title = stringResource(R.string.settings_privacy),
                            subtitle = stringResource(R.string.settings_privacy_sub),
                            onClick = { onOpenCategory(SettingsCategory.PRIVACY) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_privacy_row"
                        )
                    }
                }

                if (matches(aboutTitle, BuildConfig.VERSION_NAME, "licence", "version", "build")) {
                    item(key = "about") {
                        SettingsRowCard(
                            icon = PheranIcons.Info,
                            title = stringResource(R.string.settings_about),
                            subtitle = stringResource(R.string.settings_about_sub, BuildConfig.VERSION_NAME),
                            onClick = { onOpenCategory(SettingsCategory.ABOUT) },
                            modifier = Modifier.widthIn(max = 600.dp),
                            testTag = "settings_about_row"
                        )
                    }
                }

                if (q.isEmpty()) {
                    item(key = "exit") {
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassPrimaryButton(
                            label = stringResource(R.string.exit_app),
                            leadingIcon = PheranIcons.Exit,
                            filledAccent = false,
                            onClick = { showExitConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            testTag = "settings_exit_button"
                        )
                    }
                }
            }
        }

        if (showExitConfirm) {
            ConfirmSheetDialog(
                title = stringResource(R.string.exit_confirm_title),
                body = stringResource(R.string.exit_confirm_body),
                primaryLabel = stringResource(R.string.exit),
                onPrimary = {
                    showExitConfirm = false
                    onExitApp()
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { showExitConfirm = false },
                isDanger = true
            )
        }
    }
}
