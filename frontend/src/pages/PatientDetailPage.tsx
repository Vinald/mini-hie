import { useCallback, useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  Stack,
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
import { ApiError, getConditions, getLabHistory, getPatient } from "../api/client";
import { useClinics } from "../api/useClinics";
import { ConsentPanel } from "../components/ConsentPanel";
import { ContactEditForm } from "../components/ContactEditForm";
import { EncounterCard } from "../components/EncounterCard";
import { RecordVisitForm } from "../components/RecordVisitForm";
import type { ConditionResponse, LabHistoryEntry, PatientDetailResponse } from "../api/types";

export function PatientDetailPage() {
  const { patientId } = useParams<{ patientId: string }>();
  const { session } = useAuth();
  const navigate = useNavigate();
  const [detail, setDetail] = useState<PatientDetailResponse | null>(null);
  const [conditions, setConditions] = useState<ConditionResponse[]>([]);
  const [labs, setLabs] = useState<LabHistoryEntry[]>([]);
  const [error, setError] = useState<string | null>(null);
  const { clinicName } = useClinics();
  const [editingContact, setEditingContact] = useState(false);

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
  const canEditContact = session?.role === "CLINICIAN" && session.clinicId === patient.clinicId && !patient.mergedIntoId;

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
        {session?.role !== "CLINICIAN" && (
          <Button kind="ghost" size="sm" onClick={() => navigate(`/audit-log?patientId=${patient.id}`)}>
            View audit trail
          </Button>
        )}
        {canEditContact &&
          (editingContact ? (
            <ContactEditForm
              patient={patient}
              onSaved={() => {
                setEditingContact(false);
                load();
              }}
              onCancel={() => setEditingContact(false)}
            />
          ) : (
            <Button kind="tertiary" size="sm" onClick={() => setEditingContact(true)}>
              Edit contact details
            </Button>
          ))}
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
        <h3>Consent to share</h3>
        <ConsentPanel patient={patient} />
      </div>
    </Stack>
  );
}
