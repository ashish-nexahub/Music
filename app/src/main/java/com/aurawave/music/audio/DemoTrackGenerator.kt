package com.aurawave.music.audio

import android.content.Context
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates clean, musical 44.1 kHz 16-bit stereo WAV demo tracks
 * inside app-private storage so users can test Hi-Res WAV playback, folder browsing,
 * and EQ presets even on a device with no local MP3s.
 */
object DemoTrackGenerator {

    fun getDemoFolder(context: Context): File =
        File(context.filesDir, "sample_music/AuraWave Studio Demos")

    fun hasDemoTracks(context: Context): Boolean {
        val dir = getDemoFolder(context)
        return dir.exists() && (dir.listFiles { f -> f.extension.equals("wav", true) }?.isNotEmpty() == true)
    }

    fun generateDemoTracks(context: Context): Int {
        val dir = getDemoFolder(context)
        if (!dir.exists()) dir.mkdirs()

        val specs = listOf(
            DemoSpec(
                fileName = "01 - Midnight Horizon (Warm Pad).wav",
                durationSec = 24,
                mode = DemoMode.WARM_PAD
            ),
            DemoSpec(
                fileName = "02 - Crystal Rain (Pentatonic Arpeggio).wav",
                durationSec = 24,
                mode = DemoMode.CRYSTAL_ARPEGGIO
            ),
            DemoSpec(
                fileName = "03 - Deep Sub Pulse (Bass Test).wav",
                durationSec = 20,
                mode = DemoMode.SUB_PULSE
            )
        )

        var count = 0
        for (spec in specs) {
            val wavFile = File(dir, spec.fileName)
            writeSynthWav(wavFile, spec.durationSec, spec.mode)
            count++
        }
        return count
    }

    private enum class DemoMode { WARM_PAD, CRYSTAL_ARPEGGIO, SUB_PULSE }

    private data class DemoSpec(
        val fileName: String,
        val durationSec: Int,
        val mode: DemoMode
    )

