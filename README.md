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
- PostgreSQL, Flyway migrations
- FHIR R4 via HAPI FHIR
- Docker Compose for local Postgres + HAPI

## Running locally

Not yet runnable — Stage 1 is in progress. See `docs/PLAN.md` for the build
order.
