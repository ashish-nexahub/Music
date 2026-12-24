package com.aurawave.music

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aurawave.music.model.AppTab
import com.aurawave.music.model.LibrarySubTab
import com.aurawave.music.model.Song
import com.aurawave.music.ui.MusicViewModel
import com.aurawave.music.ui.components.AddToPlaylistDialog
import com.aurawave.music.ui.components.CollectionDetailScreen
import com.aurawave.music.ui.components.LiquidGlassBottomNav
import com.aurawave.music.ui.components.MiniPlayerBar
import com.aurawave.music.ui.components.MusicSplashOverlay
import com.aurawave.music.ui.components.TrackInfoDialog
import com.aurawave.music.ui.screens.EqualizerScreen
import com.aurawave.music.ui.screens.HomeScreen
import com.aurawave.music.ui.screens.LibraryScreen
import com.aurawave.music.ui.screens.NowPlayingSheet
import com.aurawave.music.ui.screens.SearchScreen
import com.aurawave.music.ui.screens.SettingsScreen
import com.aurawave.music.ui.theme.MusicAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val animatorScale = runCatching {
                Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            }.getOrDefault(1f)
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                if (animatorScale == 0f) {
                    splashScreenView.remove()
                } else {
                    val alpha = ObjectAnimator.ofFloat(splashScreenView, View.ALPHA, 1f, 0f)
                    val iconTarget = splashScreenView.iconView ?: splashScreenView
                    val scaleX = ObjectAnimator.ofFloat(iconTarget, View.SCALE_X, 1f, 1.06f)
                    val scaleY = ObjectAnimator.ofFloat(iconTarget, View.SCALE_Y, 1f, 1.06f)
                    AnimatorSet().apply {
                        playTogether(alpha, scaleX, scaleY)
                        duration = 260L
                        interpolator = DecelerateInterpolator()
                        addListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                splashScreenView.remove()
                            }
                        })
                        start()
                    }
                }
            }
        }
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            val permissionsToRequest = remember {
                buildList {
                    add(audioPermission)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val audioGranted = result[audioPermission] == true ||
                    ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED
                viewModel.onPermissionResult(audioGranted)
            }

            LaunchedEffect(Unit) {
                val granted = ContextCompat.checkSelfPermission(this@MainActivity, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.onPermissionResult(true)
                } else {
                    viewModel.onPermissionResult(false)
                    permissionLauncher.launch(permissionsToRequest)
                }
            }

            MusicAppTheme(themeMode = uiState.themeMode) {
                MusicAppRoot(
                    viewModel = viewModel,
                    onRequestPermission = { permissionLauncher.launch(permissionsToRequest) }
                )
            }
        }
    }
}

