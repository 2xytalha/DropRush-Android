# Changelog

All notable changes to **DropRush! (Android)** are documented in this file.
Reference iOS version: **v1.4.1 (Build 48)** — commit `ffbabbeb76f812ec5cffafdce4f985d8defabb5b` (`2xytalha/TiltFuse`).

## [1.4.1 (Build 49)] — Android 16 (SDK 36), Play Store Privacy/Data Safety & Store Assets

- **Android 16 (API 36) & Build 49:** Upgraded `compileSdk = 36` and `targetSdk = 36`, bumped `versionCode = 49` (keeping `versionName = "1.4.1"`), enabled `android:enableOnBackInvokedCallback="true"`, enforced uncompressed 16 KB page-aligned native libraries (`useLegacyPackaging = false`, verified `0x4000` ELF alignment across all 4 ABIs), enabled `ndk.debugSymbolLevel = "SYMBOL_TABLE"`, and enabled Release Lint (`lintRelease`, 0 errors).
- **Android Privacy Policy & Data Safety Audit:** Added dedicated bilingual Android privacy policy (`PRIVACY_POLICY.md`, linked via `BuildConfig.PRIVACY_POLICY_URL`) without modifying the iOS policy, plus full SDK/permission audit (`DATA_SAFETY_REPORT.md`). Kept Google Play Games passive (`play_games_configured = false`) for clean offline operation.
- **Google Play Store Visual Assets:** Added official `512×512` store icon, `1024×500` Feature Graphic, and 6 authentic `1080×1920` Android screenshots under `store-assets/` (also fixed compact `360dp` spacing on the `ENDLESS` record capsule and `COLLECTION` dock label spotted during visual review).
- **Signed Play Store AAB CI:** Updated `.github/workflows/android-ci.yml` to run Debug + Release Lint, automated 16 KB ELF alignment checks, AAB signature + SHA-1/SHA-256 certificate verification using the existing upload keystore secrets, and `DropRush-Android-Store-Assets` artifact publishing.

## [1.4.1+sync-ffbabbe] — iOS `ffbabbeb` Parity, Launch Animation & Phone Portrait Lock

### iOS Sync (`8fb9d60` & `ffbabbeb`)
- **Streamlined Lobby & Weekly Event Popup:** Removed `LobbyTopBar`; overlaid Home utility buttons directly on the play stack (Settings top-left, unlocked Weekly Event gold trophy with unread badge top-right). Weekly Event now opens in a rounded modal sheet over the lobby with in-sheet Weekly Rankings navigation.
- **Restored Lobby Proportions & Light Surfaces:** Restored original `ModeStack` artwork proportions (`0.98f` portrait / `0.49f` wide, up to `570dp`), upgraded mode record capsules to match mode ramps, switched `RushHeader` and secondary `MenuAction` pills to light white+accent translucent surfaces (`LocalLobbyAccent`), and hid top back buttons on primary dock tabs (`LocalLobbyPrimaryPage`).
- **Scoped Star Wallets:** Missions now displays only Lifetime Stars (`missions.lifetimeStars`) and Collection/Themes displays only Spendable Balance (`collection.balance`).
- **Compact Career Hub & Paginated Achievements:** Updated `ProgressHubTabs` to switch directly between **Career** and **Local Stats**, replaced the Career Local Stats button with Settings, and grouped the 25 achievements into collapsible **Earned** and **Locked** cards paginated 4 per page across all 7 languages.
- **Rankings Polish:** Applied orange header accent and constrained Refresh button width (`245dp`) on `LeaderboardScreen`.

### Android Platform Additions
- **Exact iOS Launch Animation:** Added edge-to-edge `LaunchIntroOverlay` (`LaunchSky` `#BBEFFF`, upright `DropRushWordmark`, 3 spring-assembling `IntroBlocks` staggered at `0ms / 120ms / 260ms` with perceptual spring `dampingRatio = 0.75, stiffness = 58.7`, `ASSEMBLE` audio cue at `460ms`, `1370ms` total / `240ms` reduceMotion, and `250ms` / `160ms` fade-out into the live lobby) paired with `values-v31/themes.xml` (`windowSplashScreenBackground = #BBEFFF`, zero splash exit delay) for a seamless Android 12+ handoff.
- **Portrait Lock on Mobile Phones:** Added `DeviceOrientationPolicy` in `MainActivity` enforcing `SCREEN_ORIENTATION_PORTRAIT` on mobile phones (`smallestScreenWidthDp < 600`) so tilt controls stay stable, while leaving tablets and unfolded foldables (`>= 600dp`) free to rotate between portrait and landscape.
- **Tests & Contrast Verification:** Expanded automated suite to **54/54 passing tests** (0 failed, 0 skipped, 0 Lint errors), including WCAG AA checks for translucent white+accent surfaces (`alpha = 0.16, 0.17`), launch intro rendering, paginated Career achievements, scoped star wallets, Career/Stats hub tabs, and `DeviceOrientationPolicy`.

## [1.4.1] — Complete Android Port (iOS `01c7cc93` Parity)

### Phase 5 — Comprehensive Tests, Performance Audit, Lint, CI & APK/AAB Distribution
- Added 34 new automated tests (total **49 passing tests**, 0 failures, 0 skipped) across `EconomyAndProgressionTest`, `LocalizationAndContrastTest`, `PersistenceAtomicTest`, `ComposeUiTest` (with Robolectric NATIVE Skia rendering for 1080×1350 daily poster verification), plus Android instrumentation tests (`DropRushInstrumentedTest`).
- Audited Android Lint (**0 errors**) and eliminated active-gameplay combo animation recompositions via GPU `graphicsLayer`.
- Configured R8 keep rules (`proguard-rules.pro`) including `ReminderWorker`, `kotlinx.serialization`, and `JBox2D`, verifying both installable debug APK (`16 MB`) and unsigned R8 release AAB (`7.0 MB`).
- Verified full GitHub Actions CI pipeline publishing `DropRush-Android-APK`, `DropRush-Android-Release-AAB-Unsigned`, and `DropRush-Android-Reports`.

