package ba.prakse.internship;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje držim podatke koje upit za pregled oglasa vrati iz baze.
record InternshipBrowseRow(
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
        String status,
        boolean companyActive,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
