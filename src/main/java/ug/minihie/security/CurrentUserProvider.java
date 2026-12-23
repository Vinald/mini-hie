package ug.minihie.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

// Reads the authenticated caller out of Spring Security's context, so
// services ask one small component instead of each reaching into
// SecurityContextHolder directly - keeps that detail mockable in tests
// and in one place if the principal type ever changes.
@Component
public class CurrentUserProvider {

    public AuthenticatedUser current() {
        return (AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    // A clinician may only act "as" their own clinic - register a patient,
    // record a visit, order a lab test - at the clinic their account
    // belongs to. RECORDS_OFFICER/ADMIN never call this (their clinic-
    // restricted endpoints are CLINICIAN-only via @PreAuthorize), so a
    // null clinicId here would always fail the check, which is correct.
    public void requireClinic(UUID clinicId) {
        AuthenticatedUser user = current();
        if (!clinicId.equals(user.clinicId())) {
            throw new AccessDeniedException("account is not registered to clinic " + clinicId);
        }
    }
}
