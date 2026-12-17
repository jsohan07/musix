# Privacy Policy for Musix (`com.sohanjangir.musix`)

**Effective Date:** December 10, 2026  
**Developer:** Sohan Kumar Jangir  
**Contact:** sohankumarjangir2975@gmail.com  

## 1. Overview
Musix is a local-first music and audiobook player with optional public-domain audiobook discovery. Your privacy is fundamental to how the app works: **Musix does not collect, track, sell, or share any personal data.**

## 2. Zero Data Collection & Local Storage
- Musix contains **no analytics SDKs, no crash tracking telemetry, no user accounts, and no advertising libraries**.
- All scanned audio metadata, playback resume bookmarks, playlists, downloaded audiobooks, and theme preferences remain strictly on your device in local application storage.

## 3. Permissions Used & Why
Musix only requests Android system permissions strictly required for local playback and optional public-domain audiobook discovery:
- **Local Audio Access (`READ_MEDIA_AUDIO` on Android 13+ / `READ_EXTERNAL_STORAGE` on Android 12 and below):** Used exclusively to discover audio files stored locally on your device via Android's `MediaStore` API so you can browse and play them. Local audio files are never uploaded or shared.
- **Network Access (`INTERNET`):** Used strictly when you open **Books** to browse, stream, or download free public-domain audiobooks from **LibriVox / Internet Archive (`archive.org`)**. Local music and downloaded books work completely offline.
- **Foreground Media Playback (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`):** Allows audio playback to continue reliably when the app is minimized or the screen is off.
- **Playback Notifications (`POST_NOTIFICATIONS` on Android 13+):** Optional permission used to display media playback controls in your system notification shade and lock screen. Playback continues to work inside the app even if notification permission is declined.

## 4. Data Backup
If Android system backup is enabled on your device, Android may back up your local Musix preferences (bookmarks, playlists, and theme choice) to your personal Google account using Android's standard Auto Backup rules.

## 5. Changes to This Policy
If future versions introduce features that change data handling, this Privacy Policy will be updated alongside the app release.
