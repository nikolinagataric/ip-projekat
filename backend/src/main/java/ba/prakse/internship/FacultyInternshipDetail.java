package ba.prakse.internship;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje su podaci za fakultetski detalj oglasa.
public record FacultyInternshipDetail(
        long internshipId,
        String title,
        long companyId,
        String companyName,
        String description,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String requirements,
        String restrictions,
        String status,
        boolean companyActive,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TechnologySummary> technologies
) {
}
