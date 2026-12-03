package ba.prakse.internship;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje vraćam podatke kompaniji za pregled i uređivanje vlastitog oglasa.
public record InternshipDetail(
        long internshipId,
        String title,
        String description,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String requirements,
        String restrictions,
        String status,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TechnologySummary> technologies
) {
}
