package ba.prakse.evaluation;

import ba.prakse.auth.AccountPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Ovdje fakultet učitava procjene i upisuje svoju ocjenu završene prakse.
@RestController
@Validated
@RequestMapping("/api/faculty/placements/{placementId}")
public class FacultyEvaluationController {
    private final EvaluationService service;

    public FacultyEvaluationController(EvaluationService service) {
        this.service = service;
    }

    @GetMapping("/evaluations")
    public EvaluationOverview get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId
    ) {
        return service.faculty(principal.accountId(), placementId);
    }

    @PutMapping("/evaluation")
    public EvaluationOverview save(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId,
            @Valid @RequestBody FacultyEvaluationRequest request
    ) {
        return service.saveFaculty(principal.accountId(), placementId, request);
    }
}
