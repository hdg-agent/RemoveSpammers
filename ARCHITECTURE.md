# Architecture Overview

RemoveSpammers follows a **KISS (Keep It Simple, Stupid)** modular single-module Android architecture (`:app`), preserving binary/schema/config compatibility with upstream `aj3423/SpamBlocker` while isolating modernized UI, analytics, and Jetpack Glance widgets in clean, testable layers.

- **Module**: `:app` (`namespace = "spam.blocker"`)
- **Application IDs**: `com.hdg.removespammers` (`fdroid`), `com.hdg.removespammers.play` (`googleplay`)
- **SDK Targets**: `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 37`
- **Toolchain**: Kotlin `2.4.21`, AGP `9.5.1`, Gradle `9.8.1`, Compose BOM `2026.09.00`, Glance `1.2.0`, JDK 17 bytecode (JDK 21 in CI)

---

## 1. Package Layout

```text
app/src/main/java/spam/blocker/
├── App.kt, GlobalEvents.kt, GlobalVariables.kt   # Application init, event bus, global mutable state (G)
├── def/Def.kt                                    # Result codes, screening flags, navigation route constants
│
├── service/          [Upstream-Compatible Engine]  # CallScreeningService, SmsReceiver, WapPushReceiver,
│   ├── checker/                                  # NotificationListenerService, PublicSMSScreeningService,
│   ├── bot/                                      # Tile/CustomTile, Checker rules, WorkManager bots/workflows,
│   └── reporting/                                # Auto-report spam pipeline
├── db/               [Upstream-Compatible Storage] # SQLiteOpenHelper (Db.kt) + table DAOs (Call/Sms/Regex/Spam/Api/Bot/Bayes)
├── config/           [Upstream-Compatible Config]  # GZIP + kotlinx.serialization backup/import (Config.kt)
├── util/             [Shared Utilities]           # SharedPref (spf.*), libphonenumber, Naive Bayes, permissions, notifications
│
├── domain/           [Modernized Pure Kotlin]     # ProtectionStats, ScreeningEvent, DailyBucket, StatsCalculator (JVM-testable)
├── data/             [Modernized Repository]      # StatsRepository -> ProtectionSnapshot aggregating SQLite + spf.Global
├── widget/           [Jetpack Glance Widgets]     # WidgetState/WidgetFormatter + 3 Glance AppWidgets & ActionCallbacks
└── ui/
    ├── theme/                                    # ThemePreset, ThemeSchemes, Color, Type, Shape, ThemeState, AppTheme
    ├── dashboard/                                # Protection Dashboard (Home tab), 7-day chart, quick actions, recent list
    ├── history/                                  # Calls & SMS history tabs + ViewModels
    ├── setting/                                  # Rules/Settings tab, EditThemeDialog, rule testing, presets
    ├── widgets/                                  # Material 3 reusable Compose primitives (Section, SwitchBox, BottomNavView, ...)
    └── main/                                     # MainActivity (4-tab Scaffold, SplashScreen, edge-to-edge)
```

### Design Principle: Pure Kotlin Cores
Whenever logic does not require Android `Context`, it lives in framework-free Kotlin (`domain/ProtectionStats.kt`, `widget/WidgetState.kt`, `ui/theme/ThemePreset.kt`) so JUnit Jupiter tests run directly on the JVM in milliseconds without Robolectric or an emulator.

---

## 2. Theme & `Palette` Token Synchronization

RemoveSpammers supports full Material 3 theming while keeping legacy `G.palette.*` consumers working without rewriting every rule screen:

1. **Theme Configuration (`spf.ThemeOptions` + `ThemeState`)**:
   - `ThemeMode`: `SYSTEM`, `LIGHT`, `DARK`, `AMOLED` (pure `#000000` `background` and `surface` with deep `#0D0E12`–`#181B22` containers).
   - `ThemePreset`: `SHIELD_TEAL`, `MIDNIGHT_INDIGO`, `EMERALD_GUARD`, `CRIMSON_DEFENSE`, `SLATE_MINIMAL`.
   - `useDynamicColor`: enables `dynamicLightColorScheme` / `dynamicDarkColorScheme` on Android 12+ (`API >= 31`), patched for AMOLED black when `ThemeMode.AMOLED` is active.
