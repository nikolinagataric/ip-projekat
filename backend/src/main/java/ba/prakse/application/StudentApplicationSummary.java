package ba.prakse.application;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje su podaci za red u studentskoj listi „Moje prijave“.
public record StudentApplicationSummary(
        long applicationId,
        long internshipId,
        String internshipTitle,
        String companyName,
        String status,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDateTime appliedAt,
        LocalDateTime decisionAt,
        PlacementSummary placement
) {
}
