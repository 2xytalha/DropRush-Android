# DropRush! — iOS ↔ Android Feature Parity Matrix

- **Reference iOS Repository:** `https://github.com/2xytalha/TiltFuse` (`main`)
- **Reference iOS Commit:** `ffbabbeb76f812ec5cffafdce4f985d8defabb5b` (*Restore lobby proportions and compact career navigation* + `8fb9d60` *Streamline arcade menus, scope star totals and add weekly event popup*, v1.4.1 / Build 48)
- **Android Repository:** `https://github.com/2xytalha/DropRush-Android` (`com.talhaates.droprush`, minSdk 26 / targetSdk 35, v1.4.1 / versionCode 48)

## 1. Core Gameplay & Physics Parity

| Feature | iOS Implementation (`TiltFuse`) | Android Implementation (`DropRush-Android`) | Status | Notes |
|---|---|---|---|---|
| Board logical coordinates | 360 × 640 (`RoundLayout.sceneSize`), origin bottom-left | 360 × 640 (`RoundLayout.SCENE_SIZE`), exact mapping to Android Canvas | **Completed** | Identical geometry & hit boxes |
| Chamfered block geometry | 64×64 square, `chamferFraction = 0.12` (8-vertex polygon) | Exact 8-vertex `ContactGeometry.corners` + JBox2D `PolygonShape` | **Completed** | SpriteKit uses Box2D internally; JBox2D matches `friction=0.18`, `restitution=0.32`, `linearDamping=0.35`, `150 pt/m` |
| Gravity & Tilt Physics | `JuiceTuning.gravity = -7.84`, `TiltPhysics` deadZone `0.045`, saturation `0.72`, low-pass `13 Hz` | `TiltPhysics` exact constants + `SensorManager` (`TYPE_GRAVITY` + `TYPE_LINEAR_ACCELERATION`, fallback `TYPE_ACCELEROMETER`) | **Completed** | Exact iOS sign/g-unit conversion (`-v / 9.80665`), supports `ROTATION_0/90/180/270` & devices without gyro |
| Drag, Throw & Aim Assist | `ThrowModel` (8 samples / 80ms, gain `0.9`, max `960`), `AimAssist` (`<= 4°`) | Exact port of `ThrowModel`, `AimAssist`, `preciseID` CCD (`isBullet = true`) | **Completed** | Identical feel & speed limits |
| Color Magnet | `ColorMagnet` (`reach=22`, `captureReach=38`, `captureDuration=0.42`, `maxCorrection=310`) | Exact port in `ColorMagnet.kt` + JBox2D impulse application | **Completed** | Identical non-accelerating inward pull & rebound damping |
| Match Detection & Cluster Fuse | `RestingMatchScanner` (60 Hz + contact-change, `matchPadding=9.5`, `cornerPadding=7.5`, `minFaceOverlap=9.6`), `ClusterFuse` (`0.30s` quiet / `0.75s` max) | Exact port of `RestingMatchScanner`, `MatchFinder`, `ClusterFuse`, `RecolorMatchGate` | **Completed** | Exact BFS component & fuse timing parity |
| Cross Blast (4) & Board Clear (5+) | `MatchReward`, `BlastPose` ray intersection, `+5000 + 100*extra`, `0.035s` hitstop, `0.95s` spawn block | Exact port in `MatchReward.kt` & `GameSimulation.kt` | **Completed** | Includes Bomb Festival 3-block cross blasts |
| Ceiling Hazard & Lives | `CeilingLayout` (`inset=10`, `dangerDepth=90`, `tol=1.6`), `CeilingHazard` (`0.9s`/`3.0s`), `RoundLives` (5) | Exact port in `CeilingHazard.kt` | **Completed** | Spawn protection rules preserved verbatim |
| Overflow Countdown | `BoardOverflow` (3s countdown when resting or slow `<0.12*64` & `|spin|<0.15` for `0.15s`) | Exact port in `BoardOverflow` | **Completed** | Immediate overflow in One Life weekly event |
| Endless Rescue (DDA) | `EndlessRescue` (arms `<=0.65`, triggers `>=0.70`, 2 spawns weighted `1.275` for pair colors) | Exact port with Sutherland-Hodgman `areaBelow` clipping | **Completed** | Identical rescue bias |
| Scoring & Difficulty Curve | `ScoreFactor` (`10*chain + level - 1` tenths), `DifficultyProfile` (81 levels, 15s/level, 11 colors, 3 stages, `4.5s` stage prep) | Exact port in `GameplayRules.kt` & `DifficultyProfile.kt` | **Completed** | Preserves all balance constants |
| Fly-By Power-Ups | `FlyBySchedule` & `FlyByFlight`: Color Bomb (Lv5+), Freeze 5s (Lv26+), +5s & 3× Frenzy 7s (Blitz), Daily Flying Star (`60–76s`) | Exact port in `FlyByBonus.kt`, `GameSimulation.kt`, `GameBoardView.kt` | **Completed** | Identical sine arc, hit radius `36`, recolor gate |

