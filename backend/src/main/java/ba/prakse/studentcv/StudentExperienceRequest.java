package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje primam podatke iz forme za jedno iskustvo.
public record StudentExperienceRequest(
        String experienceType,
        String organizationName,
        String positionTitle,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
