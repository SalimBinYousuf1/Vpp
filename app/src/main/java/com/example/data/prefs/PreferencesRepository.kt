package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.library.LibraryViewMode
import com.example.library.SnapshotFormat
import com.example.library.SortDirection
import com.example.library.SortField
import com.example.library.SubtitleBgMode
import com.example.library.SubtitleEncoding
import com.example.library.SubtitleStyleConfig
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pheranPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pheran_prefs")

data class PheranPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentOption: AccentOption = AccentOption.BLUE,
    val reduceTransparency: Boolean = false,
    val defaultSpeed: Float = 1.0f,
    val gestureDoubleTap: Boolean = true,
    val gestureHorizontalSeek: Boolean = true,
    val gestureBrightness: Boolean = true,
    val gestureVolume: Boolean = true,
    val swapBrightnessVolume: Boolean = false,
    val seekStepSeconds: Int = 10,
    val autoPlayNext: Boolean = false,
    val resumePlayback: Boolean = true,
    val keepScreenOn: Boolean = true,
    val keepPlayingInWindow: Boolean = false,
    val swipeTipShown: Boolean = false,
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    val preferredAudioLanguage: String = "en",
    val pitchCorrection: Boolean = true,
    val volumeBoost: Boolean = false,
    val equalizerPresetIndex: Int = 0,
    val snapshotFormat: SnapshotFormat = SnapshotFormat.JPEG,
    val thumbnailCacheLimitMb: Int = 300,
    val sortField: SortField = SortField.DATE_ADDED,
    val sortDirection: SortDirection = SortDirection.DESC,
    val libraryViewMode: LibraryViewMode = LibraryViewMode.LIST,
    val lastTab: String = "home",
    val lockTimeoutSeconds: Int = 0, // 0 = immediately, 60 = 1m, 300 = 5m
    val lockOnScreenOff: Boolean = true
)

class PreferencesRepository(private val context: Context) {

    private val bootPrefs by lazy {
        context.getSharedPreferences("pheran_theme_boot", Context.MODE_PRIVATE)
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("app-theme")
        val LEGACY_THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val GESTURE_DOUBLE_TAP = booleanPreferencesKey("gesture_double_tap")
        val GESTURE_HORIZONTAL_SEEK = booleanPreferencesKey("gesture_horizontal_seek")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gesture_brightness")
        val GESTURE_VOLUME = booleanPreferencesKey("gesture_volume")
        val SWAP_BRIGHTNESS_VOLUME = booleanPreferencesKey("swap_brightness_volume")
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val KEEP_PLAYING_IN_WINDOW = booleanPreferencesKey("keep_playing_in_window")
        val SWIPE_TIP_SHOWN = booleanPreferencesKey("swipe_tip_shown")

        val SUBTITLE_DEFAULT_ON = booleanPreferencesKey("subtitle_default_on")
        val SUBTITLE_PREFERRED_LANG = stringPreferencesKey("subtitle_preferred_lang")
        val SUBTITLE_SIZE_SP = floatPreferencesKey("subtitle_size_sp")
        val SUBTITLE_COLOR_ARGB = longPreferencesKey("subtitle_color_argb")
        val SUBTITLE_BG_MODE = stringPreferencesKey("subtitle_bg_mode")
        val SUBTITLE_OUTLINE = booleanPreferencesKey("subtitle_outline")
        val SUBTITLE_POSITION_TOP = booleanPreferencesKey("subtitle_position_top")
        val SUBTITLE_ENCODING = stringPreferencesKey("subtitle_encoding")
        val SUBTITLE_DELAY_MS = longPreferencesKey("subtitle_delay_ms")

        val AUDIO_PREFERRED_LANG = stringPreferencesKey("audio_preferred_lang")
        val PITCH_CORRECTION = booleanPreferencesKey("pitch_correction")
        val VOLUME_BOOST = booleanPreferencesKey("volume_boost")
        val EQ_PRESET_INDEX = intPreferencesKey("eq_preset_index")

        val SNAPSHOT_FORMAT = stringPreferencesKey("snapshot_format")
        val THUMBNAIL_CACHE_MB = intPreferencesKey("thumbnail_cache_mb")

        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_DIRECTION = stringPreferencesKey("sort_direction")
        val LIBRARY_VIEW_MODE = stringPreferencesKey("library_view_mode")
        val LAST_TAB = stringPreferencesKey("last_tab")

        val LOCK_TIMEOUT_SEC = intPreferencesKey("lock_timeout_sec")
        val LOCK_ON_SCREEN_OFF = booleanPreferencesKey("lock_on_screen_off")
    }