## 2. Game Modes

| Mode | iOS Rules | Android Implementation | Status |
|---|---|---|---|
| Endless Flow | 5 lives, 81 levels, 3 stages, Color Bomb & Freeze, Daily Star, auto-save/resume checkpoint | Exact parity including atomic `endless-v1.json` checkpoint & Resume/New drawer | **Completed** |
| 2-Minute Blitz | 120s timer, Fever 5 pts (+0.5s/combo + 5s reward), +5s & 3× Frenzy pickups, 3s overflow | Exact parity | **Completed** |
| Daily Seed | UTC YYYYMMDD deterministic SplitMix64 stream (`^ 0xE7C4021D56295AE3` starters, checksum `6552`), 100 drops, 1.25s interval, 3s grace, share poster & `droprush://daily/v1/<day>` invite | Exact bit-for-bit SplitMix64 parity + 1080×1350 PNG poster via `FileProvider` + deep link | **Completed** |
| Weekly Event | 6 rotating UTC-Monday events (Zero Gravity, Rainbow Rush, Combo Madness, One Life, Speed Storm, Bomb Festival), Bronze/Silver/Gold tiers (60%/80%/100%) | Exact parity (same epoch `2001-01-01` week math & rotation index `1355`, repeat-gold `+5★`) | **Completed** |

## 3. Visual Design, Audio & Haptics

| Area | iOS Implementation | Android Implementation | Status |
|---|---|---|---|
| Brand Assets | `AppIcon.png`, `DropRushWordmark.png`, `ModeStack.png`, `Dock*.png` | Imported & optimized (lossless WebP + adaptive icon mipmaps) | **Completed** |
| Procedural Cosmetics | 12 Block themes, 8 Trails, 7 Bursts, 7 Fields (`ArcadeTextures`, `CosmeticArt`) | Android `Canvas`/`Bitmap` procedural rasterizer (`ArcadeTextures`, `CosmeticArt`) with flipped bottom-up CoreGraphics coordinates & cache | **Completed** |
| Lobby & Navigation | `ArcadeSky`, 5-tab `LobbyDock` with golden Play tab, tilted `ModeStack` with overlaid Settings & unlocked Weekly Event popup trigger, light translucent `RushHeader`/`MenuAction` pills, `ProgressHubTabs` (Career ↔ Local Stats), Weekly Event modal sheet | Jetpack Compose exact layout, `LocalLobbyPrimaryPage`/`LocalLobbyAccent`, WCAG-verified palette (`TiltFuseColors`) & translucent surfaces | **Completed** |
| Launch Animation | `LaunchRoot` (`LaunchSky` `#BBEFFF`, upright `DropRushWordmark`, 3 spring-assembling `IntroBlocks`, `ASSEMBLE` cue at `460ms`, `1.37s` / `0.24s` reduceMotion, `0.25s` / `0.16s` fade-out) | `LaunchIntroOverlay` with exact timings & perceptual spring (`dampingRatio=0.75, stiffness=58.7`) + Android 12+ `values-v31/themes.xml` zero-flash handoff | **Completed** |
| Game View & Performance | `SpriteView` (60/120 Hz, `RenderBudget`) | Choreographer-driven `GameBoardView` (60/90/120+ Hz), zero-alloc draw loop, pre-allocated 384-particle pool, battery/thermal `RenderBudget` | **Completed** |
| Audio | `bgm-32s.wav` + `glass/combo/whoosh.wav` + 29 synthesized 44.1kHz PCM `ArcadeCue`s + `TapSound` + `EffectPitch` | `bgm_32s.ogg` (seamless loop, 93% smaller) + `glass/combo/whoosh.wav` + deterministic 44.1kHz PCM synth for all 29 cues + `TapSound` on dedicated FIFO audio thread | **Completed** |
| Haptics | CoreHaptics (`grab`, `release(0..5)`, `mediumPop`, `heavyPop`, `damage`) + UI light click | `Vibrator`/`VibratorManager` (`VibrationEffect.createOneShot` / `createWaveform` amplitude-scaled, API 26–35) | **Completed** |

