package com.aurawave.music.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.aurawave.music.model.AudioTelemetrySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Custom 32-bit Float / 16-bit PCM DSP processor attached directly to ExoPlayer's AudioSink.
 * Performs:
 * - Pre-amp gain & optional gentle RMS loudness normalization
 * - Stereo channel balance & Mono downmix
 * - Soft-knee tanh limiter to prevent harsh digital clipping
 * - Permission-free real-time 16-band spectrum & peak dBFS telemetry
 */
@OptIn(UnstableApi::class)
class AudiophileAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var preAmpDb: Float = 0f

    @Volatile
    var balance: Float = 0f // -1.0 (left) .. 1.0 (right)

    @Volatile
    var monoAudio: Boolean = false

    @Volatile
    var normalizeVolume: Boolean = false

    @Volatile
    var fadeMultiplier: Float = 1f // Used for sleep-timer fade-out / crossfade

    private val _telemetry = MutableStateFlow(AudioTelemetrySnapshot())
    val telemetry: StateFlow<AudioTelemetrySnapshot> = _telemetry.asStateFlow()

    // Normalization envelope follower (slow RMS tracker)
    private var runningRms = 0.12f

    // 16 logarithmically-spaced Goertzel target frequencies (Hz)
    private val targetFreqs = floatArrayOf(
        45f, 70f, 110f, 165f, 240f, 350f, 520f, 760f,
        1100f, 1600f, 2400f, 3500f, 5200f, 7600f, 11000f, 15500f
    )
    private val goertzelCoeffs = FloatArray(16)
    private val s1 = FloatArray(16)
    private val s2 = FloatArray(16)
    private val bandLevels = FloatArray(16)
    private var analysisSamples = 0
    private var peakLinear = 0f
    private var lastEmitMs = 0L

    private val analysisWindow = 512

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        for (i in targetFreqs.indices) {
            val omega = (2.0 * Math.PI * targetFreqs[i].coerceAtMost(sr * 0.45f) / sr)
            goertzelCoeffs[i] = (2.0 * cos(omega)).toFloat()
        }
        resetAnalysisState()
        _telemetry.value = _telemetry.value.copy(
            sampleRateHz = inputAudioFormat.sampleRate,
            channelCount = inputAudioFormat.channelCount,
            isFloatPipeline = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        )
        return inputAudioFormat
    }

    override fun onFlush() {
        resetAnalysisState()
    }

    override fun onReset() {
        resetAnalysisState()
        _telemetry.value = AudioTelemetrySnapshot()
    }

    private fun resetAnalysisState() {
        s1.fill(0f)
        s2.fill(0f)
        analysisSamples = 0
        peakLinear = 0f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val totalSamples = remaining / bytesPerSample
        val frameCount = totalSamples / channels

        val outputBuffer = replaceOutputBuffer(remaining)

        val preAmpLinear = 10f.pow(preAmpDb / 20f)
        val bal = balance.coerceIn(-1f, 1f)
        val leftBalGain = if (bal > 0f) 1f - bal else 1f
        val rightBalGain = if (bal < 0f) 1f + bal else 1f

        // Compute gentle normalization gain based on tracked RMS (target -16 dBFS ~ 0.16 linear)
        val normGain = if (normalizeVolume && runningRms > 0.008f) {
            (0.16f / runningRms).coerceIn(0.45f, 2.2f)
        } else {
            1f
        }

        val masterGain = preAmpLinear * normGain * fadeMultiplier.coerceIn(0f, 1f)
        val isStereo = channels == 2
        val doMono = monoAudio && isStereo

        var sumSquares = 0f

        for (frame in 0 until frameCount) {
            if (isStereo) {
                var l = readSample(inputBuffer, isFloat)
                var r = readSample(inputBuffer, isFloat)

                if (doMono) {
                    val m = 0.5f * (l + r)
                    l = m
                    r = m
                }

                l = softLimit(l * masterGain * leftBalGain)
                r = softLimit(r * masterGain * rightBalGain)

                writeSample(outputBuffer, l, isFloat)
                writeSample(outputBuffer, r, isFloat)

                val monoMix = 0.5f * (l + r)
                sumSquares += monoMix * monoMix
                feedAnalyzer(monoMix)
            } else {
                var monoSum = 0f
                for (ch in 0 until channels) {
                    var s = readSample(inputBuffer, isFloat)
                    val chGain = when (ch) {
                        0 -> leftBalGain
                        1 -> rightBalGain
                        else -> 1f
                    }
                    s = softLimit(s * masterGain * chGain)
                    writeSample(outputBuffer, s, isFloat)
                    monoSum += s
                }
                val avg = monoSum / channels
                sumSquares += avg * avg
                feedAnalyzer(avg)
            }
        }

        if (frameCount > 0) {
            val blockRms = sqrt(sumSquares / frameCount)
            runningRms = runningRms * 0.96f + blockRms * 0.04f
        }

        outputBuffer.flip()
    }

    private fun readSample(buffer: ByteBuffer, isFloat: Boolean): Float {
        return if (isFloat) {
            buffer.float
        } else {
            buffer.short / 32768f
        }
    }

    private fun writeSample(buffer: ByteBuffer, sample: Float, isFloat: Boolean) {
        if (isFloat) {
            buffer.putFloat(sample.coerceIn(-1f, 1f))
        } else {
            val scaled = (sample * 32767f).toInt().coerceIn(-32768, 32767)
            buffer.putShort(scaled.toShort())
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.90f) {
            x
        } else {
            val excess = ax - 0.90f
            val limited = 0.90f + 0.10f * tanh(excess / 0.10f)
            if (x >= 0f) limited else -limited
        }
    }

    private fun feedAnalyzer(sample: Float) {
        val absSample = abs(sample)
        if (absSample > peakLinear) peakLinear = absSample

        for (i in 0 until 16) {
            val s0 = sample + goertzelCoeffs[i] * s1[i] - s2[i]
            s2[i] = s1[i]
            s1[i] = s0
        }
        analysisSamples++

        if (analysisSamples >= analysisWindow) {
            val now = System.currentTimeMillis()
            val invN = 2f / analysisWindow
            for (i in 0 until 16) {
                val power = s1[i] * s1[i] + s2[i] * s2[i] - goertzelCoeffs[i] * s1[i] * s2[i]
                val mag = sqrt(max(0f, power)) * invN
                // Logarithmic compression to 0..1 visual energy
                val db = 20f * log10(max(mag, 1e-4f))
                val norm = ((db + 54f) / 54f).coerceIn(0f, 1f)
                // Smooth rise/decay
                bandLevels[i] = if (norm > bandLevels[i]) {
                    bandLevels[i] * 0.35f + norm * 0.65f
                } else {
                    bandLevels[i] * 0.78f + norm * 0.22f
                }
                s1[i] = 0f
                s2[i] = 0f
            }

            if (now - lastEmitMs >= 33L) {
                lastEmitMs = now
                val peakDb = if (peakLinear > 1e-5f) (20f * log10(peakLinear)).coerceIn(-60f, 0f) else -60f
                _telemetry.value = AudioTelemetrySnapshot(
                    sampleRateHz = inputAudioFormat.sampleRate,
                    channelCount = inputAudioFormat.channelCount,
                    isFloatPipeline = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT,
                    peakDb = peakDb,
                    spectrumBands = bandLevels.toList()
                )
            }
            analysisSamples = 0
            peakLinear = 0f
        }
    }
}
