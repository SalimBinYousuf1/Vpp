package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.prefs.PreferencesRepository
import com.example.library.AspectRatioMode
import com.example.library.AudioTrackInfo
import com.example.library.LibraryRepository
import com.example.library.LoopMode
import com.example.library.SubtitleStyleConfig
import com.example.library.SubtitleTrackInfo
import com.example.library.VideoItem
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class PlayerPlaybackError {
    data class Unsupported(val codecName: String) : PlayerPlaybackError()
    data class Corrupted(val codecName: String) : PlayerPlaybackError()
    data object MissingFile : PlayerPlaybackError()
}

data class PlayerUiState(
    val currentVideo: VideoItem? = null,
    val queue: List<VideoItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val loopMode: LoopMode = LoopMode.OFF,
    val aspectMode: AspectRatioMode = AspectRatioMode.FIT,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val isHardwareDecoder: Boolean = true,
    val showSlowHardwareWarning: Boolean = false,
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList(),
    val selectedSubtitleId: String? = null, // null = Off
    val activeSubtitleText: String = "",
    val subtitleDelayMs: Long = 0L,
    val error: PlayerPlaybackError? = null,
    val hasActiveSession: Boolean = false,
    val controlsLocked: Boolean = false,
    val orientationLocked: Boolean = false
) {
    val hasPrevious: Boolean get() = queue.size > 1 && currentIndex > 0
    val hasNext: Boolean get() = queue.size > 1 && currentIndex in 0 until (queue.size - 1)
}

