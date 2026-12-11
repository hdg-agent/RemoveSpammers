<div align="center">
  <img src="Docs/assets/logo.png" alt="RemoveSpammers" width="96" />
  <h1>RemoveSpammers</h1>
  <p><strong>Privacy-first Android Call &amp; SMS Blocker — modernized with Material 3, a Protection Dashboard, and Jetpack Glance widgets.</strong></p>
  <p>
    <a href="https://github.com/hdg-agent/RemoveSpammers/actions/workflows/ci.yml"><img src="https://github.com/hdg-agent/RemoveSpammers/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
    <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Version-6.0.0-00B4D8" alt="Version 6.0.0" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT License" /></a>
    <a href="https://github.com/aj3423/SpamBlocker"><img src="https://img.shields.io/badge/Fork%20of-aj3423%2FSpamBlocker%20(v5.21)-informational" alt="Upstream SpamBlocker" /></a>
  </p>
</div>

---

**RemoveSpammers** is a modernized, open-source fork of [**SpamBlocker**](https://github.com/aj3423/SpamBlocker). It keeps SpamBlocker's zero-tracker, local-first call and SMS screening engine while introducing a cohesive Material 3 interface, a live Protection Dashboard, home screen widgets, automated CI testing, and upstream sync tooling.

## What's New in RemoveSpammers

- **Material 3 Design System**:
  - 4 theme modes: **System**, **Light**, **Dark**, and pure-black **AMOLED**.
  - **Material You Dynamic Color** support on Android 12+ (`API 31+`).
  - **5 curated presets** (*Shield Teal*, *Midnight Indigo*, *Emerald Guard*, *Crimson Defense*, *Slate Minimal*) synchronized automatically with `Palette` tokens, plus per-token color customization and reset.
- **Protection Dashboard (`Home` tab)**:
  - One-tap global protection toggle with live call/SMS screening indicators.
  - Today / 7-day / all-time stats, an interactive **7-day blocked calls vs. SMS chart**, active rules & spam DB counts, quick actions (Rule Test, Quick Block, Appearance, Backup), and recent blocked activity.
- **3 Jetpack Glance Home Screen Widgets**:
  - **Protection Toggle (`2×1`)**: Instant protection switch and today's block counter.
  - **Stats Summary (`4×2`)**: Today, 7-day Calls, and 7-day SMS cards with rule/DB summary and deep links.
  - **Recent Blocked (`4×3`)**: Live scrollable feed of the latest blocked numbers and reasons.
- **Custom Brand Identity**: Faceted emerald-to-cyan shield adaptive & monochrome icons, updated Quick Settings tile glyphs, Android SplashScreen API integration, and streamlined 4-tab navigation (`Home`, `Calls`, `SMS`, `Rules`).
- **Quality & Upstream Tooling**: JUnit Jupiter JVM unit tests, GitHub Actions CI, and automated weekly upstream monitoring against `aj3423/SpamBlocker`.

---

## How It Works

RemoveSpammers screens calls and SMS notifications without replacing your default dialer or messaging app, and does not require a persistent foreground service.

- **Calls**: Uses Android's `CallScreeningService` (`API 29+`) to evaluate rules before your phone rings and rejects, silences, or answers-and-hangs-up matching spam calls.
- **SMS / MMS**: Intercepts incoming message notifications and shows filtered notifications from RemoveSpammers (disable notifications in your SMS app to prevent duplicate alerts). Also implements the optional [SMS Screening Provider protocol](https://github.com/aj3423/SpamBlocker/wiki/SMS-Screening-protocol).

---

## Core Screening Capabilities (Inherited from SpamBlocker)

| Category | Features |
|---|---|
| **Contacts & Verification** | Contacts, Contact Groups, Contact Prefix ranges (`xxxx11`–`xxxx99`), STIR/SHAKEN attestation |
| **Smart Call Allowance** | Repeated Calls, Dialed Numbers, Answered Numbers, Emergency Call window, Recent Apps, Push Alert, SMS Alert |
| **Spam Detection** | Downloadable Spam Databases (e.g., FTC-DNC), Geolocation & Carrier rules, Local Naive Bayes SMS AI, SMS Bomb OTP flood blocking, Meeting Mode, Off Time |
| **Regex & Automation** | Regex workflows for numbers, CNAP, and SMS content; Quick Copy extraction; Schedule & Calendar automation; Instant Query & Spam Reporting API presets (e.g., PhoneBlock) |

---

## Architecture & Project Docs

RemoveSpammers keeps `namespace = "spam.blocker"` and the core engine (`service/`, `db/`, `config/`, `def/`, `util/`) compatible with upstream `aj3423/SpamBlocker`, while organizing new functionality into `domain/`, `data/`, `ui/theme/`, `ui/dashboard/`, and `widget/`.

- **[ARCHITECTURE.md](ARCHITECTURE.md)** — Module layout, `ThemeSchemes` & `Palette` sync, Glance widget lifecycle, testing & commit conventions.
- **[UPSTREAM.md](UPSTREAM.md)** — Upstream sync policy and selective cherry-pick workflow from `aj3423/SpamBlocker`.
- **[NOTICE.md](NOTICE.md)** — Full attribution and third-party open-source dependency notices.
- **[Docs/PRIVACY POLICY.md](Docs/PRIVACY%20POLICY.md)** — Local-first privacy policy and permission breakdown.
- **[AGENTS.md](AGENTS.md)** — Repository contributor and AI assistant guidelines.

---

## Build, Test & Upstream Monitoring

### Prerequisites
- **JDK 17** or **JDK 21**
- **Android SDK** with `platforms;android-37.0` and `build-tools;37.0.0` (configured via `local.properties` `sdk.dir=...` or `ANDROID_HOME`)

### Build, Unit Tests & Lint
```bash
# Assemble F-Droid debug APK, run JVM unit tests, and run Android Lint
./gradlew :app:assembleFdroidDebug :app:testFdroidDebugUnitTest :app:lintFdroidDebug
```

Product flavors:
- `fdroid`: `com.hdg.removespammers`
- `googleplay`: `com.hdg.removespammers.play`

### Automated Tagging, Releases & Free-Tier Artifact Policy
- **CI Storage Hygiene (`.github/workflows/ci.yml`, `upstream-watch.yml`)**: Pull-request debug APKs expire in **2 days**, failure test/lint reports expire in **3 days** (0 bytes uploaded on green `master` runs), and upstream reports write directly to GitHub Step Summaries.
- **Auto-Tag & Release (`.github/workflows/release.yml`)**: Pushing to `master` with a new `versionName` (or pushing a `vX.Y.Z` tag) automatically validates tests + lint, builds the APK + `SHA256SUMS.txt`, creates the Git tag, and publishes a GitHub Release (`fdroid` release build if signing secrets are configured, otherwise debug fallback).
- **Bump Version**:
  ```bash
  # Increment versionCode and update versionName (major | minor | patch | X.Y.Z)
  ./scripts/bump_version.sh patch
  ```

### Check Upstream Updates
```bash
# Human-readable Markdown report comparing against .upstream-sync.json
./scripts/check_upstream.sh

# Write report to file or emit JSON for CI
./scripts/check_upstream.sh --output upstream-report.md
./scripts/check_upstream.sh --json
```

---

## Limitations & Privacy

- **Android 10+ (`minSdk = 29`)**: Android 9 and older are not supported.
- **No RCS / Auto-Delete SMS**: System restrictions prevent third-party screening apps from deleting SMS records or screening RCS chats.
- **Zero Telemetry**: No ads, no analytics SDKs, and no background network calls unless explicitly enabled by the user (spam DB downloads, API queries, or reporting). See [Docs/PRIVACY POLICY.md](Docs/PRIVACY%20POLICY.md).

---

## Origin, Attribution & License

RemoveSpammers is proudly built on top of [**aj3423/SpamBlocker**](https://github.com/aj3423/SpamBlocker) (baseline [`ee6d03f`](https://github.com/aj3423/SpamBlocker/commit/ee6d03f) / `v5.21`), created by **aj3423**.

Licensed under the **MIT License** — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md) for full copyright and third-party dependency details.
