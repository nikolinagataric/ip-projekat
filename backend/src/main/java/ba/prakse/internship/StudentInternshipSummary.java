package ba.prakse.internship;

import java.time.LocalDate;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje su podaci za red u studentskom pregledu dostupnih oglasa.
public record StudentInternshipSummary(
        long internshipId,
        String title,
        long companyId,
        String companyName,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        List<TechnologySummary> technologies
) {
}
