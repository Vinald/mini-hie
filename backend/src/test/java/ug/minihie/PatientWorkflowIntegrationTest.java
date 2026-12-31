package ug.minihie;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Exercises the full stack - real MySQL (via Testcontainers), real Flyway
// migrations, real Hibernate schema validation, real controllers/services
// including Stage 4's Spring Security + JWT auth and consent enforcement -
// the same wiring that caught the column-naming, column-type, and missing
// @Transactional bugs found by hand during Stage 1-3 development. The FHIR
// client is mocked so this test never depends on a running HAPI server.
//
// Methods run in a fixed order because later steps build on patients,
// encounters, and tokens created by earlier ones - this is one connected
// workflow walkthrough, not a set of independent cases.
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

    // Demo clinics/accounts seeded by V4__insert_demo_data.sql and
    // V12__create_user_table.sql - reused here rather than creating fresh
    // fixtures. The account-management steps at the end create their own.
    private static final UUID CLINIC_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CLINIC_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String DEMO_PASSWORD = "password123";

    private static String clinicianKampalaToken;
    private static String clinicianEntebbeToken;
    private static String recordsOfficerToken;

    private static UUID patientAId;
    private static UUID encounterId;
    private static UUID serviceRequestId;
    private static UUID possibleMatchPatientId;
    private static UUID matchCandidateId;

    @Test
    @Order(1)
    void logsInAsEachDemoAccount() {
        clinicianKampalaToken = login("clinician.kampala");
        clinicianEntebbeToken = login("clinician.entebbe");
        recordsOfficerToken = login("records.officer");

        assertNotNull(clinicianKampalaToken);
        assertNotNull(clinicianEntebbeToken);
        assertNotNull(recordsOfficerToken);
    }

    @Test
    @Order(2)
    void loginWithWrongPasswordIsRejected() {
        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/auth/login", Map.of("username", "clinician.kampala", "password", "wrong"), Map.class);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    @Order(3)
    void anUnauthenticatedRequestIsRejected() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/patients/" + UUID.randomUUID(), Map.class);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    @Order(4)
    void registersANewPatientAtTheClinicianOwnClinic() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("givenName", "Moses");
        body.put("familyName", "Kato");
        body.put("birthDate", "1995-06-01");
        body.put("gender", "MALE");
        body.put("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = post("/patients", body, clinicianKampalaToken);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("CREATED", response.getBody().get("matchStatus"));

        Map<String, Object> patient = (Map<String, Object>) response.getBody().get("patient");
        patientAId = UUID.fromString((String) patient.get("id"));
        assertEquals("Kato", patient.get("familyName"));
    }

    @Test
    @Order(5)
    void registeringAtAnotherClinicIsForbidden() {
        // clinician.entebbe belongs to Clinic B, but the request claims
        // Clinic A - CurrentUserProvider.requireClinic should reject this.
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("givenName", "Someone");
        body.put("familyName", "Else");
        body.put("birthDate", "2000-01-01");
        body.put("gender", "FEMALE");
        body.put("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = post("/patients", body, clinicianEntebbeToken);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    @Order(6)
    void theRegisteringClinicCanViewItsOwnPatient() {
        ResponseEntity<Map> response = get("/patients/" + patientAId, clinicianKampalaToken);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> encounters = (List<?>) response.getBody().get("encounters");
        assertTrue(encounters.isEmpty());
    }

    @Test
    @Order(7)
    void aDifferentClinicCannotViewThePatientWithoutConsent() {
        // Stage 4's "fully enforced" consent rule - see
        // docs/DESIGN.md and PatientAccessGuard.
        ResponseEntity<Map> response = get("/patients/" + patientAId, clinicianEntebbeToken);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    @Order(8)
    void grantingConsentLetsTheOtherClinicView() {
        ResponseEntity<Map> grantResponse = post(
                "/patients/" + patientAId + "/consents", Map.of("clinicId", CLINIC_B.toString()), clinicianKampalaToken);
        assertEquals(HttpStatus.CREATED, grantResponse.getStatusCode());

        ResponseEntity<Map> viewResponse = get("/patients/" + patientAId, clinicianEntebbeToken);
        assertEquals(HttpStatus.OK, viewResponse.getStatusCode());
    }

    @Test
    @Order(9)
    void recordsAVisitForThePatient() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("clinicId", CLINIC_A.toString());
        body.put("status", "FINISHED");
        body.put("encounterClass", "AMBULATORY");
        body.put("startedAt", "2026-12-23T09:00:00Z");
        body.put("reasonText", "Checkup");

        ResponseEntity<Map> response = post("/patients/" + patientAId + "/encounters", body, clinicianKampalaToken);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        encounterId = UUID.fromString((String) response.getBody().get("id"));
    }

    @Test
    @Order(10)
    void recordsADiagnosisLooksUpIcdDisplayServerSide() {
        ResponseEntity<Map> response = post(
                "/encounters/" + encounterId + "/conditions", Map.of("icdCode", "B50"), clinicianKampalaToken);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Plasmodium falciparum malaria", response.getBody().get("icdDisplay"));
    }

    @Test
    @Order(11)
    void ordersALabTestAndSubmittingAFinalResultCompletesIt() {
        ResponseEntity<Map> orderResponse = post(
                "/encounters/" + encounterId + "/service-requests", Map.of("loincCode", "718-7"), clinicianKampalaToken);

        assertEquals(HttpStatus.CREATED, orderResponse.getStatusCode());
        assertEquals("ACTIVE", orderResponse.getBody().get("status"));
        serviceRequestId = UUID.fromString((String) orderResponse.getBody().get("id"));

        Map<String, Object> resultBody = new LinkedHashMap<>();
        resultBody.put("valueQuantity", 13.5);
        resultBody.put("valueUnit", "g/dL");
        resultBody.put("status", "FINAL");
        ResponseEntity<Map> resultResponse = post(
                "/service-requests/" + serviceRequestId + "/observations", resultBody, clinicianKampalaToken);
        assertEquals(HttpStatus.CREATED, resultResponse.getStatusCode());

        ResponseEntity<Map> orderAfter = get("/service-requests/" + serviceRequestId, clinicianKampalaToken);
        assertEquals("COMPLETED", orderAfter.getBody().get("status"));
    }

    @Test
    @Order(12)
    void aNoisyNearDuplicateIsQueuedAsAPossibleMatchNotAutoMerged() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("givenName", "Moses");
        body.put("familyName", "Katto");
        body.put("birthDate", "1995-06-01");
        body.put("gender", "MALE");
        body.put("clinicId", CLINIC_A.toString());

        ResponseEntity<Map> response = post("/patients", body, clinicianKampalaToken);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("POSSIBLE_MATCH", response.getBody().get("matchStatus"));

        List<Map<String, Object>> possibleMatches = (List<Map<String, Object>>) response.getBody().get("possibleMatches");
        assertEquals(1, possibleMatches.size());
        assertEquals(patientAId.toString(), possibleMatches.get(0).get("patientId"));

        Map<String, Object> patient = (Map<String, Object>) response.getBody().get("patient");
        possibleMatchPatientId = UUID.fromString((String) patient.get("id"));
    }

    @Test
    @Order(13)
    void aClinicianCannotReviewTheMatchQueue() {
        ResponseEntity<Map> response = get("/match-candidates?status=pending", clinicianKampalaToken, Map.class);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    @Order(14)
    void thePossibleMatchAppearsInTheRecordsOfficersReviewQueue() {
        ResponseEntity<List> response = get("/match-candidates?status=pending", recordsOfficerToken, List.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<Map<String, Object>> candidates = response.getBody();
        assertFalse(candidates.isEmpty());

        Map<String, Object> candidate = candidates.get(candidates.size() - 1);
        matchCandidateId = UUID.fromString((String) candidate.get("id"));

        // Both records are embedded so a reviewer can compare them by name.
        Map<String, Object> patientB = (Map<String, Object>) candidate.get("patientB");
        assertEquals("Kato", patientB.get("familyName"));
    }

    @Test
    @Order(15)
    void confirmingTheMatchMergesTheNewerPatientIntoTheOlderOne() {
        ResponseEntity<Map> confirmResponse = post(
                "/match-candidates/" + matchCandidateId + "/confirm", null, recordsOfficerToken);
        assertEquals(HttpStatus.OK, confirmResponse.getStatusCode());
        assertEquals("CONFIRMED_MATCH", confirmResponse.getBody().get("status"));
        assertEquals("records.officer", confirmResponse.getBody().get("reviewedBy"));

        // Records officers bypass consent (see PatientAccessGuard), so
        // this check uses that token regardless of which clinic the
        // merged-away patient belonged to.
        ResponseEntity<Map> loserAfter = get("/patients/" + possibleMatchPatientId, recordsOfficerToken);
        Map<String, Object> loserPatient = (Map<String, Object>) loserAfter.getBody().get("patient");
        assertEquals(patientAId.toString(), loserPatient.get("mergedIntoId"));
    }

    @Test
    @Order(16)
    void confirmingTheSameCandidateAgainReturnsConflict() {
        ResponseEntity<Map> response = post(
                "/match-candidates/" + matchCandidateId + "/confirm", null, recordsOfficerToken);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    @Order(17)
    void fetchingAnUnknownPatientReturnsNotFound() {
        ResponseEntity<Map> response = get("/patients/" + UUID.randomUUID(), recordsOfficerToken);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    @Order(18)
    void registeringWithMissingRequiredFieldsReturnsBadRequest() {
        ResponseEntity<Map> response = post("/patients", Map.of("clinicId", CLINIC_A.toString()), clinicianKampalaToken);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    @Order(19)
    void revokingConsentAlsoBlocksSingleVisitAndLabOrderReads() {
        ResponseEntity<List> consents = get("/patients/" + patientAId + "/consents", clinicianKampalaToken, List.class);
        assertEquals(HttpStatus.OK, consents.getStatusCode());
        Map<String, Object> consent = (Map<String, Object>) consents.getBody().get(0);

        ResponseEntity<Map> revokeResponse = post("/consents/" + consent.get("id") + "/revoke", null, clinicianKampalaToken);
        assertEquals(HttpStatus.OK, revokeResponse.getStatusCode());

        assertEquals(HttpStatus.FORBIDDEN, get("/encounters/" + encounterId, clinicianEntebbeToken).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, get("/service-requests/" + serviceRequestId, clinicianEntebbeToken).getStatusCode());
        assertEquals(HttpStatus.OK, get("/encounters/" + encounterId, clinicianKampalaToken).getStatusCode());
    }

    @Test
    @Order(20)
    void labHistoryListsEachOrderWithItsResults() {
        ResponseEntity<List> response = get("/patients/" + patientAId + "/service-requests", clinicianKampalaToken, List.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> entry = (Map<String, Object>) response.getBody().get(0);
        Map<String, Object> order = (Map<String, Object>) entry.get("order");
        List<Map<String, Object>> results = (List<Map<String, Object>>) entry.get("results");

        assertEquals("718-7", order.get("loincCode"));
        assertEquals("COMPLETED", order.get("status"));
        assertEquals(1, results.size());
        assertEquals(13.5, results.get(0).get("valueQuantity"));
    }

    @Test
    @Order(21)
    void listsTheSeededClinicsForAnyAuthenticatedUser() {
        ResponseEntity<List> response = get("/clinics", clinicianEntebbeToken, List.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
    }

    @Test
    @Order(22)
    void anAdminCreatesAClinicianWhoCanLogInUntilDeactivated() {
        String adminToken = login("admin");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", "nurse.kampala");
        body.put("password", "nursepass123");
        body.put("role", "CLINICIAN");
        body.put("clinicId", CLINIC_A.toString());
        ResponseEntity<Map> created = post("/users", body, adminToken);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNull(created.getBody().get("passwordHash"));

        ResponseEntity<Map> loginResponse = restTemplate.postForEntity(
                "/auth/login", Map.of("username", "nurse.kampala", "password", "nursepass123"), Map.class);
        assertEquals(HttpStatus.OK, loginResponse.getStatusCode());

        ResponseEntity<Map> deactivated = post("/users/" + created.getBody().get("id") + "/deactivate", null, adminToken);
        assertEquals(false, deactivated.getBody().get("active"));

        ResponseEntity<Map> blockedLogin = restTemplate.postForEntity(
                "/auth/login", Map.of("username", "nurse.kampala", "password", "nursepass123"), Map.class);
        assertEquals(HttpStatus.FORBIDDEN, blockedLogin.getStatusCode());
    }

    @Test
    @Order(23)
    void accountRulesAreEnforced() {
        String adminToken = login("admin");

        Map<String, Object> clinicianWithoutClinic = Map.of("username", "x.y", "password", "longenough1", "role", "CLINICIAN");
        assertEquals(HttpStatus.BAD_REQUEST, post("/users", clinicianWithoutClinic, adminToken).getStatusCode());

        Map<String, Object> duplicate = Map.of("username", "records.officer", "password", "longenough1", "role", "RECORDS_OFFICER");
        assertEquals(HttpStatus.CONFLICT, post("/users", duplicate, adminToken).getStatusCode());

        assertEquals(HttpStatus.FORBIDDEN, get("/users", recordsOfficerToken).getStatusCode());
    }

    private String login(String username) {
        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/auth/login", Map.of("username", username, "password", DEMO_PASSWORD), Map.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return (String) response.getBody().get("token");
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private ResponseEntity<Map> post(String path, Object body, String token) {
        return restTemplate.exchange(path, HttpMethod.POST, new HttpEntity<>(body, authHeaders(token)), Map.class);
    }

    private ResponseEntity<Map> get(String path, String token) {
        return get(path, token, Map.class);
    }

    private <T> ResponseEntity<T> get(String path, String token, Class<T> responseType) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders(token)), responseType);
    }
}
