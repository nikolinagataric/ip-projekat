package ba.prakse.internship;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import ba.prakse.common.DatabaseDate;
import ba.prakse.common.PageResponse;
import ba.prakse.technology.TechnologySummary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje provjeravam vlasništvo oglasa i pravila za nacrt, objavu i zatvaranje.
@Service
public class InternshipService {

    private final InternshipRepository internshipRepository;
    private final Clock internshipClock;
    private final int textMaxLength;

    public InternshipService(
            InternshipRepository internshipRepository,
            Clock internshipClock,
            @Value("${app.internship.text-max-length:10000}") int textMaxLength
    ) {
        this.internshipRepository = internshipRepository;
        this.internshipClock = internshipClock;
        this.textMaxLength = textMaxLength;
    }

    public PageResponse<InternshipSummary> list(long accountId, String query, int page, int size) {
        long companyId = companyIdFor(accountId);
        String normalizedQuery = normalizeOptional(query);
        long total = internshipRepository.count(companyId, normalizedQuery);
        List<InternshipSummary> internships = internshipRepository.findPage(
                companyId,
                normalizedQuery,
                size,
                (long) page * size
        );
        Map<Long, List<TechnologySummary>> technologies = internshipRepository.findTechnologiesByInternshipIds(
                internships.stream().map(InternshipSummary::internshipId).toList()
        );
        List<InternshipSummary> summaries = internships.stream()
                .map(internship -> new InternshipSummary(
                        internship.internshipId(),
                        internship.title(),
                        internship.periodStartDate(),
                        internship.periodEndDate(),
                        internship.applicationDeadline(),
                        internship.status(),
                        internship.createdAt(),
                        internship.updatedAt(),
                        technologies.getOrDefault(internship.internshipId(), List.of())
                ))
                .toList();
        return new PageResponse<>(summaries, page, size, total);
    }

