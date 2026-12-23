package ug.minihie.consent;

import java.time.Instant;
import java.util.UUID;

public record ConsentResponse(
        UUID id,
        UUID patientId,
        UUID clinicId,
        String grantedBy,
        Instant grantedAt,
        Instant revokedAt
) {
    public static ConsentResponse from(Consent consent) {
        return new ConsentResponse(consent.getId(), consent.getPatientId(), consent.getClinicId(),
                consent.getGrantedBy(), consent.getGrantedAt(), consent.getRevokedAt());
    }
}
