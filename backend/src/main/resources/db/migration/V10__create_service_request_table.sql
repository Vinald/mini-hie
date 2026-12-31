-- A lab order - deliberately separate from its result (see
-- observation table), since in reality an order and its result are two
-- separate events in time, not one "lab test" row. See docs/DESIGN.md
-- Stage 3.
CREATE TABLE service_request (
    id CHAR(36) PRIMARY KEY,
    fhir_id VARCHAR(64),

    encounter_id CHAR(36) NOT NULL,
    patient_id CHAR(36) NOT NULL,

    loinc_code VARCHAR(16) NOT NULL,
    loinc_display VARCHAR(255) NOT NULL,

    -- draft/active/completed - active until a final Observation lands
    -- against it, then flipped to completed. See ObservationService.
    status VARCHAR(32) NOT NULL,

    ordered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_service_request_encounter FOREIGN KEY (encounter_id) REFERENCES encounter(id),
    CONSTRAINT fk_service_request_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
);

CREATE INDEX idx_service_request_patient_id ON service_request(patient_id);
