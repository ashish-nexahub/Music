package com.aurawave.music.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.aurawave.music.MainActivity
import com.aurawave.music.R
import com.aurawave.music.data.MusicRepository
import com.aurawave.music.model.Song
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var mediaSession: MediaSession? = null
    private lateinit var playerA: ExoPlayer
    private lateinit var playerB: ExoPlayer
    private lateinit var activePlayer: ExoPlayer
    private lateinit var standbyPlayer: ExoPlayer

    private val musicAudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    // Crossfade coordinator state
    private var preparedNextIndex: Int = C.INDEX_UNSET
    private var crossfadeActive: Boolean = false
    private var crossfadeStartMs: Long = 0L
    private var crossfadeDurationMs: Long = 0L

    private val crossfadeMonitorRunnable = object : Runnable {
        override fun run() {
            tickCrossfade()
            val delay = if (crossfadeActive) 30L else 200L
            mainHandler.postDelayed(this, delay)
        }
    }

    override fun onCreate() {
        super.onCreate()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_music_notification)
                }
        )

        playerA = buildExoPlayer(AudioEngineHolder.processorA, handleFocus = true)
        playerB = buildExoPlayer(AudioEngineHolder.processorB, handleFocus = false)
        activePlayer = playerA
        standbyPlayer = playerB
        activePlayer.volume = AudioEngineHolder.appVolume.value
        AudioEngineHolder.activeIsPlayerA = true

        attachActiveListeners(activePlayer)

        serviceScope.launch {
            AudioEngineHolder.appVolume.collect { vol ->
                if (!crossfadeActive) {
                    activePlayer.volume = vol.coerceIn(0f, 1f)
                }
            }
        }

        if (activePlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET && activePlayer.audioSessionId != 0) {
            AudioEngineHolder.onAudioSessionIdChanged(activePlayer.audioSessionId)
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val shuffleCommand = SessionCommand(COMMAND_TOGGLE_SHUFFLE, Bundle.EMPTY)
        val closeCommand = SessionCommand(COMMAND_CLOSE_PLAYBACK, Bundle.EMPTY)

        mediaSession = MediaSession.Builder(this, activePlayer)
            .setSessionActivity(sessionActivityIntent)
            .setCustomLayout(buildNotificationCustomLayout(activePlayer.shuffleModeEnabled))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(shuffleCommand)
                        .add(closeCommand)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(sessionCommands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        COMMAND_TOGGLE_SHUFFLE -> {
                            val nextShuffle = !activePlayer.shuffleModeEnabled
                            activePlayer.shuffleModeEnabled = nextShuffle
                            mediaSession?.setCustomLayout(buildNotificationCustomLayout(nextShuffle))
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                        COMMAND_CLOSE_PLAYBACK -> {
                            stopPlaybackAndClose()
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                    }
                    return super.onCustomCommand(session, controller, customCommand, args)
                }
            })
            .build()

        mainHandler.post(crossfadeMonitorRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PLAY_EXTERNAL) {
            ensureForegroundBootNotification()
            val mimeType = intent.getStringExtra(EXTRA_MIME_TYPE) ?: intent.type
            val uris: List<Uri> = buildList {
                val extraList: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(EXTRA_EXTERNAL_URIS, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(EXTRA_EXTERNAL_URIS)
                }
                if (extraList != null) {
                    addAll(extraList)
                } else {
                    intent.data?.let { add(it) }
                }
            }
            if (uris.isNotEmpty()) {
                playExternalUris(uris, mimeType)
            } else {
                stopForegroundIfIdle()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureForegroundBootNotification() {
        val channelId = DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        "Music Playback",
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_music_notification)
            .setContentTitle("Music")
            .setContentText("Preparing external audio...")
            .setSilent(true)
            .setOngoing(true)
            .build()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else 0
        ServiceCompat.startForeground(
            this,
            DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
            notification,
            fgsType
        )
    }

    private fun stopForegroundIfIdle() {
        if (!activePlayer.isPlaying && activePlayer.mediaItemCount == 0) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun buildExoPlayer(processor: AudiophileAudioProcessor, handleFocus: Boolean): ExoPlayer {
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(AudioEngineHolder.equalizerState.value.audiophileFloatMode)
                    .setEnableAudioTrackPlaybackParams(true)
                    .setAudioProcessors(arrayOf(processor))
                    .build()
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)

        return ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this, extractorsFactory))
            .setAudioAttributes(musicAudioAttributes, handleFocus)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                pauseAtEndOfMediaItems = false
            }
    }

    private val activePlayerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (activePlayer.audioSessionId == audioSessionId) {
                AudioEngineHolder.onAudioSessionIdChanged(audioSessionId)
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                reason == Player.DISCONTINUITY_REASON_REMOVE
            ) {
                cancelCrossfade()
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady) {
                cancelCrossfade()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem != null) {
                enrichActiveItemNotificationArtwork()
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            mediaSession?.setCustomLayout(buildNotificationCustomLayout(shuffleModeEnabled))
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                cancelCrossfade()
                enrichActiveItemNotificationArtwork()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            cancelCrossfade()
            Toast.makeText(
                this@PlaybackService,
                "Unable to play audio file",
                Toast.LENGTH_SHORT
            ).show()
            if (activePlayer.hasNextMediaItem()) {
                activePlayer.seekToNextMediaItem()
                activePlayer.prepare()
                activePlayer.play()
            } else {
                activePlayer.stop()
                activePlayer.clearMediaItems()
                AudioEngineHolder.setExternalQueue(emptyList())
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
    }

    private fun attachActiveListeners(player: ExoPlayer) {
        playerA.removeListener(activePlayerListener)
        playerB.removeListener(activePlayerListener)
        player.addListener(activePlayerListener)
    }

    private fun tickCrossfade() {
        val eq = AudioEngineHolder.equalizerState.value
        val cfEnabled = eq.crossfadeEnabled && eq.crossfadeSeconds > 0
        if (!cfEnabled || !activePlayer.isPlaying || activePlayer.repeatMode == Player.REPEAT_MODE_ONE) {
            if (crossfadeActive || preparedNextIndex != C.INDEX_UNSET) {
                cancelCrossfade()
            }
            return
        }

        val duration = activePlayer.duration
        val position = activePlayer.currentPosition
        if (duration <= 0L || duration == C.TIME_UNSET) return

        val effectiveFadeMs = CrossfadeMath.effectiveDurationMs(eq.crossfadeSeconds, duration)
        if (effectiveFadeMs <= 0L) return

        val nextIdx = activePlayer.nextMediaItemIndex
        if (nextIdx == C.INDEX_UNSET || nextIdx >= activePlayer.mediaItemCount) {
            return
        }

        val remaining = (duration - position).coerceAtLeast(0L)

        // Pre-warm standby player ~1000ms before crossfade window starts
        if (!crossfadeActive && remaining <= effectiveFadeMs + 1000L && preparedNextIndex != nextIdx) {
            prewarmStandbyPlayer(nextIdx)
        }

        // Start overlapping crossfade when remaining <= effectiveFadeMs and standby is ready
        if (!crossfadeActive && remaining <= effectiveFadeMs && preparedNextIndex == nextIdx) {
            if (standbyPlayer.playbackState == Player.STATE_READY ||
                standbyPlayer.playbackState == Player.STATE_BUFFERING
            ) {
                crossfadeActive = true
                crossfadeStartMs = System.currentTimeMillis()
                crossfadeDurationMs = effectiveFadeMs
                standbyPlayer.setAudioAttributes(musicAudioAttributes, false)
                standbyPlayer.volume = 0f
                standbyPlayer.play()
            }
        }

        if (crossfadeActive) {
            val elapsed = System.currentTimeMillis() - crossfadeStartMs
            val progress = (elapsed.toFloat() / crossfadeDurationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
            val (outVol, inVol) = CrossfadeMath.equalPowerVolumes(progress)
            val masterVol = AudioEngineHolder.appVolume.value
            activePlayer.volume = outVol * masterVol
            standbyPlayer.volume = inVol * masterVol

            if (progress >= 1f || remaining <= 60L) {
                completeCrossfadeHandoff()
            }
        }
    }

    private fun prewarmStandbyPlayer(nextIdx: Int) {
        val count = activePlayer.mediaItemCount
        if (nextIdx !in 0 until count) return

        val items = (0 until count).map { activePlayer.getMediaItemAt(it) }
        preparedNextIndex = nextIdx
        standbyPlayer.setAudioAttributes(musicAudioAttributes, false)
        standbyPlayer.playWhenReady = false
        standbyPlayer.volume = 0f
        standbyPlayer.shuffleModeEnabled = activePlayer.shuffleModeEnabled
        standbyPlayer.repeatMode = activePlayer.repeatMode
        standbyPlayer.playbackParameters = activePlayer.playbackParameters
        standbyPlayer.setMediaItems(items, nextIdx, 0L)
        standbyPlayer.prepare()
    }

    private fun completeCrossfadeHandoff() {
        crossfadeActive = false
        preparedNextIndex = C.INDEX_UNSET

        val outgoing = activePlayer
        val incoming = standbyPlayer

        // Switch audio focus ownership to the newly active player cleanly
        val masterVol = AudioEngineHolder.appVolume.value
        outgoing.setAudioAttributes(musicAudioAttributes, false)
        outgoing.pause()
        outgoing.stop()
        outgoing.clearMediaItems()
        outgoing.volume = masterVol

        incoming.setAudioAttributes(musicAudioAttributes, true)
        incoming.volume = masterVol

        activePlayer = incoming
        standbyPlayer = outgoing
        AudioEngineHolder.activeIsPlayerA = (activePlayer === playerA)

        attachActiveListeners(activePlayer)
        mediaSession?.player = activePlayer

        if (activePlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET && activePlayer.audioSessionId != 0) {
            AudioEngineHolder.onAudioSessionIdChanged(activePlayer.audioSessionId)
        }
    }

    private fun cancelCrossfade() {
        if (!crossfadeActive && preparedNextIndex == C.INDEX_UNSET) return
        crossfadeActive = false
        preparedNextIndex = C.INDEX_UNSET
        val masterVol = AudioEngineHolder.appVolume.value
        activePlayer.volume = masterVol
        standbyPlayer.pause()
        standbyPlayer.stop()
        standbyPlayer.clearMediaItems()
        standbyPlayer.volume = masterVol
    }

    private fun playExternalUris(uris: List<Uri>, fallbackMimeType: String?) {
        val batchPrefix = "ext_${System.currentTimeMillis()}"
        val specificMime = fallbackMimeType?.takeIf {
            it.isNotBlank() && !it.endsWith("/*") && it != "application/octet-stream"
        }

        // Prepare and start playback synchronously so MediaSessionService sees active playback
        // immediately on frame 0 and never stops the foreground service during IO metadata scanning.
        val placeholderSongs = uris.mapIndexed { idx, uri ->
            val rawName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
            val ext = rawName.substringAfterLast('.', "").uppercase()
            val (badge, lossless) = MusicRepository.classifyFormat(ext, fallbackMimeType ?: "audio/*")
            Song(
                id = -(System.currentTimeMillis() + idx + 1),
                title = rawName.substringBeforeLast('.').ifBlank { "External Audio" },
                artist = "External Audio",
                album = "Now Playing",
                albumId = -1L,
                durationMs = 0L,
                sizeBytes = 0L,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                uri = uri,
                filePath = "",
                folderPath = "",
                folderName = "External",
                mimeType = fallbackMimeType ?: "audio/*",
                formatBadge = badge,
                isLossless = lossless
            )
        }
        val initialItems = placeholderSongs.mapIndexed { idx, song ->
            val metadata = MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .build()
            MediaItem.Builder()
                .setMediaId("${batchPrefix}_$idx")
                .setUri(song.uri)
                .setMediaMetadata(metadata)
                .apply {
                    if (specificMime != null) setMimeType(specificMime)
                }
                .build()
        }

        cancelCrossfade()
        AudioEngineHolder.setExternalQueue(placeholderSongs)
        activePlayer.volume = AudioEngineHolder.appVolume.value
        activePlayer.shuffleModeEnabled = false
        activePlayer.repeatMode = Player.REPEAT_MODE_OFF
        activePlayer.setMediaItems(initialItems, 0, 0L)
        activePlayer.prepare()
        activePlayer.play()

        // Enrich metadata asynchronously without interrupting playback
        serviceScope.launch {
            val resolvedSongs = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    if (!isUriReadable(uri)) return@mapNotNull null
                    val perUriMime = runCatching { contentResolver.getType(uri) }.getOrNull() ?: fallbackMimeType
                    resolveExternalSong(uri, perUriMime)
                }
            }
            if (resolvedSongs.isEmpty()) {
                Toast.makeText(
                    this@PlaybackService,
                    "Unable to open selected audio file",
                    Toast.LENGTH_SHORT
                ).show()
                activePlayer.stop()
                activePlayer.clearMediaItems()
                AudioEngineHolder.setExternalQueue(emptyList())
                stopForegroundIfIdle()
                return@launch
            }

            // Update queue UI metadata and MediaSession items only if this external batch is still active
            val currentFirstId = if (activePlayer.mediaItemCount > 0) activePlayer.getMediaItemAt(0).mediaId else ""
            if (currentFirstId.startsWith(batchPrefix)) {
                AudioEngineHolder.setExternalQueue(resolvedSongs)
                resolvedSongs.forEachIndexed { idx, song ->
                    if (idx < activePlayer.mediaItemCount &&
                        activePlayer.getMediaItemAt(idx).localConfiguration?.uri == song.uri
                    ) {
                        val existing = activePlayer.getMediaItemAt(idx)
                        val artworkBytes = withContext(Dispatchers.IO) {
                            NotificationArtworkHelper.resolveArtworkData(
                                context = this@PlaybackService,
                                title = song.title,
                                artist = song.artist,
                                album = song.album,
                                audioUri = song.uri,
                                albumArtUri = null
                            )
                        }
                        val enrichedMeta = MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artist)
                            .setAlbumTitle(song.album)
                            .setSubtitle("${song.formatBadge} • ${song.sampleRateLabel}")
                            .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                            .build()
                        val updatedItem = existing.buildUpon()
                            .setMediaMetadata(enrichedMeta)
                            .build()
                        if (idx < activePlayer.mediaItemCount &&
                            activePlayer.getMediaItemAt(idx).localConfiguration?.uri == song.uri
                        ) {
                            activePlayer.replaceMediaItem(idx, updatedItem)
                        }
                    }
                }
            }
        }
    }

    private fun isUriReadable(uri: Uri): Boolean {
        return try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { true }
                ?: contentResolver.openInputStream(uri)?.use { true }
                ?: false
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveExternalSong(uri: Uri, mimeType: String?): Song {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx) ?: displayName
                }
            }
        } catch (_: Throwable) {
        }

        var title = displayName.substringBeforeLast('.').ifBlank { "Audio File" }
        var artist = "External Audio"
        var album = "Now Playing"
        var durationMs = 0L
        var bitrateKbps = 0
        var sampleRate = 44100

        try {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(this, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                title = it
            }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                artist = it
            }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let {
                album = it
            }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
                durationMs = it
            }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.let {
                bitrateKbps = it / 1000
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.let {
                    sampleRate = it
                }
            }
            mmr.release()
        } catch (_: Throwable) {
        }

        val ext = displayName.substringAfterLast('.', "").uppercase()
        val (badge, lossless) = MusicRepository.classifyFormat(ext, mimeType ?: "audio/*")

        return Song(
            id = -System.currentTimeMillis(),
            title = title,
            artist = artist,
            album = album,
            albumId = -1L,
            durationMs = durationMs,
            sizeBytes = 0L,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            uri = uri,
            filePath = "",
            folderPath = "",
            folderName = "External",
            mimeType = mimeType ?: "audio/*",
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRate,
            formatBadge = badge,
            isLossless = lossless
        )
    }

    private fun buildNotificationCustomLayout(shuffleEnabled: Boolean): List<CommandButton> {
        val shuffleIcon = if (shuffleEnabled) {
            CommandButton.ICON_SHUFFLE_ON
        } else {
            CommandButton.ICON_SHUFFLE_OFF
        }
        val shuffleButton = CommandButton.Builder(shuffleIcon)
            .setDisplayName(if (shuffleEnabled) "Shuffle On" else "Shuffle Off")
            .setSessionCommand(SessionCommand(COMMAND_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()
        val closeButton = CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName("Close")
            .setSessionCommand(SessionCommand(COMMAND_CLOSE_PLAYBACK, Bundle.EMPTY))
            .build()
        return listOf(shuffleButton, closeButton)
    }

    private fun enrichActiveItemNotificationArtwork() {
        val idx = activePlayer.currentMediaItemIndex
        if (idx == C.INDEX_UNSET || idx >= activePlayer.mediaItemCount) return
        val item = activePlayer.getMediaItemAt(idx)
        val existingMeta = item.mediaMetadata
        if (existingMeta.artworkData != null) return

        val mediaId = item.mediaId
        val audioUri = item.localConfiguration?.uri
        val albumArtUri = existingMeta.artworkUri
        val title = existingMeta.title?.toString().orEmpty()
        val artist = existingMeta.artist?.toString().orEmpty()
        val album = existingMeta.albumTitle?.toString().orEmpty()

        serviceScope.launch {
            val artworkBytes = withContext(Dispatchers.IO) {
                NotificationArtworkHelper.resolveArtworkData(
                    context = this@PlaybackService,
                    title = title,
                    artist = artist,
                    album = album,
                    audioUri = audioUri,
                    albumArtUri = albumArtUri
                )
            }
            if (idx < activePlayer.mediaItemCount) {
                val latest = activePlayer.getMediaItemAt(idx)
                if (latest.mediaId == mediaId && latest.mediaMetadata.artworkData == null) {
                    val updatedMeta = latest.mediaMetadata.buildUpon()
                        .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                        .build()
                    activePlayer.replaceMediaItem(
                        idx,
                        latest.buildUpon().setMediaMetadata(updatedMeta).build()
                    )
                }
            }
        }
    }

    private fun stopPlaybackAndClose() {
        cancelCrossfade()
        activePlayer.pause()
        activePlayer.stop()
        activePlayer.clearMediaItems()
        AudioEngineHolder.setExternalTrack(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!activePlayer.playWhenReady || activePlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(crossfadeMonitorRunnable)
        serviceScope.cancel()
        AudioEngineHolder.releaseEffects()
        mediaSession?.release()
        mediaSession = null
        playerA.release()
        playerB.release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_EXTERNAL = "com.aurawave.music.action.PLAY_EXTERNAL"
        const val EXTRA_MIME_TYPE = "extra_mime_type"
        const val EXTRA_EXTERNAL_URIS = "extra_external_uris"
        const val COMMAND_CLOSE_PLAYBACK = "com.aurawave.music.CLOSE_PLAYBACK"
        const val COMMAND_TOGGLE_SHUFFLE = "com.aurawave.music.TOGGLE_SHUFFLE"
    }
}
