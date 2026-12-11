#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

usage() {
  cat <<'EOF'
Usage: scripts/verify_release_artifacts.sh --apk <path> [--aab <path>] [--merged-manifest <path>]
                                           [--min-target-sdk <N>] [--require-release] [--require-signed]

Verifies built RemoveSpammers APK / Play Store AAB artifacts against policy invariants:
  - Zero network/Wi-Fi permissions (INTERNET, ACCESS_NETWORK_STATE, etc.)
  - targetSdkVersion >= min-target-sdk (default: 36 / Android 16)
  - YYYYMMDD versionCode (8 digits) and SemVer versionName
  - Non-debuggable release flags (--require-release)
  - Non-debug release certificate verification on APK and AAB (--require-signed)
EOF
}

APK_PATH=""
AAB_PATH=""
MERGED_MANIFEST=""
MIN_TARGET_SDK=36
REQUIRE_RELEASE="false"
REQUIRE_SIGNED="false"

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --apk)
      APK_PATH="${2:-}"
      shift 2
      ;;
    --aab)
      AAB_PATH="${2:-}"
      shift 2
      ;;
    --merged-manifest)
      MERGED_MANIFEST="${2:-}"
      shift 2
      ;;
    --min-target-sdk)
      MIN_TARGET_SDK="${2:-}"
      shift 2
      ;;
    --require-release)
      REQUIRE_RELEASE="true"
      shift
      ;;
    --require-signed)
      REQUIRE_SIGNED="true"
      shift
      ;;
    *)
      echo "Error: unknown argument '$1'" >&2
      usage >&2
      exit 2
      ;;
  esac
done

if [[ -z "$APK_PATH" ]]; then
  echo "Error: --apk is required" >&2
  usage >&2
  exit 2
fi

if [[ ! -f "$APK_PATH" ]]; then
  echo "Error: APK not found at '$APK_PATH'" >&2
  exit 1
fi

if [[ -n "$AAB_PATH" && ! -f "$AAB_PATH" ]]; then
  echo "Error: AAB not found at '$AAB_PATH'" >&2
  exit 1
fi

if [[ -n "$MERGED_MANIFEST" && ! -f "$MERGED_MANIFEST" ]]; then
  echo "Error: merged manifest not found at '$MERGED_MANIFEST'" >&2
  exit 1
fi

resolve_sdk_dir() {
  for candidate in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}"; do
    if [[ -n "$candidate" && -d "$candidate" ]]; then
      printf '%s\n' "$candidate"
      return 0
    fi
  done
  if [[ -f "${ROOT_DIR}/local.properties" ]]; then
    local prop_dir
    prop_dir="$(sed -nE 's/^[[:space:]]*sdk\.dir=(.*)$/\1/p' "${ROOT_DIR}/local.properties" | head -n 1 | sed 's/\\:/:/g')"
    if [[ -n "$prop_dir" && -d "$prop_dir" ]]; then
      printf '%s\n' "$prop_dir"
      return 0
    fi
  fi
  if [[ -d "/opt/android-sdk" ]]; then
    printf '%s\n' "/opt/android-sdk"
    return 0
  fi
  return 1
}

find_build_tool() {
  local tool="$1"
  local sdk_dir=""
  if sdk_dir="$(resolve_sdk_dir 2>/dev/null)" && [[ -d "${sdk_dir}/build-tools" ]]; then
    local found=""
    found="$(ls -1d "${sdk_dir}/build-tools"/*/"${tool}" 2>/dev/null | sort -V | tail -n 1 || true)"
    if [[ -n "$found" && -x "$found" ]]; then
      printf '%s\n' "$found"
      return 0
    fi
  fi
  if command -v "$tool" >/dev/null 2>&1; then
    command -v "$tool"
    return 0
  fi
  return 1
}

AAPT2="$(find_build_tool aapt2)" || {
  echo "Error: could not locate aapt2 in Android SDK build-tools or PATH" >&2
  exit 1
}

FORBIDDEN_PERMS=(
  "android.permission.INTERNET"
  "android.permission.ACCESS_NETWORK_STATE"
  "android.permission.ACCESS_WIFI_STATE"
  "android.permission.CHANGE_NETWORK_STATE"
  "android.permission.CHANGE_WIFI_STATE"
  "android.permission.NEARBY_WIFI_DEVICES"
)

PERM_DUMP="$("$AAPT2" dump permissions "$APK_PATH")"
for perm in "${FORBIDDEN_PERMS[@]}"; do
  if grep -Fq "$perm" <<< "$PERM_DUMP"; then
    echo "FAIL: Forbidden network permission '$perm' present in APK '$APK_PATH'" >&2
    exit 1
  fi
done

BADGING="$("$AAPT2" dump badging "$APK_PATH")"
TARGET_SDK="$(printf '%s\n' "$BADGING" | sed -nE "s/^targetSdkVersion:'([0-9]+)'.*/\1/p" | head -n 1)"
VERSION_CODE="$(printf '%s\n' "$BADGING" | sed -nE "s/.*versionCode='([0-9]+)'.*/\1/p" | head -n 1)"
VERSION_NAME="$(printf '%s\n' "$BADGING" | sed -nE "s/.*versionName='([^']+)'.*/\1/p" | head -n 1)"

