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

// Ovdje kompanija učitava i šalje svoju procjenu završene prakse.
@RestController
@Validated
@RequestMapping("/api/company/placements/{placementId}/evaluation")
public class CompanyEvaluationController {
    private final EvaluationService service;

    public CompanyEvaluationController(EvaluationService service) {
        this.service = service;
    }

    @GetMapping
    public CompanyEvaluationOverview get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId
    ) {
        return service.company(principal.accountId(), placementId);
    }

    @PutMapping
    public CompanyEvaluationOverview save(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId,
            @Valid @RequestBody CompanyEvaluationRequest request
    ) {
        return service.saveCompany(principal.accountId(), placementId, request);
    }
}
