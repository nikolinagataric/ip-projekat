package ba.prakse.weeklylog;

import java.time.LocalDate;

// Ovdje vraćam podatke o realizaciji koji daju kontekst dnevniku.
public record PlacementSummary(long placementId, String studentName, String companyName, String internshipTitle,
        LocalDate periodStartDate, LocalDate periodEndDate) {
}
