# Architecture Overview

RemoveSpammers follows a **KISS (Keep It Simple, Stupid)** modular single-module Android architecture (`:app`), preserving database and JSON backup compatibility with upstream `aj3423/SpamBlocker` while isolating modernized UI, analytics, Jetpack Glance widgets, and zero-network enforcement in clean, testable layers.

- **Module**: `:app` (`namespace = "spam.blocker"`)
- **Application IDs**: `com.hdg.removespammers` (`fdroid`), `com.hdg.removespammers.play` (`googleplay`)
- **Versioning**: `versionName = "0.1.0"` (`0.X.Y`), `versionCode = 20261211` (`YYYYMMDD` UTC)
- **SDK Targets**: `minSdk = 29` (Android 10), `targetSdk = 36` (Android 16 Play Store requirement), `compileSdk = 37`
- **Packaging & Signing**: Play Store App Bundle (`bundle.language.enableSplit = false` for in-app locale switching), R8 code shrinking + resource shrinking (`release`), V2 + V3 APK signing + JAR-signed `.aab`
- **Toolchain**: Kotlin `2.4.21`, AGP `9.5.1`, Gradle `9.8.1`, Compose BOM `2026.09.00`, Glance `1.2.0`, JDK 17 bytecode (JDK 21 in CI)

---

## 1. Package Layout

```text
app/src/main/java/spam/blocker/
├── App.kt, GlobalEvents.kt, GlobalVariables.kt   # Application init, event bus, global state (G)
├── def/Def.kt                                    # Result codes, screening flags, navigation route constants
│
├── service/          [Upstream-Compatible Engine]  # CallScreeningService, SmsReceiver, WapPushReceiver,
│   ├── checker/                                  # NotificationListenerService, PublicSMSScreeningService,
│   └── bot/                                      # Tile/CustomTile, Checker rules, WorkManager schedules
├── db/               [Upstream-Compatible Storage] # SQLiteOpenHelper (Db.kt), HistorySummaryRow SQL projections, DAOs
├── config/           [Upstream-Compatible Config]  # GZIP + kotlinx.serialization backup/import (Config.kt)
├── util/             [Shared Utilities]           # spf.*, ContactsCache + bitmap LruCache, hasInternetPermission, Naive Bayes
│
├── domain/           [Modernized Pure Kotlin]     # ProtectionStats, SettingsMode/SettingsVisibilityPolicy, FrenchArcepPreset (JVM-testable)
├── data/             [Modernized Repository]      # StatsRepository (SQL projections + 500 ms TTL cache), FrenchArcepPresetRepository
├── widget/           [Jetpack Glance Widgets]     # WidgetComponents, WidgetState/Formatter, 3 AppWidgets, debounced WidgetUpdater
└── ui/
    ├── theme/                                    # ThemePreset, ThemeSchemes, Color, Type, Shape, ThemeState, AppTheme
    ├── dashboard/                                # DashboardScreen, HeroProtectionCard, ActivityChartCard, DashboardQuickActions
    ├── history/                                  # Calls & SMS HistoryScreen/List/Card/Fabs + thread-safe HistoryViewModel
    ├── setting/                                  # SettingScreen (Simple|Expert + presetSlot), SimpleSettingsContent, preset/FrenchArcepPresetUi
    ├── widgets/                                  # Material 3 Compose primitives (Section, SwitchBox, BottomNavView, ...)
    └── main/                                     # MainActivity (4-tab Scaffold, SplashScreen, edge-to-edge, one-time ARCEP prompt)
```

### Pure-Kotlin Domain & Threading Model
- **Framework-Free Core**: `domain/ProtectionStats.kt`, `domain/SettingsMode.kt`, `domain/FrenchArcepPreset.kt`, `widget/WidgetState.kt`, and `ui/theme/ThemePreset.kt` avoid Android imports so JUnit Jupiter tests run on the JVM without Robolectric or emulators.
- **SQL Projections & Snapshot Caching**: `HistoryTable` exposes lightweight column projections (`listSummarySince`, `listRecentBlockedSummary`, `countBlockedNonTest`) that skip `fullScreeningLog`/`extraInfo` text blobs; `StatsRepository` caches snapshots for 500 ms per `WidgetUpdater.snapshotVersion` with `invalidateCache()` on data changes.
- **Zero Main-Thread UI I/O**:
  - `HistoryViewModel` loads and filters on `Dispatchers.IO`, guards concurrent reloads with an `AtomicLong` generation token, updates `SnapshotStateList` strictly on `Dispatchers.Main.immediate`, uses chunked `deleteByIds` batches, and computes `unreadCount` via `derivedStateOf`.
  - `HistoryCard` loads contacts, decoded avatars, and geolocation/carrier labels off the main thread via `produceState`, seeded immediately from `ContactsCache` (thread-safe 512-entry LRU) and `Contacts` avatar `LruCache` (64 bitmaps).
  - `SettingScreen`, `SimpleSettingsContent`, `SpamDBDialog`, and `FrenchArcepPresetRepository` execute priority conflict detection, SpamDB/rule counts, and ARCEP rule reads/writes off the main thread on `Dispatchers.IO`.

---

## 2. Zero-Network Policy & API 36+ Hardening

RemoveSpammers enforces a strict **zero-network invariant** across all variants (`fdroidDebug`, `googleplayDebug`, `fdroidRelease`, `googleplayRelease`):

