import { useState, type FormEvent } from "react";
import { Stack, TextInput, Button, InlineNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, updatePatientContact } from "../api/client";
import type { PatientResponse } from "../api/types";

// Stage 6's one editable field set (phone, national ID). Sends the
// version this page loaded, so an edit made elsewhere in the meantime is
// rejected with a conflict instead of silently overwritten.
export function ContactEditForm({
  patient,
  onSaved,
  onCancel,
}: {
  patient: PatientResponse;
  onSaved: () => void;
  onCancel: () => void;
}) {
  const { session } = useAuth();
  const [phone, setPhone] = useState(patient.phone ?? "");
  const [nationalId, setNationalId] = useState(patient.nationalId ?? "");
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!session) return;
    setError(null);
    try {
      await updatePatientContact(session.token, patient.id, {
        phone: phone || null,
        nationalId: nationalId || null,
        expectedVersion: patient.version,
      });
      onSaved();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to save contact details");
    }
  }

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: "28rem" }}>
      <Stack gap={5}>
        <TextInput id="contactPhone" labelText="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} />
        <TextInput id="contactNationalId" labelText="National ID" value={nationalId} onChange={(e) => setNationalId(e.target.value)} />
        {error && <InlineNotification kind="error" title="Couldn't save" subtitle={error} lowContrast hideCloseButton />}
        <Stack gap={3} orientation="horizontal">
          <Button type="submit" size="sm">
            Save
          </Button>
          <Button kind="ghost" size="sm" onClick={onCancel}>
            Cancel
          </Button>
        </Stack>
      </Stack>
    </form>
  );
}
