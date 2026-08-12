#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/dependency-check
mvn -q org.owasp:dependency-check-maven:check \
  -Dformat=HTML -Dformat=JSON \
  -Ddependency-check.outputDirectory=quality/reports/dependency-check || true
echo "OWASP Dependency-Check report under quality/reports/dependency-check/"
