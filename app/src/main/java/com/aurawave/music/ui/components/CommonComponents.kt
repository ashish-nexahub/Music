package com.aurawave.music.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Search
import com.aurawave.music.R
import com.aurawave.music.model.AppTab
import com.aurawave.music.model.Playlist
import com.aurawave.music.model.Song
import com.aurawave.music.ui.CollectionDetail
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.FigmaColors
import java.util.Locale
import kotlin.math.abs

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else String.format(Locale.US, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
}

/**
 * Reusable Apple Liquid Glass surface container adapting cleanly to Light and Dark themes.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(23.dp),
    glassEnabled: Boolean = true,
    elevation: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val fillColor = when {
        isDark && glassEnabled -> FigmaColors.DarkGlassFill
        isDark -> Color(0xFF281C21)
        glassEnabled -> FigmaColors.LightGlassFill
        else -> Color(0xFFFFF8F1)
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                FigmaColors.DarkGlassBorderStart,
                FigmaColors.DarkGlassBorderEnd
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                FigmaColors.LightGlassBorderStart,
                FigmaColors.LightGlassBorderEnd
            )
        )
    }

    val shadowColor = if (isDark) FigmaColors.DarkGlassShadow else FigmaColors.LightGlassShadow

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(fillColor)
            .border(1.dp, borderBrush, shape)
    ) {
        content()
    }
}

/**
 * Animated splash overlay featuring the provided Music logo over the Figma ambient gradient.
 */
@Composable
fun MusicSplashOverlay(onTapSkip: () -> Unit) {
    val scale = remember { Animatable(0.88f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTapSkip),
        contentAlignment = Alignment.Center
    ) {
        FigmaAmbientBackground()
        Image(
            painter = painterResource(id = R.drawable.ic_music_logo),
            contentDescription = "Music",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
        )
    }
}

fun Modifier.bouncePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_bounce_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun GlassCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    glassEnabled: Boolean = true,
    containerColor: Color? = null,
    tint: Color = MaterialTheme.colorScheme.onBackground
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val defaultBg = when {
        containerColor != null -> containerColor
        isDark && glassEnabled -> FigmaColors.DarkCircleBtnFill
        isDark -> Color(0xFF2B1E23)
        glassEnabled -> FigmaColors.LightCircleBtnFill
        else -> Color(0xFFF3E6DA)
    }
    val borderColor = if (isDark) FigmaColors.DarkCircleBtnStroke else FigmaColors.LightCircleBtnStroke
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .bouncePressScale(interaction, pressedScale = 0.91f)
            .clip(CircleShape)
            .background(defaultBg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun SonaPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = when {
        selected -> MaterialTheme.colorScheme.primary
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.05f)
    }
    val border = when {
        selected -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.Black.copy(alpha = 0.08f)
    }
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SongArtwork(
    song: Song?,
    bitmap: Bitmap?,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp,
    edgeFade: Boolean = false,
    modifier: Modifier = Modifier
) {
    val seed = abs((song?.title?.hashCode() ?: 0) + (song?.artist?.hashCode() ?: 0))
    val palettePairs = listOf(
        Color(0xFFFA234F) to Color(0xFF9333EA),
        Color(0xFFFF5E7E) to Color(0xFFFB7185),
        Color(0xFF3B82F6) to Color(0xFF6366F1),
        Color(0xFFEC4899) to Color(0xFFF59E0B)
    )
    val (c1, c2) = palettePairs[seed % palettePairs.size]

    val fadeModifier = if (edgeFade) {
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Smooth all-edge feather so rounded corners and sides dissolve cleanly without clipping
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.08f to Color.Black,
                        0.92f to Color.Black,
                        1.0f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.08f to Color.Black,
                        0.92f to Color.Black,
                        1.0f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(fadeModifier)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(colors = listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = song?.album ?: "Album Art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (song?.isLossless == true) Icons.Rounded.Album else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(size * 0.45f)
            )
        }
    }
}

