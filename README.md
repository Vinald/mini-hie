# mini-hie

A personal Java project simulating a small Health Information Exchange
(HIE): the system in the middle that lets a patient be recognized across
clinics, lets diagnoses and lab results be recorded in standard medical
codes, and lets the Ministry get its monthly totals.

Built in stages, each one useful on its own. See [docs/PLAN.md](docs/PLAN.md)
for the full plan, the reasoning behind each design decision, and what's
left to build.

## Stack

- Java 21, Spring Boot 3, Maven
- MySQL, Flyway migrations
- FHIR R4 via HAPI FHIR
- Everything containerized: app, MySQL, and HAPI FHIR all run via
  `docker-compose.yml`, the app built from the project's own `Dockerfile`

## Running locally

```
docker compose up --build
```

Starts MySQL, the HAPI FHIR server, and the app itself (built from source
via the Dockerfile). The app listens on `localhost:8080`.
