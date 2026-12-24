# DropRush! — iOS ↔ Android Feature Parity Matrix

- **Reference iOS Repository:** `https://github.com/2xytalha/TiltFuse` (`main`)
- **Reference iOS Commit:** `01c7cc9306794d7a846ba643eeb29f8420e0fb71` (*Refine arcade lobby with a five-tab golden play dock*, v1.4.1 / Build 48)
- **Android Repository:** `https://github.com/2xytalha/DropRush-Android` (`com.talhaates.droprush`, minSdk 26 / targetSdk 35)

## 1. Core Gameplay & Physics Parity

| Feature | iOS Implementation (`TiltFuse`) | Android Implementation (`DropRush-Android`) | Status | Notes |
|---|---|---|---|---|
| Board logical coordinates | 360 × 640 (`RoundLayout.sceneSize`), origin bottom-left | 360 × 640 (`RoundLayout.SCENE_WIDTH`/`HEIGHT`), exact mapping to Android Canvas | Planned (Phase 2) | Identical geometry & hit boxes |
| Chamfered block geometry | 64×64 square, `chamferFraction = 0.12` (8-vertex polygon) | Exact 8-vertex `ContactGeometry.corners` + JBox2D `PolygonShape` | Planned (Phase 2) | SpriteKit uses Box2D internally; JBox2D matches `friction=0.18`, `restitution=0.32`, `linearDamping=0.35`, `150 pt/m` |
| Gravity & Tilt Physics | `JuiceTuning.gravity = -7.84`, `TiltPhysics` deadZone `0.045`, saturation `0.72`, low-pass `13 Hz` | `TiltPhysics` exact constants + `SensorManager` (`TYPE_GRAVITY` + `TYPE_LINEAR_ACCELERATION`, fallback `TYPE_ACCELEROMETER`) | Planned (Phase 2) | Supports `ROTATION_0/90/180/270` and budget devices without gyro |
| Drag, Throw & Aim Assist | `ThrowModel` (8 samples / 80ms, gain `0.9`, max `960`), `AimAssist` (`<= 4°`) | Exact port of `ThrowModel`, `AimAssist`, `preciseID` CCD (`isBullet = true`) | Planned (Phase 2) | Identical feel & speed limits |
| Color Magnet | `ColorMagnet` (`reach=22`, `captureReach=38`, `captureDuration=0.42`, `maxCorrection=310`) | Exact port in `ColorMagnet.kt` + JBox2D impulse application | Planned (Phase 2) | Identical non-accelerating inward pull & rebound damping |
| Match Detection & Cluster Fuse | `RestingMatchScanner` (60 Hz + contact-change, `matchPadding=9.5`, `cornerPadding=7.5`, `minFaceOverlap=9.6`), `ClusterFuse` (`0.30s` quiet / `0.75s` max) | Exact port of `RestingMatchScanner`, `MatchFinder`, `ClusterFuse`, `RecolorMatchGate` | Planned (Phase 2) | Exact BFS component & fuse timing parity |
| Cross Blast (4) & Board Clear (5+) | `MatchReward`, `BlastPose` ray intersection, `+5000 + 100*extra`, `0.035s` hitstop, `0.95s` spawn block | Exact port in `MatchReward.kt` & `GameSimulation.kt` | Planned (Phase 2) | Includes Bomb Festival 3-block cross blasts |
| Ceiling Hazard & Lives | `CeilingLayout` (`inset=10`, `dangerDepth=90`, `tol=1.6`), `CeilingHazard` (`0.9s`/`3.0s`), `RoundLives` (5) | Exact port in `CeilingHazard.kt` | Planned (Phase 2) | Spawn protection rules preserved verbatim |
| Overflow Countdown | `BoardOverflow` (3s countdown when resting or slow `<0.12*64` & `|spin|<0.15` for `0.15s`) | Exact port in `BoardOverflow` | Planned (Phase 2) | Immediate overflow in One Life weekly event |
| Endless Rescue (DDA) | `EndlessRescue` (arms `<=0.65`, triggers `>=0.70`, 2 spawns weighted `1.275` for pair colors) | Exact port with Sutherland-Hodgman `areaBelow` clipping | Planned (Phase 2) | Identical rescue bias |
| Scoring & Difficulty Curve | `ScoreFactor` (`10*chain + level - 1` tenths), `DifficultyProfile` (81 levels, 15s/level, 11 colors, 3 stages, `4.5s` stage prep) | Exact port in `GameplayRules.kt` & `DifficultyProfile.kt` | Planned (Phase 2) | Preserves all balance constants |
| Fly-By Power-Ups | `FlyBySchedule` & `FlyByFlight`: Color Bomb (Lv5+), Freeze 5s (Lv26+), +5s & 3× Frenzy 7s (Blitz), Daily Flying Star (`60–76s`) | Exact port in `FlyByBonus.kt`, `FlyByVisuals`, `PowerEffects` | Planned (Phase 2–3) | Identical sine arc, hit radius `36`, recolor gate |

