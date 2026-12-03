package ba.prakse.application;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje biram podatke koji se prikazuju u kompanijskoj listi kandidata.
public record CompanyApplicationSummary(
        long applicationId,
        long internshipId,
        String internshipTitle,
        String firstName,
        String lastName,
        String indexNumber,
        String status,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDateTime appliedAt,
        LocalDateTime decisionAt,
        PlacementSummary placement
) {
}
