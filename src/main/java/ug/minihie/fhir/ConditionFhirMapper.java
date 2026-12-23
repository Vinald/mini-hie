package ug.minihie.fhir;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;
import ug.minihie.condition.Condition;

import java.util.Date;

// Converts our own Condition entity into a FHIR Condition resource. Same
// one-directional, entity-is-source-of-truth approach as the Stage 1
// mappers (PatientFhirMapper, EncounterFhirMapper).
@Component
public class ConditionFhirMapper {

    // The well-known FHIR system URI for ICD-10 codes - required on every
    // Coding so a FHIR consumer knows which code system "A09" belongs to,
    // since the same short code can mean different things in different
    // systems.
    private static final String ICD_10_SYSTEM = "http://hl7.org/fhir/sid/icd-10";

    public org.hl7.fhir.r4.model.Condition toFhir(Condition condition, String patientFhirId, String encounterFhirId) {
        org.hl7.fhir.r4.model.Condition fhirCondition = new org.hl7.fhir.r4.model.Condition();

        fhirCondition.setSubject(new Reference("Patient/" + patientFhirId));
        if (encounterFhirId != null) {
            fhirCondition.setEncounter(new Reference("Encounter/" + encounterFhirId));
        }

        fhirCondition.setCode(new CodeableConcept()
                .addCoding(new org.hl7.fhir.r4.model.Coding(ICD_10_SYSTEM, condition.getIcdCode(), condition.getIcdDisplay())));

        fhirCondition.setRecordedDate(Date.from(condition.getRecordedAt()));

        return fhirCondition;
    }
}
