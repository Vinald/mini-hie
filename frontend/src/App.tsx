import { Navigate, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./auth/AuthContext";
import { Layout } from "./components/Layout";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { LoginPage } from "./pages/LoginPage";
import { PatientsPage } from "./pages/PatientsPage";
import { PatientRegisterPage } from "./pages/PatientRegisterPage";
import { PatientDetailPage } from "./pages/PatientDetailPage";
import { MatchQueuePage } from "./pages/MatchQueuePage";
import { ReportsPage } from "./pages/ReportsPage";
import { SyncConflictsPage } from "./pages/SyncConflictsPage";
import { UsersPage } from "./pages/UsersPage";
import { AuditLogPage } from "./pages/AuditLogPage";

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route
          element={
            <ProtectedRoute>
              <Layout />
            </ProtectedRoute>
          }
        >
          <Route path="/" element={<Navigate to="/patients" replace />} />
          <Route path="/patients" element={<PatientsPage />} />
          <Route path="/patients/new" element={<PatientRegisterPage />} />
          <Route path="/patients/:patientId" element={<PatientDetailPage />} />
          <Route
            path="/match-queue"
            element={
              <ProtectedRoute allowedRoles={["RECORDS_OFFICER", "ADMIN"]}>
                <MatchQueuePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/reports"
            element={
              <ProtectedRoute allowedRoles={["RECORDS_OFFICER", "ADMIN"]}>
                <ReportsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/sync-conflicts"
            element={
              <ProtectedRoute allowedRoles={["RECORDS_OFFICER", "ADMIN"]}>
                <SyncConflictsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/audit-log"
            element={
              <ProtectedRoute allowedRoles={["RECORDS_OFFICER", "ADMIN"]}>
                <AuditLogPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/users"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <UsersPage />
              </ProtectedRoute>
            }
          />
        </Route>
      </Routes>
    </AuthProvider>
  );
}
