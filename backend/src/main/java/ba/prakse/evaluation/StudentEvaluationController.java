package ba.prakse.evaluation;

import ba.prakse.auth.AccountPrincipal;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Ovdje student čita obje procjene svoje realizacije.
@RestController
@Validated
@RequestMapping("/api/student/placements/{placementId}/evaluations")
public class StudentEvaluationController {
    private final EvaluationService service;

    public StudentEvaluationController(EvaluationService service) {
        this.service = service;
    }

    @GetMapping
    public EvaluationOverview get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId
    ) {
        return service.student(principal.accountId(), placementId);
    }
}
