# HireFlow — Recruitment / ATS platform

Java 21 · Spring Boot 3.3 · PostgreSQL 16 · Flyway · JWT · React 18 · Vite · Tailwind · Framer Motion · Recharts

Roles: **ADMIN**, **RECRUITER**, **INTERVIEWER** (enforced on the backend with `@PreAuthorize`, mirrored in the UI).
Modules: auth, jobs, candidates + PDF resumes, Kanban pipeline with stage history, interviews (conflict detection + feedback),
analytics computed from the database, in-app notifications, user administration, global search.

```
HireFlow/
├─ backend/      Spring Boot API (Maven)      ├─ docs/API.md        REST contract
├─ frontend/     React + Vite SPA             ├─ docs/TESTING.md    what was / was not verified
├─ database/     DB notes + seed copy         ├─ docs/screenshots/  UI screenshots (mock API)
├─ scripts/      seed generator, SQL checks   └─ docker-compose.yml, .env.example
```

## ⚠️ Verification status (please read)
The sandbox this project was produced in **could not reach Maven Central**, so the Java backend was **never compiled or
test-run there**. What was and was not verified is listed honestly in [docs/TESTING.md](docs/TESTING.md).
Run `mvn verify` on your machine first (step F) — if anything fails to compile, that is the first thing to fix.
Docker images were also not built in the sandbox.

## Quick start with Docker
```bash
cp .env.example .env        # set DB_PASSWORD, JWT_SECRET (>=32 chars: openssl rand -base64 48), ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up --build   # UI http://localhost:3000   API http://localhost:8080
```
Add `SPRING_PROFILES_ACTIVE=dev` to `.env` for a local demo with sample data (never in production).

## Run locally on Windows (PowerShell)

**Recommended:** extract the project to a folder on a drive with plenty of free space, for example `D:\Projects\HireFlow`. Do not run it from a nearly-full C: drive. Use JDK 21 (the version configured in `pom.xml`), Maven 3.9+, Node.js 20+ and PostgreSQL 16+.

1. Open the extracted `HireFlow` project folder in VS Code.
2. Copy `.env.example` to `.env`, then edit `.env` and enter the actual local PostgreSQL username/password, a random `JWT_SECRET` of at least 32 characters, and the initial admin email/password. **Do not share or commit `.env`.**
3. In PowerShell at the project root, start the backend:

   ```powershell
   .\run-backend.ps1
   ```

   The script loads `.env` into the current process before starting Maven. Spring Boot does not load `.env` automatically.
4. Open a second PowerShell terminal at the project root and start the frontend:

   ```powershell
   .\run-frontend.ps1
   ```

5. Open `http://localhost:5173`. Backend health: `http://localhost:8080/actuator/health`.

If PowerShell blocks the script, run this once in that terminal and retry:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```

**A. Prerequisites** — JDK 21, Maven 3.9+, Node 20+ (22 recommended), PostgreSQL 16+.

**B. VS Code** — open the `HireFlow` folder; install *Extension Pack for Java*, *Spring Boot Extension Pack*, *ESLint*.
Run the backend from a terminal (step G) or the Spring Boot Dashboard; run the frontend from a second terminal.

**C. IntelliJ IDEA** — *Open* `backend/pom.xml` as a project (Lombok plugin + annotation processing enabled), set Project SDK 21.
Run `HireFlowApplication` with environment variables from step D. Open `frontend/` in a second window or in WebStorm.

**D. Configure PostgreSQL / environment variables**
| Variable | Purpose |
|---|---|
| `DB_URL` | e.g. `jdbc:postgresql://localhost:5432/hireflow` |
| `DB_USERNAME`, `DB_PASSWORD` | database credentials |
| `JWT_SECRET` | ≥32 chars, **no default** (dev profile supplies a dev-only one) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | bootstrap admin, created only if no admin exists; password ≥10 chars with letter + digit |
| `FILE_UPLOAD_DIR` | resume storage (default `./uploads`) |
| `CORS_ALLOWED_ORIGINS`, `REGISTRATION_AUTO_APPROVE`, `APP_TIMEZONE` | optional |

**E. Create the database (once)**
```sql
CREATE USER hireflow WITH PASSWORD 'change-me';
CREATE DATABASE hireflow OWNER hireflow;
```
`btree_gist` is created by migration V2 (needs a role allowed to create extensions — a superuser, or PG13+ trusted extension rights).

**F. Migrations / backend tests** — Flyway runs automatically on start (V1 schema, V2 interview-overlap guard).
Tests use a separate DB:
```sql
CREATE DATABASE hireflow_test OWNER hireflow;
```
```bash
cd backend && mvn verify          # override with TEST_DB_URL if needed
```

**G. Start the backend**
```bash
cd backend
export DB_URL=jdbc:postgresql://localhost:5432/hireflow DB_USERNAME=hireflow DB_PASSWORD=change-me
export JWT_SECRET="$(openssl rand -base64 48)" ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD='ChangeMe123'
mvn spring-boot:run                                   # production-like, no demo data
# demo data + auto-approved registrations (local only):  mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Health: `curl http://localhost:8080/actuator/health`

**H. Start the frontend**
```bash
cd frontend && npm install && npm run dev      # http://localhost:5173 (proxies /api to :8080)
```

**I. Demo credentials (dev profile only)** — password `Demo@12345`:
`admin@hireflow.dev`, `recruiter1@hireflow.dev`, `interviewer1@hireflow.dev`. Without the dev profile no demo accounts exist;
log in with `ADMIN_EMAIL`/`ADMIN_PASSWORD`. New self-registrations are disabled until an admin approves them (Users page).

**J. Test each role** — Admin: Users (approve/edit/disable), Settings/stages, Analytics. Recruiter: Jobs, Candidates (upload a PDF),
drag cards on the Pipeline, schedule interviews (try overlapping slots → 409). Interviewer: only own interviews, candidate shown
without contact details, feedback allowed on/after interview date, once.

## Production build & deployment
```bash
cd frontend && npm ci && npm run build        # static files in frontend/dist
cd backend && mvn -DskipTests package         # target/hireflow-backend-1.0.0.jar
java -jar target/hireflow-backend-1.0.0.jar   # with env vars from D; do NOT set the dev profile
```
Serve `dist/` from nginx (see `frontend/nginx.conf`, proxies `/api/` to the backend), terminate TLS in front, persist `FILE_UPLOAD_DIR`
and back up PostgreSQL. Or use `docker compose`. Set `CORS_ALLOWED_ORIGINS` to your real origin(s).

## Security notes
BCrypt passwords; JWT with a per-user token version (logout / password change / disable invalidate old tokens); uniform login error;
resumes validated by size, extension, content type, `%PDF-` magic bytes, stored under random names with a path-traversal guard;
no demo accounts or seed data outside the `dev` profile; no secrets in the repository. Resume content is **not** parsed (no AI parsing).
Interview meeting links are only what a recruiter enters — none are generated.
