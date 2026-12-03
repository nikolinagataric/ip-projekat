package ba.prakse.internship;

import java.time.LocalDate;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje su podaci za jedan red u fakultetskoj listi oglasa.
public record FacultyInternshipSummary(
        long internshipId,
        String title,
        long companyId,
        String companyName,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String status,
        boolean companyActive,
        List<TechnologySummary> technologies
) {
}