class PlayerController(
    private val context: Context,
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    val equalizerManager: EqualizerManager,
    val subtitleRepository: SubtitleRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _floatingPlayerVisible = MutableStateFlow(false)
    val floatingPlayerVisible: StateFlow<Boolean> = _floatingPlayerVisible.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var loadQueueJob: Job? = null
    private var lastResumeSavedAtMs: Long = 0L

    private var externalCues: List<SubtitleCue> = emptyList()
    private var embeddedCueText: String = ""
    private var currentSubtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig()

    private var pendingQueue: List<VideoItem>? = null
    private var pendingStartIndex: Int = 0
    private var pendingStartPositionMs: Long? = null

    init {
        scope.launch {
            preferencesRepository.preferences.collect { prefs ->
                currentSubtitleStyle = prefs.subtitleStyle
                equalizerManager.applyVolumeBoost(prefs.volumeBoost)
                refreshActiveSubtitleText()
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                attachListeners(controller)
                val q = pendingQueue
                if (q != null) {
                    val idx = pendingStartIndex
                    val pos = pendingStartPositionMs
                    pendingQueue = null
                    pendingStartPositionMs = null
                    playQueueInternal(controller, q, idx, pos)
                }
            }
        }, MoreExecutors.directExecutor())
    }

    fun activeExoPlayer(): ExoPlayer? = PlaybackServiceBridge.activePlayer

    fun playVideo(video: VideoItem, queue: List<VideoItem> = listOf(video), overrideStartPositionMs: Long? = null) {
        val effectiveQueue = if (queue.any { it.id == video.id }) queue else listOf(video)
        val startIndex = effectiveQueue.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
        _floatingPlayerVisible.value = false

        val controller = mediaController
        if (controller == null) {
            pendingQueue = effectiveQueue
            pendingStartIndex = startIndex
            pendingStartPositionMs = overrideStartPositionMs
            connect()
        } else {
            playQueueInternal(controller, effectiveQueue, startIndex, overrideStartPositionMs)
        }
    }

    @OptIn(UnstableApi::class)
    private fun playQueueInternal(
        controller: MediaController,
        queue: List<VideoItem>,
        startIndex: Int,
        overrideStartPositionMs: Long?
    ) {
        if (queue.isEmpty()) return
        val safeStartIndex = startIndex.coerceIn(queue.indices)
        loadQueueJob?.cancel()
        loadQueueJob = scope.launch {
            val prefs = preferencesRepository.preferences.first()
            val targetVideo = queue[safeStartIndex]

            val mediaItems = queue.map { v ->
                MediaItem.Builder()
                    .setMediaId(v.id.toString())
                    .setUri(Uri.parse(v.uri))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(v.title)
                            .setSubtitle(v.metadataSummary)
                            .build()
                    )
                    .build()
            }

            val startPos = when {
                overrideStartPositionMs != null -> overrideStartPositionMs
                prefs.resumePlayback && !targetVideo.isWatched && targetVideo.lastPositionMs > 1500L -> targetVideo.lastPositionMs
                else -> 0L
            }

            // Check hardware decoder availability for 4K HEVC/AV1 warning (Section 13)
            val mime = if (targetVideo.codec.isNotBlank()) "video/${targetVideo.codec.lowercase()}" else targetVideo.mimeType
            val isHw = libraryRepository.fileActions.isHardwareDecoderAvailable(mime)
            val isHighRes = targetVideo.height >= 2160 || targetVideo.width >= 3840

            externalCues = emptyList()
            embeddedCueText = ""

            _uiState.value = _uiState.value.copy(
                currentVideo = targetVideo,
                queue = queue,
                currentIndex = safeStartIndex,
                isBuffering = true,
                positionMs = startPos,
                durationMs = targetVideo.durationMs,
                speed = prefs.defaultSpeed,
                videoWidth = targetVideo.width,
                videoHeight = targetVideo.height,
                isHardwareDecoder = isHw,
                showSlowHardwareWarning = isHighRes && !isHw,
                error = null,
                hasActiveSession = true,
                selectedSubtitleId = null,
                activeSubtitleText = ""
            )

            controller.setMediaItems(mediaItems, safeStartIndex, startPos)
            controller.playbackParameters = PlaybackParameters(
                prefs.defaultSpeed,
                if (prefs.pitchCorrection) 1.0f else prefs.defaultSpeed
            )
            applyLoopModeToPlayer(controller, _uiState.value.loopMode)
            controller.prepare()
            controller.play()

            // Attach Equalizer if ExoPlayer already has audioSessionId
            PlaybackServiceBridge.activePlayer?.let { exo ->
                if (exo.audioSessionId > 0) {
                    equalizerManager.attachToAudioSession(exo.audioSessionId, prefs.equalizerPresetIndex, prefs.volumeBoost)
                }
            }

            loadSubtitlesForVideo(targetVideo, prefs.subtitleStyle)
            libraryRepository.recordPlayHistory(targetVideo, startPos)
            startPositionTicker()
        }
    }

    @OptIn(UnstableApi::class)
    private fun attachListeners(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
                if (!isPlaying) {
                    persistCurrentResume(force = true)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                _uiState.value = _uiState.value.copy(
                    isBuffering = buffering,
                    durationMs = controller.duration.takeIf { it > 0 } ?: _uiState.value.durationMs
                )
                if (playbackState == Player.STATE_READY) {
                    PlaybackServiceBridge.activePlayer?.let { exo ->
                        if (exo.audioSessionId > 0) {
                            scope.launch {
                                val prefs = preferencesRepository.preferences.first()
                                equalizerManager.attachToAudioSession(
                                    exo.audioSessionId,
                                    prefs.equalizerPresetIndex,
                                    prefs.volumeBoost
                                )
                            }
                        }
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    persistCurrentResume(force = true)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = controller.currentMediaItemIndex
                val q = _uiState.value.queue
                if (idx in q.indices) {
                    val v = q[idx]
                    externalCues = emptyList()
                    embeddedCueText = ""
                    _uiState.value = _uiState.value.copy(
                        currentVideo = v,
                        currentIndex = idx,
                        durationMs = v.durationMs,
                        error = null,
                        selectedSubtitleId = null,
                        activeSubtitleText = ""
                    )
                    scope.launch {
                        val prefs = preferencesRepository.preferences.first()
                        loadSubtitlesForVideo(v, prefs.subtitleStyle)
                        libraryRepository.recordPlayHistory(v, controller.currentPosition)
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    _uiState.value = _uiState.value.copy(
                        videoWidth = videoSize.width,
                        videoHeight = videoSize.height
                    )
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                parseTracks(tracks)
            }

            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                embeddedCueText = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n")
                refreshActiveSubtitleText()
            }

            override fun onPlayerError(error: PlaybackException) {
                val video = _uiState.value.currentVideo
                val uriExists = video?.let {
                    runCatching { context.contentResolver.openFileDescriptor(Uri.parse(it.uri), "r")?.close(); true }
                        .getOrDefault(false)
                } ?: false

                val mapped = when {
                    !uriExists -> PlayerPlaybackError.MissingFile
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                        error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED -> {
                        PlayerPlaybackError.Corrupted(video?.codec ?: "Unknown")
                    }
                    else -> PlayerPlaybackError.Unsupported(video?.codec?.ifBlank { video.mimeType } ?: "Unknown")
                }
                _uiState.value = _uiState.value.copy(error = mapped, isBuffering = false, isPlaying = false)
            }
        })
    }

    @OptIn(UnstableApi::class)
    private fun parseTracks(tracks: Tracks) {
        val audioList = mutableListOf<AudioTrackInfo>()
        val embeddedSubs = mutableListOf<SubtitleTrackInfo>()

        tracks.groups.forEachIndexed { groupIndex, group ->
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val fmt = group.getTrackFormat(i)
                    val lang = fmt.language
                    val label = fmt.label ?: lang?.uppercase() ?: "Audio ${audioList.size + 1}"
                    audioList.add(
                        AudioTrackInfo(
                            groupIndex = groupIndex,
                            trackIndex = i,
                            label = label,
                            language = lang,
                            channelCount = fmt.channelCount,
                            isSelected = group.isTrackSelected(i)
                        )
                    )
                }
            } else if (group.type == C.TRACK_TYPE_TEXT) {
                for (i in 0 until group.length) {
                    val fmt = group.getTrackFormat(i)
                    val lang = fmt.language
                    val label = fmt.label ?: lang?.uppercase() ?: "Subtitle ${embeddedSubs.size + 1}"
                    val id = "emb:$groupIndex:$i"
                    embeddedSubs.add(
                        SubtitleTrackInfo(
                            id = id,
                            label = label,
                            language = lang,
                            isExternal = false,
                            isSupported = true,
                            isSelected = group.isTrackSelected(i)
                        )
                    )
                }
            }
        }

        val currentExternal = _uiState.value.subtitleTracks.filter { it.isExternal }
        val combinedSubs = embeddedSubs + currentExternal
        val selectedEmb = embeddedSubs.firstOrNull { it.isSelected }?.id
        val selectedId = if (_uiState.value.selectedSubtitleId?.startsWith("ext:") == true) {
            _uiState.value.selectedSubtitleId
        } else {
            selectedEmb
        }

        _uiState.value = _uiState.value.copy(
            audioTracks = audioList,
            subtitleTracks = combinedSubs.map { it.copy(isSelected = it.id == selectedId) },
            selectedSubtitleId = selectedId
        )
    }

    private suspend fun loadSubtitlesForVideo(video: VideoItem, style: SubtitleStyleConfig) {
        val externals = subtitleRepository.discoverExternalSubtitles(
            Uri.parse(video.uri),
            video.displayName,
            video.folderPath
        )
        val existingEmbedded = _uiState.value.subtitleTracks.filter { !it.isExternal }
        val combined = existingEmbedded + externals

        val perVideoPref = libraryRepository.getSubtitlePref(video.id)
        val delayMs = perVideoPref?.delayMs ?: style.delayMs

        var autoSelectId: String? = perVideoPref?.subtitleUri?.let { uri ->
            combined.firstOrNull { it.uri == uri }?.id
        }
        if (autoSelectId == null && style.defaultEnabled) {
            autoSelectId = combined.firstOrNull {
                it.isSupported && it.language.equals(style.preferredLanguage, ignoreCase = true)
            }?.id ?: combined.firstOrNull { it.isSupported }?.id
        }

        _uiState.value = _uiState.value.copy(
            subtitleTracks = combined.map { it.copy(isSelected = it.id == autoSelectId) },
            selectedSubtitleId = autoSelectId,
            subtitleDelayMs = delayMs
        )
        if (autoSelectId != null) {
            selectSubtitleTrack(autoSelectId)
        }
    }

    fun selectSubtitleTrack(trackId: String?) {
        val currentTracks = _uiState.value.subtitleTracks
        val target = currentTracks.firstOrNull { it.id == trackId }
        if (target != null && !target.isSupported) return

        val controller = mediaController
        val paramsBuilder = controller?.trackSelectionParameters?.buildUpon()

        if (trackId == null) {
            externalCues = emptyList()
            embeddedCueText = ""
            paramsBuilder?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            controller?.trackSelectionParameters = paramsBuilder?.build() ?: return
        } else if (trackId.startsWith("ext:") && target?.uri != null) {
            paramsBuilder?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            controller?.trackSelectionParameters = paramsBuilder?.build() ?: return
            val targetUri = target.uri
            val encoding = currentSubtitleStyle.encoding
            scope.launch {
                val cues = withContext(Dispatchers.IO) {
                    subtitleRepository.loadExternalCues(targetUri, encoding)
                }
                if (_uiState.value.selectedSubtitleId == trackId) {
                    externalCues = cues
                    refreshActiveSubtitleText()
                }
            }
        } else if (trackId.startsWith("emb:")) {
            externalCues = emptyList()
            val parts = trackId.split(":")
            val groupIdx = parts.getOrNull(1)?.toIntOrNull()
            val trackIdx = parts.getOrNull(2)?.toIntOrNull()
            val tracks = controller?.currentTracks
            if (groupIdx != null && trackIdx != null && tracks != null && groupIdx in tracks.groups.indices) {
                val mediaGroup = tracks.groups[groupIdx].mediaTrackGroup
                paramsBuilder?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                paramsBuilder?.setOverrideForType(TrackSelectionOverride(mediaGroup, listOf(trackIdx)))
                controller.trackSelectionParameters = paramsBuilder?.build() ?: return
            }
        }

        _uiState.value = _uiState.value.copy(
            selectedSubtitleId = trackId,
            subtitleTracks = currentTracks.map { it.copy(isSelected = it.id == trackId) }
        )
        refreshActiveSubtitleText()

        val videoId = _uiState.value.currentVideo?.id
        if (videoId != null) {
            scope.launch {
                libraryRepository.saveSubtitlePref(videoId, target?.uri, _uiState.value.subtitleDelayMs)
            }
        }
    }

    fun importAndSelectSubtitle(uri: Uri) {
        val video = _uiState.value.currentVideo ?: return
        scope.launch {
            val imported = withContext(Dispatchers.IO) {
                subtitleRepository.importSubtitleFile(uri, video.displayName)
            } ?: return@launch
            val updated = (_uiState.value.subtitleTracks + imported).distinctBy { it.id }
            _uiState.value = _uiState.value.copy(subtitleTracks = updated)
            if (imported.isSupported) {
                selectSubtitleTrack(imported.id)
            }
        }
    }

    fun setSubtitleDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(-5000L, 5000L)
        _uiState.value = _uiState.value.copy(subtitleDelayMs = clamped)
        refreshActiveSubtitleText()
        val videoId = _uiState.value.currentVideo?.id ?: return
        scope.launch {
            val selectedUri = _uiState.value.subtitleTracks.firstOrNull { it.isSelected }?.uri
            libraryRepository.saveSubtitlePref(videoId, selectedUri, clamped)
        }
    }

    fun selectAudioTrack(track: AudioTrackInfo) {
        val controller = mediaController ?: return
        val tracks = controller.currentTracks
        if (track.groupIndex !in tracks.groups.indices) return
        val mediaGroup = tracks.groups[track.groupIndex].mediaTrackGroup
        val params = controller.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(mediaGroup, listOf(track.trackIndex)))
            .build()
        controller.trackSelectionParameters = params
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0)
            }
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val dur = _uiState.value.durationMs
        val target = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        controller.seekTo(target)
        _uiState.value = _uiState.value.copy(positionMs = target)
        refreshActiveSubtitleText()
    }

    fun seekBy(deltaMs: Long) {
        val current = mediaController?.currentPosition ?: _uiState.value.positionMs
        seekTo(current + deltaMs)
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L || !_uiState.value.hasPrevious) {
            seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (_uiState.value.hasNext) {
            controller.seekToNextMediaItem()
        }
    }

    fun setSpeed(speed: Float) {
        val controller = mediaController
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            preferencesRepository.setDefaultSpeed(speed)
            controller?.playbackParameters = PlaybackParameters(
                speed,
                if (prefs.pitchCorrection) 1.0f else speed
            )
            _uiState.value = _uiState.value.copy(speed = speed)
        }
    }

    fun setLoopMode(mode: LoopMode) {
        _uiState.value = _uiState.value.copy(loopMode = mode)
        mediaController?.let { applyLoopModeToPlayer(it, mode) }
    }

    private fun applyLoopModeToPlayer(controller: Player, mode: LoopMode) {
        controller.repeatMode = when (mode) {
            LoopMode.OFF -> Player.REPEAT_MODE_OFF
            LoopMode.REPEAT_ONE -> Player.REPEAT_MODE_ONE
            LoopMode.REPEAT_ALL -> Player.REPEAT_MODE_ALL
        }
    }

    fun setAspectMode(mode: AspectRatioMode) {
        _uiState.value = _uiState.value.copy(aspectMode = mode)
    }

    fun setControlsLocked(locked: Boolean) {
        _uiState.value = _uiState.value.copy(controlsLocked = locked)
    }

    fun setOrientationLocked(locked: Boolean) {
        _uiState.value = _uiState.value.copy(orientationLocked = locked)
    }

    fun updateQueue(newQueue: List<VideoItem>) {
        val current = _uiState.value.currentVideo ?: return
        val newIndex = newQueue.indexOfFirst { it.id == current.id }
        if (newIndex < 0) return
        _uiState.value = _uiState.value.copy(queue = newQueue, currentIndex = newIndex)
    }

    fun clearQueueKeepingCurrent() {
        val current = _uiState.value.currentVideo ?: return
        _uiState.value = _uiState.value.copy(queue = listOf(current), currentIndex = 0)
    }

    fun onLeavingPlayerScreen(keepPlayingInWindow: Boolean) {
        persistCurrentResume(force = true)
        if (_uiState.value.isPlaying && keepPlayingInWindow) {
            _floatingPlayerVisible.value = true
        }
    }

    fun dismissFloatingPlayerAndStop() {
        _floatingPlayerVisible.value = false
        stopAndDismissSession()
    }

    fun hideFloatingPlayer() {
        _floatingPlayerVisible.value = false
    }

    fun stopAndDismissSession() {
        persistCurrentResume(force = true)
        positionJob?.cancel()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _floatingPlayerVisible.value = false
        _uiState.value = PlayerUiState()
    }

    fun exitAppCompletely() {
        stopAndDismissSession()
        equalizerManager.release()
        PlaybackServiceBridge.activeService?.stopAndReleaseSession()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0 } ?: _uiState.value.durationMs
                    _uiState.value = _uiState.value.copy(
                        positionMs = pos,
                        durationMs = dur,
                        isPlaying = controller.isPlaying
                    )
                    refreshActiveSubtitleText()
                    val now = System.currentTimeMillis()
                    if (controller.isPlaying && now - lastResumeSavedAtMs >= 5000L) {
                        persistCurrentResume(force = false)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun refreshActiveSubtitleText() {
        val selectedId = _uiState.value.selectedSubtitleId
        val text = when {
            selectedId == null -> ""
            selectedId.startsWith("ext:") -> SubtitleParser.activeCuesText(
                externalCues,
                _uiState.value.positionMs,
                _uiState.value.subtitleDelayMs
            )
            else -> embeddedCueText
        }
        if (text != _uiState.value.activeSubtitleText) {
            _uiState.value = _uiState.value.copy(activeSubtitleText = text)
        }
    }

    fun persistCurrentResume(force: Boolean = false) {
        val video = _uiState.value.currentVideo ?: return
        val pos = mediaController?.currentPosition ?: _uiState.value.positionMs
        val dur = _uiState.value.durationMs
        if (!force && pos <= 0L) return
        lastResumeSavedAtMs = System.currentTimeMillis()
        scope.launch {
            libraryRepository.saveResumePosition(video.id, pos, dur)
        }
    }
}
