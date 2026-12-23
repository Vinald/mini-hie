package ug.minihie.fhir;

import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;
import ug.minihie.encounter.EncounterClass;
import ug.minihie.encounter.EncounterStatus;

import java.util.Date;

// Converts our own Encounter entity into a FHIR Encounter resource. Same
// one-directional, entity-is-source-of-truth approach as PatientFhirMapper.
@Component
public class EncounterFhirMapper {

    // patientFhirId is the HAPI-assigned id of the FHIR Patient resource
    // this encounter belongs to - the caller looks that up from our own
    // Patient entity before calling this, since FHIR's Encounter.subject
    // needs a reference to a FHIR resource, not to our internal patient id.
    public org.hl7.fhir.r4.model.Encounter toFhir(ug.minihie.encounter.Encounter encounter, String patientFhirId) {
        org.hl7.fhir.r4.model.Encounter fhirEncounter = new org.hl7.fhir.r4.model.Encounter();

        fhirEncounter.setStatus(toFhirStatus(encounter.getStatus()));
        fhirEncounter.setClass_(toFhirClassCoding(encounter.getEncounterClass()));
        fhirEncounter.setSubject(new Reference("Patient/" + patientFhirId));

        org.hl7.fhir.r4.model.Period period = new org.hl7.fhir.r4.model.Period();
        period.setStart(Date.from(encounter.getStartedAt()));
        if (encounter.getEndedAt() != null) {
            period.setEnd(Date.from(encounter.getEndedAt()));
        }
        fhirEncounter.setPeriod(period);

        if (encounter.getReasonText() != null) {
            fhirEncounter.addReasonCode().setText(encounter.getReasonText());
        }

        return fhirEncounter;
    }

    private org.hl7.fhir.r4.model.Encounter.EncounterStatus toFhirStatus(EncounterStatus status) {
        return switch (status) {
            case PLANNED -> org.hl7.fhir.r4.model.Encounter.EncounterStatus.PLANNED;
            case IN_PROGRESS -> org.hl7.fhir.r4.model.Encounter.EncounterStatus.INPROGRESS;
            case FINISHED -> org.hl7.fhir.r4.model.Encounter.EncounterStatus.FINISHED;
        };
    }

    // FHIR encodes "class" as a single Coding from the v3 ActCode system,
    // not an enum - these three codes are the ones this project uses.
    private Coding toFhirClassCoding(EncounterClass encounterClass) {
        String system = "http://terminology.hl7.org/CodeSystem/v3-ActCode";
        return switch (encounterClass) {
            case AMBULATORY -> new Coding(system, "AMB", "ambulatory");
            case EMERGENCY -> new Coding(system, "EMER", "emergency");
            case INPATIENT -> new Coding(system, "IMP", "inpatient encounter");
        };
    }
}
