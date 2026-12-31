import { useEffect, useState, type FormEvent } from "react";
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
  DataTable,
  Table,
  TableHead,
  TableRow,
  TableHeader,
  TableBody,
  TableCell,
  TableContainer,
} from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, getConditions, getPatient, grantConsent } from "../api/client";
import type { ConditionResponse, PatientDetailResponse } from "../api/types";

const encounterHeaders = [
  { key: "startedAt", header: "Started" },
  { key: "status", header: "Status" },
  { key: "encounterClass", header: "Class" },
  { key: "reasonText", header: "Reason" },
];

export function PatientDetailPage() {
  const { patientId } = useParams<{ patientId: string }>();
  const { session } = useAuth();
  const [detail, setDetail] = useState<PatientDetailResponse | null>(null);
  const [conditions, setConditions] = useState<ConditionResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [consentClinicId, setConsentClinicId] = useState("");
  const [consentMessage, setConsentMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!session || !patientId) return;
    setError(null);
    getPatient(session.token, patientId)
      .then(setDetail)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load patient"));
    // Conditions share the same consent rule as the patient itself (see
    // PatientAccessGuard) - if the patient fetch above was denied, this
    // will fail the same way, so its own error is swallowed quietly
    // rather than shown twice.
    getConditions(session.token, patientId)
      .then(setConditions)
      .catch(() => undefined);
  }, [session, patientId]);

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
  const encounterRows = encounters.map((e) => ({
    id: e.id,
    startedAt: new Date(e.startedAt).toLocaleString(),
    status: e.status,
    encounterClass: e.encounterClass,
    reasonText: e.reasonText ?? "-",
  }));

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
              <StructuredListCell>{patient.clinicId}</StructuredListCell>
            </StructuredListRow>
          </StructuredListBody>
        </StructuredListWrapper>
      </div>

      <div>
        <h3>Visit history</h3>
        {encounters.length === 0 ? (
          <p>No visits recorded.</p>
        ) : (
          <DataTable rows={encounterRows} headers={encounterHeaders}>
            {({ rows, headers, getHeaderProps, getRowProps, getTableProps }) => (
              <TableContainer>
                <Table {...getTableProps()}>
                  <TableHead>
                    <TableRow>
                      {headers.map((header) => (
                        <TableHeader {...getHeaderProps({ header })} key={header.key}>
                          {header.header}
                        </TableHeader>
                      ))}
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {rows.map((row) => (
                      <TableRow {...getRowProps({ row })} key={row.id}>
                        {row.cells.map((cell) => (
                          <TableCell key={cell.id}>{cell.value}</TableCell>
                        ))}
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            )}
          </DataTable>
        )}
      </div>

      <div>
        <h3>Diagnoses</h3>
        {conditions.length === 0 ? (
          <p>No diagnoses recorded.</p>
        ) : (
          <ul>
            {conditions.map((c) => (
              <li key={c.id}>
                {c.icdCode} - {c.icdDisplay} ({new Date(c.recordedAt).toLocaleDateString()})
              </li>
            ))}
          </ul>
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
