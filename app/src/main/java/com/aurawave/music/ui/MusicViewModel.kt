package com.aurawave.music.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aurawave.music.audio.AudioEngineHolder
import com.aurawave.music.audio.DemoTrackGenerator
import com.aurawave.music.audio.DolbyAtmosInspector
import com.aurawave.music.audio.PlaybackService
import com.aurawave.music.data.GitHubUpdateChecker
import com.aurawave.music.data.LocalDataStore
import com.aurawave.music.data.MusicRepository
import com.aurawave.music.model.AnimationIntensity
import com.aurawave.music.model.AppTab
import com.aurawave.music.model.AppUpdateState
import com.aurawave.music.model.ArtistGroup
import com.aurawave.music.model.ArtworkSizeOption
import com.aurawave.music.model.AudioTelemetrySnapshot
import com.aurawave.music.model.DolbyAtmosStatus
import com.aurawave.music.model.DynamicArtPalette
import com.aurawave.music.model.EqualizerPreset
import com.aurawave.music.model.EqualizerState
import com.aurawave.music.model.HomeCategoryFilter
import com.aurawave.music.model.LibrarySubTab
import com.aurawave.music.model.MusicFolder
import com.aurawave.music.model.PlaybackMode
import com.aurawave.music.model.PlayerBackgroundStyle
import com.aurawave.music.model.Playlist
import com.aurawave.music.model.QueueOrderUtils
import com.aurawave.music.model.ReverbMode
import com.aurawave.music.model.SleepTimerState
import com.aurawave.music.model.Song
import com.aurawave.music.model.SortOption
import com.aurawave.music.model.ThemeMode
import com.aurawave.music.ui.theme.AlbumArtColorExtractor
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.sqrt

data class CollectionDetail(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val folderPath: String? = null,
    val userPlaylistId: String? = null
)

