package ug.minihie.sync;

// The two kinds of operation an offline clinic can queue - see
// docs/DESIGN.md Stage 6. CREATE_ENCOUNTER is a pure create (no conflict is
// possible, only the "don't double-apply on retry" problem);
// UPSERT_PATIENT_CONTACT is the one editable write this project has, and
// the only operation type that can produce a SyncConflict.
public enum SyncOperationType {
    CREATE_ENCOUNTER,
    UPSERT_PATIENT_CONTACT
}
