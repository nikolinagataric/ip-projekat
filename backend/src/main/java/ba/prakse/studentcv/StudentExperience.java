package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje su podaci jednog iskustva koje prikazujem u CV-u.
public record StudentExperience(
        long experienceId,
        String experienceType,
        String organizationName,
        String positionTitle,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
