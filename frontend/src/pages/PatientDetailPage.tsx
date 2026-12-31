import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useParams } from "react-router-dom";
import {
  Stack,
  TextInput,
  Button,
  InlineNotification,
  Tag,
  StructuredListWrapper,
  StructuredListHead,
  StructuredListRow,
  StructuredListCell,
  StructuredListBody,
} from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, getConditions, getLabHistory, getPatient, grantConsent } from "../api/client";
import { useClinics } from "../api/useClinics";
import { EncounterCard } from "../components/EncounterCard";
import { RecordVisitForm } from "../components/RecordVisitForm";
import type { ConditionResponse, LabHistoryEntry, PatientDetailResponse } from "../api/types";

export function PatientDetailPage() {
  const { patientId } = useParams<{ patientId: string }>();
  const { session } = useAuth();
  const [detail, setDetail] = useState<PatientDetailResponse | null>(null);
  const [conditions, setConditions] = useState<ConditionResponse[]>([]);
  const [labs, setLabs] = useState<LabHistoryEntry[]>([]);
  const [error, setError] = useState<string | null>(null);
  const { clinicName } = useClinics();
  const [consentClinicId, setConsentClinicId] = useState("");
  const [consentMessage, setConsentMessage] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!session || !patientId) return;
    getPatient(session.token, patientId)
      .then((next) => {
        setDetail(next);
        setError(null);
      })
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load patient"));
    // Diagnoses and labs share the same consent rule as the patient
    // itself (see PatientAccessGuard) - if the patient fetch above was
    // denied, these fail the same way, so their errors are swallowed
    // quietly rather than shown three times.
    getConditions(session.token, patientId)
      .then(setConditions)
      .catch(() => undefined);
    getLabHistory(session.token, patientId)
      .then(setLabs)
      .catch(() => undefined);
  }, [session, patientId]);

  useEffect(load, [load]);

  async function handleGrantConsent(event: FormEvent) {
    event.preventDefault();
    if (!session || !patientId) return;
    setConsentMessage(null);
    try {
      await grantConsent(session.token, patientId, consentClinicId);
      setConsentMessage(`Consent granted for clinic ${consentClinicId}.`);
      setConsentClinicId("");
    } catch (e) {
      setConsentMessage(e instanceof ApiError ? e.message : "failed to grant consent");
    }
  }

  if (error) {
    return <InlineNotification kind="error" title="Can't view this patient" subtitle={error} lowContrast hideCloseButton />;
  }
  if (!detail) {
    return <p>Loading...</p>;
  }

  const { patient, encounters } = detail;
  // Newest visit first, the way a clinician scans a chart.
  const visits = [...encounters].reverse();
  const canRecordVisit = session?.role === "CLINICIAN" && !patient.mergedIntoId;

  return (
    <Stack gap={7}>
      <div>
        <h2>
          {patient.givenName} {patient.familyName}
          {patient.mergedIntoId && (
            <Tag type="gray" size="md" style={{ marginLeft: "0.75rem" }}>
              merged into {patient.mergedIntoId.slice(0, 8)}
            </Tag>
          )}
        </h2>
        <StructuredListWrapper>
          <StructuredListHead>
            <StructuredListRow head>
              <StructuredListCell head>Field</StructuredListCell>
              <StructuredListCell head>Value</StructuredListCell>
            </StructuredListRow>
          </StructuredListHead>
          <StructuredListBody>
            <StructuredListRow>
              <StructuredListCell>Birth date</StructuredListCell>
              <StructuredListCell>{patient.birthDate}</StructuredListCell>
            </StructuredListRow>
            <StructuredListRow>
              <StructuredListCell>Gender</StructuredListCell>
              <StructuredListCell>{patient.gender}</StructuredListCell>
            </StructuredListRow>
            <StructuredListRow>
              <StructuredListCell>Phone</StructuredListCell>
              <StructuredListCell>{patient.phone ?? "-"}</StructuredListCell>
            </StructuredListRow>
            <StructuredListRow>
              <StructuredListCell>National ID</StructuredListCell>
              <StructuredListCell>{patient.nationalId ?? "-"}</StructuredListCell>
            </StructuredListRow>
            <StructuredListRow>
              <StructuredListCell>Home clinic</StructuredListCell>
              <StructuredListCell>{clinicName(patient.clinicId)}</StructuredListCell>
            </StructuredListRow>
          </StructuredListBody>
        </StructuredListWrapper>
      </div>

      {canRecordVisit && (
        <div>
          <h3>Record a visit</h3>
          <p className="mini-hie-muted" style={{ marginBottom: "1rem" }}>
            Recorded at {clinicName(session?.clinicId)}.
          </p>
          <RecordVisitForm patientId={patient.id} onRecorded={load} />
        </div>
      )}

      <div>
        <h3>Visits</h3>
        {visits.length === 0 ? (
          <p>No visits recorded.</p>
        ) : (
          <Stack gap={5}>
            {visits.map((encounter) => (
              <EncounterCard
                key={encounter.id}
                encounter={encounter}
                clinicName={clinicName(encounter.clinicId)}
                conditions={conditions.filter((c) => c.encounterId === encounter.id)}
                labs={labs.filter((l) => l.order.encounterId === encounter.id)}
                onChanged={load}
              />
            ))}
          </Stack>
        )}
      </div>

      <div>
        <h3>Grant consent</h3>
        <p style={{ color: "var(--cds-text-secondary)", marginBottom: "1rem" }}>
          Lets another clinic see this patient's full shared history - see docs/DESIGN.md Stage 4. Only this patient's own
          clinic can grant it.
        </p>
        <form onSubmit={handleGrantConsent} style={{ maxWidth: "28rem" }}>
          <Stack gap={4} orientation="horizontal" style={{ alignItems: "flex-end" }}>
            <TextInput
              id="consentClinicId"
              labelText="Clinic id to grant access to"
              value={consentClinicId}
              onChange={(e) => setConsentClinicId(e.target.value)}
              required
            />
            <Button type="submit">Grant</Button>
          </Stack>
        </form>
        {consentMessage && <p style={{ marginTop: "0.75rem" }}>{consentMessage}</p>}
      </div>
    </Stack>
  );
}
