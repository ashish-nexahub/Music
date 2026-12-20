package com.aurawave.music.audio

import com.aurawave.music.model.AudioTelemetrySnapshot
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-scoped holder sharing the dual DSP processors (for glitch-free simultaneous crossfade),
 * hardware AudioEffect controller, EqualizerState, and external-playback track metadata.
 */
object AudioEngineHolder {
    val processorA = AudiophileAudioProcessor()
    val processorB = AudiophileAudioProcessor()
    val effectController = AudioEffectController()

    private val _equalizerState = MutableStateFlow(EqualizerState())
    val equalizerState: StateFlow<EqualizerState> = _equalizerState.asStateFlow()

    private val _externalTrack = MutableStateFlow<Song?>(null)
    val externalTrack: StateFlow<Song?> = _externalTrack.asStateFlow()

    private val _externalQueue = MutableStateFlow<List<Song>>(emptyList())
    val externalQueue: StateFlow<List<Song>> = _externalQueue.asStateFlow()

    private val _appVolume = MutableStateFlow(1f)
    val appVolume: StateFlow<Float> = _appVolume.asStateFlow()

    // Exposes telemetry from whichever processor is currently the primary active player
    @Volatile
    var activeIsPlayerA: Boolean = true

    val telemetry: StateFlow<AudioTelemetrySnapshot>
        get() = if (activeIsPlayerA) processorA.telemetry else processorB.telemetry

    @Volatile
    private var currentAudioSessionId: Int = 0

    fun setSleepFadeMultiplier(multiplier: Float) {
        processorA.fadeMultiplier = multiplier
        processorB.fadeMultiplier = multiplier
    }

    fun onAudioSessionIdChanged(sessionId: Int) {
        if (sessionId == 0) return
        currentAudioSessionId = sessionId
        val updated = effectController.attachToSession(sessionId, _equalizerState.value)
        _equalizerState.value = updated
        syncProcessorParams(updated)
    }

    fun updateEqualizerState(newState: EqualizerState) {
        _equalizerState.value = newState
        if (currentAudioSessionId != 0) {
            effectController.applyState(newState)
        }
        syncProcessorParams(newState)
    }

    fun setExternalTrack(song: Song?) {
        _externalTrack.value = song
        _externalQueue.value = if (song != null) listOf(song) else emptyList()
    }

    fun setExternalQueue(songs: List<Song>) {
        _externalQueue.value = songs
        _externalTrack.value = songs.firstOrNull()
    }

    fun setAppVolume(volume: Float) {
        _appVolume.value = volume.coerceIn(0f, 1f)
    }

    private fun syncProcessorParams(state: EqualizerState) {
        val preAmp = if (state.enabled) state.preAmpDb else 0f
        val bal = if (state.enabled) state.balance else 0f
        val mono = state.enabled && state.monoAudio
        val norm = state.normalizeVolume
        for (p in arrayOf(processorA, processorB)) {
            p.preAmpDb = preAmp
            p.balance = bal
            p.monoAudio = mono
            p.normalizeVolume = norm
        }
    }

    fun releaseEffects() {
        effectController.release()
        currentAudioSessionId = 0
    }
}
