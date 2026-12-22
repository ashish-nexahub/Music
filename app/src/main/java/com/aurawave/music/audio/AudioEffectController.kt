package com.aurawave.music.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.ReverbMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Manages hardware AudioEffects (Equalizer, BassBoost, Virtualizer, PresetReverb, LoudnessEnhancer)
 * bound to ExoPlayer's audioSessionId. All effect calls are defensively guarded so unsupported
 * OEM/emulator effects never crash playback.
 */
class AudioEffectController {

    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null

    private var latestState: EqualizerState = EqualizerState()

    val builtInPresets: List<EqualizerPreset> = listOf(
        EqualizerPreset("flat", "Flat (Reference)", listOf(0, 0, 0, 0, 0)),
        EqualizerPreset("bass_boost", "Deep Bass", listOf(750, 480, 50, -100, 150)),
        EqualizerPreset("vocal", "Vocal Clarity", listOf(-250, -50, 450, 550, 200)),
        EqualizerPreset("acoustic", "Acoustic Warm", listOf(350, 200, 100, 250, 350)),
        EqualizerPreset("rock", "Rock Punch", listOf(550, 250, -150, 300, 600)),
        EqualizerPreset("pop", "Modern Pop", listOf(-100, 300, 450, 200, -100)),
        EqualizerPreset("jazz", "Jazz Club", listOf(350, 150, -150, 250, 450)),
        EqualizerPreset("classical", "Orchestral", listOf(450, 250, -50, 200, 500)),
        EqualizerPreset("edm", "Electronic / EDM", listOf(800, 450, -200, 350, 700)),
        EqualizerPreset("late_night", "Late Night", listOf(250, 150, 250, 100, -250))
    )

    fun attachToSession(audioSessionId: Int, state: EqualizerState): EqualizerState {
        if (audioSessionId == 0) return state
        if (audioSessionId == currentSessionId && equalizer != null) {
            applyState(state)
            return latestState
        }

        release()
        currentSessionId = audioSessionId

        var resolvedState = state
        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val freqs = (0 until bands).map { idx ->
                (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20)
            }
            val adaptedLevels = if (state.bandLevelsMb.size == bands) {
                state.bandLevelsMb.map { it.coerceIn(minMb, maxMb) }
            } else {
                interpolateLevels(state.centerFreqsHz, state.bandLevelsMb, freqs, minMb, maxMb)
            }
            resolvedState = state.copy(
                bandCount = bands,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                centerFreqsHz = freqs,
                bandLevelsMb = adaptedLevels
            )
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Equalizer unavailable on this device: ${t.message}")
        }

