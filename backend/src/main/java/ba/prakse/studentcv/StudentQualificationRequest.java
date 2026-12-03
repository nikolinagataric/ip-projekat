package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje primam podatke iz forme za jednu kvalifikaciju.
public record StudentQualificationRequest(
        String qualificationType,
        String institutionName,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
