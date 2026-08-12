#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/spotbugs
mvn -q spotbugs:spotbugs || true
find . -path "*/target/spotbugsXml.xml" -print -exec cp {} quality/reports/spotbugs/ \;
echo "SpotBugs report written under quality/reports/spotbugs/"