        try {
            bassBoost = BassBoost(0, audioSessionId)
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "BassBoost unavailable: ${t.message}")
        }

        try {
            virtualizer = Virtualizer(0, audioSessionId)
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Virtualizer unavailable: ${t.message}")
        }

        try {
            presetReverb = PresetReverb(0, audioSessionId)
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "PresetReverb unavailable: ${t.message}")
        }

        try {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "LoudnessEnhancer unavailable: ${t.message}")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    false,
                    0,
                    false,
                    0,
                    false,
                    0,
                    true
                ).apply {
                    setLimiterAllChannelsTo(
                        DynamicsProcessing.Limiter(
                            true,
                            true,
                            0,
                            2f,
                            60f,
                            6f,
                            -0.8f,
                            0f
                        )
                    )
                }.build()
                dynamicsProcessing = DynamicsProcessing(0, audioSessionId, config)
            } catch (t: Throwable) {
                Log.w("AuraWaveEQ", "DynamicsProcessing mastering limiter unavailable: ${t.message}")
            }
        }

        applyState(resolvedState)
        return latestState
    }

    fun applyState(state: EqualizerState) {
        latestState = state
        val enabled = state.enabled

        try {
            equalizer?.let { eq ->
                eq.enabled = enabled
                val count = eq.numberOfBands.toInt()
                val minMb = state.minLevelMb
                val maxMb = state.maxLevelMb
                for (i in 0 until count) {
                    val lvl = state.bandLevelsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(i.toShort(), lvl)
                }
            }
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Error applying EQ bands: ${t.message}")
        }

        try {
            bassBoost?.let { bb ->
                val active = enabled && state.bassBoostStrength > 0
                bb.enabled = active
                if (active && bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Error applying BassBoost: ${t.message}")
        }

        try {
            virtualizer?.let { virt ->
                val active = enabled && state.virtualizerStrength > 0
                virt.enabled = active
                if (active && virt.strengthSupported) {
                    virt.setStrength(state.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Error applying Virtualizer: ${t.message}")
        }

        try {
            presetReverb?.let { rev ->
                val active = enabled && state.reverbMode != ReverbMode.NONE
                rev.enabled = active
                if (active) {
                    rev.preset = state.reverbMode.presetValue
                }
            }
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Error applying Reverb: ${t.message}")
        }

        try {
            loudnessEnhancer?.let { le ->
                val active = enabled && state.loudnessGainMb > 0
                le.enabled = active
                if (active) {
                    le.setTargetGain(state.loudnessGainMb.coerceIn(0, 2500))
                }
            }
        } catch (t: Throwable) {
            Log.w("AuraWaveEQ", "Error applying LoudnessEnhancer: ${t.message}")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                dynamicsProcessing?.enabled = enabled
            } catch (t: Throwable) {
                Log.w("AuraWaveEQ", "Error toggling DynamicsProcessing limiter: ${t.message}")
            }
        }
    }

    fun applyPresetToState(preset: EqualizerPreset, current: EqualizerState): EqualizerState {
        val refFreqs = listOf(60, 230, 910, 3600, 14000)
        val mapped = if (preset.bandLevelsMb.size == current.bandCount) {
            preset.bandLevelsMb.map { it.coerceIn(current.minLevelMb, current.maxLevelMb) }
        } else {
            interpolateLevels(
                refFreqs,
                preset.bandLevelsMb,
                current.centerFreqsHz,
                current.minLevelMb,
                current.maxLevelMb
            )
        }
        return current.copy(
            activePresetId = preset.id,
            bandLevelsMb = mapped,
            enabled = true
        )
    }

    fun release() {
        try { equalizer?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { virtualizer?.release() } catch (_: Throwable) {}
        try { presetReverb?.release() } catch (_: Throwable) {}
        try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try { dynamicsProcessing?.release() } catch (_: Throwable) {}
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        loudnessEnhancer = null
        dynamicsProcessing = null
        currentSessionId = 0
    }

    companion object {
        /**
         * Maps a 5-band reference curve onto any hardware band count using log-frequency interpolation.
         */
        fun interpolateLevels(
            sourceFreqsHz: List<Int>,
            sourceLevelsMb: List<Int>,
            targetFreqsHz: List<Int>,
            minMb: Int,
            maxMb: Int
        ): List<Int> {
            if (sourceFreqsHz.isEmpty() || sourceLevelsMb.isEmpty()) {
                return List(targetFreqsHz.size) { 0 }
            }
            return targetFreqsHz.map { targetHz ->
                if (targetHz <= sourceFreqsHz.first()) {
                    sourceLevelsMb.first().coerceIn(minMb, maxMb)
                } else if (targetHz >= sourceFreqsHz.last()) {
                    sourceLevelsMb.last().coerceIn(minMb, maxMb)
                } else {
                    var idx = 0
                    while (idx < sourceFreqsHz.lastIndex && sourceFreqsHz[idx + 1] < targetHz) {
                        idx++
                    }
                    val f0 = sourceFreqsHz[idx].toFloat()
                    val f1 = sourceFreqsHz[idx + 1].toFloat()
                    val l0 = sourceLevelsMb.getOrElse(idx) { 0 }.toFloat()
                    val l1 = sourceLevelsMb.getOrElse(idx + 1) { 0 }.toFloat()
                    val t = if (abs(f1 - f0) < 1f) 0f else ((targetHz - f0) / (f1 - f0)).coerceIn(0f, 1f)
                    (l0 + t * (l1 - l0)).roundToInt().coerceIn(minMb, maxMb)
                }
            }
        }
    }
}
