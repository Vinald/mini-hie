# mini-hie: Project Plan

**Author:** Okiror Samuel Vinald
**Started:** 23 December 2026

A personal Java project to build a deeper understanding of how the health
sector fits together, by building a small Health Information Exchange (HIE).

## The idea

A patient visits Clinic A, gets a lab test, then goes to Clinic B. Clinic B
can find the same patient, see their history, and the Ministry gets its
monthly totals. This project is the system in the middle that makes this
work.

## How this project will be built

The first full pass through all six stages is built with AI assistance
(Claude), with heavy inline comments explaining *why* code is structured the
way it is, not just what it does. Once that reference build exists, the plan
is to redesign and rebuild the system from scratch by hand, using this
version as a worked example rather than a copy-paste source. The goal of
that second pass is to internalize the design decisions, not just produce
working code twice.

## Build stages

Each stage works on its own, so the project can stop at any point and still
be useful.

| Stage | Build | What it teaches |
|---|---|---|
| 1 | Patient registration and visits | How clinics work, FHIR `Patient` and `Encounter` |
| 2 | Patient matching across clinics | Why duplicate records are hard: spelling variations, missing IDs, shared phones |
| 3 | Diagnoses and lab orders/results | Medical coding: ICD-10 for diagnoses, LOINC for lab tests |
| 4 | Shared patient history | Consent, access roles, audit logs |
| 5 | Monthly reports sent to DHIS2 | How patient data becomes national statistics |
| 6 | Offline clinics that sync later | Conflict handling and unreliable internet |
| 7 (optional, later) | Standalone React frontend | Consuming your own API as a real client would, separate from the backend's own concerns |

Stage 2 is the most valuable: patient matching is a real, difficult problem
and a strong interview topic. Stage 7 is optional and comes last — it's a
demo layer on top of the finished backend, not where this project's core
learning value is.

## Technology

- **Language and framework:** Java 21, Spring Boot 3
- **Build tool:** Maven
- **Database:** MySQL
- **Containerization:** the whole app (not just its dependencies) runs as a Docker container, built from the project's own Dockerfile and wired into `docker-compose.yml` alongside MySQL and HAPI FHIR
- **Health data standard:** FHIR R4, using HAPI FHIR
- **Deployment:** Docker
- **Architecture:** one application split into clean modules, not microservices
- **Data:** made-up patient data only

## Testing

- Unit tests (`PatientSimilarityScorerTest`, `PatientMatcherTest`,
  `MatchCandidateServiceTest`) cover Stage 2's matching logic directly,
  with repositories mocked - no database needed, run in milliseconds.
- `PatientWorkflowIntegrationTest` runs the full stack - real MySQL via
  Testcontainers, real Flyway migrations, real Hibernate schema
  validation, real controllers - with only the FHIR client mocked out, so
  it never depends on a running HAPI server. It walks one connected
  workflow: register → visit → diagnosis → lab order → result → a noisy
  near-duplicate registration → review queue → confirmed merge → error
  cases. This is the kind of test that would have caught the column-name,
  column-type, and missing-`@Transactional` bugs found by hand during
  Stage 1-3 development, instead of needing a live `docker compose up` and
  curl to discover them.
