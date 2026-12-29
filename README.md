# App Blocker (Android)

A minimal dark-themed Android app blocker built with **Kotlin + Jetpack Compose** (Material 3).

## Features
- **Single-screen dark UI** (`#121212` charcoal background with teal/emerald accent)
- **Search bar** to filter installed launchable apps
- **Pinned Blocked section** with live ticking blocked-duration timers (`HH:MM:SS` / `Xd HH:MM:SS`)
- **Simple toggle blocking** with a confirmation dialog before unblocking
- **Instant blocking via `AccessibilityService`** (`TYPE_WINDOW_STATE_CHANGED`, `canRetrieveWindowContent="false"`)
- **Persistent state** across restarts via `SharedPreferences` + `StateFlow`
- **Minimal dark block overlay** showing the app icon, name, live blocked duration timer, and a **Close App** button

## Download & Install
1. Download [AppBlocker.apk](releases/AppBlocker.apk?raw=true) (926 KB) directly on your Android phone.
2. Open the APK on your Android phone (Android 8.0+ / API 26+) and allow **Install unknown apps** if prompted.
3. Open **App Blocker**, tap **Open Accessibility Settings**, and enable **App Blocker Protection**.
   - *Android 13+ note:* If the toggle is greyed out for a sideloaded APK, open **Settings → Apps → App Blocker → ⋮ → Allow restricted settings** first.

## Build From Source
```bash
gradle assembleRelease --no-daemon
```
The signed APK will be generated at `app/build/outputs/apk/release/app-release.apk`.
