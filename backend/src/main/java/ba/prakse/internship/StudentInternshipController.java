package ba.prakse.internship;

import java.util.List;

import ba.prakse.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Ovdje student učitava dostupne oglase, opcije filtera i detalj oglasa.
@RestController
@Validated
@RequestMapping("/api/student")
public class StudentInternshipController {

    private final InternshipBrowseService internshipBrowseService;

    public StudentInternshipController(InternshipBrowseService internshipBrowseService) {
        this.internshipBrowseService = internshipBrowseService;
    }

    @GetMapping("/internships")
    public PageResponse<StudentInternshipSummary> listInternships(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(required = false) @Positive Long companyId,
            @RequestParam(required = false) @Positive Long technologyId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return internshipBrowseService.listStudentInternships(q, companyId, technologyId, page, size);
    }

    @GetMapping("/internships/{internshipId}")
    public StudentInternshipDetail getInternship(@PathVariable @Positive long internshipId) {
        return internshipBrowseService.getStudentInternship(internshipId);
    }

    @GetMapping("/companies")
    public List<CompanyFilterOption> listCompanies() {
        return internshipBrowseService.listStudentCompanies();
    }
}
