#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/jacoco
mvn -q test jacoco:report
python - <<'PY'
import os, shutil
root = os.getcwd()
out = os.path.join(root, "quality", "reports", "jacoco")
os.makedirs(out, exist_ok=True)
for module in ("shared", "frontend_java", "backend_java"):
    src = os.path.join(root, module, "target", "site", "jacoco", "jacoco.xml")
    if os.path.isfile(src):
        shutil.copy2(src, os.path.join(out, module + "-jacoco.xml"))
print("JaCoCo XML copied to quality/reports/jacoco/")
PY
