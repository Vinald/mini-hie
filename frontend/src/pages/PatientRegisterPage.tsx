import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { Stack, TextInput, Select, SelectItem, Button, InlineNotification, ActionableNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, registerPatient } from "../api/client";
import type { PatientRegistrationResponse } from "../api/types";

export function PatientRegisterPage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [givenName, setGivenName] = useState("");
  const [familyName, setFamilyName] = useState("");
  const [birthDate, setBirthDate] = useState("");
  const [gender, setGender] = useState("FEMALE");
  const [nationalId, setNationalId] = useState("");
  const [phone, setPhone] = useState("");
  const [result, setResult] = useState<PatientRegistrationResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!session?.clinicId) {
      setError("your account has no clinic - only a clinician can register a patient");
      return;
    }
    setSubmitting(true);
    setError(null);
    setResult(null);
    try {
      const response = await registerPatient(session.token, {
        givenName,
        familyName,
        birthDate,
        gender,
        nationalId: nationalId || undefined,
        phone: phone || undefined,
        clinicId: session.clinicId,
      });
      setResult(response);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "registration failed");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={6}>
      <h2>Register patient</h2>
      <form onSubmit={handleSubmit} style={{ maxWidth: "28rem" }}>
        <Stack gap={5}>
          <TextInput id="givenName" labelText="Given name" value={givenName} onChange={(e) => setGivenName(e.target.value)} required />
          <TextInput id="familyName" labelText="Family name" value={familyName} onChange={(e) => setFamilyName(e.target.value)} required />
          <TextInput
            id="birthDate"
            type="date"
            labelText="Birth date"
            value={birthDate}
            onChange={(e) => setBirthDate(e.target.value)}
            required
          />
          <Select id="gender" labelText="Gender" value={gender} onChange={(e) => setGender(e.target.value)}>
            <SelectItem value="FEMALE" text="Female" />
            <SelectItem value="MALE" text="Male" />
            <SelectItem value="OTHER" text="Other" />
            <SelectItem value="UNKNOWN" text="Unknown" />
          </Select>
          <TextInput id="nationalId" labelText="National id (optional)" value={nationalId} onChange={(e) => setNationalId(e.target.value)} />
          <TextInput id="phone" labelText="Phone (optional)" value={phone} onChange={(e) => setPhone(e.target.value)} />
          {error && <InlineNotification kind="error" title="Registration failed" subtitle={error} lowContrast hideCloseButton />}
          <Button type="submit" disabled={submitting}>
            {submitting ? "Registering..." : "Register"}
          </Button>
        </Stack>
      </form>

      {result && <RegistrationResult result={result} onView={(id) => navigate(`/patients/${id}`)} />}
    </Stack>
  );
}

// The three outcomes PatientMatcher can produce (see docs/DESIGN.md Stage 2)
// are shown distinctly rather than just "success", since the outcome
// itself is the interesting part of this screen.
function RegistrationResult({ result, onView }: { result: PatientRegistrationResponse; onView: (id: string) => void }) {
  if (result.matchStatus === "AUTO_MATCHED") {
    return (
      <ActionableNotification
        kind="info"
        title="Auto-matched"
        subtitle="This matched an existing patient record exactly - no new record was created."
        lowContrast
        hideCloseButton
        actionButtonLabel="View patient"
        onActionButtonClick={() => onView(result.patient.id)}
      />
    );
  }
  if (result.matchStatus === "POSSIBLE_MATCH") {
    return (
      <ActionableNotification
        kind="warning"
        title="Registered, but flagged as a possible duplicate"
        subtitle={`Queued for records office review against ${result.possibleMatches.length} candidate(s).`}
        lowContrast
        hideCloseButton
        actionButtonLabel="View patient"
        onActionButtonClick={() => onView(result.patient.id)}
      />
    );
  }
  return (
    <ActionableNotification
      kind="success"
      title="Registered"
      subtitle=""
      lowContrast
      hideCloseButton
      actionButtonLabel="View patient"
      onActionButtonClick={() => onView(result.patient.id)}
    />
  );
}
