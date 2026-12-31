import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import {
  Stack,
  TextInput,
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
  Tag,
} from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, listPatientsByClinic } from "../api/client";
import type { PatientResponse } from "../api/types";

const headers = [
  { key: "name", header: "Name" },
  { key: "birthDate", header: "Birth date" },
  { key: "gender", header: "Gender" },
];

// There's no clinic-listing endpoint (clinics are fixture data on the
// backend - see docs/DESIGN.md), so this is a clinic id text field rather
// than a dropdown. Defaults to the signed-in clinician's own clinic,
// since that's the only clinic a CLINICIAN account can list anyway.
export function PatientsPage() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [clinicId, setClinicId] = useState(session?.clinicId ?? "");
  const [patients, setPatients] = useState<PatientResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function handleSearch(event: FormEvent) {
    event.preventDefault();
    if (!session || !clinicId) return;
    setLoading(true);
    setError(null);
    try {
      setPatients(await listPatientsByClinic(session.token, clinicId));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to load patients");
      setPatients(null);
    } finally {
      setLoading(false);
    }
  }

  const rows =
    patients?.map((p) => ({
      id: p.id,
      name: `${p.givenName} ${p.familyName}`,
      birthDate: p.birthDate,
      gender: p.gender,
      merged: Boolean(p.mergedIntoId),
    })) ?? [];

  return (
    <Stack gap={6}>
      <h2>Patients</h2>
      <form onSubmit={handleSearch}>
        <Stack gap={4} orientation="horizontal" style={{ alignItems: "flex-end" }}>
          <TextInput id="clinicId" labelText="Clinic id" value={clinicId} onChange={(e) => setClinicId(e.target.value)} />
          <Button type="submit" disabled={loading}>
            {loading ? "Loading..." : "List patients"}
          </Button>
        </Stack>
      </form>

      {error && <InlineNotification kind="error" title="Couldn't load patients" subtitle={error} lowContrast hideCloseButton />}

      {patients && (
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
                    const patient = patients.find((p) => p.id === row.id)!;
                    return (
                      <TableRow {...getRowProps({ row })} key={row.id}>
                        {row.cells.map((cell) => (
                          <TableCell key={cell.id}>{cell.value}</TableCell>
                        ))}
                        <TableCell>
                          {patient.mergedIntoId && (
                            <Tag type="gray" size="sm" style={{ marginRight: "0.5rem" }}>
                              merged
                            </Tag>
                          )}
                          <Button kind="ghost" size="sm" onClick={() => navigate(`/patients/${patient.id}`)}>
                            View
                          </Button>
                        </TableCell>
                      </TableRow>
                    );
                  })}
                  {rows.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={4}>No patients at this clinic yet.</TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </DataTable>
      )}
    </Stack>
  );
}
