package com.aurawave.music

import com.aurawave.music.audio.AudioEffectController
import com.aurawave.music.audio.CrossfadeMath
import com.aurawave.music.data.GitHubUpdateChecker
import com.aurawave.music.data.MusicRepository
import com.aurawave.music.model.PlaybackMode
import com.aurawave.music.model.QueueOrderUtils
import com.aurawave.music.ui.theme.AlbumArtColorExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class AudioCoreUnitTest {

    @Test
    fun playbackMode_cyclesNormalShuffleRepeatAllRepeatOne() {
        var mode = PlaybackMode.NORMAL
        mode = mode.next()
        assertEquals(PlaybackMode.SHUFFLE, mode)
        mode = mode.next()
        assertEquals(PlaybackMode.REPEAT_ALL, mode)
        mode = mode.next()
        assertEquals(PlaybackMode.REPEAT_ONE, mode)
        mode = mode.next()
        assertEquals(PlaybackMode.NORMAL, mode)

        assertEquals(PlaybackMode.NORMAL, PlaybackMode.fromPlayerState(shuffleEnabled = false, repeatMode = 0))
        assertEquals(PlaybackMode.SHUFFLE, PlaybackMode.fromPlayerState(shuffleEnabled = true, repeatMode = 0))
        assertEquals(PlaybackMode.REPEAT_ALL, PlaybackMode.fromPlayerState(shuffleEnabled = false, repeatMode = 2))
        assertEquals(PlaybackMode.REPEAT_ONE, PlaybackMode.fromPlayerState(shuffleEnabled = false, repeatMode = 1))
    }

    @Test
    fun queueOrderUtils_reordersAndTargetsNextCorrectly() {
        val items = listOf("A", "B", "C", "D")
        assertEquals(listOf("A", "C", "D", "B"), QueueOrderUtils.moveItem(items, 1, 3))
        assertEquals(listOf("D", "A", "B", "C"), QueueOrderUtils.moveItem(items, 3, 0))
        assertEquals(items, QueueOrderUtils.moveItem(items, 2, 2))
        assertEquals(items, QueueOrderUtils.moveItem(items, -1, 2))

        // Playing index 1 ("B"): dragging "D" (index 3) to play next places it at index 2
        assertEquals(2, QueueOrderUtils.nextTargetIndex(fromIndex = 3, currentPlayingIndex = 1, size = 4))
        // Playing index 2 ("C"): dragging "A" (index 0) to play next moves it to index 2 (after C shifts to 1)
        assertEquals(2, QueueOrderUtils.nextTargetIndex(fromIndex = 0, currentPlayingIndex = 2, size = 4))
    }

    @Test
    fun eqInterpolation_mapsAcrossBandCountsAndClamps() {
        val srcFreqs = listOf(60, 230, 910, 3600, 14000)
        val srcLevels = listOf(800, 400, 0, 400, 800)
        val targetFreqs = listOf(60, 145, 230, 910, 2000, 3600, 14000)

        val mapped = AudioEffectController.interpolateLevels(
            sourceFreqsHz = srcFreqs,
            sourceLevelsMb = srcLevels,
            targetFreqsHz = targetFreqs,
            minMb = -1500,
            maxMb = 1500
        )

        assertEquals(7, mapped.size)
        assertEquals(800, mapped[0])
        assertEquals(600, mapped[1])
        assertEquals(400, mapped[2])
        assertEquals(0, mapped[3])
        assertEquals(800, mapped[6])
    }

    @Test
    fun formatClassifier_handlesWideFormats() {
        val (flacBadge, flacLossless) = MusicRepository.classifyFormat("flac", "audio/flac")
        assertEquals("FLAC", flacBadge)
        assertTrue(flacLossless)

        val (wavBadge, wavLossless) = MusicRepository.classifyFormat("wav", "audio/wav")
        assertEquals("WAV", wavBadge)
        assertTrue(wavLossless)

        val (mp3Badge, mp3Lossless) = MusicRepository.classifyFormat("mp3", "audio/mpeg")
        assertEquals("MP3", mp3Badge)
        assertFalse(mp3Lossless)

        val (aacBadge, aacLossless) = MusicRepository.classifyFormat("m4a", "audio/mp4")
        assertEquals("AAC", aacBadge)
        assertFalse(aacLossless)

        val (oggBadge, oggLossless) = MusicRepository.classifyFormat("ogg", "audio/ogg")
        assertEquals("OGG", oggBadge)
        assertFalse(oggLossless)

        val (opusBadge, opusLossless) = MusicRepository.classifyFormat("opus", "audio/opus")
        assertEquals("OPUS", opusBadge)
        assertFalse(opusLossless)

        assertEquals(320, MusicRepository.estimateBitrate(4_000_000L, 100_000L))
    }

    @Test
    fun crossfadeMath_clampsShortTracksAndMaintainsEqualPower() {
        // Very short track (<4s) disables crossfade
        assertEquals(0L, CrossfadeMath.effectiveDurationMs(6, 3_200L))
        // 10s track with 8s requested clamps to 35% (3500ms)
        assertEquals(3_500L, CrossfadeMath.effectiveDurationMs(8, 10_000L))
        // Long track uses full requested duration
        assertEquals(6_000L, CrossfadeMath.effectiveDurationMs(6, 180_000L))
        // Disabled crossfade returns 0
        assertEquals(0L, CrossfadeMath.effectiveDurationMs(0, 180_000L))

        val (outStart, inStart) = CrossfadeMath.equalPowerVolumes(0f)
        assertEquals(1f, outStart, 0.001f)
        assertEquals(0f, inStart, 0.001f)

        val (outMid, inMid) = CrossfadeMath.equalPowerVolumes(0.5f)
        assertEquals(sqrt(0.5f), outMid, 0.001f)
        assertEquals(sqrt(0.5f), inMid, 0.001f)

        val (outEnd, inEnd) = CrossfadeMath.equalPowerVolumes(1f)
        assertEquals(0f, outEnd, 0.001f)
        assertEquals(1f, inEnd, 0.001f)
    }

    @Test
    fun updateSemver_comparesVersionsAccurately() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.0", "1.9.5"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("0.9.9", "1.0.0"))
        assertEquals(listOf(1, 2, 3), GitHubUpdateChecker.parseSemVerParts("v1.2.3-beta"))
    }

    @Test
    fun albumArtPalette_generatesDiverseSeedPalettes() {
        val palettes = (0..3).map { AlbumArtColorExtractor.fallbackForSeed(it) }
        assertEquals(4, palettes.map { it.primaryHex }.toSet().size)
        assertTrue(palettes.all { it.primaryHex != it.glowTopHex })
    }
}
