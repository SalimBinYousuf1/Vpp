package com.example.playback

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.example.library.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps the platform Equalizer and LoudnessEnhancer effects bound to ExoPlayer's audioSessionId.
 * Falls back cleanly with isAvailable = false where the device does not expose an Equalizer (D8).
 */
class EqualizerManager {

    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var boundAudioSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToAudioSession(audioSessionId: Int, savedPresetIndex: Int, volumeBoostEnabled: Boolean) {
        if (audioSessionId <= 0) return
        if (audioSessionId == boundAudioSessionId && equalizer != null) {
            applyVolumeBoost(volumeBoostEnabled)
            return
        }
        release()
        boundAudioSessionId = audioSessionId

        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val bandCount = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0).coerceIn(0, 32)
            if (bandCount <= 0) {
                runCatching { eq.release() }
                equalizer = null
                boundAudioSessionId = 0
                _state.value = EqualizerState(isAvailable = false)
            } else {
                val range: ShortArray? = runCatching { eq.bandLevelRange }.getOrNull()
                val minLevel = range?.getOrElse(0) { (-1500).toShort() } ?: (-1500).toShort()
                val maxLevel = range?.getOrElse(1) { 1500.toShort() } ?: 1500.toShort()
                val centerFreqs = (0 until bandCount).map { band ->
                    runCatching { eq.getCenterFreq(band.toShort()) / 1000 }.getOrDefault(0)
                }
                val presetCount = runCatching { eq.numberOfPresets.toInt() }.getOrDefault(0).coerceAtLeast(0)
                val presets = if (presetCount > 0) {
                    (0 until presetCount).map { idx ->
                        runCatching { eq.getPresetName(idx.toShort()) }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: "Preset ${idx + 1}"
                    }
                } else {
                    DEFAULT_PRESETS
                }
                val safePreset = savedPresetIndex.coerceIn(0, (presets.size - 1).coerceAtLeast(0))
                if (presetCount > 0) {
                    runCatching { eq.usePreset(safePreset.toShort()) }
                }
                val levels = (0 until bandCount).map { band ->
                    runCatching { eq.getBandLevel(band.toShort()) }.getOrDefault(0.toShort())
                }
                runCatching { eq.enabled = true }

                _state.value = EqualizerState(
                    isAvailable = true,
                    enabled = true,
                    presets = presets,
                    selectedPresetIndex = safePreset,
                    bandCount = bandCount,
                    bandMinLevelMb = minLevel,
                    bandMaxLevelMb = maxLevel,
                    bandCenterFreqHz = centerFreqs,
                    bandLevelsMb = levels
                )
            }
        } catch (_: Exception) {
            equalizer = null
            boundAudioSessionId = 0
            _state.value = EqualizerState(isAvailable = false)
        }

        try {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(if (volumeBoostEnabled) 750 else 0)
                enabled = volumeBoostEnabled
            }
        } catch (_: Exception) {
            loudnessEnhancer = null
        }
    }

    fun selectPreset(index: Int) {
        val eq = equalizer ?: return
        val current = _state.value
        if (!current.isAvailable || index !in current.presets.indices) return
        runCatching {
            if (eq.numberOfPresets > index) {
                eq.usePreset(index.toShort())
            }
            val levels = (0 until current.bandCount).map { b -> eq.getBandLevel(b.toShort()) }
            _state.value = current.copy(selectedPresetIndex = index, bandLevelsMb = levels)
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val eq = equalizer ?: return
        val current = _state.value
        if (!current.isAvailable || bandIndex !in 0 until current.bandCount) return
        val clamped = levelMb.coerceIn(current.bandMinLevelMb, current.bandMaxLevelMb)
        runCatching {
            eq.setBandLevel(bandIndex.toShort(), clamped)
            val updated = current.bandLevelsMb.toMutableList()
            updated[bandIndex] = clamped
            _state.value = current.copy(bandLevelsMb = updated)
        }
    }

    fun setEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = enabled
            _state.value = _state.value.copy(enabled = enabled)
        }
    }

    fun applyVolumeBoost(enabled: Boolean) {
        val enhancer = loudnessEnhancer ?: return
        runCatching {
            enhancer.setTargetGain(if (enabled) 750 else 0)
            enhancer.enabled = enabled
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        loudnessEnhancer = null
        boundAudioSessionId = 0
    }

    companion object {
        private val DEFAULT_PRESETS = listOf(
            "Flat", "Bass Boost", "Treble", "Voice", "Rock", "Pop", "Jazz", "Classical"
        )
    }
}
