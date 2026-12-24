<div align="center">
  <img src="docs/screenshots/app-icon.png" alt="Music App Icon" width="112" />
  <h1>Music</h1>
  <p>
    <strong>100% Offline Android Music Player with Liquid Glass UI, Dual-Player Crossfade &amp; 32-Bit Audiophile DSP Engine</strong>
  </p>

  <p>
    <a href="https://github.com/ashish-nexahub/Music/releases/latest">
      <img src="https://img.shields.io/badge/Download-APK%20v1.0.1-B44C37?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Offline-100%25%20Playback-291C20?style=for-the-badge" alt="100% Offline Playback" />
  </p>

  <p>
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Media3-ExoPlayer%201.5.1-FF6F00?style=flat-square" alt="Media3 ExoPlayer" />
  </p>
</div>

---

## Download APK

Install the latest signed release directly on Android **8.0 (API 26)** and higher:

| Package | Version | Size | Android | Direct Download |
| :--- | :--- | :--- | :--- | :--- |
| `Music-v1.0.1.apk` | `1.0.1` | `5.5 MB` | `8.0+ (API 26–35)` | [**Download Latest APK**](https://github.com/ashish-nexahub/Music/releases/download/v1.0.1/Music-v1.0.1.apk) |

> **All Releases:** [github.com/ashish-nexahub/Music/releases](https://github.com/ashish-nexahub/Music/releases)  
> **APK SHA-256:** `A26B03D64B5122F94654E7E9107E1244D482036EC2F1954A8FEB603E8337163E`

---

## Screenshots

### Light & Dark Mode Experience

<table>
  <tr>
    <th align="center">Home (Light)</th>
    <th align="center">Now Playing (Light)</th>
    <th align="center">Search (Light)</th>
    <th align="center">Library (Light)</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home-light.png" width="210" alt="Home Screen Light" /></td>
    <td align="center"><img src="docs/screenshots/player-light.png" width="210" alt="Now Playing Light" /></td>
    <td align="center"><img src="docs/screenshots/search-light.png" width="210" alt="Search Screen Light" /></td>
    <td align="center"><img src="docs/screenshots/library-light.png" width="210" alt="Library Screen Light" /></td>
  </tr>
  <tr>
    <th align="center">Home (Dark)</th>
    <th align="center">Now Playing (Dark)</th>
    <th align="center">Search (Dark)</th>
    <th align="center">Library (Dark)</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home-dark.png" width="210" alt="Home Screen Dark" /></td>
    <td align="center"><img src="docs/screenshots/player-dark.png" width="210" alt="Now Playing Dark" /></td>
    <td align="center"><img src="docs/screenshots/search-dark.png" width="210" alt="Search Screen Dark" /></td>
    <td align="center"><img src="docs/screenshots/library-dark.png" width="210" alt="Library Screen Dark" /></td>
  </tr>
</table>

### Audio Engine, Queue, Settings & External Playback

<table>
  <tr>
    <th align="center">External File Mini-Player</th>
    <th align="center">Playback &amp; App Volume</th>
    <th align="center">Playing Queue</th>
    <th align="center">Equalizer &amp; DSP</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/external-player.png" width="210" alt="External Audio Floating Mini-Player" /></td>
    <td align="center"><img src="docs/screenshots/player-controls.png" width="210" alt="Playback Controls and App Volume" /></td>
    <td align="center"><img src="docs/screenshots/queue-sheet.png" width="210" alt="Playing Queue Reorder" /></td>
    <td align="center"><img src="docs/screenshots/equalizer.png" width="210" alt="Equalizer and Sound Modes" /></td>
  </tr>
  <tr>
    <th align="center">Settings (Light)</th>
    <th align="center">Settings (Dark)</th>
    <th colspan="2" align="center">Highlights</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/settings-light.png" width="210" alt="Settings Light Mode" /></td>
    <td align="center"><img src="docs/screenshots/settings-dark.png" width="210" alt="Settings Dark Mode" /></td>
    <td colspan="2" valign="top">
      <ul>
        <li><strong>Liquid Glass Dock:</strong> Translucent frosted surfaces with warm radial studio lighting and smooth tab transitions.</li>
        <li><strong>External Audio Overlay:</strong> Opening audio files from File Manager or Browser floats a clean mini-player pill directly over the caller screen with live seek &amp; close controls without forcing the full app open.</li>
        <li><strong>Queue Management:</strong> Reorder tracks in real time via drag-and-drop or move arrows, jump to any track, or swipe home rows to Play Next / Add to Queue.</li>
        <li><strong>True Crossfade &amp; Gapless:</strong> Dual-deck ExoPlayer engine smoothly blends consecutive tracks without drops or silence.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Features

- **Wide Offline Format Support:** Plays `MP3`, `FLAC`, `WAV`, `AAC/M4A`, `OGG`, and `OPUS` using AndroidX Media3 ExoPlayer with zero analytics or background tracking (optional network access is used solely when you tap **Check for Updates** in Settings).
- **Dual-Deck Crossfade & Gapless Playback:** Adjustable `1–12s` crossfade transitions between two coordinated `ExoPlayer` instances, handling short tracks and queue edits cleanly.
- **High-Res Audiophile DSP & Equalizer:**
  - Supports `16-bit`, `24-bit`, `32-bit` integer, and `32-bit Float` PCM pipelines with DC-blocking high-pass filter, per-frame smooth gain ramping, musical soft-knee limiting, and API 28+ `DynamicsProcessing` soft mastering limiter
  - Multi-band graphic Equalizer with built-in & custom saveable presets
  - Bass Boost, Virtualizer, Loudness Enhancer, and Preset Reverb modes
  - Pre-Amp gain, Stereo L/R Balance, Mono Downmix, and Volume Normalization
  - Real-time sample rate & true multi-channel peak dBFS telemetry badge
  - Honest hardware Dolby Atmos / spatial capability inspection (`DolbyAtmosInspector`)
- **Non-Intrusive External Playback (`ACTION_VIEW` / `ACTION_SEND` / `ACTION_SEND_MULTIPLE`):**
  - Plays `content://` and `file://` audio directly from File Managers, Downloads, or Chrome
  - Renders a minimal floating bottom pill overlay with filename, elapsed/total counter, seek bar, **Play/Pause** toggle, and **Close (`✕`)** button
  - Continues playback via foreground `MediaSessionService` with `512×512` embedded/studio gradient notification artwork, format subtitles, and lock-screen Shuffle & Close controls
- **Smart Library, Folder Recovery & Gestures:**
  - Folders (flat & tree navigation, hidden folders with **Undo** Snackbar, Library `Hidden (N)` dialog, and Settings **Restore / Restore All**), Playlists, Artists, Favorites, and instant Search
  - Swipe **Left** to Play Next, Swipe **Right** to Add to Queue
  - Drag-and-drop `Playing Queue` sheet, Sleep Timer (with end-of-track mode & fade-out), Playback Speed/Pitch, Driving Mode, and App-level Playback Volume + Mute
- **YouTube-Inspired Ambient Light & Grouped Settings:**
  - Dedicated **Light Mode** (`#FAF3EC`) and **Dark Mode** (`#191317`) with persistent selection
  - Multi-tone **Ambient Light** halo sampled from album artwork bleeding around Now Playing artwork, with dedicated **Enabled / Disabled** Settings toggle
  - Clean, scannable grouped Settings (`Appearance`, `Audio & Playback`, `Library & Folders`, `Updates & About`) including built-in GitHub release checker & APK updater

---

## Tech Stack & Project Structure

- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose (`BOM 2024.10.01`), Material 3
- **Media & Audio:** AndroidX Media3 `1.5.1` (`ExoPlayer`, `MediaSessionService`, `MediaController`), custom `AudiophileAudioProcessor` (`AudioProcessor`), Android `AudioEffect` APIs
- **Architecture:** MVVM + `StateFlow` + `MediaStore` local repository + `SharedPreferences` JSON persistence

```text
app/src/main/java/com/aurawave/music/
├── AuraWaveApp.kt
├── ExternalPlaybackActivity.kt        # Translucent floating pill overlay for external audio intents
├── MainActivity.kt                    # Edge-to-edge Compose host, tab transitions & permission flow
├── audio/
│   ├── AudioEffectController.kt      # Hardware EQ, BassBoost, Virtualizer, Loudness, Reverb & Limiter
│   ├── AudioEngineHolder.kt           # Shared dual DSP processors & external playback state
│   ├── AudiophileAudioProcessor.kt    # 16/24/32-bit & float DSP pipeline, DC-block, ramping & telemetry
│   ├── DolbyAtmosInspector.kt         # Honest device Spatial/Dolby capability check
│   ├── NotificationArtworkHelper.kt   # 512x512 embedded/studio gradient cover resolver for notifications
│   └── PlaybackService.kt             # Foreground MediaSessionService & dual-player crossfade engine
├── data/
│   ├── DemoTrackGenerator.kt          # Offline synthesized WAV test track generator
│   ├── GitHubUpdateChecker.kt         # User-initiated GitHub Releases API check & APK downloader
│   ├── LocalDataStore.kt              # Offline preferences, playlists, favorites & EQ presets
│   └── MusicRepository.kt             # MediaStore scanner, folder/artist grouping & art loader
├── model/
│   └── AudioModels.kt                 # Domain models, AppUpdateState, playback modes & QueueOrderUtils
└── ui/
    ├── MusicViewModel.kt              # App state, MediaController binding, queue & updater logic
    ├── components/CommonComponents.kt # LiquidGlassSurface, MiniPlayerBar, Dock, SeekSlider
    ├── screens/                       # Home, Search, Library, NowPlaying, Equalizer, Grouped Settings
    └── theme/
        ├── AlbumArtColorExtractor.kt  # Dominant + secondary palette extraction for Ambient Light
        └── Theme.kt                   # Light/Dark schemes, Google Sans & YouTubeAmbientHalo
```

---

## Build From Source

### Prerequisites
- Android Studio Ladybug / Meerkat (or Gradle `8.9+`)
- JDK 17 or JDK 21
- Android SDK Platform `35` (`minSdk 26`, `targetSdk 35`)

### Steps
```bash
git clone https://github.com/ashish-nexahub/Music.git
cd Music

# Run unit tests & build Debug APK
gradle testDebugUnitTest assembleDebug
```

To build a signed Release APK locally, set the optional signing environment variables:
- `MUSIC_KEYSTORE_PATH`
- `MUSIC_KEYSTORE_PASSWORD`
- `MUSIC_KEY_ALIAS`
- `MUSIC_KEY_PASSWORD`

```bash
gradle assembleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease
```

---

## Contributing

Contributions, bug reports, and feature ideas are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

This project is open source and licensed under the [MIT License](LICENSE).
