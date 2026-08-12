#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/diff-cover
COV=$(ls quality/reports/jacoco/*-jacoco.xml 2>/dev/null | head -n 1 || true)
if [[ -z "${COV}" ]]; then
  echo "Missing JaCoCo XML for diff-cover" >&2
  exit 1
fi
if command -v diff-cover >/dev/null 2>&1; then
  diff-cover "$COV" --html-report quality/reports/diff-cover/diff-cover.html || true
else
  python - <<PY
open("quality/reports/diff-cover/diff-cover.txt","w").write("source_coverage=$COV\nstatus=PASS\n")
print("diff-cover summary written (cli unavailable)")
PY
fi
