# Musix 🎵

An Android music and public-domain audiobook player built with **Jetpack Compose**, **Clean Layered Architecture**, and **AndroidX Media3 ExoPlayer**.

---

## ✨ Features

- **🎨 Icon-Matched Light & Dark Theme & Generic Cover Artwork**:
  - **Light Mode**: Porcelain off-white canvas (`#F5F9FE`), pure white cards (`#FFFFFF`), subtle ice borders (`#DCE7F5`), cobalt blue accent (`#1572CD`), soft ice active pills (`#E0F1FD` / `#0255BE`), and sapphire-navy text (`#0B172A`).
  - **Dark Mode**: Midnight sapphire canvas (`#08111E`), elevated dark-cobalt cards (`#101D2F`), navy borders (`#223654`), luminous glow blue accent (`#69AFE1`), deep sapphire active pills (`#0F3562` / `#95C9F0`), and ice-white text (`#EFF6FC`).
  - **Generic Cover Art Fallback**: Branded vector cover art matching the app icon gradient (`#2094E2` → `#1572CD` → `#0255BE`) whenever album art is missing or unreadable.
  - **Auto System Mode**: Follows your Android device's system theme automatically.

- **📚 Free Public-Domain Audiobooks (`Books` Tab)**:
  - Browse, search, and filter free DRM-free audiobooks from **LibriVox / Internet Archive** (`Popular`, `Downloaded`, `Fiction`, `Mystery`, `Science Fiction`, `Philosophy`, `History`, `Poetry`).
  - Stream chapters directly via Media3 ExoPlayer or download chapters locally for offline listening.

- **⏩ Variable Playback Speed (0.25x – 2.50x)**:
  - Preset chips (`0.5x`, `0.75x`, `1x`, `1.25x`, `1.5x`, `1.75x`, `2x`) + fine-tuned `0.05x` slider.

- **⏱️ Dynamic Speed-Adapted Countdown**:
  - Real-time remaining countdown adjusted by playback speed alongside speed-adapted total duration.

- **⏪ 30-Second Quick Seek Controls**:
  - Dedicated `-30s` rewind and `+30s` fast-forward controls around Play/Pause.

- **🔖 Audiobook Resume Bookmarks**:
  - Automatically saves and restores exact playback positions across app restarts.

- **🌙 Sleep Timer**:
  - Presets (`15m`, `30m`, `45m`, `60m`), custom duration slider (`5–120m`), `+5m` / `+15m` extensions, and **End of current track** auto-pause.

- **📋 Custom Playlists, Live Queue & Draggable Books View**:
  - Segmented **Tracks**, **Playlists**, and **Books** views with a draggable grip handle, compact mini-player bar, and interactive Queue viewer.

- **🛡️ Play Store & Android 16 (API 36) Ready**:
  - `applicationId`: `com.sohanjangir.musix`
  - `compileSdk` & `targetSdk`: **36 (Android 16)**, `minSdk`: **24**
  - Mandatory edge-to-edge (`enableEdgeToEdge` + `WindowInsets.safeDrawing`) & Predictive Back (`BackHandler` + `enableOnBackInvokedCallback`)
  - Local-first privacy with zero ads/analytics/accounts (`INTERNET` used solely for optional LibriVox/Internet Archive audiobook discovery), R8 minification enabled for release, and in-app Privacy disclosure (`AboutPrivacyDialog`).
  - See [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md) and [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for publishing instructions.

---

## 🛠️ Architecture

- **Application Container**: [`MusixApplication`](app/src/main/java/com/musix/app/MusixApplication.kt)
- **Data Layer**: Repositories (`AudioLibraryRepository`, `AudiobookRepository`, `PlaylistRepository`, `ThemeRepository`) backed by `AudioScanner`, `LibriVoxApiClient`, and `SharedPreferences`
- **Playback Layer**: AndroidX Media3 `PlaybackService` (`MediaSessionService`), `MusicControllerManager`, and `SleepTimerManager`
- **UI Layer**: `DashboardViewModel` (`StateFlow` + `ViewModelProvider.Factory`), `DashboardScreen`, and modular components under `ui/dashboard/components/`

---

## 🚀 Building & Testing

### Run Unit Tests
```bash
./gradlew test
```

### Build Debug APK
```bash
./gradlew assembleDebug
```

### Build Release App Bundle (`.aab` for Google Play)
```bash
./gradlew bundleRelease
```
*(Configure `keystore.properties` from `keystore.properties.example` to sign the release bundle.)*
