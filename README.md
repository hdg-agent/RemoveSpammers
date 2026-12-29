<div align="center">
  <img src="Docs/assets/logo.png" alt="RemoveSpammers" width="96" />
  <h1>RemoveSpammers</h1>
  <p><strong>100% Offline, Privacy-First Android Call &amp; SMS Blocker — modernized with Material 3, a Protection Dashboard, Jetpack Glance widgets, and API 36+ Play Store support.</strong></p>
  <p>
    <a href="https://hdg-agent.github.io/RemoveSpammers/"><img src="https://img.shields.io/badge/Website-GitHub%20Pages-007D72" alt="Website" /></a>
    <a href="https://hdg-agent.github.io/RemoveSpammers/obtainium.html"><img src="https://img.shields.io/badge/Get%20it%20on-Obtainium-6F42C1" alt="Add to Obtainium" /></a>
    <a href="https://github.com/hdg-agent/RemoveSpammers/actions/workflows/ci.yml"><img src="https://github.com/hdg-agent/RemoveSpammers/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
    <img src="https://img.shields.io/badge/Offline-Zero%20Network%20Permissions-10B981" alt="Zero Network Permissions" />
    <img src="https://img.shields.io/badge/Target%20API-36%20(Android%2016)-0284C7?logo=android&logoColor=white" alt="Target API 36" />
    <img src="https://img.shields.io/badge/Min%20SDK-29%20(Android%2010%2B)-3DDC84" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Version-0.1.0-00B4D8" alt="Version 0.1.0" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT License" /></a>
    <a href="https://github.com/aj3423/SpamBlocker"><img src="https://img.shields.io/badge/Fork%20of-aj3423%2FSpamBlocker%20(v5.21)-informational" alt="Upstream SpamBlocker" /></a>
  </p>
</div>

---