if [[ -z "$TARGET_SDK" ]] || (( 10#$TARGET_SDK < 10#$MIN_TARGET_SDK )); then
  echo "FAIL: APK targetSdkVersion '${TARGET_SDK:-missing}' is below minimum '$MIN_TARGET_SDK'" >&2
  exit 1
fi

if [[ ! "$VERSION_CODE" =~ ^[0-9]{8}$ ]]; then
  echo "FAIL: APK versionCode '${VERSION_CODE:-missing}' must be YYYYMMDD (8 digits)" >&2
  exit 1
fi

if [[ ! "$VERSION_NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]]; then
  echo "FAIL: APK versionName '${VERSION_NAME:-missing}' is not SemVer (0.X.Y / X.Y.Z)" >&2
  exit 1
fi

if [[ "$REQUIRE_RELEASE" == "true" ]]; then
  if grep -Fq "application-debuggable" <<< "$BADGING"; then
    echo "FAIL: APK '$APK_PATH' is debuggable (application-debuggable present)" >&2
    exit 1
  fi
fi

if [[ -n "$MERGED_MANIFEST" ]]; then
  for perm in "${FORBIDDEN_PERMS[@]}"; do
    if grep -Fq "$perm" "$MERGED_MANIFEST"; then
      echo "FAIL: Forbidden network permission '$perm' found in merged manifest '$MERGED_MANIFEST'" >&2
      exit 1
    fi
  done
  python3 - "$MERGED_MANIFEST" "$MIN_TARGET_SDK" "$REQUIRE_RELEASE" <<'PY'
import re
import sys

manifest_path, min_sdk, req_rel = sys.argv[1], int(sys.argv[2]), sys.argv[3] == "true"
with open(manifest_path, "r", encoding="utf-8") as f:
    text = f.read()

m = re.search(r'android:targetSdkVersion="(\d+)"', text)
if not m:
    sys.exit(f"FAIL: missing android:targetSdkVersion in {manifest_path}")
if int(m.group(1)) < min_sdk:
    sys.exit(f"FAIL: merged manifest targetSdkVersion={m.group(1)} < {min_sdk}")
if req_rel and 'android:debuggable="true"' in text:
    sys.exit(f"FAIL: merged manifest {manifest_path} has android:debuggable=\"true\"")
PY
fi

if [[ -n "$AAB_PATH" ]]; then
  python3 - "$AAB_PATH" "${FORBIDDEN_PERMS[@]}" <<'PY'
import sys
import zipfile

aab_path = sys.argv[1]
perms = sys.argv[2:]
with zipfile.ZipFile(aab_path, "r") as zf:
    if "base/manifest/AndroidManifest.xml" not in zf.namelist():
        sys.exit(f"FAIL: base/manifest/AndroidManifest.xml missing in AAB '{aab_path}'")
    manifest_bytes = zf.read("base/manifest/AndroidManifest.xml")

for perm in perms:
    if perm.encode("utf-8") in manifest_bytes or perm.encode("utf-16le") in manifest_bytes:
        sys.exit(f"FAIL: Forbidden network permission '{perm}' found inside AAB '{aab_path}' manifest")
PY
fi

SIGN_STATUS="unsigned"
if [[ "$REQUIRE_SIGNED" == "true" ]]; then
  APKSIGNER="$(find_build_tool apksigner)" || {
    echo "Error: could not locate apksigner in Android SDK build-tools or PATH" >&2
    exit 1
  }
  SIGN_OUT="$("$APKSIGNER" verify --verbose --print-certs "$APK_PATH" 2>&1)" || {
    echo "FAIL: apksigner verification failed for '$APK_PATH':" >&2
    echo "$SIGN_OUT" >&2
    exit 1
  }
  if grep -Fq "CN=Android Debug" <<< "$SIGN_OUT"; then
    echo "FAIL: APK '$APK_PATH' is signed with Android Debug certificate" >&2
    exit 1
  fi
  if [[ -n "$AAB_PATH" ]]; then
    JAR_OUT="$(jarsigner -verify -verbose -certs "$AAB_PATH" 2>&1)" || {
      echo "FAIL: jarsigner verification failed for '$AAB_PATH':" >&2
      echo "$JAR_OUT" >&2
      exit 1
    }
    if ! grep -Fq "jar verified." <<< "$JAR_OUT"; then
      echo "FAIL: AAB '$AAB_PATH' is not validly JAR-signed" >&2
      exit 1
    fi
    if grep -Fq "CN=Android Debug" <<< "$JAR_OUT"; then
      echo "FAIL: AAB '$AAB_PATH' is signed with Android Debug certificate" >&2
      exit 1
    fi
  fi
  SIGN_STATUS="release-signed"
fi

echo "[OK] Verified release artifacts:"
echo "  - versionName : $VERSION_NAME"
echo "  - versionCode : $VERSION_CODE (YYYYMMDD)"
echo "  - targetSdk   : $TARGET_SDK (min required: $MIN_TARGET_SDK)"
echo "  - debuggable  : $([[ "$REQUIRE_RELEASE" == "true" ]] && echo "false (release)" || echo "unchecked")"
echo "  - networkPerm : 0 forbidden permissions in APK${AAB_PATH:+ & AAB}${MERGED_MANIFEST:+ & merged manifest}"
echo "  - signature   : $SIGN_STATUS"
