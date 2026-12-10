# Database
Schema is owned by Flyway: `backend/src/main/resources/db/migration` (V1 schema, V2 interview overlap guard).
Demo data (`V1000__demo_data.sql`, copy in `database/seed/`) is loaded only with the `dev` Spring profile.
Create the empty database once: `CREATE DATABASE hireflow;` — the backend applies migrations on start.
