package ba.prakse.internship;

import java.time.LocalDate;
import java.util.List;

import ba.prakse.technology.TechnologySummary;

// Ovdje vraćam sve podatke potrebne za studentski detalj oglasa.
public record StudentInternshipDetail(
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
        List<TechnologySummary> technologies
) {
}
