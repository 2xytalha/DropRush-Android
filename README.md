# DropRush! (Android)

Native Android port of **DropRush!** (Kotlin, Jetpack Compose, JBox2D 2D physics), matching the gameplay, visuals, audio, economy, progression, and localization of the iOS reference repository [`2xytalha/TiltFuse`](https://github.com/2xytalha/TiltFuse).

- **Package ID:** `com.talhaates.droprush`
- **Minimum Android Version:** Android 8.0 (API 26)
- **Target Android Version:** Android 16 (API 36)
- **Version:** `1.4.1` (`versionCode = 49`)
- **Reference iOS Commit:** `ffbabbeb76f812ec5cffafdce4f985d8defabb5b` (v1.4.1 / Build 48)

## Project Documentation

- [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) — Android Privacy Policy (English & Turkish)
- [`DATA_SAFETY_REPORT.md`](DATA_SAFETY_REPORT.md) — Google Play Console Data Safety & SDK audit report
- [`store-assets/`](store-assets/) — Google Play Store 512×512 icon, 1024×500 Feature Graphic, and real 1080×1920 Android screenshots
- [`IOS_ANDROID_PARITY.md`](IOS_ANDROID_PARITY.md) — iOS ↔ Android feature parity table and cross-platform coordination notes
- [`PORT_STATUS.md`](PORT_STATUS.md) — Phase-by-phase progress tracker
- [`ARCHITECTURE.md`](ARCHITECTURE.md) — Native Android architecture, JBox2D physics rationale, rendering, audio, persistence, and modular Play Games design
- [`CHANGELOG.md`](CHANGELOG.md) — Release and milestone notes

## Building Locally

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

Bundle (AAB) infrastructure for future Google Play distribution:

```bash
./gradlew bundleRelease
```

## Testing on a Physical Android Device (CI APK)

Every push to `main` triggers **DropRush! Android CI & APK Build** in GitHub Actions, running unit/gameplay/economy/persistence/Compose UI tests, Android Lint, debug APK assembly, and unsigned release AAB verification. Download the ready-to-install APK from the workflow run's **`DropRush-Android-APK`** artifact (`DropRush-1.4.1-debug.apk`).

## Configuring Google Play Games Services v2

The app runs 100% offline/locally by default (`play_games_configured = false`). When ready to enable Google Play Games Sign-In, Leaderboards, Achievements, and Saved Games Snapshots:

1. Fill in `play_games_app_id`, the 4 leaderboard IDs, and the 25 achievement IDs in [`app/src/main/res/values/games_ids.xml`](app/src/main/res/values/games_ids.xml).
2. Set `play_games_configured` to `true`.

