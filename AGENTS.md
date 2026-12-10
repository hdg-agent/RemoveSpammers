Issue and PR Guidelines
- If it's about translating, prefer shorter words for UI labels.
- If it's about switching to Material design, make sure to read this discussion first: https://github.com/aj3423/SpamBlocker/issues/684

RemoveSpammers Repository Standards
- **KISS & Modularity**: Keep business logic and formatters in pure Kotlin (`domain/`, `widget/WidgetState.kt`, `ui/theme/ThemePreset.kt`) free of Android framework dependencies whenever practical so they stay fast to test on the JVM.
- **Upstream Compatibility**: Keep `namespace = "spam.blocker"` and the core screening engine (`service/`, `db/`, `config/`, `def/`, `util/`) aligned with `aj3423/SpamBlocker`. Preserve existing `spf.*` preference keys and JSON backup compatibility (`Config.kt`). See [UPSTREAM.md](UPSTREAM.md) before modifying engine or schema code.
- **UI & Theme Consistency**: Use Material 3 color roles (`MaterialTheme.colorScheme`) and keep `G.palette` synchronized via `Palette.syncWithScheme` so custom user overrides and preset themes coexist cleanly. Keep UI labels concise across all `values*` string resources to prevent clipping in navigation bars, chips, and Glance widgets.
- **Testing & CI**: Run `./gradlew :app:assembleFdroidDebug :app:testFdroidDebugUnitTest :app:lintFdroidDebug` before committing or opening a PR, and include JUnit 5/6 unit tests under `app/src/test/` for new domain, formatting, or theme logic.
- **Commit Convention**: Use atomic [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`, `ci:`), and end every commit message with a blank line followed by:
  ```text
  Co-authored-by: hdg-zero <hdg-zero@pm.me>
  ```