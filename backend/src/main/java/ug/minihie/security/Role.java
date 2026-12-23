package ug.minihie.security;

// CLINICIAN is tied to exactly one clinic and does the clinical work
// (register patients, record visits/diagnoses/labs) - always subject to
// the clinic-match and consent checks in PatientAccessGuard/
// CurrentUserProvider. RECORDS_OFFICER reviews Stage 2's match queue and
// manages consent/audit visibility, with full cross-clinic access since
// that oversight role is the whole point of having a records office.
// ADMIN manages accounts; it has no clinic of its own.
public enum Role {
    CLINICIAN,
    RECORDS_OFFICER,
    ADMIN
}
