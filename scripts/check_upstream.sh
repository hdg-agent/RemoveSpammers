#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

OUTPUT_FORMAT="markdown"
OUTPUT_FILE=""
CONFIG_FILE=""

usage() {
  cat <<'EOF'
Usage: check_upstream.sh [OPTIONS]

Compare the local RemoveSpammers baseline in .upstream-sync.json against upstream.

Options:
  --markdown, --md     Emit a Markdown report (default)
  --json               Emit structured JSON
  --output, -o <file>  Write output to <file> instead of stdout
  --config, -c <file>  Path to upstream sync JSON file (default: .upstream-sync.json)
  --help, -h           Show this help message
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --json)
      OUTPUT_FORMAT="json"
      shift
      ;;
    --markdown|--md)
      OUTPUT_FORMAT="markdown"
      shift
      ;;
    --output|-o)
      if [[ $# -lt 2 ]]; then
        echo "Error: $1 requires a file path argument." >&2
        exit 2
      fi
      OUTPUT_FILE="$2"
      shift 2
      ;;
    --output=*)
      OUTPUT_FILE="${1#*=}"
      shift
      ;;
    --config|-c)
      if [[ $# -lt 2 ]]; then
        echo "Error: $1 requires a file path argument." >&2
        exit 2
      fi
      CONFIG_FILE="$2"
      shift 2
      ;;
    --config=*)
      CONFIG_FILE="${1#*=}"
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      echo "Error: Unknown option '$1'." >&2
      usage >&2
      exit 2
      ;;
  esac
done

if [[ -z "$CONFIG_FILE" ]]; then
  if [[ -f ".upstream-sync.json" ]]; then
    CONFIG_FILE=".upstream-sync.json"
  elif [[ -f "${REPO_ROOT}/.upstream-sync.json" ]]; then
    CONFIG_FILE="${REPO_ROOT}/.upstream-sync.json"
  else
    echo "Error: .upstream-sync.json not found." >&2
    exit 1
  fi
fi

if [[ ! -f "$CONFIG_FILE" ]]; then
  echo "Error: Config file '$CONFIG_FILE' not found." >&2
  exit 1
fi

for cmd in python3; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Error: Required command '$cmd' is not installed." >&2
    exit 1
  fi
done

readarray -t CFG_VALUES < <(python3 - "$CONFIG_FILE" <<'PY'
import json, sys

with open(sys.argv[1], "r", encoding="utf-8") as f:
    cfg = json.load(f)

for key in ("upstream_repo", "upstream_branch", "baseline_commit", "baseline_tag", "last_checked"):
    print(str(cfg.get(key, "") or ""))
PY
)

UPSTREAM_REPO="${CFG_VALUES[0]}"
UPSTREAM_BRANCH="${CFG_VALUES[1]:-master}"
BASELINE_COMMIT="${CFG_VALUES[2]}"
BASELINE_TAG="${CFG_VALUES[3]}"
LAST_CHECKED="${CFG_VALUES[4]}"

if [[ -z "$UPSTREAM_REPO" || -z "$BASELINE_COMMIT" ]]; then
  echo "Error: 'upstream_repo' and 'baseline_commit' must be set in $CONFIG_FILE." >&2
  exit 1
fi

USE_GH=0
if command -v gh >/dev/null 2>&1; then
  if [[ -n "${GH_TOKEN:-}" || -n "${GITHUB_TOKEN:-}" ]] || gh auth status >/dev/null 2>&1; then
    USE_GH=1
  fi
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

LAST_FETCH_ERR="${TMP_DIR}/fetch.err"

fetch_api() {
  local endpoint="$1"
  local out_file="$2"
  : >"$LAST_FETCH_ERR"

  if [[ "$USE_GH" -eq 1 ]]; then
    if gh api "$endpoint" >"$out_file" 2>"$LAST_FETCH_ERR"; then
      return 0
    fi
  fi

  if command -v curl >/dev/null 2>&1; then
    local -a curl_args=(
      -fsSL
      -H "Accept: application/vnd.github+json"
      -H "X-GitHub-Api-Version: 2022-11-28"
      -H "User-Agent: RemoveSpammers-UpstreamWatch"
    )
    local token="${GH_TOKEN:-${GITHUB_TOKEN:-}}"
    if [[ -n "$token" ]]; then
      curl_args+=(-H "Authorization: Bearer ${token}")
    fi
    if curl "${curl_args[@]}" "https://api.github.com/${endpoint}" >"$out_file" 2>>"$LAST_FETCH_ERR"; then
      return 0
    fi
  fi

  return 1
}

RELEASE_FILE="${TMP_DIR}/release.json"
COMPARE_FILE="${TMP_DIR}/compare.json"
COMMIT_FILES_DIR="${TMP_DIR}/commits"
mkdir -p "$COMMIT_FILES_DIR"

if ! fetch_api "repos/${UPSTREAM_REPO}/releases/latest" "$RELEASE_FILE"; then
  printf '{}' >"$RELEASE_FILE"
fi

if ! fetch_api "repos/${UPSTREAM_REPO}/compare/${BASELINE_COMMIT}...${UPSTREAM_BRANCH}" "$COMPARE_FILE"; then
  echo "Error: Failed to fetch comparison 'repos/${UPSTREAM_REPO}/compare/${BASELINE_COMMIT}...${UPSTREAM_BRANCH}'." >&2
  if [[ -s "$LAST_FETCH_ERR" ]]; then
    cat "$LAST_FETCH_ERR" >&2
  fi
  exit 1
fi

# Best-effort per-commit file lookup when the commit list is small enough to stay well within API rate limits.
readarray -t COMMIT_SHAS < <(python3 - "$COMPARE_FILE" <<'PY'
import json, sys

with open(sys.argv[1], "r", encoding="utf-8") as f:
    data = json.load(f)

commits = data.get("commits") or []
if 0 < len(commits) <= 20:
    for c in commits:
        sha = c.get("sha")
        if sha:
            print(sha)
PY
)

for sha in "${COMMIT_SHAS[@]:-}"; do
  [[ -z "$sha" ]] && continue
  fetch_api "repos/${UPSTREAM_REPO}/commits/${sha}" "${COMMIT_FILES_DIR}/${sha}.json" || true
done

RENDERED_FILE="${TMP_DIR}/report.out"

python3 - "$CONFIG_FILE" "$RELEASE_FILE" "$COMPARE_FILE" "$COMMIT_FILES_DIR" "$OUTPUT_FORMAT" >"$RENDERED_FILE" <<'PY'
import datetime
import json
import os
import re
import sys

config_path, release_path, compare_path, commits_dir, output_format = sys.argv[1:6]

with open(config_path, "r", encoding="utf-8") as f:
    cfg = json.load(f)

with open(release_path, "r", encoding="utf-8") as f:
    try:
        release = json.load(f)
    except json.JSONDecodeError:
        release = {}

with open(compare_path, "r", encoding="utf-8") as f:
    compare = json.load(f)

upstream_repo = cfg.get("upstream_repo", "aj3423/SpamBlocker")
upstream_branch = cfg.get("upstream_branch", "master")
baseline_commit = cfg.get("baseline_commit", "")
baseline_tag = cfg.get("baseline_tag", "")
last_checked = cfg.get("last_checked", "")

latest_release_tag = str(release.get("tag_name") or "")
latest_release_url = str(release.get("html_url") or "")
latest_release_published_at = str(release.get("published_at") or "")
has_newer_release = bool(latest_release_tag and latest_release_tag != baseline_tag)

compare_status = str(compare.get("status") or "unknown")
ahead_by = int(compare.get("ahead_by") or 0)
behind_by = int(compare.get("behind_by") or 0)
total_commits = int(compare.get("total_commits") or 0)
compare_url = str(
    compare.get("html_url")
    or f"https://github.com/{upstream_repo}/compare/{baseline_commit}...{upstream_branch}"
)
has_updates = ahead_by > 0 or has_newer_release

CATEGORY_ORDER = [
    "core-engine",
    "database",
    "api-presets",
    "translations",
    "ui",
    "other",
]

CATEGORY_LABELS = {
    "core-engine": "Core Engine (`service/`, `def/`, `config/`, `util/`)",
    "database": "Database & Schema (`db/`)",
    "api-presets": "API & Bot Presets",
    "translations": "Translations (`values-*/`, `metadata/`)",
    "ui": "UI & Resources",
    "other": "Other (Build, Docs, CI)",
}


def classify_path(path: str) -> str:
    p = path.replace("\\", "/")
    if (
        re.search(r"app/src/main/res/values-[^/]+/", p)
        or p.startswith("metadata/")
        or "changelogs" in p
    ):
        return "translations"
    if "spam/blocker/db/" in p or p.endswith("/Db.kt"):
        return "database"
    if (
        "ApiPresets" in p
        or "RegexPresets" in p
        or "BotPresets" in p
        or "spam/blocker/ui/setting/api/" in p
        or "spam/blocker/service/bot/Actions" in p
    ):
        return "api-presets"
    if (
        "spam/blocker/service/" in p
        or "spam/blocker/def/" in p
        or "spam/blocker/config/" in p
        or "spam/blocker/util/" in p
    ):
        return "core-engine"
    if (
        "spam/blocker/ui/" in p
        or "spam/blocker/widget/" in p
        or "app/src/main/res/" in p
    ):
        return "ui"
    return "other"


def classify_subject(subject: str) -> str:
    s = subject.lower()
    if re.search(
        r"\b(translat|locale|i18n|l10n|ru-translat|cn-translat|de-translat|fr-translat|es-translat|ja-translat|uk-translat|strings_\d+)\b",
        s,
    ):
        return "translations"
    if re.search(
        r"\b(db|database|sqlite|table|column|migration|schema|channel_id|spam\s*db|history\s*db)\b",
        s,
    ):
        return "database"
    if re.search(
        r"\b(preset|api\s*query|api\s*report|phoneblock|ftc|dnc|bot\s*action|workflow)\b",
        s,
    ):
        return "api-presets"
    if re.search(
        r"\b(call\s*screen|sms|mms|checker|stir|shaken|bayes|regex|filter|permission|tile|notification|backup|import|export|crash|anr|service|bot)\b",
        s,
    ):
        return "core-engine"
    if re.search(
        r"\b(ui|compose|theme|material|tooltip|dialog|icon|screen|widget|snackbar|button|layout)\b",
        s,
    ):
        return "ui"
    return "other"


def classify_commit(subject: str, files: list[str]) -> str:
    if files:
        counts = {cat: 0 for cat in CATEGORY_ORDER}
        for path in files:
            counts[classify_path(path)] += 1
        priority = ["database", "api-presets", "core-engine", "translations", "ui", "other"]
        best_cat = max(priority, key=lambda c: (counts[c], -priority.index(c)))
        if counts[best_cat] > 0:
            return best_cat
    return classify_subject(subject)


categories = {cat: [] for cat in CATEGORY_ORDER}
all_commits = []

for raw in compare.get("commits") or []:
    sha = str(raw.get("sha") or "")
    short_sha = sha[:7]
    commit_meta = raw.get("commit") or {}
    message = str(commit_meta.get("message") or "").strip()
    subject = message.splitlines()[0] if message else "(no commit message)"
    author_obj = raw.get("author") or {}
    commit_author = commit_meta.get("author") or {}
    author = str(author_obj.get("login") or commit_author.get("name") or "unknown")
    date = str(commit_author.get("date") or "")[:10]
    url = str(raw.get("html_url") or f"https://github.com/{upstream_repo}/commit/{sha}")

    commit_files = []
    commit_detail_path = os.path.join(commits_dir, f"{sha}.json")
    if sha and os.path.isfile(commit_detail_path):
        try:
            with open(commit_detail_path, "r", encoding="utf-8") as cf:
                detail = json.load(cf)
            commit_files = [
                str(item.get("filename"))
                for item in (detail.get("files") or [])
                if item.get("filename")
            ]
        except Exception:
            commit_files = []

    category = classify_commit(subject, commit_files)
    entry = {
        "sha": sha,
        "short_sha": short_sha,
        "subject": subject,
        "author": author,
        "date": date,
        "url": url,
        "category": category,
        "files": commit_files,
    }
    categories[category].append(entry)
    all_commits.append(entry)

changed_files_summary = {cat: 0 for cat in CATEGORY_ORDER}
changed_files_total = 0
for f_item in compare.get("files") or []:
    fname = f_item.get("filename")
    if fname:
        changed_files_summary[classify_path(str(fname))] += 1
        changed_files_total += 1

checked_at = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

payload = {
    "upstream_repo": upstream_repo,
    "upstream_branch": upstream_branch,
    "baseline_commit": baseline_commit,
    "baseline_tag": baseline_tag,
    "last_checked": last_checked,
    "checked_at": checked_at,
    "latest_release_tag": latest_release_tag,
    "latest_release_url": latest_release_url,
    "latest_release_published_at": latest_release_published_at,
    "has_newer_release": has_newer_release,
    "compare_status": compare_status,
    "ahead_by": ahead_by,
    "behind_by": behind_by,
    "total_commits": total_commits,
    "has_updates": has_updates,
    "compare_url": compare_url,
    "categories": categories,
    "changed_files_summary": changed_files_summary,
    "commits": all_commits,
}

if output_format == "json":
    print(json.dumps(payload, indent=2))
    sys.exit(0)

lines = [
    f"# Upstream Sync Report: `{upstream_repo}`",
    "",
    "| Field | Value |",
    "|---|---|",
    f"| **Upstream** | [`{upstream_repo}`](https://github.com/{upstream_repo}) (`{upstream_branch}`) |",
    f"| **Baseline** | `{baseline_commit}` (`{baseline_tag or 'untagged'}`) |",
    f"| **Last Checked** | `{last_checked or 'unknown'}` (current check: `{checked_at}`) |",
]

if latest_release_tag:
    release_md = f"[`{latest_release_tag}`]({latest_release_url})" if latest_release_url else f"`{latest_release_tag}`"
    if has_newer_release:
        release_md += f" (**new vs `{baseline_tag}`**)"
    lines.append(f"| **Latest Release** | {release_md} |")
else:
    lines.append("| **Latest Release** | _none published_ |")

lines.extend([
    f"| **Commits Ahead** | `{ahead_by}` (`{compare_status}`) |",
    f"| **Compare Diff** | [{baseline_commit}...{upstream_branch}]({compare_url}) |",
    "",
])

if not has_updates:
    lines.append(
        f"> **Up to date:** `{upstream_repo}` (`{upstream_branch}`) has **0** new commits ahead of `{baseline_commit}` (`{baseline_tag}`)."
    )
else:
    lines.append("## Category Summary")
    lines.append("")
    lines.append("| Category | Commits | Changed Files |")
    lines.append("|---|---:|---:|")
    for cat in CATEGORY_ORDER:
        lines.append(
            f"| {CATEGORY_LABELS[cat]} | {len(categories[cat])} | {changed_files_summary[cat]} |"
        )
    lines.append("")

    if ahead_by > len(all_commits):
        lines.append(
            f"_Note: GitHub Compare returned {len(all_commits)} of {ahead_by} total commits; inspect the [full compare diff]({compare_url}) for earlier history._"
        )
        lines.append("")

    for cat in CATEGORY_ORDER:
        items = categories[cat]
        if not items:
            continue
        lines.append(f"### {CATEGORY_LABELS[cat]}")
        lines.append("")
        for item in items:
            lines.append(
                f"- [`{item['short_sha']}`]({item['url']}) {item['subject']} — _{item['author']}_ ({item['date']})"
            )
        lines.append("")

    if changed_files_total > 0 and not any(c["files"] for c in all_commits):
        lines.append("### Touched Files Overview")
        lines.append("")
        for f_item in (compare.get("files") or [])[:30]:
            fname = f_item.get("filename", "")
            status = f_item.get("status", "modified")
            if fname:
                lines.append(f"- `{fname}` ({status})")
        if changed_files_total > 30:
            lines.append(f"- _...and {changed_files_total - 30} more files_")
        lines.append("")

    lines.extend([
        "## Next Steps",
        "",
        "1. Review `core-engine`, `database`, and `api-presets` commits for bugfixes or schema updates.",
        "2. Cherry-pick desired commits onto a `feat/upstream-sync-*` branch (`git cherry-pick -x <sha>`), preserving RemoveSpammers' M3 UI/dashboard/widgets.",
        "3. Run `./gradlew :app:assembleFdroidDebug :app:testFdroidDebugUnitTest :app:lintFdroidDebug` and update `.upstream-sync.json`.",
    ])

print("\n".join(lines))
PY

if [[ -n "$OUTPUT_FILE" ]]; then
  mkdir -p "$(dirname "$OUTPUT_FILE")"
  cp "$RENDERED_FILE" "$OUTPUT_FILE"
else
  cat "$RENDERED_FILE"
fi
