#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_FILE="${ROOT_DIR}/app/build.gradle.kts"

usage() {
  cat <<'EOF'
Usage: scripts/bump_version.sh <major|minor|patch|X.Y.Z> [--dry-run]

Updates versionName and increments versionCode (+1) in app/build.gradle.kts.
EOF
}

if [[ $# -lt 1 ]]; then
  usage >&2
  exit 2
fi

TARGET="$1"
DRY_RUN="false"
if [[ "${2:-}" == "--dry-run" ]]; then
  DRY_RUN="true"
fi

if [[ "$TARGET" == "-h" || "$TARGET" == "--help" ]]; then
  usage
  exit 0
fi

if [[ ! -f "$GRADLE_FILE" ]]; then
  echo "Error: $GRADLE_FILE not found" >&2
  exit 1
fi

OLD_NAME="$("${ROOT_DIR}/scripts/extract_version.sh" --name)"
OLD_CODE="$("${ROOT_DIR}/scripts/extract_version.sh" --code)"

if [[ ! "$OLD_NAME" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  echo "Error: current versionName '$OLD_NAME' is not X.Y.Z" >&2
  exit 1
fi

MAJOR="${BASH_REMATCH[1]}"
MINOR="${BASH_REMATCH[2]}"
PATCH="${BASH_REMATCH[3]}"

case "$TARGET" in
  major)
    NEW_NAME="$((MAJOR + 1)).0.0"
    ;;
  minor)
    NEW_NAME="${MAJOR}.$((MINOR + 1)).0"
    ;;
  patch)
    NEW_NAME="${MAJOR}.${MINOR}.$((PATCH + 1))"
    ;;
  *)
    if [[ "$TARGET" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]]; then
      NEW_NAME="$TARGET"
    else
      echo "Error: invalid version bump target '$TARGET'" >&2
      exit 2
    fi
    ;;
esac

NEW_CODE=$((OLD_CODE + 1))

if [[ "$DRY_RUN" == "true" ]]; then
  echo "Dry run: $OLD_NAME ($OLD_CODE) -> $NEW_NAME ($NEW_CODE) [tag: v$NEW_NAME]"
  exit 0
fi

python3 - "$GRADLE_FILE" "$NEW_NAME" "$NEW_CODE" <<'PY'
import re
import sys

path, new_name, new_code = sys.argv[1], sys.argv[2], sys.argv[3]
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

content, code_count = re.subn(
    r'(^\s*versionCode\s*=\s*)\d+',
    rf'\g<1>{new_code}',
    content,
    count=1,
    flags=re.MULTILINE,
)
content, name_count = re.subn(
    r'(^\s*versionName\s*=\s*")[^"]+(")',
    rf'\g<1>{new_name}\2',
    content,
    count=1,
    flags=re.MULTILINE,
)
if code_count != 1 or name_count != 1:
    sys.exit(f"Failed to update versionCode ({code_count}) / versionName ({name_count})")

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
PY

echo "Bumped version: $OLD_NAME ($OLD_CODE) -> $NEW_NAME ($NEW_CODE) [tag: v$NEW_NAME]"