    public InternshipDetail get(long accountId, long internshipId) {
        long companyId = companyIdFor(accountId);
        return internshipRepository.findOwnDetail(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    @Transactional
    public InternshipDetail create(long accountId, InternshipRequest request) {
        long companyId = companyIdFor(accountId);
        InternshipInput input = normalizeAndValidate(request);
        validateTechnologies(input.technologyIds());
        long internshipId = internshipRepository.create(companyId, input, utcNow());
        internshipRepository.addTechnologies(internshipId, input.technologyIds());
        return internshipRepository.findOwnDetail(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    @Transactional
    public InternshipDetail update(long accountId, long internshipId, InternshipRequest request) {
        long companyId = companyIdFor(accountId);
        InternshipData existing = lockedInternship(companyId, internshipId);
        if ("CLOSED".equals(existing.status())) {
            throw new InternshipConflictException("Zatvoren oglas nije moguće mijenjati.");
        }

        InternshipInput input = normalizeAndValidate(request);
        validateTechnologies(input.technologyIds());
        boolean periodChanged = periodChanged(existing, input);
        if (periodChanged && internshipRepository.hasPlacement(internshipId)) {
            throw new InternshipConflictException("Period prakse nije moguće mijenjati kada postoji realizacija.");
        }
        if ("PUBLISHED".equals(existing.status())
                && (periodChanged || !existing.applicationDeadline().equals(input.applicationDeadline()))) {
            requireCurrentDeadline(input.applicationDeadline());
        }

        internshipRepository.update(internshipId, input, utcNow());
        internshipRepository.replaceTechnologies(internshipId, input.technologyIds());
        return internshipRepository.findOwnDetail(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    @Transactional
    public InternshipDetail publish(long accountId, long internshipId) {
        long companyId = companyIdFor(accountId);
        InternshipData existing = lockedInternship(companyId, internshipId);
        if (!"DRAFT".equals(existing.status())) {
            throw new InternshipConflictException("Objaviti je moguće samo nacrt oglasa.");
        }
        requireCurrentDeadline(existing.applicationDeadline());
        if (internshipRepository.findTechnologies(internshipId).isEmpty()) {
            throw new InvalidInternshipRequestException("Za objavu izaberite bar jednu tehnologiju.");
        }

        internshipRepository.publish(internshipId, utcNow());
        return internshipRepository.findOwnDetail(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    @Transactional
    public InternshipDetail close(long accountId, long internshipId) {
        long companyId = companyIdFor(accountId);
        InternshipData existing = lockedInternship(companyId, internshipId);
        if (!"PUBLISHED".equals(existing.status())) {
            throw new InternshipConflictException("Zatvoriti je moguće samo objavljen oglas.");
        }

        internshipRepository.close(internshipId, utcNow());
        return internshipRepository.findOwnDetail(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    @Transactional
    public void delete(long accountId, long internshipId) {
        long companyId = companyIdFor(accountId);
        InternshipData existing = lockedInternship(companyId, internshipId);
        if (!"DRAFT".equals(existing.status())) {
            throw new InternshipConflictException("Brisati je moguće samo nacrt oglasa.");
        }
        if (internshipRepository.hasApplications(internshipId)) {
            throw new InternshipConflictException("Oglas sa prijavama nije moguće obrisati.");
        }

        internshipRepository.delete(internshipId);
    }

    private long companyIdFor(long accountId) {
        return internshipRepository.findCompanyIdByAccountId(accountId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    private InternshipData lockedInternship(long companyId, long internshipId) {
        return internshipRepository.findOwnForUpdate(companyId, internshipId)
                .orElseThrow(InternshipNotFoundException::new);
    }

    private InternshipInput normalizeAndValidate(InternshipRequest request) {
        String title = normalizeRequired(request.title());
        String description = normalizeRequired(request.description());
        String requirements = normalizeOptional(request.requirements());
        String restrictions = normalizeOptional(request.restrictions());

        if (title == null || title.length() > 200 || description == null
                || exceedsTextLimit(description) || exceedsTextLimit(requirements) || exceedsTextLimit(restrictions)) {
            throw new InvalidInternshipRequestException();
        }
        LocalDate start = request.periodStartDate();
        LocalDate end = request.periodEndDate();
        LocalDate deadline = request.applicationDeadline();
        if (start == null || end == null || deadline == null || !DatabaseDate.isSupported(start)
                || !DatabaseDate.isSupported(end) || !DatabaseDate.isSupported(deadline)) {
            throw new InvalidInternshipRequestException("Unesite ispravne datume od 1000. do 9999. godine.");
        }
        if (end.isBefore(start)) {
            throw new InvalidInternshipRequestException("Kraj prakse ne može biti prije početka.");
        }
        if (deadline.isAfter(start)) {
            throw new InvalidInternshipRequestException("Rok prijave ne može biti poslije početka prakse.");
        }

        if (request.technologyIds() == null || request.technologyIds().isEmpty()) {
            throw new InvalidInternshipRequestException();
        }
        LinkedHashSet<Long> uniqueTechnologyIds = new LinkedHashSet<>(request.technologyIds());
        if (uniqueTechnologyIds.size() > 50
                || uniqueTechnologyIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new InvalidInternshipRequestException();
        }

        return new InternshipInput(
                title,
                description,
                start,
                end,
                deadline,
                requirements,
                restrictions,
                List.copyOf(uniqueTechnologyIds)
        );
    }

    private void requireCurrentDeadline(LocalDate deadline) {
        if (deadline.isBefore(LocalDate.now(internshipClock))) {
            throw new InvalidInternshipRequestException("Rok prijave je istekao. Izaberite novi rok i provjerite period prakse.");
        }
    }

    private void validateTechnologies(List<Long> technologyIds) {
        if (internshipRepository.countExistingTechnologies(technologyIds) != technologyIds.size()) {
            throw new InvalidInternshipRequestException();
        }
    }

    private boolean periodChanged(InternshipData existing, InternshipInput input) {
        return !existing.periodStartDate().equals(input.periodStartDate())
                || !existing.periodEndDate().equals(input.periodEndDate());
    }

    private boolean exceedsTextLimit(String value) {
        return value != null && value.length() > textMaxLength;
    }

    private String normalizeRequired(String value) {
        String normalized = normalizeOptional(value);
        return normalized == null ? null : normalized;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
