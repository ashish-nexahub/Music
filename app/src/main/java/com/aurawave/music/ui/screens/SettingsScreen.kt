package com.aurawave.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurawave.music.data.GitHubUpdateChecker
import com.aurawave.music.model.AnimationIntensity
import com.aurawave.music.model.AppUpdateState
import com.aurawave.music.model.ArtworkSizeOption
import com.aurawave.music.model.AudioTelemetrySnapshot
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.PlayerBackgroundStyle
import com.aurawave.music.model.SortOption
import com.aurawave.music.model.ThemeMode
import com.aurawave.music.ui.PlayerUiState
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.components.LiquidGlassSurface
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.MonoMetaStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: PlayerUiState,
    eqState: EqualizerState,
    telemetry: AudioTelemetrySnapshot,
    allPresets: List<EqualizerPreset>,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onSelectPlayerBackground: (PlayerBackgroundStyle) -> Unit,
    onSelectArtworkSize: (ArtworkSizeOption) -> Unit,
    onToggleArtworkFade: (Boolean) -> Unit,
    onToggleAmbientLighting: (Boolean) -> Unit,
    onSelectAnimationIntensity: (AnimationIntensity) -> Unit,
    onToggleCrossfade: (Boolean) -> Unit,
    onChangeCrossfadeSeconds: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onToggleShakeToSkip: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenFoldersTab: () -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onUnhideAllFolders: () -> Unit,
    onTogglePreferEmbeddedArt: (Boolean) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onGenerateDemoTracks: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onClose: () -> Unit,
    bottomContentPadding: Dp
) {
    val context = LocalContext.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    val activePresetName = remember(eqState.activePresetId, allPresets) {
        allPresets.find { it.id == eqState.activePresetId }?.name ?: "Custom"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground(ambientEnabled = uiState.ambientLightingEnabled)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircularIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        glassEnabled = uiState.liquidGlassEnabled,
                        size = 44.dp,
                        onClick = onClose
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "MUSIC  /  PREFERENCES",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Settings",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                    }
                }
            }

        // 1. APPEARANCE
        item {
            SettingsCategoryCard(
                icon = Icons.Rounded.Palette,
                title = "Appearance",
                subtitle = "Theme, Google Sans typography & Liquid Glass",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "Liquid Glass UI",
                    subtitle = "Translucent layered glass surfaces & highlights",
                    checked = uiState.liquidGlassEnabled,
                    onCheckedChange = onToggleLiquidGlass
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Typography", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Google Sans (SIL Open Font License)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Active", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // 2. PLAYER CUSTOMIZATION
        item {
            SettingsCategoryCard(
                icon = Icons.Rounded.Tune,
                title = "Player Customization",
                subtitle = "Now Playing artwork, ambient glow & animations",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                Text("Player Background Style", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerBackgroundStyle.entries.forEach { style ->
                        FilterChip(
                            selected = uiState.playerBackgroundStyle == style,
                            onClick = { onSelectPlayerBackground(style) },
                            label = { Text(style.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Album Artwork Size", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArtworkSizeOption.entries.forEach { size ->
                        FilterChip(
                            selected = uiState.artworkSize == size,
                            onClick = { onSelectArtworkSize(size) },
                            label = { Text(size.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "Artwork Soft Edge Fade",
                    subtitle = "Smooth feathered perimeter around Now Playing art",
                    checked = uiState.artworkEdgeFade,
                    onCheckedChange = onToggleArtworkFade
                )

                SettingsSwitchRow(
                    title = "Ambient Lighting",
                    subtitle = "Soft color glow extracted from current album art",
                    checked = uiState.ambientLightingEnabled,
                    onCheckedChange = onToggleAmbientLighting
                )

                Text("Animation Intensity", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimationIntensity.entries.forEach { intensity ->
                        FilterChip(
                            selected = uiState.animationIntensity == intensity,
                            onClick = { onSelectAnimationIntensity(intensity) },
                            label = { Text(intensity.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. PLAYBACK
        item {
            SettingsCategoryCard(
                icon = Icons.Rounded.PlayCircle,
                title = "Playback",
                subtitle = "True overlapping crossfade, gapless & controls",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                SettingsSwitchRow(
                    title = "Crossfade Playback",
                    subtitle = if (eqState.crossfadeEnabled) {
                        "Dual-player equal-power overlap (${eqState.crossfadeSeconds}s)"
                    } else {
                        "Overlaps end of current track with next track"
                    },
                    checked = eqState.crossfadeEnabled,
                    onCheckedChange = onToggleCrossfade
                )

                if (eqState.crossfadeEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Crossfade Duration", style = MaterialTheme.typography.bodyMedium)
                        Text("${eqState.crossfadeSeconds}s", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = eqState.crossfadeSeconds.toFloat(),
                        onValueChange = { onChangeCrossfadeSeconds(it.roundToInt()) },
                        valueRange = 1f..12f
                    )
                }

                SettingsSwitchRow(
                    title = "Gapless Playback",
                    subtitle = "Zero-silence transitions for live albums & classical tracks",
                    checked = eqState.gaplessPlayback,
                    onCheckedChange = onToggleGapless
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Playback Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Cycle between Normal, Shuffle, Repeat All & Repeat One",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    FilterChip(
                        selected = uiState.playbackMode != com.aurawave.music.model.PlaybackMode.NORMAL,
                        onClick = onCyclePlaybackMode,
                        label = { Text(uiState.playbackMode.label) }
                    )
                }

                Text("Playback Speed (${String.format(Locale.US, "%.2gx", uiState.playbackSpeed)})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                        FilterChip(
                            selected = kotlin.math.abs(uiState.playbackSpeed - sp) < 0.03f,
                            onClick = { onSetPlaybackSpeed(sp) },
                            label = { Text("${sp}x") }
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "Shake to Skip Track",
                    subtitle = "Firm shake skips to next song while playing",
                    checked = uiState.shakeToSkipEnabled,
                    onCheckedChange = onToggleShakeToSkip
                )
            }
        }

        // 4. AUDIO (Equalizer, Output Info, Honest Dolby Atmos Check)
        item {
            SettingsCategoryCard(
                icon = Icons.Rounded.GraphicEq,
                title = "Audio",
                subtitle = "Engine quality, equalizer & Dolby Atmos compatibility",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                        .clickable(onClick = onOpenEqualizer)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.HighQuality, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & Audio Effects", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (eqState.enabled) "$activePresetName • Bass ${eqState.bassBoostStrength / 10}%"
                            else "Bypassed (Direct Audio)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Audio Pipeline", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${if (telemetry.isFloatPipeline) "32-bit Float DSP" else "16-bit PCM"} • ${telemetry.sampleRateHz / 1000f} kHz",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active Output", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        uiState.dolbyAtmosStatus.detectedOutputSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Rounded.Speaker,
                        contentDescription = null,
                        tint = if (uiState.dolbyAtmosStatus.isNativeDolbySupported) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (uiState.dolbyAtmosStatus.isNativeDolbySupported) {
                                "Dolby Atmos: Supported on Device"
                            } else {
                                "Dolby Atmos: Not Available"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = uiState.dolbyAtmosStatus.detailMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 5. LIBRARY
        item {
            SettingsCategoryCard(
                icon = Icons.Rounded.LibraryMusic,
                title = "Library",
                subtitle = "Local scanning, folders, artwork & sorting",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onRescanLibrary, modifier = Modifier.weight(1f)) {
                        Text("Scan Music")
                    }
                    OutlinedButton(onClick = onOpenFoldersTab, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Folders (${uiState.folders.size})")
                    }
                }

                Text("Hide Clips Shorter Than", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                        FilterChip(
                            selected = uiState.minDurationSec == sec,
                            onClick = { onSelectMinDuration(sec) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "Prefer Embedded Album Artwork",
                    subtitle = "Read artwork embedded inside audio tags",
                    checked = uiState.preferEmbeddedArtwork,
                    onCheckedChange = onTogglePreferEmbeddedArt
                )

                Text("Default Sort Order", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = uiState.sortOption == opt,
                            onClick = { onSelectSortOption(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.FolderOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Hidden Folders (${uiState.hiddenFolders.size})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (uiState.hiddenFolders.size > 1) {
                        TextButton(onClick = onUnhideAllFolders) {
                            Text("Restore All")
                        }
                    }
                }

                if (uiState.hiddenFolders.isEmpty()) {
                    Text(
                        text = "No folders hidden right now. Hide any folder in Library -> Folders or its options menu; restore them here anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.hiddenFolders.sorted().forEach { folder ->
                            val folderName = folder.trimEnd('/').substringAfterLast('/').ifBlank { folder }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = folderName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = folder,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(onClick = { onUnhideFolder(folder) }) {
                                        Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onGenerateDemoTracks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Load Studio Demo WAV Tracks")
                }
            }
        }

        // 6. ABOUT
        item {
            val installedVersion = remember {
                runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull() ?: "1.0.0"
            }
            SettingsCategoryCard(
                icon = Icons.Rounded.Info,
                title = "About",
                subtitle = "Updates, version, licenses & privacy",
                glassEnabled = uiState.liquidGlassEnabled
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Application", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Music v$installedVersion", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }

                // GitHub Release Updater Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "GitHub Updates",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        when (val upd = uiState.appUpdateState) {
                            AppUpdateState.Idle -> {
                                Text(
                                    text = "Check ashish-nexahub/Music releases on GitHub for new signed APK updates.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Check for Updates")
                                }
                            }
                            AppUpdateState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Checking GitHub releases...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is AppUpdateState.UpToDate -> {
                                Text(
                                    text = "You're up to date (Music v${upd.currentVersion}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Check Again")
                                }
                            }
                            is AppUpdateState.Available -> {
                                val sizeLabel = if (upd.fileSizeBytes > 0L) {
                                    String.format(Locale.US, " (%.1f MB)", upd.fileSizeBytes / (1024f * 1024f))
                                } else ""
                                Text(
                                    text = "New Version Available: v${upd.latestVersion}$sizeLabel",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = upd.releaseNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Button(
                                    onClick = onDownloadUpdate,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download & Install Update")
                                }
                            }
                            is AppUpdateState.Downloading -> {
                                val pct = (upd.progressFraction * 100f).roundToInt()
                                Text(
                                    text = "Downloading v${upd.latestVersion}... $pct%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                LinearProgressIndicator(
                                    progress = { upd.progressFraction.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is AppUpdateState.ReadyToInstall -> {
                                Text(
                                    text = "v${upd.latestVersion} downloaded and ready to install.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                Button(
                                    onClick = onInstallUpdate,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.InstallMobile, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Install APK")
                                }
                            }
                            is AppUpdateState.Error -> {
                                Text(
                                    text = upd.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onCheckForUpdates,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Retry")
                                    }
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.RELEASES_PAGE_URL))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("GitHub Page")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showLicensesDialog = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Open-Source Licenses", style = MaterialTheme.typography.bodyLarge)
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showPrivacyDialog = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Privacy Information", style = MaterialTheme.typography.bodyLarge)
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        }
    }

    if (showLicensesDialog) {
        val oflText = remember {
            runCatching {
                context.assets.open("licenses/google_sans_ofl.txt").bufferedReader().use { it.readText() }
            }.getOrDefault("Google Sans — SIL Open Font License v1.1\nAndroidX Media3 & Jetpack Compose — Apache License 2.0")
        }
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "• Google Sans Variable Font (SIL Open Font License v1.1)\n" +
                            "• AndroidX Media3 ExoPlayer & Session (Apache 2.0)\n" +
                            "• Jetpack Compose & Material 3 (Apache 2.0)\n",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text(oflText, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Information") },
            text = {
                Text(
                    "Music plays and scans your audio library 100% offline with zero telemetry, ads, or background tracking. Network access is used solely when you explicitly tap Check for Updates or Download Update in Settings to fetch public releases from GitHub (ashish-nexahub/Music).",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }
    }
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    glassEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassEnabled = glassEnabled,
        elevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