@Composable
fun SpectrumVisualizerBar(
    bands: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Canvas(modifier = modifier) {
        val count = bands.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val maxH = size.height

        for (i in 0 until count) {
            val energy = if (isPlaying) bands[i].coerceIn(0.08f, 1f) else 0.12f
            val h = maxH * energy
            val x = i * (barWidth + gap)
            val y = maxH - h
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val barColor = Color(
                red = primary.red * (1f - t) + secondary.red * t,
                green = primary.green * (1f - t) + secondary.green * t,
                blue = primary.blue * (1f - t) + secondary.blue * t,
                alpha = if (isPlaying) 0.92f else 0.40f
            )

            drawRoundRect(
                color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                topLeft = Offset(x, 0f),
                size = Size(barWidth, maxH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun MusicTrackRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    showPlayCircle: Boolean = true,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowInfo: () -> Unit,
    onHideFolder: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                else MaterialTheme.colorScheme.background
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            SongArtwork(song = song, bitmap = null, size = 52.dp, cornerRadius = 11.dp)
            if (isCurrent && isPlaying) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (song.isLossless) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = song.formatBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showPlayCircle) {
            GlassCircularIconButton(
                icon = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play track",
                onClick = onClick,
                size = 34.dp,
                containerColor = if (isCurrent) MaterialTheme.colorScheme.primary else null,
                tint = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(4.dp))
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (showPlayCircle) Icons.Rounded.MoreVert else Icons.Rounded.MoreHoriz,
                    contentDescription = "Track options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                    leadingIcon = { Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Play Next") },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Audio Specs & Info") },
                    leadingIcon = { Icon(Icons.Rounded.Info, null) },
                    onClick = {
                        menuExpanded = false
                        onShowInfo()
                    }
                )
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("Remove from Playlist") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = {
                            menuExpanded = false
                            onRemoveFromPlaylist()
                        }
                    )
                }
                if (onHideFolder != null && song.folderPath.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Hide Folder (${song.folderName})") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOff, null) },
                        onClick = {
                            menuExpanded = false
                            onHideFolder()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song,
    albumArt: Bitmap?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    glassEnabled: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetProgress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(180),
        label = "mini_player_progress"
    )
    val playBtnInteraction = remember { MutableInteractionSource() }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val playGrad = if (isDark) {
        Brush.verticalGradient(listOf(FigmaColors.DarkGradientStart, FigmaColors.DarkGradientEnd))
    } else {
        Brush.verticalGradient(listOf(FigmaColors.LightGradientStart, FigmaColors.LightGradientEnd))
    }
    val playGlyphTint = if (isDark) FigmaColors.DarkOnAccent else FigmaColors.LightOnAccent

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onExpand),
        shape = RoundedCornerShape(23.dp),
        glassEnabled = glassEnabled,
        elevation = 14.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = song,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    contentKey = { it.id },
                    modifier = Modifier.weight(1f),
                    label = "mini_track_crossfade"
                ) { active ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SongArtwork(song = active, bitmap = albumArt, size = 42.dp, cornerRadius = 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = active.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = active.artist,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .bouncePressScale(playBtnInteraction, pressedScale = 0.88f)
                        .clip(CircleShape)
                        .background(playGrad)
                        .clickable(interactionSource = playBtnInteraction, indication = null, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = playGlyphTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Track",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent
            )
        }
    }
}

