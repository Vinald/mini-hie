# mini-hie

A personal Java project simulating a small Health Information Exchange
(HIE): the system in the middle that lets a patient be recognized across
clinics, lets diagnoses and lab results be recorded in standard medical
codes, and lets the Ministry get its monthly totals.

Built in stages, each one useful on its own. See [docs/PLAN.md](docs/PLAN.md)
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
