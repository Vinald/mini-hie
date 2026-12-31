import type { ReactNode } from "react";
import { Navigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import type { Role } from "../api/types";

// allowedRoles omitted means "any authenticated user" - most screens
// (patient detail, patient list) are open to every role, with the
// backend itself enforcing the finer-grained clinic/consent rules (see
// docs/DESIGN.md Stage 4). Only screens that are entirely role-restricted
// on the backend (match review, Stage 5/6 admin screens) pass this.
export function ProtectedRoute({ children, allowedRoles }: { children: ReactNode; allowedRoles?: Role[] }) {
  const { session } = useAuth();

  if (!session) {
    return <Navigate to="/login" replace />;
  }
  if (allowedRoles && !allowedRoles.includes(session.role)) {
    return <Navigate to="/patients" replace />;
  }

  return <>{children}</>;
}
