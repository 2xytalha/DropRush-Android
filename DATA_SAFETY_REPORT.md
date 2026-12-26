# DropRush! (Android) — Google Play Data Safety & SDK Audit Report

**Prepared for:** Talha Ateş & ChatGPT (Play Console Submission)  
**App Package:** `com.talhaates.droprush`  
**Release:** `versionName = 1.4.1`, `versionCode = 49` (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)  
**Privacy Policy URL:** `https://github.com/2xytalha/DropRush-Android/blob/main/PRIVACY_POLICY.md`  
**Audit Date:** 26 December 2026

---

## 1. Audited Runtime Dependencies (`releaseRuntimeClasspath`)

Every dependency linked into the Release AAB was inspected:

| Dependency | Purpose | Collects / Transmits User Data in Build 49? |
|---|---|---|
| `org.jetbrains.kotlin:kotlin-stdlib:2.1.20` | Kotlin standard library | **No** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2` | Local async/concurrency | **No** |
| `org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1` | Local JSON persistence | **No** |
| `org.jbox2d:jbox2d-library:2.2.1.1` | Pure-JVM 2D rigid-body physics | **No** |
| `androidx.compose.*` (BOM `2025.05.00`, UI `1.8.1`, Material3 `1.3.2`) | Native UI rendering | **No** |
| `androidx.core:core-ktx:1.15.0`, `androidx.lifecycle:*:2.8.7`, `androidx.activity:activity-compose:1.10.1` | AndroidX lifecycle & edge-to-edge | **No** |
| `androidx.work:work-runtime-ktx:2.10.1` | **100% local** scheduled reminder notifications (`ReminderWorker`) | **No** (no FCM, no remote server, no push token) |
| `androidx.browser:browser:1.8.0` | Opens external links in Chrome Custom Tabs only when user taps | **No** |
| `com.google.android.gms:play-services-games-v2:21.0.0` | Modular Google Play Games v2 client | **No in Build 49** — gated behind `R.bool.play_games_configured = false`; `PlayGamesSdk.initialize()` is **never called** (`DropRushApplication.kt:21`), and `OfflinePlayGamesGateway` handles all calls locally with zero IPC/network traffic |

**Absent SDKs (Confirmed Zero):**
- No AdMob / ad mediation SDKs (none in Build 49)
- No Firebase Analytics / Crashlytics / Messaging (FCM)
- No Meta, AppsFlyer, Adjust, Sentry, Mixpanel, or any third-party analytics/tracking SDK
- No custom backend or HTTP client (`OkHttp`, `Retrofit`, `Ktor`, etc. are absent)

---

## 2. Merged Release Permissions Audit

From `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`:

| Permission | Source | Usage |
|---|---|---|
| `android.permission.VIBRATE` | App manifest | Tactile haptic feedback (`HapticController`) |
| `android.permission.POST_NOTIFICATIONS` | App manifest | Optional local WorkManager reminders on Android 13+ after explicit 2-stage user prompt |
| `android.permission.WAKE_LOCK` | Merged by `androidx.work:work-runtime` | Standard WorkManager job execution |
| `android.permission.ACCESS_NETWORK_STATE` | Merged by `androidx.work:work-runtime` | Standard WorkManager constraint inspection (no network constraints used by `ReminderWorker`) |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Merged by `androidx.work:work-runtime` | Re-scheduling pending local reminders after device reboot |
| `android.permission.FOREGROUND_SERVICE` | Merged by `androidx.work:work-runtime` (`SystemForegroundService`, disabled on API 26+) | Unused by `ReminderWorker` (plain one-shot `Worker`, never calls `setForeground()`) |
| **`android.permission.INTERNET`** | **NOT PRESENT** | **App cannot open direct network connections** |

---

## 3. Exact Google Play Console Form Answers (for Build 49)

### A. App Content → Privacy Policy
- **URL:** `https://github.com/2xytalha/DropRush-Android/blob/main/PRIVACY_POLICY.md`

### B. App Content → Ads
- **Does your app contain ads?** → **No, my app does not contain ads**
  *(Note: When Talha adds AdMob in a future build, update this to "Yes" and update the Data Safety form before submitting that future AAB.)*

### C. App Content → Target Audience & Content
- **Recommended Target Age Group:** **13–15, 16–17, 18 and over** (General audience 13+, NOT under-13 children — keeps future AdMob integration out of Families Policy restrictions).
- **Appeal to children:** **No** (arcade puzzle game for general audiences).

### D. App Content → Data Safety Form (Build 49 — `play_games_configured = false`)
1. **Does your app collect or share any of the required user data types?**
   - **Answer:** **No**
   - **Justification:**
     - Zero network permissions (`INTERNET` is not requested).
     - `play_games_configured = false` prevents `PlayGamesSdk.initialize()` and routes all Play Games / Cloud Sync calls to `OfflinePlayGamesGateway`.
     - All game progress, preferences, and `DropRush/DeviceStats` remain strictly on-device (`DeviceStats` is also excluded from Android Auto Backup and Device Transfer).
     - Sensor data (`TYPE_GRAVITY`, `TYPE_LINEAR_ACCELERATION`, `TYPE_ACCELEROMETER`) is processed ephemerally in memory only.
     - Notifications are 100% local WorkManager notifications with zero push tokens or servers.
     - Daily poster sharing (`FileProvider` + `Intent.ACTION_SEND`) is strictly user-initiated via the Android system share sheet (exempt under Google Play Data Safety policy).
2. **Account creation / Account deletion:**
   - **Does your app allow users to create an account?** → **No**

### E. Future Note — When Google Play Games Services Is Activated (`play_games_configured = true`)
When Talha later fills `app/src/main/res/values/games_ids.xml` and enables `play_games_configured = true`, update the Data Safety form **before** publishing that future update to declare:
- **Collects data:** Yes (optional — only if user signs into Google Play Games / enables Cloud Sync; **not** shared with third parties outside Google Play Games):
  - **Personal info → User IDs:** Google Play Games Player ID (App functionality, optional, encrypted in transit).
  - **App activity → Other actions / Game progress:** High scores, leaderboard rankings, achievements, Saved Games progress snapshot (App functionality, optional, encrypted in transit).
- **Is all of the user data collected by your app encrypted in transit?** → **Yes** (Google Play Services TLS).
- **Do you provide a way for users to request that their data is deleted?** → Users manage/delete Play Games profile & cloud save data via Google Account / Play Games settings; local data is deleted on uninstall.

### F. App Content → App Access / Government / Financial / Health
- **App access:** All functionality is available without special access / login credentials.
- **Government apps:** No.
- **Financial features:** None (in-game stars are purely earned through gameplay; no real-money IAP or billing library).
- **Health features:** None.
