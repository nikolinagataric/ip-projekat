package ba.prakse.application;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Ovdje student šalje prijavu i učitava listu i detalje svojih prijava.
@RestController
@Validated
@RequestMapping("/api/student")
public class StudentApplicationController {

    private final InternshipApplicationService applicationService;

    public StudentApplicationController(InternshipApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/internships/{internshipId}/applications")
    public ResponseEntity<StudentApplicationSummary> apply(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long internshipId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.apply(principal.accountId(), internshipId));
    }

    @GetMapping("/applications")
    public PageResponse<StudentApplicationSummary> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(name = "q", defaultValue = "") @Size(max = 200) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return applicationService.listStudent(principal.accountId(), status, query.trim(), page, size);
    }

    @GetMapping("/applications/{applicationId}")
    public StudentApplicationDetail get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long applicationId
    ) {
        return applicationService.getStudent(principal.accountId(), applicationId);
    }
}
