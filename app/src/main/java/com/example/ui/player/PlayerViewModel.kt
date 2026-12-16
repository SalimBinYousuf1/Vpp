package com.example.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.PheranPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.library.AspectRatioMode
import com.example.library.AudioTrackInfo
import com.example.library.LibraryRepository
import com.example.library.LoopMode
import com.example.library.PlaylistInfo
import com.example.library.SnapshotResult
import com.example.library.SubtitleStyleConfig
import com.example.library.VideoDetailedInfo
import com.example.library.VideoItem
import com.example.playback.EqualizerManager
import com.example.playback.PlayerController
import com.example.playback.PlayerUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class PlayerToastEvent {
    data class Plain(val message: String) : PlayerToastEvent()
    data class SnapshotSaved(val uri: Uri, val displayPath: String) : PlayerToastEvent()
}

class PlayerViewModel(
    val playerController: PlayerController,
    val libraryRepository: LibraryRepository,
    val preferencesRepository: PreferencesRepository,
    val equalizerManager: EqualizerManager
) : ViewModel() {

    val uiState: StateFlow<PlayerUiState> = playerController.uiState

    val preferences: StateFlow<PheranPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PheranPreferences())

    val playlists: StateFlow<List<PlaylistInfo>> = libraryRepository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equalizerState = equalizerManager.state

    private val _toastEvents = MutableSharedFlow<PlayerToastEvent>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(ms: Long) = playerController.seekTo(ms)
    fun seekBy(deltaMs: Long) = playerController.seekBy(deltaMs)
    fun skipPrevious() = playerController.skipPrevious()
    fun skipNext() = playerController.skipNext()
    fun setSpeed(speed: Float) = playerController.setSpeed(speed)
    fun setLoopMode(mode: LoopMode) = playerController.setLoopMode(mode)
    fun setAspectMode(mode: AspectRatioMode) = playerController.setAspectMode(mode)
    fun setControlsLocked(locked: Boolean) = playerController.setControlsLocked(locked)
    fun setOrientationLocked(locked: Boolean) = playerController.setOrientationLocked(locked)
    fun selectSubtitleTrack(trackId: String?) = playerController.selectSubtitleTrack(trackId)
    fun importSubtitle(uri: Uri) = playerController.importAndSelectSubtitle(uri)
    fun setSubtitleDelayMs(delayMs: Long) = playerController.setSubtitleDelayMs(delayMs)
    fun selectAudioTrack(track: AudioTrackInfo) = playerController.selectAudioTrack(track)
    fun updateQueue(newQueue: List<VideoItem>) = playerController.updateQueue(newQueue)
    fun clearQueueKeepingCurrent() = playerController.clearQueueKeepingCurrent()
    fun playQueueItem(video: VideoItem) {
        val q = uiState.value.queue.ifEmpty { listOf(video) }
        playerController.playVideo(video, q)
    }

    fun selectEqualizerPreset(index: Int) {
        equalizerManager.selectPreset(index)
        viewModelScope.launch {
            preferencesRepository.setEqualizerPresetIndex(index)
        }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Short) {
        equalizerManager.setBandLevel(bandIndex, levelMb)
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerManager.setEnabled(enabled)
    }

    fun setVolumeBoost(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVolumeBoost(enabled)
        }
    }

    fun updateSubtitleStyle(transform: (SubtitleStyleConfig) -> SubtitleStyleConfig) {
        viewModelScope.launch {
            preferencesRepository.updateSubtitleStyle(transform)
        }
    }

    fun markSwipeTipShown() {
        viewModelScope.launch {
            preferencesRepository.setSwipeTipShown(true)
        }
    }

    fun addBookmark(labelPrefix: String) {
        val state = uiState.value
        val video = state.currentVideo ?: return
        viewModelScope.launch {
            libraryRepository.addBookmark(video.id, state.positionMs, labelPrefix)
            _toastEvents.tryEmit(PlayerToastEvent.Plain(labelPrefix))
        }
    }

    fun readDetailedInfo(): VideoDetailedInfo? {
        val video = uiState.value.currentVideo ?: return null
        return libraryRepository.fileActions.readDetailedInfo(video)
    }

    fun removeCurrentMissingFromLibrary() {
        val video = uiState.value.currentVideo ?: return
        viewModelScope.launch {
            libraryRepository.hideFromLibrary(video.id)
            playerController.stopAndDismissSession()
        }
    }

    fun captureSnapshot(
        surfaceView: SurfaceView?,
        drmMessage: String,
        failedMessage: String
    ) {
        val video = uiState.value.currentVideo ?: return
        val format = preferences.value.snapshotFormat
        viewModelScope.launch {
            if (surfaceView == null || surfaceView.width <= 0 || surfaceView.height <= 0) {
                _toastEvents.tryEmit(PlayerToastEvent.Plain(failedMessage))
                return@launch
            }
            val bitmap = captureSurfaceBitmap(surfaceView)
            if (bitmap == null) {
                _toastEvents.tryEmit(PlayerToastEvent.Plain(failedMessage))
                return@launch
            }
            when (val result = libraryRepository.fileActions.saveSnapshot(bitmap, video.title, format)) {
                is SnapshotResult.Saved -> _toastEvents.tryEmit(
                    PlayerToastEvent.SnapshotSaved(result.uri, result.displayPath)
                )
                is SnapshotResult.DrmBlocked -> _toastEvents.tryEmit(PlayerToastEvent.Plain(drmMessage))
                is SnapshotResult.Failed -> _toastEvents.tryEmit(PlayerToastEvent.Plain(failedMessage))
            }
            bitmap.recycle()
        }
    }

    private suspend fun captureSurfaceBitmap(surfaceView: SurfaceView): Bitmap? {
        if (!surfaceView.holder.surface.isValid) return null
        val w = surfaceView.width.coerceAtLeast(1)
        val h = surfaceView.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return suspendCancellableCoroutine { cont ->
            try {
                PixelCopy.request(
                    surfaceView,
                    bitmap,
                    { result ->
                        if (result == PixelCopy.SUCCESS) {
                            if (cont.isActive) cont.resume(bitmap)
                        } else {
                            bitmap.recycle()
                            if (cont.isActive) cont.resume(null)
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Exception) {
                bitmap.recycle()
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun onLeaveScreen() {
        val keepInWindow = preferences.value.keepPlayingInWindow
        playerController.onLeavingPlayerScreen(keepInWindow)
    }

    fun onShowToast(message: String) {
        _toastEvents.tryEmit(PlayerToastEvent.Plain(message))
    }

    class Factory(
        private val playerController: PlayerController,
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository,
        private val equalizerManager: EqualizerManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerViewModel(
                playerController = playerController,
                libraryRepository = libraryRepository,
                preferencesRepository = preferencesRepository,
                equalizerManager = equalizerManager
            ) as T
        }
    }
}
