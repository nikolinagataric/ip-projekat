package ba.prakse.internship;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje su podaci za jedan red u kompanijskoj listi oglasa.
public record InternshipSummary(
        long internshipId,
        String title,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TechnologySummary> technologies
) {
}
