package ug.minihie.patient;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // Only a clinician registers patients - they're the one physically at
    // a clinic doing it. PatientService.register further checks the
    // clinicId in the request matches the clinician's own clinic.
    @PreAuthorize("hasRole('CLINICIAN')")
    @PostMapping
    public ResponseEntity<PatientRegistrationResponse> register(@Valid @RequestBody PatientRegistrationRequest request) {
        PatientRegistrationResponse response = patientService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public PatientDetailResponse getById(@PathVariable UUID id) {
        return patientService.getById(id);
    }

    @GetMapping
    public List<PatientResponse> listByClinic(@RequestParam UUID clinicId) {
        return patientService.listByClinic(clinicId);
    }
}
