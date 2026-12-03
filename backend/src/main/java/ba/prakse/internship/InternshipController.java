package ba.prakse.internship;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Ovdje kompanija uređuje svoje oglase, objavljuje ih i zatvara.
@RestController
@Validated
@RequestMapping("/api/company/internships")
public class InternshipController {

    private final InternshipService internshipService;

    public InternshipController(InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    @GetMapping
    public PageResponse<InternshipSummary> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return internshipService.list(principal.accountId(), q, page, size);
    }

    @GetMapping("/{internshipId}")
    public InternshipDetail get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long internshipId
    ) {
        return internshipService.get(principal.accountId(), internshipId);
    }

    @PostMapping
    public ResponseEntity<InternshipDetail> create(
            @AuthenticationPrincipal AccountPrincipal principal,
            @Valid @RequestBody InternshipRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(internshipService.create(principal.accountId(), request));
    }

    @PutMapping("/{internshipId}")
    public InternshipDetail update(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long internshipId,
            @Valid @RequestBody InternshipRequest request
    ) {
        return internshipService.update(principal.accountId(), internshipId, request);
    }

    @PostMapping("/{internshipId}/publish")
    public InternshipDetail publish(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long internshipId
    ) {
        return internshipService.publish(principal.accountId(), internshipId);
    }

    @PostMapping("/{internshipId}/close")
    public InternshipDetail close(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long internshipId
    ) {
        return internshipService.close(principal.accountId(), internshipId);
    }

    @DeleteMapping("/{internshipId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long internshipId
    ) {
        internshipService.delete(principal.accountId(), internshipId);
        return ResponseEntity.noContent().build();
    }
}
