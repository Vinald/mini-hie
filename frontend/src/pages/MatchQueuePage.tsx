import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Stack, Tile, Tag, Button, InlineNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, confirmMatch, listMatchCandidates, rejectMatch } from "../api/client";
import { useClinics } from "../api/useClinics";
import type { MatchCandidateResponse, PatientSummary } from "../api/types";

// "familyName=0.97,givenName=1.00,..." -> { familyName: 0.97, ... }, as
// written by the backend's PatientSimilarityScorer.
function parseBreakdown(breakdown: string): Record<string, number> {
  return Object.fromEntries(
    breakdown
      .split(",")
      .map((part) => part.split("="))
      .filter((pair) => pair.length === 2)
      .map(([field, value]) => [field, Number(value)]),
  );
}

function scoreTagType(score: number) {
  if (score >= 0.9) return "green";
  if (score >= 0.6) return "warm-gray";
  return "red";
}

const rowsToCompare: { label: string; field?: string; value: (p: PatientSummary) => string }[] = [
  { label: "Family name", field: "familyName", value: (p) => p.familyName },
  { label: "Given name", field: "givenName", value: (p) => p.givenName },
  { label: "Birth date", field: "birthDate", value: (p) => p.birthDate },
  { label: "Phone", field: "phone", value: (p) => p.phone ?? "-" },
  { label: "National ID", value: (p) => p.nationalId ?? "-" },
];

// Stage 2's review queue: the matcher wasn't sure, so a person decides.
// Each candidate shows both records side by side with the per-field
// similarity the score was built from (see docs/DESIGN.md Stage 2).
// Confirming merges the newer record into the older one.
export function MatchQueuePage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const { clinicName } = useClinics();
  const [candidates, setCandidates] = useState<MatchCandidateResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!session) return;
    listMatchCandidates(session.token, "PENDING")
      .then(setCandidates)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load match queue"));
  }, [session]);

  useEffect(load, [load]);

  async function decide(candidateId: string, action: "confirm" | "reject") {
    if (!session) return;
    setBusyId(candidateId);
    try {
      const fn = action === "confirm" ? confirmMatch : rejectMatch;
      await fn(session.token, candidateId);
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    } finally {
      setBusyId(null);
    }
  }

  return (
    <Stack gap={6}>
      <h2>Possible-match review</h2>
      <p className="mini-hie-muted">
        Registrations that scored between the possible-match and auto-match thresholds. Confirming merges the newer
        record into the older one; rejecting keeps them as two patients.
      </p>
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      {candidates.length === 0 && <p>Nothing pending.</p>}
      {candidates.map((candidate) => {
        const { patientA, patientB } = candidate;
        const scores = parseBreakdown(candidate.scoreBreakdown);
        return (
          <Tile key={candidate.id} className="mini-hie-match">
            <div className="mini-hie-encounter-header">
              <strong>Similarity {candidate.score.toFixed(2)}</strong>
              <Tag type={scoreTagType(candidate.score)} size="sm">
                possible match
              </Tag>
              <span className="mini-hie-muted">queued {new Date(candidate.createdAt).toLocaleString()}</span>
            </div>
            {patientA && patientB ? (
              <table className="mini-hie-compare">
                <thead>
                  <tr>
                    <th />
                    <th>
                      <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${patientA.id}`)}>
                        {patientA.givenName} {patientA.familyName}
                      </Button>
                      <div className="mini-hie-muted">{clinicName(patientA.clinicId)}</div>
                    </th>
                    <th>
                      <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${patientB.id}`)}>
                        {patientB.givenName} {patientB.familyName}
                      </Button>
                      <div className="mini-hie-muted">{clinicName(patientB.clinicId)}</div>
                    </th>
                    <th>Field score</th>
                  </tr>
                </thead>
                <tbody>
                  {rowsToCompare.map((row) => (
                    <tr key={row.label}>
                      <td className="mini-hie-muted">{row.label}</td>
                      <td>{row.value(patientA)}</td>
                      <td>{row.value(patientB)}</td>
                      <td>
                        {row.field && scores[row.field] !== undefined && (
                          <Tag type={scoreTagType(scores[row.field])} size="sm">
                            {scores[row.field].toFixed(2)}
                          </Tag>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <p className="mini-hie-muted">{candidate.scoreBreakdown}</p>
            )}
            <Stack gap={3} orientation="horizontal">
              <Button size="sm" disabled={busyId === candidate.id} onClick={() => decide(candidate.id, "confirm")}>
                Confirm match and merge
              </Button>
              <Button size="sm" kind="danger--tertiary" disabled={busyId === candidate.id} onClick={() => decide(candidate.id, "reject")}>
                Not the same person
              </Button>
            </Stack>
          </Tile>
        );
      })}
    </Stack>
  );
}
