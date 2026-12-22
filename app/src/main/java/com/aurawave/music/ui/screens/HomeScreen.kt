package com.aurawave.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurawave.music.model.Song
import com.aurawave.music.ui.PlayerUiState
import com.aurawave.music.ui.components.FigmaSongListRow
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.components.LiquidGlassSurface
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.MonoMetaStyle

@Composable
fun HomeScreen(
    uiState: PlayerUiState,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlaySongs: (List<Song>, Int, String, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onShowInfo: (Song) -> Unit,
    onHideFolder: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onGenerateDemoTracks: () -> Unit,
    bottomContentPadding: Dp
) {
    val songs = uiState.allSongs.filterNot { it.folderPath in uiState.hiddenFolders }

    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground(ambientEnabled = uiState.ambientLightingEnabled)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 28.dp,
                end = 28.dp,
                top = 14.dp,
                bottom = bottomContentPadding
            )
        ) {
            // Figma Header: MUSIC / HOME + Quick EQ & Settings icons + All Songs + N SONGS
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MUSIC  /  HOME",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCircularIconButton(
                                icon = Icons.Rounded.GraphicEq,
                                contentDescription = "Equalizer & Sound",
                                glassEnabled = uiState.liquidGlassEnabled,
                                size = 36.dp,
                                onClick = onOpenEqualizer
                            )
                            GlassCircularIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                glassEnabled = uiState.liquidGlassEnabled,
                                size = 36.dp,
                                onClick = onOpenSettings
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "All Songs",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${songs.size} ${if (songs.size == 1) "SONG" else "SONGS"}",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            when {
                uiState.isScanning -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Scanning offline audio library...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                !uiState.hasAudioPermission && songs.isEmpty() -> {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            glassEnabled = uiState.liquidGlassEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Access Local Music",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Grant audio permission to discover local MP3, FLAC, WAV, AAC, OGG, and OPUS tracks.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
                                    Text("Allow Audio Access")
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = onGenerateDemoTracks, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Load Demo WAV Tracks")
                                }
                            }
                        }
                    }
                }

                songs.isEmpty() -> {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            glassEnabled = uiState.liquidGlassEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No Songs Found", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Add audio files to your device or load built-in studio WAV samples.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(onClick = onGenerateDemoTracks, modifier = Modifier.fillMaxWidth()) {
                                    Text("Load Demo WAV Tracks")
                                }
                            }
                        }
                    }
                }

                else -> {
                    itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                        Box(modifier = Modifier.animateItem()) {
                            SwipeableHomeSongRow(
                                index = index,
                                song = song,
                                isCurrent = uiState.currentSong?.id == song.id,
                                isFavorite = song.id in uiState.favoriteIds,
                                onTapPlay = { onPlaySongs(songs, index, "All Songs", false) },
                                onSwipeLeftPlayNext = { onPlayNext(song) },
                                onSwipeRightAddQueue = { onAddToQueue(song) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                                onShowInfo = { onShowInfo(song) },
                                onHideFolder = { onHideFolder(song.folderPath) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableHomeSongRow(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onTapPlay: () -> Unit,
    onSwipeLeftPlayNext: () -> Unit,
    onSwipeRightAddQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowInfo: () -> Unit,
    onHideFolder: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeLeftPlayNext()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeRightAddQueue()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val isRight = dir == SwipeToDismissBoxValue.StartToEnd
            val isLeft = dir == SwipeToDismissBoxValue.EndToStart
            val bgColor = when {
                isRight -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                isLeft -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                else -> Color.Transparent
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End
            ) {
                if (isRight) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Add to Queue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                } else if (isLeft) {
                    Text("Play Next", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.QueuePlayNext, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    ) {
        FigmaSongListRow(
            index = index,
            song = song,
            isCurrent = isCurrent,
            isFavorite = isFavorite,
            onClick = onTapPlay,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onSwipeLeftPlayNext,
            onAddToQueue = onSwipeRightAddQueue,
            onAddToPlaylist = onAddToPlaylist,
            onShowInfo = onShowInfo,
            onHideFolder = onHideFolder
        )
    }
}
