package com.aurawave.music.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure equal-power crossfade math and short-track safety clamping.
 */
object CrossfadeMath {

    private const val MIN_TRACK_FOR_CROSSFADE_MS = 4_000L

    /**
     * Computes effective crossfade duration in ms for a track of [trackDurationMs].
     * Prevents crossfade from exceeding 35% of a short track and disables it below 4s.
     */
    fun effectiveDurationMs(requestedSeconds: Int, trackDurationMs: Long): Long {
        if (requestedSeconds <= 0 || trackDurationMs < MIN_TRACK_FOR_CROSSFADE_MS) return 0L
        val requestedMs = requestedSeconds.coerceIn(1, 12) * 1000L
        val maxAllowedMs = (trackDurationMs * 0.35).toLong()
        return min(requestedMs, maxAllowedMs).coerceAtLeast(0L)
    }

    /**
     * Returns equal-power (outgoingVolume, incomingVolume) pair for normalized progress [t] in 0f..1f.
     * Equal-power cos/sin keeps perceived loudness steady across the transition without a mid-fade dip.
     */
    fun equalPowerVolumes(t: Float): Pair<Float, Float> {
        val clamped = t.coerceIn(0f, 1f)
        val angle = clamped * (PI / 2.0)
        val outgoing = cos(angle).toFloat().coerceIn(0f, 1f)
        val incoming = sin(angle).toFloat().coerceIn(0f, 1f)
        return outgoing to incoming
    }
}
