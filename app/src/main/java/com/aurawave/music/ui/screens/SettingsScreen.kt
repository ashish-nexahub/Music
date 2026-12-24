package com.aurawave.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Color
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
    var showPlayerStyleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAudioEngineDialog by remember { mutableStateOf(false) }
    var showLibraryOptionsDialog by remember { mutableStateOf(false) }
    var showHiddenFoldersDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    val activePresetName = remember(eqState.activePresetId, allPresets) {
        allPresets.find { it.id == eqState.activePresetId }?.name ?: "Custom"
    }
    val installedVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            FigmaAmbientBackground(ambientEnabled = uiState.ambientLightingEnabled)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp)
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

                // GROUP 1: APPEARANCE
                item {
                    SettingsGroupBlock(title = "APPEARANCE", glassEnabled = uiState.liquidGlassEnabled) {
                        SettingsActionRow(
                            icon = if (uiState.themeMode == ThemeMode.DARK) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            title = "Theme",
                            subtitle = "${uiState.themeMode.label} • Google Sans",
                            trailingContent = {
                                SettingsStatePillButton(
                                    label = uiState.themeMode.label,
                                    enabled = uiState.themeMode == ThemeMode.DARK,
                                    onClick = {
                                        val next = if (uiState.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                        onSelectTheme(next)
                                    }
                                )
                            },
                            onClick = {
                                val next = if (uiState.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                onSelectTheme(next)
                            }
                        )
                        GroupRowDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Ambient Light",
                            subtitle = if (uiState.ambientLightingEnabled) {
                                "YouTube-style color glow active behind artwork"
                            } else {
                                "Ambient glow disabled on player & screens"
                            },
                            trailingContent = {
                                SettingsStatePillButton(
                                    label = if (uiState.ambientLightingEnabled) "Enabled" else "Disabled",
                                    enabled = uiState.ambientLightingEnabled,
                                    onClick = { onToggleAmbientLighting(!uiState.ambientLightingEnabled) }
                                )
                            },
                            onClick = { onToggleAmbientLighting(!uiState.ambientLightingEnabled) }
                        )
                        GroupRowDivider()
                        SettingsSwitchItemRow(
                            icon = Icons.Rounded.Layers,
                            title = "Liquid Glass UI",
                            subtitle = "Translucent surfaces & soft highlights",
                            checked = uiState.liquidGlassEnabled,
                            onCheckedChange = onToggleLiquidGlass
                        )
                        GroupRowDivider()
                        val fadeLabel = if (uiState.artworkEdgeFade) "Soft Fade" else "Sharp Edge"
                        SettingsNavRow(
                            icon = Icons.Rounded.Palette,
                            title = "Player Appearance",
                            valueSummary = "${uiState.artworkSize.label} • $fadeLabel • ${uiState.animationIntensity.label}",
                            onClick = { showPlayerStyleDialog = true }
                        )
                    }
                }

                // GROUP 2: AUDIO & PLAYBACK
                item {
                    SettingsGroupBlock(title = "AUDIO & PLAYBACK", glassEnabled = uiState.liquidGlassEnabled) {
                        SettingsNavRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Equalizer & Effects",
                            valueSummary = if (eqState.enabled) {
                                "$activePresetName • Bass ${eqState.bassBoostStrength / 10}%"
                            } else {
                                "Bypassed (Direct Audio)"
                            },
                            onClick = onOpenEqualizer
                        )
                        GroupRowDivider()
                        SettingsSwitchItemRow(
                            icon = Icons.Rounded.Tune,
                            title = "Crossfade Playback",
                            subtitle = if (eqState.crossfadeEnabled) "Overlap tracks for ${eqState.crossfadeSeconds}s" else "Smooth overlap between tracks",
                            checked = eqState.crossfadeEnabled,
                            onCheckedChange = onToggleCrossfade
                        )
                        if (eqState.crossfadeEnabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Duration", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${eqState.crossfadeSeconds}s", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = eqState.crossfadeSeconds.toFloat(),
                                    onValueChange = { onChangeCrossfadeSeconds(it.roundToInt()) },
                                    valueRange = 1f..12f
                                )
                            }
                        }
                        GroupRowDivider()
                        SettingsSwitchItemRow(
                            icon = Icons.Rounded.PlayCircle,
                            title = "Gapless Playback",
                            subtitle = "Zero silence between continuous tracks",
                            checked = eqState.gaplessPlayback,
                            onCheckedChange = onToggleGapless
                        )
                        GroupRowDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Speed,
                            title = "Playback Mode & Speed",
                            subtitle = "${uiState.playbackMode.label} • ${String.format(Locale.US, "%.2gx", uiState.playbackSpeed)}",
                            trailingContent = {
                                SettingsStatePillButton(
                                    label = uiState.playbackMode.label,
                                    enabled = uiState.playbackMode != com.aurawave.music.model.PlaybackMode.NORMAL,
                                    onClick = onCyclePlaybackMode
                                )
                            },
                            onClick = { showSpeedDialog = true }
                        )
                        GroupRowDivider()
                        SettingsSwitchItemRow(
                            icon = Icons.Rounded.Sensors,
                            title = "Shake to Skip",
                            subtitle = "Firm shake skips to next song",
                            checked = uiState.shakeToSkipEnabled,
                            onCheckedChange = onToggleShakeToSkip
                        )
                        GroupRowDivider()
                        val pipelineLabel = if (telemetry.isFloatPipeline) "32-bit Float DSP" else "High-Res PCM"
                        SettingsNavRow(
                            icon = Icons.Rounded.HighQuality,
                            title = "Audio Engine & Dolby Atmos",
                            valueSummary = "$pipelineLabel • ${uiState.dolbyAtmosStatus.detectedOutputSummary}",
                            onClick = { showAudioEngineDialog = true }
                        )
                    }
                }

                // GROUP 3: LIBRARY & FOLDERS
                item {
                    SettingsGroupBlock(title = "LIBRARY & FOLDERS", glassEnabled = uiState.liquidGlassEnabled) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Refresh,
                            title = "Scan Local Music",
                            subtitle = "${uiState.allSongs.size} songs across ${uiState.folders.size} folders",
                            trailingContent = {
                                SettingsStatePillButton(
                                    label = "Scan",
                                    enabled = true,
                                    onClick = onRescanLibrary
                                )
                            },
                            onClick = onRescanLibrary
                        )
                        GroupRowDivider()
                        SettingsNavRow(
                            icon = Icons.Rounded.Folder,
                            title = "Browse Music Folders",
                            valueSummary = "${uiState.folders.size} visible folders",
                            onClick = onOpenFoldersTab
                        )
                        GroupRowDivider()
                        SettingsNavRow(
                            icon = Icons.Rounded.FolderOff,
                            title = "Hidden Folders",
                            valueSummary = if (uiState.hiddenFolders.isEmpty()) {
                                "None hidden — tap to view info"
                            } else {
                                "${uiState.hiddenFolders.size} hidden — tap to restore"
                            },
                            onClick = { showHiddenFoldersDialog = true }
                        )
                        GroupRowDivider()
                        val durLabel = if (uiState.minDurationSec == 0) "Off" else "${uiState.minDurationSec}s"
                        SettingsNavRow(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "Filter, Sort & Demo Tracks",
                            valueSummary = "Skip < $durLabel • ${uiState.sortOption.label}",
                            onClick = { showLibraryOptionsDialog = true }
                        )
                    }
                }

                // GROUP 4: UPDATES & ABOUT
                item {
                    SettingsGroupBlock(title = "UPDATES & ABOUT", glassEnabled = uiState.liquidGlassEnabled) {
                        GitHubUpdateGroupRow(
                            updateState = uiState.appUpdateState,
                            installedVersion = installedVersion,
                            onCheckForUpdates = onCheckForUpdates,
                            onDownloadUpdate = onDownloadUpdate,
                            onInstallUpdate = onInstallUpdate,
                            onOpenReleasesPage = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.RELEASES_PAGE_URL))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        )
                        GroupRowDivider()
                        SettingsNavRow(
                            icon = Icons.Rounded.Info,
                            title = "Open-Source Licenses",
                            valueSummary = "Music v$installedVersion • SIL OFL & Apache 2.0",
                            onClick = { showLicensesDialog = true }
                        )
                        GroupRowDivider()
                        SettingsNavRow(
                            icon = Icons.Rounded.Lock,
                            title = "Privacy Information",
                            valueSummary = "Offline playback & user-only update checks",
                            onClick = { showPrivacyDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showPlayerStyleDialog) {
        AlertDialog(
            onDismissRequest = { showPlayerStyleDialog = false },
            title = { Text("Player Appearance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Background Style", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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
                    Text("Album Artwork Size", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArtworkSizeOption.entries.forEach { sz ->
                            FilterChip(
                                selected = uiState.artworkSize == sz,
                                onClick = { onSelectArtworkSize(sz) },
                                label = { Text(sz.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Artwork Soft Edge Fade", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = uiState.artworkEdgeFade, onCheckedChange = onToggleArtworkFade)
                    }
                    Text("Animation Intensity", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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
            },
            confirmButton = {
                TextButton(onClick = { showPlayerStyleDialog = false }) { Text("Done") }
            }
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Mode & Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mode", style = MaterialTheme.typography.bodyLarge)
                        FilterChip(
                            selected = uiState.playbackMode != com.aurawave.music.model.PlaybackMode.NORMAL,
                            onClick = onCyclePlaybackMode,
                            label = { Text(uiState.playbackMode.label) }
                        )
                    }
                    Text("Speed (${String.format(Locale.US, "%.2gx", uiState.playbackSpeed)})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                            FilterChip(
                                selected = kotlin.math.abs(uiState.playbackSpeed - sp) < 0.03f,
                                onClick = { onSetPlaybackSpeed(sp) },
                                label = { Text("${sp}x") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Done") }
            }
        )
    }

    if (showAudioEngineDialog) {
        AlertDialog(
            onDismissRequest = { showAudioEngineDialog = false },
            title = { Text("Audio Engine & Dolby Atmos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Audio Pipeline", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${if (telemetry.isFloatPipeline) "32-bit Float DSP" else "High-Res PCM"} • ${telemetry.sampleRateHz / 1000f} kHz",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Active Output", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(uiState.dolbyAtmosStatus.detectedOutputSummary, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Speaker,
                            null,
                            tint = if (uiState.dolbyAtmosStatus.isNativeDolbySupported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (uiState.dolbyAtmosStatus.isNativeDolbySupported) "Dolby Atmos: Supported" else "Dolby Atmos: Not Available",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = uiState.dolbyAtmosStatus.detailMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioEngineDialog = false }) { Text("Close") }
            }
        )
    }

    if (showHiddenFoldersDialog) {
        val sortedHidden = remember(uiState.hiddenFolders) { uiState.hiddenFolders.sorted() }
        AlertDialog(
            onDismissRequest = { showHiddenFoldersDialog = false },
            title = { Text("Hidden Folders (${sortedHidden.size})") },
            text = {
                if (sortedHidden.isEmpty()) {
                    Text(
                        "No folders are hidden right now. Hide any folder in Library -> Folders to exclude it; restore it anytime from here or Library.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sortedHidden.forEach { folder ->
                            val folderName = folder.trimEnd('/').substringAfterLast('/').ifBlank { folder }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(folderName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(folder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { onUnhideFolder(folder) }) {
                                    Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (sortedHidden.size > 1) {
                    TextButton(onClick = {
                        onUnhideAllFolders()
                        showHiddenFoldersDialog = false
                    }) { Text("Restore All") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHiddenFoldersDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLibraryOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showLibraryOptionsDialog = false },
            title = { Text("Library Filters & Demos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Hide Clips Shorter Than", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                            FilterChip(
                                selected = uiState.minDurationSec == sec,
                                onClick = { onSelectMinDuration(sec) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Prefer Embedded Art", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = uiState.preferEmbeddedArtwork, onCheckedChange = onTogglePreferEmbeddedArt)
                    }
                    Text("Default Sort Order", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SortOption.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { opt ->
                                    FilterChip(
                                        selected = uiState.sortOption == opt,
                                        onClick = { onSelectSortOption(opt) },
                                        label = { Text(opt.label) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onGenerateDemoTracks()
                            showLibraryOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Load Studio Demo WAV Tracks")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLibraryOptionsDialog = false }) { Text("Done") }
            }
        )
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

@Composable
private fun SettingsGroupBlock(
    title: String,
    glassEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MonoMetaStyle.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        LiquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            glassEnabled = glassEnabled,
            elevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun GroupRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsRowIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsStatePillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bg = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingContent: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsRowIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingContent()
    }
}

@Composable
private fun SettingsSwitchItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingsActionRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
        onClick = { onCheckedChange(!checked) }
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    valueSummary: String,
    onClick: () -> Unit
) {
    SettingsActionRow(
        icon = icon,
        title = title,
        subtitle = valueSummary,
        trailingContent = {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onClick
    )
}

@Composable
private fun GitHubUpdateGroupRow(
    updateState: AppUpdateState,
    installedVersion: String,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenReleasesPage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsRowIcon(Icons.Rounded.SystemUpdate)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Check for Updates", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                val statusSub = when (updateState) {
                    AppUpdateState.Idle -> "GitHub Releases • Current v$installedVersion"
                    AppUpdateState.Checking -> "Checking GitHub releases..."
                    is AppUpdateState.UpToDate -> "Up to date (v${updateState.currentVersion})"
                    is AppUpdateState.Available -> "Update v${updateState.latestVersion} available"
                    is AppUpdateState.Downloading -> "Downloading v${updateState.latestVersion}... ${(updateState.progressFraction * 100f).roundToInt()}%"
                    is AppUpdateState.ReadyToInstall -> "v${updateState.latestVersion} ready to install"
                    is AppUpdateState.Error -> updateState.message
                }
                Text(
                    text = statusSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (updateState) {
                        is AppUpdateState.Error -> MaterialTheme.colorScheme.error
                        is AppUpdateState.Available, is AppUpdateState.ReadyToInstall, is AppUpdateState.UpToDate -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when (updateState) {
                AppUpdateState.Checking -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                AppUpdateState.Idle, is AppUpdateState.UpToDate -> {
                    SettingsStatePillButton(label = "Check", enabled = true, onClick = onCheckForUpdates)
                }
                is AppUpdateState.Error -> {
                    SettingsStatePillButton(label = "Retry", enabled = true, onClick = onCheckForUpdates)
                }
                else -> Unit
            }
        }

        if (updateState is AppUpdateState.Available) {
            Button(onClick = onDownloadUpdate, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Download v${updateState.latestVersion}")
            }
        } else if (updateState is AppUpdateState.Downloading) {
            LinearProgressIndicator(
                progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        } else if (updateState is AppUpdateState.ReadyToInstall) {
            Button(onClick = onInstallUpdate, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.InstallMobile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Install APK")
            }
        } else if (updateState is AppUpdateState.Error) {
            TextButton(onClick = onOpenReleasesPage) {
                Text("Open GitHub Releases Page")
            }
        }
    }
}
