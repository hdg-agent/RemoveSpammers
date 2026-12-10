# Notices & Third-Party Attributions

## Origin & Derivative Work Notice

**RemoveSpammers** (`https://github.com/hdg-agent/RemoveSpammers`) is a derivative fork of **SpamBlocker** (`https://github.com/aj3423/SpamBlocker`), originally created and maintained by **aj3423** and contributors under the [MIT License](LICENSE).

- **Upstream Repository**: `https://github.com/aj3423/SpamBlocker`
- **Upstream Baseline**: Commit [`ee6d03f`](https://github.com/aj3423/SpamBlocker/commit/ee6d03f) (`v5.21` + post-release fixes)
- **Original Copyright**: `Copyright (c) 2024 aj3423`
- **Derivative Copyright**: `Copyright (c) 2026 RemoveSpammers Contributors`

All core call/SMS screening, database, automation, and backup capabilities originate from **SpamBlocker** (`namespace = "spam.blocker"`).

## Summary of Derivative Enhancements

RemoveSpammers (`v6.0.0`, `com.hdg.removespammers`) introduces the following additions and modifications on top of the upstream baseline:

- **Material 3 Design System**: Full Material 3 theming (`System`, `Light`, `Dark`, and `AMOLED` modes), Android 12+ Material You Dynamic Color, 5 curated color presets (`Shield Teal`, `Midnight Indigo`, `Emerald Guard`, `Crimson Defense`, `Slate Minimal`), synchronized `Palette` override tracking, and modernized UI widgets.
- **Custom Brand Identity**: Faceted shield adaptive/monochrome launcher icon (`ic_launcher_*`), updated Quick Settings tile drawables, SplashScreen API integration (`androidx.core:core-splashscreen`), and custom logo assets (`Docs/assets/`).
- **Protection Dashboard**: Dedicated `Home` tab featuring live protection status toggle, blocked call/SMS counters, a 7-day activity chart, quick actions, and a recent blocked feed.
- **Jetpack Glance Home Screen Widgets**: Three Material You home screen widgets (`ProtectionToggleWidget`, `StatsSummaryWidget`, `RecentBlockedWidget`) with one-tap protection toggling and deep-link navigation.
- **JVM Unit Test Suite & CI**: Pure-Kotlin `domain/` and `widget/` layers tested with JUnit Jupiter on the JVM, automated via GitHub Actions CI.
- **Upstream Monitoring**: Automated and CLI tooling (`.upstream-sync.json`, `scripts/check_upstream.sh`, `UPSTREAM.md`, `.github/workflows/upstream-watch.yml`) to track and selectively port fixes from `aj3423/SpamBlocker`.

---

## Key Third-Party Open-Source Dependencies

RemoveSpammers incorporates the following open-source libraries (declared in [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and [`app/build.gradle.kts`](app/build.gradle.kts)):

| Library / Component | Artifact | License |
|---|---|---|
| AndroidX Activity Compose | `androidx.activity:activity-compose` | Apache-2.0 |
| AndroidX Browser | `androidx.browser:browser` | Apache-2.0 |
| AndroidX Compose BOM / UI / Material 3 | `androidx.compose:compose-bom`, `ui`, `material3`, `runtime` | Apache-2.0 |
| AndroidX Compose Material Icons Extended | `androidx.compose.material:material-icons-extended` | Apache-2.0 |
| AndroidX Core SplashScreen | `androidx.core:core-splashscreen` | Apache-2.0 |
| AndroidX Jetpack Glance | `androidx.glance:glance-appwidget`, `glance-material3` | Apache-2.0 |
| AndroidX WorkManager | `androidx.work:work-runtime-ktx` | Apache-2.0 |
| Google `libphonenumber` (+ Geocoder & Carrier) | `com.googlecode.libphonenumber:libphonenumber`, `geocoder`, `carrier` | Apache-2.0 |
| JetBrains `kotlinx.serialization` | `org.jetbrains.kotlinx:kotlinx-serialization-json` | Apache-2.0 |
| Reorderable (Calvin-LL) | `sh.calvin.reorderable:reorderable` | Apache-2.0 |
| LazyColumnScrollbar (nanihadesuka) | `com.github.nanihadesuka:LazyColumnScrollbar` | MIT |
| AOSP Telephony MMS/PDU Utilities (inherited) | `app/src/main/java/spam/blocker/util/pdu/` | Apache-2.0 |
| JUnit Jupiter & Platform Launcher (test) | `org.junit.jupiter:junit-jupiter`, `org.junit.platform:junit-platform-launcher` | EPL-2.0 |
| MockK Android & AndroidX Test / Espresso (androidTest) | `io.mockk:mockk-android`, `androidx.test.ext:junit`, `androidx.test.espresso:espresso-core` | Apache-2.0 |
