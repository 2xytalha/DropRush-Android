# DropRush! (Android)

Native Android port of **DropRush!** (Kotlin, Jetpack Compose, JBox2D 2D physics), matching the gameplay, visuals, audio, economy, progression, and localization of the iOS reference repository [`2xytalha/TiltFuse`](https://github.com/2xytalha/TiltFuse).

- **Package ID:** `com.talhaates.droprush`
- **Minimum Android Version:** Android 8.0 (API 26)
- **Target Android Version:** Android 15 (API 35)
- **Reference iOS Commit:** `01c7cc9306794d7a846ba643eeb29f8420e0fb71` (v1.4.1 / Build 48)

## Project Documentation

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
