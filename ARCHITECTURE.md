# DropRush! Android — Technical Architecture

- **Package ID:** `com.talhaates.droprush`
- **Minimum SDK:** Android 8.0 (API 26)
- **Target / Compile SDK:** Android 15 (API 35)
- **Language & UI:** Kotlin 2.1, Jetpack Compose (Material 3 primitives with custom Arcade design system), Coroutines + `StateFlow`
- **Reference iOS Baseline:** `2xytalha/TiltFuse` commit `ffbabbeb76f812ec5cffafdce4f985d8defabb5b`

## 1. Layered Module Structure

All application packages live under `com.talhaates.droprush`:

```
com.talhaates.droprush
├── core/          # Pure Kotlin domain logic (0 Android deps — JVM testable)
│   ├── Board, BlockLayout, ContactGeometry, GameplayRules, DifficultyProfile
│   ├── GameMode, BlitzRound, BoardOverflow, CeilingHazard, ClusterFuse
│   ├── ColorMagnet, MatchFinder, MatchReward, RestingMatchScanner, RecolorMatchGate
│   ├── TiltPhysics, MotionAssist, JuiceTuning, RenderBudget, RoundLayout
│   ├── FlyByBonus, EndlessRescue, EndlessSave, DailySequence, DailyMissions
│   ├── WeeklyChallenge, Cosmetics, CollectionProgress, CareerProgress
│   ├── CloudProgress, LocalStats, MenuBadges, LeaderboardRules, ReminderPolicy
│   ├── Tutorial, ArcadeCue (PCM synth), AudioPlayback, GameLanguage & Copy catalogs
├── physics/       # JBox2D 2D rigid-body world matching SpriteKit Box2D behavior
├── engine/        # GameSimulation (headless game loop + full GameScene port)
├── render/        # Hardware-accelerated GameBoardView, ArcadeTextures, CosmeticArt,
│                  # BurstRenderer, FlyByVisuals, PowerEffects (pre-cached Bitmaps)
├── audio/         # AudioManager (MediaPlayer OGG BGM + SoundPool/AudioTrack SFX + 29 cues)
├── haptics/       # HapticController (VibrationEffect API 26–35)
├── motion/        # TiltController (SensorManager Gravity/LinearAccel + Accel fallback)
├── data/          # Atomic JSON stores (CollectionStore, CareerStore, EndlessSaveStore,
│                  # LocalStatsStore, MenuUXStore, PreferencesStore, RecordStore)
├── services/      # Modular PlayGamesService (v2), CloudSyncService, ReminderScheduler
└── ui/            # Jetpack Compose screens, Arcade theme, LobbyDock, Gameplay HUD,
                   # Pause/Result overlays, Collection, Missions, Career, Weekly, Rankings,
                   # Tutorial, Settings, Language, About, LocalStats, CloudSettings
```

## 2. Physics Engine Choice: Why JBox2D?

Apple SpriteKit's `SKPhysicsWorld` is built directly on **Box2D**. To reproduce identical collisions, corner sliding, stacking stability, resting sleep thresholds, chamfered octagons, and impulse response on Android:

- **Engine:** `org.jbox2d:jbox2d-library:2.2.1.1` (pure JVM port of Box2D).
- **Advantages over custom or JNI engines:**
  1. **1-to-1 Physics Parameters:** Supports exact 8-vertex convex `PolygonShape` (`ContactGeometry.corners`), `ChainShape` for the U-shaped walls/floor, `EdgeShape` for the ceiling, `friction = 0.18f`, `restitution = 0.32f`, `linearDamping = 0.35f`, `density = 1.0f`, `isBullet` CCD for fast throws & incoming blocks, and native sleeping (`isAwake`).
  2. **Exact Scale Parity:** Uses SpriteKit's internal `150.0f` scene points per meter (`PTM = 150f`), so `JuiceTuning.gravity = -7.84 m/s²` applies identically without arbitrary retuning.
  3. **Zero NDK ABI Fragmentation:** Runs identically across `arm64-v8a`, `armeabi-v7a`, `x86_64`, and JVM unit tests (`./gradlew testDebugUnitTest`).
  4. **Refresh-Rate-Independent Fixed Timestep:** Physics steps at fixed `DT = 1.0 / 120.0` seconds via an accumulator (capped at max 4 substeps per frame to prevent spiral-of-death), guaranteeing identical physics on 60 Hz, 90 Hz, 120 Hz, and 144 Hz Android screens.

## 3. Rendering & Performance Architecture

