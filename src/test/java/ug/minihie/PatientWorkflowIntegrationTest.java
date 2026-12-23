package ug.minihie;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Exercises the full stack - real MySQL (via Testcontainers), real Flyway
// migrations, real Hibernate schema validation, real controllers/services -
// the same wiring that caught the column-naming, column-type, and missing
// @Transactional bugs found by hand during Stage 1-3 development. The FHIR
// client is mocked so this test never depends on a running HAPI server;
// PatientService/EncounterService/etc.'s "log and skip" FHIR-mirroring
// design (see PatientService.mirrorToFhir) means a misbehaving mock client
// should never break the rest of a request, which this test incidentally
// also verifies.
//
// Methods run in a fixed order because later steps build on patients and
// encounters created by earlier ones - this is one connected workflow
// walkthrough, not a set of independent cases.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Testcontainers
class PatientWorkflowIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("minihie_test")
            .withUsername("minihie")
            .withPassword("minihie");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @MockBean
    private IGenericClient fhirClient;

    @Autowired
    private TestRestTemplate restTemplate;

    // Demo clinic id seeded by V4__insert_demo_data.sql - reused here
    // rather than creating a clinic through the API, since there is no
    // clinic-creation endpoint (clinics are fixture data for this project).
    private static final UUID CLINIC_A = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static UUID patientAId;
    private static UUID encounterId;
    private static UUID serviceRequestId;
    private static UUID possibleMatchPatientId;
    private static UUID matchCandidateId;

    @Test
    @Order(1)
    void registersANewPatient() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("givenName", "Moses");
        body.put("familyName", "Kato");
        body.put("birthDate", "1995-06-01");
        body.put("gender", "MALE");
        body.put("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = restTemplate.postForEntity("/patients", body, Map.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("CREATED", response.getBody().get("matchStatus"));

        Map<String, Object> patient = (Map<String, Object>) response.getBody().get("patient");
        patientAId = UUID.fromString((String) patient.get("id"));
        assertEquals("Kato", patient.get("familyName"));
    }

    @Test
    @Order(2)
    void fetchesTheRegisteredPatientWithEmptyHistory() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/patients/" + patientAId, Map.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> encounters = (List<?>) response.getBody().get("encounters");
        assertTrue(encounters.isEmpty());
    }

    @Test
    @Order(3)
    void recordsAVisitForThePatient() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("clinicId", CLINIC_A.toString());
        body.put("status", "FINISHED");
        body.put("encounterClass", "AMBULATORY");
        body.put("startedAt", "2026-12-23T09:00:00Z");
        body.put("reasonText", "Checkup");

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/patients/" + patientAId + "/encounters", body, Map.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        encounterId = UUID.fromString((String) response.getBody().get("id"));
    }

    @Test
    @Order(4)
    void recordsADiagnosisLooksUpIcdDisplayServerSide() {
        Map<String, Object> body = Map.of("icdCode", "B50");

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/encounters/" + encounterId + "/conditions", body, Map.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Plasmodium falciparum malaria", response.getBody().get("icdDisplay"));
    }

    @Test
    @Order(5)
    void ordersALabTestAndSubmittingAFinalResultCompletesIt() {
        Map<String, Object> orderBody = Map.of("loincCode", "718-7");
        ResponseEntity<Map> orderResponse = restTemplate.postForEntity(
                "/encounters/" + encounterId + "/service-requests", orderBody, Map.class);

        assertEquals(HttpStatus.CREATED, orderResponse.getStatusCode());
        assertEquals("ACTIVE", orderResponse.getBody().get("status"));
        serviceRequestId = UUID.fromString((String) orderResponse.getBody().get("id"));

        Map<String, Object> resultBody = new LinkedHashMap<>();
        resultBody.put("valueQuantity", 13.5);
        resultBody.put("valueUnit", "g/dL");
        resultBody.put("status", "FINAL");
        ResponseEntity<Map> resultResponse = restTemplate.postForEntity(
                "/service-requests/" + serviceRequestId + "/observations", resultBody, Map.class);
        assertEquals(HttpStatus.CREATED, resultResponse.getStatusCode());

        ResponseEntity<Map> orderAfter = restTemplate.getForEntity(
                "/service-requests/" + serviceRequestId, Map.class);
        assertEquals("COMPLETED", orderAfter.getBody().get("status"));
    }

    @Test
    @Order(6)
    void aNoisyNearDuplicateIsQueuedAsAPossibleMatchNotAutoMerged() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("givenName", "Moses");
        body.put("familyName", "Katto");
        body.put("birthDate", "1995-06-01");
        body.put("gender", "MALE");
        body.put("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = restTemplate.postForEntity("/patients", body, Map.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("POSSIBLE_MATCH", response.getBody().get("matchStatus"));

        List<Map<String, Object>> possibleMatches = (List<Map<String, Object>>) response.getBody().get("possibleMatches");
        assertEquals(1, possibleMatches.size());
        assertEquals(patientAId.toString(), possibleMatches.get(0).get("patientId"));

        Map<String, Object> patient = (Map<String, Object>) response.getBody().get("patient");
        possibleMatchPatientId = UUID.fromString((String) patient.get("id"));
    }

    @Test
    @Order(7)
    void thePossibleMatchAppearsInThePendingReviewQueue() {
        ResponseEntity<List> response = restTemplate.getForEntity("/match-candidates?status=pending", List.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<Map<String, Object>> candidates = response.getBody();
        assertFalse(candidates.isEmpty());

        Map<String, Object> candidate = candidates.get(candidates.size() - 1);
        matchCandidateId = UUID.fromString((String) candidate.get("id"));
    }

    @Test
    @Order(8)
    void confirmingTheMatchMergesTheNewerPatientIntoTheOlderOne() {
        Map<String, Object> body = Map.of("reviewedBy", "integration-test");

        ResponseEntity<Map> confirmResponse = restTemplate.postForEntity(
                "/match-candidates/" + matchCandidateId + "/confirm", body, Map.class);
        assertEquals(HttpStatus.OK, confirmResponse.getStatusCode());
        assertEquals("CONFIRMED_MATCH", confirmResponse.getBody().get("status"));

        ResponseEntity<Map> loserAfter = restTemplate.getForEntity(
                "/patients/" + possibleMatchPatientId, Map.class);
        Map<String, Object> loserPatient = (Map<String, Object>) loserAfter.getBody().get("patient");
        assertEquals(patientAId.toString(), loserPatient.get("mergedIntoId"));
    }

    @Test
    @Order(9)
    void confirmingTheSameCandidateAgainReturnsConflict() {
        Map<String, Object> body = Map.of("reviewedBy", "integration-test");

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/match-candidates/" + matchCandidateId + "/confirm", body, Map.class);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    @Order(10)
    void fetchingAnUnknownPatientReturnsNotFound() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                "/patients/" + UUID.randomUUID(), Map.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    @Order(11)
    void registeringWithMissingRequiredFieldsReturnsBadRequest() {
        Map<String, Object> body = Map.of("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = restTemplate.postForEntity("/patients", body, Map.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
