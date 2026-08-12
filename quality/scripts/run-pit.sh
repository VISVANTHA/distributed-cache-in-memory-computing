#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/pit
mvn -q -pl backend_java -am org.pitest:pitest-maven:mutationCoverage || true
find . -path "*/target/pit-reports/*" -type d -print | head -n 1 | while read d; do
  cp -r "$d"/* quality/reports/pit/ || true
done
echo "PIT report written under quality/reports/pit/"
