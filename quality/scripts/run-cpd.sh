#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/cpd
mvn -q pmd:cpd || true
find . -path "*/target/cpd.xml" -print -exec cp {} quality/reports/cpd/ \;
echo "CPD report written under quality/reports/cpd/"
