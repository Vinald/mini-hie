package ug.minihie.reporting;

// The three monthly indicators this project reports - deliberately small,
// see docs/DESIGN.md Stage 5 for why three is enough to teach the pattern
// without this stage becoming its own metadata-modeling project.
public enum ReportIndicator {
    OUTPATIENT_ATTENDANCES,
    MALARIA_CASES_CONFIRMED,
    LAB_TESTS_COMPLETED
}
