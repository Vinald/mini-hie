package ug.minihie.fhir;

import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.springframework.stereotype.Component;
import ug.minihie.patient.Gender;

import java.time.ZoneOffset;
import java.util.Date;

// Converts our own Patient entity into a real FHIR Patient resource, so we
// can hand it to the HAPI client. Deliberately one-directional for now -
// our own MySQL row is the source of truth (see Patient.java), so we never
// need to read a FHIR Patient back into our own entity.
@Component
public class PatientFhirMapper {

    public org.hl7.fhir.r4.model.Patient toFhir(ug.minihie.patient.Patient patient) {
        org.hl7.fhir.r4.model.Patient fhirPatient = new org.hl7.fhir.r4.model.Patient();

        fhirPatient.addName()
                .setFamily(patient.getFamilyName())
                .addGiven(patient.getGivenName())
                .setUse(HumanName.NameUse.OFFICIAL);

        fhirPatient.setBirthDate(
                Date.from(patient.getBirthDate().atStartOfDay(ZoneOffset.UTC).toInstant()));

        fhirPatient.setGender(toFhirGender(patient.getGender()));

        // Our own internal id is kept on the FHIR resource as an
        // Identifier, so a FHIR-side consumer can trace a resource back to
        // the row it came from without us needing to expose internal ids
        // any other way.
        fhirPatient.addIdentifier(
                new Identifier()
                        .setSystem("urn:mini-hie:patient-id")
                        .setValue(patient.getId().toString()));

        if (patient.getNationalId() != null) {
            fhirPatient.addIdentifier(
                    new Identifier()
                            .setSystem("urn:mini-hie:national-id")
                            .setValue(patient.getNationalId()));
        }

        if (patient.getPhone() != null) {
            fhirPatient.addTelecom()
                    .setSystem(org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem.PHONE)
                    .setValue(patient.getPhone());
        }

        return fhirPatient;
    }

    private Enumerations.AdministrativeGender toFhirGender(Gender gender) {
        return switch (gender) {
            case MALE -> Enumerations.AdministrativeGender.MALE;
            case FEMALE -> Enumerations.AdministrativeGender.FEMALE;
            case OTHER -> Enumerations.AdministrativeGender.OTHER;
            case UNKNOWN -> Enumerations.AdministrativeGender.UNKNOWN;
        };
    }
}
