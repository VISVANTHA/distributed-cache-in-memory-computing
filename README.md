# Java Distributed Cache / In-Memory Computing

Minimal Java distributed cache platform with FE/BE version matrix branches, shared quality tooling, and end-to-end cache validation.

## Structure

- `frontend_java/` — cache client + HTML dashboard
- `backend_java/` — HTTP cache API + orchestration
- `shared/` — DTOs and version/build context
- `cache/` — in-memory store primitives
- `distribution/` — nodes, partition routing, replication
- `quality/` — shared static analysis configs, scripts, reports

## Branches

Exactly 20 branches: `Java_FE<FE>_BE<BE>` where FE ≠ BE (8/11/17/21/25). See [docs/version-matrix.md](docs/version-matrix.md).

## Build

```bash
git checkout Java_FE8_BE11
python build.py
# or
bash build.sh
```

`build.py` validates FE/BE JDKs, builds modules, runs tests + quality tools, starts the cache platform, and runs PUT/GET/DELETE/replication/TTL/eviction/E2E checks.

## Runtime (after build starts services)

- Backend: `http://127.0.0.1:8080` — `/health`, `/version`, `/cache/stats`, `/cache/{key}`
- Frontend: `http://127.0.0.1:8081` — cache dashboard
