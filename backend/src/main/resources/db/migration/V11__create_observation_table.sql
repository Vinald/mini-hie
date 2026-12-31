-- A lab result, linked back to the order it answers via service_request_id
-- rather than embedded in the order itself - an order can exist for hours
-- or days with no result at all, and that gap is the point (see
-- service_request table's comment and docs/DESIGN.md Stage 3).
CREATE TABLE observation (
    id CHAR(36) PRIMARY KEY,
    fhir_id VARCHAR(64),

    service_request_id CHAR(36) NOT NULL,

    -- Exactly one of these two is populated, depending on whether the
    -- result is a number (hemoglobin level, glucose) or a qualitative
    -- read (malaria rapid test: positive/negative). Not enforced by a DB
    -- constraint - kept simple for this project - but ObservationService
    -- only ever sets one.
    value_quantity DOUBLE,
    value_unit VARCHAR(32),
    value_string VARCHAR(255),

    -- preliminary/final/corrected - results can be amended after the
    -- fact, which is why this isn't just a boolean "is it done".
    status VARCHAR(32) NOT NULL,

    resulted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_observation_service_request FOREIGN KEY (service_request_id) REFERENCES service_request(id)
);

CREATE INDEX idx_observation_service_request_id ON observation(service_request_id);
