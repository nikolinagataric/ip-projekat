package ba.prakse.weeklylog;

import ba.prakse.auth.AccountPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

// Ovdje student unosi i mijenja zapise u dnevniku svoje realizacije.
@RestController
@Validated
@RequestMapping("/api/student/placements")
public class WeeklyLogController {
    private final WeeklyLogRepository repository;
    public WeeklyLogController(WeeklyLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{placementId}/weekly-logs")
    public List<WeeklyLogSummary> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId) {
        own(principal, placementId);
        return repository.logs(placementId);
    }

    @PostMapping("/{placementId}/weekly-logs")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long placementId,
            @Valid @RequestBody WeeklyLogRequest request) {
        PlacementSummary placement = own(principal, placementId);
        validateWeek(placement, request);
        try {
            repository.create(placementId, clean(request), LocalDateTime.now(ZoneOffset.UTC));
        } catch (DuplicateKeyException exception) {
            throw WeeklyLogException.conflict("Zapis za ovu sedmicu već postoji.");
        }
    }

    @PutMapping("/weekly-logs/{weeklyLogId}")
    public void update(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Positive long weeklyLogId,
            @Valid @RequestBody WeeklyLogUpdateRequest request) {
        if (repository.update(principal.accountId(), weeklyLogId, clean(request), LocalDateTime.now(ZoneOffset.UTC)) == 0) {
            throw WeeklyLogException.notFound("Dnevnik nije pronađen.");
        }
    }

    private PlacementSummary own(AccountPrincipal principal, long placementId) {
        return repository.placement(principal.accountId(), placementId, "STUDENT")
                .orElseThrow(() -> WeeklyLogException.notFound("Realizacija nije pronađena."));
    }

    private void validateWeek(PlacementSummary placement, WeeklyLogRequest request) {
        var weekStart = request.weekStartDate();
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY
                || weekStart.isBefore(placement.periodStartDate().minusDays(6))
                || weekStart.isAfter(placement.periodEndDate())) {
            throw WeeklyLogException.invalid("Sedmica ne pripada periodu prakse.");
        }
    }

    private WeeklyLogRequest clean(WeeklyLogRequest request) {
        return new WeeklyLogRequest(
                request.weekStartDate(), request.activities().trim(),
                blank(request.learnings()), blank(request.obstacles()));
    }

    private WeeklyLogUpdateRequest clean(WeeklyLogUpdateRequest request) {
        return new WeeklyLogUpdateRequest(
                request.activities().trim(), blank(request.learnings()), blank(request.obstacles()));
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
