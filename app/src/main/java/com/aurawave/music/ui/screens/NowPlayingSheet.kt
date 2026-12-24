package com.aurawave.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import com.aurawave.music.model.AnimationIntensity
import com.aurawave.music.model.ArtworkSizeOption
import com.aurawave.music.model.AudioTelemetrySnapshot
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.PlayerBackgroundStyle
import com.aurawave.music.model.Song
import com.aurawave.music.model.ThemeMode
import com.aurawave.music.ui.PlayerUiState
import com.aurawave.music.ui.components.FigmaSeekSlider
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.components.LiquidGlassSurface
import com.aurawave.music.ui.components.SongArtwork
import com.aurawave.music.ui.components.bouncePressScale
import com.aurawave.music.ui.components.formatDuration
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.FigmaColors
import com.aurawave.music.ui.theme.MonoMetaStyle
import com.aurawave.music.ui.theme.MonoNumericStyle
import com.aurawave.music.ui.theme.YouTubeAmbientHalo
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    uiState: PlayerUiState,
    eqState: EqualizerState,
    telemetry: AudioTelemetrySnapshot,
    allPresets: List<EqualizerPreset>,
    bottomDockPadding: androidx.compose.ui.unit.Dp = 104.dp,
    onCollapse: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSetSpeed: (Float, Float) -> Unit,
    onSetAppVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onStartSleepTimer: (Int, Boolean) -> Unit,
    onStartEndOfTrackTimer: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onOpenFullEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSetDrivingMode: (Boolean) -> Unit,
    onToggleAmbientLighting: (Boolean) -> Unit
) {
    val song = uiState.currentSong

    var showQueueSheet by remember { mutableStateOf(false) }
    var showMoreOptionsSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQuickEqSheet by remember { mutableStateOf(false) }

    var isSeeking by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    BackHandler {
        if (uiState.isDrivingMode) {
            onSetDrivingMode(false)
        } else {
            onCollapse()
        }
    }

    if (uiState.isDrivingMode && song != null) {
        DrivingModeOverlay(
            song = song,
            isPlaying = uiState.isPlaying,
            positionMs = uiState.positionMs,
            durationMs = uiState.durationMs,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onExit = { onSetDrivingMode(false) }
        )
        return
    }

    val isDark = uiState.themeMode == ThemeMode.DARK
    val animDuration = when {
        uiState.reducedMotion -> 0
        uiState.animationIntensity == AnimationIntensity.SUBTLE -> 180
        else -> 280
    }
    val ambientEnabled = uiState.ambientLightingEnabled &&
        uiState.playerBackgroundStyle == PlayerBackgroundStyle.AMBIENT_GRADIENT

    val playGrad = if (isDark) {
        Brush.verticalGradient(listOf(FigmaColors.DarkGradientStart, FigmaColors.DarkGradientEnd))
    } else {
        Brush.verticalGradient(listOf(FigmaColors.LightGradientStart, FigmaColors.LightGradientEnd))
    }
    val playGlyphTint = if (isDark) FigmaColors.DarkOnAccent else FigmaColors.LightOnAccent
    val seekActiveColor = if (isDark) FigmaColors.DarkSeekActive else FigmaColors.LightSeekActive
    val seekTrackColor = if (isDark) FigmaColors.DarkSeekTrack else FigmaColors.LightSeekTrack
    val contentColor = MaterialTheme.colorScheme.onBackground
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground(
            ambientEnabled = ambientEnabled,
            accentOverride = if (song != null) Color(uiState.artPalette.primaryHex) else null,
            secondaryOverride = if (song != null) Color(uiState.artPalette.glowTopHex) else null
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = bottomDockPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Figma Player Header: Minimize (44dp) | MUSIC / PLAYER / Now playing | More options (44dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircularIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    glassEnabled = uiState.liquidGlassEnabled,
                    size = 44.dp,
                    onClick = onCollapse
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MUSIC  /  PLAYER",
                        style = MonoMetaStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Now playing",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassCircularIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More options",
                    glassEnabled = uiState.liquidGlassEnabled,
                    size = 44.dp,
                    onClick = { showMoreOptionsSheet = true }
                )
            }

            if (song == null) {
                Spacer(Modifier.weight(1f))
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    glassEnabled = uiState.liquidGlassEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("No Track Selected", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Choose any song from Home, Search, or Library to begin playback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onBrowseLibrary, modifier = Modifier.fillMaxWidth()) {
                            Text("Browse All Songs")
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                // Large Square Album Cover clamped cleanly so transport controls never sink onto the dock
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val artFraction = if (uiState.artworkSize == ArtworkSizeOption.COMPACT) 0.78f else 0.94f
                    val boundedSide = minOf(maxWidth * artFraction, maxHeight - 8.dp).coerceAtLeast(160.dp)
                    val bassEnergy = remember(telemetry.spectrumBands) {
                        telemetry.spectrumBands.take(3).average().toFloat()
                    }
                    Box(contentAlignment = Alignment.Center) {
                        YouTubeAmbientHalo(
                            enabled = ambientEnabled,
                            isPlaying = uiState.isPlaying,
                            reducedMotion = uiState.reducedMotion,
                            primaryColor = Color(uiState.artPalette.primaryHex),
                            secondaryColor = Color(uiState.artPalette.glowTopHex),
                            tertiaryColor = Color(uiState.artPalette.glowMidHex),
                            bassEnergy = bassEnergy,
                            modifier = Modifier.requiredSize(boundedSide + 148.dp)
                        )
                        AnimatedContent(
                            targetState = song.id,
                            transitionSpec = {
                                if (uiState.reducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    (fadeIn(tween(animDuration)) + scaleIn(
                                        initialScale = 0.97f,
                                        animationSpec = tween(animDuration)
                                    )) togetherWith fadeOut(tween((animDuration * 0.65f).toInt()))
                                }
                            },
                            label = "artwork_transition"
                        ) { _ ->
                            Box(
                                modifier = Modifier
                                    .size(boundedSide)
                                    .shadow(
                                        elevation = if (ambientEnabled) 22.dp else 18.dp,
                                        shape = RoundedCornerShape(22.dp),
                                        ambientColor = if (ambientEnabled) Color(uiState.artPalette.primaryHex).copy(alpha = 0.45f) else Color(0x45250B11),
                                        spotColor = if (ambientEnabled) Color(uiState.artPalette.primaryHex).copy(alpha = 0.45f) else Color(0x45250B11)
                                    )
                                    .clip(RoundedCornerShape(22.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                SongArtwork(
                                    song = song,
                                    bitmap = uiState.currentAlbumArt,
                                    size = boundedSide,
                                    cornerRadius = 22.dp,
                                    edgeFade = uiState.artworkEdgeFade,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Figma Track Details: Title + Artist left, Favorite (46dp) + Queue (46dp) right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = song.title,
                            transitionSpec = {
                                fadeIn(tween(animDuration)) togetherWith fadeOut(tween(if (uiState.reducedMotion) 0 else 150))
                            },
                            label = "title_transition"
                        ) { titleText ->
                            Text(
                                text = titleText,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    val isFav = song.id in uiState.favoriteIds
                    val favScale by animateFloatAsState(
                        targetValue = if (isFav) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "fav_heart_scale"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassCircularIconButton(
                            icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFav) "Remove from favorites" else "Save to favorites",
                            glassEnabled = uiState.liquidGlassEnabled,
                            size = 46.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.graphicsLayer {
                                scaleX = favScale
                                scaleY = favScale
                            },
                            onClick = { onToggleFavorite(song.id) }
                        )
                        GlassCircularIconButton(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Music queue",
                            glassEnabled = uiState.liquidGlassEnabled,
                            size = 46.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { showQueueSheet = true }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Figma Timeline: crisp seek bar + mono timestamps
                val dur = uiState.durationMs.coerceAtLeast(1L)
                val displayPos = if (isSeeking) sliderPos else uiState.positionMs.toFloat().coerceIn(0f, dur.toFloat())
                FigmaSeekSlider(
                    value = displayPos,
                    onValueChange = {
                        isSeeking = true
                        sliderPos = it
                    },
                    onValueChangeFinished = {
                        onSeekTo(sliderPos.toLong())
                        isSeeking = false
                    },
                    valueRange = 0f..dur.toFloat(),
                    activeTrackColor = seekActiveColor,
                    inactiveTrackColor = seekTrackColor,
                    thumbFillColor = if (isDark) FigmaColors.DarkBg else Color.White,
                    thumbBorderColor = seekActiveColor,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(displayPos.toLong()),
                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                        color = secondaryText
                    )
                    Text(
                        text = formatDuration(dur),
                        style = MonoNumericStyle.copy(fontSize = 11.sp),
                        color = secondaryText
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Figma Playback Controls: Shuffle | Prev | 70dp Gradient Pause/Play | Next | Repeat
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (uiState.shuffleEnabled) MaterialTheme.colorScheme.primary else secondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = contentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    val playBtnInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .bouncePressScale(playBtnInteraction, pressedScale = 0.90f)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            )
                            .clip(CircleShape)
                            .background(playGrad)
                            .clickable(interactionSource = playBtnInteraction, indication = null, onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = playGlyphTint,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = contentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    val repeatIcon = if (uiState.repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat mode",
                            tint = if (uiState.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else secondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    // Player Options Sheet (Volume + Quick EQ + Speed + Sleep Timer + Driving Mode + Settings)
    if (showMoreOptionsSheet) {
        val optSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreOptionsSheet = false },
            sheetState = optSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PLAYER  /  CONTROLS", style = MonoMetaStyle, color = MaterialTheme.colorScheme.secondary)
                        Text("Playback & Audio", style = MaterialTheme.typography.titleLarge)
                    }
                    if (song != null) {
                        Text(
                            text = "${song.formatBadge} • ${telemetry.sampleRateHz / 1000f} kHz",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Real-Time App Playback Volume Slider + Mute
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    glassEnabled = uiState.liquidGlassEnabled,
                    elevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("App Playback Volume", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (uiState.isMuted || uiState.appVolume <= 0.001f) "Muted" else "${(uiState.appVolume * 100).roundToInt()}%",
                                style = MonoNumericStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val volIcon = when {
                                uiState.isMuted || uiState.appVolume <= 0.001f -> Icons.AutoMirrored.Rounded.VolumeOff
                                uiState.appVolume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                                else -> Icons.AutoMirrored.Rounded.VolumeUp
                            }
                            IconButton(onClick = onToggleMute) {
                                Icon(
                                    imageVector = volIcon,
                                    contentDescription = if (uiState.isMuted) "Unmute app volume" else "Mute app volume",
                                    tint = if (uiState.isMuted) MaterialTheme.colorScheme.primary else secondaryText
                                )
                            }
                            Slider(
                                value = uiState.appVolume,
                                onValueChange = onSetAppVolume,
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val sleepLabel = when {
                            uiState.sleepTimer.active && uiState.sleepTimer.endOfTrackMode -> "End"
                            uiState.sleepTimer.active -> formatDuration(uiState.sleepTimer.remainingMs)
                            else -> "Sleep"
                        }
                        UtilityPill(Icons.Rounded.Bedtime, sleepLabel, uiState.sleepTimer.active) {
                            showMoreOptionsSheet = false
                            showSleepDialog = true
                        }
                        UtilityPill(
                            Icons.Rounded.Speed,
                            if (uiState.playbackSpeed == 1f) "1.0x" else String.format(Locale.US, "%.2gx", uiState.playbackSpeed),
                            uiState.playbackSpeed != 1f
                        ) {
                            showMoreOptionsSheet = false
                            showSpeedDialog = true
                        }
                        UtilityPill(
                            Icons.Rounded.GraphicEq,
                            "EQ",
                            eqState.enabled && eqState.activePresetId != "flat"
                        ) {
                            showMoreOptionsSheet = false
                            showQuickEqSheet = true
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        UtilityPill(
                            Icons.Rounded.AutoAwesome,
                            "Ambient",
                            uiState.ambientLightingEnabled
                        ) {
                            onToggleAmbientLighting(!uiState.ambientLightingEnabled)
                        }
                        UtilityPill(Icons.Rounded.DirectionsCar, "Drive", false) {
                            showMoreOptionsSheet = false
                            onSetDrivingMode(true)
                        }
                        UtilityPill(Icons.Rounded.Settings, "Settings", false) {
                            showMoreOptionsSheet = false
                            onOpenSettings()
                        }
                    }
                }
            }
        }
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        var fadeOut by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gentle 10s Fade-Out")
                        Switch(checked = fadeOut, onCheckedChange = { fadeOut = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30).forEach { m ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onStartSleepTimer(m, fadeOut)
                                    showSleepDialog = false
                                },
                                label = { Text("${m}m") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(45, 60, 90).forEach { m ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onStartSleepTimer(m, fadeOut)
                                    showSleepDialog = false
                                },
                                label = { Text("${m}m") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    FilterChip(
                        selected = uiState.sleepTimer.endOfTrackMode,
                        onClick = {
                            onStartEndOfTrackTimer()
                            showSleepDialog = false
                        },
                        label = { Text("Stop at End of Current Track") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                if (uiState.sleepTimer.active) {
                    TextButton(onClick = {
                        onCancelSleepTimer()
                        showSleepDialog = false
                    }) { Text("Turn Off Timer") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
            }
        )
    }

    // Speed & Pitch Dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed & Pitch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Speed: ${String.format(Locale.US, "%.2fx", uiState.playbackSpeed)}", fontWeight = FontWeight.Medium)
                    Slider(
                        value = uiState.playbackSpeed,
                        onValueChange = { onSetSpeed(it, uiState.playbackPitch) },
                        valueRange = 0.5f..2.0f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { sp ->
                            FilterChip(
                                selected = kotlin.math.abs(uiState.playbackSpeed - sp) < 0.03f,
                                onClick = { onSetSpeed(sp, uiState.playbackPitch) },
                                label = { Text("${sp}x") }
                            )
                        }
                    }
                    Text("Pitch: ${String.format(Locale.US, "%.2fx", uiState.playbackPitch)}", fontWeight = FontWeight.Medium)
                    Slider(
                        value = uiState.playbackPitch,
                        onValueChange = { onSetSpeed(uiState.playbackSpeed, it) },
                        valueRange = 0.7f..1.3f
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onSetSpeed(1.0f, 1.0f) }) { Text("Reset 1.0x") }
            },
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Done") }
            }
        )
    }

    // Quick EQ Switcher Bottom Sheet
    if (showQuickEqSheet) {
        ModalBottomSheet(onDismissRequest = { showQuickEqSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Equalizer Mode", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        showQuickEqSheet = false
                        onOpenFullEqualizer()
                    }) {
                        Text("Open Full EQ")
                    }
                }
                allPresets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            FilterChip(
                                selected = eqState.activePresetId == preset.id,
                                onClick = {
                                    onSelectEqPreset(preset)
                                    showQuickEqSheet = false
                                },
                                label = { Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPresets.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Interactive Drag-and-Drop Queue Bottom Sheet
    if (showQueueSheet) {
        val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = queueSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QueueManagementSheetContent(
                uiState = uiState,
                onJumpToQueueIndex = onJumpToQueueIndex,
                onRemoveFromQueue = onRemoveFromQueue,
                onMoveQueueItem = onMoveQueueItem
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueueManagementSheetContent(
    uiState: PlayerUiState,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val queueSizeState by rememberUpdatedState(uiState.queue.size)

    val keyedQueue = remember(uiState.queue) {
        val seen = HashMap<String, Int>()
        uiState.queue.map { song ->
            val baseKey = "${song.id}_${song.uri}"
            val occ = (seen[baseKey] ?: 0) + 1
            seen[baseKey] = occ
            "${baseKey}_$occ" to song
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Playing Queue (${uiState.queue.size} tracks)",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Drag handle or use arrows to reorder • Tap a song to play",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(keyedQueue, key = { _, pair -> pair.first }) { idx, (itemKey, qSong) ->
                val isCurrent = idx == uiState.currentIndex
                val isDragging = draggedIndex == idx
                val currentIdxState by rememberUpdatedState(idx)

                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    glassEnabled = uiState.liquidGlassEnabled,
                    elevation = when {
                        isDragging -> 10.dp
                        isCurrent -> 4.dp
                        else -> 0.dp
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isDragging && !uiState.reducedMotion) Modifier.animateItem() else Modifier)
                        .zIndex(if (isDragging) 2f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            val scale = if (isDragging && !uiState.reducedMotion) 1.02f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .clickable { onJumpToQueueIndex(idx) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Now Playing",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = MonoNumericStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        SongArtwork(
                            song = qSong,
                            bitmap = if (isCurrent) uiState.currentAlbumArt else null,
                            size = 40.dp,
                            cornerRadius = 10.dp
                        )

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = qSong.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCurrent) "Now Playing • ${qSong.artist}" else "${qSong.artist} • ${formatDuration(qSong.durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onMoveQueueItem(idx, idx - 1) },
                            enabled = idx > 0,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = { onMoveQueueItem(idx, idx + 1) },
                            enabled = idx < uiState.queue.lastIndex,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (uiState.queue.size > 1) {
                            IconButton(
                                onClick = { onRemoveFromQueue(idx) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (uiState.queue.size > 1) {
                            var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .onGloballyPositioned { handleCoords = it }
                                    .pointerInput(itemKey) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(
                                                requireUnconsumed = false,
                                                pass = PointerEventPass.Initial
                                            )
                                            down.consume()
                                            draggedIndex = currentIdxState
                                            dragOffsetY = 0f
                                            var lastRootY = handleCoords?.localToRoot(down.position)?.y ?: down.position.y
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    break
                                                }
                                                val coords = handleCoords
                                                val rootDelta = if (coords != null && coords.isAttached) {
                                                    val curRootY = coords.localToRoot(change.position).y
                                                    val d = curRootY - lastRootY
                                                    lastRootY = curRootY
                                                    d
                                                } else {
                                                    change.positionChange().y
                                                }
                                                change.consume()
                                                dragOffsetY += rootDelta

                                                val curIdx = draggedIndex ?: break
                                                val visible = listState.layoutInfo.visibleItemsInfo
                                                val curInfo = visible.firstOrNull { it.index == curIdx } ?: continue
                                                val curCenter = curInfo.offset + curInfo.size / 2f + dragOffsetY

                                                if (dragOffsetY > 0f && curIdx < queueSizeState - 1) {
                                                    val nextInfo = visible.firstOrNull { it.index == curIdx + 1 }
                                                    if (nextInfo != null && curCenter > nextInfo.offset + nextInfo.size / 2f) {
                                                        onMoveQueueItem(curIdx, curIdx + 1)
                                                        draggedIndex = curIdx + 1
                                                        dragOffsetY -= nextInfo.size
                                                    }
                                                } else if (dragOffsetY < 0f && curIdx > 0) {
                                                    val prevInfo = visible.firstOrNull { it.index == curIdx - 1 }
                                                    if (prevInfo != null && curCenter < prevInfo.offset + prevInfo.size / 2f) {
                                                        onMoveQueueItem(curIdx, curIdx - 1)
                                                        draggedIndex = curIdx - 1
                                                        dragOffsetY += prevInfo.size
                                                    }
                                                }
                                            }
                                            draggedIndex = null
                                            dragOffsetY = 0f
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Drag to reorder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val contentCol = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentCol,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentCol
        )
    }
}

@Composable
private fun DrivingModeOverlay(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExit: () -> Unit
) {
    var totalDrag by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FigmaColors.DarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                    onDragEnd = {
                        if (totalDrag < -110f) onNext()
                        else if (totalDrag > 110f) onPrevious()
                    }
                )
            }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Driving Focus Mode", color = FigmaColors.DarkTextPrimary, style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onExit) {
                Text("Exit")
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineMedium,
                color = FigmaColors.DarkTextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                style = MonoNumericStyle.copy(fontSize = 15.sp),
                color = FigmaColors.DarkTextSecondary
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Swipe Left / Right anywhere to skip",
                style = MaterialTheme.typography.bodyMedium,
                color = FigmaColors.DarkTextSecondary.copy(alpha = 0.7f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious),
                color = FigmaColors.DarkGlassFill
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = FigmaColors.DarkTextPrimary, modifier = Modifier.size(40.dp))
                }
            }
            Surface(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause),
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = FigmaColors.DarkOnAccent,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                color = FigmaColors.DarkGlassFill
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = FigmaColors.DarkTextPrimary, modifier = Modifier.size(40.dp))
                }
            }
        }
    }
}
