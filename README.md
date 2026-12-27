# Pure-Stream

A modern, fast Android TV / Google TV client for [Jellyfin](https://jellyfin.org/) built with Kotlin, Jetpack Compose for TV, Media3 (ExoPlayer), and the official Jellyfin Kotlin SDK.

> **Note:** The app name in `strings.xml` and package ID (`com.personal.jellyfintv`) reflect the initial development scaffold; you can customize them to match your own distribution.

## Features

- **Authentication & Multi-Profile Sessions**
  - Sign in via **Server URL + Username/Password** or **Quick Connect** pairing (with live waiting indicator, retry, and cancel).
  - Saved sessions persisted in Jetpack DataStore with auto-login, profile switching, and quick-pick server URL chips.
  - Password visibility toggle and global `401` session handling.
- **Google TV–Style Interface**
  - `PillIndicator` `TabRow` navigation with directional slide+fade transitions and scroll-aware solidifying top-bar backing.
  - Hero carousel with Ken Burns motion, dynamic Palette ambient tinting, live clock, ambient screensaver, shimmer loading skeletons, and `focusRestorer()` support.
  - Long-press quick actions menu (Play, Details, Favorite, Watched) and contextual empty states across Library, Search, and Person screens.
  - Corner quality pills (`4K`, `DV`, `HDR10+`, `HDR`) on poster cards and pluralized item counts on Collection cards.
- **Rich Detail Pages**
  - Dedicated **Movie** and **Series** detail screens with pinned hero layouts, `"Restart"` (Play from Beginning) when in progress, pre-play audio/subtitle selectors, Extras & Trailers, Cast → **Person / Filmography** pages, and *More Like This*.
  - `ExpandableOverviewText` that reveals a scrollable full-text reader modal (`FullTextReaderDialog`) only when a synopsis or bio actually overflows.
  - Smart season selection, debounced season tab switching (`220ms`), and `"Mark Season Watched"` / `"Mark Season Unwatched"` batch toggling.
- **Direct Play & Adaptive Streaming (Media3)**
  - Prioritizes **Direct Play** with automatic **Direct Play → HLS** fallback and in-player quality/bitrate switching.
  - D-pad scrubbable timeline with buffered progress, chapter markers & quick-jump strip, and Trickplay sprite preview thumbnails.
  - Minimal transient seek-skip pill (`-10s` / `+30s` + timestamp) when seeking with controls hidden.
  - Skip Intro / Recap / Credits pills, auto-play **Up Next** countdown card, seamless display refresh-rate matching (`Surface.setFrameRate`), playback speed & resize controls, and **Stats for Nerds**.
  - External `.srt` / `.vtt` / `.ass` subtitle sideloading, subtitle size/background styling, positive subtitle delay (`0–5000ms`), and Jellyfin `PlayStateApi` progress reporting.
- **Search, Voice & TV System Integration**
  - Custom two-pane Material 3 TV keyboard (`GoogleTvKeyboard`) plus full physical keyboard input.
  - Dual-mode voice search (`SpeechRecognizer` with live partials and animated 4-bar RMS waveform, falling back automatically to `RecognizerIntent`).
  - Natural-language voice commands (`"play …"`, `"watch …"`, `"resume …"`, `"put on …"`) plus top-bar mic button and `KEYCODE_SEARCH` / `KEYCODE_VOICE_ASSIST` support.
  - Android TV global search `ContentProvider` (`JellyfinSearchProvider`), **Watch Next** home-screen channel syncing, and `jellyfintv://play/{itemId}` deep links.

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Async | Kotlin `2.2.20`, Coroutines & Flow `1.10.2` |
| UI | Jetpack Compose BOM `2025.12.00`, `androidx.tv:tv-material:1.1.0`, `tv-foundation:1.0.0`, Navigation Compose `2.9.6` |
| Media Playback | AndroidX Media3 `1.10.0` (`exoplayer`, `exoplayer-hls`, `ui`, `session`) |
| Jellyfin API | Official Jellyfin Kotlin SDK `1.8.3` |
| Images & TV | Coil `2.7.0`, Palette KTX `1.0.0`, TV Provider `1.1.0` |
| Persistence | Jetpack DataStore Preferences `1.1.7` |
| Build | Gradle `8.13`, AGP `8.13.2`, compileSdk/targetSdk `36`, minSdk `26`, R8 release minification |

## Architecture

Clean MVVM with manual dependency injection (`AppContainer`) keeping data, auth, and playback decoupled from Compose TV screens:

```text
app/src/main/java/com/personal/jellyfintv/
├── data/
│   ├── auth/         # JellyfinClientManager, SessionStore (DataStore), AuthRepository (Password & Quick Connect)
│   ├── model/        # Domain models (MediaItem, PlaybackDetails, Trickplay, SkipSegments, etc.)
│   ├── repository/   # JellyfinLibraryRepository wrapping the Jellyfin Kotlin SDK
│   ├── settings/     # AppSettingsStore (quality, playback, subtitle, ambient preferences)
│   └── tv/           # WatchNextPublisher & JellyfinSearchProvider
├── di/               # AppContainer
├── player/           # JellyfinPlayerController, JellyfinPlaybackReporter, PlayerPlaybackRules
└── ui/
    ├── navigation/   # AppDestination & JellyfinNavHost
    ├── screens/      # Compose for TV screens, dialogs, keyboard, voice helper, player overlays
    ├── state/        # ViewModels & UI state classes
    └── theme/        # Material 3 TV theme tokens & dynamic Palette ambient color helper
```

## Getting Started

### Prerequisites
- Android Studio (with JDK 17)
- Android SDK 36
- An Android TV / Google TV device or emulator (API 26+)
- A reachable Jellyfin server (LAN HTTP or HTTPS)

### Build & Test
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (unsigned)
./gradlew assembleRelease
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

To install and launch the debug build on a connected TV device or emulator:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.personal.jellyfintv/.MainActivity
```

## Security & Privacy Notes

- **`android:usesCleartextTraffic="true"`** is enabled so the app can connect to local LAN Jellyfin servers over plain `http://`. If you only use HTTPS or want tighter defaults, restrict cleartext traffic to private LAN ranges with a `network_security_config.xml`.
- **Session storage:** Access tokens are stored in app-private Jetpack DataStore Preferences with `android:allowBackup="false"`. For additional defense-in-depth on shared devices, consider encrypting stored tokens via Android Keystore.
- **External subtitle URLs:** External subtitle streams pass `?api_key=<token>` in the query string when loaded by Media3. Keep in mind that remote reverse proxies may record query parameters in access logs.
- **Global search provider:** `JellyfinSearchProvider` is exported with `android:readPermission="android.permission.GLOBAL_SEARCH"`.

## License

Licensed under the [GNU General Public License v2.0](LICENSE).
