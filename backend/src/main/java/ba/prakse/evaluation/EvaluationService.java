package ba.prakse.evaluation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje provjeravam ko može ocijeniti realizaciju i da li je period prakse završen.
@Service
public class EvaluationService {
    private final EvaluationRepository repository;
    private final Clock evaluationClock;

    EvaluationService(EvaluationRepository repository, Clock evaluationClock) {
        this.repository = repository;
        this.evaluationClock = evaluationClock;
    }

    public CompanyEvaluationOverview company(long accountId, long placementId) {
        EvaluationOverview overview = overview(accountId, placementId, "COMPANY");
        return companyView(overview);
    }

    public EvaluationOverview faculty(long accountId, long placementId) {
        return overview(accountId, placementId, "FACULTY");
    }

    public EvaluationOverview student(long accountId, long placementId) {
        return overview(accountId, placementId, "STUDENT");
    }

    @Transactional
    public CompanyEvaluationOverview saveCompany(
            long accountId,
            long placementId,
            CompanyEvaluationRequest request
    ) {
        EvaluationPlacement placement = placement(accountId, placementId, "COMPANY");
        requireFinished(placement);
        String comment = request.comment().trim();
        if (comment.isEmpty()) {
            throw EvaluationException.invalid("Komentar kompanije je obavezan.");
        }
        repository.saveCompany(placementId, request.grade(), comment, now());
        return companyView(repository.overview(placement));
    }

    @Transactional
    public EvaluationOverview saveFaculty(
            long accountId,
            long placementId,
            FacultyEvaluationRequest request
    ) {
        EvaluationPlacement placement = placement(accountId, placementId, "FACULTY");
        requireFinished(placement);
        repository.saveFaculty(placementId, request.grade(), blank(request.comment()), now());
        return repository.overview(placement);
    }

    private EvaluationOverview overview(long accountId, long placementId, String role) {
        return repository.overview(placement(accountId, placementId, role));
    }

    private EvaluationPlacement placement(long accountId, long placementId, String role) {
        return repository.placement(accountId, placementId, role).orElseThrow(EvaluationException::notFound);
    }

    private void requireFinished(EvaluationPlacement placement) {
        if (!LocalDate.now(evaluationClock).isAfter(placement.periodEndDate())) {
            throw EvaluationException.conflict("Završna procjena je dostupna nakon završetka prakse.");
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(evaluationClock.instant(), ZoneOffset.UTC);
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private CompanyEvaluationOverview companyView(EvaluationOverview overview) {
        return new CompanyEvaluationOverview(
                overview.placementId(),
                overview.studentName(),
                overview.companyName(),
                overview.internshipTitle(),
                overview.periodStartDate(),
                overview.periodEndDate(),
                overview.companyEvaluation());
    }
}