/**
 * Sleek pill-track seek slider shared by Now Playing and External Audio overlay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FigmaSeekSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color,
    inactiveTrackColor: Color,
    thumbFillColor: Color,
    thumbBorderColor: Color = activeTrackColor,
    thumbDiameter: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        thumb = {
            Box(
                modifier = Modifier
                    .size(thumbDiameter)
                    .clip(CircleShape)
                    .background(thumbFillColor)
                    .border(2.5.dp, thumbBorderColor, CircleShape)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(inactiveTrackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(activeTrackColor)
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun LiquidGlassBottomNav(
    activeTab: AppTab,
    glassEnabled: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val activeFill = if (isDark) FigmaColors.DarkTabActiveFill else FigmaColors.LightTabActiveFill
    val activeStroke = if (isDark) FigmaColors.DarkTabActiveStroke else FigmaColors.LightTabActiveStroke

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(35.dp),
        glassEnabled = glassEnabled,
        elevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    AppTab.HOME -> Icons.Rounded.Home
                    AppTab.PLAYER -> Icons.Rounded.MusicNote
                    AppTab.SEARCH -> Icons.Rounded.Search
                    AppTab.LIBRARY -> Icons.Rounded.LibraryMusic
                }
                val itemTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    animationSpec = tween(220),
                    label = "tab_tint_${tab.name}"
                )
                val pillFill by animateColorAsState(
                    targetValue = if (selected) activeFill else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tab_fill_${tab.name}"
                )
                val pillStroke by animateColorAsState(
                    targetValue = if (selected) activeStroke else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tab_stroke_${tab.name}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.06f else 1f,
                    animationSpec = tween(220),
                    label = "tab_scale_${tab.name}"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(pillFill)
                        .border(
                            width = 1.dp,
                            color = pillStroke,
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = itemTint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = itemTint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionDetailScreen(
    detail: CollectionDetail,
    currentSongId: Long?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    onBack: () -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlaySongAt: (Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onShowInfo: (Song) -> Unit,
    onHideFolder: ((String) -> Unit)? = null,
    onRemoveFromPlaylist: ((String, Long) -> Unit)? = null,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomContentPadding)
        ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircularIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                if (detail.folderPath != null && onHideFolder != null) {
                    GlassCircularIconButton(
                        icon = Icons.Rounded.FolderOff,
                        contentDescription = "Hide Folder",
                        onClick = { onHideFolder(detail.folderPath) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SongArtwork(
                    song = detail.songs.firstOrNull(),
                    bitmap = null,
                    size = 196.dp,
                    cornerRadius = 24.dp,
                    edgeFade = true
                )
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = detail.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                GlassCircularIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = { onPlayAll(true) },
                    size = 44.dp
                )
                Spacer(Modifier.width(10.dp))
                GlassCircularIconButton(
                    icon = Icons.Rounded.PlayArrow,
                    contentDescription = "Play All",
                    onClick = { onPlayAll(false) },
                    size = 48.dp,
                    containerColor = MaterialTheme.colorScheme.primary,
                    tint = Color.White
                )
            }

            Spacer(Modifier.height(14.dp))
        }

        itemsIndexed(detail.songs, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
            MusicTrackRow(
                song = song,
                isCurrent = currentSongId == song.id,
                isPlaying = isPlaying,
                isFavorite = song.id in favoriteIds,
                showPlayCircle = false,
                onClick = { onPlaySongAt(index) },
                onToggleFavorite = { onToggleFavorite(song.id) },
                onPlayNext = { onPlayNext(song) },
                onAddToQueue = { onAddToQueue(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onShowInfo = { onShowInfo(song) },
                onRemoveFromPlaylist = if (detail.userPlaylistId != null && onRemoveFromPlaylist != null) {
                    { onRemoveFromPlaylist(detail.userPlaylistId, song.id) }
                } else null
            )
        }
        }
    }
}

@Composable
fun FigmaSongListRow(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowInfo: () -> Unit,
    onHideFolder: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val numText = String.format(Locale.US, "%02d", index + 1)
    val dividerColor = if (isDark) FigmaColors.DarkDivider else FigmaColors.LightDivider

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 5.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = numText,
                style = com.aurawave.music.ui.theme.MonoNumericStyle,
                color = if (isCurrent) primary else secondary,
                modifier = Modifier.width(28.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) primary else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = song.artist,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatDuration(song.durationMs),
                style = com.aurawave.music.ui.theme.MonoNumericStyle,
                color = secondary
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, secondary.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                    .clickable { menuExpanded = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Track options",
                    tint = secondary,
                    modifier = Modifier.size(16.dp)
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Play Next") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        onClick = { menuExpanded = false; onPlayNext() }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                        onClick = { menuExpanded = false; onAddToQueue() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) "Remove from Liked Songs" else "Add to Liked Songs") },
                        leadingIcon = { Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) },
                        onClick = { menuExpanded = false; onToggleFavorite() }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        onClick = { menuExpanded = false; onAddToPlaylist() }
                    )
                    DropdownMenuItem(
                        text = { Text("Audio Track Details") },
                        leadingIcon = { Icon(Icons.Rounded.Info, null) },
                        onClick = { menuExpanded = false; onShowInfo() }
                    )
                    if (onHideFolder != null && song.folderPath.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Hide Folder") },
                            leadingIcon = { Icon(Icons.Rounded.FolderOff, null) },
                            onClick = { menuExpanded = false; onHideFolder() }
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = dividerColor)
    }
}

@Composable
fun TrackInfoDialog(song: Song, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio Track Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Title", song.title)
                InfoRow("Artist", song.artist)
                InfoRow("Album", song.album)
                InfoRow("Format", "${song.formatBadge} (${if (song.isLossless) "Lossless Hi-Res" else "Compressed"})")
                InfoRow("Bitrate", if (song.bitrateKbps > 0) "${song.bitrateKbps} kbps" else "Variable")
                InfoRow("Sample Rate", "${song.sampleRateHz} Hz")
                InfoRow("Duration", formatDuration(song.durationMs))
                InfoRow("File Size", formatFileSize(song.sizeBytes))
                InfoRow("Folder", song.folderPath.ifBlank { "Internal" })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    onAddToPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlists.isNotEmpty()) {
                    playlists.forEach { pl ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddToPlaylist(pl.id)
                                    onDismiss()
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(pl.name, fontWeight = FontWeight.Medium)
                                Text("${pl.songIds.size} songs", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Or new playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotBlank(),
                onClick = {
                    onCreateAndAdd(newName)
                    onDismiss()
                }
            ) {
                Text("Create & Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
