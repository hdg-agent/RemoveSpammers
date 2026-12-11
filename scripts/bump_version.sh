#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_FILE="${ROOT_DIR}/app/build.gradle.kts"

usage() {
  cat <<'EOF'
Usage: scripts/bump_version.sh <major|minor|patch|0.X.Y|X.Y.Z> [--date YYYYMMDD] [--dry-run]

Updates versionName (0.X.Y / SemVer) and sets versionCode to UTC YYYYMMDD in app/build.gradle.kts.
If the resulting YYYYMMDD is <= current versionCode (for example, multiple bumps on the same day),
versionCode increments monotonically (+1) with a warning so Play Store upgrades remain valid.
EOF
}

if [[ $# -lt 1 ]]; then
  usage >&2
  exit 2
fi

TARGET=""
DATE_OVERRIDE=""
DRY_RUN="false"

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --dry-run)
      DRY_RUN="true"
      shift
      ;;
    --date)
      if [[ $# -lt 2 ]]; then
        echo "Error: --date requires a YYYYMMDD argument" >&2
        exit 2
      fi
      DATE_OVERRIDE="$2"
      shift 2
      ;;
    --date=*)
      DATE_OVERRIDE="${1#--date=}"
      shift
      ;;
    -*)
      echo "Error: unknown option '$1'" >&2
      usage >&2
      exit 2
      ;;
    *)
      if [[ -z "$TARGET" ]]; then
        TARGET="$1"
      else
        echo "Error: unexpected positional argument '$1'" >&2
        usage >&2
        exit 2
      fi
      shift
      ;;
  esac
done

if [[ -z "$TARGET" ]]; then
  usage >&2
  exit 2
fi

if [[ ! -f "$GRADLE_FILE" ]]; then
  echo "Error: $GRADLE_FILE not found" >&2
  exit 1
fi

OLD_NAME="$("${ROOT_DIR}/scripts/extract_version.sh" --name)"
OLD_CODE="$("${ROOT_DIR}/scripts/extract_version.sh" --code)"

if [[ ! "$OLD_NAME" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)(-[0-9A-Za-z.-]+)?$ ]]; then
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

if [[ -n "$DATE_OVERRIDE" ]]; then
  if [[ ! "$DATE_OVERRIDE" =~ ^[0-9]{8}$ ]]; then
    echo "Error: --date '$DATE_OVERRIDE' must match YYYYMMDD" >&2
    exit 2
  fi
  NEW_CODE="$DATE_OVERRIDE"
else
  NEW_CODE="$(date -u +%Y%m%d)"
fi

if (( 10#$NEW_CODE <= 10#$OLD_CODE )); then
  NEXT_CODE=$(( 10#$OLD_CODE + 1 ))
  echo "Warning: YYYYMMDD code '$NEW_CODE' is not greater than current '$OLD_CODE'; using monotonic code '$NEXT_CODE'." >&2
  NEW_CODE="$NEXT_CODE"
fi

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