## 4. Progression, Economy & Persistence

| System | iOS Implementation | Android Implementation | Status |
|---|---|---|---|
| Daily Missions & Stars | 3 tiered missions (+1/+2/+3 + 1 set bonus), UTC day bitmask receipts (`DayReceipt`), login streak + monthly shield + 3-day (+5★), scoped Lifetime Stars header | Exact idempotent `RewardJournal` & `CollectionProgress` model + `CollectionStore` + `missions.lifetimeStars` scoped banner | **Completed** |
| Cosmetics Shop | Earned / Price / Streak / Event gates, confirmation dialog, anti-double-spend lock, scoped Spendable Balance header | Exact port with atomic persistence, purchase lock, deferred offline wallet cap (`<= 35★`), & `collection.balance` scoped banner | **Completed** |
| Career & Achievements | 100 levels (`n*(120+8n)`), 6 titles, 4 profile frames, milestone stars every 5 levels, 25 achievements (`basisPoints`) grouped into collapsible Earned/Locked cards (4 per page) | Exact port with identical IDs (`droprush.achievement.*.v1`), XP formula, Career ↔ Local Stats hub tabs, & 7-language collapsible paginated achievement groups | **Completed** |
| Menu Badges & Progressive Unlocks | Unseen dots (Missions, Collection, Career, Weekly), sticky unlocks (Collection at 1st star; Career/Weekly at 3 rounds), one-time "New!" banner | Exact port (`MenuBadgeRecord`, `MenuUnlockRecord`, `MenuUXStore`) | **Completed** |
| Tutorial & Onboarding | 8 lessons (5 interactive practice boards + 3 guide cards) | Exact Compose port (`TutorialScreen`) with live tilt+drag practice boards | **Completed** |
| Local Device Stats | `LocalStats` (rounds, avg duration, replays, mode breakdown, Endless losses by level, D1/D7/D30 return visits), excluded from backup | Exact port (`LocalStats`, `LocalStatsStore`) + `backup_rules.xml` / `data_extraction_rules.xml` exclusion | **Completed** |
| Persistence Safety | Atomic writes, corruption recovery backups, serialized background queue | `AtomicFileStore` (`.tmp` + `fsync` + atomic rename), `.recovery`/`.backup` preservation, single-thread ordered writers | **Completed** |

## 5. Platform Services Mapping (Apple → Android)

| Apple Service | Android Counterpart | Status | Offline / Unconfigured Behavior |
|---|---|---|---|
| Game Center Auth & Access Point | Google Play Games Services v2 (`GamesSignInClient`) | **Completed (Modular)** | Safe `OfflinePlayGamesGateway` while `play_games_configured = false`; full local play works without Google sign-in |
| Game Center Achievements (25) | Google Play Games Achievements (`AchievementsClient`) | **Completed (Modular)** | Local `CareerProgress` acts as durable outbox; syncs positive deltas when Play Console IDs are configured & signed in |
| Game Center Leaderboards (4) | Google Play Games Leaderboards (`LeaderboardsClient`) | **Completed (Modular)** | Local best cards always displayed; `LeaderboardQueue` persists pending scores safely |
| CloudKit Private DB (`RushProgress`) | Google Play Games Saved Games (`SnapshotsClient`) behind `CloudTransport` | **Completed (Modular)** | Same `ProgressSnapshot` v2 JSON schema & CRDT merge; safe local-only mode when Play Console is not yet linked |
| CoreHaptics | `VibratorManager` / `Vibrator` (`VibrationEffect`) | **Completed** | Graceful fallback on devices without amplitude control or vibrator |
| `UNUserNotificationCenter` | `WorkManager` + `NotificationManagerCompat` + Android 13+ `POST_NOTIFICATIONS` pre-prompt | **Completed** | Identical `ReminderPlanner` (max 2/day, 1h spacing, UTC streak priority, daytime-only) & 2-stage prompt policy |
| `SFSafariViewController` | AndroidX Browser (`CustomTabsIntent`) | **Completed** | Opens GitHub & Privacy links in Chrome Custom Tabs with fallback to default browser |

