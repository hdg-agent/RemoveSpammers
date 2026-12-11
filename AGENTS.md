Issue and PR Guidelines
- If it's about translating, prefer shorter words for UI labels.
- If it's about switching to Material design, make sure to read this discussion first: https://github.com/aj3423/SpamBlocker/issues/684

RemoveSpammers Repository Standards
- **KISS & Modularity**: Keep business logic and formatters in pure Kotlin (`domain/`, `widget/WidgetState.kt`, `ui/theme/ThemePreset.kt`) free of Android framework dependencies whenever practical so they stay fast to test on the JVM.
- **Offline Zero-Network & API 36+ Policy**: Never introduce network/Wi-Fi permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, etc.) or cleartext traffic, and keep `targetSdk >= 36` (Android 16) with Play Store `.aab` compatibility (`bundle.language.enableSplit = false`).
- **Versioning & Signed Releases**: Keep `versionName` in `0.X.Y` and `versionCode` in UTC `YYYYMMDD` (managed via `scripts/bump_version.sh`); releases must ship signed R8 `.apk` + `.aab` artifacts only (no debug fallback). See [Docs/RELEASE_AND_PLAY_STORE.md](Docs/RELEASE_AND_PLAY_STORE.md).
- **Upstream Compatibility**: Keep `namespace = "spam.blocker"` and the core screening engine (`service/`, `db/`, `config/`, `def/`, `util/`) aligned with `aj3423/SpamBlocker`. Preserve existing `spf.*` preference keys and JSON backup compatibility (`Config.kt`). See [UPSTREAM.md](UPSTREAM.md) before modifying engine or schema code.
- **UI & Theme Consistency**: Use Material 3 color roles (`MaterialTheme.colorScheme`) and keep `G.palette` synchronized via `Palette.syncWithScheme` so custom user overrides and preset themes coexist cleanly. Keep UI labels concise across all `values*` string resources to prevent clipping in navigation bars, chips, and Glance widgets.
- **Testing & CI**: Run `./gradlew :app:assembleFdroidRelease :app:bundleGoogleplayRelease :app:testFdroidDebugUnitTest :app:lintFdroidDebug` and `./scripts/verify_release_artifacts.sh` before opening a PR, and include JUnit 5/6 unit tests under `app/src/test/` for new domain, formatting, or theme logic.
- **Commit Convention**: Use atomic [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`, `ci:`, `build:`, `perf:`), and end every commit message with a blank line followed by:
  ```text
  Co-authored-by: hdg-zero <hdg-zero@pm.me>
  ```