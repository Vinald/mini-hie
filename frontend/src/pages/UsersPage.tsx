import { useCallback, useEffect, useState, type FormEvent } from "react";
import {
  Stack,
  TextInput,
  PasswordInput,
  Select,
  SelectItem,
  Button,
  InlineNotification,
  Tag,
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
import { ApiError, createUser, listUsers, setUserActive } from "../api/client";
import { useClinics } from "../api/useClinics";
import type { Role, UserResponse } from "../api/types";

const headers = [
  { key: "username", header: "Username" },
  { key: "role", header: "Role" },
  { key: "clinic", header: "Clinic" },
  { key: "status", header: "Status" },
];

// The ADMIN role's screen: provision staff accounts and deactivate them.
// Accounts are never deleted, so audit log entries keep pointing at a
// real user (see the backend's User entity).
export function UsersPage() {
  const { session } = useAuth();
  const { clinics, clinicName } = useClinics();
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<Role>("CLINICIAN");
  const [clinicId, setClinicId] = useState("");

  const load = useCallback(() => {
    if (!session) return;
    listUsers(session.token)
      .then(setUsers)
      .catch((e) => setError(e instanceof ApiError ? e.message : "failed to load users"));
  }, [session]);

  useEffect(load, [load]);

  async function handleCreate(event: FormEvent) {
    event.preventDefault();
    if (!session) return;
    setError(null);
    setMessage(null);
    try {
      const created = await createUser(session.token, {
        username,
        password,
        role,
        clinicId: role === "CLINICIAN" ? clinicId : undefined,
      });
      setMessage(`Created ${created.username}.`);
      setUsername("");
      setPassword("");
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to create user");
    }
  }

  async function toggle(user: UserResponse) {
    if (!session) return;
    setBusyId(user.id);
    setError(null);
    try {
      await setUserActive(session.token, user.id, !user.active);
      load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    } finally {
      setBusyId(null);
    }
  }

  const rows = users.map((u) => ({
    id: u.id,
    username: u.username,
    role: u.role,
    clinic: clinicName(u.clinicId),
    status: u.active ? "Active" : "Deactivated",
  }));

  return (
    <Stack gap={7}>
      <h2>User accounts</h2>
      {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      {message && <InlineNotification kind="success" title="Done" subtitle={message} lowContrast hideCloseButton />}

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
                  const user = users.find((u) => u.id === row.id)!;
                  return (
                    <TableRow {...getRowProps({ row })} key={row.id}>
                      {row.cells.map((cell) => (
                        <TableCell key={cell.id}>
                          {cell.info.header === "status" ? (
                            <Tag type={user.active ? "green" : "gray"} size="sm">
                              {cell.value}
                            </Tag>
                          ) : (
                            cell.value
                          )}
                        </TableCell>
                      ))}
                      <TableCell>
                        {user.username !== session?.username && (
                          <Button
                            size="sm"
                            kind={user.active ? "danger--tertiary" : "tertiary"}
                            disabled={busyId === user.id}
                            onClick={() => toggle(user)}
                          >
                            {user.active ? "Deactivate" : "Activate"}
                          </Button>
                        )}
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </DataTable>

      <div>
        <h3>New account</h3>
        <form onSubmit={handleCreate} style={{ maxWidth: "28rem", marginTop: "1rem" }}>
          <Stack gap={5}>
            <TextInput id="username" labelText="Username" value={username} onChange={(e) => setUsername(e.target.value)} required />
            <PasswordInput
              id="password"
              labelText="Password"
              helperText="At least 8 characters"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            <Select id="role" labelText="Role" value={role} onChange={(e) => setRole(e.target.value as Role)}>
              <SelectItem value="CLINICIAN" text="Clinician" />
              <SelectItem value="RECORDS_OFFICER" text="Records officer" />
              <SelectItem value="ADMIN" text="Admin" />
            </Select>
            {role === "CLINICIAN" && (
              <Select id="clinic" labelText="Clinic" value={clinicId} onChange={(e) => setClinicId(e.target.value)} required>
                <SelectItem value="" text="Choose a clinic" />
                {clinics.map((c) => (
                  <SelectItem key={c.id} value={c.id} text={c.name} />
                ))}
              </Select>
            )}
            <Button type="submit">Create account</Button>
          </Stack>
        </form>
      </div>
    </Stack>
  );
}
