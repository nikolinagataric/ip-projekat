package ba.prakse.internship;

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

// Ovdje fakultet učitava listu oglasa i detalj izabranog oglasa.
@RestController
@Validated
@RequestMapping("/api/faculty/internships")
public class FacultyInternshipController {

    private final InternshipBrowseService internshipBrowseService;

    public FacultyInternshipController(InternshipBrowseService internshipBrowseService) {
        this.internshipBrowseService = internshipBrowseService;
    }

    @GetMapping
    public PageResponse<FacultyInternshipSummary> listInternships(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(required = false) @Positive Long companyId,
            @RequestParam(required = false) @Positive Long technologyId,
            @RequestParam(required = false) InternshipStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return internshipBrowseService.listFacultyInternships(q, companyId, technologyId, status, page, size);
    }

    @GetMapping("/{internshipId}")
    public FacultyInternshipDetail getInternship(@PathVariable @Positive long internshipId) {
        return internshipBrowseService.getFacultyInternship(internshipId);
    }
}
