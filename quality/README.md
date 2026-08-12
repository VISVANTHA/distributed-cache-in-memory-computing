# Shared Quality Tooling

All quality tools for the Distributed Cache platform live here.

## Layout

- `config/` — Checkstyle, PMD, SpotBugs, PIT, OWASP Dependency-Check
- `scripts/` — `run-*.sh` wrappers operating on the repository root
- `reports/` — centralized outputs (ck, cpd, checkstyle, git, jacoco, dependency-check, pit, pmd, spotbugs, static-du-jacoco, diff-cover)

## Interconnection

```
Maven tests -> JaCoCo coverage.xml
                ├──> diff-cover
                └──> Static-DU-JaCoCo-composite
CPD/PMD/Checkstyle/SpotBugs/CK reports -> Static-DU-JaCoCo-composite
```

Do not create per-module quality trees. Reuse compiled artifacts and existing tests.
