# Release, Signing & Google Play Store Guide

RemoveSpammers ships **signed, R8-optimized, 100% offline** Android binaries built for direct/F-Droid distribution (`.apk`) and Google Play Store distribution (`.aab`).

---

## 1. Versioning Policy (`0.X.Y` / `YYYYMMDD`)

Configured in [`app/build.gradle.kts`](../app/build.gradle.kts):

- **`versionName`**: Semantic `0.X.Y` format (starting at `0.1.0`).
- **`versionCode`**: UTC date integer `YYYYMMDD` (for example `20261211`).
  - Matches Google Play's monotonic integer requirement (`1 .. 2100000000`).
  - If multiple releases occur on the same UTC day, [`scripts/bump_version.sh`](../scripts/bump_version.sh) automatically increments `versionCode` by `+1` with a warning so Play Store upgrades never fail due to a non-increasing code.

### Bumping Version

```bash
# Preview the next version without modifying files
./scripts/bump_version.sh patch --dry-run

# Apply a patch, minor, major, or explicit 0.X.Y update
./scripts/bump_version.sh patch          # 0.1.0 -> 0.1.1 (YYYYMMDD)
./scripts/bump_version.sh minor          # 0.1.1 -> 0.2.0 (YYYYMMDD)
./scripts/bump_version.sh 0.3.0 --date 20261220

# Read current values in shell or JSON
./scripts/extract_version.sh --json
```

---

## 2. Release Keystore & GitHub Actions Secrets

[`.github/workflows/release.yml`](../.github/workflows/release.yml) **never falls back to debug APKs**. Every GitHub Release requires all four signing secrets to be configured on GitHub (**Settings → Secrets and variables → Actions**).

### One-Time Keystore Generation (Local Machine)

> [!CAUTION]
> Keep your `.jks` keystore and passwords strictly offline/in a password manager. Never commit keystore files to Git.

```bash
# 1. Generate a 4096-bit RSA release signing keystore
keytool -genkeypair -v \
  -keystore removespammers-release.jks \
  -alias removespammers \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000

# 2. Base64-encode cleanly on a single line (Linux)
base64 -w 0 removespammers-release.jks > keystore.b64
# (macOS: base64 -i removespammers-release.jks | tr -d '\n' > keystore.b64)
```

### Required Repository Secrets

| Secret Name | Value |
|---|---|
| `ANDROID_SIGNING_KEY` | Contents of `keystore.b64` (base64-encoded `.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password passed to `keytool` |
| `ANDROID_KEY_ALIAS` | Key alias (for example `removespammers`) |
| `ANDROID_KEY_PASSWORD` | Key password (same as keystore password for PKCS12 JKS) |

Once added, pushing to `master` with a new `versionName` (or pushing tag `vX.Y.Z`, or manually triggering **Release** via `workflow_dispatch`) will:
1. Verify all 4 secrets exist before creating any Git tag.
2. Run `:app:testFdroidDebugUnitTest` and `:app:lintFdroidDebug`.
3. Build R8-minified signed artifacts:
   - `RemoveSpammers-v<versionName>-fdroid-release.apk` (`com.hdg.removespammers`)
   - `RemoveSpammers-v<versionName>-googleplay-release.aab` (`com.hdg.removespammers.play`)
4. Enforce [`scripts/verify_release_artifacts.sh`](../scripts/verify_release_artifacts.sh) (`--require-release --require-signed`).
5. Upload the signed Play Store `.aab` + `SHA256SUMS-playstore.txt` as a **1-day** GitHub Actions workflow artifact on the Release run (keeping it off public GitHub Releases while within GitHub Free limits).
6. Create Git tag `v<versionName>` and publish the public GitHub Release with `RemoveSpammers-v<versionName>-fdroid-release.apk` and `SHA256SUMS.txt`.

---

## 3. Local Release Build & Verification

To run a local signed build using environment variables (keeping secrets outside the repository):

```bash
export ANDROID_KEYSTORE_PATH="/secure/path/to/removespammers-release.jks"
export ANDROID_KEYSTORE_PASSWORD="..."
export ANDROID_KEY_ALIAS="removespammers"
export ANDROID_KEY_PASSWORD="..."

./gradlew :app:assembleFdroidRelease :app:bundleGoogleplayRelease --stacktrace

./scripts/verify_release_artifacts.sh \
  --apk app/build/outputs/apk/fdroid/release/app-fdroid-release.apk \
  --aab app/build/outputs/bundle/googleplayRelease/app-googleplay-release.aab \
  --merged-manifest app/build/intermediates/merged_manifest/googleplayRelease/processGoogleplayReleaseMainManifest/AndroidManifest.xml \
  --min-target-sdk 36 \
  --require-release \
  --require-signed
```

[`scripts/verify_release_artifacts.sh`](../scripts/verify_release_artifacts.sh) rejects the build if:
- Any network or Wi-Fi permission (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `CHANGE_WIFI_STATE`, `NEARBY_WIFI_DEVICES`) appears in the APK, AAB manifest, or merged manifest.
- `targetSdkVersion < 36`.
- `versionCode` is not 8 digits (`YYYYMMDD`) or `versionName` is not `X.Y.Z`.
- `application-debuggable` is present (`--require-release`).
- `apksigner` or `jarsigner` verification fails or uses `CN=Android Debug` (`--require-signed`).

To verify downloaded release assets against checksums:

```bash
sha256sum -c SHA256SUMS.txt
```

---

## 4. Google Play Console Checklist (API 36+ / Android 16)

| Check | Status / Value |
|---|---|
| Package (`applicationId`) | `com.hdg.removespammers.play` (`googleplayRelease` `.aab`) |
| `minSdk` / `targetSdk` / `compileSdk` | `29` (Android 10+) / `36` (Android 16) / `37` |
| Bundle format & signing | Signed `.aab`, V2 + V3 APK signing enabled, Play App Signing compatible |
| Language switching in AAB | `bundle.language.enableSplit = false` keeps all `values-*` locales in base split |
| Predictive Back (API 36) | `android:enableOnBackInvokedCallback="true"` enabled + Compose `BackHandler` |
| 16 KB ELF page alignment | Verified `0x4000` alignment on bundled `.so` libraries |
| Network / Data Safety | **0 network permissions**, **0 data collected**, **0 data shared** |
| Internal Activities / Receivers | Non-exported where internal (`NotificationTrampolineActivity`, `CrashReportActivity`, internal receivers) |
| Sensitive Permission Forms | Justify `CallScreeningService` (default Caller ID & Spam app role), optional `RECEIVE_SMS`/`READ_SMS`/`READ_CALL_LOG`/`READ_CONTACTS` per feature toggles |

---

## 5. Store Graphics (`Docs/assets/`)

Pure hand-crafted SVG sources (zero AI-generated bitmaps) and Play Console PNG exports (`RGB`, full-bleed, `<= 1 MB`):

| Asset | Vector Source | Play Store PNG | Format |
|---|---|---|---|
| **App Icon** | [`playstore-icon.svg`](assets/playstore-icon.svg) | [`playstore-icon-512.png`](assets/playstore-icon-512.png) | `512 × 512` opaque full-bleed (Play applies adaptive mask) |
| **Feature Graphic (FR)** | [`playstore-banner-fr.svg`](assets/playstore-banner-fr.svg) | [`playstore-banner-fr.png`](assets/playstore-banner-fr.png) | `1024 × 500` opaque PNG |
| **Feature Graphic (EN)** | [`playstore-banner-en.svg`](assets/playstore-banner-en.svg) | [`playstore-banner-en.png`](assets/playstore-banner-en.png) | `1024 × 500` opaque PNG |

