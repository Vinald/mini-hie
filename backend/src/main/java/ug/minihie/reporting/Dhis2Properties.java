package ug.minihie.reporting;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Bound from the dhis2.* keys in application.yml - all blank by default.
// See docs/DESIGN.md Stage 5's "bring your own DHIS2 instance" decision for
// why there's no baked-in default pointing at a public server.
@ConfigurationProperties(prefix = "dhis2")
public record Dhis2Properties(String baseUrl, String username, String password, DataElements dataElements) {

    public record DataElements(String outpatientAttendances, String malariaCasesConfirmed, String labTestsCompleted) {
    }

    public boolean isConfigured() {
        return baseUrl != null && !baseUrl.isBlank();
    }

    public String dataElementIdFor(ReportIndicator indicator) {
        return switch (indicator) {
            case OUTPATIENT_ATTENDANCES -> dataElements.outpatientAttendances();
            case MALARIA_CASES_CONFIRMED -> dataElements.malariaCasesConfirmed();
            case LAB_TESTS_COMPLETED -> dataElements.labTestsCompleted();
        };
    }
}
