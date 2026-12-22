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
 * Custom High-Resolution (16-bit / 24-bit / 32-bit Int / 32-bit Float PCM) DSP processor
 * attached directly to ExoPlayer's AudioSink.
 * Performs:
 * - Click-free DC-blocking subsonic filter (6 Hz high-pass) per channel
 * - Per-frame smoothed Pre-amp gain & gentle RMS loudness normalization (zero zipper noise)
 * - Smoothed Stereo channel balance & Mono downmix
 * - Musical soft-knee tanh limiter to prevent harsh digital clipping
 * - Permission-free real-time 16-band spectrum & true multi-channel peak dBFS telemetry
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

    // Smoothed block-to-block gains (eliminates zipper artifacts during fades/balance/sliders)
    private var prevMasterGain = 1f
    private var prevLeftBalGain = 1f
    private var prevRightBalGain = 1f
    private var hasInitializedGains = false

    // Per-channel DC-blocker filter states (supports up to 8 channels)
    private val maxSupportedChannels = 8
    private val dcPrevIn = FloatArray(maxSupportedChannels)
    private val dcPrevOut = FloatArray(maxSupportedChannels)
    private var dcCoeff = 0.996f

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
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT &&
            enc != C.ENCODING_PCM_24BIT &&
            enc != C.ENCODING_PCM_32BIT &&
            enc != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        dcCoeff = (1.0 - (2.0 * Math.PI * 6.0 / sr)).toFloat().coerceIn(0.95f, 0.9995f)
        for (i in targetFreqs.indices) {
            val omega = (2.0 * Math.PI * targetFreqs[i].coerceAtMost(sr * 0.45f) / sr)
            goertzelCoeffs[i] = (2.0 * cos(omega)).toFloat()
        }
        resetDspState()
        _telemetry.value = _telemetry.value.copy(
            sampleRateHz = inputAudioFormat.sampleRate,
            channelCount = inputAudioFormat.channelCount,
            isFloatPipeline = enc == C.ENCODING_PCM_FLOAT
        )
        return inputAudioFormat
    }

    override fun onFlush() {
        resetDspState()
    }

    override fun onReset() {
        resetDspState()
        hasInitializedGains = false
        _telemetry.value = AudioTelemetrySnapshot()
    }

    private fun resetDspState() {
        s1.fill(0f)
        s2.fill(0f)
        dcPrevIn.fill(0f)
        dcPrevOut.fill(0f)
        analysisSamples = 0
        peakLinear = 0f
        hasInitializedGains = false
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val encoding = inputAudioFormat.encoding
        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_FLOAT, C.ENCODING_PCM_32BIT -> 4
            C.ENCODING_PCM_24BIT -> 3
            else -> 2
        }
        val totalSamples = remaining / bytesPerSample
        val frameCount = totalSamples / channels
        if (frameCount <= 0) return

        val outputBuffer = replaceOutputBuffer(frameCount * channels * bytesPerSample)

        val preAmpLinear = 10f.pow(preAmpDb / 20f)
        val bal = balance.coerceIn(-1f, 1f)
        val targetLeftBalGain = if (bal > 0f) 1f - bal else 1f
        val targetRightBalGain = if (bal < 0f) 1f + bal else 1f

        // Compute gentle normalization gain based on tracked RMS (target -16 dBFS ~ 0.16 linear)
        val normGain = if (normalizeVolume && runningRms > 0.008f) {
            (0.16f / runningRms).coerceIn(0.45f, 2.2f)
        } else {
            1f
        }

        val targetMasterGain = preAmpLinear * normGain * fadeMultiplier.coerceIn(0f, 1f)
        if (!hasInitializedGains) {
            prevMasterGain = targetMasterGain
            prevLeftBalGain = targetLeftBalGain
            prevRightBalGain = targetRightBalGain
            hasInitializedGains = true
        }

        val startMaster = prevMasterGain
        val startLeft = prevLeftBalGain
        val startRight = prevRightBalGain
        val invFrames = 1f / frameCount.toFloat()

        val isStereo = channels == 2
        val doMono = monoAudio && isStereo

        var sumSquares = 0f

        for (frame in 0 until frameCount) {
            val t = (frame + 1) * invFrames
            val gMaster = startMaster + (targetMasterGain - startMaster) * t
            val gLeft = startLeft + (targetLeftBalGain - startLeft) * t
            val gRight = startRight + (targetRightBalGain - startRight) * t

            if (isStereo) {
                var l = dcBlock(0, readSample(inputBuffer, encoding))
                var r = dcBlock(1, readSample(inputBuffer, encoding))

                if (doMono) {
                    val m = 0.5f * (l + r)
                    l = m
                    r = m
                }

                l = softLimit(l * gMaster * gLeft)
                r = softLimit(r * gMaster * gRight)

                writeSample(outputBuffer, l, encoding)
                writeSample(outputBuffer, r, encoding)

                val chPeak = max(abs(l), abs(r))
                if (chPeak > peakLinear) peakLinear = chPeak

                val monoMix = 0.5f * (l + r)
                sumSquares += monoMix * monoMix
                feedAnalyzer(monoMix)
            } else {
                var monoSum = 0f
                for (ch in 0 until channels) {
                    val raw = readSample(inputBuffer, encoding)
                    val filtered = if (ch < maxSupportedChannels) dcBlock(ch, raw) else raw
                    val chGain = when (ch) {
                        0 -> gLeft
                        1 -> gRight
                        else -> 1f
                    }
                    val processed = softLimit(filtered * gMaster * chGain)
                    writeSample(outputBuffer, processed, encoding)
                    val ap = abs(processed)
                    if (ap > peakLinear) peakLinear = ap
                    monoSum += processed
                }
                val avg = monoSum / channels
                sumSquares += avg * avg
                feedAnalyzer(avg)
            }
        }

        prevMasterGain = targetMasterGain
        prevLeftBalGain = targetLeftBalGain
        prevRightBalGain = targetRightBalGain

        val blockRms = sqrt(sumSquares / frameCount)
        runningRms = runningRms * 0.96f + blockRms * 0.04f

        outputBuffer.flip()
    }

    private fun dcBlock(ch: Int, input: Float): Float {
        val out = input - dcPrevIn[ch] + dcCoeff * dcPrevOut[ch]
        dcPrevIn[ch] = input
        dcPrevOut[ch] = out
        return out
    }

    private fun readSample(buffer: ByteBuffer, encoding: Int): Float {
        return when (encoding) {
            C.ENCODING_PCM_FLOAT -> buffer.float
            C.ENCODING_PCM_32BIT -> (buffer.int.toDouble() / 2147483648.0).toFloat()
            C.ENCODING_PCM_24BIT -> {
                val b0 = buffer.get().toInt() and 0xFF
                val b1 = buffer.get().toInt() and 0xFF
                val b2 = buffer.get().toInt() // Preserve sign bit on MSB
                val signed24 = b0 or (b1 shl 8) or (b2 shl 16)
                signed24 / 8388608f
            }
            else -> buffer.short / 32768f
        }
    }

    private fun writeSample(buffer: ByteBuffer, sample: Float, encoding: Int) {
        val clamped = sample.coerceIn(-0.9999f, 0.9999f)
        when (encoding) {
            C.ENCODING_PCM_FLOAT -> buffer.putFloat(clamped)
            C.ENCODING_PCM_32BIT -> {
                val scaled = (clamped * 2147483647.0).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                buffer.putInt(scaled.toInt())
            }
            C.ENCODING_PCM_24BIT -> {
                val scaled = (clamped * 8388607f).toInt().coerceIn(-8388608, 8388607)
                buffer.put((scaled and 0xFF).toByte())
                buffer.put(((scaled ushr 8) and 0xFF).toByte())
                buffer.put(((scaled ushr 16) and 0xFF).toByte())
            }
            else -> {
                val scaled = (clamped * 32767f).toInt().coerceIn(-32768, 32767)
                buffer.putShort(scaled.toShort())
            }
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.88f) {
            x
        } else {
            val excess = ax - 0.88f
            val limited = 0.88f + 0.115f * tanh(excess / 0.115f)
            if (x >= 0f) limited else -limited
        }
    }

    private fun feedAnalyzer(sample: Float) {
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
