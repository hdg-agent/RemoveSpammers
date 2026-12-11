# Upstream Synchronization Guide

**RemoveSpammers** is a downstream fork of [`aj3423/SpamBlocker`](https://github.com/aj3423/SpamBlocker) (baseline: `ee6d03f` / `v5.21`). This document defines how we track upstream releases and selectively port bugfixes, database migrations, and API presets without disrupting RemoveSpammers' modernized UI, dashboard, or home screen widgets.

---

## 1. Compatibility Boundaries

To keep upstream merges and cherry-picks low-friction:

1. **Preserve the upstream package namespace**: `app/build.gradle.kts` keeps `namespace = "spam.blocker"` even though the Android `applicationId` is `com.hdg.removespammers` (`fdroid`) / `com.hdg.removespammers.play` (`googleplay`).
2. **Keep core packages structurally aligned**:
   - `spam.blocker.service/**` (Call/SMS/MMS screening, Quick Settings tiles, bots/workflows, reporting)
   - `spam.blocker.db/**` (SQLite schema, tables, migrations)
   - `spam.blocker.config/**` (`Config.kt` JSON+GZIP backup/restore models)
   - `spam.blocker.def/**` (`Def.kt` result codes & bit flags)
   - `spam.blocker.util/**` (`SharedPref.kt` preference keys, `PhoneNumber.kt`, Naive Bayes, etc.)
3. **Isolate RemoveSpammers extensions & Offline Invariants**:
   - New layers live in `domain/`, `data/`, `ui/theme/`, `ui/dashboard/`, and `widget/`.
   - `spf.Palette` keeps every upstream preference key (`color_text`, `color_info`, ..., `color_background`) intact and only adds `ThemeOptions` + non-destructive scheme sync (`syncWithScheme`).
   - `strings_removespammers.xml` holds RemoveSpammers-only strings separate from upstream `strings_1..31.xml` so translation updates stay conflict-free.
   - **Zero-network policy**: Never re-enable `INTERNET`, `ACCESS_NETWORK_STATE`, Wi-Fi permissions, or `usesCleartextTraffic` in `AndroidManifest.xml`, and preserve `tools:node="remove"` rules alongside `targetSdk >= 36` and `enableOnBackInvokedCallback="true"`.

---

## 2. Tracking State (`.upstream-sync.json`)

The file [`.upstream-sync.json`](.upstream-sync.json) records our current upstream sync point:

```json
{
  "upstream_repo": "aj3423/SpamBlocker",
  "upstream_branch": "master",
  "baseline_commit": "ee6d03f",
  "baseline_tag": "v5.21",
  "last_checked": "2026-12-10"
}
```

Update `baseline_commit`, `baseline_tag` (when applicable), and `last_checked` whenever upstream commits are ported or verified as non-applicable.

---

## 3. Monitoring Upstream Changes

### Automated Weekly Watch
[`.github/workflows/upstream-watch.yml`](.github/workflows/upstream-watch.yml) runs every Monday at `08:00 UTC` (and via manual `workflow_dispatch`):
- Executes `./scripts/check_upstream.sh --json > upstream.json` and `./scripts/check_upstream.sh --output upstream-report.md`.
- If `ahead_by > 0` or a newer release tag is published, it opens or updates an open GitHub issue titled `[Upstream Watch] New updates in aj3423/SpamBlocker`.

### Manual Check via CLI
Run [`scripts/check_upstream.sh`](scripts/check_upstream.sh) locally at any time:

```bash
# Print Markdown report to stdout
./scripts/check_upstream.sh

# Write Markdown report to a file
./scripts/check_upstream.sh --output upstream-report.md

# Emit structured JSON (used by automation)
./scripts/check_upstream.sh --json
```

The script prefers `gh api` (if `gh` is authenticated or `GH_TOKEN`/`GITHUB_TOKEN` is set) and falls back to `curl` against `https://api.github.com`. Commits are categorized into:
`core-engine`, `database`, `api-presets`, `translations`, `ui`, and `other`.

---

## 4. Porting Workflow

Never merge upstream `master` blindly onto `master`. Always port selectively on a dedicated branch:

1. **Fetch upstream**:
   ```bash
   git remote add upstream https://github.com/aj3423/SpamBlocker.git 2>/dev/null || true
   git fetch upstream --tags
   ```
2. **Create a sync branch** (e.g., `feat/upstream-sync-YYYYMMDD` or `fix/...`):
   ```bash
   git checkout -b feat/upstream-sync-$(date +%Y%m%d)
   ```
3. **Cherry-pick relevant commits**:
   - **Prioritize**: `core-engine` bugfixes, `database` schema/migration fixes, `api-presets` updates, and `translations` fixes in `values*/strings_*.xml`.
   - **Review carefully**: `ui` commits — adapt Material/layout updates to RemoveSpammers' `MaterialTheme.colorScheme` tokens, `ThemeSchemes`, `DashboardScreen`, and Glance widgets rather than reverting modernized UI.
   ```bash
   git cherry-pick -x <upstream-sha>
   ```
4. **Verify release builds, unit tests, lint, and zero-network invariants**:
   ```bash
   ./gradlew :app:assembleFdroidRelease :app:bundleGoogleplayRelease :app:testFdroidDebugUnitTest :app:lintFdroidDebug
   ./scripts/verify_release_artifacts.sh \
     --apk app/build/outputs/apk/fdroid/release/app-fdroid-release-unsigned.apk \
     --aab app/build/outputs/bundle/googleplayRelease/app-googleplay-release.aab \
     --merged-manifest app/build/intermediates/merged_manifest/googleplayRelease/processGoogleplayReleaseMainManifest/AndroidManifest.xml \
     --min-target-sdk 36 \
     --require-release
   ```
5. **Update `.upstream-sync.json`**:
   Set `baseline_commit` to the latest upstream commit reviewed/ported, update `baseline_tag` and `last_checked`, commit with Conventional Commits + trailer (`Co-authored-by: hdg-zero <hdg-zero@pm.me>`), and open a PR into `master`.