**RemoveSpammers** is a modernized, 100% offline open-source fork of [**SpamBlocker**](https://github.com/aj3423/SpamBlocker). It keeps SpamBlocker's zero-tracker, local-first screening engine while removing every network permission (`INTERNET`, `ACCESS_NETWORK_STATE`, and Wi-Fi states) at build time, introducing a Material 3 UI, a live Protection Dashboard, home screen widgets, API 36+ Play Store `.aab` packaging, and automated CI quality gates.

## Key Highlights

- **100% Offline by Architecture**: Zero network or Wi-Fi permissions are declared or merged into any APK/AAB (`tools:node="remove"` + automated verification in CI and releases). Your calls, SMS, contacts, and logs never leave your device.
- **Material 3 Design System**:
  - 4 theme modes: **System**, **Light**, **Dark**, and pure-black **AMOLED**.
  - **Material You Dynamic Color** support on Android 12+ (`API 31+`).
  - **5 curated presets** (*Shield Teal*, *Midnight Indigo*, *Emerald Guard*, *Crimson Defense*, *Slate Minimal*) synchronized automatically with `Palette` tokens, plus per-token customization and reset.
- **Protection Dashboard (`Home` tab)**:
  - One-tap global protection toggle with live Call / SMS / MMS screening indicators.
  - Today / 7-day / all-time stats powered by lightweight SQL projections, an interactive **7-day blocked calls vs. SMS chart**, active rules & spam DB counts, quick actions (Test Rule, Quick Block, Appearance, Backup), and recent blocked activity.
- **3 Jetpack Glance Home Screen Widgets**:
  - **Protection Toggle (`2×1`)**: Instant protection switch and today's block counter.
  - **Stats Summary (`4×2`)**: Today, 7-day Calls, and 7-day SMS cards with rule/DB summary and deep links.
  - **Recent Blocked (`4×3`)**: Live scrollable feed of the latest blocked numbers and reasons.
- **Simple & Expert Settings Modes (`Settings` tab)**:
  - Approachable Material 3 **Simple Mode** by default with plain-language filter cards, native language names, and an instant **Simple | Expert** switcher for power-user regex rules, priorities, STIR/SHAKEN, local AI, and offline workflows.
- **French ARCEP Telemarketing Protection**:
  - Built-in one-tap protection for all 22 official French ARCEP commercial telemarketing prefixes (12 Mainland + 10 Overseas across Décisions 2022-1583 and 2025-2215) using exact-length normalized matching with zero foreign false positives and civic general-interest numbers excluded.
- **Custom Brand Identity & Modern Navigation**: Faceted shield adaptive & monochrome icons, updated Quick Settings tile glyphs, Android SplashScreen API (`enableOnBackInvokedCallback="true"`), 4-tab navigation (`Home`, `Calls`, `SMS`, `Settings`), and off-main-thread SQLite/contact loading with LRU avatar caching.
- **Play Store Ready (`API 36+`)**: Targets **Android 16 (`targetSdk = 36`)**, compiles against `API 37`, disables AAB locale splitting for reliable in-app language switching, and enforces signed R8 `.apk` + `.aab` releases.

---

## How It Works

RemoveSpammers screens calls and SMS notifications locally without replacing your default dialer or messaging app, and without a persistent foreground service:

- **Calls**: Uses Android's `CallScreeningService` (`API 29+`) to evaluate local rules before your phone rings and rejects, silences, or answers-and-hangs-up matching spam calls.
- **SMS / MMS**: Intercepts incoming message notifications locally and shows filtered notifications from RemoveSpammers (disable notifications in your SMS app to prevent duplicate alerts). Also implements the optional [SMS Screening Provider protocol](https://github.com/aj3423/SpamBlocker/wiki/SMS-Screening-protocol).

---

## Local Screening Capabilities

| Category | Features |
|---|---|
| **Contacts & Verification** | Contacts, Contact Groups, Contact Prefix ranges (`xxxx11`–`xxxx99`), STIR/SHAKEN attestation |
| **Smart Call Allowance** | Repeated Calls, Dialed Numbers, Answered Numbers, Emergency Call window, Recent Apps, Push Alert, SMS Alert |
| **Local Spam Filtering** | French ARCEP Telemarketing preset (22 official prefixes), imported local Spam Databases (JSON/CSV/TXT), Geolocation & Carrier rules (`libphonenumber`), Local Naive Bayes SMS AI, SMS Bomb OTP flood blocking, Meeting Mode, Off Time |
| **Regex & Local Automation** | Regex workflows for numbers, CNAP, and SMS content; Quick Copy extraction; Schedule & Calendar automation; Rule Testing & compressed JSON backup/restore |

> **Offline Policy Note**: Online-only HTTP query/reporting sections, network-dependent workflow presets (`PhoneBlock`, `FTC Do Not Call`, `Remote Setup`), HTTP/CookieJar workflow actions, and API backup export categories are hidden in offline builds and blocked at runtime (`SecurityException` guard) because network permissions are stripped from all RemoveSpammers builds. Existing rule/config schemas remain preserved for backup import/export compatibility.

---

## Project Documentation

| Document | Purpose |
|---|---|
| **[Website (GitHub Pages)](https://hdg-agent.github.io/RemoveSpammers/)** | Bilingual (FR/EN) project website with interactive Material 3 preview, live French ARCEP tester, 1-click [Obtainium import](https://hdg-agent.github.io/RemoveSpammers/obtainium.html), and hosted [Privacy Policy](https://hdg-agent.github.io/RemoveSpammers/privacy.html) (`site/`, deployed via [`.github/workflows/pages.yml`](.github/workflows/pages.yml)) |
| **[ARCHITECTURE.md](ARCHITECTURE.md)** | Module layout, pure-Kotlin domain core, zero-network guardrails, `Palette` sync, Glance widgets, and threading model |
| **[Docs/RELEASE_AND_PLAY_STORE.md](Docs/RELEASE_AND_PLAY_STORE.md)** | `0.X.Y` / `YYYYMMDD` versioning, signing keystore & GitHub Secrets setup, `.aab` / `.apk` verification, and Play Console checklist |
| **[Docs/PRIVACY POLICY.md](Docs/PRIVACY%20POLICY.md)** | Zero-network privacy policy and Android permission breakdown (hosted at [`privacy.html`](https://hdg-agent.github.io/RemoveSpammers/privacy.html)) |
| **[UPSTREAM.md](UPSTREAM.md)** | Upstream sync policy and cherry-pick workflow from `aj3423/SpamBlocker` |
| **[NOTICE.md](NOTICE.md)** | Attribution and third-party open-source dependency notices |
| **[AGENTS.md](AGENTS.md)** | Contributor and AI coding agent standards |

---

## Build, Release, Tests & Upstream Monitoring

### Prerequisites
- **JDK 17** or **JDK 21**
- **Android SDK** with `platforms;android-37.0` and `build-tools;37.0.0` (configured via `local.properties` `sdk.dir=...` or `ANDROID_HOME`)

### Build, Unit Tests, Lint & Policy Verification

```bash
# Build R8 F-Droid APK, Google Play AAB, run JVM unit tests, and run Android Lint
./gradlew :app:assembleFdroidRelease :app:bundleGoogleplayRelease :app:testFdroidDebugUnitTest :app:lintFdroidDebug

# Verify zero network permissions, API 36+, YYYYMMDD/0.X.Y, and non-debuggable output
./scripts/verify_release_artifacts.sh \
  --apk app/build/outputs/apk/fdroid/release/app-fdroid-release-unsigned.apk \
  --aab app/build/outputs/bundle/googleplayRelease/app-googleplay-release.aab \
  --merged-manifest app/build/intermediates/merged_manifest/googleplayRelease/processGoogleplayReleaseMainManifest/AndroidManifest.xml \
  --min-target-sdk 36 \
  --require-release
```

Product flavors:
- `fdroid`: `com.hdg.removespammers` (`.apk` for GitHub Releases / F-Droid / sideloading)
- `googleplay`: `com.hdg.removespammers.play` (`.aab` for Google Play Console)

### Versioning (`0.X.Y` & `YYYYMMDD`), Signed Releases & Free-Tier CI
- **Zero-MB Green CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml), [`upstream-watch.yml`](.github/workflows/upstream-watch.yml))**: Verifies R8 release builds, Play `.aab`, unit tests, lint, and zero-network invariants on every PR and `master` push; writes summaries to `$GITHUB_STEP_SUMMARY`; stores **0 MB** on green runs and retains failure reports for **3 days**.
- **Signed-Only Automated Releases ([`.github/workflows/release.yml`](.github/workflows/release.yml))**: Requires signing secrets (`ANDROID_SIGNING_KEY`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) — never falls back to debug APKs. Publishes signed `RemoveSpammers-vX.Y.Z-fdroid-release.apk` + `SHA256SUMS.txt` on the public GitHub Release, and saves the signed `RemoveSpammers-vX.Y.Z-googleplay-release.aab` as a **1-day** Actions artifact on the Release run. See [Docs/RELEASE_AND_PLAY_STORE.md](Docs/RELEASE_AND_PLAY_STORE.md).
- **Bump Version**:
  ```bash
  ./scripts/bump_version.sh patch   # Updates versionName (0.X.Y) and sets versionCode (UTC YYYYMMDD)
  ```

### Check Upstream Updates
```bash
./scripts/check_upstream.sh
```

---

## Origin, Attribution & License

RemoveSpammers is built on top of [**aj3423/SpamBlocker**](https://github.com/aj3423/SpamBlocker) (tag `v5.21`, selectively synced through [`ab4410d`](https://github.com/aj3423/SpamBlocker/commit/ab4410d)), created by **aj3423**.

Licensed under the **MIT License** — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).
