# mini-hie

A personal Java project simulating a small Health Information Exchange
(HIE): the system in the middle that lets a patient be recognized across
clinics, lets diagnoses and lab results be recorded in standard medical
codes, and lets the Ministry get its monthly totals.

Built in stages, each one useful on its own. See [docs/DESIGN.md](docs/DESIGN.md)
for the full plan, the reasoning behind each design decision, and what's
left to build.

## Layout

- `backend/` - the Spring Boot API (Java 21, Maven, MySQL, FHIR R4 via
  HAPI FHIR)
- `frontend/` - the React + TypeScript UI (Stage 7, optional), a separate
  client of the API, not bolted onto the backend
- `docker-compose.yml` at the root orchestrates the backend and its
  dependencies; the frontend runs separately (`npm run dev`)

## Running the backend

```
docker compose up --build
```

Starts MySQL, the HAPI FHIR server, and the app itself (built from
`backend/` via its own `Dockerfile`). The app listens on `localhost:8080`.

## Running the frontend

```
cd frontend
npm install
npm run dev
```

Serves at `localhost:5173`. Copy `frontend/.env.example` to `.env.local` if
the backend isn't at the default `http://localhost:8080`.

## Demo accounts

Seeded by `backend/src/main/resources/db/migration/V12__create_user_table.sql`.
Password for all of them is `password123`.

| Username | Role | Clinic |
|---|---|---|
| `clinician.kampala` | CLINICIAN | Kampala Central Clinic |
| `clinician.entebbe` | CLINICIAN | Entebbe Road Clinic |
| `records.officer` | RECORDS_OFFICER | - |
| `admin` | ADMIN | - |

## What's built (stages 1-7, see docs/DESIGN.md for the full reasoning)

| Stage | What it does | Who uses it |
|---|---|---|
| 1 | Register patients, record visits | Clinician |
| 2 | Detect and merge duplicate patients across clinics | Clinician (registers), Records officer (reviews) |
| 3 | Record diagnoses (ICD-10) and lab orders/results (LOINC) | Clinician |
| 4 | Login, roles, consent-gated cross-clinic history, audit log | Everyone |
| 5 | Monthly aggregate reports, optionally submitted to DHIS2 | Records officer |
| 6 | Offline batch sync with conflict detection/resolution | Clinician (submits), Records officer (resolves) |
| 7 | This React frontend | Everyone |

## Running the backend's tests

```
cd backend
mvn test
```

Runs the unit test suite (mocked repositories, no database needed) plus a
full-stack integration test against a real MySQL via Testcontainers - the
latter needs Docker running. See `docs/DESIGN.md`'s Testing section for what
each covers.

## Environment variables

`.env.example` at the repo root documents the backend's Docker Compose
overrides (DB credentials, host ports). Copy it to `.env` if you need
non-default values - every variable already has a sensible default baked
into `docker-compose.yml`, so `.env` itself is optional.
