#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/git
{
  echo "branch=$(git branch --show-current)"
  echo "status<<"
  git status --short
  echo ">>"
  echo "changed_files<<"
  git diff --name-only HEAD~1..HEAD 2>/dev/null || git ls-files
  echo ">>"
  echo "commit<<"
  git log -1 --pretty=fuller 2>/dev/null || echo "no commits"
  echo ">>"
} > quality/reports/git/git-validation.txt
echo "Git validation written to quality/reports/git/git-validation.txt"
