package ug.minihie.coding;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CodeSearchController {

    private final IcdCodeRepository icdCodeRepository;
    private final LoincCodeRepository loincCodeRepository;

    public CodeSearchController(IcdCodeRepository icdCodeRepository, LoincCodeRepository loincCodeRepository) {
        this.icdCodeRepository = icdCodeRepository;
        this.loincCodeRepository = loincCodeRepository;
    }

    @GetMapping("/codes/icd")
    public List<CodeResponse> searchIcd(@RequestParam String q) {
        return icdCodeRepository.findByDisplayContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q)
                .stream()
                .map(CodeResponse::from)
                .toList();
    }

    @GetMapping("/codes/loinc")
    public List<CodeResponse> searchLoinc(@RequestParam String q) {
        return loincCodeRepository.findByDisplayContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q)
                .stream()
                .map(CodeResponse::from)
                .toList();
    }
}
