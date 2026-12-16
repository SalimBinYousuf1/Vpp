package com.example.ui.settings

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.lock.AppLockManager
import com.example.data.prefs.PheranPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.library.LibraryRepository
import com.example.library.MediaOperationIntent
import com.example.library.SnapshotFormat
import com.example.library.StorageStats
import com.example.library.SubtitleStyleConfig
import com.example.playback.EqualizerManager
import com.example.playback.PlayerController
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    val preferencesRepository: PreferencesRepository,
    val libraryRepository: LibraryRepository,
    val appLockManager: AppLockManager,
    val equalizerManager: EqualizerManager,
    val playerController: PlayerController
) : ViewModel() {

    val preferences: StateFlow<PheranPreferences> = preferencesRepository.preferences
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PheranPreferences(themeMode = preferencesRepository.readThemeModeSync())
        )

    val isAppLockEnabled: StateFlow<Boolean> = appLockManager.isEnabled

    val equalizerState = equalizerManager.state

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = libraryRepository.fileActions.computeStorageStats()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAccentOption(accent: AccentOption) {
        viewModelScope.launch { preferencesRepository.setAccentOption(accent) }
    }

    fun setReduceTransparency(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReduceTransparency(enabled) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setDefaultSpeed(speed) }
    }

    fun setGestureDoubleTap(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureDoubleTap(enabled) }
    }

    fun setGestureHorizontalSeek(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureHorizontalSeek(enabled) }
    }

    fun setGestureBrightness(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureBrightness(enabled) }
    }

    fun setGestureVolume(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureVolume(enabled) }
    }

    fun setSwapBrightnessVolume(swapped: Boolean) {
        viewModelScope.launch { preferencesRepository.setSwapBrightnessVolume(swapped) }
    }

    fun setSeekStepSeconds(sec: Int) {
        viewModelScope.launch { preferencesRepository.setSeekStepSeconds(sec) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoPlayNext(enabled) }
    }

    fun setResumePlayback(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setResumePlayback(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenOn(enabled) }
    }

    fun setKeepPlayingInWindow(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepPlayingInWindow(enabled) }
    }

    fun showTipsAgain() {
        viewModelScope.launch { preferencesRepository.setSwipeTipShown(false) }
    }

    fun updateSubtitleStyle(transform: (SubtitleStyleConfig) -> SubtitleStyleConfig) {
        viewModelScope.launch { preferencesRepository.updateSubtitleStyle(transform) }
    }

    fun setPreferredAudioLanguage(lang: String) {
        viewModelScope.launch { preferencesRepository.setPreferredAudioLanguage(lang) }
    }

    fun setPitchCorrection(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPitchCorrection(enabled) }
    }

    fun setVolumeBoost(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVolumeBoost(enabled) }
    }

    fun selectEqualizerPreset(index: Int) {
        equalizerManager.selectPreset(index)
        viewModelScope.launch { preferencesRepository.setEqualizerPresetIndex(index) }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Short) {
        equalizerManager.setBandLevel(bandIndex, levelMb)
    }

    fun setSnapshotFormat(format: SnapshotFormat) {
        viewModelScope.launch { preferencesRepository.setSnapshotFormat(format) }
    }

    fun setThumbnailCacheLimitMb(mb: Int) {
        viewModelScope.launch {
            preferencesRepository.setThumbnailCacheLimitMb(mb)
            libraryRepository.thumbnailManager.enforceCacheLimit(mb)
            refreshStorageStats()
        }
    }

    fun clearThumbnails() {
        viewModelScope.launch {
            libraryRepository.thumbnailManager.clearCache()
            refreshStorageStats()
        }
    }

    fun clearCopiedSubtitles() {
        viewModelScope.launch {
            libraryRepository.fileActions.clearCopiedSubtitles()
            refreshStorageStats()
        }
    }

    fun clearSnapshots(onNeedsConfirm: (IntentSender) -> Unit) {
        viewModelScope.launch {
            when (val res = libraryRepository.fileActions.buildDeleteSnapshotsIntentSender()) {
                is MediaOperationIntent.NeedsSystemConfirm -> onNeedsConfirm(res.intentSender)
                else -> refreshStorageStats()
            }
        }
    }

    fun removeAppLock() {
        appLockManager.removeAppLock()
    }

    fun setLockTimeoutSeconds(sec: Int) {
        viewModelScope.launch { preferencesRepository.setLockTimeoutSeconds(sec) }
    }

    fun setLockOnScreenOff(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLockOnScreenOff(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    fun clearBookmarks() {
        viewModelScope.launch { libraryRepository.clearBookmarks() }
    }

    fun clearPlaylists() {
        viewModelScope.launch { libraryRepository.clearPlaylists() }
    }

    fun resetAllSettings() {
        viewModelScope.launch { preferencesRepository.resetAllSettings() }
    }

    fun rescanLibrary(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = libraryRepository.mediaScanner.scanNow()
            onDone(count)
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val libraryRepository: LibraryRepository,
        private val appLockManager: AppLockManager,
        private val equalizerManager: EqualizerManager,
        private val playerController: PlayerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                preferencesRepository = preferencesRepository,
                libraryRepository = libraryRepository,
                appLockManager = appLockManager,
                equalizerManager = equalizerManager,
                playerController = playerController
            ) as T
        }
    }
}
