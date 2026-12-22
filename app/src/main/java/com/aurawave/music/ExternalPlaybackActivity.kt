package com.aurawave.music

import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.aurawave.music.audio.AudioEngineHolder
import com.aurawave.music.audio.PlaybackService
import com.aurawave.music.data.LocalDataStore
import com.aurawave.music.model.ThemeMode
import com.aurawave.music.ui.components.FigmaSeekSlider
import com.aurawave.music.ui.components.formatDuration
import com.aurawave.music.ui.theme.FigmaColors
import com.aurawave.music.ui.theme.MonoNumericStyle
import com.aurawave.music.ui.theme.MusicAppTheme
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

/**
 * Translucent floating mini-player overlay that receives external audio playback intents
 * (ACTION_VIEW / ACTION_SEND / ACTION_SEND_MULTIPLE from File Managers, Browsers, Downloads, or Share sheets),
 * starts background playback in PlaybackService with MediaSession controls, and renders a sleek
 * floating pill at the bottom of the caller's screen without opening MainActivity.
 */
class ExternalPlaybackActivity : ComponentActivity() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? by mutableStateOf(null)
    private var fallbackTitle: String by mutableStateOf("Audio Track")
    private var isPlayingState: Boolean by mutableStateOf(true)
    private var positionMsState: Long by mutableLongStateOf(0L)
    private var durationMsState: Long by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        }
        handleExternalIntent(intent)
        connectController()

        val themeMode = LocalDataStore(this).loadThemeMode()

        setContent {
            val externalSong by AudioEngineHolder.externalTrack.collectAsState()
            val displayName = remember(fallbackTitle, externalSong) {
                fallbackTitle.takeIf { it.isNotBlank() && it != "Audio Track" }
                    ?: externalSong?.title
                    ?: "Audio Track"
            }
            val effectiveDuration = durationMsState.takeIf { it > 0L }
                ?: externalSong?.durationMs?.takeIf { it > 0L }
                ?: 0L

            LaunchedEffect(mediaController) {
                while (true) {
                    val ctrl = mediaController
                    if (ctrl != null) {
                        isPlayingState = ctrl.isPlaying
                        positionMsState = ctrl.currentPosition.coerceAtLeast(0L)
                        val dur = ctrl.duration
                        if (dur != C.TIME_UNSET && dur > 0L) {
                            durationMsState = dur
                        }
                    }
                    delay(250L)
                }
            }

            MusicAppTheme(themeMode = themeMode) {
                ExternalMiniPlayerOverlay(
                    title = displayName,
                    isPlaying = isPlayingState,
                    positionMs = positionMsState,
                    durationMs = effectiveDuration,
                    isDark = themeMode == ThemeMode.DARK,
                    onSeekTo = { targetMs ->
                        mediaController?.seekTo(targetMs.coerceAtLeast(0L))
                        positionMsState = targetMs.coerceAtLeast(0L)
                    },
                    onTogglePlayPause = {
                        val ctrl = mediaController ?: return@ExternalMiniPlayerOverlay
                        if (ctrl.isPlaying) {
                            ctrl.pause()
                        } else {
                            ctrl.play()
                        }
                        isPlayingState = ctrl.isPlaying
                    },
                    onCloseStop = { stopAndCloseOverlay() },
                    onDismissKeepPlaying = { finishOverlayOnly() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalIntent(intent)
    }

    private fun connectController() {
        lifecycleScope.launch {
            try {
                val token = SessionToken(this@ExternalPlaybackActivity, ComponentName(this@ExternalPlaybackActivity, PlaybackService::class.java))
                val future = MediaController.Builder(this@ExternalPlaybackActivity, token).buildAsync()
                controllerFuture = future
                val ctrl = future.await()
                mediaController = ctrl
                isPlayingState = ctrl.isPlaying
                positionMsState = ctrl.currentPosition.coerceAtLeast(0L)
                if (ctrl.duration != C.TIME_UNSET && ctrl.duration > 0L) {
                    durationMsState = ctrl.duration
                }
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        isPlayingState = isPlaying
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val d = ctrl.duration
                        if (d != C.TIME_UNSET && d > 0L) durationMsState = d
                    }
                })
            } catch (_: Throwable) {
            }
        }
    }

    private fun stopAndCloseOverlay() {
        val ctrl = mediaController
        if (ctrl != null) {
            runCatching {
                ctrl.sendCustomCommand(
                    SessionCommand(PlaybackService.COMMAND_CLOSE_PLAYBACK, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
        } else {
            runCatching { stopService(Intent(this, PlaybackService::class.java)) }
            AudioEngineHolder.setExternalTrack(null)
        }
        finishOverlayOnly()
    }

    private fun finishOverlayOnly() {
        finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onDestroy()
    }

    private fun handleExternalIntent(incoming: Intent?) {
        if (incoming == null) {
            finishOverlayOnly()
            return
        }

        val uris = extractUris(incoming)
        if (uris.isEmpty()) {
            finishOverlayOnly()
            return
        }

        fallbackTitle = resolveDisplayName(uris.first())
        positionMsState = 0L
        durationMsState = 0L
        isPlayingState = true

        for (uri in uris) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
                // Non-persistable content URIs rely on package self-grant + ClipData below
            }
            try {
                grantUriPermission(
                    packageName,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
        }

        val resolvedMime = incoming.type ?: runCatching { contentResolver.getType(uris.first()) }.getOrNull()
        val clipData = ClipData.newUri(contentResolver, "external_audio", uris.first()).apply {
            for (i in 1 until uris.size) {
                addItem(ClipData.Item(uris[i]))
            }
        }

        val serviceIntent = Intent(this, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_PLAY_EXTERNAL
            setDataAndType(uris.first(), resolvedMime)
            this.clipData = clipData
            putExtra(PlaybackService.EXTRA_MIME_TYPE, resolvedMime)
            putParcelableArrayListExtra(PlaybackService.EXTRA_EXTERNAL_URIS, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ContextCompat.startForegroundService(this, serviceIntent)
    }

    private fun resolveDisplayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Audio Track"
    }

    private fun extractUris(incoming: Intent): List<Uri> {
        val result = linkedSetOf<Uri>()
        when (incoming.action) {
            Intent.ACTION_VIEW -> {
                incoming.data?.let { result.add(it) }
            }
            Intent.ACTION_SEND -> {
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                streamUri?.let { result.add(it) }
                incoming.data?.let { result.add(it) }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                list?.forEach { result.add(it) }
            }
        }
        // Fallback to ClipData if provider placed URIs only there
        incoming.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { result.add(it) }
            }
        }
        return result.toList()
    }
}

@Composable
private fun ExternalMiniPlayerOverlay(
    title: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    isDark: Boolean,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onCloseStop: () -> Unit,
    onDismissKeepPlaying: () -> Unit
) {
    var isSeeking by remember { mutableStateOf(false) }
    var seekFractionMs by remember { mutableFloatStateOf(0f) }

    val dur = durationMs.coerceAtLeast(1L)
    val displayPos = if (isSeeking) seekFractionMs else positionMs.toFloat().coerceIn(0f, dur.toFloat())
    val timeLabel = buildString {
        if (!isPlaying) append("Paused • ")
        append(formatDuration(displayPos.toLong()))
        append(" / ")
        append(if (durationMs > 0L) formatDuration(durationMs) else "--:--")
    }

    val pillColor = if (isDark) Color(0xF034242A) else Color(0xF5F6E8DF)
    val borderBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0x66FFE3D2), Color(0x33B77D7E)))
    } else {
        Brush.linearGradient(listOf(Color(0xEBFFFFFF), Color(0x88CA9E8D)))
    }
    val primaryText = if (isDark) FigmaColors.DarkTextPrimary else FigmaColors.LightTextPrimary
    val timeColor = if (isDark) FigmaColors.DarkAccent else FigmaColors.LightAccent
    val activeTrack = if (isDark) FigmaColors.DarkSeekActive else FigmaColors.LightAccent
    val inactiveTrack = if (isDark) Color(0xFF5D4343) else Color(0xFFE3CCC0)
    val thumbFill = if (isDark) FigmaColors.DarkBg else Color(0xFFFFF8F1)
    val closeBg = if (isDark) Color(0xFF4B353C) else Color(0xFFEAD3C7)

    val outerInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = outerInteraction,
                indication = null,
                onClick = onDismissKeepPlaying
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(28.dp),
            color = pillColor,
            contentColor = primaryText,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = timeLabel,
                            style = MonoNumericStyle.copy(fontSize = 12.sp),
                            color = timeColor,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    FigmaSeekSlider(
                        value = displayPos,
                        valueRange = 0f..dur.toFloat(),
                        onValueChange = {
                            isSeeking = true
                            seekFractionMs = it
                        },
                        onValueChangeFinished = {
                            onSeekTo(seekFractionMs.toLong())
                            isSeeking = false
                        },
                        activeTrackColor = activeTrack,
                        inactiveTrackColor = inactiveTrack,
                        thumbFillColor = thumbFill,
                        thumbBorderColor = activeTrack,
                        thumbDiameter = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.width(12.dp))

                val playButtonBrush = if (isDark) {
                    Brush.linearGradient(listOf(Color(0xFFE07D77), Color(0xFFA94D5C)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFFC56150), Color(0xFF9C463B)))
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(playButtonBrush)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .clickable(onClick = onCloseStop),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Stop and close player",
                        tint = primaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