- Run everything with `mvn test` (needs Docker running, for the
  integration test's MySQL container).

## Git workflow for this project

- One-line commit messages, written in plain language, no AI attribution.
- Commit often — each small working step (a new entity, a new endpoint, a
  passing test) gets its own commit rather than one giant commit per stage.
- `docs/PLAN.md` (this file) is the single place the overall plan lives and
  gets updated as decisions are made, instead of scattering design notes
  across code comments.

---

## Stage 1 — Patient registration and visits

**Goal:** a working REST API where a clinic can register a patient and
record a visit (encounter), backed by MySQL, modeled on FHIR R4 `Patient`
and `Encounter`.

**Done when:** you can create a patient, create a visit for that patient,
fetch a patient with their visit history, and the FHIR resources validate
against HAPI's schema.

### Data model

**Clinic**
- `id`, `name` — created now even though Stage 1 barely uses it, so Stage 2
  doesn't need a migration just to add a second clinic.

**Patient** (maps to FHIR `Patient`)
- `id` (UUID, internal PK)
- `fhirId` (nullable — set once the matching HAPI resource is created)
- `givenName`, `familyName`
- `birthDate`
- `gender` (FHIR `AdministrativeGender`: male/female/other/unknown)
- `nationalId` (nullable — seed for Stage 2's matching problem)
- `phone` (nullable — the "shared household phone" problem lives here too)
- `createdAt`, `clinicId`

**Encounter** (maps to FHIR `Encounter`)
- `id`, `fhirId`
- `patientId` (FK), `clinicId`
- `status` (planned/in-progress/finished — FHIR `EncounterStatus`)
- `class` (ambulatory/emergency/etc — FHIR `EncounterClass`)
- `startedAt`, `endedAt`
- `reasonText` (free text for now — becomes ICD-10 coded in Stage 3)

### Endpoints

| Method | Path | Purpose |
|---|---|---|
| POST | `/patients` | Register a patient |
| GET | `/patients/{id}` | Fetch patient + encounter history |
| GET | `/patients?clinicId=` | List patients registered at a clinic |
| POST | `/patients/{id}/encounters` | Record a visit |
| GET | `/encounters/{id}` | Fetch one visit |

A mapper layer converts between the app's own DTOs/entities and HAPI FHIR
`Patient`/`Encounter` objects, keeping the domain model separate from the
FHIR wire format — needed anyway once Stage 3 adds coded fields.

### Module layout

```
src/main/java/.../
  patient/      PatientController, PatientService, PatientRepository, Patient entity
  encounter/    EncounterController, EncounterService, EncounterRepository
  clinic/       Clinic entity, minimal repository
  fhir/         mappers: Patient <-> HAPI Patient, Encounter <-> HAPI Encounter
  config/       Spring Boot config, Docker-Compose-driven datasource
```

### Decisions locked in

- Migration tool: **Flyway**.
- HAPI runs as a separate server in Docker Compose, called over HTTP — not
  embedded — since talking to a real FHIR server is the point of using FHIR.
- No auth in Stage 1. `/patients` is wide open until Stage 4 adds roles and
  consent — this is a known placeholder, not an oversight.

---

## Stage 2 — Patient matching across clinics

**Goal:** when Clinic B registers what might be an existing patient from
Clinic A, the system finds the likely match (or candidates) instead of
creating a duplicate — and says so when it's not sure, rather than guessing.

**Done when:** two records for "the same person" with realistic noise
(misspelled name, missing national ID, different phone) score as a likely
match; two different people who share a phone number do **not** auto-merge.

### Why this is hard

No single field is reliable alone: `nationalId` is often missing, `phone` is
frequently shared across a household, names vary in spelling, and
`birthDate` is sometimes only a birth year. Matching has to be
**probabilistic, multi-field, and threshold-based** — never "if field X
matches, it's the same person."

### Approach: deterministic pass + weighted scoring

1. **Blocking** — narrow candidates cheaply before scoring (e.g. same
   `familyName` soundex + same birth year). Without blocking, matching is
   O(n²) and won't scale even to a few thousand patients.
2. **Deterministic match (fast path)** — if `nationalId` is present on both
   and equal, it's a match, skip scoring.
3. **Probabilistic match** — weighted similarity across fields:

   | Field | Comparison | Notes |
   |---|---|---|
   | `familyName` | Jaro-Winkler / Levenshtein | handles spelling variation |
   | `givenName` | same | nicknames are a known, accepted limitation |
   | `birthDate` | exact / within N days | partial credit for year-only match |
   | `gender` | exact | low weight, mostly a tie-breaker |
   | `phone` | exact | low weight alone — only meaningful combined with other fields |

   This is Fellegi-Sunter in spirit (weight by how discriminating a field
   is) without the full statistical framework.

4. **Three-way outcome from thresholds** — not binary:
   - score ≥ high threshold → **auto-match**
   - score between thresholds → **possible match**, goes to a human review
     queue
   - score < low threshold → **new patient**

   The "possible match" queue is the most important design decision in this
   stage — it makes the system honest about uncertainty.

### Data model additions

**MatchCandidate**
- `id`, `patientAId`, `patientBId`
- `score`, `scoreBreakdown` (per-field scores, kept for debugging/tuning)
- `status` (pending / confirmed_match / rejected)
- `reviewedBy`, `reviewedAt`

Confirmed matches trigger a **merge**: pick a survivor record, reassign the
loser's `Encounter`s to it, mark the loser `status=merged` with a pointer to
the survivor. Never hard-delete — audit trail matters, and this foreshadows
Stage 4.

### Endpoints

| Method | Path | Purpose |
|---|---|---|
| POST | `/patients` (extended) | Runs matching before insert; response includes `matchStatus` |
| GET | `/match-candidates?status=pending` | Review queue |
| POST | `/match-candidates/{id}/confirm` | Merge the two patients |
| POST | `/match-candidates/{id}/reject` | Dismiss, keep as separate patients |

### Decisions locked in

- Similarity library: **Apache Commons Text** (`org.apache.commons:commons-text`)
  for Jaro-Winkler and Levenshtein — no hand-rolled string distance.
- Threshold values are **not** fixed up front — tune them against a table of
  ~10-15 realistic noisy-pair test cases once the scorer exists.
- Merge-survivor rule still open: decide before building merge, since it
  affects the schema (`mergedIntoId` column either way).

---

## Stage 3 — Diagnoses and lab orders/results

**Goal:** a visit can record a diagnosis (coded to ICD-10) and order a lab
test, which comes back with a result (coded to LOINC) — the point where the
system stops using free text and becomes genuinely interoperable.

**Done when:** an `Encounter` has coded `Condition`s and `ServiceRequest`/
`Observation` pairs, and you can query "how many patients had diagnosis X
this month" by ICD code, not by string-matching `reasonText`.

### Why this is hard

ICD-10 has ~70,000 codes, LOINC has 100,000+ terms. The real work is giving
clinicians a searchable picker (not a 70,000-item dropdown), storing the
code + display text + system URI (FHIR's `Coding` triple) rather than a bare
string, and handling that a lab **order** and a lab **result** are separate
events in time — the result may arrive hours or days later, or never.

### Data model additions

**Condition** (FHIR `Condition`)
- `id`, `fhirId`, `encounterId`, `patientId`
- `icdCode` (e.g. `A09`), `icdDisplay`, `recordedAt`

**ServiceRequest** — the lab *order* (FHIR `ServiceRequest`)
- `id`, `fhirId`, `encounterId`, `patientId`
- `loincCode`, `loincDisplay`, `status` (draft/active/completed), `orderedAt`

**Observation** — the lab *result* (FHIR `Observation`)
- `id`, `fhirId`, `serviceRequestId` (FK, links result to its order)
- `valueQuantity` + `unit`, or `valueString` for qualitative results
- `status` (preliminary/final/corrected — results get amended)
- `resultedAt`

Separating order (`ServiceRequest`) from result (`Observation`) as two
tables with a FK — rather than one "lab test" row — mirrors reality and
matches FHIR's workflow pattern.

### Where codes come from

Seed a small curated subset (~50 common ICD-10 codes, ~20-30 common LOINC
lab tests relevant to a clinic) via a Flyway migration from CSV, rather than
loading the full code systems — realistic scope for a personal project,
still teaches the coding-system concept.

### Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/codes/icd?q=` | Search seeded ICD codes |
| GET | `/codes/loinc?q=` | Search seeded LOINC codes |
| POST | `/encounters/{id}/conditions` | Record a diagnosis |
| POST | `/encounters/{id}/service-requests` | Order a lab test |
| POST | `/service-requests/{id}/observations` | Record a result against an order |
| GET | `/patients/{id}/conditions` | Diagnosis history |

### Open decision

- Exact seed-data scope (which ~50 ICD-10 / ~20 LOINC entries) — to be
  finalized when this stage starts.

---

## Stage 4 — Shared patient history

**Goal:** real login (not a trusted header), role-based access, and a
patient's consent actually gating who can see their cross-clinic history -
fully enforced, not just recorded for audit.

**Roles:**
- `CLINICIAN` - tied to exactly one clinic. Does the clinical work
  (register patients, record visits/diagnoses/labs). Can only act "as"
  their own clinic, and can only view a patient they didn't register if
  that patient has granted consent to the clinician's clinic.
- `RECORDS_OFFICER` - reviews Stage 2's match queue, manages consent, sees
  the audit log. Bypasses consent entirely - that oversight role requires
  cross-clinic visibility by definition.
- `ADMIN` - account management only, no clinic of its own.

**Auth:** `POST /auth/login` issues a JWT (HS256, `io.jsonwebtoken`/jjwt)
carrying the username, role, and clinic id as claims, so every later
request is authorized without a database round trip. Stateless - no
sessions, no CSRF, `@PreAuthorize` on controller methods for role checks.
Accounts are seeded demo data (see `V12__create_user_table.sql`); there's
no self-registration endpoint, matching how a real deployment would have
admin-provisioned accounts, not open signup.

**Consent:** patient-level, not encounter-level - once a patient consents
to let a clinic see their shared history (`POST /patients/{id}/consents`),
that clinic sees all of it, not just specific visits. Enforced by
`PatientAccessGuard`, used everywhere a read can expose cross-clinic data
(`GET /patients/{id}`, `GET /patients/{id}/conditions`, and the
auto-match path in registration, which would otherwise leak another
clinic's full patient record just by attempting to register a match).
Revocable, never deleted (`revoked_at`), for the same audit-trail reasons
as `patient.merged_into_id`.

**Audit log:** one row per security-relevant action (`VIEW_PATIENT`,
`GRANT_CONSENT`, `ACCESS_DENIED`, ...), with username/role copied in
rather than foreign-keyed, so a log entry stays readable even if the
account is later changed. `GET /audit-logs` - records office/admin only.

**Known scope cut:** `GET /encounters/{id}` and `GET /service-requests/{id}`
are not consent-guarded like the patient-level reads are - fetching one
known resource by its own id is a much smaller exposure than reading a
patient's full history, and guarding every single endpoint would have
pushed this stage well past a reasonable session's scope. Worth revisiting
if this project continues past its current form.

## Stage 5 — Monthly reports to DHIS2

**Goal:** turn this project's own recorded encounters/diagnoses/labs into
the kind of monthly aggregate counts a real facility submits to DHIS2 -
the platform most African health ministries actually use for this (see
"the idea" at the top of this plan).

**Why aggregation, not patient-level export:** DHIS2's core API
(`/api/dataValueSets`) is built around aggregate counts per org unit per
period per data element, not individual patient records - that's the
actual shape national reporting takes, and it's also why this stage
doesn't need to touch consent at all (an aggregate count isn't anyone's
personal data).

**Indicators this project reports (deliberately small, three is enough to
teach the pattern):**
- Outpatient attendances - count of `Encounter` rows for a clinic in a
  given month
- Malaria cases confirmed - count of `Condition` rows with `icdCode` in
  (`B50`, `B51`, `B54`) for a clinic in a given month
- Lab tests completed - count of `ServiceRequest` rows with
  `status = COMPLETED` for a clinic in a given month

**Flow:**
1. `POST /clinics/{clinicId}/reports?period=2026-12` - computes the three
   counts and stores them as a `MonthlyReport` + its `MonthlyReportValue`
   line items. This step needs nothing external - it only reads this
   project's own data - and is fully testable without a DHIS2 instance.
2. `GET /clinics/{clinicId}/reports?period=...` - review the generated
   numbers before sending anything anywhere.
3. `POST /reports/{reportId}/submit` - builds a DHIS2 `dataValueSet`
   payload and POSTs it to a configured DHIS2 instance.

**Decision: bring your own DHIS2 instance, not a guessed URL.** A real
DHIS2 deployment is too heavy to add to `docker-compose.yml` for this
project (its own Postgres+PostGIS, a large WAR, meaningful memory), and a
public demo server's URL changes over time - hardcoding one here risks
pointing at something that no longer exists by the time this is read.
`dhis2.base-url`, `dhis2.username`, `dhis2.password`, and the three
`dhis2.data-elements.*` UIDs are **all blank by default** in
`application.yml`; `POST /reports/{id}/submit` fails fast with a clear
config error until they're filled in against a real DHIS2 instance's own
metadata (data element UIDs are generated per-instance - there's no way
to guess them correctly). This mirrors how HAPI FHIR needed a real server
too, except DHIS2 isn't self-hostable here, so step 3 is the one piece of
this stage that needs something outside this project to actually exercise
end-to-end.

**Role:** reporting is an administrative function, not per-clinician work
- both endpoints are `RECORDS_OFFICER`/`ADMIN` only, same as Stage 2's
  match-review queue.

## Stage 6 — Offline clinics that sync later

**Goal:** a clinic with no live connection queues its work locally and
submits it as one batch once connectivity returns - and when two offline
edits to the *same* patient genuinely conflict, the system catches that
instead of silently letting one overwrite the other.

**Why this needs a real update path first:** every write Stages 1-3 built
is a pure create (register a patient, add an encounter, order a lab) -
there was nothing to *conflict* on, since nothing could be edited twice.
Stage 6 adds exactly one editable field set - a patient's contact info
(`phone`, `nationalId`) - via `PATCH /patients/{id}`, with a JPA `@Version`
column for optimistic concurrency. That one write path is enough to
demonstrate the real problem: two offline devices each editing the same
patient's phone number before either synced.

**Batch submission (`POST /sync/batches`):** a clinic sends a list of
queued operations, each carrying a client-generated `idempotencyKey` and
the client's own timestamp for when the edit actually happened (not when
it's finally synced - the two can be hours or days apart). Two operation
kinds:
- `CREATE_ENCOUNTER` - a pure create, delegates straight to
  `EncounterService`. No conflict is possible; the only concern here is
  *unreliable internet* - retrying the same batch after a dropped
  connection must not create the encounter twice, which the idempotency
  ledger (`SyncOperationLedger`) guarantees.
- `UPSERT_PATIENT_CONTACT` - carries the `expectedVersion` the offline
  device last saw. If the patient's version has moved on since, that's a
  real conflict (someone else changed this patient while this device was
  offline) - the update is **not** applied blindly. Instead it's queued as
  a `SyncConflict` row for a human to resolve, the same "don't guess, ask
  a person" philosophy as Stage 2's possible-match queue.

**Conflict resolution:** `GET /sync/conflicts?status=pending` and
`POST /sync/conflicts/{id}/resolve` (`acceptClient: true/false`) - records
office/admin only, same role as reviewing Stage 2's matches. Accepting
applies the queued offline edit over whatever is current; rejecting
discards it and keeps the server's version.

**What this stage deliberately does not do:** handle conflicting *new
patient* registrations from two offline devices - that's already Stage
2's job (two registrations are two rows that get matched, not a version
conflict on one row). Stage 6 is specifically about edits to a record
that already exists on both sides.

## Stage 7 — Standalone React frontend (optional, later)

**Goal:** a real UI for the API built in Stages 1-6 - register a patient,
see a possible-match review queue, browse visit history, record a
diagnosis/lab order - built as its own separate project, not bolted onto
the Spring Boot app.

**Why separate, not embedded:** the backend's whole point is to be a
standalone API a real client could consume (that's what Stage 2's
`matchStatus` response and the FHIR mirroring are for). A frontend living
in its own repo/folder, calling the API over HTTP like any other client
would, keeps that boundary honest instead of letting the UI quietly depend
on backend internals.

**Scope (sketch, to be detailed when this stage starts):**
- React + Vite, calling the REST endpoints already documented in Stages 1-3
- Patient registration form, patient search/detail with visit history
- Stage 2's match-candidate review queue as an actual screen (the most
  interesting UI to build, since it's a real workflow, not just a CRUD form)
- No auth UI until Stage 4 exists on the backend

**Decisions already locked in:**
- Framework: React.
- Deployment: separate from the backend - own `Dockerfile`/dev server, not
  added to the existing `docker-compose.yml` app service.
- Timing: built last, after the backend stages are functional - this is a
  demo/consumption layer, not core to the project's learning goals.

---

## Sharing the work

Publish a short blog post after each stage. Explaining the work deepens
understanding and shows progress on the portfolio site.
