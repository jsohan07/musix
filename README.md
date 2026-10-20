# Musix 🎵

An elegant, modern, high-performance offline music and audiobook player for Android built with **Jetpack Compose** and **AndroidX Media3 ExoPlayer**.

---

## ✨ Features

- **🎨 Dynamic Theme Engine**:
  - **Soft Pearl White Light Mode**: Premium canvas (`#F7F7F7`), pure white cards (`#FFFFFF`), deep charcoal typography (`#191919`), and warm amber accents (`#F18701`).
  - **Obsidian Dark Mode**: Sleek dark canvas (`#121212`), elevated surfaces (`#232329`), crisp text (`#FFFFFF`), and amber highlights (`#FFA000`).
  - **Auto System Mode**: Automatically conforms to your Android device's day/night schedule.
  - One-tap quick toggle in the top navigation bar.

- **⏩ Variable Playback Speed (0.25x – 2.50x)**:
  - Convenient preset chips (`0.5x`, `0.75x`, `1.0x`, `1.25x`, `1.5x`, `1.75x`, `2.0x`).
  - Fine-grained variable slider stepped by 0.05x.
  - Native pitch correction via ExoPlayer playback parameters.

- **⏱️ Dynamic Speed-Adapted Countdown Timer**:
  - Right-side track timer dynamically scales remaining time based on current playback speed:
    $$\text{Remaining Time} = \frac{\text{Total Duration} - \text{Current Position}}{\text{Playback Speed}}$$
  - Counts down in real-time as the track plays.
  - Displays total duration adjusted for playback speed (e.g., `-03:30 (05:00)` at 2.0x speed).

- **⏪ 30-Second Quick Seek Buttons**:
  - Dedicated `-30s` rewind and `+30s` fast forward buttons right next to the Play/Pause control for audiobook navigation and quick skips.

- **🔖 Audiobook Resume & Exact Point Bookmarking**:
  - Automatically records and persists exact playback positions across app restarts.
  - Visual bookmark callouts on song cards: `• Resume mm:ss`.
  - Resumes directly from where you left off.

- **🌙 Sleep Timer**:
  - Quick presets: `15m`, `30m`, `45m`, `60m`.
  - Custom duration slider (up to 120 minutes) with real-time countdown display.
  - **End of Track** option: finishes the active audio file then gracefully pauses.
  - `+5 min` and `+15 min` snooze extensions.

- **📋 Custom Playlists & Live Queue**:
  - Segmented **Tracks** and **Playlists** library view.
  - Create and manage custom playlists with persistent storage.
  - Add tracks to playlists with one tap.
  - Live **Queue Sheet** displaying the current playback session with animated equalizer indicator.

- **🚀 Background Playback & Media Notification**:
  - Foreground service using AndroidX Media3 `MediaSessionService`.
  - Notification controls with artwork, play/pause, skip, and seekbar.
  - Headset plug/unplug and audio focus handling.

---

## 🛠️ Architecture & Tech Stack

- **UI Framework**: 100% Jetpack Compose (Material3)
- **Architecture**: Single-Activity, MVVM, Clean Architecture
- **State Management**: Kotlin Coroutines & `StateFlow`
- **Audio Engine**: AndroidX Media3 ExoPlayer (`1.2.1`)
- **Media Notification**: AndroidX Media3 `MediaSessionService`
- **Image Loading**: Coil 3 Compose
- **Target SDK**: Android 14 (API 34)
- **Minimum SDK**: Android 8.0 (API 26)

---

## 🚀 Building & Running

### Prerequisites
- JDK 17
- Android SDK (API 34)

### Build Debug APK
```bash
./gradlew assembleDebug
```
The output APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### Run Unit Tests
```bash
./gradlew test
```

### Install onto Device via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📄 License
Open source under the [MIT License](LICENSE).
