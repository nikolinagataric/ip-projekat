package ba.prakse.internship;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import ba.prakse.common.PageResponse;
import ba.prakse.technology.TechnologySummary;
import org.springframework.stereotype.Service;

// Ovdje pripremam liste i detalje oglasa za studenta i fakultet, uz njihove filtere i straničenje.
@Service
public class InternshipBrowseService {

    private final InternshipRepository internshipRepository;
    private final Clock internshipClock;

    public InternshipBrowseService(InternshipRepository internshipRepository, Clock internshipClock) {
        this.internshipRepository = internshipRepository;
        this.internshipClock = internshipClock;
    }

    public PageResponse<StudentInternshipSummary> listStudentInternships(
            String query,
            Long companyId,
            Long technologyId,
            int page,
            int size
    ) {
        String normalizedQuery = normalizeQuery(query);
        LocalDate today = LocalDate.now(internshipClock);
        long total = internshipRepository.countStudentInternships(normalizedQuery, companyId, technologyId, today);
        List<InternshipBrowseRow> rows = internshipRepository.findStudentPage(
                normalizedQuery,
                companyId,
                technologyId,
                today,
                size,
                (long) page * size
        );
        Map<Long, List<TechnologySummary>> technologies = technologiesFor(rows);
        return new PageResponse<>(rows.stream().map(row -> toStudentSummary(row, technologies)).toList(), page, size, total);
    }

    public StudentInternshipDetail getStudentInternship(long internshipId) {
        InternshipBrowseRow row = internshipRepository.findStudentDetail(internshipId, LocalDate.now(internshipClock))
                .orElseThrow(InternshipNotFoundException::new);
        return new StudentInternshipDetail(
                row.internshipId(),
                row.title(),
                row.companyId(),
                row.companyName(),
                row.description(),
                row.periodStartDate(),
                row.periodEndDate(),
                row.applicationDeadline(),
                row.requirements(),
                row.restrictions(),
                internshipRepository.findTechnologies(row.internshipId())
        );
    }

    public List<CompanyFilterOption> listStudentCompanies() {
        return internshipRepository.findStudentCompanies(LocalDate.now(internshipClock));
    }

    public PageResponse<FacultyInternshipSummary> listFacultyInternships(
            String query,
            Long companyId,
            Long technologyId,
            InternshipStatus status,
            int page,
            int size
    ) {
        String normalizedQuery = normalizeQuery(query);
        long total = internshipRepository.countFacultyInternships(normalizedQuery, companyId, technologyId, status);
        List<InternshipBrowseRow> rows = internshipRepository.findFacultyPage(
                normalizedQuery,
                companyId,
                technologyId,
                status,
                size,
                (long) page * size
        );
        Map<Long, List<TechnologySummary>> technologies = technologiesFor(rows);
        return new PageResponse<>(rows.stream().map(row -> toFacultySummary(row, technologies)).toList(), page, size, total);
    }

    public FacultyInternshipDetail getFacultyInternship(long internshipId) {
        InternshipBrowseRow row = internshipRepository.findFacultyDetail(internshipId)
                .orElseThrow(InternshipNotFoundException::new);
        return new FacultyInternshipDetail(
                row.internshipId(),
                row.title(),
                row.companyId(),
                row.companyName(),
                row.description(),
                row.periodStartDate(),
                row.periodEndDate(),
                row.applicationDeadline(),
                row.requirements(),
                row.restrictions(),
                row.status(),
                row.companyActive(),
                row.publishedAt(),
                row.createdAt(),
                row.updatedAt(),
                internshipRepository.findTechnologies(row.internshipId())
        );
    }

    private Map<Long, List<TechnologySummary>> technologiesFor(List<InternshipBrowseRow> rows) {
        return internshipRepository.findTechnologiesByInternshipIds(
                rows.stream().map(InternshipBrowseRow::internshipId).toList()
        );
    }

    private StudentInternshipSummary toStudentSummary(
            InternshipBrowseRow row,
            Map<Long, List<TechnologySummary>> technologies
    ) {
        return new StudentInternshipSummary(
                row.internshipId(),
                row.title(),
                row.companyId(),
                row.companyName(),
                row.periodStartDate(),
                row.periodEndDate(),
                row.applicationDeadline(),
                technologies.getOrDefault(row.internshipId(), List.of())
        );
    }

    private FacultyInternshipSummary toFacultySummary(
            InternshipBrowseRow row,
            Map<Long, List<TechnologySummary>> technologies
    ) {
        return new FacultyInternshipSummary(
                row.internshipId(),
                row.title(),
                row.companyId(),
                row.companyName(),
                row.periodStartDate(),
                row.periodEndDate(),
                row.applicationDeadline(),
                row.status(),
                row.companyActive(),
                technologies.getOrDefault(row.internshipId(), List.of())
        );
    }

    private String normalizeQuery(String query) {
        if (query == null) {
            return null;
        }
        String normalized = query.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
