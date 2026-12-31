// Mirrors the backend's DTOs (see ../../../backend/src/main/java/ug/minihie)
// by hand rather than generating them - this is a thin demo client, not a
// production integration, so a generated OpenAPI client would be more
// machinery than Stage 7's purpose calls for.

export type Role = "CLINICIAN" | "RECORDS_OFFICER" | "ADMIN";
export type Gender = "MALE" | "FEMALE" | "OTHER" | "UNKNOWN";
export type EncounterStatus = "PLANNED" | "IN_PROGRESS" | "FINISHED";
export type EncounterClass = "AMBULATORY" | "EMERGENCY" | "INPATIENT";
export type MatchCandidateStatus = "PENDING" | "CONFIRMED_MATCH" | "REJECTED";
export type ReportStatus = "DRAFT" | "SUBMITTED" | "FAILED";
export type ReportIndicator = "OUTPATIENT_ATTENDANCES" | "MALARIA_CASES_CONFIRMED" | "LAB_TESTS_COMPLETED";
export type SyncConflictStatus = "PENDING" | "RESOLVED";
export type ServiceRequestStatus = "DRAFT" | "ACTIVE" | "COMPLETED";
export type ObservationStatus = "PRELIMINARY" | "FINAL" | "CORRECTED";

export interface LoginResponse {
  token: string;
  role: Role;
  clinicId: string | null;
}

export interface PatientResponse {
  id: string;
  fhirId: string | null;
  givenName: string;
  familyName: string;
  birthDate: string;
  gender: Gender;
  nationalId: string | null;
  phone: string | null;
  clinicId: string;
  createdAt: string;
  mergedIntoId: string | null;
  version: number;
}

export interface EncounterResponse {
  id: string;
  fhirId: string | null;
  patientId: string;
  clinicId: string;
  status: EncounterStatus;
  encounterClass: EncounterClass;
  startedAt: string;
  endedAt: string | null;
  reasonText: string | null;
}

export interface ConditionResponse {
  id: string;
  fhirId: string | null;
  encounterId: string;
  patientId: string;
  icdCode: string;
  icdDisplay: string;
  recordedAt: string;
}

export interface CodeResponse {
  code: string;
  display: string;
}

export interface ServiceRequestResponse {
  id: string;
  fhirId: string | null;
  encounterId: string;
  patientId: string;
  loincCode: string;
  loincDisplay: string;
  status: ServiceRequestStatus;
  orderedAt: string;
}

export interface ObservationResponse {
  id: string;
  fhirId: string | null;
  serviceRequestId: string;
  valueQuantity: number | null;
  valueUnit: string | null;
  valueString: string | null;
  status: ObservationStatus;
  resultedAt: string;
}

export interface LabHistoryEntry {
  order: ServiceRequestResponse;
  results: ObservationResponse[];
}

export interface PatientDetailResponse {
  patient: PatientResponse;
  encounters: EncounterResponse[];
}

export interface PossibleMatch {
  patientId: string;
  score: number;
}

export interface PatientRegistrationResponse {
  patient: PatientResponse;
  matchStatus: "CREATED" | "AUTO_MATCHED" | "POSSIBLE_MATCH";
  possibleMatches: PossibleMatch[];
}

export interface PatientSummary {
  id: string;
  givenName: string;
  familyName: string;
  birthDate: string;
  phone: string | null;
  nationalId: string | null;
  clinicId: string;
}

export interface MatchCandidateResponse {
  id: string;
  patientAId: string;
  patientBId: string;
  patientA: PatientSummary | null;
  patientB: PatientSummary | null;
  score: number;
  scoreBreakdown: string;
  status: MatchCandidateStatus;
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface ConsentResponse {
  id: string;
  patientId: string;
  clinicId: string;
  grantedBy: string;
  grantedAt: string;
  revokedAt: string | null;
}

export interface MonthlyReportResponse {
  id: string;
  clinicId: string;
  period: string;
  status: ReportStatus;
  generatedAt: string;
  submittedAt: string | null;
  submissionError: string | null;
  values: Partial<Record<ReportIndicator, number>>;
}

export interface SyncConflictResponse {
  id: string;
  patientId: string;
  patient: PatientSummary | null;
  idempotencyKey: string;
  expectedVersion: number;
  serverCurrentVersion: number;
  requestedPhone: string | null;
  requestedNationalId: string | null;
  clientRecordedAt: string;
  status: SyncConflictStatus;
  resolvedBy: string | null;
  resolvedAt: string | null;
  accepted: boolean | null;
}

export interface ClinicResponse {
  id: string;
  name: string;
}

export interface UserResponse {
  id: string;
  username: string;
  role: Role;
  clinicId: string | null;
  active: boolean;
}

export interface AuditLogResponse {
  id: string;
  occurredAt: string;
  username: string;
  role: Role;
  action: string;
  patientId: string | null;
  details: string | null;
}

export interface ApiErrorBody {
  message: string;
}
