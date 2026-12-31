# mini-hie (Mini Health Information Exchange): design

**Author:** Okiror Samuel Vinald

This document explains how mini-hie is put together and why: the data
model behind each feature, the decisions that shaped it, and the
trade-offs that were made on purpose. The [README](../README.md) covers
running the project; this covers how it works.

## The idea

A patient visits Clinic A and gets a lab test, then later turns up at
Clinic B. Clinic B should be able to find that same patient, see their
history (with the patient's consent), and the Ministry of Health should
get its monthly totals without anyone retyping numbers. A Health
Information Exchange (HIE) is the system in the middle that makes this
work. mini-hie is a small but complete one.

The system is organised into seven stages. Each builds on the one before
and works on its own:

| Stage | Capability | Health-sector concept |
|---|---|---|
| 1 | Patient registration and visits | FHIR `Patient` and `Encounter` |
| 2 | Patient matching across clinics | Record linkage: misspellings, missing IDs, shared phones |
| 3 | Diagnoses, lab orders and results | Medical coding: ICD-10 and LOINC |
| 4 | Login, roles, consent, audit log | Who may see what, and proof of who did |
| 5 | Monthly aggregate reports to DHIS2 | How patient data becomes national statistics |
| 6 | Offline batch sync with conflict handling | Clinics with unreliable internet |
| 7 | React frontend | Consuming the API as a real, separate client |

All patient data in the project is made up.

## Architecture

```mermaid
flowchart LR
    UI["React frontend<br/>(Vite, Carbon)"] -- "REST + JWT" --> API["Spring Boot API"]
    API -- "JPA / Flyway" --> DB[("MySQL")]
    API -- "FHIR R4 over HTTP" --> FHIR["HAPI FHIR server"]
    API -. "dataValueSets<br/>(optional)" .-> DHIS2["DHIS2 instance"]
```

- **One application, clean modules, not microservices.** The backend is a
  single Spring Boot app split into packages by domain: `patient`,
  `encounter`, `matching`, `coding`, `condition`, `labs`, `consent`,
  `audit`, `security`, `reporting`, `sync`, `clinic`, plus `fhir` for the
  FHIR mappers and `common` for error handling. The interesting problems
  here are data problems, not deployment problems, and one deployable
  keeps transactions simple.
- **MySQL is the source of truth.** Flyway owns the schema
  (`backend/src/main/resources/db/migration`, V1 to V22) and Hibernate
  runs with `ddl-auto: validate`, so any drift between entities and
  migrations fails at startup instead of in production.
- **Entities reference each other by id, not JPA associations.** A
  `Condition` stores `encounterId`, not an `Encounter` object. Modules
  stay decoupled, nothing lazy-loads across module boundaries, and every
  cross-module read is an explicit repository call. Where a query needs
  to cross tables (for example "malaria cases at this clinic this month")
  it is a native SQL join.
- **FHIR is a mirror, not the database.** Each patient, encounter,
  diagnosis, lab order and result is also created on a real HAPI FHIR R4
  server through HAPI's client, and the returned FHIR id is stored on the
  row. Talking to a real FHIR server is the point of using FHIR at all;
  embedding a FHIR library and never sending anything anywhere would
  miss it. If the FHIR server is down, the write still succeeds locally
  and the mirror is logged as skipped: a clinic must never be blocked
  from registering a patient because a downstream system is unavailable.
- **The frontend is a separate client.** It lives in its own folder,
  builds to static files served by nginx, and calls the API over HTTP
  with CORS like any third-party consumer. It has no access to backend
  internals, which keeps the API honest.
- **Errors are consistent.** `GlobalExceptionHandler` maps exceptions to
  a `{"message": "..."}` body: 400 for bad input, 401 for bad credentials,
  403 for authorization and consent failures, 404 for missing resources,
  409 for state conflicts (already reviewed, stale version, duplicate
  username).

---

## Stage 1: Patient registration and visits

A clinic registers a patient and records visits for them.

**Data model**
- `clinic`: `id`, `name`, `dhis2_org_unit_id` (Stage 5).
- `patient` (FHIR `Patient`): `id` (UUID), `fhir_id`, `given_name`,
  `family_name`, `birth_date`, `gender` (FHIR `AdministrativeGender`),
  `national_id` and `phone` (both nullable on purpose, see Stage 2),
  `clinic_id` (the registering clinic), `created_at`, `merged_into_id`
  (Stage 2), `version` (Stage 6).
- `encounter` (FHIR `Encounter`): `id`, `fhir_id`, `patient_id`,
  `clinic_id` (where the visit happened, which can differ from the
  patient's home clinic), `status` (planned, in-progress, finished),
  `encounter_class` (ambulatory, emergency, inpatient), `started_at`,
  `ended_at`, `reason_text`.

**Endpoints**

| Method | Path | Purpose |
|---|---|---|
| POST | `/patients` | Register a patient (runs Stage 2 matching first) |
| GET | `/patients/{id}` | Patient with visit history |
| GET | `/patients?clinicId=` | Patients registered at a clinic |
| POST | `/patients/{id}/encounters` | Record a visit |
| GET | `/encounters/{id}` | One visit |
| GET | `/clinics` | The clinics, for pickers |

A mapper layer (`ug.minihie.fhir`) converts between the app's own
entities and HAPI's FHIR model objects, keeping the domain model separate
from the FHIR wire format.

---

## Stage 2: Patient matching across clinics

When Clinic B registers someone who may already exist at Clinic A, the
system should find them instead of creating a duplicate, and say so when
it isn't sure rather than guessing.

### Why this is hard

No single field can be trusted alone. National IDs are often missing.
Phones are shared across a household. Names are spelled differently from
one registration to the next. A birth date is sometimes only a birth
year. Matching therefore has to be multi-field, weighted and
threshold-based, never "if field X matches, it's the same person".

### How the matcher works (`PatientMatcher`, `PatientSimilarityScorer`)

1. **Deterministic fast path.** If the new registration has a national
   ID and an existing patient has the same one, that's an automatic
   match and scoring is skipped. This is an indexed lookup
   (`idx_patient_national_id`).
2. **Blocking.** Candidates are narrowed cheaply before any scoring:
   existing patients with the exact same birth date, or whose family
   name starts with the same first three letters (case-insensitive).
   Three letters tolerates a misspelled ending while keeping the
   candidate set small. Without blocking, every registration would be
   compared against every patient.
3. **Weighted similarity.** Each candidate gets a score from 0 to 1, a
   weighted sum of per-field similarity, Fellegi-Sunter in spirit
   (weight each field by how discriminating it is) without the full
   statistical framework:

   | Field | Comparison | Weight |
   |---|---|---|
   | Family name | Jaro-Winkler | 0.35 |
   | Birth date | exact = 1.0, same year = partial credit | 0.30 |
   | Given name | Jaro-Winkler | 0.15 |
   | Phone | exact | 0.15 |
   | Gender | exact | 0.05 |

   String similarity comes from Apache Commons Text, not a hand-rolled
   implementation. Phone is weighted low because a shared household
   phone alone must never merge two people.
4. **Three outcomes, not two.**
   - score of 0.85 or more: **auto-match**, the existing record is returned
   - 0.55 up to 0.85: **possible match**, the new patient is created and
     the pair goes to a human review queue
   - below 0.55: **new patient**

   The possible-match queue is the most important decision in this
   stage: it makes the system honest about uncertainty.

Each queued pair is a `match_candidate` row (`patient_a_id`,
`patient_b_id`, `score`, `score_breakdown` with the per-field scores,
`status`, `reviewed_by`, `reviewed_at`). The review screen shows both
records side by side with the per-field scores.

### Merging

Confirming a match merges the two records. **The older record survives**,
because it is the one most likely to already carry real history. The
newer record's encounters are reassigned to the survivor, and the newer
row gets `merged_into_id` pointing at it. Nothing is ever deleted: the
audit trail matters. The reviewer is recorded from the logged-in account,
not a free-text field.

| Method | Path | Purpose |
|---|---|---|
| GET | `/match-candidates?status=pending` | Review queue, with both patients embedded |
| POST | `/match-candidates/{id}/confirm` | Merge the pair |
| POST | `/match-candidates/{id}/reject` | Keep them as two patients |

The thresholds and weights are checked against realistic noisy pairs in
`PatientSimilarityScorerTest` and `PatientMatcherTest` (misspelled names,
missing IDs, two different people sharing a phone).

---

## Stage 3: Diagnoses, lab orders and results

A visit can record coded diagnoses and lab tests. This is where the
system stops using free text and becomes interoperable: "how many
malaria cases this month" becomes a query on a code, not a string search.

### Coding

- Diagnoses use **ICD-10** and lab tests use **LOINC**. The full code
  systems are huge (around 70,000 ICD-10 codes and 100,000+ LOINC terms),
  so the project seeds a curated subset relevant to a clinic: 51 ICD-10
  codes and 25 LOINC tests, loaded by Flyway migrations V7 and V8.
- Clinicians search by name or code (`GET /codes/icd?q=`,
  `GET /codes/loinc?q=`) through a type-ahead picker, never a giant
  dropdown.
- The client sends only the code. The display text is looked up
  server-side and copied onto the record, so a diagnosis can't carry a
  code that doesn't exist or a label that doesn't match it, and it still
  reads correctly if the seed data is edited later.

### Orders and results are separate events

A lab **order** (`service_request`, FHIR `ServiceRequest`) and its
**result** (`observation`, FHIR `Observation`) are two tables linked by a
foreign key, not one "lab test" row. A result can arrive hours or days
later, or never, and can be amended: an observation is `preliminary`,
`final` or `corrected`, and a result can be numeric (`value_quantity` +
`unit`) or text (`value_string`), exactly one of the two. A final or
corrected result moves its order to `completed`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/codes/icd?q=`, `/codes/loinc?q=` | Search seeded codes |
| POST | `/encounters/{id}/conditions` | Record a diagnosis |
| GET | `/patients/{id}/conditions` | Diagnosis history |
| POST | `/encounters/{id}/service-requests` | Order a lab test |
| GET | `/service-requests/{id}` | One lab order |
| POST | `/service-requests/{id}/observations` | Record a result |
| GET | `/patients/{id}/service-requests` | Lab history: each order with its results |

---

## Stage 4: Login, roles, consent and audit

Real login, role-based access, and a patient's consent actually gating
who can see their cross-clinic history: enforced, not just recorded.

### Roles

- **CLINICIAN**: tied to exactly one clinic. Does the clinical work and
  can only act at their own clinic. Can see a patient registered
  elsewhere only while that patient has an active consent for the
  clinician's clinic.
- **RECORDS_OFFICER**: reviews the match queue and sync conflicts,
  manages consent, runs reports, reads the audit log. Sees across clinics,
  since that oversight is the point of the role.
- **ADMIN**: manages accounts (create, deactivate, reactivate) and has
  the same oversight screens. No clinic of its own.

### Authentication

`POST /auth/login` checks a BCrypt password hash and issues a JWT (HS256,
jjwt) carrying the username, role and clinic id, so every later request
is authorised from the token without a database round trip. The API is
stateless: no sessions, no CSRF, `@PreAuthorize` on controllers for role
checks. There is no self-registration; accounts are provisioned by an
admin, the way a real deployment works. Deactivated accounts can't log
in; because authorisation reads the token alone, a token issued before
deactivation stays valid until it expires (one hour by default).

### Consent

Consent is patient-level: once a patient consents to a clinic
(`POST /patients/{id}/consents`), that clinic sees their whole shared
history. Only the patient's own clinic (or a records officer) can grant
or revoke it. Revoking sets `revoked_at`; consent rows are never
deleted.

The rule lives in one place, `PatientAccessGuard`, and is applied to
every read that can expose a patient's data: the patient record,
diagnoses, lab history, a single visit, a single lab order, the consent
list itself, and the auto-match path of registration (which would
otherwise leak another clinic's patient just by registering a
look-alike).

### Audit log

Every security-relevant action writes an `audit_log` row: patient views,
denied access, consent changes, contact edits, report generation and
submission, sync conflict resolution, and account changes. Username and
role are copied into the row rather than foreign-keyed, so an entry stays
readable even if the account changes later. `GET /audit-logs` (optionally
`?patientId=`) is for records officers and admins.

| Method | Path | Purpose |
|---|---|---|
| POST | `/auth/login` | Get a JWT |
| POST | `/patients/{id}/consents` | Grant consent to a clinic |
| POST | `/consents/{id}/revoke` | Revoke consent |
| GET | `/patients/{id}/consents` | Consent history |
| GET | `/audit-logs` | Audit trail |
| GET, POST | `/users` | List and create accounts (admin) |
| POST | `/users/{id}/deactivate`, `/users/{id}/activate` | Account status (admin) |

---

## Stage 5: Monthly reports to DHIS2

Turn the recorded visits, diagnoses and labs into the monthly aggregate
counts a facility submits to DHIS2, the platform most African health
ministries use for national reporting.

**Why aggregates, not patient records.** DHIS2's core API
(`/api/dataValueSets`) takes counts per organisation unit, per period,
per data element. That is the real shape of national reporting, and it
is also why this stage needs no consent check: an aggregate count is
nobody's personal data.

**Indicators** (three is enough to show the pattern):
- Outpatient attendances: encounters at the clinic in the month
- Malaria cases confirmed: diagnoses with ICD-10 `B50`, `B51` or `B54`
  at the clinic in the month
- Lab tests completed: completed lab orders at the clinic in the month

**Two steps, on purpose.**
1. `POST /clinics/{clinicId}/reports?period=yyyy-MM` computes the counts
   and stores a `monthly_report` with its `monthly_report_value` lines.
   It reads only this project's own data and needs nothing external.
   Regenerating a report replaces its values and returns it to draft.
2. `POST /reports/{id}/submit` builds a DHIS2 `dataValueSet` (period
   converted to DHIS2's `yyyyMM`) and posts it to the configured
   instance. Success or failure is recorded on the report.

**Bring your own DHIS2 instance.** A real DHIS2 is too heavy to run in
this project's Docker Compose, and public demo servers change over time.
So `dhis2.base-url`, credentials and the three data element UIDs are
blank by default in `application.yml`, and submission fails with a clear,
recorded error until they are filled in against a real instance (data
element UIDs are generated per instance, so they can't be guessed). Each
clinic's DHIS2 org unit id is stored on the `clinic` row.

---

## Stage 6: Offline clinics that sync later

A clinic without a live connection queues its work on a device and
submits it as one batch when connectivity returns. When two offline
edits to the same patient genuinely conflict, the system catches it
instead of letting one silently overwrite the other.

**An editable field to conflict on.** Registration, visits and labs are
all pure creates, so nothing could conflict. Stage 6 adds one editable
field set, a patient's phone and national ID, through
`PATCH /patients/{id}` with an `expectedVersion` and a JPA `@Version`
column. A stale `expectedVersion` returns 409 instead of overwriting.

**Batch submission (`POST /sync/batches`).** Each queued operation
carries a client-generated `idempotencyKey` and the time the edit
actually happened on the device. Two operation types:
- `CREATE_ENCOUNTER`: a pure create. The concern here is unreliable
  internet: retrying a batch after a dropped connection must not record
  the visit twice. The `sync_operation_ledger` table guarantees it: an
  idempotency key that was already applied returns its original result.
- `UPSERT_PATIENT_CONTACT`: carries the `expectedVersion` the device last
  saw. If the patient has changed since, the edit is **not** applied.
  It is stored as a `sync_conflict` for a person to decide, the same
  "don't guess, ask" approach as Stage 2's review queue.

One failing operation doesn't stop the rest of the batch; each operation
gets its own result.

**Resolution.** `GET /sync/conflicts?status=pending` lists conflicts
with the patient as it is now on the server, so a reviewer can compare
the current phone with the one the device sent.
`POST /sync/conflicts/{id}/resolve` with `acceptClient: true` applies
the device's edit; `false` discards it.

Conflicting new-patient registrations from two offline devices are not a
Stage 6 problem: they are two rows, and Stage 2's matcher handles them.

---

## Stage 7: React frontend

A UI for everything above, built as a separate project in `frontend/`.

- React 19 + TypeScript + Vite, with IBM's Carbon Design System (the
  design system OpenMRS 3 uses, which fits the health-sector setting).
- A thin hand-written API client (`src/api/client.ts`) mirrors the
  backend DTOs. A generated OpenAPI client would be more machinery than
  this needs.
- The JWT session is kept in `localStorage` so a refresh doesn't log the
  user out. That is a known trade-off for a demo client (an XSS payload
  could read it), not a pattern for production.
- Screens are shown by role, and the backend enforces the same rules
  independently. The UI only avoids offering actions that would be
  rejected.

| Screen | Roles |
|---|---|
| Patients by clinic, register patient (with match outcome) | all |
| Patient record: visits, diagnoses, labs, consent, contact edit, record visit/diagnosis/lab/result | all (recording: clinician at that clinic) |
| Match review (side-by-side comparison) | records officer, admin |
| Monthly reports | records officer, admin |
| Sync conflicts | records officer, admin |
| Audit log | records officer, admin |
| User accounts | admin |

---

## Testing

- **Unit tests** (Mockito, no database, milliseconds):
  `PatientSimilarityScorerTest` and `PatientMatcherTest` cover scoring,
  thresholds and blocking with realistic noisy pairs;
  `MatchCandidateServiceTest` covers merge direction and review rules;
  `ReportGenerationServiceTest` covers the three indicators and
  regeneration; `SyncBatchServiceTest` covers idempotent replays and
  version conflicts.
- **Integration test** (`PatientWorkflowIntegrationTest`): the full stack
  against a real MySQL in Docker via Testcontainers, with real Flyway
  migrations, Hibernate schema validation, Spring Security and
  controllers. Only the FHIR client is mocked. It walks one connected
  workflow: login for each role, registration, the clinic rule, consent
  granted and revoked, a visit, a diagnosis, a lab order and result, a
  noisy near-duplicate going to review, the merge, lab history, and
  admin account management.
- **CI** runs the backend tests and the frontend lint and build on every
  push and pull request (`.github/workflows/ci.yml`).

## Known limitations

These are deliberate scope boundaries for a learning-sized system, not
oversights:

- Merging reassigns encounters to the surviving record, but diagnoses and
  lab orders keep the merged record's patient id.
- Seed code sets are curated subsets, not full ICD-10 or LOINC.
- A deactivated account's existing token works until it expires.
- DHIS2 submission needs an external instance (see Stage 5).
- The JWT secret and demo passwords in the repository are for local use
  only; see the README for overriding the secret.