## 2. Game Modes

| Mode | iOS Rules | Android Implementation | Status |
|---|---|---|---|
| Endless Flow | 5 lives, 81 levels, 3 stages, Color Bomb & Freeze, Daily Star, auto-save/resume checkpoint | Exact parity including `endless-v1.json` atomic checkpoint | Planned (Phase 2–3) |
| 2-Minute Blitz | 120s timer, Fever 5 pts (+0.5s/combo + 5s reward), +5s & 3× Frenzy pickups, 3s overflow | Exact parity | Planned (Phase 2–3) |
| Daily Seed | UTC YYYYMMDD deterministic SplitMix64 stream (`^ 0xE7C4021D56295AE3` starters), 100 drops, 1.25s interval, 3s grace, share poster & `droprush://daily/v1/<day>` invite | Exact parity (identical unsigned 64-bit SplitMix64 sequence) | Planned (Phase 2–4) |
| Weekly Event | 6 rotating UTC-Monday events (Zero Gravity, Rainbow Rush, Combo Madness, One Life, Speed Storm, Bomb Festival), Bronze/Silver/Gold tiers (60%/80%/100%) | Exact parity (same epoch `2001-01-01` week math & rotation index `1355`) | Planned (Phase 2–4) |

## 3. Visual Design, Audio & Haptics

| Area | iOS Implementation | Android Implementation | Status |
|---|---|---|---|
| Brand Assets | `AppIcon.png`, `DropRushWordmark.png`, `ModeStack.png`, `Dock*.png` | Imported & optimized (lossless WebP + adaptive icon mipmaps) | Done (Phase 1) |
| Procedural Cosmetics | 12 Block themes, 8 Trails, 7 Bursts, 7 Fields (`ArcadeTextures`, `CosmeticArt`) | Android `Canvas`/`Bitmap` procedural rasterizer with exact geometry, gradients & cache | Planned (Phase 3) |
| Lobby & Navigation | `ArcadeSky`, `LobbyTopBar`, 5-tab `LobbyDock` with golden Play tab, tilted `ModeStack`, `ProgressHubTabs` | Jetpack Compose exact layout & palette (`TiltFuseColors`) | Planned (Phase 3) |
| Audio | `bgm-32s.wav` + `glass/combo/whoosh.wav` + 29 synthesized 44.1kHz PCM `ArcadeCue`s + `TapSound` + `EffectPitch` | `bgm_32s.ogg` (seamless loop, 93% smaller) + `glass/combo/whoosh.wav` + identical deterministic 44.1kHz PCM synth for all 29 cues + `TapSound` | Planned (Phase 2–3) |
| Haptics | CoreHaptics (`grab`, `release(0..5)`, `mediumPop`, `heavyPop`, `damage`) + UI light click | `Vibrator`/`VibratorManager` (`VibrationEffect.createOneShot` / `createWaveform` amplitude-scaled, API 26–35) | Planned (Phase 2) |

## 4. Progression, Economy & Persistence

| System | iOS Implementation | Android Implementation | Status |
|---|---|---|---|
| Daily Missions & Stars | 3 tiered missions (+1/+2/+3 + 1 set bonus), UTC day bitmask receipts (`DayReceipt`), login streak + monthly shield + 3-day (+5★) | Exact idempotent `RewardJournal` & `CollectionProgress` model | Planned (Phase 4) |
| Cosmetics Shop | Earned / Price / Streak / Event gates, confirmation dialog, anti-double-spend lock | Exact port with atomic persistence & deferred offline wallet cap (`<= 35★`) | Planned (Phase 4) |
| Career & Achievements | 100 levels (`n*(120+8n)`), 6 titles, 4 profile frames, milestone stars every 5 levels, 25 achievements (`basisPoints`) | Exact port with identical IDs (`droprush.achievement.*.v1`) & XP formula | Planned (Phase 4) |
| Menu Badges & Progressive Unlocks | Unseen dots (Missions, Collection, Career, Weekly), sticky unlocks (Collection at 1st star; Career/Weekly at 3 rounds), one-time "New!" banner | Exact port (`MenuBadgeRecord`, `MenuUnlockRecord`) | Planned (Phase 4) |
| Tutorial & Onboarding | 8 lessons (5 interactive practice boards + 3 guide cards) | Exact Compose port with live tilt/drag practice | Planned (Phase 3–4) |
| Local Device Stats | `LocalStats` (rounds, avg duration, replays, mode breakdown, Endless losses by level, D1/D7/D30 return visits), excluded from backup | Exact port + `backup_rules.xml` / `data_extraction_rules.xml` exclusion | Planned (Phase 4) |
| Persistence Safety | Atomic writes, corruption recovery backups, serialized background queue | Atomic temp-file-then-rename JSON writes, `.recovery`/`.backup` preservation, single-thread `CoroutineDispatcher` | Planned (Phase 4) |

