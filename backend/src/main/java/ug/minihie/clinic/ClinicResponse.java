package ug.minihie.clinic;

import java.util.UUID;

public record ClinicResponse(UUID id, String name) {

    public static ClinicResponse from(Clinic clinic) {
        return new ClinicResponse(clinic.getId(), clinic.getName());
    }
}
