# Testing & verification status

## Verified in the build sandbox
| Area | Result |
|---|---|
| Flyway SQL V1, V2 and the dev seed on PostgreSQL 16 | applied cleanly to a fresh DB |
| Interview overlap constraint | rejects overlapping SCHEDULED slots, allows back-to-back |
| Analytics SQL (`scripts/verify_analytics_sql.py`) | all cross-checks PASS against the seed |
| Frontend production build | passes |
| Frontend component tests (Vitest) | 18 pass (`npm test`) |
| Frontend UI flows (Playwright, **against a mock API**) | 49 checks pass; `docs/screenshots` come from this run, not the real backend |
| Backend Java syntax (`javac` parse of main + test sources) | no syntax errors |

## NOT verified (sandbox could not download Maven dependencies)
- Java compilation with dependencies, backend unit tests (JUnit5/Mockito) and integration tests (`mvn verify`)
- A real end-to-end run of frontend ↔ backend
- Docker image builds / `docker compose up`

These tests exist and are intended to pass, but have **not been run**: `backend/src/test` (unit: Auth, Job, Application, Interview,
Analytics, FileStorage, Jwt, PageUtil; integration on PostgreSQL: auth, roles, hiring flow, interviews, resumes, analytics).
Expect to fix small compile/test issues on first run.

## How to run
```bash
createdb hireflow_test            # role hireflow/hireflow, or set TEST_DB_URL
cd backend && mvn verify
cd frontend && npm ci && npm test && npm run build
pip install psycopg2-binary && python3 scripts/verify_analytics_sql.py   # needs a DB loaded with V1+V2+V1000
```