## 5. Platform Services Mapping (Apple → Android)

| Apple Service | Android Counterpart | Status | Offline / Unconfigured Behavior |
|---|---|---|---|
| Game Center Auth & Access Point | Google Play Games Services v2 (`GamesSignInClient`) | Planned (Phase 5) | Modular interface; full local play works without Google sign-in |
| Game Center Achievements (25) | Google Play Games Achievements (`AchievementsClient`) | Planned (Phase 5) | Local `CareerProgress` acts as durable outbox; syncs positive deltas when configured & signed in |
| Game Center Leaderboards (4) | Google Play Games Leaderboards (`LeaderboardsClient`) | Planned (Phase 5) | Local best cards always displayed; `LeaderboardQueue` persists pending scores safely |
| CloudKit Private DB (`RushProgress`) | Google Play Games Saved Games (`SnapshotsClient`) behind `CloudTransport` | Planned (Phase 5) | Same `ProgressSnapshot` JSON schema & CRDT merge; safe local-only mode when Play Console is not yet linked |
| CoreHaptics | `VibratorManager` / `Vibrator` (`VibrationEffect`) | Planned (Phase 2) | Graceful fallback on devices without amplitude control or vibrator |
| `UNUserNotificationCenter` | `WorkManager` + `NotificationManagerCompat` + `POST_NOTIFICATIONS` pre-prompt | Planned (Phase 5) | Identical `ReminderPlanner` (max 2/day, 1h spacing, UTC streak priority, no late-night) & 2-stage prompt policy |
| `SKStoreReviewController` | Play In-App Review hook (modular no-op until Play distribution) | Planned (Phase 5) | Respects same 8-round / 120-day cooldown |

## 6. Localization & Accessibility

| Capability | iOS | Android | Status |
|---|---|---|---|
| Supported Languages | 7 (`en`, `tr`, `es`, `de`, `fr`, `ja`, `pt`) | All 7 with complete compile-time checked translation table | Planned (Phase 4) |
| In-App Language Switcher | `LanguageDialog` persisted in preferences | Instant reactive Compose + game canvas switch persisted in preferences | Planned (Phase 4) |
| RTL & Layout Safety | `supportsRtl`, flexible layouts | `android:supportsRtl="true"`, `LayoutDirection` aware, `CompositionLocalProvider`, adaptive scroll/sizing on small screens | Planned (Phase 3–4) |
| Accessibility | Dynamic Type, Reduce Motion, VoiceOver labels/hints | Font scale adaptation, `TRANSITION_ANIMATOR_SCALE` / Reduce Motion support, TalkBack semantics, >= 48dp touch targets | Planned (Phase 3–4) |

## 7. Notes for ChatGPT (iOS) & Talha — Platform Differences & Cross-Platform Sync

1. **Cross-Platform Save Sync (iOS ↔ Android):**
   - No paid backend infrastructure has been created (per project rules).
   - Both iOS (`CloudKit`) and Android (`Google Play Games Snapshots`) share the exact same `ProgressSnapshot` JSON schema (v2) and deterministic CRDT merge rules (`RewardJournal`, `CareerProgress`, `records`).
   - **Recommendation for ChatGPT & Talha:** If cross-platform iOS ↔ Android sync is desired later, the cleanest zero-lock-in path is adding a thin optional `CloudTransport` backend (e.g., Firebase Auth + Firestore / Cloud Functions or Sign-in-with-Google + encrypted snapshot blob) using this exact `ProgressSnapshot` payload — no gameplay or economy changes needed on either platform.
2. **Copy Adaptations on Android:**
   - Apple-branded copy (`iCloud`, `Game Center`, `Apple Game Center privacy`) is localized cleanly to Android equivalents (`Google Play Games` / `Cloud sync` / `Google Play Games privacy`) across all 7 languages while keeping identical meaning and structure.
3. **Weekly Leaderboard & Play Console Setup:**
   - Android uses `res/values/games_ids.xml` as a single drop-in configuration point for the Google Play Games App ID, 4 Leaderboard IDs, and 25 Achievement IDs (matching `docs/gamecenter-1.3.json`).
   - Unlike Apple GameKit recurring leaderboards (`loadPreviousOccurrence()` for Yesterday Daily Seed), Google Play Games v2 provides `TIME_SPAN_DAILY` (current day) and `TIME_SPAN_WEEKLY` / `TIME_SPAN_ALL_TIME`; "Yesterday" historical snapshots are not exposed by Play Games v2's standard API. On Android, the UI gracefully handles this state (`noYesterday` fallback message) and we flag this difference here for ChatGPT & Talha.
4. **No iOS Repo Changes:**
   - `2xytalha/TiltFuse` was cloned read-only as reference and was not modified.
