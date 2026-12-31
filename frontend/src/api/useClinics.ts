import { useEffect, useState } from "react";
import { useAuth } from "../auth/AuthContext";
import { listClinics } from "./client";
import type { ClinicResponse } from "./types";

// Clinics are seeded reference data, so every screen that needs a clinic
// picker or a readable clinic name loads the list once through this hook
// instead of showing raw UUIDs.
export function useClinics() {
  const { session } = useAuth();
  const [clinics, setClinics] = useState<ClinicResponse[]>([]);

  useEffect(() => {
    if (!session) return;
    listClinics(session.token)
      .then(setClinics)
      .catch(() => setClinics([]));
  }, [session]);

  function clinicName(clinicId: string | null | undefined): string {
    if (!clinicId) return "-";
    return clinics.find((c) => c.id === clinicId)?.name ?? clinicId.slice(0, 8);
  }

  return { clinics, clinicName };
}
