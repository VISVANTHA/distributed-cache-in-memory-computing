#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/checkstyle
mvn -q -Dcheckstyle.config.location=quality/config/checkstyle.xml \
  checkstyle:checkstyle -Dcheckstyle.output.directory=quality/reports/checkstyle || true
# Prefer module XML if generated under target
find . -path "*/target/checkstyle-result.xml" -print -exec cp {} quality/reports/checkstyle/ \;
test -f quality/reports/checkstyle/checkstyle-result.xml -o -f quality/reports/checkstyle/checkstyle-result.xml
echo "Checkstyle report written under quality/reports/checkstyle/"