1. **Manifest-Level Stripping (`app/src/main/AndroidManifest.xml`)**:
   - Explicitly removes `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `CHANGE_WIFI_STATE`, and `NEARBY_WIFI_DEVICES` using `tools:node="remove"` so transitive dependencies (such as `androidx.work:work-runtime`) cannot inject network permissions during manifest merging.
   - Omits `android:usesCleartextTraffic` and enables Android 16 predictive back (`android:enableOnBackInvokedCallback="true"`).
   - Marks internal-only activities (`NotificationTrampolineActivity`, `CrashReportActivity`) as `android:exported="false"`.
2. **Runtime & UI Guards**:
   - `Util.hasInternetPermission(ctx)` checks whether `Manifest.permission.INTERNET` is granted at runtime.
   - `SettingsVisibilityPolicy` routes Simple vs Expert Settings modes (`spf.Global.isExpertMode`), hides online-only API sections (*Instant Query* and *Report Number*), filters network-dependent workflow presets (`PhoneBlock`, `FTC Do Not Call`, `Remote Setup`) and `HttpRequest`/`CookieJar` workflow actions in `BotHeader`/`ActionHeader`, and hides `Category.APIS`/`Category.API_TOKENS` from Backup Export offline while preserving full `Config.kt` import compatibility.
   - `HistoryScreen` skips batch spam-API availability queries offline, and `Http.kt` catches `SecurityException` explicitly with a deterministic offline error.
3. **Automated Verification Gate (`scripts/verify_release_artifacts.sh`)**:
   - Inspects built `.apk` permissions via `aapt2 dump permissions`, merged XML manifest, and `.aab` `base/manifest/AndroidManifest.xml` protobuf bytes to verify **0 forbidden network permissions**, `targetSdk >= 36`, `YYYYMMDD` `versionCode`, `X.Y.Z` `versionName`, non-debuggable release builds, and valid release signatures (`apksigner` / `jarsigner`).

---

## 3. Theme & Jetpack Glance Lifecycle

1. **Material 3 + `Palette` Token Sync**:
   - `ThemeSchemes` computes `ColorScheme` and semantic tokens (`success`, `warning`, `error`) for 5 presets (`SHIELD_TEAL`, `MIDNIGHT_INDIGO`, `EMERALD_GUARD`, `CRIMSON_DEFENSE`, `SLATE_MINIMAL`) across `SYSTEM`, `LIGHT`, `DARK`, and pure-black `AMOLED`.
   - `G.palette.syncWithScheme(scheme, semantic)` keeps uncustomized `spf.Palette` tokens aligned with Material 3 while preserving per-token user overrides.
2. **Glance Widgets (`androidx.glance:glance-appwidget:1.2.0`)**:
   - `ProtectionToggleWidget` (`2×1`), `StatsSummaryWidget` (`4×2`), and `RecentBlockedWidget` (`4×3`) share `provideSnapshotGlance`, `WidgetShieldBadge`, and `WidgetToggleSwitch` in `WidgetComponents.kt`.
   - `WidgetUpdater.refreshAll(ctx)` coalesces bursts with a 120 ms debounce, invalidates `StatsRepository` cache, and runs `.updateAll` concurrently across all three widgets.
   - `ToggleProtectionAction` and `DashboardScreen` share `ScreeningToggleController` to synchronize preferences, global UI state, Quick Settings tiles, and home screen widgets.

---

## 4. Testing, CI & Release

### Verification Commands
```bash
# Build R8 APK + Play Store AAB, run JVM unit tests, and run Android Lint
./gradlew :app:assembleFdroidRelease :app:bundleGoogleplayRelease :app:testFdroidDebugUnitTest :app:lintFdroidDebug

# Verify offline zero-network + API 36+ invariants
./scripts/verify_release_artifacts.sh \
  --apk app/build/outputs/apk/fdroid/release/app-fdroid-release-unsigned.apk \
  --aab app/build/outputs/bundle/googleplayRelease/app-googleplay-release.aab \
  --merged-manifest app/build/intermediates/merged_manifest/googleplayRelease/processGoogleplayReleaseMainManifest/AndroidManifest.xml \
  --min-target-sdk 36 \
  --require-release

# Check upstream aj3423/SpamBlocker status
./scripts/check_upstream.sh
```

### CI & Release Automation
- **Unit Tests (`app/src/test/`)**: JUnit Jupiter (`useJUnitPlatform()`) covering `StatsCalculator`, `SettingsVisibilityPolicy`, `FrenchArcepPreset`, `WidgetFormatter`, `ThemeSchemes`, and core regex/in-call screening utilities on the JVM.
- **CI (`.github/workflows/ci.yml`)**: Runs R8 `:app:assembleFdroidRelease`, `:app:bundleGoogleplayRelease`, unit tests, Android Lint, and `verify_release_artifacts.sh`; publishes summaries to `$GITHUB_STEP_SUMMARY` with **0 MB** Actions artifacts retained on green runs (failure reports kept **3 days**).
- **Signed-Only Release (`.github/workflows/release.yml`)**: Validates all 4 signing secrets before tagging/building (no debug APK fallback), verifies both signed artifacts (`--require-release --require-signed`), keeps `googleplay-release.aab` as a **1-day** Actions artifact on the run, tags `v<versionName>`, and publishes `fdroid-release.apk` + `SHA256SUMS.txt` on the GitHub Release. See [Docs/RELEASE_AND_PLAY_STORE.md](Docs/RELEASE_AND_PLAY_STORE.md).
- **Upstream Watch (`.github/workflows/upstream-watch.yml`)**: Runs weekly (`cron: '0 8 * * 1'`) to track `aj3423/SpamBlocker` commits/releases into Step Summaries and a tracking issue without storing Actions artifacts.
