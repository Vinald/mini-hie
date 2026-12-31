import { useState, type FormEvent } from "react";
import { Stack, TextInput, Select, SelectItem, Button, InlineNotification, Tag, StructuredListWrapper, StructuredListHead, StructuredListRow, StructuredListCell, StructuredListBody } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, generateReport, submitReport } from "../api/client";
import { useClinics } from "../api/useClinics";
import type { MonthlyReportResponse, ReportIndicator } from "../api/types";

const INDICATOR_LABELS: Record<ReportIndicator, string> = {
  OUTPATIENT_ATTENDANCES: "Outpatient attendances",
  MALARIA_CASES_CONFIRMED: "Malaria cases confirmed",
  LAB_TESTS_COMPLETED: "Lab tests completed",
};

const STATUS_TAG_TYPE: Record<MonthlyReportResponse["status"], "gray" | "green" | "red"> = {
  DRAFT: "gray",
  SUBMITTED: "green",
  FAILED: "red",
};

// Stage 5's monthly reporting screen - see docs/DESIGN.md. Generating (which
// only reads this project's own data) and submitting (which calls out to a
// configured DHIS2 instance) are two separate actions, matching the
// backend's own two-step design.
export function ReportsPage() {
  const { session } = useAuth();
  const { clinics, clinicName } = useClinics();
  const [clinicId, setClinicId] = useState(session?.clinicId ?? "");
  // Defaults to the current month, the report a records officer most often runs.
  const [period, setPeriod] = useState(() => new Date().toISOString().slice(0, 7));
  const [report, setReport] = useState<MonthlyReportResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function handleGenerate(event: FormEvent) {
    event.preventDefault();
    if (!session) return;
    setBusy(true);
    setError(null);
    try {
      setReport(await generateReport(session.token, clinicId, period));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to generate report");
      setReport(null);
    } finally {
      setBusy(false);
    }
  }

  async function handleSubmit() {
    if (!session || !report) return;
    setBusy(true);
    setError(null);
    try {
      setReport(await submitReport(session.token, report.id));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to submit report");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={6}>
      <h2>Monthly reports</h2>
      <form onSubmit={handleGenerate} style={{ maxWidth: "40rem" }}>
        <Stack gap={4} orientation="horizontal" style={{ alignItems: "flex-end" }}>
          <Select id="reportClinicId" labelText="Clinic" value={clinicId} onChange={(e) => setClinicId(e.target.value)}>
            <SelectItem value="" text="Choose a clinic" />
            {clinics.map((c) => (
              <SelectItem key={c.id} value={c.id} text={c.name} />
            ))}
          </Select>
          <TextInput
            id="period"
            labelText="Period (yyyy-MM)"
            placeholder="2026-12"
            value={period}
            onChange={(e) => setPeriod(e.target.value)}
          />
          <Button type="submit" disabled={busy}>
            {busy ? "Working..." : "Generate"}
          </Button>
        </Stack>
      </form>

      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}

      {report && (
        <div>
          <h3 style={{ display: "flex", alignItems: "center", gap: "0.75rem" }}>
            {clinicName(report.clinicId)} · {report.period}
            <Tag type={STATUS_TAG_TYPE[report.status]} size="md">
              {report.status}
            </Tag>
          </h3>

          <StructuredListWrapper>
            <StructuredListHead>
              <StructuredListRow head>
                <StructuredListCell head>Indicator</StructuredListCell>
                <StructuredListCell head>Value</StructuredListCell>
              </StructuredListRow>
            </StructuredListHead>
            <StructuredListBody>
              {(Object.keys(INDICATOR_LABELS) as ReportIndicator[]).map((indicator) => (
                <StructuredListRow key={indicator}>
                  <StructuredListCell>{INDICATOR_LABELS[indicator]}</StructuredListCell>
                  <StructuredListCell>{report.values[indicator] ?? "-"}</StructuredListCell>
                </StructuredListRow>
              ))}
            </StructuredListBody>
          </StructuredListWrapper>

          {report.submissionError && (
            <InlineNotification
              kind="warning"
              title="Last submission failed"
              subtitle={report.submissionError}
              lowContrast
              hideCloseButton
              style={{ marginTop: "1rem" }}
            />
          )}

          <Button style={{ marginTop: "1rem" }} onClick={handleSubmit} disabled={busy}>
            Submit to DHIS2
          </Button>
        </div>
      )}
    </Stack>
  );
}