data class PlayerUiState(
    val showSplash: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
    val activeTab: AppTab = AppTab.HOME,
    val previousTab: AppTab = AppTab.HOME,
    val homeCategoryFilter: HomeCategoryFilter = HomeCategoryFilter.ALL,
    val librarySubTab: LibrarySubTab = LibrarySubTab.ALL,
    val openedCollection: CollectionDetail? = null,
    val showEqualizerSheet: Boolean = false,
    val showSettingsScreen: Boolean = false,

    val allSongs: List<Song> = emptyList(),
    val filteredSongs: List<Song> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val folderTreeMode: Boolean = false,
    val currentTreePath: String = "",
    val hiddenFolders: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val recentIds: List<Long> = emptyList(),
    val playCounts: Map<Long, Int> = emptyMap(),
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.TITLE,
    val minDurationSec: Int = 15,
    val isScanning: Boolean = false,
    val hasAudioPermission: Boolean = false,

    // Playback state
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val currentSong: Song? = null,
    val currentAlbumArt: Bitmap? = null,
    val artPalette: DynamicArtPalette = DynamicArtPalette(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackMode: PlaybackMode = PlaybackMode.NORMAL,
    val appVolume: Float = 1.0f,
    val isMuted: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val playingFromLabel: String = "Music",

    // Unique features
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val isNowPlayingExpanded: Boolean = false,
    val isDrivingMode: Boolean = false,
    val shakeToSkipEnabled: Boolean = false,
    val reducedMotion: Boolean = false,

    // Appearance & Customization (Light / Dark only + Liquid Glass + Ambient Lighting)
    val themeMode: ThemeMode = ThemeMode.DARK,
    val liquidGlassEnabled: Boolean = true,
    val ambientLightingEnabled: Boolean = true,
    val artworkEdgeFade: Boolean = true,
    val preferEmbeddedArtwork: Boolean = true,
    val playerBackgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.AMBIENT_GRADIENT,
    val artworkSize: ArtworkSizeOption = ArtworkSizeOption.LARGE,
    val animationIntensity: AnimationIntensity = AnimationIntensity.BALANCED,
    val dolbyAtmosStatus: DolbyAtmosStatus = DolbyAtmosStatus(),
    val customPresets: List<EqualizerPreset> = emptyList(),
    val undoHiddenFolderPath: String? = null,
    val appUpdateState: AppUpdateState = AppUpdateState.Idle,
    val statusBanner: String? = null
)

class MusicViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val appContext = application.applicationContext
    private val repository = MusicRepository(appContext)
    private val store = LocalDataStore(appContext)

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            favoriteIds = store.loadFavorites(),
            recentIds = store.loadRecentIds(),
            playCounts = store.loadPlayCounts(),
            playlists = store.loadPlaylists(),
            hiddenFolders = store.loadHiddenFolders(),
            minDurationSec = store.loadMinDurationSec(),
            sortOption = store.loadSortOption(),
            themeMode = store.loadThemeMode(),
            liquidGlassEnabled = store.loadLiquidGlassEnabled(),
            ambientLightingEnabled = store.loadAmbientLightingEnabled(),
            artworkEdgeFade = store.loadArtworkEdgeFade(),
            preferEmbeddedArtwork = store.loadPreferEmbeddedArt(),
            playerBackgroundStyle = store.loadPlayerBackgroundStyle(),
            artworkSize = store.loadArtworkSize(),
            animationIntensity = store.loadAnimationIntensity(),
            shakeToSkipEnabled = store.loadShakeToSkip(),
            customPresets = store.loadCustomPresets()
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    val equalizerState: StateFlow<EqualizerState> = AudioEngineHolder.equalizerState
    val builtInPresets: List<EqualizerPreset> get() = AudioEngineHolder.effectController.builtInPresets

    private val _telemetryState = MutableStateFlow(AudioTelemetrySnapshot())
    val audioTelemetry: StateFlow<AudioTelemetrySnapshot> = _telemetryState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastShakeTimestampMs = 0L
    private var preMuteVolume = 1.0f

    private val sensorManager by lazy {
        appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    init {
        AudioEngineHolder.updateEqualizerState(store.loadEqualizerState())
        connectMediaController()
        inspectAudioHardware()
        observeExternalTrack()
        if (_uiState.value.shakeToSkipEnabled) {
            registerShakeSensor()
        }
        val animatorScale = runCatching {
            Settings.Global.getFloat(
                appContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || animatorScale == 0f) {
            _uiState.update { it.copy(showSplash = false, reducedMotion = animatorScale == 0f) }
        } else {
            _uiState.update { it.copy(reducedMotion = false) }
            viewModelScope.launch {
                delay(480L)
                _uiState.update { it.copy(showSplash = false) }
            }
        }
    }

    private fun inspectAudioHardware() {
        viewModelScope.launch(Dispatchers.IO) {
            val status = DolbyAtmosInspector.inspect(appContext)
            _uiState.update { it.copy(dolbyAtmosStatus = status) }
        }
    }

    private fun observeExternalTrack() {
        viewModelScope.launch {
            AudioEngineHolder.externalQueue.collect { extQueue ->
                val extSong = extQueue.firstOrNull() ?: return@collect
                val activeIdx = (mediaController?.currentMediaItemIndex ?: 0).coerceIn(0, extQueue.lastIndex)
                val activeSong = extQueue.getOrNull(activeIdx) ?: extSong
                _uiState.update { state ->
                    if (state.queue != extQueue || state.currentSong?.uri != activeSong.uri) {
                        state.copy(
                            queue = extQueue,
                            currentIndex = activeIdx,
                            currentSong = activeSong,
                            playingFromLabel = "External Audio"
                        )
                    } else state
                }
                onTrackStarted(activeSong, recordStats = false)
            }
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    private fun connectMediaController() {
        viewModelScope.launch {
            try {
                val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
                val future = MediaController.Builder(appContext, token).buildAsync()
                controllerFuture = future
                val controller = future.await()
                mediaController = controller
                setupPlayerListener(controller)
                syncControllerState(controller)
                startPositionTicker()
            } catch (_: Throwable) {
            }
        }
    }

    private fun setupPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.update {
                    it.copy(
                        durationMs = controller.duration.coerceAtLeast(0L),
                        positionMs = controller.currentPosition.coerceAtLeast(0L)
                    )
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val sleep = _uiState.value.sleepTimer
                if (sleep.active && sleep.endOfTrackMode && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    controller.pause()
                    cancelSleepTimer()
                    _uiState.update { it.copy(statusBanner = "Sleep timer paused after track ended") }
                }

                val idx = controller.currentMediaItemIndex
                val queue = _uiState.value.queue
                val song = queue.getOrNull(idx)
                _uiState.update {
                    it.copy(
                        currentIndex = idx,
                        currentSong = song ?: it.currentSong,
                        durationMs = controller.duration.coerceAtLeast(song?.durationMs ?: 0L),
                        positionMs = 0L
                    )
                }
                if (song != null) {
                    onTrackStarted(song, recordStats = true)
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update {
                    it.copy(
                        shuffleEnabled = shuffleModeEnabled,
                        playbackMode = PlaybackMode.fromPlayerState(shuffleModeEnabled, it.repeatMode)
                    )
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update {
                    it.copy(
                        repeatMode = repeatMode,
                        playbackMode = PlaybackMode.fromPlayerState(it.shuffleEnabled, repeatMode)
                    )
                }
            }
        })
    }

    private fun syncControllerState(controller: MediaController) {
        val extQueue = AudioEngineHolder.externalQueue.value
        val hasActiveMedia = controller.mediaItemCount > 0
        val currentIdx = controller.currentMediaItemIndex
        val currentMeta = controller.currentMediaItem?.mediaMetadata
        val resolvedQueue = if (_uiState.value.queue.isEmpty() && extQueue.isNotEmpty()) {
            extQueue
        } else {
            _uiState.value.queue
        }
        val resolvedIdx = if (resolvedQueue.isNotEmpty() && currentIdx in resolvedQueue.indices) {
            currentIdx
        } else if (resolvedQueue.isNotEmpty()) 0 else -1

        val resolvedSong = _uiState.value.currentSong
            ?: extQueue.getOrNull(currentIdx.coerceAtLeast(0))
            ?: extQueue.firstOrNull()
            ?: if (hasActiveMedia) {
                Song(
                    id = -1L,
                    title = currentMeta?.title?.toString() ?: "Audio Track",
                    artist = currentMeta?.artist?.toString() ?: "Local Audio",
                    album = currentMeta?.albumTitle?.toString() ?: "Playing",
                    albumId = -1L,
                    durationMs = controller.duration.coerceAtLeast(0L),
                    sizeBytes = 0L,
                    dateAddedSec = 0L,
                    uri = controller.currentMediaItem?.localConfiguration?.uri ?: android.net.Uri.EMPTY,
                    filePath = "",
                    folderPath = "",
                    folderName = "External",
                    mimeType = "audio/*"
                )
            } else null

        val mode = PlaybackMode.fromPlayerState(controller.shuffleModeEnabled, controller.repeatMode)
        val vol = AudioEngineHolder.appVolume.value
        _uiState.update {
            it.copy(
                queue = resolvedQueue,
                currentIndex = resolvedIdx,
                currentSong = resolvedSong,
                isPlaying = controller.isPlaying,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                playbackMode = mode,
                appVolume = vol,
                isMuted = vol <= 0.001f,
                playingFromLabel = if (extQueue.isNotEmpty()) "External Audio" else it.playingFromLabel,
                durationMs = controller.duration.coerceAtLeast(resolvedSong?.durationMs ?: 0L),
                positionMs = controller.currentPosition.coerceAtLeast(0L)
            )
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = viewModelScope.launch {
            while (true) {
                _telemetryState.value = AudioEngineHolder.telemetry.value

                val ctrl = mediaController
                if (ctrl != null) {
                    // Clear mini player if external playback was stopped/closed via notification
                    if (ctrl.mediaItemCount == 0 && _uiState.value.currentSong != null) {
                        _uiState.update {
                            it.copy(
                                currentSong = null,
                                queue = emptyList(),
                                currentIndex = -1,
                                isPlaying = false,
                                isNowPlayingExpanded = false
                            )
                        }
                    } else {
                        val pos = ctrl.currentPosition.coerceAtLeast(0L)
                        val dur = ctrl.duration.coerceAtLeast(_uiState.value.currentSong?.durationMs ?: 0L)
                        _uiState.update {
                            it.copy(
                                positionMs = pos,
                                durationMs = dur
                            )
                        }
                    }
                }
                delay(150L)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        refreshLibrary()
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val songs = repository.scanSongs(_uiState.value.minDurationSec)
            val hidden = _uiState.value.hiddenFolders
            val folders = repository.groupByFolder(songs, hidden)
            val artists = repository.groupByArtist(songs, hidden)
            _uiState.update { state ->
                state.copy(
                    allSongs = songs,
                    folders = folders,
                    artists = artists,
                    isScanning = false
                )
            }
            applyFiltersAndSort()
        }
    }

    fun generateDemoTracks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val created = DemoTrackGenerator.generateDemoTracks(appContext)
            refreshLibrary()
            _uiState.update {
                it.copy(statusBanner = "Loaded $created studio WAV sample tracks")
            }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null, undoHiddenFolderPath = null) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { state ->
            val prev = if (state.activeTab != AppTab.PLAYER) state.activeTab else state.previousTab
            state.copy(
                activeTab = tab,
                previousTab = prev,
                openedCollection = null,
                showSettingsScreen = false,
                showEqualizerSheet = false,
                isDrivingMode = false,
                isNowPlayingExpanded = tab == AppTab.PLAYER
            )
        }
    }

    fun openSettingsScreen(open: Boolean) {
        _uiState.update { it.copy(showSettingsScreen = open) }
    }

    fun openLikedSongsCollection() {
        val state = _uiState.value
        val favSongs = state.allSongs.filter { it.id in state.favoriteIds }
        openCollection(
            CollectionDetail(
                id = "liked_songs",
                title = "Liked Songs",
                subtitle = "${favSongs.size} ${if (favSongs.size == 1) "track" else "tracks"} • Saved with a heart",
                songs = favSongs
            )
        )
    }

    fun setHomeCategoryFilter(filter: HomeCategoryFilter) {
        _uiState.update { it.copy(homeCategoryFilter = filter) }
        applyFiltersAndSort()
    }

    fun setLibrarySubTab(subTab: LibrarySubTab) {
        _uiState.update { it.copy(librarySubTab = subTab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFiltersAndSort()
    }

    fun setSortOption(option: SortOption) {
        store.saveSortOption(option)
        _uiState.update { it.copy(sortOption = option) }
        applyFiltersAndSort()
    }

    fun openCollection(detail: CollectionDetail?) {
        _uiState.update { it.copy(openedCollection = detail) }
    }

    fun openFolder(folder: MusicFolder) {
        val totalMin = (folder.totalDurationMs / 60_000L).coerceAtLeast(1L)
        openCollection(
            CollectionDetail(
                id = "folder_${folder.path}",
                title = folder.name,
                subtitle = "${folder.songs.size} tracks • ${totalMin} min • ${folder.relativePath}",
                songs = folder.songs,
                folderPath = folder.path
            )
        )
    }

    fun openArtist(artist: ArtistGroup) {
        openCollection(
            CollectionDetail(
                id = "artist_${artist.name}",
                title = artist.name,
                subtitle = "${artist.songs.size} tracks • ${artist.albumCount} albums",
                songs = artist.songs
            )
        )
    }

    fun openPlaylist(playlist: Playlist) {
        val songMap = _uiState.value.allSongs.associateBy { it.id }
        val songs = playlist.songIds.mapNotNull { songMap[it] }
        openCollection(
            CollectionDetail(
                id = playlist.id,
                title = playlist.name,
                subtitle = "${songs.size} tracks • Offline Playlist",
                songs = songs,
                userPlaylistId = playlist.id
            )
        )
    }

    fun openEqualizerSheet(open: Boolean) {
        _uiState.update { it.copy(showEqualizerSheet = open) }
    }

    private fun applyFiltersAndSort() {
        _uiState.update { state ->
            val q = state.searchQuery.trim().lowercase()
            val visible = state.allSongs
                .asSequence()
                .filterNot { it.folderPath in state.hiddenFolders }
                .filter { song ->
                    when (state.homeCategoryFilter) {
                        HomeCategoryFilter.ALL, HomeCategoryFilter.FOLDERS, HomeCategoryFilter.RECENTLY_ADDED -> true
                        HomeCategoryFilter.HI_RES -> song.isLossless
                        HomeCategoryFilter.FAVORITES -> song.id in state.favoriteIds
                    }
                }
                .filter { song ->
                    if (q.isEmpty()) true
                    else song.title.lowercase().contains(q) ||
                        song.artist.lowercase().contains(q) ||
                        song.album.lowercase().contains(q) ||
                        song.folderName.lowercase().contains(q)
                }
                .toList()

            val effectiveSort = if (state.homeCategoryFilter == HomeCategoryFilter.RECENTLY_ADDED && q.isEmpty()) {
                SortOption.DATE_ADDED
            } else {
                state.sortOption
            }

            val sorted = when (effectiveSort) {
                SortOption.TITLE -> visible.sortedBy { it.title.lowercase() }
                SortOption.ARTIST -> visible.sortedBy { it.artist.lowercase() }
                SortOption.DURATION -> visible.sortedByDescending { it.durationMs }
                SortOption.DATE_ADDED -> visible.sortedByDescending { it.dateAddedSec }
                SortOption.SIZE -> visible.sortedByDescending { it.sizeBytes }
            }
            state.copy(filteredSongs = sorted)
        }
    }

    // Folder browsing
    fun toggleFolderTreeMode() {
        _uiState.update { it.copy(folderTreeMode = !it.folderTreeMode, currentTreePath = "") }
    }

    fun navigateTreeTo(path: String) {
        _uiState.update { it.copy(currentTreePath = path) }
    }

    fun hideFolder(folderPath: String) {
        val updated = _uiState.value.hiddenFolders + folderPath
        store.saveHiddenFolders(updated)
        _uiState.update {
            it.copy(
                hiddenFolders = updated,
                openedCollection = if (it.openedCollection?.folderPath == folderPath) null else it.openedCollection,
                folders = repository.groupByFolder(it.allSongs, updated),
                artists = repository.groupByArtist(it.allSongs, updated),
                undoHiddenFolderPath = folderPath,
                statusBanner = "Folder hidden from library"
            )
        }
        applyFiltersAndSort()
    }

    fun unhideFolder(folderPath: String) {
        val updated = _uiState.value.hiddenFolders - folderPath
        store.saveHiddenFolders(updated)
        _uiState.update {
            it.copy(
                hiddenFolders = updated,
                folders = repository.groupByFolder(it.allSongs, updated),
                artists = repository.groupByArtist(it.allSongs, updated),
                undoHiddenFolderPath = null,
                statusBanner = "Folder restored to library"
            )
        }
        applyFiltersAndSort()
    }

    fun unhideAllFolders() {
        if (_uiState.value.hiddenFolders.isEmpty()) return
        val updated = emptySet<String>()
        store.saveHiddenFolders(updated)
        _uiState.update {
            it.copy(
                hiddenFolders = updated,
                folders = repository.groupByFolder(it.allSongs, updated),
                artists = repository.groupByArtist(it.allSongs, updated),
                undoHiddenFolderPath = null,
                statusBanner = "All hidden folders restored"
            )
        }
        applyFiltersAndSort()
    }

    fun checkForUpdates() {
        if (_uiState.value.appUpdateState is AppUpdateState.Checking ||
            _uiState.value.appUpdateState is AppUpdateState.Downloading
        ) return
        val currentVersion = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"

        _uiState.update { it.copy(appUpdateState = AppUpdateState.Checking) }
        viewModelScope.launch {
            val result = GitHubUpdateChecker.checkLatestRelease(currentVersion)
            _uiState.update { it.copy(appUpdateState = result) }
        }
    }

    fun downloadUpdate() {
        val available = _uiState.value.appUpdateState as? AppUpdateState.Available ?: return
        _uiState.update {
            it.copy(
                appUpdateState = AppUpdateState.Downloading(
                    latestVersion = available.latestVersion,
                    progressFraction = 0f,
                    downloadedBytes = 0L,
                    totalBytes = available.fileSizeBytes
                )
            )
        }
        viewModelScope.launch {
            val res = GitHubUpdateChecker.downloadApk(
                context = appContext,
                downloadUrl = available.downloadUrl,
                fileName = available.fileName,
                expectedSizeBytes = available.fileSizeBytes
            ) { fraction, downloaded, total ->
                _uiState.update {
                    it.copy(
                        appUpdateState = AppUpdateState.Downloading(
                            latestVersion = available.latestVersion,
                            progressFraction = fraction,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    )
                }
            }
            res.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        appUpdateState = AppUpdateState.ReadyToInstall(
                            latestVersion = available.latestVersion,
                            apkFilePath = file.absolutePath
                        )
                    )
                }
                installDownloadedUpdate()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(appUpdateState = AppUpdateState.Error(err.message ?: "APK download failed"))
                }
            }
        }
    }

    fun installDownloadedUpdate() {
        val ready = _uiState.value.appUpdateState as? AppUpdateState.ReadyToInstall ?: return
        val apkFile = java.io.File(ready.apkFilePath)
        if (!apkFile.exists()) {
            _uiState.update { it.copy(appUpdateState = AppUpdateState.Error("Downloaded APK missing. Please download again.")) }
            return
        }
        if (GitHubUpdateChecker.needsUnknownSourcesPermission(appContext)) {
            appContext.startActivity(GitHubUpdateChecker.buildManageUnknownSourcesIntent(appContext))
            _uiState.update {
                it.copy(statusBanner = "Allow 'Install unknown apps' for Music, then tap Install APK")
            }
            return
        }
        appContext.startActivity(GitHubUpdateChecker.buildInstallApkIntent(appContext, apkFile))
    }

    fun setMinDurationSec(seconds: Int) {
        store.saveMinDurationSec(seconds)
        _uiState.update { it.copy(minDurationSec = seconds) }
        refreshLibrary()
    }

    // Playback actions
    fun playQueue(songs: List<Song>, startIndex: Int = 0, sourceLabel: String = "Music", shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val ctrl = mediaController ?: return
        val clampedIdx = startIndex.coerceIn(0, songs.lastIndex)
        val mediaItems = songs.map { it.toMediaItem() }

        AudioEngineHolder.setExternalTrack(null)
        val nextMode = if (shuffle) {
            PlaybackMode.SHUFFLE
        } else if (_uiState.value.playbackMode == PlaybackMode.SHUFFLE) {
            PlaybackMode.NORMAL
        } else {
            _uiState.value.playbackMode
        }
        applyModeToController(ctrl, nextMode)
        ctrl.setMediaItems(mediaItems, clampedIdx, 0L)
        ctrl.prepare()
        ctrl.play()

        val activeSong = songs[clampedIdx]
        _uiState.update {
            it.copy(
                queue = songs,
                currentIndex = clampedIdx,
                currentSong = activeSong,
                shuffleEnabled = ctrl.shuffleModeEnabled,
                repeatMode = ctrl.repeatMode,
                playbackMode = nextMode,
                playingFromLabel = sourceLabel
            )
        }
        onTrackStarted(activeSong, recordStats = true)
    }

    fun addToQueueNext(song: Song) {
        val ctrl = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (currentQueue.isEmpty()) {
            playQueue(listOf(song), 0, "Queue")
            return
        }
        val insertIdx = (_uiState.value.currentIndex + 1).coerceIn(0, currentQueue.size)
        currentQueue.add(insertIdx, song)
        ctrl.addMediaItem(insertIdx, song.toMediaItem())
        _uiState.update { it.copy(queue = currentQueue, statusBanner = "Playing \"${song.title}\" next") }
    }

    fun appendToQueue(song: Song) {
        val ctrl = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (currentQueue.isEmpty()) {
            playQueue(listOf(song), 0, "Queue")
            return
        }
        currentQueue.add(song)
        ctrl.addMediaItem(song.toMediaItem())
        _uiState.update { it.copy(queue = currentQueue, statusBanner = "Added \"${song.title}\" to queue") }
    }

    fun jumpToQueueIndex(index: Int) {
        val ctrl = mediaController ?: return
        val queue = _uiState.value.queue
        if (index !in queue.indices) return
        ctrl.seekToDefaultPosition(index)
        ctrl.play()
    }

    fun removeFromQueue(index: Int) {
        val ctrl = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (index !in currentQueue.indices || currentQueue.size <= 1) return
        currentQueue.removeAt(index)
        ctrl.removeMediaItem(index)
        val newIndex = ctrl.currentMediaItemIndex
        _uiState.update {
            it.copy(
                queue = currentQueue,
                currentIndex = newIndex,
                currentSong = currentQueue.getOrNull(newIndex)
            )
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val ctrl = mediaController ?: return
        val currentQueue = _uiState.value.queue
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices || fromIndex == toIndex) return
        val reordered = QueueOrderUtils.moveItem(currentQueue, fromIndex, toIndex)
        ctrl.moveMediaItem(fromIndex, toIndex)
        val updatedIdx = ctrl.currentMediaItemIndex.coerceIn(0, reordered.lastIndex)
        _uiState.update {
            it.copy(
                queue = reordered,
                currentIndex = updatedIdx,
                currentSong = reordered.getOrNull(updatedIdx)
            )
        }
    }

    fun moveQueueItemToNext(index: Int) {
        val state = _uiState.value
        val target = QueueOrderUtils.nextTargetIndex(index, state.currentIndex, state.queue.size)
        if (target != index) {
            moveQueueItem(index, target)
            state.queue.getOrNull(index)?.let { moved ->
                _uiState.update { it.copy(statusBanner = "\"${moved.title}\" will play next") }
            }
        }
    }

    fun setAppVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped > 0.001f) {
            preMuteVolume = clamped
        }
        AudioEngineHolder.setAppVolume(clamped)
        _uiState.update { it.copy(appVolume = clamped, isMuted = clamped <= 0.001f) }
    }

    fun toggleMute() {
        val state = _uiState.value
        if (state.isMuted || state.appVolume <= 0.001f) {
            val restored = preMuteVolume.coerceIn(0.25f, 1f)
            setAppVolume(restored)
        } else {
            preMuteVolume = state.appVolume.coerceAtLeast(0.2f)
            AudioEngineHolder.setAppVolume(0f)
            _uiState.update { it.copy(appVolume = 0f, isMuted = true) }
        }
    }

    fun togglePlayPause() {
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.mediaItemCount == 0 && _uiState.value.filteredSongs.isNotEmpty()) {
                playQueue(_uiState.value.filteredSongs, 0, "Songs")
            } else {
                ctrl.play()
            }
        }
    }

    fun skipNext() {
        val ctrl = mediaController ?: return
        if (ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
        } else if (ctrl.mediaItemCount > 0) {
            ctrl.seekToDefaultPosition(0)
        }
    }

    fun skipPrevious() {
        val ctrl = mediaController ?: return
        if (ctrl.currentPosition > 3500L) {
            ctrl.seekTo(0L)
        } else if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
        } else {
            ctrl.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val ctrl = mediaController ?: return
        val next = !ctrl.shuffleModeEnabled
        ctrl.shuffleModeEnabled = next
        _uiState.update {
            it.copy(
                shuffleEnabled = next,
                playbackMode = PlaybackMode.fromPlayerState(next, ctrl.repeatMode)
            )
        }
    }

    fun cycleRepeatMode() {
        val ctrl = mediaController ?: return
        val next = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        ctrl.repeatMode = next
        _uiState.update {
            it.copy(
                repeatMode = next,
                playbackMode = PlaybackMode.fromPlayerState(ctrl.shuffleModeEnabled, next)
            )
        }
    }

    fun cyclePlaybackMode() {
        val ctrl = mediaController ?: return
        val next = _uiState.value.playbackMode.next()
        applyModeToController(ctrl, next)
        _uiState.update {
            it.copy(
                playbackMode = next,
                shuffleEnabled = ctrl.shuffleModeEnabled,
                repeatMode = ctrl.repeatMode
            )
        }
    }

    private fun applyModeToController(ctrl: MediaController, mode: PlaybackMode) {
        when (mode) {
            PlaybackMode.NORMAL -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_OFF
            }
            PlaybackMode.SHUFFLE -> {
                ctrl.shuffleModeEnabled = true
                ctrl.repeatMode = Player.REPEAT_MODE_OFF
            }
            PlaybackMode.REPEAT_ALL -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ALL
            }
            PlaybackMode.REPEAT_ONE -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ONE
            }
        }
    }

    fun setPlaybackSpeed(speed: Float, pitch: Float = _uiState.value.playbackPitch) {
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
        val clampedPitch = pitch.coerceIn(0.5f, 1.5f)
        mediaController?.playbackParameters = PlaybackParameters(clampedSpeed, clampedPitch)
        _uiState.update { it.copy(playbackSpeed = clampedSpeed, playbackPitch = clampedPitch) }
    }

    private fun onTrackStarted(song: Song, recordStats: Boolean) {
        if (recordStats) {
            val recent = listOf(song.id) + _uiState.value.recentIds.filterNot { it == song.id }
            val counts = _uiState.value.playCounts.toMutableMap()
            counts[song.id] = (counts[song.id] ?: 0) + 1
            store.saveRecentIds(recent)
            store.savePlayCounts(counts)
            _uiState.update { it.copy(recentIds = recent, playCounts = counts) }
        }

        viewModelScope.launch {
            val art = repository.loadAlbumArt(song, _uiState.value.preferEmbeddedArtwork)
            val palette = withContext(Dispatchers.Default) {
                AlbumArtColorExtractor.extractForSong(song, art)
            }
            if (_uiState.value.currentSong?.id == song.id) {
                _uiState.update {
                    it.copy(
                        currentAlbumArt = art,
                        artPalette = palette
                    )
                }
            }
        }
    }

    // Favorites & Playlists
    fun toggleFavorite(songId: Long) {
        val current = _uiState.value.favoriteIds.toMutableSet()
        if (!current.add(songId)) current.remove(songId)
        store.saveFavorites(current)
        _uiState.update { it.copy(favoriteIds = current) }
        if (_uiState.value.homeCategoryFilter == HomeCategoryFilter.FAVORITES) {
            applyFiltersAndSort()
        }
    }

    fun createPlaylist(name: String, initialSong: Song? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val newPl = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean,
            songIds = if (initialSong != null) listOf(initialSong.id) else emptyList(),
            createdAt = System.currentTimeMillis()
        )
        val updated = _uiState.value.playlists + newPl
        store.savePlaylists(updated)
        _uiState.update {
            it.copy(
                playlists = updated,
                statusBanner = "Playlist \"$clean\" created"
            )
        }
    }

    fun addSongToPlaylist(playlistId: String, song: Song) {
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id == playlistId && song.id !in pl.songIds) {
                pl.copy(songIds = pl.songIds + song.id)
            } else pl
        }
        store.savePlaylists(updated)
        _uiState.update { it.copy(playlists = updated, statusBanner = "Added to playlist") }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = pl.songIds.filterNot { it == songId }) else pl
        }
        store.savePlaylists(updated)
        _uiState.update { state ->
            val updatedCollection = if (state.openedCollection?.userPlaylistId == playlistId) {
                val songMap = state.allSongs.associateBy { it.id }
                val pl = updated.find { it.id == playlistId }
                val songs = pl?.songIds?.mapNotNull { songMap[it] } ?: emptyList()
                state.openedCollection.copy(songs = songs, subtitle = "${songs.size} tracks • Offline Playlist")
            } else state.openedCollection
            state.copy(playlists = updated, openedCollection = updatedCollection)
        }
    }

    fun deletePlaylist(playlistId: String) {
        val updated = _uiState.value.playlists.filterNot { it.id == playlistId }
        store.savePlaylists(updated)
        _uiState.update {
            it.copy(
                playlists = updated,
                openedCollection = if (it.openedCollection?.userPlaylistId == playlistId) null else it.openedCollection
            )
        }
    }

    // Sleep Timer
    fun startSleepTimer(minutes: Int, fadeOut: Boolean = true) {
        sleepTimerJob?.cancel()
        val totalMs = minutes * 60_000L
        AudioEngineHolder.setSleepFadeMultiplier(1f)
        _uiState.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    active = true,
                    endOfTrackMode = false,
                    remainingMs = totalMs,
                    fadeOutEnabled = fadeOut
                ),
                statusBanner = "Sleep timer set for $minutes min"
            )
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                delay(500L)
                remaining = (remaining - 500L).coerceAtLeast(0L)
                if (fadeOut && remaining <= 10_000L) {
                    AudioEngineHolder.setSleepFadeMultiplier((remaining / 10_000f).coerceIn(0.05f, 1f))
                }
                _uiState.update {
                    it.copy(sleepTimer = it.sleepTimer.copy(remainingMs = remaining))
                }
            }
            mediaController?.pause()
            AudioEngineHolder.setSleepFadeMultiplier(1f)
            _uiState.update {
                it.copy(
                    sleepTimer = SleepTimerState(),
                    statusBanner = "Sleep timer paused playback"
                )
            }
        }
    }

    fun startEndOfTrackSleepTimer() {
        sleepTimerJob?.cancel()
        AudioEngineHolder.setSleepFadeMultiplier(1f)
        _uiState.update {
            it.copy(
                sleepTimer = SleepTimerState(active = true, endOfTrackMode = true, remainingMs = 0L),
                statusBanner = "Playback will pause after this track"
            )
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        AudioEngineHolder.setSleepFadeMultiplier(1f)
        _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
    }

    // Equalizer, DSP & Crossfade settings
    fun setEqEnabled(enabled: Boolean) = updateAndSaveEq(equalizerState.value.copy(enabled = enabled))

    fun setEqBand(bandIndex: Int, levelMb: Int) {
        val cur = equalizerState.value
        val bands = cur.bandLevelsMb.toMutableList()
        if (bandIndex in bands.indices) {
            bands[bandIndex] = levelMb.coerceIn(cur.minLevelMb, cur.maxLevelMb)
            updateAndSaveEq(cur.copy(bandLevelsMb = bands, activePresetId = "custom", enabled = true))
        }
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        val updated = AudioEngineHolder.effectController.applyPresetToState(preset, equalizerState.value)
        updateAndSaveEq(updated)
    }

    fun saveCustomPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val preset = EqualizerPreset(
            id = "custom_${System.currentTimeMillis()}",
            name = clean,
            bandLevelsMb = equalizerState.value.bandLevelsMb,
            isCustom = true
        )
        val updated = _uiState.value.customPresets + preset
        store.saveCustomPresets(updated)
        _uiState.update { it.copy(customPresets = updated, statusBanner = "Saved EQ preset \"$clean\"") }
        updateAndSaveEq(equalizerState.value.copy(activePresetId = preset.id))
    }

    fun deleteCustomPreset(id: String) {
        val updated = _uiState.value.customPresets.filterNot { it.id == id }
        store.saveCustomPresets(updated)
        _uiState.update { it.copy(customPresets = updated) }
    }

    fun setBassBoost(strength: Int) =
        updateAndSaveEq(equalizerState.value.copy(bassBoostStrength = strength.coerceIn(0, 1000)))

    fun setVirtualizer(strength: Int) =
        updateAndSaveEq(equalizerState.value.copy(virtualizerStrength = strength.coerceIn(0, 1000)))

    fun setLoudnessGain(gainMb: Int) =
        updateAndSaveEq(equalizerState.value.copy(loudnessGainMb = gainMb.coerceIn(0, 2500)))

    fun setReverbMode(mode: ReverbMode) =
        updateAndSaveEq(equalizerState.value.copy(reverbMode = mode))

    fun setPreAmpDb(db: Float) =
        updateAndSaveEq(equalizerState.value.copy(preAmpDb = db.coerceIn(-6f, 6f)))

    fun setBalance(balance: Float) =
        updateAndSaveEq(equalizerState.value.copy(balance = balance.coerceIn(-1f, 1f)))

    fun setMonoAudio(mono: Boolean) =
        updateAndSaveEq(equalizerState.value.copy(monoAudio = mono))

    fun setNormalizeVolume(normalize: Boolean) =
        updateAndSaveEq(equalizerState.value.copy(normalizeVolume = normalize))

    fun setCrossfadeEnabled(enabled: Boolean) =
        updateAndSaveEq(
            equalizerState.value.copy(
                crossfadeEnabled = enabled,
                gaplessPlayback = if (enabled) false else true
            )
        )

    fun setCrossfadeSeconds(seconds: Int) =
        updateAndSaveEq(
            equalizerState.value.copy(
                crossfadeEnabled = seconds > 0,
                crossfadeSeconds = seconds.coerceIn(1, 12)
            )
        )

    fun setGaplessPlayback(enabled: Boolean) =
        updateAndSaveEq(
            equalizerState.value.copy(
                gaplessPlayback = enabled,
                crossfadeEnabled = if (enabled) false else equalizerState.value.crossfadeEnabled
            )
        )

    private fun updateAndSaveEq(state: EqualizerState) {
        AudioEngineHolder.updateEqualizerState(state)
        store.saveEqualizerState(state)
    }

    // Appearance & Customization Setters
    fun setNowPlayingExpanded(expanded: Boolean) {
        _uiState.update { state ->
            if (expanded) {
                val prev = if (state.activeTab != AppTab.PLAYER) state.activeTab else state.previousTab
                state.copy(
                    activeTab = AppTab.PLAYER,
                    previousTab = prev,
                    isNowPlayingExpanded = true,
                    openedCollection = null,
                    showSettingsScreen = false,
                    showEqualizerSheet = false,
                    isDrivingMode = false
                )
            } else {
                val backTab = if (state.previousTab == AppTab.PLAYER) AppTab.HOME else state.previousTab
                state.copy(
                    activeTab = backTab,
                    isNowPlayingExpanded = false
                )
            }
        }
    }

    fun setDrivingMode(enabled: Boolean) {
        _uiState.update { it.copy(isDrivingMode = enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        store.saveLiquidGlassEnabled(enabled)
        _uiState.update { it.copy(liquidGlassEnabled = enabled) }
    }

    fun setAmbientLightingEnabled(enabled: Boolean) {
        store.saveAmbientLightingEnabled(enabled)
        _uiState.update { it.copy(ambientLightingEnabled = enabled) }
    }

    fun setArtworkEdgeFade(enabled: Boolean) {
        store.saveArtworkEdgeFade(enabled)
        _uiState.update { it.copy(artworkEdgeFade = enabled) }
    }

    fun setPreferEmbeddedArtwork(enabled: Boolean) {
        store.savePreferEmbeddedArt(enabled)
        _uiState.update { it.copy(preferEmbeddedArtwork = enabled) }
    }

    fun setPlayerBackgroundStyle(style: PlayerBackgroundStyle) {
        store.savePlayerBackgroundStyle(style)
        _uiState.update { it.copy(playerBackgroundStyle = style) }
    }

    fun setArtworkSize(size: ArtworkSizeOption) {
        store.saveArtworkSize(size)
        _uiState.update { it.copy(artworkSize = size) }
    }

    fun setAnimationIntensity(intensity: AnimationIntensity) {
        store.saveAnimationIntensity(intensity)
        _uiState.update { it.copy(animationIntensity = intensity) }
    }

    fun setShakeToSkip(enabled: Boolean) {
        store.saveShakeToSkip(enabled)
        _uiState.update { it.copy(shakeToSkipEnabled = enabled) }
        if (enabled) registerShakeSensor() else unregisterShakeSensor()
    }

    private fun registerShakeSensor() {
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
    }

    private fun unregisterShakeSensor() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_uiState.value.shakeToSkipEnabled || !_uiState.value.isPlaying) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce > 2.45f) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeTimestampMs > 1200L) {
                lastShakeTimestampMs = now
                skipNext()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onCleared() {
        unregisterShakeSensor()
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    private fun Song.toMediaItem(): MediaItem {
        val artUri = repository.albumArtUri(albumId)
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setSubtitle("$formatBadge • $sampleRateLabel")
            .setArtworkUri(artUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }
}
