#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_FILE="${ROOT_DIR}/app/build.gradle.kts"

if [[ ! -f "$GRADLE_FILE" ]]; then
  echo "Error: $GRADLE_FILE not found" >&2
  exit 1
fi

VERSION_NAME="$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$GRADLE_FILE" | head -n 1)"
VERSION_CODE="$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/p' "$GRADLE_FILE" | head -n 1)"

if [[ -z "$VERSION_NAME" || -z "$VERSION_CODE" ]]; then
  echo "Error: could not parse versionName or versionCode from $GRADLE_FILE" >&2
  exit 1
fi

MODE="${1:---tag}"
case "$MODE" in
  --name)
    printf '%s\n' "$VERSION_NAME"
    ;;
  --code)
    printf '%s\n' "$VERSION_CODE"
    ;;
  --tag)
    printf 'v%s\n' "$VERSION_NAME"
    ;;
  --json)
    printf '{"versionName":"%s","versionCode":%s,"tag":"v%s"}\n' "$VERSION_NAME" "$VERSION_CODE" "$VERSION_NAME"
    ;;
  -h|--help)
    cat <<'EOF'
Usage: scripts/extract_version.sh [--tag|--name|--code|--json]
Reads versionName and versionCode from app/build.gradle.kts.
EOF
    ;;
  *)
    echo "Unknown option: $MODE" >&2
    exit 2
    ;;
esac