## 6. Localization & Accessibility

| Capability | iOS | Android | Status |
|---|---|---|---|
| Supported Languages | 7 (`en`, `tr`, `es`, `de`, `fr`, `ja`, `pt`) | All 7 with complete compile-time checked translation tables (verified by automated tests) | **Completed** |
| In-App Language Switcher | `LanguageDialog` persisted in preferences | Instant reactive Compose + game canvas switch (`LanguageDialogScreen`) persisted in `PreferencesStore` | **Completed** |
| RTL, Orientation & Layout Safety | `supportsRtl`, portrait on iPhone / adaptive on iPad | `android:supportsRtl="true"`, `LayoutDirection` aware, `safeDrawingPadding()`, strict portrait lock on mobile phones (`smallestScreenWidthDp < 600` via `DeviceOrientationPolicy`), portrait + landscape freedom preserved on tablets (`>= 600dp`) | **Completed** |
| Accessibility | Dynamic Type, Reduce Motion, VoiceOver labels/hints | Font scale adaptation (`fontScale >= 1.45f`), `ANIMATOR_DURATION_SCALE == 0f` Reduce Motion, TalkBack semantics, `>= 48dp` touch targets, automated WCAG contrast test (including `0.16`/`0.17` translucent surfaces) | **Completed** |

## 7. Notes for ChatGPT (iOS) & Talha — Platform Differences & Cross-Platform Sync

1. **Cross-Platform Save Sync (iOS ↔ Android):**
   - No unauthorized paid backend infrastructure has been created.
   - Both iOS (`CloudKit`) and Android (`Google Play Games Snapshots v2`) use the exact same `ProgressSnapshot` JSON schema (v2), identical `tiltfuse.*` high-score record keys, and deterministic CRDT merge rules (`RewardJournal`, `CareerProgress`, `records`).
   - **Recommendation for ChatGPT & Talha:** To enable true iOS ↔ Android cloud sync later without lock-in, both platforms can plug a thin shared `CloudTransport` backend (e.g. Sign-in-with-Google / Sign-in-with-Apple + Firestore or Cloudflare Workers/KV storing the exact `ProgressSnapshot` JSON blob with optimistic ETag/version CAS). Zero gameplay or economy redesign is needed on either platform.
2. **Copy Adaptations on Android:**
   - All Apple-branded strings (`Game Center`, `iCloud`, `Apple`) are cleanly adapted to `Google Play Games` / `Google` across all 7 languages, enforced by `LocalizationAndContrastTest`.
3. **Google Play Console Configuration (`res/values/games_ids.xml`):**
   - A single resource file (`app/src/main/res/values/games_ids.xml`) holds `play_games_app_id`, `play_games_configured`, 4 leaderboard IDs, and all 25 achievement IDs. Once Talha creates the app and IDs in Google Play Console, filling those values and setting `play_games_configured=true` activates full Play Games v2 online features with zero code changes.
4. **Yesterday's Daily Seed Leaderboard (Platform API Difference):**
   - Apple GameKit's recurring leaderboard API exposes `loadPreviousOccurrence()` for Yesterday's Daily Seed rankings. Google Play Games Services v2 exposes `TIME_SPAN_DAILY` (current day), `TIME_SPAN_WEEKLY`, and `TIME_SPAN_ALL_TIME`, but does not provide a previous-day occurrence API.
   - On Android, selecting "Yesterday" in Daily Seed Leaderboards displays the player's local yesterday best score card and gracefully falls back to `CareerCopy.NO_YESTERDAY` for global entries. Flagged here for ChatGPT & Talha so both teams are aligned.
5. **Minor iOS Note Observed During Audit (No Changes Made to iOS Repo):**
   - In `TiltFuse/App/RushVisuals.swift`, `rushOrange` on `cream` yields a `4.34:1` contrast ratio (passes WCAG AA Large/Bold text `>= 3.0:1`, slightly under `4.5:1` for small body text). Both platforms currently share identical hex/RGB palette parity; if WCAG AA `>= 4.5:1` is desired even at small sizes on cream surfaces, darkening `rushOrange` slightly (e.g. `rgb(0.72, 0.27, 0.03)`) in a coordinated update across iOS & Android would push it over `4.6:1`.
6. **Zero-Touch Guarantee on iOS Repo:**
   - `2xytalha/TiltFuse` was cloned read-only and never modified.
