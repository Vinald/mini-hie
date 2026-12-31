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
import { ApiError, listSyncConflicts, resolveSyncConflict } from "../api/client";
import type { SyncConflictResponse } from "../api/types";

const headers = [
  { key: "patient", header: "Patient" },
  { key: "expectedVersion", header: "Expected version" },
  { key: "serverCurrentVersion", header: "Server version" },
  { key: "requestedPhone", header: "Requested phone" },
  { key: "clientRecordedAt", header: "Recorded offline at" },
];

// Stage 6's conflict review queue - see docs/DESIGN.md. A conflict here means
// an offline device's edit arrived with a version the patient had already
// moved past; accepting applies it anyway (overwriting the current data),
// rejecting discards it and leaves the patient untouched.
export function SyncConflictsPage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [conflicts, setConflicts] = useState<SyncConflictResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!session) return;
    listSyncConflicts(session.token, "PENDING")
      .then(setConflicts)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load sync conflicts"));
  }, [session]);

  useEffect(load, [load]);

  async function decide(conflictId: string, acceptClient: boolean) {
    if (!session) return;
    setBusyId(conflictId);
    try {
      await resolveSyncConflict(session.token, conflictId, acceptClient);
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    } finally {
      setBusyId(null);
    }
  }

  const rows = conflicts.map((c) => ({
    id: c.id,
    patient: c.patientId.slice(0, 8),
    expectedVersion: c.expectedVersion,
    serverCurrentVersion: c.serverCurrentVersion,
    requestedPhone: c.requestedPhone ?? "-",
    clientRecordedAt: new Date(c.clientRecordedAt).toLocaleString(),
  }));

  return (
    <Stack gap={6}>
      <h2>Sync conflicts</h2>
      <p style={{ color: "var(--cds-text-secondary)" }}>
        Offline contact-info edits whose version had already moved on by the time they synced - see docs/DESIGN.md Stage 6.
      </p>
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      {conflicts.length === 0 ? (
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
                    const conflict = conflicts.find((c) => c.id === row.id)!;
                    return (
                      <TableRow {...getRowProps({ row })} key={row.id}>
                        <TableCell>
                          <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${conflict.patientId}`)}>
                            {row.cells[0].value}
                          </Button>
                        </TableCell>
                        {row.cells.slice(1).map((cell) => (
                          <TableCell key={cell.id}>{cell.value}</TableCell>
                        ))}
                        <TableCell>
                          <Stack gap={3} orientation="horizontal">
                            <Button size="sm" disabled={busyId === conflict.id} onClick={() => decide(conflict.id, true)}>
                              Accept offline edit
                            </Button>
                            <Button
                              size="sm"
                              kind="danger--tertiary"
                              disabled={busyId === conflict.id}
                              onClick={() => decide(conflict.id, false)}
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
