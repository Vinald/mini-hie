import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Stack,
  Button,
  InlineNotification,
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
import { ApiError, confirmMatch, listMatchCandidates, rejectMatch } from "../api/client";
import type { MatchCandidateResponse } from "../api/types";

const headers = [
  { key: "patientA", header: "Patient A" },
  { key: "patientB", header: "Patient B" },
  { key: "score", header: "Score" },
  { key: "scoreBreakdown", header: "Breakdown" },
];

// Stage 2's review queue - the screen docs/DESIGN.md calls out as the most
// interesting one to build, since it's a real decision a human makes
// (confirm or reject a suspected duplicate), not just a CRUD form.
export function MatchQueuePage() {
  const { session } = useAuth();
  const navigate = useNavigate();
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
      await fn(session.token, candidateId, session.username);
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    } finally {
      setBusyId(null);
    }
  }

  const rows = candidates.map((c) => ({
    id: c.id,
    patientA: c.patientAId.slice(0, 8),
    patientB: c.patientBId.slice(0, 8),
    score: c.score.toFixed(2),
    scoreBreakdown: c.scoreBreakdown,
  }));

  return (
    <Stack gap={6}>
      <h2>Possible-match review queue</h2>
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      {candidates.length === 0 ? (
        <p>Nothing pending.</p>
      ) : (
        <DataTable rows={rows} headers={headers}>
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
                    <TableHeader />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {rows.map((row) => {
                    const candidate = candidates.find((c) => c.id === row.id)!;
                    return (
                      <TableRow {...getRowProps({ row })} key={row.id}>
                        <TableCell>
                          <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${candidate.patientAId}`)}>
                            {row.cells[0].value}
                          </Button>
                        </TableCell>
                        <TableCell>
                          <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${candidate.patientBId}`)}>
                            {row.cells[1].value}
                          </Button>
                        </TableCell>
                        <TableCell>{row.cells[2].value}</TableCell>
                        <TableCell style={{ color: "var(--cds-text-secondary)" }}>{row.cells[3].value}</TableCell>
                        <TableCell>
                          <Stack gap={3} orientation="horizontal">
                            <Button size="sm" disabled={busyId === candidate.id} onClick={() => decide(candidate.id, "confirm")}>
                              Confirm match
                            </Button>
                            <Button
                              size="sm"
                              kind="danger--tertiary"
                              disabled={busyId === candidate.id}
                              onClick={() => decide(candidate.id, "reject")}
                            >
                              Reject
                            </Button>
                          </Stack>
                        </TableCell>
                      </TableRow>
                    );
                  })}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </DataTable>
      )}
    </Stack>
  );
}