    private fun writeSynthWav(file: File, durationSec: Int, mode: DemoMode) {
        val sampleRate = 44100
        val channels = 2
        val bitsPerSample = 16
        val totalFrames = sampleRate * durationSec
        val dataSize = totalFrames * channels * (bitsPerSample / 8)

        BufferedOutputStream(FileOutputStream(file), 65536).use { out ->
            // RIFF/WAVE header (44 bytes)
            out.write("RIFF".toByteArray())
            out.writeIntLE(36 + dataSize)
            out.write("WAVE".toByteArray())
            out.write("fmt ".toByteArray())
            out.writeIntLE(16) // PCM chunk size
            out.writeShortLE(1) // AudioFormat = PCM
            out.writeShortLE(channels)
            out.writeIntLE(sampleRate)
            out.writeIntLE(sampleRate * channels * bitsPerSample / 8)
            out.writeShortLE(channels * bitsPerSample / 8)
            out.writeShortLE(bitsPerSample)
            out.write("data".toByteArray())
            out.writeIntLE(dataSize)

            val padChords = arrayOf(
                doubleArrayOf(220.0, 277.18, 329.63, 440.0), // A major
                doubleArrayOf(196.0, 246.94, 293.66, 392.0), // G major
                doubleArrayOf(174.61, 220.0, 261.63, 349.23), // F major
                doubleArrayOf(164.81, 196.0, 246.94, 329.63)  // E minor
            )
            val arpNotes = doubleArrayOf(
                261.63, 329.63, 392.00, 523.25, 659.25, 523.25, 392.00, 329.63,
                293.66, 349.23, 440.00, 587.33, 698.46, 587.33, 440.00, 349.23
            )

            val chunkBuf = ByteArray(4096)
            var bufPos = 0

            for (frame in 0 until totalFrames) {
                val t = frame.toDouble() / sampleRate
                // Smooth fade-in and fade-out at track edges
                val edgeEnv = when {
                    t < 0.8 -> t / 0.8
                    t > durationSec - 1.0 -> (durationSec - t).coerceAtLeast(0.0)
                    else -> 1.0
                }

                var left = 0.0
                var right = 0.0

                when (mode) {
                    DemoMode.WARM_PAD -> {
                        val chordIdx = ((t / 6.0).toInt()) % padChords.size
                        val chord = padChords[chordIdx]
                        val lfo = 0.7 + 0.3 * sin(2.0 * PI * 0.25 * t)
                        for ((i, f) in chord.withIndex()) {
                            val detune = 1.0 + (i - 1.5) * 0.0015
                            val sL = sin(2.0 * PI * f * t) + 0.25 * sin(2.0 * PI * f * 2.0 * t)
                            val sR = sin(2.0 * PI * f * detune * t) + 0.25 * sin(2.0 * PI * f * detune * 2.0 * t)
                            left += sL * 0.14
                            right += sR * 0.14
                        }
                        left *= lfo
                        right *= lfo
                    }

                    DemoMode.CRYSTAL_ARPEGGIO -> {
                        val stepDur = 0.375
                        val step = (t / stepDur).toInt()
                        val localT = t - step * stepDur
                        val freq = arpNotes[step % arpNotes.size]
                        val env = exp(-localT * 5.2) * (1.0 - exp(-localT * 90.0))
                        val tone = sin(2.0 * PI * freq * t) +
                            0.35 * sin(2.0 * PI * freq * 2.0 * t) * exp(-localT * 8.0) +
                            0.12 * sin(2.0 * PI * freq * 3.0 * t) * exp(-localT * 12.0)
                        val pan = 0.5 + 0.35 * sin(step * 0.9)
                        left = tone * env * (1.0 - pan) * 0.72 + 0.12 * sin(2.0 * PI * 130.81 * t)
                        right = tone * env * pan * 0.72 + 0.12 * sin(2.0 * PI * 130.81 * t)
                    }

                    DemoMode.SUB_PULSE -> {
                        val beatDur = 0.5
                        val beatIdx = (t / beatDur).toInt()
                        val localT = t - beatIdx * beatDur
                        val bassFreq = if ((beatIdx / 4) % 2 == 0) 55.0 else 65.41
                        val kickEnv = exp(-localT * 6.0) * (1.0 - exp(-localT * 120.0))
                        val sub = sin(2.0 * PI * bassFreq * t) + 0.35 * sin(2.0 * PI * bassFreq * 2.0 * t)
                        val shimmer = 0.14 * sin(2.0 * PI * (bassFreq * 6.0) * t) * exp(-localT * 10.0)
                        val pulse = sub * kickEnv * 0.58 + shimmer
                        left = pulse + 0.08 * sin(2.0 * PI * 220.0 * t)
                        right = pulse + 0.08 * sin(2.0 * PI * 221.2 * t)
                    }
                }

                val lSample = (left * edgeEnv * 28000.0).toInt().coerceIn(-32767, 32767)
                val rSample = (right * edgeEnv * 28000.0).toInt().coerceIn(-32767, 32767)

                chunkBuf[bufPos++] = (lSample and 0xFF).toByte()
                chunkBuf[bufPos++] = ((lSample shr 8) and 0xFF).toByte()
                chunkBuf[bufPos++] = (rSample and 0xFF).toByte()
                chunkBuf[bufPos++] = ((rSample shr 8) and 0xFF).toByte()

                if (bufPos >= chunkBuf.size) {
                    out.write(chunkBuf, 0, bufPos)
                    bufPos = 0
                }
            }
            if (bufPos > 0) {
                out.write(chunkBuf, 0, bufPos)
            }
        }
    }

    private fun BufferedOutputStream.writeIntLE(v: Int) {
        write(v and 0xFF)
        write((v shr 8) and 0xFF)
        write((v shr 16) and 0xFF)
        write((v shr 24) and 0xFF)
    }

    private fun BufferedOutputStream.writeShortLE(v: Int) {
        write(v and 0xFF)
        write((v shr 8) and 0xFF)
    }
}