    val preferences: Flow<PheranPreferences> = context.pheranPrefsDataStore.data.map { p ->
        PheranPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromStorageKey(p[Keys.THEME_MODE] ?: p[Keys.LEGACY_THEME_MODE]),
            accentOption = enumOrDefault(p[Keys.ACCENT_OPTION], AccentOption.BLUE),
            reduceTransparency = p[Keys.REDUCE_TRANSPARENCY] ?: false,
            defaultSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
            gestureDoubleTap = p[Keys.GESTURE_DOUBLE_TAP] ?: true,
            gestureHorizontalSeek = p[Keys.GESTURE_HORIZONTAL_SEEK] ?: true,
            gestureBrightness = p[Keys.GESTURE_BRIGHTNESS] ?: true,
            gestureVolume = p[Keys.GESTURE_VOLUME] ?: true,
            swapBrightnessVolume = p[Keys.SWAP_BRIGHTNESS_VOLUME] ?: false,
            seekStepSeconds = p[Keys.SEEK_STEP_SECONDS] ?: 10,
            autoPlayNext = p[Keys.AUTO_PLAY_NEXT] ?: false,
            resumePlayback = p[Keys.RESUME_PLAYBACK] ?: true,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            keepPlayingInWindow = p[Keys.KEEP_PLAYING_IN_WINDOW] ?: false,
            swipeTipShown = p[Keys.SWIPE_TIP_SHOWN] ?: false,
            subtitleStyle = SubtitleStyleConfig(
                defaultEnabled = p[Keys.SUBTITLE_DEFAULT_ON] ?: false,
                preferredLanguage = p[Keys.SUBTITLE_PREFERRED_LANG] ?: "en",
                textSizeSp = p[Keys.SUBTITLE_SIZE_SP] ?: 18f,
                textColorArgb = p[Keys.SUBTITLE_COLOR_ARGB] ?: 0xFFFFFFFFL,
                bgMode = enumOrDefault(p[Keys.SUBTITLE_BG_MODE], SubtitleBgMode.TRANSLUCENT),
                outline = p[Keys.SUBTITLE_OUTLINE] ?: true,
                positionTop = p[Keys.SUBTITLE_POSITION_TOP] ?: false,
                encoding = enumOrDefault(p[Keys.SUBTITLE_ENCODING], SubtitleEncoding.AUTO),
                delayMs = p[Keys.SUBTITLE_DELAY_MS] ?: 0L
            ),
            preferredAudioLanguage = p[Keys.AUDIO_PREFERRED_LANG] ?: "en",
            pitchCorrection = p[Keys.PITCH_CORRECTION] ?: true,
            volumeBoost = p[Keys.VOLUME_BOOST] ?: false,
            equalizerPresetIndex = p[Keys.EQ_PRESET_INDEX] ?: 0,
            snapshotFormat = enumOrDefault(p[Keys.SNAPSHOT_FORMAT], SnapshotFormat.JPEG),
            thumbnailCacheLimitMb = p[Keys.THUMBNAIL_CACHE_MB] ?: 300,
            sortField = enumOrDefault(p[Keys.SORT_FIELD], SortField.DATE_ADDED),
            sortDirection = enumOrDefault(p[Keys.SORT_DIRECTION], SortDirection.DESC),
            libraryViewMode = enumOrDefault(p[Keys.LIBRARY_VIEW_MODE], LibraryViewMode.LIST),
            lastTab = p[Keys.LAST_TAB] ?: "home",
            lockTimeoutSeconds = p[Keys.LOCK_TIMEOUT_SEC] ?: 0,
            lockOnScreenOff = p[Keys.LOCK_ON_SCREEN_OFF] ?: true
        )
    }

    fun readThemeModeSync(): ThemeMode {
        val raw = bootPrefs.getString("app-theme", null)
        return ThemeMode.fromStorageKey(raw)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    suspend fun setThemeMode(mode: ThemeMode) {
        bootPrefs.edit().putString("app-theme", mode.storageKey).apply()
        edit {
            it[Keys.THEME_MODE] = mode.storageKey
            it.remove(Keys.LEGACY_THEME_MODE)
        }
    }
    suspend fun setAccentOption(accent: AccentOption) = edit { it[Keys.ACCENT_OPTION] = accent.name }
    suspend fun setReduceTransparency(enabled: Boolean) = edit { it[Keys.REDUCE_TRANSPARENCY] = enabled }
    suspend fun setDefaultSpeed(speed: Float) = edit { it[Keys.DEFAULT_SPEED] = speed }
    suspend fun setGestureDoubleTap(enabled: Boolean) = edit { it[Keys.GESTURE_DOUBLE_TAP] = enabled }
    suspend fun setGestureHorizontalSeek(enabled: Boolean) = edit { it[Keys.GESTURE_HORIZONTAL_SEEK] = enabled }
    suspend fun setGestureBrightness(enabled: Boolean) = edit { it[Keys.GESTURE_BRIGHTNESS] = enabled }
    suspend fun setGestureVolume(enabled: Boolean) = edit { it[Keys.GESTURE_VOLUME] = enabled }
    suspend fun setSwapBrightnessVolume(swapped: Boolean) = edit { it[Keys.SWAP_BRIGHTNESS_VOLUME] = swapped }
    suspend fun setSeekStepSeconds(seconds: Int) = edit { it[Keys.SEEK_STEP_SECONDS] = seconds }
    suspend fun setAutoPlayNext(enabled: Boolean) = edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    suspend fun setResumePlayback(enabled: Boolean) = edit { it[Keys.RESUME_PLAYBACK] = enabled }
    suspend fun setKeepScreenOn(enabled: Boolean) = edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setKeepPlayingInWindow(enabled: Boolean) = edit { it[Keys.KEEP_PLAYING_IN_WINDOW] = enabled }
    suspend fun setSwipeTipShown(shown: Boolean) = edit { it[Keys.SWIPE_TIP_SHOWN] = shown }

    suspend fun updateSubtitleStyle(transform: (SubtitleStyleConfig) -> SubtitleStyleConfig) {
        context.pheranPrefsDataStore.edit { p ->
            val current = SubtitleStyleConfig(
                defaultEnabled = p[Keys.SUBTITLE_DEFAULT_ON] ?: false,
                preferredLanguage = p[Keys.SUBTITLE_PREFERRED_LANG] ?: "en",
                textSizeSp = p[Keys.SUBTITLE_SIZE_SP] ?: 18f,
                textColorArgb = p[Keys.SUBTITLE_COLOR_ARGB] ?: 0xFFFFFFFFL,
                bgMode = enumOrDefault(p[Keys.SUBTITLE_BG_MODE], SubtitleBgMode.TRANSLUCENT),
                outline = p[Keys.SUBTITLE_OUTLINE] ?: true,
                positionTop = p[Keys.SUBTITLE_POSITION_TOP] ?: false,
                encoding = enumOrDefault(p[Keys.SUBTITLE_ENCODING], SubtitleEncoding.AUTO),
                delayMs = p[Keys.SUBTITLE_DELAY_MS] ?: 0L
            )
            val next = transform(current)
            p[Keys.SUBTITLE_DEFAULT_ON] = next.defaultEnabled
            p[Keys.SUBTITLE_PREFERRED_LANG] = next.preferredLanguage
            p[Keys.SUBTITLE_SIZE_SP] = next.textSizeSp
            p[Keys.SUBTITLE_COLOR_ARGB] = next.textColorArgb
            p[Keys.SUBTITLE_BG_MODE] = next.bgMode.name
            p[Keys.SUBTITLE_OUTLINE] = next.outline
            p[Keys.SUBTITLE_POSITION_TOP] = next.positionTop
            p[Keys.SUBTITLE_ENCODING] = next.encoding.name
            p[Keys.SUBTITLE_DELAY_MS] = next.delayMs
        }
    }

    suspend fun setPreferredAudioLanguage(lang: String) = edit { it[Keys.AUDIO_PREFERRED_LANG] = lang }
    suspend fun setPitchCorrection(enabled: Boolean) = edit { it[Keys.PITCH_CORRECTION] = enabled }
    suspend fun setVolumeBoost(enabled: Boolean) = edit { it[Keys.VOLUME_BOOST] = enabled }
    suspend fun setEqualizerPresetIndex(index: Int) = edit { it[Keys.EQ_PRESET_INDEX] = index }
    suspend fun setSnapshotFormat(format: SnapshotFormat) = edit { it[Keys.SNAPSHOT_FORMAT] = format.name }
    suspend fun setThumbnailCacheLimitMb(mb: Int) = edit { it[Keys.THUMBNAIL_CACHE_MB] = mb }
    suspend fun setSort(field: SortField, direction: SortDirection) = edit {
        it[Keys.SORT_FIELD] = field.name
        it[Keys.SORT_DIRECTION] = direction.name
    }
    suspend fun setLibraryViewMode(mode: LibraryViewMode) = edit { it[Keys.LIBRARY_VIEW_MODE] = mode.name }
    suspend fun setLastTab(tab: String) = edit { it[Keys.LAST_TAB] = tab }
    suspend fun setLockTimeoutSeconds(seconds: Int) = edit { it[Keys.LOCK_TIMEOUT_SEC] = seconds }
    suspend fun setLockOnScreenOff(enabled: Boolean) = edit { it[Keys.LOCK_ON_SCREEN_OFF] = enabled }

    suspend fun resetAllSettings() {
        bootPrefs.edit().putString("app-theme", ThemeMode.LIGHT.storageKey).apply()
        context.pheranPrefsDataStore.edit { p ->
            val onboarding = p[Keys.ONBOARDING_COMPLETED] ?: true
            p.clear()
            p[Keys.ONBOARDING_COMPLETED] = onboarding
            p[Keys.THEME_MODE] = ThemeMode.LIGHT.storageKey
        }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.pheranPrefsDataStore.edit(block)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
