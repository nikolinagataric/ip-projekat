package ba.prakse.application;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje vraćam termin realizacije uz prihvaćenu prijavu.
public record PlacementSummary(
        long placementId,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDateTime createdAt
) {
}
