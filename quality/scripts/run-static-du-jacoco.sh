#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
mkdir -p quality/reports/static-du-jacoco
python - <<'PY'
import os
root = "quality/reports"
parts = {
  "ck": os.path.exists(os.path.join(root, "ck")),
  "cpd": os.path.exists(os.path.join(root, "cpd")),
  "checkstyle": os.path.exists(os.path.join(root, "checkstyle")),
  "pmd": os.path.exists(os.path.join(root, "pmd")),
  "spotbugs": os.path.exists(os.path.join(root, "spotbugs")),
  "jacoco": os.path.exists(os.path.join(root, "jacoco")),
}
out = os.path.join(root, "static-du-jacoco", "composite.txt")
with open(out, "w", encoding="utf-8") as fh:
    fh.write("Static-DU-JaCoCo-composite\n")
    for k, v in parts.items():
        fh.write("%s=%s\n" % (k, "PRESENT" if v else "MISSING"))
    fh.write("status=%s\n" % ("PASS" if all(parts.values()) else "FAIL"))
print(out)
PY
