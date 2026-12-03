package ba.prakse.application;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Ovdje primam zahtjeve kompanije za kandidate, njihov CV i odluku o prijavi.
@RestController
@Validated
@RequestMapping("/api/company/applications")
public class CompanyApplicationController {

    private final InternshipApplicationService applicationService;

    public CompanyApplicationController(InternshipApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public PageResponse<CompanyApplicationSummary> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(required = false) @Positive Long internshipId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return applicationService.listCompany(principal.accountId(), internshipId, status, page, size);
    }

    @GetMapping("/{applicationId}")
    public CompanyApplicationDetail get(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long applicationId
    ) {
        return applicationService.getCompany(principal.accountId(), applicationId);
    }

    @GetMapping(value = "/{applicationId}/photo", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<Resource> photo(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long applicationId
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(applicationService.getCompanyPhoto(principal.accountId(), applicationId));
    }

    @GetMapping(value = "/{applicationId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long applicationId
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", ContentDisposition.attachment().filename("cv.pdf").build().toString())
                .body(applicationService.getCompanyPdf(principal.accountId(), applicationId));
    }

    @PostMapping("/{applicationId}/decision")
    public CompanyApplicationDetail decide(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long applicationId,
            @RequestBody ApplicationDecisionRequest request
    ) {
        return applicationService.decide(principal.accountId(), applicationId, request);
    }
}