### Phase 4 — Progression, Economy, Persistence, Play Games v2, Reminders & Complete UI Wiring
- Ported full progression & economy core models (`CollectionProgress` with `DayReceipt` / monthly streak shield / idempotent CRDT `RewardJournal`, `CloudProgress` `ProgressSnapshot` v2 + 35-star `DeferredWallet`, `LocalStats` D1/D7/D30, `MenuBadges` & sticky `MenuUnlockRecord`, `ReminderPolicy`, 8-lesson `Tutorial`).
- Implemented atomic persistence & stores (`AtomicFileStore`, `EndlessSaveStore`, `PreferencesStore`, `CollectionStore`, `CareerStore`, `LocalStatsStore`, `MenuUXStore`, `ProgressCloudStore`, and central `GameManager`).
- Implemented modular `PlayGamesService` (`PlayGamesV2Gateway` for Auth, Leaderboards, Achievements, and Saved Games Snapshots v2 + safe offline fallback) and `WorkManager`-based `GameReminders` with 7-language notifications and Android 13+ `POST_NOTIFICATIONS` pre-prompt.
- Completed all remaining Jetpack Compose screens (`CosmeticPreview`, `CollectionScreen`, `CareerScreen`, `WeeklyScreen`, `LeaderboardScreen`, 8-lesson interactive `TutorialScreen`, `RoundRewardsCard`, `SettingsScreen`, `LanguageDialogScreen`, `AboutDialogScreen`, `LocalStatsScreen`, `CloudSettingsScreen`, `ReminderPromptOverlay`) and wired `DropRushAppRoot`, `MainActivity`, and `DropRushApplication`.

### Phase 3 — Procedural Art, 60/120+ FPS Game Renderer, Localization & Core Menus
- Ported cosmetic definitions (`Cosmetics.kt` — 12 block themes, 8 trails, 7 bursts, 7 fields), `CareerProgress`, `LeaderboardRules`, and complete 7-language copy catalogs (`en, tr, es, de, fr, ja, pt`) across `GameLanguage`, `CareerCopy`, `CollectionCopy`, `WeeklyCopy`, `LocalStatsCopy`, and `CloudCopy` (with Google Play Games / Cloud Sync terminology for Android).
- Built procedural high-DPI artwork (`ArcadeTextures`, `CosmeticArt`) with exact CoreGraphics coordinate parity, zero-allocation 384-particle `BurstRenderer`, and Choreographer-driven `GameBoardView` supporting 60/90/120+ Hz, `RenderBudget`, multi-touch drag + fly-by bonus taps, power effects, and banners.
- Built Compose Arcade Design System (`DropRushTheme`, `ArcadeIcons`, `LobbyChrome` 5-tab golden dock, `MainMenuScreen` with tilted illustrated `ModeStack`, `GameplayScreen` responsive portrait/landscape HUD, Pause/GameOver overlays, `SettingsControls`, and `DailyResultsScreen` with 1080×1350 PNG poster share).

### Phase 2 — Game Engine, JBox2D Physics, Controls, Audio & Haptics
- Ported all pure-Kotlin gameplay rules with 1:1 iOS balance parity (`Board`, `BlockLayout`, `GameplayRules`, `DifficultyProfile`, `GameMode`, `CeilingHazard`, `ClusterFuse`, `ColorMagnet`, `MatchFinder`, `MatchReward`, `RestingMatchScanner`, `RecolorMatchGate`, `TiltPhysics`, `MotionAssist`, `JuiceTuning`, `RenderBudget`, `RoundLayout`, `FlyByBonus`, `EndlessRescue`, `DailySequence` SplitMix64 checksum `6552`, `WeeklyChallenge`, `DailyMissions`, `EndlessSave`, `ArcadeCue` 29 PCM waveforms, `AudioPlayback`).
- Built `DropRushPhysicsWorld` on JBox2D (`PTM = 150.0`, 8-vertex chamfered squares, U-wall `ChainShape`, roof `EdgeShape`, fixed-timestep 120 Hz accumulator).
- Built pure-JVM `GameSimulation`, Android `AudioManager`, `HapticController` (API 26–35), and `TiltController` (iOS sign/g-unit conversion + accelerometer fallback).
- Verified with 15 passing unit and headless Box2D physics simulation tests (`CoreGameplayRulesTest`, `PhysicsSimulationTest`).

### Phase 1 — Analysis, Architecture & Project Foundation
- Audited full iOS `TiltFuse` codebase at `01c7cc9306794d7a846ba643eeb29f8420e0fb71`.
- Initialized native Android Kotlin + Jetpack Compose project (`com.talhaates.droprush`, minSdk 26, targetSdk 35, Gradle 8.11.1, AGP 8.9.3, Kotlin 2.1.20).
- Configured JBox2D 2D physics, Google Play Games Services v2 (modular), WorkManager, Kotlinx Serialization, Coroutines, Robolectric, Compose UI Test, and Android Lint.
- Imported and optimized official visual and audio assets (`bgm_32s.ogg` seamless loop, lossless WebP lobby/dock sprites, adaptive launcher icons).
- Created coordination docs: `IOS_ANDROID_PARITY.md`, `PORT_STATUS.md`, `ARCHITECTURE.md`, and `CHANGELOG.md`.
