import { useCallback, useEffect, useState, type FormEvent } from "react";
import {
  Stack,
  Select,
  SelectItem,
  Button,
  Tag,
  InlineNotification,
  StructuredListWrapper,
  StructuredListHead,
  StructuredListRow,
  StructuredListCell,
  StructuredListBody,
} from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, grantConsent, listConsents, revokeConsent } from "../api/client";
import { useClinics } from "../api/useClinics";
import type { ConsentResponse, PatientResponse } from "../api/types";

// Stage 4's consent record for one patient - see docs/DESIGN.md. Only the
// patient's own clinic (or a records officer) can grant or revoke, the
// same rule ConsentService enforces. Revoked consents stay listed: they
// are never deleted, for the audit trail.
export function ConsentPanel({ patient }: { patient: PatientResponse }) {
  const { session } = useAuth();
  const { clinics, clinicName } = useClinics();
  const [consents, setConsents] = useState<ConsentResponse[]>([]);
  const [clinicId, setClinicId] = useState("");
  const [error, setError] = useState<string | null>(null);

  const canManage =
    session?.role === "RECORDS_OFFICER" || (session?.role === "CLINICIAN" && session.clinicId === patient.clinicId);

  const load = useCallback(() => {
    if (!session) return;
    listConsents(session.token, patient.id)
      .then(setConsents)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load consents"));
  }, [session, patient.id]);

  useEffect(load, [load]);

  async function run(action: () => Promise<unknown>) {
    setError(null);
    try {
      await action();
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    }
  }

  function handleGrant(event: FormEvent) {
    event.preventDefault();
    if (!session || !clinicId) return;
    run(() => grantConsent(session.token, patient.id, clinicId)).then(() => setClinicId(""));
  }

  const activeClinicIds = new Set(consents.filter((c) => !c.revokedAt).map((c) => c.clinicId));
  const grantable = clinics.filter((c) => c.id !== patient.clinicId && !activeClinicIds.has(c.id));

  return (
    <Stack gap={5}>
      <p className="mini-hie-muted">
        A clinic other than {clinicName(patient.clinicId)} can see this patient's history only while it holds an active
        consent.
      </p>
      {consents.length === 0 ? (
        <p>No consents on file.</p>
      ) : (
        <StructuredListWrapper>
          <StructuredListHead>
            <StructuredListRow head>
              <StructuredListCell head>Clinic</StructuredListCell>
              <StructuredListCell head>Granted</StructuredListCell>
              <StructuredListCell head>Status</StructuredListCell>
              <StructuredListCell head />
            </StructuredListRow>
          </StructuredListHead>
          <StructuredListBody>
            {consents.map((consent) => (
              <StructuredListRow key={consent.id}>
                <StructuredListCell>{clinicName(consent.clinicId)}</StructuredListCell>
                <StructuredListCell>
                  {new Date(consent.grantedAt).toLocaleDateString()} by {consent.grantedBy}
                </StructuredListCell>
                <StructuredListCell>
                  {consent.revokedAt ? (
                    <Tag type="gray" size="sm">
                      revoked {new Date(consent.revokedAt).toLocaleDateString()}
                    </Tag>
                  ) : (
                    <Tag type="green" size="sm">
                      active
                    </Tag>
                  )}
                </StructuredListCell>
                <StructuredListCell>
                  {canManage && !consent.revokedAt && session && (
                    <Button kind="danger--ghost" size="sm" onClick={() => run(() => revokeConsent(session.token, consent.id))}>
                      Revoke
                    </Button>
                  )}
                </StructuredListCell>
              </StructuredListRow>
            ))}
          </StructuredListBody>
        </StructuredListWrapper>
      )}
      {canManage && grantable.length > 0 && (
        <form onSubmit={handleGrant} className="mini-hie-inline-form">
          <Select id="consentClinic" labelText="Share history with" value={clinicId} onChange={(e) => setClinicId(e.target.value)}>
            <SelectItem value="" text="Choose a clinic" />
            {grantable.map((c) => (
              <SelectItem key={c.id} value={c.id} text={c.name} />
            ))}
          </Select>
          <Button type="submit" size="md" disabled={!clinicId}>
            Grant consent
          </Button>
        </form>
      )}
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
    </Stack>
  );
}
