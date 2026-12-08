#!/usr/bin/env bash
# Deletes files made obsolete by the Hilt migration. Dry run by default; pass --apply to delete.
# Run from the repo root. Skips any file that is still referenced under app/src.
set -euo pipefail

APPLY=0
[[ "${1:-}" == "--apply" ]] && APPLY=1

BASE="app/src/main/java/com/yenaly/han1meviewer"
# "path|class name|reason"
CANDIDATES=(
  "$BASE/di/SiteRepoEntryPoint.kt|SiteRepoEntryPoint|history-repo bridge removed in 7c"
  "$BASE/di/DatabaseEntryPoint.kt|DatabaseEntryPoint|database shims removed in 7d"
  "$BASE/worker/HanimeDownloadManager.kt|HanimeDownloadManager\\b|dead V1 download manager"
)

in_git=0
git rev-parse --is-inside-work-tree >/dev/null 2>&1 && in_git=1

for entry in "${CANDIDATES[@]}"; do
  IFS='|' read -r path name reason <<<"$entry"
  if [[ ! -f "$path" ]]; then echo "gone     $path"; continue; fi
  refs=$(grep -rEn "$name" app/src --include=*.kt 2>/dev/null | grep -v "^$path:" || true)
  if [[ -n "$refs" ]]; then echo "SKIP     $path (still referenced)"; continue; fi
  echo "obsolete $path - $reason"
  if [[ $APPLY -eq 1 ]]; then
    if [[ $in_git -eq 1 ]]; then git rm -q -f "$path"; else rm -f "$path"; fi
    echo "deleted  $path"
  fi
done
[[ $APPLY -eq 0 ]] && echo "(dry run; re-run with --apply to delete)"
exit 0
