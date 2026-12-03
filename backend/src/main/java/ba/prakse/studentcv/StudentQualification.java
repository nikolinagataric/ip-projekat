package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje su podaci jedne kvalifikacije koju prikazujem u CV-u.
public record StudentQualification(
        long qualificationId,
        String qualificationType,
        String institutionName,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