- **Custom Hardware-Accelerated `GameBoardView` (`View` + `Choreographer`):**
  - Integrates seamlessly inside Compose's `RoundLayout` with transparent background (revealing the animated pastel spectrum behind the playfield), rounded corners (`23dp`), and Compose HUD/overlays without `SurfaceView` z-order artifacts across OEM devices.
  - Pre-rasterizes all procedural artwork once (`ArcadeTextures` tiles/fuseRing/ribbon/sparkle/board, `CosmeticArt` trails/particles/fields, `PowerEffects` frost/flame edges, `FlyByVisuals` tokens) into cached `Bitmap`s.
  - Zero per-frame object allocations in `onDraw`: pre-allocated `Paint`, `RectF`, `Matrix`, particle pools (`48` emitters), and reusable buffers.
  - Respects Android Battery Saver (`PowerManager.isPowerSaveMode`), Thermal Status (`PowerManager.currentThermalStatus`, API 29+), and system animation scale (`ANIMATOR_DURATION_SCALE == 0f` → `reduceMotion`) via `RenderBudget` (`full` up to 120 Hz vs `economical` 60 Hz).
  - Automatically pauses simulation, audio, haptics, and sensors on `ON_PAUSE` / `ON_STOP` and saves an atomic Endless Flow checkpoint.

## 4. Audio Architecture

- **Music:** `res/raw/bgm_32s.ogg` (Vorbis quality 6, 638 KB vs 9.0 MB raw WAV) looped seamlessly with `MediaPlayer`, obeying `AudioPlayback` state transitions and Android Audio Focus.
- **Bundled Match SFX:** `glass.wav`, `combo.wav`, `whoosh.wav` loaded into a prewarmed `SoundPool` (12 voices, stage-pitched `1.0 / 0.94 / 0.88` + chain bands `+0% / +3.5% / +7%`).
- **29 Synthesized Arcade Cues + Menu Tap:** Rendered deterministically in memory as 44.1 kHz 16-bit mono PCM using the exact `ArcadeCue` & `TapSound` synthesis math from iOS, loaded into prewarmed `SoundPool` banks (gameplay bank + interface bank) with sequential melodic queue pacing (`melodyReadyAt`).

## 5. Persistence, Economy Safety & Platform Services

- **Atomic Local Storage:** All stores (`CollectionStore`, `CareerStore`, `EndlessSaveStore`, `LocalStatsStore`, `MenuUXStore`) serialize JSON on a single-threaded I/O dispatcher using write-to-`.tmp` + atomic rename. Unreadable files are preserved in `.recovery` / `.backup` before resetting.
- **Economy Integrity:** Identical bitmask `DayReceipt` ledger, per-week `WeeklyClaim` receipts, per-installation monotonic `CareerStream` sequence numbers, purchase lock (`purchasing`), and bounded deferred offline spend (`DeferredWallet.LIMIT = 35`) prevent double rewards, double purchases, or star loss.
- **Modular Play Games & Cloud Sync:**
  - `PlayGamesGateway` abstracts Google Play Games Services v2 (`GamesSignInClient`, `LeaderboardsClient`, `AchievementsClient`, `SnapshotsClient`).
  - When `res/bool/play_games_configured` is `false` (default until Play Console setup), the gateway stays cleanly in local/offline mode with zero crashes or forced sign-in popups.
  - **Cross-Platform iOS ↔ Android Sync:** Deliberately deferred without adding unauthorized paid services. Because both platforms share the identical `ProgressSnapshot` v2 schema and CRDT merge semantics, a shared cross-platform transport can be plugged in cleanly after ChatGPT and Talha decide on the backend strategy.
- **Notifications:** `ReminderPlanner` (pure Kotlin, identical rules to iOS: max 2/day, 1h spacing, UTC streak protection priority, daytime-only) schedules one-shot `WorkManager` requests with Android 13+ `POST_NOTIFICATIONS` two-stage pre-prompt consent.

## 6. Launch Experience & Responsive Orientation Policy

- **Seamless iOS-Matched Launch Animation:**
  - `res/values-v31/themes.xml` configures `android:windowSplashScreenBackground = @color/launch_sky` (`#BBEFFF`) with `windowSplashScreenAnimationDuration = 0`, handing off directly into Compose's edge-to-edge `LaunchIntroOverlay` with zero blank-frame flash.
  - `LaunchIntroOverlay` renders the upright `DropRushWordmark` and 3 spring-assembling `IntroBlocks` (`Honey` 0ms, `Coral` 120ms, `Blue` 260ms, `dampingRatio = 0.75f`, `stiffness = 58.7f` matching SwiftUI `.spring(duration: 0.82, bounce: 0.25)`), triggers `ArcadeCue.ASSEMBLE` at 460ms, and cross-fades cleanly into the live lobby (`250ms` normal / `160ms` reduceMotion after `1370ms` / `240ms`).
- **Phone Portrait Lock vs. Tablet Freedom (`DeviceOrientationPolicy`):**
  - `MainActivity` evaluates `configuration.smallestScreenWidthDp` in `onCreate` and `onConfigurationChanged`: phones (`< 600dp`) are locked to `SCREEN_ORIENTATION_PORTRAIT` so tilt steering never rotates unexpectedly mid-play, while tablets and unfolded foldables (`>= 600dp`) remain `SCREEN_ORIENTATION_UNSPECIFIED` to support both portrait and landscape layouts.
