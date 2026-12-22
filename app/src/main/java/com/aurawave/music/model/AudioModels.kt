package com.aurawave.music.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val uri: Uri,
    val filePath: String,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 44100,
    val channelCount: Int = 2,
    val formatBadge: String = "AUDIO",
    val isLossless: Boolean = false
) {
    val sampleRateLabel: String
        get() = if (sampleRateHz % 1000 == 0) {
            "${sampleRateHz / 1000} kHz"
        } else {
            String.format(java.util.Locale.US, "%.1f kHz", sampleRateHz / 1000f)
        }
}

data class MusicFolder(
    val path: String,
    val name: String,
    val relativePath: String,
    val songs: List<Song>,
    val totalDurationMs: Long
)

data class ArtistGroup(
    val name: String,
    val songs: List<Song>,
    val albumCount: Int
)

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
    val createdAt: Long
)

enum class PlaybackMode(val label: String) {
    NORMAL("Normal"),
    SHUFFLE("Shuffle"),
    REPEAT_ALL("Repeat All"),
    REPEAT_ONE("Repeat One");

    fun next(): PlaybackMode = when (this) {
        NORMAL -> SHUFFLE
        SHUFFLE -> REPEAT_ALL
        REPEAT_ALL -> REPEAT_ONE
        REPEAT_ONE -> NORMAL
    }

    companion object {
        fun fromPlayerState(shuffleEnabled: Boolean, repeatMode: Int): PlaybackMode = when {
            repeatMode == 1 -> REPEAT_ONE
            shuffleEnabled -> SHUFFLE
            repeatMode == 2 -> REPEAT_ALL
            else -> NORMAL
        }
    }
}

enum class SortOption(val label: String) {
    TITLE("Title A-Z"),
    ARTIST("Artist"),
    DURATION("Duration"),
    DATE_ADDED("Recently Added"),
    SIZE("File Size")
}

enum class HomeCategoryFilter(val label: String) {
    ALL("All"),
    RECENTLY_ADDED("Recently Added"),
    HI_RES("Hi-Res"),
    FOLDERS("Folders"),
    FAVORITES("Favorites")
}

enum class LibrarySubTab(val label: String) {
    ALL("All"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    ARTISTS("Artists")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class PlayerBackgroundStyle(val label: String) {
    AMBIENT_GRADIENT("Album Tint"),
    MINIMAL_CLEAN("Clean Solid")
}

enum class ArtworkSizeOption(val label: String) {
    COMPACT("Compact"),
    LARGE("Large Poster")
}

enum class AnimationIntensity(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Smooth")
}

data class DynamicArtPalette(
    val primaryHex: Long = 0xFFFA234F,
    val glowTopHex: Long = 0xFF541831,
    val glowMidHex: Long = 0xFF220B17,
    val glowBottomHex: Long = 0xFF060609
)

enum class ReverbMode(val label: String, val presetValue: Short) {
    NONE("Off", 0),
    SMALL_ROOM("Small Room", 1),
    MEDIUM_ROOM("Medium Room", 2),
    LARGE_HALL("Large Hall", 5),
    PLATE("Studio Plate", 6)
}

data class EqualizerPreset(
    val id: String,
    val name: String,
    val bandLevelsMb: List<Int>,
    val isCustom: Boolean = false
)

data class EqualizerState(
    val enabled: Boolean = true,
    val bandCount: Int = 5,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val centerFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val activePresetId: String = "flat",
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbMode: ReverbMode = ReverbMode.NONE,
    val preAmpDb: Float = 0f,
    val balance: Float = 0f,
    val monoAudio: Boolean = false,
    val normalizeVolume: Boolean = false,
    val audiophileFloatMode: Boolean = true,
    val crossfadeEnabled: Boolean = false,
    val crossfadeSeconds: Int = 4,
    val gaplessPlayback: Boolean = true
)

data class SleepTimerState(
    val active: Boolean = false,
    val endOfTrackMode: Boolean = false,
    val remainingMs: Long = 0L,
    val fadeOutEnabled: Boolean = true
)

data class AudioTelemetrySnapshot(
    val sampleRateHz: Int = 44100,
    val channelCount: Int = 2,
    val isFloatPipeline: Boolean = true,
    val peakDb: Float = -60f,
    val spectrumBands: List<Float> = List(16) { 0f }
)

data class DolbyAtmosStatus(
    val isNativeDolbySupported: Boolean = false,
    val isSpatializerAvailable: Boolean = false,
    val isSpatializerEnabled: Boolean = false,
    val detectedOutputSummary: String = "Standard Stereo Output",
    val detailMessage: String = "Checking device audio capabilities..."
)

enum class AppTab(val label: String) {
    HOME("Home"),
    PLAYER("Player"),
    SEARCH("Search"),
    LIBRARY("Library")
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class Available(
        val latestVersion: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val fileName: String,
        val fileSizeBytes: Long
    ) : AppUpdateState
    data class Downloading(
        val latestVersion: String,
        val progressFraction: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class ReadyToInstall(
        val latestVersion: String,
        val apkFilePath: String
    ) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

object QueueOrderUtils {
    fun <T> moveItem(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return items
        }
        val copy = items.toMutableList()
        val moved = copy.removeAt(fromIndex)
        copy.add(toIndex, moved)
        return copy
    }

    fun nextTargetIndex(fromIndex: Int, currentPlayingIndex: Int, size: Int): Int {
        if (fromIndex !in 0 until size || currentPlayingIndex !in 0 until size) return fromIndex
        if (fromIndex == currentPlayingIndex) return fromIndex
        return if (fromIndex < currentPlayingIndex) {
            currentPlayingIndex
        } else {
            (currentPlayingIndex + 1).coerceIn(0, size - 1)
        }
    }
}
