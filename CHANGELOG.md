# Changelog

All notable changes to **DropRush! (Android)** are documented in this file.
Reference iOS version: **v1.4.1 (Build 48)** — commit `01c7cc9306794d7a846ba643eeb29f8420e0fb71` (`2xytalha/TiltFuse`).

## [Unreleased]

### Phase 1 — Analysis, Architecture & Project Foundation
- Audited full iOS `TiltFuse` codebase at `01c7cc9306794d7a846ba643eeb29f8420e0fb71`.
- Initialized native Android Kotlin + Jetpack Compose project (`com.talhaates.droprush`, minSdk 26, targetSdk 35, Gradle 8.11.1, AGP 8.9.3, Kotlin 2.1.20).
- Configured JBox2D 2D physics, Google Play Games Services v2 (modular), WorkManager, Kotlinx Serialization, Coroutines, Robolectric, Compose UI Test, and Android Lint.
- Imported and optimized official visual and audio assets (`bgm_32s.ogg` seamless loop, lossless WebP lobby/dock sprites, adaptive launcher icons).
- Created coordination docs: `IOS_ANDROID_PARITY.md`, `PORT_STATUS.md`, `ARCHITECTURE.md`, and `CHANGELOG.md`.