@Composable
private fun MusicAppRoot(
    viewModel: MusicViewModel,
    onRequestPermission: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val eqState by viewModel.equalizerState.collectAsState()
    val telemetry by viewModel.audioTelemetry.collectAsState()

    var infoSong by remember { mutableStateOf<Song?>(null) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusBanner, uiState.undoHiddenFolderPath) {
        val msg = uiState.statusBanner
        val undoFolder = uiState.undoHiddenFolderPath
        if (msg != null) {
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (undoFolder != null) "Undo" else null,
                duration = androidx.compose.material3.SnackbarDuration.Short
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed && undoFolder != null) {
                viewModel.unhideFolder(undoFolder)
            }
            viewModel.clearStatusBanner()
        }
    }

    val showMiniPlayer = uiState.currentSong != null &&
        uiState.activeTab != AppTab.PLAYER &&
        !uiState.showSettingsScreen &&
        !uiState.showEqualizerSheet
    val bottomPad = when {
        showMiniPlayer -> 182.dp
        uiState.activeTab == AppTab.PLAYER -> 106.dp
        else -> 110.dp
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showMiniPlayer) 168.dp else 94.dp)
                    )
                }
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                val tabAnimMs = if (uiState.reducedMotion) 0 else if (uiState.animationIntensity == com.aurawave.music.model.AnimationIntensity.SUBTLE) 200 else 280
                AnimatedContent(
                    targetState = uiState.openedCollection,
                    transitionSpec = {
                        if (tabAnimMs == 0) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (targetState != null) {
                            (slideInHorizontally(tween(tabAnimMs)) { it / 6 } +
                                fadeIn(tween(tabAnimMs)) +
                                scaleIn(initialScale = 0.98f, animationSpec = tween(tabAnimMs))) togetherWith
                                (fadeOut(tween((tabAnimMs * 0.7f).toInt())))
                        } else {
                            (fadeIn(tween(tabAnimMs))) togetherWith
                                (slideOutHorizontally(tween((tabAnimMs * 0.85f).toInt())) { it / 6 } +
                                    fadeOut(tween((tabAnimMs * 0.85f).toInt())))
                        }
                    },
                    contentKey = { detail -> detail?.let { "detail_${it.title}_${it.folderPath}_${it.userPlaylistId}" } ?: "root_tabs" },
                    label = "collection_detail_transition"
                ) { opened ->
                    if (opened != null) {
                        CollectionDetailScreen(
                            detail = opened,
                            currentSongId = uiState.currentSong?.id,
                            isPlaying = uiState.isPlaying,
                            favoriteIds = uiState.favoriteIds,
                            onBack = { viewModel.openCollection(null) },
                            onPlayAll = { shuffle ->
                                viewModel.playQueue(opened.songs, 0, opened.title, shuffle)
                            },
                            onPlaySongAt = { idx ->
                                viewModel.playQueue(opened.songs, idx, opened.title, false)
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlayNext = viewModel::addToQueueNext,
                            onAddToQueue = viewModel::appendToQueue,
                            onAddToPlaylist = { playlistTargetSong = it },
                            onShowInfo = { infoSong = it },
                            onHideFolder = viewModel::hideFolder,
                            onRemoveFromPlaylist = viewModel::removeSongFromPlaylist,
                            bottomContentPadding = bottomPad
                        )
                    } else {
                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                if (tabAnimMs == 0) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    val fromIdx = AppTab.entries.indexOf(initialState)
                                    val toIdx = AppTab.entries.indexOf(targetState)
                                    val forward = toIdx >= fromIdx
                                    (slideInHorizontally(tween(tabAnimMs)) { if (forward) it / 8 else -it / 8 } +
                                        fadeIn(tween(tabAnimMs)) +
                                        scaleIn(initialScale = 0.985f, animationSpec = tween(tabAnimMs))) togetherWith
                                        (slideOutHorizontally(tween((tabAnimMs * 0.8f).toInt())) { if (forward) -it / 10 else it / 10 } +
                                            fadeOut(tween((tabAnimMs * 0.8f).toInt())))
                                }
                            },
                            label = "main_tab_transition"
                        ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onOpenEqualizer = { viewModel.openEqualizerSheet(true) },
                                onOpenSettings = { viewModel.openSettingsScreen(true) },
                                onPlaySongs = viewModel::playQueue,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::addToQueueNext,
                                onAddToQueue = viewModel::appendToQueue,
                                onAddToPlaylist = { playlistTargetSong = it },
                                onShowInfo = { infoSong = it },
                                onHideFolder = viewModel::hideFolder,
                                onRequestPermission = onRequestPermission,
                                onGenerateDemoTracks = viewModel::generateDemoTracks,
                                bottomContentPadding = bottomPad
                            )

                            AppTab.PLAYER -> NowPlayingSheet(
                                uiState = uiState,
                                eqState = eqState,
                                telemetry = telemetry,
                                allPresets = viewModel.builtInPresets + uiState.customPresets,
                                bottomDockPadding = 98.dp,
                                onCollapse = { viewModel.setNowPlayingExpanded(false) },
                                onBrowseLibrary = { viewModel.selectTab(AppTab.HOME) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onPrevious = viewModel::skipPrevious,
                                onSeekTo = viewModel::seekTo,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSetSpeed = viewModel::setPlaybackSpeed,
                                onSetAppVolume = viewModel::setAppVolume,
                                onToggleMute = viewModel::toggleMute,
                                onStartSleepTimer = viewModel::startSleepTimer,
                                onStartEndOfTrackTimer = viewModel::startEndOfTrackSleepTimer,
                                onCancelSleepTimer = viewModel::cancelSleepTimer,
                                onSelectEqPreset = viewModel::selectEqPreset,
                                onOpenFullEqualizer = { viewModel.openEqualizerSheet(true) },
                                onOpenSettings = { viewModel.openSettingsScreen(true) },
                                onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                                onRemoveFromQueue = viewModel::removeFromQueue,
                                onMoveQueueItem = viewModel::moveQueueItem,
                                onSetDrivingMode = viewModel::setDrivingMode,
                                onToggleAmbientLighting = viewModel::setAmbientLightingEnabled
                            )

                            AppTab.SEARCH -> SearchScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::setSearchQuery,
                                onSelectCategoryFilter = viewModel::setHomeCategoryFilter,
                                onOpenSettings = { viewModel.openSettingsScreen(true) },
                                onPlaySongs = viewModel::playQueue,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::addToQueueNext,
                                onAddToQueue = viewModel::appendToQueue,
                                onAddToPlaylist = { playlistTargetSong = it },
                                onShowInfo = { infoSong = it },
                                onHideFolder = viewModel::hideFolder,
                                bottomContentPadding = bottomPad
                            )

                            AppTab.LIBRARY -> LibraryScreen(
                                uiState = uiState,
                                onSelectSubTab = viewModel::setLibrarySubTab,
                                onOpenLikedSongs = viewModel::openLikedSongsCollection,
                                onOpenSettings = { viewModel.openSettingsScreen(true) },
                                onSelectSort = viewModel::setSortOption,
                                onToggleFolderTreeMode = viewModel::toggleFolderTreeMode,
                                onNavigateTree = viewModel::navigateTreeTo,
                                onOpenFolder = viewModel::openFolder,
                                onOpenArtist = viewModel::openArtist,
                                onOpenPlaylist = viewModel::openPlaylist,
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onUnhideFolder = viewModel::unhideFolder,
                                onUnhideAllFolders = viewModel::unhideAllFolders,
                                onPlaySongs = viewModel::playQueue,
                                bottomContentPadding = bottomPad
                            )
                        }
                    }
                    }
                }
            }
        }

        // Floating Mini-Player + 4-Tab Liquid Glass Bottom Dock
        val sheetAnimMs = if (uiState.reducedMotion) 0 else if (uiState.animationIntensity == com.aurawave.music.model.AnimationIntensity.SUBTLE) 200 else 260
        AnimatedVisibility(
            visible = !uiState.showSettingsScreen && !uiState.showEqualizerSheet && !uiState.isDrivingMode,
            enter = fadeIn(tween(sheetAnimMs)),
            exit = fadeOut(tween((sheetAnimMs * 0.75f).toInt())),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = fadeIn(tween(sheetAnimMs)) + slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(sheetAnimMs)),
                    exit = fadeOut(tween((sheetAnimMs * 0.75f).toInt())) + slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween((sheetAnimMs * 0.75f).toInt()))
                ) {
                    uiState.currentSong?.let { activeSong ->
                        Column {
                            MiniPlayerBar(
                                song = activeSong,
                                albumArt = uiState.currentAlbumArt,
                                isPlaying = uiState.isPlaying,
                                positionMs = uiState.positionMs,
                                durationMs = uiState.durationMs,
                                glassEnabled = uiState.liquidGlassEnabled,
                                onExpand = { viewModel.setNowPlayingExpanded(true) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }

                LiquidGlassBottomNav(
                    activeTab = uiState.activeTab,
                    glassEnabled = uiState.liquidGlassEnabled,
                    onSelectTab = viewModel::selectTab
                )
            }
        }

        // Settings Screen Overlay (accessible via Settings button in Home, Search, Library, Player Options)
        AnimatedVisibility(
            visible = uiState.showSettingsScreen,
            enter = slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(sheetAnimMs)) + fadeIn(tween(sheetAnimMs)),
            exit = slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween((sheetAnimMs * 0.8f).toInt())) + fadeOut(tween((sheetAnimMs * 0.8f).toInt()))
        ) {
            SettingsScreen(
                uiState = uiState,
                eqState = eqState,
                telemetry = telemetry,
                allPresets = viewModel.builtInPresets + uiState.customPresets,
                onSelectTheme = viewModel::setThemeMode,
                onToggleLiquidGlass = viewModel::setLiquidGlassEnabled,
                onSelectPlayerBackground = viewModel::setPlayerBackgroundStyle,
                onSelectArtworkSize = viewModel::setArtworkSize,
                onToggleArtworkFade = viewModel::setArtworkEdgeFade,
                onToggleAmbientLighting = viewModel::setAmbientLightingEnabled,
                onSelectAnimationIntensity = viewModel::setAnimationIntensity,
                onToggleCrossfade = viewModel::setCrossfadeEnabled,
                onChangeCrossfadeSeconds = viewModel::setCrossfadeSeconds,
                onToggleGapless = viewModel::setGaplessPlayback,
                onCyclePlaybackMode = viewModel::cyclePlaybackMode,
                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                onToggleShakeToSkip = viewModel::setShakeToSkip,
                onOpenEqualizer = { viewModel.openEqualizerSheet(true) },
                onRescanLibrary = viewModel::refreshLibrary,
                onOpenFoldersTab = {
                    viewModel.openSettingsScreen(false)
                    viewModel.setLibrarySubTab(LibrarySubTab.FOLDERS)
                    viewModel.selectTab(AppTab.LIBRARY)
                },
                onSelectMinDuration = viewModel::setMinDurationSec,
                onUnhideFolder = viewModel::unhideFolder,
                onUnhideAllFolders = viewModel::unhideAllFolders,
                onTogglePreferEmbeddedArt = viewModel::setPreferEmbeddedArtwork,
                onSelectSortOption = viewModel::setSortOption,
                onGenerateDemoTracks = viewModel::generateDemoTracks,
                onCheckForUpdates = viewModel::checkForUpdates,
                onDownloadUpdate = viewModel::downloadUpdate,
                onInstallUpdate = viewModel::installDownloadedUpdate,
                onClose = { viewModel.openSettingsScreen(false) },
                bottomContentPadding = 28.dp
            )
        }

        // Full-Screen Equalizer & Audio Effects Overlay
        AnimatedVisibility(
            visible = uiState.showEqualizerSheet,
            enter = slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(sheetAnimMs)) + fadeIn(tween(sheetAnimMs)),
            exit = slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween((sheetAnimMs * 0.8f).toInt())) + fadeOut(tween((sheetAnimMs * 0.8f).toInt()))
        ) {
            EqualizerScreen(
                eqState = eqState,
                telemetry = telemetry,
                builtInPresets = viewModel.builtInPresets,
                customPresets = uiState.customPresets,
                onToggleEnabled = viewModel::setEqEnabled,
                onSelectPreset = viewModel::selectEqPreset,
                onSaveCustomPreset = viewModel::saveCustomPreset,
                onDeleteCustomPreset = viewModel::deleteCustomPreset,
                onBandLevelChange = viewModel::setEqBand,
                onBassBoostChange = viewModel::setBassBoost,
                onVirtualizerChange = viewModel::setVirtualizer,
                onLoudnessChange = viewModel::setLoudnessGain,
                onReverbChange = viewModel::setReverbMode,
                onPreAmpChange = viewModel::setPreAmpDb,
                onBalanceChange = viewModel::setBalance,
                onMonoToggle = viewModel::setMonoAudio,
                onNormalizeToggle = viewModel::setNormalizeVolume,
                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                bottomContentPadding = 24.dp,
                onClose = { viewModel.openEqualizerSheet(false) }
            )
        }

        // Animated Liquid Glass Music Splash Intro
        AnimatedVisibility(
            visible = uiState.showSplash,
            exit = fadeOut(tween(260))
        ) {
            MusicSplashOverlay(onTapSkip = viewModel::dismissSplash)
        }
    }
    }

    infoSong?.let { song ->
        TrackInfoDialog(song = song, onDismiss = { infoSong = null })
    }

    playlistTargetSong?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = uiState.playlists,
            onAddToPlaylist = { plId -> viewModel.addSongToPlaylist(plId, song) },
            onCreateAndAdd = { name -> viewModel.createPlaylist(name, song) },
            onDismiss = { playlistTargetSong = null }
        )
    }
}
