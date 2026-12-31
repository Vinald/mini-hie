import type {
  AuditLogResponse,
  ClinicResponse,
  CodeResponse,
  ConditionResponse,
  ConsentResponse,
  EncounterClass,
  EncounterResponse,
  EncounterStatus,
  LabHistoryEntry,
  LoginResponse,
  MatchCandidateResponse,
  MatchCandidateStatus,
  MonthlyReportResponse,
  ObservationResponse,
  ObservationStatus,
  PatientDetailResponse,
  PatientRegistrationResponse,
  PatientResponse,
  Role,
  ServiceRequestResponse,
  SyncConflictResponse,
  SyncConflictStatus,
  UserResponse,
} from "./types";

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

// One shared request helper rather than a generated client - see types.ts.
// Attaches the bearer token when present, and always throws ApiError with
// the backend's own {"message": "..."} body (see GlobalExceptionHandler on
// the backend) so callers can show the real reason, not a generic failure.
async function request<T>(path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(options.headers as Record<string, string> | undefined),
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${BASE_URL}${path}`, { ...options, headers });

  if (!response.ok) {
    let message = `request failed with status ${response.status}`;
    try {
      const body = await response.json();
      if (body?.message) message = body.message;
    } catch {
      // body wasn't JSON - keep the generic message
    }
    throw new ApiError(response.status, message);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

export function login(username: string, password: string): Promise<LoginResponse> {
  return request<LoginResponse>("/auth/login", {
    method: "POST",
    body: JSON.stringify({ username, password }),
  });
}

export interface PatientRegistrationInput {
  givenName: string;
  familyName: string;
  birthDate: string;
  gender: string;
  nationalId?: string;
  phone?: string;
  clinicId: string;
}

export function registerPatient(token: string, input: PatientRegistrationInput): Promise<PatientRegistrationResponse> {
  return request<PatientRegistrationResponse>("/patients", { method: "POST", body: JSON.stringify(input) }, token);
}

export function getPatient(token: string, patientId: string): Promise<PatientDetailResponse> {
  return request<PatientDetailResponse>(`/patients/${patientId}`, {}, token);
}

export function listPatientsByClinic(token: string, clinicId: string): Promise<PatientResponse[]> {
  return request<PatientResponse[]>(`/patients?clinicId=${clinicId}`, {}, token);
}

export function getConditions(token: string, patientId: string): Promise<ConditionResponse[]> {
  return request<ConditionResponse[]>(`/patients/${patientId}/conditions`, {}, token);
}

export interface EncounterInput {
  clinicId: string;
  status: EncounterStatus;
  encounterClass: EncounterClass;
  startedAt: string;
  endedAt?: string;
  reasonText?: string;
}

export function createEncounter(token: string, patientId: string, input: EncounterInput): Promise<EncounterResponse> {
  return request<EncounterResponse>(`/patients/${patientId}/encounters`, { method: "POST", body: JSON.stringify(input) }, token);
}

export function searchIcdCodes(token: string, query: string): Promise<CodeResponse[]> {
  return request<CodeResponse[]>(`/codes/icd?q=${encodeURIComponent(query)}`, {}, token);
}

export function searchLoincCodes(token: string, query: string): Promise<CodeResponse[]> {
  return request<CodeResponse[]>(`/codes/loinc?q=${encodeURIComponent(query)}`, {}, token);
}

export function createCondition(token: string, encounterId: string, icdCode: string): Promise<ConditionResponse> {
  return request<ConditionResponse>(`/encounters/${encounterId}/conditions`, { method: "POST", body: JSON.stringify({ icdCode }) }, token);
}

export function createServiceRequest(token: string, encounterId: string, loincCode: string): Promise<ServiceRequestResponse> {
  return request<ServiceRequestResponse>(
    `/encounters/${encounterId}/service-requests`,
    { method: "POST", body: JSON.stringify({ loincCode }) },
    token,
  );
}

// Exactly one of valueQuantity or valueString - the backend rejects both or neither.
export interface ObservationInput {
  valueQuantity?: number;
  valueUnit?: string;
  valueString?: string;
  status: ObservationStatus;
}

export function createObservation(token: string, serviceRequestId: string, input: ObservationInput): Promise<ObservationResponse> {
  return request<ObservationResponse>(
    `/service-requests/${serviceRequestId}/observations`,
    { method: "POST", body: JSON.stringify(input) },
    token,
  );
}

export function getLabHistory(token: string, patientId: string): Promise<LabHistoryEntry[]> {
  return request<LabHistoryEntry[]>(`/patients/${patientId}/service-requests`, {}, token);
}

export function listMatchCandidates(token: string, status: MatchCandidateStatus = "PENDING"): Promise<MatchCandidateResponse[]> {
  return request<MatchCandidateResponse[]>(`/match-candidates?status=${status.toLowerCase()}`, {}, token);
}

// The backend records the logged-in account as the reviewer.
export function confirmMatch(token: string, candidateId: string): Promise<MatchCandidateResponse> {
  return request<MatchCandidateResponse>(`/match-candidates/${candidateId}/confirm`, { method: "POST" }, token);
}

// The backend records the logged-in account as the reviewer.
export function rejectMatch(token: string, candidateId: string): Promise<MatchCandidateResponse> {
  return request<MatchCandidateResponse>(`/match-candidates/${candidateId}/reject`, { method: "POST" }, token);
}

export function grantConsent(token: string, patientId: string, clinicId: string): Promise<ConsentResponse> {
  return request<ConsentResponse>(`/patients/${patientId}/consents`, { method: "POST", body: JSON.stringify({ clinicId }) }, token);
}

export function listConsents(token: string, patientId: string): Promise<ConsentResponse[]> {
  return request<ConsentResponse[]>(`/patients/${patientId}/consents`, {}, token);
}

export function revokeConsent(token: string, consentId: string): Promise<ConsentResponse> {
  return request<ConsentResponse>(`/consents/${consentId}/revoke`, { method: "POST" }, token);
}

// expectedVersion is the patient version the form was loaded with; the
// backend rejects the edit with 409 if someone changed the patient since.
export interface PatientContactInput {
  phone: string | null;
  nationalId: string | null;
  expectedVersion: number;
}

export function updatePatientContact(token: string, patientId: string, input: PatientContactInput): Promise<PatientResponse> {
  return request<PatientResponse>(`/patients/${patientId}`, { method: "PATCH", body: JSON.stringify(input) }, token);
}

export function generateReport(token: string, clinicId: string, period: string): Promise<MonthlyReportResponse> {
  return request<MonthlyReportResponse>(`/clinics/${clinicId}/reports?period=${period}`, { method: "POST" }, token);
}

export function getReportByClinicAndPeriod(token: string, clinicId: string, period: string): Promise<MonthlyReportResponse> {
  return request<MonthlyReportResponse>(`/clinics/${clinicId}/reports?period=${period}`, {}, token);
}

export function submitReport(token: string, reportId: string): Promise<MonthlyReportResponse> {
  return request<MonthlyReportResponse>(`/reports/${reportId}/submit`, { method: "POST" }, token);
}

export function listSyncConflicts(token: string, status: SyncConflictStatus = "PENDING"): Promise<SyncConflictResponse[]> {
  return request<SyncConflictResponse[]>(`/sync/conflicts?status=${status.toLowerCase()}`, {}, token);
}

export function resolveSyncConflict(token: string, conflictId: string, acceptClient: boolean): Promise<SyncConflictResponse> {
  return request<SyncConflictResponse>(
    `/sync/conflicts/${conflictId}/resolve`,
    { method: "POST", body: JSON.stringify({ acceptClient }) },
    token,
  );
}

export function listClinics(token: string): Promise<ClinicResponse[]> {
  return request<ClinicResponse[]>("/clinics", {}, token);
}

export interface CreateUserInput {
  username: string;
  password: string;
  role: Role;
  clinicId?: string;
}

export function listUsers(token: string): Promise<UserResponse[]> {
  return request<UserResponse[]>("/users", {}, token);
}

export function createUser(token: string, input: CreateUserInput): Promise<UserResponse> {
  return request<UserResponse>("/users", { method: "POST", body: JSON.stringify(input) }, token);
}

export function setUserActive(token: string, userId: string, active: boolean): Promise<UserResponse> {
  return request<UserResponse>(`/users/${userId}/${active ? "activate" : "deactivate"}`, { method: "POST" }, token);
}

export function listAuditLogs(token: string, patientId?: string): Promise<AuditLogResponse[]> {
  return request<AuditLogResponse[]>(patientId ? `/audit-logs?patientId=${patientId}` : "/audit-logs", {}, token);
}
