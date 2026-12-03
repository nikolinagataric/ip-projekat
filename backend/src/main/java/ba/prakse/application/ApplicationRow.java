package ba.prakse.application;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje držim podatke o prijavi, oglasu i realizaciji pročitane iz baze.
record ApplicationRow(
        long applicationId,
        long internshipId,
        long studentAccountId,
        String internshipTitle,
        String companyName,
        String firstName,
        String lastName,
        String indexNumber,
        String status,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDateTime appliedAt,
        LocalDateTime decisionAt,
        Long placementId,
        LocalDateTime placementCreatedAt
) {
}
