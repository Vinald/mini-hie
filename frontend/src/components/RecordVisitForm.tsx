import { useState, type FormEvent } from "react";
import { Stack, Select, SelectItem, TextInput, Button, InlineNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, createEncounter } from "../api/client";
import type { EncounterClass, EncounterStatus } from "../api/types";

// Current local time in the format a datetime-local input expects.
function nowForInput(): string {
  const now = new Date();
  now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
  return now.toISOString().slice(0, 16);
}

// A visit is always recorded at the signed-in clinician's own clinic,
// even for a patient registered elsewhere - that cross-clinic visit is
// the scenario this whole project models (see EncounterService).
export function RecordVisitForm({ patientId, onRecorded }: { patientId: string; onRecorded: () => void }) {
  const { session } = useAuth();
  const [status, setStatus] = useState<EncounterStatus>("FINISHED");
  const [encounterClass, setEncounterClass] = useState<EncounterClass>("AMBULATORY");
  const [startedAt, setStartedAt] = useState(nowForInput);
  const [reasonText, setReasonText] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!session?.clinicId) return;
    setError(null);
    setSubmitting(true);
    try {
      await createEncounter(session.token, patientId, {
        clinicId: session.clinicId,
        status,
        encounterClass,
        startedAt: new Date(startedAt).toISOString(),
        reasonText: reasonText || undefined,
      });
      setReasonText("");
      onRecorded();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to record visit");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: "40rem" }}>
      <Stack gap={5}>
        <Stack gap={4} orientation="horizontal">
          <Select id="visitClass" labelText="Type" value={encounterClass} onChange={(e) => setEncounterClass(e.target.value as EncounterClass)}>
            <SelectItem value="AMBULATORY" text="Outpatient" />
            <SelectItem value="EMERGENCY" text="Emergency" />
            <SelectItem value="INPATIENT" text="Inpatient" />
          </Select>
          <Select id="visitStatus" labelText="Status" value={status} onChange={(e) => setStatus(e.target.value as EncounterStatus)}>
            <SelectItem value="FINISHED" text="Finished" />
            <SelectItem value="IN_PROGRESS" text="In progress" />
            <SelectItem value="PLANNED" text="Planned" />
          </Select>
          <TextInput
            id="visitStartedAt"
            type="datetime-local"
            labelText="Started"
            value={startedAt}
            onChange={(e) => setStartedAt(e.target.value)}
            required
          />
        </Stack>
        <TextInput id="visitReason" labelText="Reason for visit" value={reasonText} onChange={(e) => setReasonText(e.target.value)} />
        {error && <InlineNotification kind="error" title="Couldn't record visit" subtitle={error} lowContrast hideCloseButton />}
        <div>
          <Button type="submit" disabled={submitting}>
            {submitting ? "Saving..." : "Record visit"}
          </Button>
        </div>
      </Stack>
    </form>
  );
}
