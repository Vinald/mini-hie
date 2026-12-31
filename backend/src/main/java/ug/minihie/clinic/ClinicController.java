package ug.minihie.clinic;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Read-only: clinics are reference data seeded by migrations, not
// something users create. Open to every authenticated role so the
// frontend can offer clinic pickers (consent, patient lists, user
// accounts) instead of asking people to paste a UUID.
@RestController
public class ClinicController {

    private final ClinicRepository clinicRepository;

    public ClinicController(ClinicRepository clinicRepository) {
        this.clinicRepository = clinicRepository;
    }

    @GetMapping("/clinics")
    public List<ClinicResponse> list() {
        return clinicRepository.findAllByOrderByNameAsc().stream().map(ClinicResponse::from).toList();
    }
}
