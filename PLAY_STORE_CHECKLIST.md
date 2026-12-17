# Google Play Store Publishing Checklist — Musix

This checklist covers every technical and policy requirement for publishing **`com.sohanjangir.musix`** on Google Play Console.

---

## 1. App Identity & Naming
- **Unique Package ID (`applicationId`)**: `com.sohanjangir.musix`
- **Launcher Name (`app_name`)**: `Musix`
- **Recommended Google Play Store Listing Title (max 30 chars)**:
  `Musix: Local Audio & Books` (26 characters — distinguishes from generic `"Musix - Music Player"` apps and avoids impersonation/spam flags).
- **Short Description (max 80 chars)**:
  `Local music & free LibriVox audiobook player with speed, bookmarks & sleep timer.`

---

## 2. Technical Requirements Implemented in Code
- [x] **Target & Compile SDK 36 (Android 16)**: Complies with Google Play's August 31, 2026+ mandate.
- [x] **Edge-to-Edge Compliance**: `enableEdgeToEdge()` in `MainActivity` + `WindowInsets.safeDrawing` in `DashboardScreen`.
- [x] **Predictive Back Compliance**: `android:enableOnBackInvokedCallback="true"` + Compose `BackHandler`.
- [x] **16 KB Memory Page Size Compliance**: Pure Kotlin/AndroidX Media3 with `jniLibs.useLegacyPackaging = false`.
- [x] **Android 12+ Backup Rules**: Explicit `full_backup_content.xml` and `data_extraction_rules.xml`.
- [x] **R8 Code Shrinking & Resource Shrinking**: Enabled in `release` build with `proguard-rules.pro` rules for Media3 and Coroutines.
- [x] **In-App About & Privacy Disclosure**: Accessible from header Info icon (`AboutPrivacyDialog`).

---

## 3. Generate Upload Keystore & Signed `.aab` (Required by Play Store)

Google Play requires **Android App Bundles (`.aab`)**, never raw `.apk` files, signed with an upload key.

1. Generate your upload keystore (one-time, keep `.jks` safe and NEVER commit to Git):
   ```bash
   keytool -genkey -v -keystore release-upload-key.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Copy `keystore.properties.example` to `keystore.properties` (already in `.gitignore`) and fill in your passwords.
3. Build the signed release bundle:
   ```bash
   ./gradlew bundleRelease
   ```
   Output bundle: `app/build/outputs/bundle/release/app-release.aab`

---

## 4. Google Play Console Declarations (To Avoid Review Rejections)

### A. Privacy Policy URL
1. Host [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) on GitHub Pages (or a public HTTPS webpage).
2. Add the HTTPS URL in:
   - **Play Console -> App content -> Privacy policy**
   - `app/src/main/res/values/strings.xml` (`privacy_policy_url`) before building the release `.aab`.

### B. Data Safety Form
- **Does your app collect or share any of the required user data types?** -> **No** (no user accounts, no analytics/ads; `INTERNET` is used only to query/stream/download public-domain audiobooks from `archive.org`).

### C. Foreground Service Declaration (`mediaPlayback`)
In **Play Console -> App content -> Foreground service permissions**:
- Select **`mediaPlayback`**.
- **Use case**: Offline local music and audiobook playback continuing while the app is backgrounded or screen is locked.
- **User impact if stopped**: Audio playback halts immediately when minimizing the app or turning off the screen.
- **Demonstration video**: Record a 15–30 second unlisted YouTube screen recording showing:
  1. Opening Musix and playing a local audio file.
  2. Minimizing the app / locking the screen while audio continues and media notification controls work.

### D. Sensitive Permissions (`READ_MEDIA_AUDIO`)
In **Play Console -> App content -> Sensitive permissions / Photo and Video or Music/Audio**:
- Explain that Musix is a **dedicated offline music and audiobook library player** whose core function is indexing and playing a user's local audio library via `MediaStore.Audio.Media`, including persistent position resume and custom playlists across tracks (making a one-off single-file picker insufficient).

### E. Closed Testing (Personal Developer Accounts)
- If publishing under a personal Google Play Developer account created after November 2023, remember to complete the **12 testers opted-in for 14 continuous days** closed testing requirement before requesting production access.