2. **Pure Scheme Resolution (`ThemeSchemes`)**:
   - `ThemeSchemes.colorScheme(preset, darkTheme, amoled)` builds complete Material 3 `ColorScheme` tokens.
   - `ThemeSchemes.semanticColors(preset, darkTheme)` provides accessible `success`, `warning`, and `error` colors.
3. **Non-Destructive `spf.Palette` Sync**:
   - `spf.Palette.Delegate` checks `isCustomized()` (`prefs.contains("color_$key")`).
   - Inside `AppTheme`, `G.palette.syncWithScheme(scheme, semantic)` updates every **uncustomized** delegate (`background`, `textGrey`, `infoBlue`, `teal200`, `disabled`, `success`, `warning`, `error`, `priority`, `regexFlags`) to match the active Material 3 scheme.
   - Any color manually overridden by the user in **Advanced Colors** stays preserved until `Delegate.reset()` or `Palette.resetAll()` clears the `"color_$key"` preference key.

---

## 3. Jetpack Glance Widget Lifecycle & Reactive Updates

RemoveSpammers provides three Material You home screen widgets backed by `androidx.glance:glance-appwidget:1.2.0` and `glance-material3`:

- `ProtectionToggleWidget` (`2×1`): Global protection toggle pill, status indicator, and today's block count.
- `StatsSummaryWidget` (`4×2`): Today / 7-day Calls / 7-day SMS metrics + active rules & spam DB footer.
- `RecentBlockedWidget` (`4×3`): Scrollable `LazyColumn` of up to 6 recent blocked events with quick toggle and deep links.

### Data & Update Flow
1. **Rendering (`provideGlance`)**: Each widget loads a fresh `ProtectionSnapshot` via `StatsRepository.loadSnapshot(context)` and renders inside `GlanceTheme` using Material You `GlanceTheme.colors`.
2. **Interactive Toggle (`ToggleProtectionAction`)**: Tapping the widget toggle flips `spf.Global(ctx).isGloballyEnabled`, updates `G.globallyEnabled.value`, requests a Quick Settings `TileService` refresh, and calls `WidgetUpdater.refreshAllNow(ctx)`.
3. **App-to-Widget Sync (`WidgetUpdater.refreshAll(ctx)`)**: Non-suspend callers (`App.kt` event listeners for `onNewCall`, `onNewSMS`, `historyUpdated`, `configImported`; `Tile.kt`; Dashboard toggle) trigger `Dispatchers.IO` updates across all three widgets.
4. **Deep Linking (`WidgetLaunchIntent`)**: Tapping cards or metrics launches `MainActivity` with `EXTRA_OPEN_TAB` (`dashboard`, `call`, `sms`) using `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP`.

---

## 4. Testing, CI & Commit Conventions

### Verification Commands
```bash
# Build F-Droid debug APK, run JVM unit tests, and run Android Lint
./gradlew :app:assembleFdroidDebug :app:testFdroidDebugUnitTest :app:lintFdroidDebug

# Check upstream aj3423/SpamBlocker status
./scripts/check_upstream.sh
```

### Testing Practices
- **Unit Tests (`app/src/test/`)**: Configured with JUnit Jupiter (`useJUnitPlatform()`) and `isReturnDefaultValues = true` in `app/build.gradle.kts`. Cover `StatsCalculator`, `WidgetFormatter`, and `ThemeSchemes` deterministically on the JVM.
- **CI (`.github/workflows/ci.yml`)**: Runs on every push and PR targeting `master` on `ubuntu-latest` with JDK 21 (`temurin`) and `gradle/actions/setup-gradle@v4`. Optimized for GitHub's free tier: PR debug APKs have a **2-day** retention, failure reports have a **3-day** retention, and green `master` runs store **0 bytes** of Actions artifacts.
- **Auto-Tag & Release (`.github/workflows/release.yml`)**: Automatically tags `v<versionName>` (extracted via `scripts/extract_version.sh`) and publishes GitHub Releases with APK + `SHA256SUMS.txt` when `master` advances to a new version or a `v*` tag is pushed.
- **Upstream Watch (`.github/workflows/upstream-watch.yml`)**: Runs weekly (`cron: '0 8 * * 1'`) to detect new commits or tags in `aj3423/SpamBlocker`, posting reports to Step Summaries and updating a tracking issue without storing Actions artifacts.

### Commit Convention
Use atomic **Conventional Commits** (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`, `ci:`), and end every commit message with a blank line and trailer:

```text
Co-authored-by: hdg-zero <hdg-zero@pm.me>
```
