import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import {
  Stack,
  Select,
  SelectItem,
  Button,
  Tag,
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
import { ApiError, listAuditLogs } from "../api/client";
import type { AuditLogResponse } from "../api/types";

const headers = [
  { key: "occurredAt", header: "When" },
  { key: "user", header: "Who" },
  { key: "action", header: "Action" },
  { key: "patient", header: "Patient" },
  { key: "details", header: "Details" },
];

// Denied attempts stand out - they're what an auditor looks for first.
function actionTagType(action: string) {
  if (action === "ACCESS_DENIED") return "red";
  if (action.startsWith("VIEW")) return "gray";
  return "blue";
}

// Stage 4's audit trail - see docs/DESIGN.md. Every patient view, consent
// change, contact edit, denied access and account change, newest first.
// ?patientId=... narrows it to one patient (linked from patient detail).
export function AuditLogPage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const patientId = searchParams.get("patientId") ?? undefined;
  const [entries, setEntries] = useState<AuditLogResponse[]>([]);
  const [action, setAction] = useState("");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!session) return;
    listAuditLogs(session.token, patientId)
      .then(setEntries)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load audit log"));
  }, [session, patientId]);

  const actions = [...new Set(entries.map((e) => e.action))].sort();
  const visible = action ? entries.filter((e) => e.action === action) : entries;
  const rows = visible.map((e) => ({
    id: e.id,
    occurredAt: new Date(e.occurredAt).toLocaleString(),
    user: `${e.username} (${e.role.toLowerCase().replace("_", " ")})`,
    action: e.action,
    patient: e.patientId ? e.patientId.slice(0, 8) : "-",
    details: e.details ?? "-",
  }));

  return (
    <Stack gap={6}>
      <h2>Audit log</h2>
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      <div className="mini-hie-inline-form">
        <Select id="auditAction" labelText="Action" value={action} onChange={(e) => setAction(e.target.value)}>
          <SelectItem value="" text="All actions" />
          {actions.map((a) => (
            <SelectItem key={a} value={a} text={a} />
          ))}
        </Select>
        {patientId && (
          <Button kind="ghost" size="md" onClick={() => setSearchParams({})}>
            Clear patient filter
          </Button>
        )}
      </div>
      {patientId && <p className="mini-hie-muted">Showing entries for patient {patientId.slice(0, 8)} only.</p>}

      <DataTable rows={rows} headers={headers}>
        {({ rows, headers, getHeaderProps, getRowProps, getTableProps }) => (
          <TableContainer>
            <Table {...getTableProps()} size="sm">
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
                {rows.map((row) => {
                  const entry = visible.find((e) => e.id === row.id)!;
                  return (
                    <TableRow {...getRowProps({ row })} key={row.id}>
                      {row.cells.map((cell) => (
                        <TableCell key={cell.id}>
                          {cell.info.header === "action" ? (
                            <Tag type={actionTagType(entry.action)} size="sm">
                              {cell.value}
                            </Tag>
                          ) : cell.info.header === "patient" && entry.patientId ? (
                            <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${entry.patientId}`)}>
                              {cell.value}
                            </Button>
                          ) : (
                            cell.value
                          )}
                        </TableCell>
                      ))}
                    </TableRow>
                  );
                })}
                {rows.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5}>No entries.</TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </DataTable>
    </Stack>
  );
}
