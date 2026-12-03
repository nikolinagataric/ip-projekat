package ba.prakse.weeklylog;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Ovdje učitavam realizacije i zapise dnevnika koje prijavljena uloga može pregledati.
@RestController
@Validated
@RequestMapping("/api")
public class PlacementLogController {
    private final WeeklyLogRepository repository;
    public PlacementLogController(WeeklyLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/student/placements")
    public PageResponse<PlacementSummary> student(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(name = "q", defaultValue = "") @Size(max = 200) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return page(principal, "STUDENT", query.trim(), page, size);
    }

    @GetMapping("/company/placements")
    public PageResponse<PlacementSummary> company(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(name = "q", defaultValue = "") @Size(max = 200) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return page(principal, "COMPANY", query.trim(), page, size);
    }

    @GetMapping("/faculty/placements")
    public PageResponse<PlacementSummary> faculty(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return page(principal, "FACULTY", "", page, size);
    }
    @GetMapping({"/company/placements/{placementId}", "/faculty/placements/{placementId}"})
    public PlacementSummary placement(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId) {
        return repository.placement(principal.accountId(), placementId, readerRole(principal))
                .orElseThrow(() -> WeeklyLogException.notFound("Realizacija nije pronađena."));
    }
    @GetMapping({"/company/placements/{placementId}/weekly-logs", "/faculty/placements/{placementId}/weekly-logs"})
    public List<WeeklyLogSummary> read(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId) {
        repository.placement(principal.accountId(), placementId, readerRole(principal))
                .orElseThrow(() -> WeeklyLogException.notFound("Realizacija nije pronađena."));
        return repository.logs(placementId);
    }

    private PageResponse<PlacementSummary> page(
            AccountPrincipal principal, String role, String query, int page, int size) {
        return new PageResponse<>(
                repository.placements(principal.accountId(), role, query, size, (long) page * size),
                page, size, repository.countPlacements(principal.accountId(), role, query));
    }
    private String readerRole(AccountPrincipal principal) {
        if (principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_COMPANY"))) {
            return "COMPANY";
        }
        if (principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_FACULTY"))) {
            return "FACULTY";
        }
        throw WeeklyLogException.notFound("Realizacija nije pronađena.");
    }
}
