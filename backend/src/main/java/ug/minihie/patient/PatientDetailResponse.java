package ug.minihie.patient;

import ug.minihie.encounter.EncounterResponse;

import java.util.List;

// Shape returned by GET /patients/{id} - the patient plus their full visit
// history, since "find the patient and see their history" (see
// docs/DESIGN.md's "the idea") is the actual point of this endpoint, not
// just the patient's own fields.
public record PatientDetailResponse(
        PatientResponse patient,
        List<EncounterResponse> encounters
) {
}
