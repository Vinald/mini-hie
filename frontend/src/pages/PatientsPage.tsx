import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import {
  Stack,
  Select,
  SelectItem,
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
import { useClinics } from "../api/useClinics";
import type { PatientResponse } from "../api/types";

const headers = [
  { key: "name", header: "Name" },
  { key: "birthDate", header: "Birth date" },
  { key: "gender", header: "Gender" },
];

// Defaults to the signed-in clinician's own clinic, the only clinic a
// CLINICIAN account can list - so a clinician gets no picker at all.
// Records officers and admins can pick any clinic.
export function PatientsPage() {
  const { session } = useAuth();
  const { clinics, clinicName } = useClinics();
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
          {session?.role === "CLINICIAN" ? (
            <p>{clinicName(clinicId)}</p>
          ) : (
            <Select id="clinicId" labelText="Clinic" value={clinicId} onChange={(e) => setClinicId(e.target.value)}>
              <SelectItem value="" text="Choose a clinic" />
              {clinics.map((c) => (
                <SelectItem key={c.id} value={c.id} text={c.name} />
              ))}
            </Select>
          )}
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
