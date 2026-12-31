# mini-hie: Mini Health Information Exchange

[![CI](https://github.com/Vinald/mini-hie/actions/workflows/ci.yml/badge.svg)](https://github.com/Vinald/mini-hie/actions/workflows/ci.yml)

A small but complete Health Information Exchange (HIE): the system in the
middle that lets a patient be recognised across clinics, records
diagnoses and lab results in standard medical codes, enforces patient
consent, and turns clinic data into the monthly totals a Ministry of
Health reports through DHIS2.

Built with Java 21 and Spring Boot, MySQL, a real HAPI FHIR R4 server,
and a React + TypeScript frontend using IBM's Carbon Design System.

![Patient record with visits, coded diagnoses, lab results and consent](docs/screenshots/03-patient-record.png)

## The scenario

A patient visits Kampala Central Clinic with a fever, is diagnosed with
malaria and has a blood smear. Two weeks later she turns up at Entebbe
Road Clinic. mini-hie lets Entebbe find the same patient instead of
creating a duplicate, see her history once she has consented to share
it, and record the new visit. At the end of the month, both clinics'
visits, malaria cases and completed lab tests roll up into an aggregate
report ready for DHIS2.

## Features

| | What it does | Who uses it |
|---|---|---|
| **Registration and visits** | Register patients and record visits; every record is mirrored to a FHIR R4 server as `Patient`, `Encounter`, `Condition`, `ServiceRequest` and `Observation` | Clinician |
| **Patient matching** | Each registration is matched against existing patients with blocking, a national ID fast path and weighted Jaro-Winkler scoring. Confident matches link automatically; uncertain ones go to a side-by-side review queue; confirmed matches merge into the older record | Clinician registers, records officer reviews |
| **Coded clinical data** | Diagnoses in ICD-10 and lab tests in LOINC through type-ahead pickers; lab orders and results are separate events, with preliminary, final and corrected results | Clinician |
| **Consent and access control** | JWT login with three roles; a clinic sees another clinic's patient only while that patient's consent is active; every view, denial and change goes to an audit log | Everyone |
| **DHIS2 reporting** | Monthly aggregate indicators per clinic (outpatient attendances, confirmed malaria, completed lab tests), submitted as a DHIS2 `dataValueSet` | Records officer |
| **Offline sync** | Batches queued on offline devices sync with idempotency keys (safe to retry) and optimistic versioning; conflicting edits are queued for a person to resolve | Clinician submits, records officer resolves |
| **Account management** | Admins create, deactivate and reactivate staff accounts | Admin |

## Screenshots

| | |
|---|---|
| ![Possible-match review](docs/screenshots/06-match-review.png) **Possible-match review.** Both records side by side with the per-field similarity behind the score. | ![ICD-10 code picker](docs/screenshots/04-icd-code-picker.png) **Coded diagnoses.** Type-ahead search over ICD-10 (and LOINC for lab tests). |
| ![Registration flagged as a possible duplicate](docs/screenshots/05-register-possible-match.png) **Registration.** A near-duplicate is created but flagged for review instead of silently merged. | ![Sync conflicts](docs/screenshots/08-sync-conflicts.png) **Sync conflicts.** An offline edit that arrived after someone else changed the patient. |
| ![Monthly report](docs/screenshots/07-monthly-report.png) **Monthly report.** Aggregate indicators ready to submit to DHIS2. | ![Audit log](docs/screenshots/09-audit-log.png) **Audit log.** Every view, denied access and change, filterable by action and patient. |
| ![Patients by clinic](docs/screenshots/02-patients.png) **Patients by clinic.** | ![User accounts](docs/screenshots/10-user-accounts.png) **User accounts.** Admin-provisioned staff accounts. |

## Architecture

```mermaid
flowchart LR
    UI["React frontend<br/>(Vite, Carbon)"] -- "REST + JWT" --> API["Spring Boot API"]
    API -- "JPA / Flyway" --> DB[("MySQL")]
    API -- "FHIR R4 over HTTP" --> FHIR["HAPI FHIR server"]
    API -. "dataValueSets<br/>(optional)" .-> DHIS2["DHIS2 instance"]
```

One Spring Boot application split into domain packages, with MySQL as
the source of truth (schema owned by Flyway), a real HAPI FHIR server
receiving a FHIR copy of every clinical record, and the frontend as a
separate client of the API. [docs/DESIGN.md](docs/DESIGN.md) explains
each part and the reasoning behind it.

**Tech stack:** Java 21, Spring Boot 3.3, Spring Security, jjwt, Spring
Data JPA, Flyway, MySQL 8.4, HAPI FHIR 7.4 (client and server), Apache
Commons Text, JUnit 5, Mockito, Testcontainers; React 19, TypeScript,
Vite, React Router, Carbon Design System; Docker Compose, nginx, GitHub
Actions.

## Getting started

You need Docker. Then:

```bash
git clone https://github.com/Vinald/mini-hie.git
cd mini-hie
docker compose up --build
```

The first build downloads the Maven and npm dependencies and takes a few
minutes. When it's up, open **http://localhost:5173** and sign in with
one of the demo accounts. The password for all of them is
`password123`.

| Username | Role | Clinic |
|---|---|---|
| `clinician.kampala` | Clinician | Kampala Central Clinic |
| `clinician.entebbe` | Clinician | Entebbe Road Clinic |
| `records.officer` | Records officer | all |
| `admin` | Admin | all |

| Service | URL |
|---|---|
| Frontend | http://localhost:5173 |
| API | http://localhost:8080 |
| HAPI FHIR server | http://localhost:8081/fhir |
| MySQL | `localhost:3307` (user `minihie`, password `minihie`) |

If one of those ports is taken on your machine, copy `.env.example` to
`.env` and change `WEB_HOST_PORT`, `APP_HOST_PORT`, `HAPI_HOST_PORT` or
`DB_HOST_PORT`. Every variable has a default, so `.env` is optional.

### A two-minute walkthrough

1. Sign in as `clinician.kampala`, open **Patients** and pick Amina
   Okello. Record a visit, add a diagnosis (type "mal" to find malaria)
   and order a lab test, then record its result.
2. Still as the Kampala clinician, register `Grace Nakatto`, born
   2001-07-23. She closely resembles Grace Nakato at Entebbe, so the
   registration is flagged as a possible duplicate.
3. Sign in as `records.officer` and open **Match review** to compare the
   two records and confirm or reject the match.
4. Open **Reports**, choose a clinic and generate this month's report.
5. Open **Audit log** to see every one of those actions, including any
   denied access.
6. Sign in as `clinician.entebbe` and try to open a Kampala patient
   without consent: access is denied and logged.

## Running parts locally

To work on the code with hot reload, run only the databases in Docker:

```bash
docker compose up -d mysql hapi-fhir

cd backend
mvn spring-boot:run          # API on http://localhost:8080

cd ../frontend
npm install
npm run dev                  # UI on http://localhost:5173
```

The backend's defaults in `application.yml` point at the Compose
services on `localhost`. Set `VITE_API_BASE_URL` in `frontend/.env.local`
if the API is somewhere else.

## Configuration

The main settings, all overridable with environment variables:

| Variable | Default | Purpose |
|---|---|---|
| `APP_JWT_SECRET` | dev-only placeholder | Token signing key (32+ characters). Set your own for anything shared |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Where the frontend is served from |
| `HAPI_FHIR_BASE_URL` | `http://localhost:8081/fhir` | FHIR server the API mirrors records to |
| `DHIS2_BASEURL`, `DHIS2_USERNAME`, `DHIS2_PASSWORD` | blank | Your DHIS2 instance, for report submission |
| `DHIS2_DATAELEMENTS_OUTPATIENTATTENDANCES`, `DHIS2_DATAELEMENTS_MALARIACASESCONFIRMED`, `DHIS2_DATAELEMENTS_LABTESTSCOMPLETED` | blank | That instance's data element UIDs for the three indicators |

DHIS2 submission is optional: generating and reviewing reports works
without it, and submitting fails with a clear message until a DHIS2
instance is configured. See [docs/DESIGN.md](docs/DESIGN.md#stage-5-monthly-reports-to-dhis2).

## API overview

Every endpoint except login needs `Authorization: Bearer <token>` from
`POST /auth/login`.

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/login` |
| Patients | `POST /patients`, `GET /patients?clinicId=`, `GET /patients/{id}`, `PATCH /patients/{id}` |
| Visits | `POST /patients/{id}/encounters`, `GET /encounters/{id}` |
| Coding | `GET /codes/icd?q=`, `GET /codes/loinc?q=` |
| Diagnoses | `POST /encounters/{id}/conditions`, `GET /patients/{id}/conditions` |
| Labs | `POST /encounters/{id}/service-requests`, `GET /service-requests/{id}`, `POST /service-requests/{id}/observations`, `GET /patients/{id}/service-requests` |
| Matching | `GET /match-candidates?status=pending`, `POST /match-candidates/{id}/confirm`, `POST /match-candidates/{id}/reject` |
| Consent | `POST /patients/{id}/consents`, `GET /patients/{id}/consents`, `POST /consents/{id}/revoke` |
| Reporting | `POST /clinics/{id}/reports?period=yyyy-MM`, `GET /clinics/{id}/reports?period=`, `GET /reports/{id}`, `POST /reports/{id}/submit` |
| Offline sync | `POST /sync/batches`, `GET /sync/conflicts?status=pending`, `POST /sync/conflicts/{id}/resolve` |
| Admin and reference | `GET /audit-logs`, `GET /users`, `POST /users`, `POST /users/{id}/deactivate`, `POST /users/{id}/activate`, `GET /clinics` |

Request and response shapes, and which role can call what, are described
per stage in [docs/DESIGN.md](docs/DESIGN.md).

## Tests

```bash
cd backend
mvn test
```

46 tests: unit tests for matching, merging, reporting and sync (mocked
repositories, no database), plus a full-stack integration test that runs
the real application against MySQL in Docker through Testcontainers and
walks the whole workflow end to end. Docker must be running for the
integration test. CI runs the backend tests and the frontend lint and
build on every pull request.

## Project structure

```
mini-hie/
├── backend/                  Spring Boot API
│   ├── src/main/java/ug/minihie/
│   │   ├── patient/          registration, contact edits
│   │   ├── encounter/        visits
│   │   ├── matching/         blocking, scoring, review queue, merge
│   │   ├── coding/           ICD-10 and LOINC search
│   │   ├── condition/        diagnoses
│   │   ├── labs/             lab orders and results
│   │   ├── consent/          consent grant and revoke
│   │   ├── security/         JWT login, roles, access guard, accounts
│   │   ├── audit/            audit log
│   │   ├── reporting/        monthly indicators, DHIS2 client
│   │   ├── sync/             offline batches, idempotency, conflicts
│   │   ├── fhir/             mappers to HAPI FHIR R4 resources
│   │   ├── clinic/           clinics
│   │   └── common/           error handling
│   ├── src/main/resources/db/migration/   Flyway migrations V1 to V22
│   └── src/test/             unit and Testcontainers integration tests
├── frontend/                 React + TypeScript + Vite + Carbon client
├── docs/
│   ├── DESIGN.md             how and why it works the way it does
│   └── screenshots/
├── docker-compose.yml        MySQL, HAPI FHIR, API and frontend
└── .github/workflows/ci.yml
```

## Data and security notes

All patient data in this repository is fictional. The demo passwords and
the default JWT secret exist so the project runs out of the box; they are
not suitable for any shared or real deployment. mini-hie is a learning
and portfolio project, not certified software for real patient data.
