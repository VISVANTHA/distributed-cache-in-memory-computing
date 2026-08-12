#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/pmd
mvn -q pmd:pmd -Dpmd.rulesets=quality/config/pmd.xml || true
find . -path "*/target/pmd.xml" -print -exec cp {} quality/reports/pmd/ \;
echo "PMD report written under quality/reports/pmd/"
